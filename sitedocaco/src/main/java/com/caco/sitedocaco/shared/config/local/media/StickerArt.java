package com.caco.sitedocaco.shared.config.local.media;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

import static com.caco.sitedocaco.shared.config.local.media.Brush.*;
import com.caco.sitedocaco.shared.config.local.media.FrogArt.Light;
import com.caco.sitedocaco.shared.config.local.media.FrogArt.Look;
import com.caco.sitedocaco.shared.config.local.media.Brush.Palette;

/** Adesivos recortados, com fundo transparente. */
final class StickerArt {

    private StickerArt() {
    }

    /** Adesivo recortado, com fundo transparente. */
    static BufferedImage draw(int size, String label, long seed) {
        Random random = random(seed);
        Palette palette = palette(random);
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(image);

        Shape shape = stickerShape((int) (seed % 5), size / 2.0, size * 0.47, size * 0.42);
        g.setColor(new Color(0, 0, 0, 50));
        g.setStroke(new BasicStroke(size * 0.07f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.translate(0, size * 0.015);
        g.draw(shape);
        g.translate(0, -size * 0.015);
        g.setColor(Color.WHITE);
        g.draw(shape);
        g.setPaint(new GradientPaint(0, 0, palette.mid(), size, size, palette.dark()));
        g.fill(shape);

        g.setColor(palette.light());
        g.setStroke(new BasicStroke(size * 0.012f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10, new float[]{size * 0.02f, size * 0.025f}, 0));
        g.draw(circle(size / 2.0, size * 0.45, size * 0.27));
        // Um sim, um não: sapo ou ícone
        if (seed % 2 == 0) {
            Light light = new Light(palette.mid(), 0.15, palette.dark(), palette.light(), 1);
            g.setColor(alpha(palette.dark(), 130));
            g.fill(oval(size / 2.0, size * 0.625, size * 0.22, size * 0.035));
            FrogArt.sitting(g, size / 2.0, size * 0.43, size * 0.17, light, Look.random(random));
        } else {
            icon(g, (int) (seed / 2 % 8), size / 2.0, size * 0.43, size * 0.17, palette);
        }

        if (label != null && CAN_DRAW_TEXT) {
            ribbon(g, size, palette, label);
        }
        g.dispose();
        return image;
    }

    // ---------- Adesivo ----------

    private static Shape stickerShape(int kind, double center, double middle, double radius) {
        return switch (kind) {
            case 1 -> star(center, middle, radius, radius * 0.86, 18);
            case 2 -> star(center, middle, radius, radius, 3);
            case 3 -> new RoundRectangle2D.Double(center - radius * 0.9, middle - radius * 0.9,
                    radius * 1.8, radius * 1.8, radius * 0.6, radius * 0.6);
            case 4 -> star(center, middle, radius * 1.05, radius * 0.92, 8);
            default -> circle(center, middle, radius);
        };
    }

    private static void icon(Graphics2D g, int kind, double x, double y, double r, Palette palette) {
        g.setStroke(new BasicStroke((float) (r * 0.14), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(palette.light());
        switch (kind) {
            case 0 -> { // notebook
                g.draw(new RoundRectangle2D.Double(x - r * 0.75, y - r * 0.6, r * 1.5, r, r * 0.15, r * 0.15));
                g.draw(new Line2D.Double(x - r, y + r * 0.65, x + r, y + r * 0.65));
                g.setColor(palette.accent());
                g.draw(new Line2D.Double(x - r * 0.45, y - r * 0.25, x + r * 0.1, y - r * 0.25));
                g.draw(new Line2D.Double(x - r * 0.45, y + r * 0.05, x + r * 0.45, y + r * 0.05));
            }
            case 1 -> { // café
                g.fill(new RoundRectangle2D.Double(x - r * 0.65, y - r * 0.2, r * 1.1, r * 0.95, r * 0.3, r * 0.3));
                g.draw(new Arc2D.Double(x + r * 0.2, y, r * 0.65, r * 0.5, -90, 180, Arc2D.OPEN));
                g.setColor(palette.accent());
                for (int i = -1; i <= 1; i++) {
                    g.draw(new QuadCurve2D.Double(x - r * 0.1 + i * r * 0.35, y - r * 0.4,
                            x + r * 0.1 + i * r * 0.35, y - r * 0.65, x - r * 0.1 + i * r * 0.35, y - r * 0.9));
                }
            }
            case 2 -> { // inseto (bug): pernas e antenas por baixo do corpo
                for (int side : new int[]{-1, 1}) {
                    for (int leg = -1; leg <= 1; leg++) {
                        double from = y + r * 0.15 + leg * r * 0.3;
                        g.draw(new Line2D.Double(x, from, x + side * r * 0.85, from + leg * r * 0.28));
                    }
                    g.draw(new Line2D.Double(x + side * r * 0.1, y - r * 0.6, x + side * r * 0.45, y - r));
                }
                g.fill(new Ellipse2D.Double(x - r * 0.48, y - r * 0.4, r * 0.96, r * 1.25));
                g.fill(circle(x, y - r * 0.52, r * 0.28));
                g.setColor(palette.dark());
                g.draw(new Line2D.Double(x, y - r * 0.2, x, y + r * 0.7));
                g.draw(new Line2D.Double(x - r * 0.35, y - r * 0.2, x + r * 0.35, y - r * 0.2));
            }
            case 3 -> { // foguete
                Path2D rocket = new Path2D.Double();
                rocket.moveTo(x, y - r);
                rocket.quadTo(x + r * 0.6, y - r * 0.3, x + r * 0.35, y + r * 0.5);
                rocket.lineTo(x - r * 0.35, y + r * 0.5);
                rocket.quadTo(x - r * 0.6, y - r * 0.3, x, y - r);
                g.fill(rocket);
                g.setColor(palette.accent());
                g.fill(polygon(new Point2D.Double(x - r * 0.35, y + r * 0.1),
                        new Point2D.Double(x - r * 0.75, y + r * 0.65), new Point2D.Double(x - r * 0.3, y + r * 0.5)));
                g.fill(polygon(new Point2D.Double(x + r * 0.35, y + r * 0.1),
                        new Point2D.Double(x + r * 0.75, y + r * 0.65), new Point2D.Double(x + r * 0.3, y + r * 0.5)));
                g.fill(new Ellipse2D.Double(x - r * 0.18, y + r * 0.6, r * 0.36, r * 0.4));
                g.fill(circle(x, y - r * 0.25, r * 0.2));
            }
            case 4 -> { // estrela
                g.setColor(palette.accent());
                g.fill(star(x, y, r, r * 0.45, 5));
                g.setColor(palette.light());
                g.draw(star(x, y, r, r * 0.45, 5));
            }
            case 5 -> { // robô
                g.fill(new RoundRectangle2D.Double(x - r * 0.75, y - r * 0.45, r * 1.5, r * 1.15, r * 0.35, r * 0.35));
                g.draw(new Line2D.Double(x, y - r * 0.45, x, y - r * 0.8));
                g.fill(circle(x, y - r * 0.85, r * 0.14));
                g.setColor(palette.dark());
                g.fill(circle(x - r * 0.35, y, r * 0.17));
                g.fill(circle(x + r * 0.35, y, r * 0.17));
                g.draw(new Line2D.Double(x - r * 0.3, y + r * 0.42, x + r * 0.3, y + r * 0.42));
            }
            case 6 -> { // chaves de código
                for (int side : new int[]{-1, 1}) {
                    Path2D brace = new Path2D.Double();
                    brace.moveTo(x + side * r * 0.3, y - r * 0.8);
                    brace.quadTo(x + side * r * 0.75, y - r * 0.8, x + side * r * 0.65, y - r * 0.35);
                    brace.quadTo(x + side * r * 0.6, y, x + side * r, y);
                    brace.quadTo(x + side * r * 0.6, y, x + side * r * 0.65, y + r * 0.35);
                    brace.quadTo(x + side * r * 0.75, y + r * 0.8, x + side * r * 0.3, y + r * 0.8);
                    g.draw(brace);
                }
                g.setColor(palette.accent());
                g.draw(new Line2D.Double(x + r * 0.18, y - r * 0.45, x - r * 0.18, y + r * 0.45));
            }
            default -> { // raio
                g.setColor(palette.accent());
                g.fill(polygon(new Point2D.Double(x + r * 0.2, y - r), new Point2D.Double(x - r * 0.55, y + r * 0.15),
                        new Point2D.Double(x - r * 0.02, y + r * 0.1), new Point2D.Double(x - r * 0.25, y + r),
                        new Point2D.Double(x + r * 0.6, y - r * 0.2), new Point2D.Double(x + r * 0.05, y - r * 0.15)));
            }
        }
    }

    private static void ribbon(Graphics2D g, int size, Palette palette, String label) {
        float fontSize = size * 0.075f;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.round(fontSize)));
        while (g.getFontMetrics().stringWidth(label) > size * 0.82 && fontSize > size * 0.04f) {
            g.setFont(g.getFont().deriveFont(--fontSize));
        }
        double width = Math.min(size * 0.94, g.getFontMetrics().stringWidth(label) + size * 0.1);
        RoundRectangle2D ribbon = new RoundRectangle2D.Double((size - width) / 2, size * 0.68,
                width, size * 0.13, size * 0.04, size * 0.04);
        g.setColor(palette.accent());
        g.fill(ribbon);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(size * 0.012f));
        g.draw(ribbon);
        g.setColor(luminance(palette.accent()) > 0.6 ? palette.dark() : Color.WHITE);
        centered(g, label, size / 2.0, size * 0.745);
    }
}
