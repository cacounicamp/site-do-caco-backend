package com.caco.sitedocaco.shared.config.local.media;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.caco.sitedocaco.shared.config.local.media.Brush.*;
import com.caco.sitedocaco.shared.config.local.media.Brush.Palette;

/** Capas de evento e banners: uma cena com o sapo ou um fundo geométrico e, se houver, título e legenda. */
final class CoverArt {

    private CoverArt() {
    }

    /** Metade das capas é uma cena do {@link SceneArt}; a outra metade, um fundo geométrico sem sapo. */
    static BufferedImage draw(int width, int height, String title, String subtitle, long seed) {
        Random random = random(seed);
        Palette palette = palette(random);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(image);

        boolean scene = random.nextBoolean();
        if (scene) {
            // Com título, o sapo vai menor para um canto de baixo, para não ficar atrás do texto
            SceneArt.Stage stage = title == null
                    ? new SceneArt.Stage(0.5, 0.86, height * 0.17)
                    : new SceneArt.Stage(random.nextBoolean() ? 0.17 : 0.83, 0.92, height * 0.11);
            SceneArt.draw(g, width, height, random.nextInt(SceneArt.SCENES), stage, random);
        } else {
            g.setPaint(new GradientPaint(0, 0, palette.dark(), width, height, palette.mid()));
            g.fillRect(0, 0, width, height);
            switch (random.nextInt(6)) {
                case 0 -> bubbles(g, width, height, palette, random);
                case 1 -> waves(g, width, height, palette, random);
                case 2 -> dotsAndArcs(g, width, height, palette, random);
                case 3 -> lowPoly(g, width, height, palette, random);
                case 4 -> rings(g, width, height, palette, random);
                default -> circuit(g, width, height, palette, random);
            }
        }
        if (title != null) {
            // Nas cenas o texto sobe um pouco, deixando o sapo à mostra
            title(g, width, height, scene ? 0.4 : 0.5, palette, title, subtitle);
        }
        g.dispose();
        return image;
    }

    // ---------- Motivos ----------

    private static void bubbles(Graphics2D g, int width, int height, Palette palette, Random random) {
        for (int i = 0; i < 28; i++) {
            int radius = height / 20 + random.nextInt(height / 4);
            g.setColor(alpha(i % 3 == 0 ? palette.accent() : palette.light(), 25 + random.nextInt(60)));
            g.fill(circle(random.nextInt(width), random.nextInt(height), radius));
        }
    }

    private static void waves(Graphics2D g, int width, int height, Palette palette, Random random) {
        g.setColor(alpha(palette.accent(), 200));
        g.fill(circle(width * (0.65 + random.nextDouble() * 0.25), height * 0.28, height * 0.14));
        for (int band = 0; band < 5; band++) {
            double base = height * (0.45 + band * 0.12);
            double amplitude = height * (0.03 + random.nextDouble() * 0.07);
            double phase = random.nextDouble() * Math.PI * 2;
            double frequency = 1 + random.nextDouble() * 2;
            Path2D path = new Path2D.Double();
            path.moveTo(0, height);
            for (int x = 0; x <= width + 8; x += 8) {
                path.lineTo(x, base + Math.sin(phase + frequency * Math.PI * 2 * x / width) * amplitude);
            }
            path.lineTo(width, height);
            path.closePath();
            g.setColor(alpha(band % 2 == 0 ? palette.accent() : palette.light(), 45 + band * 15));
            g.fill(path);
        }
    }

