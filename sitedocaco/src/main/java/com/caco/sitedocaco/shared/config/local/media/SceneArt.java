package com.caco.sitedocaco.shared.config.local.media;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

import static com.caco.sitedocaco.shared.config.local.media.Brush.*;
import com.caco.sitedocaco.shared.config.local.media.FrogArt.Light;
import com.caco.sitedocaco.shared.config.local.media.FrogArt.Look;

/** Cenários com o sapo dentro deles. Servem de "fotos" da galeria e de fundo para parte das capas. */
final class SceneArt {

    static final int SCENES = 7;

    /**
     * Onde o sapo fica.
     *
     * @param x      posição horizontal, de 0 a 1
     * @param ground altura em que ele se apoia, de 0 a 1
     * @param s      meia largura dele, em pixels
     */
    record Stage(double x, double ground, double s) {
    }

    /** Tela e sorteio de uma cena; {@code u} é a escala das medidas fixas (1 numa imagem 800x500). */
    private record Canvas(Graphics2D g, int w, int h, double u, Random random) {
    }

    private SceneArt() {
    }

    /** "Foto" de galeria. */
    static BufferedImage photo(int width, int height, long seed) {
        Random random = random(seed);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(image);
        double u = Math.min(width / 700.0, height / 500.0);
        int scene = (int) Math.floorMod(seed, (long) SCENES);
        double ground = switch (scene) {
            case 0 -> 0.8;
            case 1 -> 0.84;
            case 3 -> 0.76;
            case 5 -> 0.7;
            case 6 -> 0.84;
            default -> 0.83;
        };
        double x = 0.38 + random.nextDouble() * 0.24;
        double s = u * (80 + random.nextDouble() * 20);
        // Espelhar a cena inteira (luz e sombra junto) dá variedade sem redesenhar nada
        if (random.nextBoolean()) {
            g.translate(width, 0);
            g.scale(-1, 1);
        }
        draw(g, width, height, scene, new Stage(x, ground, s), random);
        g.dispose();
        return image;
    }

    /** Desenha a cena {@code scene} (de 0 a {@link #SCENES} - 1) ocupando a imagem toda. */
    static void draw(Graphics2D g, int width, int height, int scene, Stage stage, Random random) {
        Canvas canvas = new Canvas(g, width, height, stage.s() / 90, random);
        switch (scene) {
            case 0 -> sunset(canvas, stage);
            case 1 -> night(canvas, stage);
            case 2 -> rain(canvas, stage);
            case 3 -> desk(canvas, stage);
            case 4 -> morning(canvas, stage);
            case 5 -> mushrooms(canvas, stage);
            default -> campfire(canvas, stage);
        }
    }

    // ---------- Cenas ----------

    /** Entardecer na lagoa, com o sapo meio submerso. */
    private static void sunset(Canvas c, Stage stage) {
        Graphics2D g = c.g();
        double water = c.h() * (stage.ground() - 0.17);
        double sun = c.w() * (0.6 + c.random().nextDouble() * 0.2);
        sky(c, water, 0x3d2a5c, 0xc4546a, 0xf7a35c, 0xfbd48a);
        glow(g, sun, water - 40 * c.u(), 240 * c.u(), new Color(0xfff0b0), 200);
        g.setColor(new Color(0xfff2c4));
        g.fill(circle(sun, water - 48 * c.u(), 46 * c.u()));
        hills(c, water, 110, 1.2 + c.random().nextDouble(), 0x8a4a68);
        hills(c, water, 60, 3.4 + c.random().nextDouble(), 0x4f3352);
        floor(c, water, 0xd9875f, 0x2b2346);
        glints(c, sun, water, 70, new Color(0xffd9a0));

        double s = stage.s();
        double x = c.w() * stage.x();
        double line = c.h() * stage.ground();
        double y = line - s * 0.34;
        Light light = new Light(new Color(0xc4546a), 0.22, new Color(0x3d2a5c), new Color(0xffd58a), 1);
        Look look = Look.random(c.random()).gazing(0.8, -0.2);

        Graphics2D reflection = (Graphics2D) g.create();
        reflection.clip(new Rectangle2D.Double(0, line, c.w(), c.h() - line));
        reflection.translate(0, 2 * line);
        reflection.scale(1, -1);
        reflection.setComposite(AlphaComposite.SrcOver.derive(0.28f));
        FrogArt.bust(reflection, x, y, s, light, look);
        reflection.dispose();

        Graphics2D above = (Graphics2D) g.create();
        above.clip(new Rectangle2D.Double(0, 0, c.w(), line));
        FrogArt.bust(above, x, y, s, light, look);
        above.dispose();

        g.setColor(alpha(new Color(0xffd9a0), 170));
        g.fill(new RoundRectangle2D.Double(x - s * 1.25, line - 2, s * 2.5, 4 * c.u(), 4, 4));
        ripples(c, x, line + 2, s, new Color(0xffd9a0));
        reeds(c, c.w() * 0.04, 250, 22, 0x241a38);
        reeds(c, c.w() * 0.97, 310, 20, 0x241a38);
    }

