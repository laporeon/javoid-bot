package com.laporeon.javoid.helpers;

import net.dv8tion.jda.api.utils.FileUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.util.Random;

public class WelcomeCardGenerator {
    private static final Logger log = LoggerFactory.getLogger(WelcomeCardGenerator.class);
    private static final int AVATAR_TIMEOUT_MS = 8000;

    private static final int WIDTH = 1100;
    private static final int HEIGHT = 320;
    private static final double LOGO_CENTER_X = 945;
    private static final double LOGO_SCALE = 0.27;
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

    // background, logo and stars are identical on every card: draw them once and reuse
    private static volatile BufferedImage staticLayer;

    /**
     * Pays the one-time costs (static layer, font loading, PNG encoder) ahead of the first card.
     * Call it in the background at startup.
     */
    public static void warmUp() {
        try {
            staticLayer();
            BufferedImage tiny = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = tiny.createGraphics();
            enableQuality(g);
            for (int style : new int[]{Font.BOLD, Font.PLAIN}) {
                g.setFont(new Font(Font.SANS_SERIF, style, 20));
                g.drawString("Aa", 0, 8);
            }
            g.dispose();
            ImageIO.write(tiny, "png", new ByteArrayOutputStream());
        } catch (Exception e) {
            log.warn("welcome card warm-up failed", e);
        }
    }

    private static BufferedImage staticLayer() {
        BufferedImage layer = staticLayer;
        if (layer == null) {
            synchronized (WelcomeCardGenerator.class) {
                layer = staticLayer;
                if (layer == null) {
                    layer = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = layer.createGraphics();
                    enableQuality(g);
                    g.setClip(new RoundRectangle2D.Double(0, 0, WIDTH, HEIGHT, ARC, ARC));
                    drawBackground(g);
                    drawLogo(g);
                    drawStars(g);
                    g.dispose();
                    staticLayer = layer;
                }
            }
        }
        return layer;
    }

    private static void enableQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    /** Draws the card and returns it ready to attach to a message. Blocking: call off the gateway thread. */
    public static FileUpload createWelcomeCard(String displayName, String username, String avatarUrl) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        enableQuality(g);

