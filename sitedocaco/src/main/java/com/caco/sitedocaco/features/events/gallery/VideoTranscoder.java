package com.caco.sitedocaco.features.events.gallery;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Transforma um vídeo recebido em um MP4 (H.264 + AAC) que toca em qualquer navegador, sem os metadados do original
 * (localização GPS, modelo do celular...), e tira uma miniatura dele. Usa o {@code ffmpeg} e o {@code ffprobe} do sistema.
 *
 * <p>Reconverter vídeo é a coisa mais pesada que esta aplicação faz, e o servidor é pequeno. Por isso o que já está
 * num formato bom só é remontado, sem recodificar (ver {@link #canCopy}), e o ffmpeg roda numa thread só e com a
 * menor prioridade do sistema, para o site continuar respondendo.
 */
@Component
public class VideoTranscoder {

    /** Problema no próprio vídeo. A mensagem é mostrada a quem enviou. */
    public static class InvalidVideoException extends Exception {
        InvalidVideoException(String message) {
            super(message);
        }
    }

    public record Result(Path video, Path thumbnail) {
    }

    // Folgado: com uma thread e prioridade mínima, uma conversão pode demorar bastante.
    private static final long TIMEOUT_MINUTES = 60;

    /** Limites para publicar o vídeo como veio. 1920 cobre o 1080p dos celulares; o bitrate barra arquivos pesados de assistir. */
    private static final int MAX_COPY_SIDE = 1920;
    private static final long MAX_COPY_BITRATE = 20_000_000;

    private final String ffmpeg;
    private final String ffprobe;
    private final int maxDurationSeconds;
    private volatile Boolean available;
    private volatile List<String> lowPriority;

    public VideoTranscoder(@Value("${app.gallery.video.ffmpeg:ffmpeg}") String ffmpeg,
                           @Value("${app.gallery.video.ffprobe:ffprobe}") String ffprobe,
                           @Value("${app.gallery.video.max-duration-seconds:420}") int maxDurationSeconds) {
        this.ffmpeg = ffmpeg;
        this.ffprobe = ffprobe;
        this.maxDurationSeconds = maxDurationSeconds;
    }

    public boolean isAvailable() {
        if (available == null) {
            available = runs(ffmpeg, "-version") && runs(ffprobe, "-version");
        }
        return available;
    }

    /** @param workDir pasta temporária de quem chama, onde os arquivos gerados são criados */
    public Result transcode(Path input, Path workDir) throws InvalidVideoException, IOException, InterruptedException {
        String format = containerOf(input);
        Path video = workDir.resolve("media.mp4");
        Path thumbnail = workDir.resolve("thumbnail.jpg");

        // O formato é imposto e só o protocolo "file" é permitido: um arquivo malicioso não faz o ffmpeg
        // interpretá-lo como playlist nem buscar coisas na rede.
        List<String> source = List.of("-protocol_whitelist", "file", "-f", format, "-i", input.toString());
        // Só a trilha de vídeo e a de áudio (celulares gravam trilhas de dados extras), e nenhum metadado.
        List<String> output = List.of("-t", String.valueOf(maxDurationSeconds + 2),
                "-map", "0:v:0", "-map", "0:a:0?", "-sn", "-dn", "-map_metadata", "-1", "-map_chapters", "-1",
                "-movflags", "+faststart");

        boolean copied = canCopy(input, format, workDir)
                && ffmpeg(workDir, source, output, List.of("-c", "copy"), video) == 0;
        if (!copied) {
            int exit = ffmpeg(workDir, source, output, List.of(
                    "-vf", "scale=w='min(1280,iw)':h='min(1280,ih)':force_original_aspect_ratio=decrease,scale=trunc(iw/2)*2:trunc(ih/2)*2",
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "23", "-pix_fmt", "yuv420p",
                    "-c:a", "aac", "-b:a", "128k", "-threads", "1"), video);
            if (exit != 0) {
                throw new InvalidVideoException("Não foi possível ler o vídeo enviado.");
            }
        }
        if (durationOf(video, workDir) > maxDurationSeconds + 1) {
            throw new InvalidVideoException("O vídeo é longo demais: o máximo é " + describe(maxDurationSeconds) + ".");
        }
        int exit = run(workDir, List.of(ffmpeg, "-nostdin", "-y", "-v", "error", "-threads", "1", "-i", video.toString(),
                "-frames:v", "1", "-vf", "scale=w='min(480,iw)':h=-2", "-q:v", "4", thumbnail.toString()));
        if (exit != 0 || !Files.exists(thumbnail)) {
            throw new InvalidVideoException("Não foi possível ler o vídeo enviado.");
        }
        return new Result(video, thumbnail);
    }

    /** "7 minutos", ou em segundos quando o limite configurado não é um número inteiro de minutos. */
    private static String describe(int seconds) {
        if (seconds % 60 != 0) return seconds + " segundos";
        return seconds == 60 ? "1 minuto" : seconds / 60 + " minutos";
    }

    /** Se o vídeo já é H.264 de 8 bits com áudio AAC (ou sem áudio), em tamanho e bitrate razoáveis. */
    private boolean canCopy(Path input, String format, Path workDir) throws IOException, InterruptedException {
        String video = probe(input, format, workDir, "v:0", "stream=codec_name,width,height,pix_fmt:format=bit_rate");
        String audio = probe(input, format, workDir, "a:0", "stream=codec_name");
        Map<String, String> info = new HashMap<>();
        for (String line : video.split("\\R")) {
            int equals = line.indexOf('=');
            if (equals > 0) info.put(line.substring(0, equals), line.substring(equals + 1).trim());
        }
        String audioCodec = audio.lines().filter(line -> line.startsWith("codec_name=")).findFirst().orElse(null);
        try {
            return "h264".equals(info.get("codec_name"))
                    && List.of("yuv420p", "yuvj420p").contains(info.getOrDefault("pix_fmt", ""))
                    && Math.max(Integer.parseInt(info.get("width")), Integer.parseInt(info.get("height"))) <= MAX_COPY_SIDE
                    && Long.parseLong(info.get("bit_rate")) <= MAX_COPY_BITRATE
                    && (audioCodec == null || audioCodec.equals("codec_name=aac"));
        } catch (NumberFormatException e) {
            return false; // o ffprobe não soube dizer: converte
        }
    }

    private String probe(Path input, String format, Path workDir, String stream, String entries) throws IOException, InterruptedException {
        Path out = workDir.resolve("ffprobe.txt");
        Process process = new ProcessBuilder(ffprobe, "-v", "error", "-protocol_whitelist", "file", "-f", format,
                "-select_streams", stream, "-show_entries", entries, "-of", "default=noprint_wrappers=1", input.toString())
                .redirectError(ProcessBuilder.Redirect.DISCARD).redirectOutput(out.toFile()).start();
        if (!process.waitFor(1, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            throw new IOException("ffprobe não respondeu a tempo");
        }
        return Files.readString(out);
    }

    private int ffmpeg(Path workDir, List<String> source, List<String> output, List<String> codec, Path target)
            throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of(ffmpeg, "-nostdin", "-y", "-v", "error", "-threads", "1"));
        command.addAll(source);
        command.addAll(output);
        command.addAll(codec);
        command.add(target.toString());
        return run(workDir, command);
    }

    private double durationOf(Path video, Path workDir) throws IOException, InterruptedException, InvalidVideoException {
        Path out = workDir.resolve("duracao.txt");
        Process process = new ProcessBuilder(ffprobe, "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", video.toString())
                .redirectErrorStream(true).redirectOutput(out.toFile()).start();
        if (!process.waitFor(1, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            throw new IOException("ffprobe não respondeu a tempo");
        }
        try {
            return Double.parseDouble(Files.readString(out).trim());
        } catch (NumberFormatException e) {
            throw new InvalidVideoException("Não foi possível ler o vídeo enviado.");
        }
    }

    /** O demuxer a usar, decidido pelos primeiros bytes e não pelo nome ou tipo que o cliente informou. */
    private static String containerOf(Path file) throws IOException, InvalidVideoException {
        byte[] head;
        try (InputStream in = Files.newInputStream(file)) {
            head = in.readNBytes(12);
        }
        if (head.length >= 12) {
            String box = new String(head, 4, 4, StandardCharsets.ISO_8859_1);
            if (List.of("ftyp", "moov", "mdat", "wide", "free").contains(box)) return "mov";
            if (head[0] == 0x1A && head[1] == 0x45 && (head[2] & 0xFF) == 0xDF && (head[3] & 0xFF) == 0xA3) return "matroska";
        }
        throw new InvalidVideoException("O arquivo enviado não é um vídeo MP4, MOV ou WebM.");
    }

    private int run(Path workDir, List<String> command) throws IOException, InterruptedException {
        if (lowPriority == null) {
            lowPriority = runs("nice", "-n", "19", ffmpeg, "-version") ? List.of("nice", "-n", "19") : List.of();
        }
        List<String> full = new ArrayList<>(lowPriority);
        full.addAll(command);
        Process process = new ProcessBuilder(full)
                .redirectErrorStream(true).redirectOutput(workDir.resolve("ffmpeg.log").toFile()).start();
        try {
            if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                throw new IOException("ffmpeg excedeu " + TIMEOUT_MINUTES + " minutos");
            }
            return process.exitValue();
        } finally {
            process.destroyForcibly();
        }
    }

    private static boolean runs(String... command) {
        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            return process.waitFor(10, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
