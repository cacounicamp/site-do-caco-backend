package com.caco.sitedocaco.shared.config.local.media;

import java.awt.*;
import java.awt.geom.*;
import java.util.Random;

import static com.caco.sitedocaco.shared.config.local.media.Brush.*;

/**
 * O sapo mascote: cabeça e corpo numa forma só, sem contorno. A {@link Light} da cena o tinge, sombreia e
 * ilumina por trás, para ele parecer parte do cenário. As medidas são em {@code s}, a meia largura do corpo.
 */
final class FrogArt {

    /**
     * @param ambient cor do ambiente, misturada ao sapo na proporção {@code tint}
     * @param side    lado da sombra: -1 esquerda, 1 direita
     */
    record Light(Color ambient, double tint, Color shadow, Color rim, int side) {
        Color of(Color color) {
            return blend(color, ambient, tint);
        }
    }

    /** O enfeite na cabeça, quando houver. */
    enum Extra {
        NONE, FLOWER, SPROUT
    }

    /** @param gazeX para onde os olhos apontam, de -1 a 1 ({@code gazeY} idem) */
    record Look(Color skin, boolean eyesClosed, double gazeX, double gazeY, Extra extra) {

        static Look random(Random random) {
            Color skin = SKINS[random.nextInt(SKINS.length)];
            Extra extra = random.nextInt(5) == 0 ? Extra.values()[1 + random.nextInt(Extra.values().length - 1)]
                    : Extra.NONE;
            return new Look(skin, random.nextInt(4) == 0,
                    random.nextDouble() * 2 - 1, random.nextDouble() * 1.4 - 0.7, extra);
        }

        Look gazing(double x, double y) {
            return new Look(skin, eyesClosed, x, y, extra);
        }

        Look sleepy() {
            return new Look(skin, true, gazeX, gazeY, extra);
        }
    }

    static final Color GREEN = new Color(0x6cbf4b);
    // O verde principal se repete para aparecer mais que as variações
    private static final Color[] SKINS = {GREEN, GREEN, GREEN, new Color(0x86c440), new Color(0x4fb575)};

    private FrogArt() {
    }

    /** Sapo sentado, com as pernas. {@code x, y} é o meio do corpo; a base dos pés fica em {@code y + 1.15 s}. */
    static void sitting(Graphics2D g, double x, double y, double s, Light light, Look look) {
        draw(g, x, y, s, light, look, true);
    }

    /** Sem pernas: para quando ele está meio escondido (na água, atrás de algo, na borda da imagem). */
    static void bust(Graphics2D g, double x, double y, double s, Light light, Look look) {
        draw(g, x, y, s, light, look, false);
    }

    private static void draw(Graphics2D g0, double x, double y, double s, Light light, Look look, boolean legs) {
        Graphics2D g = (Graphics2D) g0.create();
        Color skin = light.of(look.skin);
        Color dark = light.of(blend(look.skin, new Color(0x14483c), 0.45));
        Color ink = blend(new Color(0x14241c), light.ambient(), 0.15);

        if (legs) {
            g.setColor(blend(dark, light.shadow(), 0.25));
            for (int side : new int[]{-1, 1}) {
                g.fill(oval(x + side * s, y + s * 0.72, s * 0.46, s * 0.4));
            }
        }

        Shape body = silhouette(x, y, s);
        g.setPaint(new GradientPaint((float) x, (float) (y - s), skin,
                (float) x, (float) (y + s * 1.2), blend(skin, dark, 0.75)));
        g.fill(body);
        volume(g, body, x, y, s, light, dark);

        eyes(g, x, y, s, light, look, ink);
        g.setColor(ink);
        g.setStroke(round(s * 0.055));
        g.draw(new CubicCurve2D.Double(x - s * 0.46, y - s * 0.02, x - s * 0.2, y + s * 0.2,
                x + s * 0.2, y + s * 0.2, x + s * 0.46, y - s * 0.02));

        if (legs) {
            frontLegs(g, x, y, s, blend(skin, dark, 0.45));
        }
        extra(g, x, y, s, light, look.extra);
        g.dispose();
    }

    private static Shape silhouette(double x, double y, double s) {
        Path2D path = new Path2D.Double();
        path.moveTo(x - s * 1.05, y + s * 0.95);
        path.curveTo(x - s * 1.25, y + s * 0.25, x - s * 1.05, y - s * 0.55, x - s * 0.55, y - s * 0.62);
        path.curveTo(x - s * 0.25, y - s * 0.5, x + s * 0.25, y - s * 0.5, x + s * 0.55, y - s * 0.62);
        path.curveTo(x + s * 1.05, y - s * 0.55, x + s * 1.25, y + s * 0.25, x + s * 1.05, y + s * 0.95);
        path.curveTo(x + s * 0.6, y + s * 1.2, x - s * 0.6, y + s * 1.2, x - s * 1.05, y + s * 0.95);
        Area area = new Area(path);
        area.add(new Area(circle(x - s * 0.56, y - s * 0.62, s * 0.4)));
        area.add(new Area(circle(x + s * 0.56, y - s * 0.62, s * 0.4)));
        return area;
    }