    /** Noite no brejo: vitória-régia, lua e vaga-lumes. */
    private static void night(Canvas c, Stage stage) {
        Graphics2D g = c.g();
        Random random = c.random();
        double water = c.h() * Math.min(0.62, stage.ground() - 0.25);
        double moon = c.w() * (0.15 + random.nextDouble() * 0.2);
        sky(c, water, 0x071126, 0x123152, 0x1f5a6b);
        stars(c, 90, water * 0.8);
        glow(g, moon, c.h() * 0.18, 150 * c.u(), new Color(0xbfe8ff), 110);
        g.setColor(new Color(0xeaf6ff));
        g.fill(circle(moon, c.h() * 0.18, 38 * c.u()));
        hills(c, water, 80, 2.1 + random.nextDouble(), 0x123a48);
        hills(c, water, 42, 0.3 + random.nextDouble(), 0x0b2a34);
        floor(c, water, 0x174a5a, 0x040d18);
        glints(c, moon, water, 40, new Color(0xbfe8ff));

        double s = stage.s();
        double x = c.w() * stage.x();
        double base = c.h() * stage.ground();
        Light light = new Light(new Color(0x1f5a7b), 0.34, new Color(0x04122a), new Color(0xbfe8ff), -1);
        lilyPad(g, c.w() * 0.13, base - 10 * c.u(), 60 * c.u());
        lilyPad(g, c.w() * 0.88, water + 40 * c.u(), 44 * c.u());
        // Às vezes tem um amigo ao fundo
        if (random.nextBoolean()) {
            FrogArt.sitting(g, c.w() * 0.88, water + 16 * c.u(), 22 * c.u(), light, Look.random(random).sleepy());
        }
        lilyPad(g, x, base, 170 * c.u());
        g.setColor(alpha(new Color(0x052018), 120));
        g.fill(oval(x + 10 * c.u(), base, s * 1.35, s * 0.24));
        FrogArt.sitting(g, x, base - s * 1.12, s, light, Look.random(random).gazing(-0.7, -0.7));

        fireflies(c, 16, x, base - s, s);
        reeds(c, c.w() * 0.99, 230, 16, 0x04121a);
    }

