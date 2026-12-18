import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Génère les drapeaux PNG (48x36) pour chaque langue.
 * Usage : java tools/GenerateFlags.java dossier1 [dossier2 ...] [--sheet=/chemin/sheet.png]
 */
public final class GenerateFlags {

    private static final int W = 48;
    private static final int H = 36;

    public static void main(String[] args) throws Exception {
        List<File> dirs = new ArrayList<>();
        String sheet = null;
        for (String a : args) {
            if (a.startsWith("--sheet=")) {
                sheet = a.substring("--sheet=".length());
            } else {
                dirs.add(new File(a));
            }
        }
        for (File d : dirs) {
            if (!d.isDirectory() && !d.mkdirs()) {
                throw new IllegalStateException("Impossible de créer " + d);
            }
        }
        List<String> codes = List.of("fr", "en", "pt", "es", "it", "ar", "tr", "az", "kk", "uz", "tk", "ky",
                "tt", "ba", "ug", "crh", "kaa", "cv", "sah");
        List<BufferedImage> images = new ArrayList<>();
        for (String code : codes) {
            BufferedImage img = draw(code);
            images.add(img);
            for (File d : dirs) {
                ImageIO.write(img, "png", new File(d, code + ".png"));
            }
        }
        if (sheet != null) {
            int cols = 5;
            int cell = 110;
            BufferedImage out = new BufferedImage(cols * cell, ((codes.size() + cols - 1) / cols) * cell,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setColor(new Color(0xF0F0F0));
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setColor(Color.BLACK);
            for (int i = 0; i < codes.size(); i++) {
                int x = (i % cols) * cell + 10;
                int y = (i / cols) * cell + 10;
                g.drawImage(images.get(i), x, y, 90, 68, null);
            }
            g.dispose();
            ImageIO.write(out, "png", new File(sheet));
        }
        System.out.println("OK " + codes.size() + " drapeaux");
    }

    private static BufferedImage draw(String code) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        switch (code) {
            case "fr" -> vstripes(g, new Color(0x0055A4), Color.WHITE, new Color(0xEF4135));
            case "it" -> vstripes(g, new Color(0x009246), Color.WHITE, new Color(0xCE2B37));
            case "es" -> {
                fill(g, 0, 0, W, 9, new Color(0xAA151B));
                fill(g, 0, 9, W, 18, new Color(0xF1BF00));
                fill(g, 0, 27, W, 9, new Color(0xAA151B));
                fill(g, 11, 14, 6, 8, new Color(0xAD1519));
                fill(g, 12, 15, 2, 6, new Color(0xF1BF00));
                fill(g, 15, 15, 1, 6, new Color(0xF1BF00));
            }
            case "pt" -> {
                fill(g, 0, 0, 19, H, new Color(0x006600));
                fill(g, 19, 0, 29, H, new Color(0xFF0000));
                circle(g, 19, 18, 8, new Color(0xFFE900));
                circle(g, 19, 18, 6, new Color(0xFF0000));
                circle(g, 19, 18, 4, Color.WHITE);
                circle(g, 19, 18, 2, new Color(0xFF0000));
            }
            case "en" -> {
                fill(g, 0, 0, W, H, new Color(0x012169));
                diag(g, 4.5f, Color.WHITE);
                diag(g, 2.2f, new Color(0xC8102E));
                fill(g, 19, 0, 10, H, Color.WHITE);
                fill(g, 0, 13, W, 10, Color.WHITE);
                fill(g, 21, 0, 6, H, new Color(0xC8102E));
                fill(g, 0, 15, W, 6, new Color(0xC8102E));
            }
            case "ar" -> {
                fill(g, 0, 0, W, H, new Color(0x006C35));
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(9, 13, 39, 13);
                g.drawLine(12, 17, 36, 17);
                g.drawLine(9, 21, 39, 21);
                g.setStroke(new BasicStroke(1.8f));
                g.drawLine(10, 27, 38, 27);
                g.drawLine(10, 27, 13, 24);
                g.drawLine(14, 27, 14, 24);
            }
            case "tr" -> {
                fill(g, 0, 0, W, H, new Color(0xE30A17));
                crescent(g, 20, 18, 10, 8, Color.WHITE, new Color(0xE30A17));
                star(g, 34, 18, 5, 2, 5, Color.WHITE);
            }
            case "az" -> {
                fill(g, 0, 0, W, 12, new Color(0x00B5E2));
                fill(g, 0, 12, W, 12, new Color(0xEF3340));
                fill(g, 0, 24, W, 12, new Color(0x509E2F));
                crescent(g, 19, 18, 6.2, 4.9, Color.WHITE, new Color(0xEF3340));
                star(g, 28, 18, 3.4, 1.4, 8, Color.WHITE);
            }
            case "kk" -> {
                fill(g, 0, 0, W, H, new Color(0x00AFCA));
                Color gold = new Color(0xFEC50C);
                sun(g, 24, 15, 6, 16, 4, gold);
                g.setColor(gold);
                g.fillOval(16, 21, 16, 5);
                g.fillOval(20, 20, 8, 4);
                g.setStroke(new BasicStroke(1.4f));
                g.drawLine(16, 23, 12, 26);
                g.drawLine(32, 23, 36, 26);
            }
            case "uz" -> {
                fill(g, 0, 0, W, 11, new Color(0x0099B5));
                fill(g, 0, 11, W, 1.5f, new Color(0xCE1126));
                fill(g, 0, 12.5f, W, 11, Color.WHITE);
                fill(g, 0, 23.5f, W, 1.5f, new Color(0xCE1126));
                fill(g, 0, 25, W, 11, new Color(0x1EB53A));
                crescent(g, 8.5, 5.5, 4.2, 3.4, Color.WHITE, new Color(0x0099B5));
                for (int i = 0; i < 5; i++) {
                    int col = i % 3;
                    int row = i / 3;
                    star(g, 18 + col * 7 + row * 3, 3 + row * 5, 2, 0.9, 5, Color.WHITE);
                }
            }
            case "tk" -> {
                fill(g, 0, 0, W, H, new Color(0x00843D));
                fill(g, 3, 0, 9, H, new Color(0xD22630));
                for (int i = 0; i < 5; i++) {
                    diamond(g, 7.5, 4 + i * 7, 2.2, Color.WHITE);
                }
                crescent(g, 25, 17, 7, 5.5, Color.WHITE, new Color(0x00843D));
                for (int i = 0; i < 5; i++) {
                    star(g, 33 + (i % 2) * 5, 10 + i * 3.5, 2, 0.9, 5, Color.WHITE);
                }
            }
            case "ky" -> {
                fill(g, 0, 0, W, H, new Color(0xE8112D));
                Color yellow = new Color(0xFFEF00);
                sun(g, 24, 18, 6, 40, 5, yellow);
                circle(g, 24, 18, 5.5, yellow);
                circle(g, 24, 18, 3.6, new Color(0xE8112D));
                circle(g, 24, 18, 2.2, yellow);
                g.setColor(new Color(0xE8112D));
                g.setStroke(new BasicStroke(0.8f));
                g.drawLine(19, 18, 29, 18);
                g.drawLine(24, 13, 24, 23);
            }
            case "tt" -> {
                fill(g, 0, 0, W, 14, new Color(0x009B77));
                fill(g, 0, 14, W, 4, Color.WHITE);
                fill(g, 0, 18, W, 18, new Color(0xED2024));
            }
            case "ba" -> {
                fill(g, 0, 0, W, 12, new Color(0x0059B4));
                fill(g, 0, 12, W, 12, Color.WHITE);
                fill(g, 0, 24, W, 12, new Color(0x2E9F4E));
                Color yellow = new Color(0xFEC50C);
                circle(g, 24, 18, 3, yellow);
                g.setColor(yellow);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 7; i++) {
                    double a = Math.toRadians(i * 360.0 / 7);
                    g.drawLine((int) Math.round(24 + Math.cos(a) * 4), (int) Math.round(18 + Math.sin(a) * 4),
                            (int) Math.round(24 + Math.cos(a) * 8), (int) Math.round(18 + Math.sin(a) * 8));
                }
            }
            case "ug" -> {
                Color blue = new Color(0x4FB0E6);
                fill(g, 0, 0, W, H, blue);
                crescent(g, 21, 18, 9, 7.2, Color.WHITE, blue);
                star(g, 34, 18, 4.6, 1.9, 5, Color.WHITE);
            }
            case "crh" -> {
                Color blue = new Color(0x419BD8);
                fill(g, 0, 0, W, H, blue);
                Color gold = new Color(0xFFD100);
                fill(g, 12, 8, 3, 20, gold);
                fill(g, 6, 8, 16, 3, gold);
                fill(g, 6, 8, 3, 10, gold);
                fill(g, 19, 8, 3, 10, gold);
                fill(g, 10, 26, 8, 2.5f, gold);
            }
            case "kaa" -> {
                Color blue = new Color(0x0072CE);
                fill(g, 0, 0, W, 11, blue);
                fill(g, 0, 11, W, 1.5f, new Color(0xD01E2B));
                fill(g, 0, 12.5f, W, 11, Color.WHITE);
                fill(g, 0, 23.5f, W, 1.5f, new Color(0xD01E2B));
                fill(g, 0, 25, W, 11, new Color(0x009B4C));
                crescent(g, 9, 5.5, 3.6, 2.8, Color.WHITE, blue);
                for (int i = 0; i < 5; i++) {
                    int col = i % 3;
                    int row = i / 3;
                    star(g, 17 + col * 6 + row * 2.5, 3 + row * 4.5, 1.8, 0.8, 5, Color.WHITE);
                }
            }
            case "cv" -> {
                fill(g, 0, 0, W, H, new Color(0xFFD200));
                Color purple = new Color(0x7A1E7A);
                fill(g, 22.5f, 12, 3, 22, purple);
                g.setColor(purple);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(24, 18, 14, 8);
                g.drawLine(24, 18, 34, 8);
                g.drawLine(14, 8, 8, 10);
                g.drawLine(34, 8, 40, 10);
                g.drawLine(16, 23, 10, 26);
                g.drawLine(32, 23, 38, 26);
                g.drawLine(24, 26, 17, 30);
                g.drawLine(24, 26, 31, 30);
            }
            case "sah" -> {
                fill(g, 0, 0, W, H, new Color(0x2C9BD6));
                circle(g, 24, 15, 8, Color.WHITE);
                fill(g, 0, 27, W, 2, Color.WHITE);
                fill(g, 0, 29, W, 2, new Color(0xE8112D));
                fill(g, 0, 31, W, 2, new Color(0x1E9E4A));
                for (int i = 0; i < 7; i++) {
                    diamond(g, 5 + (i % 4) * 3, 4 + (i / 4) * 3.5, 1.4, Color.WHITE);
                }
            }
            default -> {
                fill(g, 0, 0, W, H, new Color(0x888888));
            }
        }
        g.setColor(new Color(0, 0, 0, 40));
        g.drawRect(0, 0, W - 1, H - 1);
        g.dispose();
        return img;
    }

    // ---------- Aides de dessin ----------

    private static void fill(Graphics2D g, double x, double y, double w, double h, Color c) {
        g.setColor(c);
        g.fill(new java.awt.geom.Rectangle2D.Double(x, y, w, h));
    }

    private static void vstripes(Graphics2D g, Color a, Color b, Color c) {
        fill(g, 0, 0, W / 3.0f, H, a);
        fill(g, W / 3.0f, 0, W / 3.0f, H, b);
        fill(g, 2 * W / 3.0f, 0, W / 3.0f, H, c);
    }

    private static void circle(Graphics2D g, double cx, double cy, double r, Color c) {
        g.setColor(c);
        g.fill(new java.awt.geom.Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    private static void crescent(Graphics2D g, double cx, double cy, double rOuter, double rInner, Color color, Color bg) {
        circle(g, cx, cy, rOuter, color);
        circle(g, cx + (rOuter - rInner) * 1.15, cy, rInner, bg);
    }

    private static void star(Graphics2D g, double cx, double cy, double rOuter, double rInner, int points, Color c) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < points * 2; i++) {
            double r = (i % 2 == 0) ? rOuter : rInner;
            double a = -Math.PI / 2 + i * Math.PI / points;
            double x = cx + Math.cos(a) * r;
            double y = cy + Math.sin(a) * r;
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    private static void sun(Graphics2D g, double cx, double cy, double r, int rays, double rayLen, Color c) {
        circle(g, cx, cy, r, c);
        g.setColor(c);
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < rays; i++) {
            double a = 2 * Math.PI * i / rays;
            double x1 = cx + Math.cos(a) * (r + 0.5);
            double y1 = cy + Math.sin(a) * (r + 0.5);
            double x2 = cx + Math.cos(a) * (r + rayLen);
            double y2 = cy + Math.sin(a) * (r + rayLen);
            g.draw(new java.awt.geom.Line2D.Double(x1, y1, x2, y2));
        }
    }

    private static void diamond(Graphics2D g, double cx, double cy, double r, Color c) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx, cy - r);
        p.lineTo(cx + r, cy);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - r, cy);
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    private static void diag(Graphics2D g, float width, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(width));
        g.drawLine(0, 0, W, H);
        g.drawLine(W, 0, 0, H);
    }
}
