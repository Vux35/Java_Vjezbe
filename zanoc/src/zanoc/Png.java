package zanoc;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/** Writes PNG files: 8-bit grey, 8-bit RGB or 16-bit grey. */
final class Png {
    private Png() {
    }

    static void grey(Path file, int w, int h, byte[] pixels) throws IOException {
        write(file, w, h, 0, 8, pixels, 1);
    }

    static void rgb(Path file, int w, int h, byte[] pixels) throws IOException {
        write(file, w, h, 2, 8, pixels, 3);
    }

    static void grey16(Path file, int w, int h, short[] values) throws IOException {
        byte[] raw = new byte[values.length * 2];
        for (int i = 0; i < values.length; i++) {
            raw[i * 2] = (byte) (values[i] >>> 8);
            raw[i * 2 + 1] = (byte) values[i];
        }
        write(file, w, h, 0, 16, raw, 2);
    }

    private static void write(Path file, int w, int h, int colour, int depth, byte[] px, int bpp) throws IOException {
        int stride = w * bpp;
        byte[] raw = new byte[(stride + 1) * h];
        // Paeth filter on every row: a good default for smooth maps.
        for (int y = 0; y < h; y++) {
            int out = y * (stride + 1);
            raw[out] = 4;
            for (int x = 0; x < stride; x++) {
                int cur = px[y * stride + x] & 255;
                int left = x >= bpp ? px[y * stride + x - bpp] & 255 : 0;
                int up = y > 0 ? px[(y - 1) * stride + x] & 255 : 0;
                int diag = x >= bpp && y > 0 ? px[(y - 1) * stride + x - bpp] & 255 : 0;
                int p = left + up - diag;
                int pa = Math.abs(p - left), pb = Math.abs(p - up), pc = Math.abs(p - diag);
                int predict = pa <= pb && pa <= pc ? left : pb <= pc ? up : diag;
                raw[out + 1 + x] = (byte) (cur - predict);
            }
        }
        Deflater z = new Deflater(9);
        z.setInput(raw);
        z.finish();
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        while (!z.finished()) packed.write(buf, 0, z.deflate(buf));
        z.end();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.write(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        DataOutputStream hd = new DataOutputStream(head);
        hd.writeInt(w);
        hd.writeInt(h);
        hd.write(new byte[]{(byte) depth, (byte) colour, 0, 0, 0});
        chunk(out, "IHDR", head.toByteArray());
        chunk(out, "IDAT", packed.toByteArray());
        chunk(out, "IEND", new byte[0]);
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.write(file, bytes.toByteArray());
    }

    private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] name = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        out.writeInt(data.length);
        out.write(name);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        out.writeInt((int) crc.getValue());
    }
}