    /** Chuva, com uma folha de guarda-chuva. */
    private static void rain(Canvas c, Stage stage) {
        Graphics2D g = c.g();
        Random random = c.random();
        double floor = c.h() * stage.ground();
        sky(c, c.h(), 0x5d7f8c, 0x93b3ad, 0xc4d6c0);
        hills(c, floor, 170, 0.8 + random.nextDouble(), 0x6f9688);
        hills(c, floor, 95, 2.6 + random.nextDouble(), 0x4d7a68);
        floor(c, floor, 0x3b6450, 0x24463a);

        double s = stage.s();
        double x = c.w() * stage.x();
        double y = floor - s * 0.85;
        g.setColor(alpha(new Color(0xcfe6e2), 90));
        g.fill(oval(x, floor + s * 0.34, s * 2.4, s * 0.34));
        ripples(c, x, floor + s * 0.36, s * 0.9, new Color(0xe8f6f3));
        Light light = new Light(new Color(0x7fa6a8), 0.2, new Color(0x25414a), new Color(0xe8f6f3), 1);
        FrogArt.sitting(g, x, y, s, light, Look.random(random).sleepy());
        leafUmbrella(g, x, y, s, light);

        g.setStroke(round(2.2 * c.u()));
        double leafY = y - s * 1.3;
        for (int i = 0; i < 230; i++) {
            double dx = random.nextInt(c.w() + 80);
            double dy = random.nextInt(c.h());
            if (Math.abs(dx - x) < s * 1.7 && dy > leafY - s * 0.4 && dy < floor) continue; // a folha protege
            g.setColor(alpha(new Color(0xf0fbff), 50 + random.nextInt(100)));
            g.draw(new Line2D.Double(dx, dy, dx - 7 * c.u(), dy + 24 * c.u()));
        }
        g.setColor(new Color(0xdff4ff));
        for (int side : new int[]{-1, 1}) {
            g.fill(oval(x + side * s * 2.1, leafY + s * 0.5, 4 * c.u(), 7 * c.u()));
            g.fill(oval(x + side * s * 2.1, leafY + s * 1.2, 3 * c.u(), 5 * c.u()));
        }
    }

    /** Virando a noite no computador. */
    private static void desk(Canvas c, Stage stage) {
        Graphics2D g = c.g();
        Random random = c.random();
        double u = c.u();
        double s = stage.s();
        double x = c.w() * stage.x();
        double table = c.h() * stage.ground();
        sky(c, c.h(), 0x14122b, 0x241f45);

        // A janela fica do lado oposto ao sapo
        double windowX = stage.x() > 0.5 ? c.w() * 0.07 : c.w() * 0.67;
        Shape window = new RoundRectangle2D.Double(windowX, c.h() * 0.1, c.w() * 0.26, c.h() * 0.38, 16, 16);
        g.setColor(new Color(0x0b1630));
        g.fill(window);
        for (int i = 0; i < 25; i++) {
            g.setColor(alpha(Color.WHITE, 60 + random.nextInt(150)));
            g.fill(circle(windowX + random.nextDouble() * c.w() * 0.25, c.h() * (0.12 + random.nextDouble() * 0.34),
                    1.5 * u));
        }
        g.setColor(new Color(0x39325f));
        g.setStroke(new BasicStroke((float) (8 * u)));
        g.draw(window);
        g.draw(new Line2D.Double(windowX + c.w() * 0.13, c.h() * 0.1, windowX + c.w() * 0.13, c.h() * 0.48));

        glow(g, x, table - 70 * u, 330 * u, new Color(0x58d6c9), 85);
        Light light = new Light(new Color(0x3b3f7a), 0.28, new Color(0x14122b), new Color(0x9ff5e8), 1);
        FrogArt.bust(g, x, table - s * 0.95, s, light, Look.random(random).gazing(0, 0.9));
        floor(c, table, 0x6b4a5e, 0x35233a);
        g.setColor(alpha(new Color(0x9ff5e8), 70));
        g.fill(oval(x, table + 6 * u, s * 1.7, 14 * u));

        // O notebook, visto por trás, fica na frente do sapo
        g.setPaint(new GradientPaint(0, (float) (table - s), new Color(0x8d93b8), 0, (float) table,
                new Color(0x565c86)));
        g.fill(new RoundRectangle2D.Double(x - s * 1.18, table - s, s * 2.36, s * 1.02, 18 * u, 18 * u));
        g.fill(new RoundRectangle2D.Double(x - s * 1.38, table - 6 * u, s * 2.76, 16 * u, 12 * u, 12 * u));
        g.setColor(new Color(0xc9cdea));
        g.fill(circle(x, table - s * 0.5, s * 0.13));
        g.setColor(light.of(FrogArt.GREEN));
        for (int side : new int[]{-1, 1}) {
            for (int toe = -1; toe <= 1; toe++) {
                g.fill(oval(x + side * s * 1.24 + toe * 9 * u, table - 9 * u, 7 * u, 9 * u));
            }
        }
        // Caneca e livros não passam da borda em imagens estreitas
        mug(g, Math.min(x + s * 2.3, c.w() - 90 * u), table, u);
        double books = Math.max(x - s * 3.3, 16 * u);
        g.setColor(new Color(0xd8c9a0));
        g.fill(new RoundRectangle2D.Double(books, table - 8 * u, 130 * u, 18 * u, 4, 4));
        g.setColor(new Color(0x6fa8c9));
        g.fill(new RoundRectangle2D.Double(books + 9 * u, table - 24 * u, 112 * u, 17 * u, 4, 4));
    }

