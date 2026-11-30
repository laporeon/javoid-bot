package com.laporeon.javoid.helpers;

import net.dv8tion.jda.api.entities.Member;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Random;

public class WelcomeCardGenerator {
    private static final int WIDTH = 1100;
    private static final int HEIGHT = 320;
    private static final int ARC = 36;

    private static final Color PRIMARY = new Color(0xB32DFB);
    private static final Color LIGHT = new Color(0xC13AFC);
    private static final Color INTENSE = new Color(0x8E13F1);
    private static final Color NEON = new Color(0xB417FC);
    private static final Color BORDER_GLOW = new Color(0xF261FC);
    private static final Color VORTEX_GLOW = new Color(0xFB68FF);
    private static final Color DEEP = new Color(0x460183);
    private static final Color SHADOW = new Color(0x23014E);
    private static final Color DARK = new Color(0x050117);

    public byte[] generate(Member member) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        Shape card = new RoundRectangle2D.Double(0, 0, WIDTH, HEIGHT, ARC, ARC);
        g.setClip(card);

        drawBackground(g);
        drawVortex(g);
        drawStars(g);
        drawAvatar(g, member);
        drawTexts(g, member);

        g.setClip(null);
        g.dispose();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private void drawBackground(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, DARK, WIDTH, HEIGHT, SHADOW));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // Soft deep-purple glow behind the avatar
        g.setPaint(new RadialGradientPaint(
                new Point(190, HEIGHT / 2), 330f,
                new float[]{0f, 1f},
                new Color[]{withAlpha(DEEP, 200), withAlpha(DARK, 0)}));
        g.fillRect(0, 0, WIDTH, HEIGHT);
    }

    private void drawVortex(Graphics2D g) {
        int cx = 930;
        int cy = HEIGHT / 2;

        // Core glow
        g.setPaint(new RadialGradientPaint(
                new Point(cx, cy), 260f,
                new float[]{0f, 0.35f, 1f},
                new Color[]{withAlpha(VORTEX_GLOW, 150), withAlpha(INTENSE, 70), withAlpha(DARK, 0)}));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // Spiral arms
        Graphics2D v = (Graphics2D) g.create();
        v.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Color[] arms = {PRIMARY, LIGHT, NEON, BORDER_GLOW};

        for (int arm = 0; arm < 4; arm++) {
            Path2D spiral = new Path2D.Double();
            boolean first = true;
            for (double t = 0; t < 4.2 * Math.PI; t += 0.05) {
                double r = 6 + t * 17;
                double a = t + arm * Math.PI / 2;
                double x = cx + r * Math.cos(a);
                double y = cy + r * 0.62 * Math.sin(a); // flattened for depth
                if (first) {
                    spiral.moveTo(x, y);
                    first = false;
                } else {
                    spiral.lineTo(x, y);
                }
            }
            v.setPaint(withAlpha(arms[arm], 150));
            v.draw(spiral);
        }

        // Concentric rings
        for (int i = 1; i <= 5; i++) {
            int rx = i * 46;
            int ry = (int) (rx * 0.62);
            v.setStroke(new BasicStroke(1.2f));
            v.setColor(withAlpha(i % 2 == 0 ? BORDER_GLOW : INTENSE, 90 - i * 10));
            v.drawOval(cx - rx, cy - ry, rx * 2, ry * 2);
        }
        v.dispose();

        // Bright singularity
        g.setPaint(new RadialGradientPaint(
                new Point(cx, cy), 34f,
                new float[]{0f, 0.5f, 1f},
                new Color[]{Color.WHITE, VORTEX_GLOW, withAlpha(VORTEX_GLOW, 0)}));
        g.fill(new Ellipse2D.Double(cx - 34, cy - 34, 68, 68));
    }

    private void drawStars(Graphics2D g) {
        Random random = new Random(42); // fixed seed: same sky on every card
        for (int i = 0; i < 70; i++) {
            int x = random.nextInt(WIDTH);
            int y = random.nextInt(HEIGHT);
            float size = 1f + random.nextFloat() * 2.2f;
            int alpha = 60 + random.nextInt(140);
            g.setColor(withAlpha(i % 3 == 0 ? BORDER_GLOW : Color.WHITE, alpha));
            g.fill(new Ellipse2D.Double(x, y, size, size));
        }
    }

    private void drawAvatar(Graphics2D g, Member member) {
        int size = 180;
        int x = 60;
        int y = (HEIGHT - size) / 2;

        // Neon halo
        for (int i = 6; i >= 1; i--) {
            g.setColor(withAlpha(BORDER_GLOW, 14));
            g.setStroke(new BasicStroke(8 + i * 5));
            g.drawOval(x, y, size, size);
        }

        BufferedImage avatar = loadAvatar(member);
        Shape circle = new Ellipse2D.Double(x, y, size, size);
        Shape oldClip = g.getClip();
        g.clip(circle);
        if (avatar != null) {
            g.drawImage(avatar, x, y, size, size, null);
        } else {
            drawFallbackAvatar(g, member, x, y, size);
        }
        g.setClip(oldClip);

        g.setPaint(new GradientPaint(x, y, BORDER_GLOW, x + size, y + size, INTENSE));
        g.setStroke(new BasicStroke(6f));
        g.draw(circle);
    }

    private void drawFallbackAvatar(Graphics2D g, Member member, int x, int y, int size) {
        g.setPaint(new GradientPaint(x, y, INTENSE, x + size, y + size, DEEP));
        g.fillRect(x, y, size, size);

        String initial = member.getEffectiveName().substring(0, 1).toUpperCase();
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 90));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(initial,
                x + (size - fm.stringWidth(initial)) / 2,
                y + (size - fm.getHeight()) / 2 + fm.getAscent());
    }

    private BufferedImage loadAvatar(Member member) {
        try {
            return ImageIO.read(URI.create(member.getEffectiveAvatarUrl() + "?size=256").toURL());
        } catch (Exception e) {
            return null;
        }
    }

    private void drawTexts(Graphics2D g, Member member) {
        int x = 290;

        // Badge
        String badge = "ACABOU DE ENTRAR";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        FontMetrics bfm = g.getFontMetrics();
        int badgeW = bfm.stringWidth(badge) + 44;
        RoundRectangle2D pill = new RoundRectangle2D.Double(x, 62, badgeW, 36, 36, 36);
        g.setPaint(new GradientPaint(x, 0, withAlpha(INTENSE, 230), x + badgeW, 0, withAlpha(PRIMARY, 230)));
        g.fill(pill);
        g.setColor(withAlpha(BORDER_GLOW, 200));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(pill);
        g.setColor(Color.WHITE);
        g.drawString(badge, x + 22, 62 + (36 - bfm.getHeight()) / 2 + bfm.getAscent());

        // Display name (shrinks to fit, with glow)
        String name = member.getEffectiveName();
        int maxWidth = 520;
        int fontSize = 56;
        Font font;
        do {
            font = new Font(Font.SANS_SERIF, Font.BOLD, fontSize);
            fontSize -= 2;
        } while (g.getFontMetrics(font).stringWidth(name) > maxWidth && fontSize > 24);
        g.setFont(font);
        for (int i = 3; i >= 1; i--) {
            g.setColor(withAlpha(VORTEX_GLOW, 30));
            g.drawString(name, x - i, 175);
            g.drawString(name, x + i, 175);
        }
        g.setColor(Color.WHITE);
        g.drawString(name, x, 175);

        // Username
        g.setColor(new Color(0xD9B8F5));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24));
        g.drawString("@" + member.getUser().getName(), x, 215);
    }

    private Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}