        g.drawImage(staticLayer(), 0, 0, null);
        drawAvatar(g, displayName, avatarUrl);
        drawTexts(g, displayName, username);
        g.dispose();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return FileUpload.fromData(output.toByteArray(), "welcome.png");
    }

    private static void drawBackground(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, DARK, WIDTH, HEIGHT, SHADOW));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // Soft deep-purple glow behind the avatar
        g.setPaint(new RadialGradientPaint(
                new Point(190, HEIGHT / 2), 330f,
                new float[]{0f, 1f},
                new Color[]{withAlpha(DEEP, 200), withAlpha(DARK, 0)}));
        g.fillRect(0, 0, WIDTH, HEIGHT);
    }

    /** The bot's logo: a pair of curly braces around a swirling vortex, drawn in the brand palette. */
    private static void drawLogo(Graphics2D g) {
        Graphics2D l = (Graphics2D) g.create();
        l.translate(LOGO_CENTER_X, HEIGHT / 2.0);
        l.scale(LOGO_SCALE, LOGO_SCALE);
        // from here on, units are logo units centered on (0, 0); the logo spans about -480..480 x -385..385

        // soft glow behind the whole logo
        l.setPaint(new RadialGradientPaint(new Point(0, 0), 620f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{withAlpha(INTENSE, 120), withAlpha(DEEP, 70), withAlpha(DARK, 0)}));
        l.fill(new Ellipse2D.Double(-620, -620, 1240, 1240));

        drawVortexBlades(l);
        drawBrace(l, false);
        drawBrace(l, true);
        l.dispose();
    }

    private static void drawVortexBlades(Graphics2D l) {
        final int blades = 4;
        for (int k = 0; k < blades; k++) {
            double start = k * (2 * Math.PI / blades);
            Path2D blade = new Path2D.Double();

            // crescent: centerline spirals outwards, width swells in the middle and tapers at both ends
            int steps = 60;
            for (int i = 0; i <= steps; i++) {
                double u = i / (double) steps;
                double angle = start + u * Math.PI * 1.05;
                double radius = 125 + u * 130 + 27 * Math.sin(Math.PI * u);
                double x = radius * Math.cos(angle), y = radius * Math.sin(angle);
                if (i == 0) blade.moveTo(x, y); else blade.lineTo(x, y);
            }
            for (int i = steps; i >= 0; i--) {
                double u = i / (double) steps;
                double angle = start + u * Math.PI * 1.05;
                double radius = 125 + u * 130 - 27 * Math.sin(Math.PI * u);
                blade.lineTo(radius * Math.cos(angle), radius * Math.sin(angle));
            }
            blade.closePath();

            // glow
            for (int w = 4; w >= 1; w--) {
                l.setColor(withAlpha(VORTEX_GLOW, 22));
                l.setStroke(new BasicStroke(w * 9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                l.draw(blade);
            }
            l.setPaint(new RadialGradientPaint(new Point(0, 0), 290f,
                    new float[]{0.3f, 0.7f, 1f},
                    new Color[]{withAlpha(VORTEX_GLOW, 245), withAlpha(PRIMARY, 220), withAlpha(INTENSE, 150)}));
            l.fill(blade);
        }

        // the dark core
        l.setPaint(new RadialGradientPaint(new Point(0, 0), 140f,
                new float[]{0f, 0.82f, 1f},
                new Color[]{DARK, DARK, withAlpha(DARK, 0)}));
        l.fill(new Ellipse2D.Double(-140, -140, 280, 280));
    }

    private static void drawBrace(Graphics2D l, boolean right) {
        Path2D top = new Path2D.Double();
        // outer edge, top arm to the tip
        top.moveTo(-154, -385);
        top.lineTo(-295, -385);
        top.quadTo(-385, -385, -385, -295);
        top.lineTo(-385, -130);
        top.quadTo(-385, -45, -482, 0);

        Path2D brace = new Path2D.Double(top);
        // mirror the upper half to build the lower one
        brace.quadTo(-385, 45, -385, 130);
        brace.lineTo(-385, 295);
        brace.quadTo(-385, 385, -295, 385);
        brace.lineTo(-154, 385);
        brace.lineTo(-182, 300);
        // inner edge, bottom to top
        brace.lineTo(-237, 300);
        brace.quadTo(-282, 300, -282, 255);
        brace.lineTo(-282, 100);
        brace.quadTo(-282, 45, -382, 0);
        brace.quadTo(-282, -45, -282, -100);
        brace.lineTo(-282, -255);
        brace.quadTo(-282, -300, -237, -300);
        brace.lineTo(-182, -300);
        brace.closePath();

        Shape shape = right ? java.awt.geom.AffineTransform.getScaleInstance(-1, 1).createTransformedShape(brace) : brace;

        // neon halo
        for (int w = 5; w >= 1; w--) {
            l.setColor(withAlpha(BORDER_GLOW, 20));
            l.setStroke(new BasicStroke(w * 14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            l.draw(shape);
        }
        l.setPaint(new GradientPaint(0, -385, LIGHT, 0, 385, INTENSE));
        l.fill(shape);
        l.setColor(withAlpha(BORDER_GLOW, 200));
        l.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        l.draw(shape);
    }

    private static void drawStars(Graphics2D g) {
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

    private static void drawAvatar(Graphics2D g, String displayName, String avatarUrl) {
        int size = 180;
        int x = 60;
        int y = (HEIGHT - size) / 2;

        // Neon halo
        for (int i = 6; i >= 1; i--) {
            g.setColor(withAlpha(BORDER_GLOW, 14));
            g.setStroke(new BasicStroke(8 + i * 5));
            g.drawOval(x, y, size, size);
        }

        BufferedImage avatar = loadAvatar(avatarUrl);
        Shape circle = new Ellipse2D.Double(x, y, size, size);
        Shape oldClip = g.getClip();
        g.clip(circle);
        if (avatar != null) {
            g.drawImage(avatar, x, y, size, size, null);
        } else {
            drawFallbackAvatar(g, displayName, x, y, size);
        }
        g.setClip(oldClip);

        g.setPaint(new GradientPaint(x, y, BORDER_GLOW, x + size, y + size, INTENSE));
        g.setStroke(new BasicStroke(6f));
        g.draw(circle);
    }

    private static void drawFallbackAvatar(Graphics2D g, String displayName, int x, int y, int size) {
        g.setPaint(new GradientPaint(x, y, INTENSE, x + size, y + size, DEEP));
        g.fillRect(x, y, size, size);

        String initial = displayName.substring(0, 1).toUpperCase();
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 90));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(initial,
                x + (size - fm.stringWidth(initial)) / 2,
                y + (size - fm.getHeight()) / 2 + fm.getAscent());
    }

    /** Downloads the avatar with timeouts; null falls back to the drawn initial. */
    private static BufferedImage loadAvatar(String avatarUrl) {
        try {
            URLConnection connection = URI.create(avatarUrl).toURL().openConnection();
            connection.setConnectTimeout(AVATAR_TIMEOUT_MS);
            connection.setReadTimeout(AVATAR_TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", "DiscordBot (javoid, 1.0)");
            try (InputStream in = connection.getInputStream()) {
                return ImageIO.read(in);
            }
        } catch (Exception e) {
            log.warn("could not load avatar, using fallback", e);
            return null;
        }
    }

    private static void drawTexts(Graphics2D g, String displayName, String username) {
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
        String name = displayName;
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
        g.drawString("@" + username, x, 215);
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}
