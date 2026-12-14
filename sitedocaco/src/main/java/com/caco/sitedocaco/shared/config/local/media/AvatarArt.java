package com.caco.sitedocaco.shared.config.local.media;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

import static com.caco.sitedocaco.shared.config.local.media.Brush.*;
import com.caco.sitedocaco.shared.config.local.media.FrogArt.Light;
import com.caco.sitedocaco.shared.config.local.media.FrogArt.Look;
import com.caco.sitedocaco.shared.config.local.media.Brush.Palette;

/** Fotos de perfil. */
final class AvatarArt {

    private AvatarArt() {
    }

    /** A maioria é um sapo; o resto, iniciais num fundo colorido ou um padrão simétrico. */
    static BufferedImage draw(int size, String initials, long seed) {
        Random random = random(seed);
        Palette palette = palette(random);
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(image);

        g.setPaint(new GradientPaint(0, 0, palette.mid(), size, size, palette.dark()));
        g.fillRect(0, 0, size, size);
        int kind = random.nextInt(10);
        if (kind < 6) {
            // Um halo da cor de destaque, que também é o contraluz do sapo
            g.setPaint(new RadialGradientPaint(size / 2f, size * 0.5f, size * 0.6f, new float[]{0, 1},
                    new Color[]{alpha(palette.accent(), 110), alpha(palette.accent(), 0)}));
            g.fillRect(0, 0, size, size);
            Light light = new Light(palette.mid(), 0.18, palette.dark(), palette.light(), random.nextBoolean() ? 1 : -1);
            FrogArt.bust(g, size / 2.0, size * 0.66, size * 0.36, light, Look.random(random));
        } else if (CAN_DRAW_TEXT && kind < 8) {
            g.setColor(palette.light());
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size * 2 / 5));
            centered(g, initials, size / 2.0, size / 2.0);
        } else {
            int cell = size / 7;
            int margin = (size - cell * 5) / 2;
            for (int x = 0; x < 3; x++) {
                for (int y = 0; y < 5; y++) {
                    if (random.nextBoolean()) continue;
                    g.setColor(random.nextInt(4) == 0 ? palette.accent() : palette.light());
                    g.fillRect(margin + x * cell, margin + y * cell, cell, cell);
                    g.fillRect(margin + (4 - x) * cell, margin + y * cell, cell, cell);
                }
            }
        }
        g.dispose();
        return image;
    }
}