    /** Manhã de neblina, espiando entre as folhagens. */
    private static void morning(Canvas c, Stage stage) {
        Graphics2D g = c.g();
        Random random = c.random();
        double floor = c.h() * stage.ground();
        double sun = c.w() * (0.2 + random.nextDouble() * 0.6);
        sky(c, floor, 0x8fc7c4, 0xd8e7c4, 0xfbeec1);
        glow(g, sun, c.h() * 0.25, 220 * c.u(), new Color(0xfffbe0), 220);
        hills(c, floor, 150, 1.7 + random.nextDouble(), 0x9fc4a8);
        mist(c, floor - 90 * c.u());
        hills(c, floor, 80, 4.1 + random.nextDouble(), 0x6a9e86);
        mist(c, floor - 30 * c.u());
        floor(c, floor, 0x4f8a6a, 0x23503f);

        double s = stage.s();
        double x = c.w() * stage.x();
        Light light = new Light(new Color(0xd8e7c4), 0.18, new Color(0x23503f), new Color(0xfff3b0),
                sun > x ? -1 : 1);
        for (int i = -3; i <= 3; i++) {
            bigLeaf(g, x + i * s * 0.55, floor + 20 * c.u(), s * (1.7 + random.nextDouble() * 0.5), i * 0.36,
                    i % 2 == 0 ? 0x2f6b45 : 0x3d7f4e);
        }
        FrogArt.bust(g, x, floor - s * 0.95, s, light, Look.random(random));
        // Folhas da frente escondem a parte de baixo dele
        for (int side : new int[]{-1, 1}) {
            bigLeaf(g, x + side * s * 0.5, floor + s * 0.6, s * 1.7, side * 1.15, 0x23503f);
            bigLeaf(g, x + side * s * 1.5, floor + s * 0.8, s * 2.1, side * 0.45, 0x1b4234);
        }
        g.setColor(alpha(Color.WHITE, 150));
        for (int i = 0; i < 30; i++) {
            g.fill(circle(x + random.nextGaussian() * s * 1.6, floor - random.nextDouble() * s * 0.6,
                    (1 + random.nextDouble() * 2.5) * c.u()));
        }
    }

