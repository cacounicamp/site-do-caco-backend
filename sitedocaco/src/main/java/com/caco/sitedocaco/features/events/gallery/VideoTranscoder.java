package com.caco.sitedocaco.features.events.gallery;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Converte um vídeo recebido em um MP4 (H.264 + AAC) que toca em qualquer navegador, sem os metadados do original
 * (localização GPS, modelo do celular...), e tira uma miniatura dele. Usa o {@code ffmpeg} e o {@code ffprobe} do sistema.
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

    private static final long TIMEOUT_MINUTES = 15;

    private final String ffmpeg;
    private final String ffprobe;
    private final int maxDurationSeconds;
    private volatile Boolean available;

    public VideoTranscoder(@Value("${app.gallery.video.ffmpeg:ffmpeg}") String ffmpeg,
                           @Value("${app.gallery.video.ffprobe:ffprobe}") String ffprobe,
                           @Value("${app.gallery.video.max-duration-seconds:180}") int maxDurationSeconds) {
        this.ffmpeg = ffmpeg;
        this.ffprobe = ffprobe;
        this.maxDurationSeconds = maxDurationSeconds;
    }

    public boolean isAvailable() {
        if (available == null) {
            available = runs(ffmpeg) && runs(ffprobe);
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
        int exit = run(workDir, List.of(ffmpeg, "-nostdin", "-y", "-v", "error",
                "-protocol_whitelist", "file", "-f", format, "-i", input.toString(),
                "-t", String.valueOf(maxDurationSeconds + 2),
                "-map", "0:v:0", "-map", "0:a:0?", "-sn", "-dn", "-map_metadata", "-1", "-map_chapters", "-1",
                "-vf", "scale=w='min(1280,iw)':h='min(1280,ih)':force_original_aspect_ratio=decrease,scale=trunc(iw/2)*2:trunc(ih/2)*2",
                "-c:v", "libx264", "-preset", "veryfast", "-crf", "23", "-pix_fmt", "yuv420p",
                "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", "-threads", "2",
                video.toString()));
        if (exit != 0) {
            throw new InvalidVideoException("Não foi possível ler o vídeo enviado.");
        }
        if (durationOf(video, workDir) > maxDurationSeconds + 1) {
            throw new InvalidVideoException("O vídeo é longo demais: o máximo é " + maxDurationSeconds + " segundos.");
        }
        exit = run(workDir, List.of(ffmpeg, "-nostdin", "-y", "-v", "error", "-i", video.toString(),
                "-frames:v", "1", "-vf", "scale=w='min(480,iw)':h=-2", "-q:v", "4", thumbnail.toString()));
        if (exit != 0 || !Files.exists(thumbnail)) {
            throw new InvalidVideoException("Não foi possível ler o vídeo enviado.");
        }
        return new Result(video, thumbnail);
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

    private static int run(Path workDir, List<String> command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(new ArrayList<>(command))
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

    private static boolean runs(String binary) {
        try {
            Process process = new ProcessBuilder(binary, "-version")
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
