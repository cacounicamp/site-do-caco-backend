package com.caco.sitedocaco.shared.config.local.media;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

/** Paletas, formas e texto que todos os desenhos usam. */
final class Brush {

    record Palette(Color dark, Color mid, Color accent, Color light) {
        static Palette of(int dark, int mid, int accent, int light) {
            return new Palette(new Color(dark), new Color(mid), new Color(accent), new Color(light));
        }
    }

    private static final List<Palette> PALETTES = List.of(
            Palette.of(0x1b1f3b, 0x53357a, 0xff6b6b, 0xffe8d6),
            Palette.of(0x062c30, 0x05595b, 0xe2a63b, 0xf5ecd9),
            Palette.of(0x2d132c, 0x801336, 0xee4540, 0xf9d9ca),
            Palette.of(0x0b132b, 0x1c5d99, 0x5bc0be, 0xe0fbfc),
            Palette.of(0x14281d, 0x355834, 0xb5c954, 0xf0f3bd),
            Palette.of(0x231942, 0x5e548e, 0xe0b1cb, 0xf4e8f1),
            Palette.of(0x3d1308, 0x9f2a2a, 0xf4a259, 0xfbe8c8),
            Palette.of(0x001524, 0x15616d, 0xff7d00, 0xffecd1),
            Palette.of(0x22223b, 0x4a4e69, 0xc9ada7, 0xf2e9e4),
            Palette.of(0x10002b, 0x5a189a, 0x00f5d4, 0xe0aaff));

    static final boolean CAN_DRAW_TEXT = detectFonts();

    private Brush() {
    }

    static void centered(Graphics2D g, String text, double x, double y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (float) (x - metrics.stringWidth(text) / 2.0),
                (float) (y + (metrics.getAscent() - metrics.getDescent()) / 2.0));
    }

    private static boolean detectFonts() {
        try {
            Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
            boolean works = g.getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, 20)).stringWidth("a") > 0;
            g.dispose();
            return works;
        } catch (Throwable e) { // sem fontconfig o Java falha com Error, não com Exception
            return false;
        }
    }

    /** O {@link Random} puro repete escolhas entre sementes vizinhas; multiplicar por um número grande espalha. */
    static Random random(long seed) {
        Random random = new Random((seed + 1) * 0x9E3779B97F4A7C15L);
        random.nextLong();
        return random;
    }

    static Palette palette(Random random) {
        return PALETTES.get(random.nextInt(PALETTES.size()));
    }

    static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // Sem isto o Java "encaixa" os traços na grade de pixels e as curvas pequenas saem tortas
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(255, alpha));
    }

    static Color blend(Color from, Color to, double amount) {
        return new Color(
                (int) (from.getRed() + (to.getRed() - from.getRed()) * amount),
                (int) (from.getGreen() + (to.getGreen() - from.getGreen()) * amount),
                (int) (from.getBlue() + (to.getBlue() - from.getBlue()) * amount));
    }

    static double luminance(Color color) {
        return (0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue()) / 255;
    }

    static Shape circle(double x, double y, double radius) {
        return new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
    }

    static Shape oval(double x, double y, double radiusX, double radiusY) {
        return new Ellipse2D.Double(x - radiusX, y - radiusY, radiusX * 2, radiusY * 2);
    }

    /** Traço de pontas e cantos arredondados. */
    static BasicStroke round(double width) {
        return new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    static Shape polygon(Point2D... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0].getX(), points[0].getY());
        for (int i = 1; i < points.length; i++) {
            path.lineTo(points[i].getX(), points[i].getY());
        }
        path.closePath();
        return path;
    }

    static Shape star(double x, double y, double outer, double inner, int tips) {
        Point2D[] points = new Point2D[tips * 2];
        for (int i = 0; i < points.length; i++) {
            double angle = Math.PI * i / tips - Math.PI / 2;
            double radius = i % 2 == 0 ? outer : inner;
            points[i] = new Point2D.Double(x + Math.cos(angle) * radius, y + Math.sin(angle) * radius);
        }
        return polygon(points);
    }
}