    /** Sentado num cogumelo, na floresta ao anoitecer. */
    private static void mushrooms(Canvas c, Stage stage) {
        Graphics2D g = c.g();
        Random random = c.random();
        double cap = c.h() * stage.ground();
        double floor = cap + stage.s() * 1.3;
        sky(c, floor, 0x1c1838, 0x3b2f5e, 0x6d4a78);
        for (int i = 0; i < 11; i++) { // troncos ao fundo, mais claros quanto mais longe
            double tx = random.nextDouble() * c.w();
            double tw = (14 + random.nextDouble() * 40) * c.u();
            g.setColor(blend(new Color(0x231b3d), new Color(0x4a3566), random.nextDouble()));
            g.fill(new Rectangle2D.Double(tx, 0, tw, floor));
        }
        glow(g, c.w() * stage.x(), cap - stage.s(), 260 * c.u(), new Color(0xf6a5c0), 80);
        floor(c, floor, 0x2b2346, 0x120f24);

        double s = stage.s();
        double x = c.w() * stage.x();
        mushroom(g, x - s * 2.6, floor, s * 0.8, s * 1.0, 0x8e5aa8);
        mushroom(g, x + s * 2.4, floor, s * 1.1, s * 1.9, 0x4f8f9a);
        mushroom(g, x + s * 3.4, floor, s * 0.6, s * 0.8, 0xc4546a);
        mushroom(g, x, floor, s * 1.7, floor - cap, 0xd9605f);
        g.setColor(alpha(Color.BLACK, 60));
        g.fill(oval(x, cap, s * 1.2, s * 0.18));
        Light light = new Light(new Color(0x6d4a78), 0.25, new Color(0x1c1838), new Color(0xffc2d9), -1);
        FrogArt.sitting(g, x, cap - s * 1.12, s, light, Look.random(random));

        for (int i = 0; i < 30; i++) {
            double px = random.nextDouble() * c.w();
            double py = random.nextDouble() * floor;
            if (Math.abs(px - x) < s * 1.4 && Math.abs(py - (cap - s)) < s * 1.3) continue;
            glow(g, px, py, 12 * c.u(), new Color(0xffd9ec), 110);
            g.setColor(new Color(0xfff0f7));
            g.fill(circle(px, py, 2 * c.u()));
        }
    }

    /** Marshmallow na fogueira. */
    private static void campfire(Canvas c, Stage stage) {
        Graphics2D g = c.g();
        Random random = c.random();
        double floor = c.h() * stage.ground();
        sky(c, floor, 0x0b1028, 0x1d2350, 0x45396b);
        stars(c, 130, floor * 0.7);
        hills(c, floor, 140, 0.5 + random.nextDouble(), 0x1a1d40);
        for (int i = 0; i < 16; i++) {
            pine(g, random.nextDouble() * c.w(), floor, (70 + random.nextDouble() * 110) * c.u(), 0x11132c);
        }
        floor(c, floor, 0x3a2a44, 0x140f20);

        double s = stage.s();
        double x = c.w() * stage.x();
        int fireSide = stage.x() > 0.5 ? -1 : 1;
        double fire = x + fireSide * s * 2.4;
        glow(g, fire, floor - s * 0.5, s * 4, new Color(0xff9a3c), 120);
        g.setColor(alpha(Color.BLACK, 80));
        g.fill(oval(x, floor, s * 1.4, s * 0.2));
        Light light = new Light(new Color(0x7a3f4a), 0.2, new Color(0x0b1028), new Color(0xffb25a), -fireSide);
        FrogArt.sitting(g, x, floor - s * 1.12, s, light, Look.random(random).gazing(fireSide, 0.2));

        // O graveto sai da pata e termina sobre o fogo
        double tipX = fire - fireSide * s * 0.2;
        double tipY = floor - s * 1.25;
        g.setColor(new Color(0x8a5a3a));
        g.setStroke(round(5 * c.u()));
        g.draw(new Line2D.Double(x + fireSide * s * 0.55, floor - s * 0.25, tipX, tipY));
        g.setColor(new Color(0xfff1dc));
        g.fill(new RoundRectangle2D.Double(tipX - s * 0.16, tipY - s * 0.14, s * 0.34, s * 0.27, s * 0.14, s * 0.14));

        g.setColor(new Color(0x5a3626));
        g.setStroke(round(14 * c.u()));
        g.draw(new Line2D.Double(fire - s * 0.7, floor - s * 0.05, fire + s * 0.7, floor + s * 0.12));
        g.draw(new Line2D.Double(fire - s * 0.7, floor + s * 0.12, fire + s * 0.7, floor - s * 0.05));
        flame(g, fire, floor, s * 0.62, s * 1.15, new Color(0xff7a3c));
        flame(g, fire - s * 0.06, floor, s * 0.4, s * 0.8, new Color(0xffb83c));
        flame(g, fire + s * 0.03, floor, s * 0.2, s * 0.45, new Color(0xfff0a0));
        for (int i = 0; i < 22; i++) {
            g.setColor(alpha(new Color(0xffc46b), 80 + random.nextInt(170)));
            g.fill(circle(fire + random.nextGaussian() * s * 0.45, floor - s * (1.1 + random.nextDouble() * 2),
                    (1 + random.nextDouble() * 2) * c.u()));
        }
    }

