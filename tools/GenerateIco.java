import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * Convertit l'icône de l'application (PNG) en icône Windows (.ico) multi-tailles.
 * Usage : java tools/GenerateIco.java [source.png] [turboffmpeg.ico]
 */
public final class GenerateIco {

    private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

    public static void main(String[] args) throws Exception {
        String in = args.length > 0 ? args[0] : "packaging/icons/turboffmpeg.png";
        String out = args.length > 1 ? args[1] : "packaging/icons/turboffmpeg.ico";
        BufferedImage source = ImageIO.read(new File(in));
        if (source == null) {
            throw new IllegalStateException("Image illisible : " + in);
        }

        List<byte[]> pngs = new ArrayList<>();
        for (int size : SIZES) {
            BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(source, 0, 0, size, size, null);
            g.dispose();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(scaled, "png", bytes);
            pngs.add(bytes.toByteArray());
        }

        int count = SIZES.length;
        int offset = 6 + 16 * count;
        ByteBuffer header = ByteBuffer.allocate(offset).order(ByteOrder.LITTLE_ENDIAN);
        header.putShort((short) 0);   // Réservé
        header.putShort((short) 1);   // Type : icône
        header.putShort((short) count);
        for (int i = 0; i < count; i++) {
            int size = SIZES[i];
            byte[] png = pngs.get(i);
            header.put((byte) (size >= 256 ? 0 : size));
            header.put((byte) (size >= 256 ? 0 : size));
            header.put((byte) 0);     // Nombre de couleurs (0 = PNG)
            header.put((byte) 0);     // Réservé
            header.putShort((short) 1);
            header.putShort((short) 32);
            header.putInt(png.length);
            header.putInt(offset);
            offset += png.length;
        }

        File file = new File(out);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (OutputStream os = new FileOutputStream(file)) {
            os.write(header.array());
            for (byte[] png : pngs) {
                os.write(png);
            }
        }
        System.out.println("OK " + out);
    }
}
