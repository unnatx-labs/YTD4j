import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates native platform icons (PNG, Windows ICO, macOS ICNS) matching src/main/resources/icons/app-logo.svg.
 * Usage: java packaging/GenerateIcons.java
 */
public final class GenerateIcons {

    private static final Color BRAND_RED = new Color(0xE5, 0x39, 0x35);

    public static void main(String[] args) throws IOException {
        Path outDir = Path.of("packaging", "icons");
        Files.createDirectories(outDir);

        byte[] png256 = renderPng(256);
        Files.write(outDir.resolve("ytd4j.png"), png256);

        writeIco(outDir.resolve("ytd4j.ico"), new int[]{16, 32, 48, 64, 128, 256});
        writeIcns(outDir.resolve("ytd4j.icns"));

        System.out.println("Generated platform icons in " + outDir.toAbsolutePath());
    }

    private static byte[] renderPng(int size) throws IOException {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        double scale = size / 64.0;
        g.scale(scale, scale);

        // Rounded brand red square: rect x=4 y=4 w=56 h=56 rx=14
        g.setColor(BRAND_RED);
        g.fill(new RoundRectangle2D.Double(4, 4, 56, 56, 28, 28));

        // White download arrow + tray matching app-logo.svg
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        Path2D arrow = new Path2D.Double();
        arrow.moveTo(32, 16);
        arrow.lineTo(32, 38);
        arrow.moveTo(23, 29);
        arrow.lineTo(32, 38);
        arrow.lineTo(41, 29);
        g.draw(arrow);

        Path2D tray = new Path2D.Double();
        tray.moveTo(18, 46);
        tray.lineTo(46, 46);
        g.draw(tray);

        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    private static void writeIco(Path target, int[] sizes) throws IOException {
        byte[][] images = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            images[i] = renderPng(sizes[i]);
        }

        int headerSize = 6 + (16 * sizes.length);
        int totalSize = headerSize;
        for (byte[] png : images) {
            totalSize += png.length;
        }

        ByteBuffer buf = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN);
        // ICONDIR
        buf.putShort((short) 0); // reserved
        buf.putShort((short) 1); // type = ICO
        buf.putShort((short) sizes.length);

        int offset = headerSize;
        for (int i = 0; i < sizes.length; i++) {
            int s = sizes[i];
            byte dim = (s >= 256) ? 0 : (byte) s;
            buf.put(dim);                  // width
            buf.put(dim);                  // height
            buf.put((byte) 0);             // color palette
            buf.put((byte) 0);             // reserved
            buf.putShort((short) 1);       // color planes
            buf.putShort((short) 32);      // bits per pixel
            buf.putInt(images[i].length);  // bytes in image
            buf.putInt(offset);            // offset from start of file
            offset += images[i].length;
        }

        for (byte[] png : images) {
            buf.put(png);
        }

        Files.write(target, buf.array());
    }

    private static void writeIcns(Path target) throws IOException {
        Map<String, Integer> chunks = new LinkedHashMap<>();
        chunks.put("icp4", 16);
        chunks.put("icp5", 32);
        chunks.put("icp6", 64);
        chunks.put("ic07", 128);
        chunks.put("ic08", 256);
        chunks.put("ic09", 512);

        ByteArrayOutputStream body = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(body);
        for (Map.Entry<String, Integer> entry : chunks.entrySet()) {
            byte[] png = renderPng(entry.getValue());
            dos.write(entry.getKey().getBytes(StandardCharsets.US_ASCII));
            dos.writeInt(8 + png.length);
            dos.write(png);
        }
        dos.flush();
        byte[] bodyBytes = body.toByteArray();

        ByteArrayOutputStream fileOut = new ByteArrayOutputStream();
        DataOutputStream header = new DataOutputStream(fileOut);
        header.write("icns".getBytes(StandardCharsets.US_ASCII));
        header.writeInt(8 + bodyBytes.length);
        header.write(bodyBytes);
        header.flush();

        Files.write(target, fileOut.toByteArray());
    }
}