    // ---------- Elementos ----------

    private static void sky(Canvas c, double bottom, int... colors) {
        float[] stops = new float[colors.length];
        Color[] tones = new Color[colors.length];
        for (int i = 0; i < colors.length; i++) {
            stops[i] = (float) i / (colors.length - 1);
            tones[i] = new Color(colors[i]);
        }
        c.g().setPaint(new LinearGradientPaint(0, 0, 0, (float) bottom, stops, tones));
        c.g().fillRect(0, 0, c.w(), c.h());
    }

    private static void floor(Canvas c, double top, int near, int far) {
        c.g().setPaint(new GradientPaint(0, (float) top, new Color(near), 0, c.h(), new Color(far)));
        c.g().fill(new Rectangle2D.Double(0, top, c.w(), c.h() - top));
    }

    private static void hills(Canvas c, double base, double amplitude, double phase, int color) {
        double height = amplitude * c.u();
        Path2D path = new Path2D.Double();
        path.moveTo(0, base + 2);
        for (int x = 0; x <= c.w() + 10; x += 10) {
            double t = x * 4.8 / c.w();
            path.lineTo(x, base - Math.abs(Math.sin(phase + t)) * height - Math.sin(t * 2.8 + phase) * height * 0.2);
        }
        path.lineTo(c.w(), base + 2);
        path.closePath();
        c.g().setColor(new Color(color));
        c.g().fill(path);
    }

