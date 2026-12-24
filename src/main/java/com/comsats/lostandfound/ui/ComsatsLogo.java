package com.comsats.lostandfound.ui;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * Loads the COMSATS University Islamabad emblem.
 *
 * <p>It first looks on the classpath (when running from the built jar), then
 * in the project folders (when running from source). If the image is missing
 * the header simply shows the university name in text, so the program never
 * crashes because of a missing picture.</p>
 */
public final class ComsatsLogo {

    private static BufferedImage cached;

    private ComsatsLogo() {
    }

    public static JLabel label(int size) {
        BufferedImage logo = load();
        if (logo == null) {
            JLabel fallback = new JLabel("CUI");
            fallback.setFont(Theme.HEADING);
            fallback.setForeground(Theme.PURPLE);
            return fallback;
        }
        Image scaled = logo.getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new JLabel(new ImageIcon(scaled));
    }

    public static BufferedImage load() {
        if (cached != null) {
            return cached;
        }
        try {
            InputStream stream = ComsatsLogo.class.getResourceAsStream("/comsats-logo.png");
            if (stream != null) {
                cached = ImageIO.read(stream);
                return cached;
            }
        } catch (Exception ignored) {
            // fall through to the file locations below
        }

        String[] candidates = {
                "assets/comsats-logo.png",
                "src/main/resources/comsats-logo.png",
                "comsats-logo.png"
        };
        for (String path : candidates) {
            try {
                File file = new File(path);
                if (file.exists()) {
                    cached = ImageIO.read(file);
                    return cached;
                }
            } catch (Exception ignored) {
                // try the next location
            }
        }
        return null;
    }

    /** Window/taskbar icon at a comfortable size, or null if unavailable. */
    public static Image windowIcon() {
        BufferedImage logo = load();
        if (logo == null) {
            return null;
        }
        BufferedImage icon = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(logo, 0, 0, 128, 128, null);
        g.dispose();
        return icon;
    }
}
