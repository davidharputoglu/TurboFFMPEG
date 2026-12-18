import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Génère l'icône de l'application (256x256 PNG).
 * Usage : java tools/GenerateIcon.java [fichier.png]
 */
public final class GenerateIcon {

    public static void main(String[] args) throws Exception {
        String out = args.length > 0 ? args[0] : "packaging/icons/turboffmpeg.png";
        int size = 256;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fond arrondi dégradé turquoise -> bleu foncé.
        RoundRectangle2D.Double bg = new RoundRectangle2D.Double(8, 8, size - 16, size - 16, 56, 56);
        g.setPaint(new GradientPaint(0, 0, new Color(0x1FD3C3), size, size, new Color(0x0B4F8A)));
        g.fill(bg);

        // Cercle central.
        g.setColor(new Color(255, 255, 255, 38));
        g.fillOval(48, 48, 160, 160);

        // Bouton "lecture" blanc.
        Path2D.Double play = new Path2D.Double();
        play.moveTo(104, 78);
        play.lineTo(104, 178);
        play.lineTo(186, 128);
        play.closePath();
        g.setColor(Color.WHITE);
        g.fill(play);

        // Barre turquoise en bas (progression).
        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0xFFFFFF));
        g.drawLine(72, 206, 184, 206);
        g.setColor(new Color(0xFFD100));
        g.drawLine(72, 206, 140, 206);

        g.dispose();
        File file = new File(out);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        ImageIO.write(img, "png", file);
        System.out.println("OK " + out);
    }
}