    /** Barriga, sombra, contraluz e pintas, tudo recortado pelo corpo. */
    private static void volume(Graphics2D g, Shape body, double x, double y, double s, Light light, Color dark) {
        Graphics2D inside = (Graphics2D) g.create();
        inside.clip(body);
        inside.setColor(light.of(new Color(0xe4efa6)));
        inside.fill(oval(x, y + s * 1.02, s * 0.72, s * 0.68));

        // Sombra e brilho são o que sobra do corpo depois de tirar uma cópia deslocada dele
        Area shade = new Area(body);
        shade.subtract(new Area(silhouette(x + light.side() * s * 0.24, y - s * 0.14, s)));
        inside.setColor(alpha(light.shadow(), 105));
        inside.fill(shade);
        Area rim = new Area(body);
        rim.subtract(new Area(silhouette(x - light.side() * s * 0.07, y + s * 0.07, s)));
        inside.setColor(alpha(light.rim(), 190));
        inside.fill(rim);

        inside.setColor(alpha(dark, 150));
        inside.fill(oval(x - s * 0.12, y - s * 0.34, s * 0.07, s * 0.055));
        inside.fill(oval(x + s * 0.08, y - s * 0.27, s * 0.04, s * 0.035));
        inside.fill(oval(x + s * 0.78, y + s * 0.28, s * 0.08, s * 0.065));
        inside.dispose();
    }

    private static void eyes(Graphics2D g, double x, double y, double s, Light light, Look look, Color ink) {
        g.setStroke(round(s * 0.055));
        for (int side : new int[]{-1, 1}) {
            double ex = x + side * s * 0.56;
            double ey = y - s * 0.64;
            if (look.eyesClosed) {
                g.setColor(ink);
                g.draw(new QuadCurve2D.Double(ex - s * 0.2, ey, ex, ey + s * 0.17, ex + s * 0.2, ey));
                continue;
            }
            g.setColor(light.of(new Color(0xfbf6dd)));
            g.fill(circle(ex, ey, s * 0.27));
            double px = ex + look.gazeX * s * 0.07;
            double py = ey + look.gazeY * s * 0.07;
            g.setColor(ink);
            g.fill(oval(px, py, s * 0.175, s * 0.19));
            g.setColor(light.of(Color.WHITE));
            g.fill(circle(px - s * 0.055, py - s * 0.07, s * 0.055));
        }
    }

    private static void frontLegs(Graphics2D g, double x, double y, double s, Color color) {
        g.setColor(color);
        g.setStroke(round(s * 0.2));
        for (int side : new int[]{-1, 1}) {
            for (int toe = -1; toe <= 1; toe++) {
                g.fill(oval(x + side * s * 0.55 + toe * s * 0.14, y + s * 1.1 + (toe == 0 ? s * 0.04 : 0),
                        s * 0.095, s * 0.075));
            }
            g.draw(new QuadCurve2D.Double(x + side * s * 0.62, y + s * 0.5, x + side * s * 0.7, y + s * 0.85,
                    x + side * s * 0.55, y + s * 1.04));
        }
    }

    private static void extra(Graphics2D g, double x, double y, double s, Light light, Extra extra) {
        double top = y - s * 0.5;
        switch (extra) {
            case FLOWER -> {
                double cx = x + s * 0.18;
                g.setColor(light.of(new Color(0xf6a5c0)));
                for (int petal = 0; petal < 5; petal++) {
                    double angle = Math.PI * 2 * petal / 5 - Math.PI / 2;
                    g.fill(circle(cx + Math.cos(angle) * s * 0.14, top + Math.sin(angle) * s * 0.14, s * 0.11));
                }
                g.setColor(light.of(new Color(0xffd166)));
                g.fill(circle(cx, top, s * 0.09));
            }
            case SPROUT -> {
                g.setColor(light.of(new Color(0x3f8f45)));
                g.setStroke(round(s * 0.07));
                g.draw(new QuadCurve2D.Double(x, top, x - s * 0.04, top - s * 0.25, x + s * 0.02, top - s * 0.42));
                g.setColor(light.of(new Color(0x9ad65c)));
                for (int side : new int[]{-1, 1}) {
                    Path2D leaf = new Path2D.Double();
                    leaf.moveTo(x + s * 0.02, top - s * 0.4);
                    leaf.quadTo(x + side * s * 0.22, top - s * 0.72, x + side * s * 0.46, top - s * 0.52);
                    leaf.quadTo(x + side * s * 0.22, top - s * 0.32, x + s * 0.02, top - s * 0.4);
                    g.fill(leaf);
                }
            }
            case NONE -> {
            }
        }
    }
}