    private static void dotsAndArcs(Graphics2D g, int width, int height, Palette palette, Random random) {
        int step = height / 16;
        g.setColor(alpha(palette.light(), 70));
        for (int x = step / 2; x < width; x += step) {
            for (int y = step / 2; y < height; y += step) {
                g.fill(circle(x, y, step * 0.08 + random.nextDouble() * step * 0.1));
            }
        }
        g.setStroke(new BasicStroke(height / 14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 4; i++) {
            double radius = height * (0.25 + random.nextDouble() * 0.45);
            g.setColor(alpha(i % 2 == 0 ? palette.accent() : palette.mid(), 190));
            g.draw(new Arc2D.Double(random.nextInt(width) - radius, random.nextInt(height) - radius,
                    radius * 2, radius * 2, random.nextInt(360), 90 + random.nextInt(160), Arc2D.OPEN));
        }
    }

    private static void lowPoly(Graphics2D g, int width, int height, Palette palette, Random random) {
        int columns = 9;
        int rows = 7;
        Point2D[][] points = new Point2D[columns + 1][rows + 1];
        double cellWidth = (double) width / columns;
        double cellHeight = (double) height / rows;
        for (int x = 0; x <= columns; x++) {
            for (int y = 0; y <= rows; y++) {
                double jitterX = x == 0 || x == columns ? 0 : (random.nextDouble() - 0.5) * cellWidth * 0.8;
                double jitterY = y == 0 || y == rows ? 0 : (random.nextDouble() - 0.5) * cellHeight * 0.8;
                points[x][y] = new Point2D.Double(x * cellWidth + jitterX, y * cellHeight + jitterY);
            }
        }
        for (int x = 0; x < columns; x++) {
            for (int y = 0; y < rows; y++) {
                Point2D a = points[x][y], b = points[x + 1][y], c = points[x + 1][y + 1], d = points[x][y + 1];
                for (Point2D[] triangle : new Point2D[][]{{a, b, c}, {a, c, d}}) {
                    double mix = Math.min(1, (x + y) / (double) (columns + rows) + random.nextDouble() * 0.35);
                    Color color = random.nextInt(14) == 0 ? palette.accent() : blend(palette.dark(), palette.mid(), mix);
                    g.setColor(color);
                    g.fill(polygon(triangle));
                }
            }
        }
    }

    private static void rings(Graphics2D g, int width, int height, Palette palette, Random random) {
        double x = width * (random.nextBoolean() ? 0.15 : 0.85);
        double y = height * (random.nextBoolean() ? 0.2 : 0.8);
        g.setStroke(new BasicStroke(height / 40f));
        for (int i = 1; i < 22; i++) {
            g.setColor(alpha(i % 4 == 0 ? palette.accent() : palette.light(), i % 4 == 0 ? 180 : 45));
            g.draw(circle(x, y, i * height / 14.0));
        }
        g.setColor(palette.accent());
        g.fill(circle(x, y, height / 16.0));
    }

    private static void circuit(Graphics2D g, int width, int height, Palette palette, Random random) {
        int grid = height / 18;
        g.setStroke(new BasicStroke(grid / 7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int trace = 0; trace < 34; trace++) {
            int x = random.nextInt(width / grid + 1) * grid;
            int y = random.nextInt(height / grid + 1) * grid;
            g.setColor(alpha(trace % 5 == 0 ? palette.accent() : palette.light(), trace % 5 == 0 ? 220 : 80));
            g.fill(circle(x, y, grid * 0.22));
            Path2D path = new Path2D.Double();
            path.moveTo(x, y);
            for (int segment = 0; segment < 4; segment++) {
                int length = (1 + random.nextInt(4)) * grid * (random.nextBoolean() ? 1 : -1);
                if (segment % 2 == 0) x += length;
                else y += length;
                path.lineTo(x, y);
            }
            g.draw(path);
            g.draw(circle(x, y, grid * 0.3));
        }
    }

    // ---------- Texto ----------

    /**
     * Faixa escura para o título continuar visível mesmo quando o site corta as bordas.
     *
     * @param center altura do meio da faixa, de 0 a 1
     */
    private static void title(Graphics2D g, int width, int height, double center, Palette palette,
                              String title, String subtitle) {
        if (!CAN_DRAW_TEXT) return;
        int size = Math.min(height / 9, width / 16);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        List<String> lines = wrap(g.getFontMetrics(), title, (int) (width * 0.8));

        int lineHeight = (int) (size * 1.2);
        int block = lines.size() * lineHeight + (subtitle == null ? 0 : lineHeight);
        int top = (int) (height * center - block / 2.0);
        g.setColor(alpha(palette.dark(), 170));
        g.fill(new RoundRectangle2D.Double(width * 0.06, top - size * 0.6, width * 0.88, block + size * 1.2,
                size, size));
        g.setColor(Color.WHITE);
        for (int i = 0; i < lines.size(); i++) {
            centered(g, lines.get(i), width / 2.0, top + lineHeight * (i + 0.5));
        }
        if (subtitle != null) {
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, size * 3 / 5));
            g.setColor(palette.light());
            centered(g, subtitle, width / 2.0, top + lineHeight * (lines.size() + 0.6));
        }
    }

    private static List<String> wrap(FontMetrics metrics, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && metrics.stringWidth(line + " " + word) > maxWidth) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        lines.add(line.toString());
        if (lines.size() > 3) {
            lines = new ArrayList<>(lines.subList(0, 3));
            lines.set(2, lines.get(2) + "…");
        }
        return lines;
    }
}