    private static void glow(Graphics2D g, double x, double y, double radius, Color color, int strength) {
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) radius, new float[]{0, 1},
                new Color[]{alpha(color, strength), alpha(color, 0)}));
        g.fill(circle(x, y, radius));
    }

    private static void stars(Canvas c, int count, double bottom) {
        for (int i = 0; i < count; i++) {
            c.g().setColor(alpha(Color.WHITE, 40 + c.random().nextInt(150)));
            c.g().fill(circle(c.random().nextInt(c.w()), c.random().nextDouble() * bottom, 1.3 * c.u()));
        }
    }

    /** Brilhos na água, concentrados embaixo do sol ou da lua. */
    private static void glints(Canvas c, double x, double water, int count, Color color) {
        for (int i = 0; i < count; i++) {
            double width = (18 + c.random().nextDouble() * 55) * c.u();
            double y = water + c.random().nextDouble() * (c.h() - water);
            c.g().setColor(alpha(color, 20 + c.random().nextInt(55)));
            c.g().fill(new RoundRectangle2D.Double(x + c.random().nextGaussian() * 55 * c.u() - width / 2, y,
                    width, 3.5 * c.u(), 4, 4));
        }
    }

    private static void ripples(Canvas c, double x, double y, double s, Color color) {
        c.g().setStroke(round(3 * c.u()));
        for (int i = 1; i <= 3; i++) {
            c.g().setColor(alpha(color, 150 - i * 38));
            c.g().draw(oval(x, y, s * (1.05 + i * 0.42), s * (0.16 + i * 0.08)));
        }
    }

    /** Taboas em primeiro plano, nascendo na borda de baixo. */
    private static void reeds(Canvas c, double x, double size, int count, int color) {
        Graphics2D g = c.g();
        double u = c.u();
        double base = c.h() + 10;
        g.setColor(new Color(color));
        for (int i = 0; i < count; i++) {
            double bx = x + c.random().nextGaussian() * 30 * u;
            double height = size * u * (0.5 + c.random().nextDouble() * 0.6);
            double lean = (c.random().nextDouble() - 0.5) * height * 0.5;
            Path2D blade = new Path2D.Double();
            blade.moveTo(bx - 6 * u, base);
            blade.quadTo(bx - 3 * u + lean * 0.3, base - height * 0.6, bx + lean, base - height);
            blade.quadTo(bx + 4 * u + lean * 0.3, base - height * 0.6, bx + 7 * u, base);
            blade.closePath();
            g.fill(blade);
            if (i % 4 == 0) {
                g.fill(new RoundRectangle2D.Double(bx + lean - 7 * u, base - height - 6 * u, 14 * u, 52 * u,
                        14 * u, 14 * u));
            }
        }
    }

    private static void lilyPad(Graphics2D g, double x, double y, double radius) {
        g.setColor(alpha(Color.BLACK, 70));
        g.fill(oval(x, y + radius * 0.05, radius, radius * 0.27));
        g.setColor(new Color(0x1c5c4a));
        g.fill(new Arc2D.Double(x - radius, y - radius * 0.27, radius * 2, radius * 0.54, 300, 335, Arc2D.PIE));
        g.setColor(new Color(0x2a7a5c));
        g.fill(new Arc2D.Double(x - radius * 0.86, y - radius * 0.22, radius * 1.72, radius * 0.42,
                300, 335, Arc2D.PIE));
    }

    private static void fireflies(Canvas c, int count, double frogX, double frogY, double s) {
        for (int i = 0; i < count; i++) {
            double x = c.random().nextInt(c.w());
            double y = c.h() * (0.3 + c.random().nextDouble() * 0.5);
            if (Math.abs(x - frogX) < s * 1.5 && Math.abs(y - frogY) < s * 1.4) continue;
            glow(c.g(), x, y, 18 * c.u(), new Color(0xfff3a0), 120);
            c.g().setColor(new Color(0xfffbd0));
            c.g().fill(circle(x, y, 2.6 * c.u()));
        }
    }

    private static void leafUmbrella(Graphics2D g, double x, double y, double s, Light light) {
        g.setColor(new Color(0x2f6b45));
        g.setStroke(round(s * 0.12));
        g.draw(new QuadCurve2D.Double(x + s * 0.98, y + s * 0.62, x + s * 1.25, y - s * 0.5,
                x + s * 0.3, y - s * 1.5));
        double top = y - s * 1.3;
        Path2D leaf = new Path2D.Double();
        leaf.moveTo(x - s * 2.1, top + s * 0.25);
        leaf.curveTo(x - s * 1.5, top - s * 1.15, x + s * 1.2, top - s * 1.25, x + s * 2.1, top + s * 0.05);
        leaf.curveTo(x + s * 1.1, top - s * 0.3, x - s, top - s * 0.2, x - s * 2.1, top + s * 0.25);
        g.setPaint(new GradientPaint(0, (float) (top - s), new Color(0x6fae55), 0, (float) (top + s * 0.2),
                new Color(0x2f6b45)));
        g.fill(leaf);
        g.setColor(alpha(new Color(0xc9e59a), 150));
        g.setStroke(round(s * 0.035));
        g.draw(new QuadCurve2D.Double(x - s * 2, top + s * 0.2, x, top - s * 1.05, x + s * 2, top + s * 0.04));
        // Os dedos em volta do cabo
        g.setColor(light.of(FrogArt.GREEN));
        for (int toe = -1; toe <= 1; toe++) {
            g.fill(oval(x + s * 0.98 + toe * s * 0.035, y + s * (0.62 + toe * 0.155), s * 0.107, s * 0.095));
        }
    }

    /** Folha larga e pontuda saindo de {@code x, y}, inclinada de {@code angle} radianos. */
    private static void bigLeaf(Graphics2D g0, double x, double y, double length, double angle, int color) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);
        g.rotate(angle);
        Path2D leaf = new Path2D.Double();
        leaf.moveTo(0, 0);
        leaf.curveTo(-length * 0.36, -length * 0.3, -length * 0.22, -length * 0.82, 0, -length);
        leaf.curveTo(length * 0.22, -length * 0.82, length * 0.36, -length * 0.3, 0, 0);
        g.setColor(new Color(color));
        g.fill(leaf);
        g.setColor(alpha(new Color(0xc9e59a), 60));
        g.setStroke(round(length * 0.015));
        g.draw(new Line2D.Double(0, 0, 0, -length * 0.85));
        g.dispose();
    }

    private static void mist(Canvas c, double y) {
        double height = 70 * c.u();
        c.g().setPaint(new LinearGradientPaint(0, (float) (y - height), 0, (float) (y + height),
                new float[]{0, 0.5f, 1},
                new Color[]{alpha(Color.WHITE, 0), alpha(Color.WHITE, 120), alpha(Color.WHITE, 0)}));
        c.g().fill(new Rectangle2D.Double(0, y - height, c.w(), height * 2));
    }

    private static void mushroom(Graphics2D g, double x, double floor, double radius, double height, int color) {
        double top = floor - height;
        g.setPaint(new GradientPaint((float) (x - radius), 0, new Color(0xf2e3d0), (float) (x + radius), 0,
                new Color(0xa98fa5)));
        g.fill(new RoundRectangle2D.Double(x - radius * 0.28, top, radius * 0.56, height + 4,
                radius * 0.3, radius * 0.3));
        Color cap = new Color(color);
        g.setPaint(new GradientPaint(0, (float) (top - radius * 0.3), cap, 0, (float) (top + radius * 0.5),
                blend(cap, new Color(0x1c1838), 0.5)));
        Path2D shape = new Path2D.Double();
        shape.moveTo(x - radius, top + radius * 0.3);
        shape.curveTo(x - radius, top - radius * 0.25, x - radius * 0.5, top - radius * 0.15, x, top - radius * 0.15);
        shape.curveTo(x + radius * 0.5, top - radius * 0.15, x + radius, top - radius * 0.25,
                x + radius, top + radius * 0.3);
        shape.quadTo(x, top + radius * 0.6, x - radius, top + radius * 0.3);
        g.fill(shape);
        g.setColor(alpha(new Color(0xfff0f7), 170));
        g.fill(oval(x - radius * 0.55, top + radius * 0.15, radius * 0.14, radius * 0.08));
        g.fill(oval(x + radius * 0.2, top + radius * 0.28, radius * 0.1, radius * 0.06));
        g.fill(oval(x + radius * 0.65, top + radius * 0.08, radius * 0.11, radius * 0.07));
    }

    private static void pine(Graphics2D g, double x, double floor, double height, int color) {
        g.setColor(new Color(color));
        for (int tier = 0; tier < 3; tier++) {
            double base = floor + 2 - tier * height * 0.24;
            double half = height * (0.28 - tier * 0.06);
            g.fill(polygon(new Point2D.Double(x - half, base), new Point2D.Double(x, base - height * 0.52),
                    new Point2D.Double(x + half, base)));
        }
    }

    private static void flame(Graphics2D g, double x, double floor, double radius, double height, Color color) {
        Path2D path = new Path2D.Double();
        path.moveTo(x, floor - height);
        path.curveTo(x + radius * 0.3, floor - height * 0.6, x + radius, floor - height * 0.4, x + radius * 0.7,
                floor - height * 0.12);
        path.quadTo(x, floor + height * 0.12, x - radius * 0.7, floor - height * 0.12);
        path.curveTo(x - radius, floor - height * 0.45, x - radius * 0.2, floor - height * 0.55, x, floor - height);
        g.setColor(color);
        g.fill(path);
    }

    private static void mug(Graphics2D g, double x, double table, double u) {
        g.setColor(new Color(0xe2735b));
        g.fill(new RoundRectangle2D.Double(x, table - 62 * u, 56 * u, 66 * u, 14 * u, 14 * u));
        g.setStroke(new BasicStroke((float) (8 * u)));
        g.draw(oval(x + 58 * u, table - 32 * u, 14 * u, 17 * u));
        g.setColor(alpha(Color.WHITE, 80));
        g.setStroke(round(4 * u));
        for (int i = 0; i < 2; i++) {
            double steam = x + (18 + i * 20) * u;
            g.draw(new CubicCurve2D.Double(steam, table - 72 * u, steam - 12 * u, table - 92 * u,
                    steam + 12 * u, table - 102 * u, steam, table - 124 * u));
        }
    }
}
