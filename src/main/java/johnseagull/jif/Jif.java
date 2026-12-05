package johnseagull.jif;


import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Jif {
    public interface CodecInterface {
        default void progressNumbers(int p, int pmax) {};
        default void progressText(String m) {};
        default void working(boolean w) {};
        default void canvasUpdate(BufferedImage img) {};
        default void finish() {};
        void error(Exception e, String extra);
    }
    private static final float Kr = 0.299f;
    private static final float Kg = 0.587f;
    private static final float Kb = 0.114f;

    public static List<List<Byte>> yBuffer = new ArrayList<>();
    public static List<List<Byte>> CbBuffer = new ArrayList<>();
    public static List<List<Byte>> CrBuffer = new ArrayList<>();

    public static byte[] encode (
            BufferedImage input,
            int w, int h,
            int SS, boolean aSS,
            int CEE, boolean aCEE,
            int maxRLE,
            CodecInterface tunnel)
    {
        BufferedImage temp = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        tunnel.working(true);
        tunnel.progressText("Preparing...\nClearing working cache");
        yBuffer.clear();
        CrBuffer.clear();
        CbBuffer.clear();
        int p = 0;
        int pmax = ((h * w + (((h / SS) * (w / SS)) * SS)));
        tunnel.progressText("Preparing header...");

        int hrs = 16;
        int vs = h * w;
        int cw = (w + SS - 1) / SS;
        int ch = (h + SS - 1) / SS;
        int cs = cw * ch;
        byte[] buffer = new byte[hrs + vs + (cs * 2)];

        buffer[0] = 0x4a;
        buffer[1] = 0x55;
        buffer[2] = 0x44;
        buffer[3] = 0x04;

        short iw = (short) w;
        short ih = (short) h;
        buffer[4] = (byte) (iw >> 8);
        buffer[5] = (byte) (iw);
        buffer[6] = (byte) (ih >> 8);
        buffer[7] = (byte) (ih);
        buffer[8] = (byte) SS;
        buffer[9] = (byte) CEE;
        buffer[10] = (byte) maxRLE;
        if (aCEE) {
            buffer[11] = (byte) 0x01;
        }
        int pos = 16;

        Graphics c = temp.getGraphics();

        tunnel.progressText("Copying...\nCopying luminance...\nCaching chrominance...");
        for (int y = 0; y < h; y++) {
                int finalY = y;
                List<Byte> CbL = new ArrayList<>();
                List<Byte> CrL = new ArrayList<>();
                List<Byte> yL = new ArrayList<>();
                for (int x = 0; x < w; x++) {
                    int pixel = input.getRGB(x, y);

                    int r = (pixel >> 16) & 0xff;
                    int g = (pixel >> 8) & 0xff;
                    int b = pixel & 0xff;

                    double Yd = Kr * r + Kg * g + Kb * b;
                    int Y = (int) Math.round(Yd);
                    int Cb = (int) Math.round(128 + 0.5 * (b - Yd) / (1 - Kb));
                    int Cr = (int) Math.round(128 + 0.5 * (r - Yd) / (1 - Kr));

                    yL.add((byte) Y);
                    CbL.add((byte) Cb);
                    CrL.add((byte) Cr);

                    buffer[pos++] = (byte) (Y);
                    p++;
                    if (p % 128 == 0) {
                        tunnel.progressNumbers(p, pmax);
                    }

                    int m = (Y << 16) + (Y << 8) + Y;
                    if (y % 8 == 0 && x % 8 == 0) {
                        c.setColor(new Color(m));
                        c.fillRect(x, y, 8, 8);
                    }

                }
                yBuffer.add(yL);
                CbBuffer.add(CbL);
                CrBuffer.add(CrL);

                if (y % 8 == 0) {
                    tunnel.canvasUpdate(temp);
                }
            }

        tunnel.progressText("Copying...\nCopying blue chrominance...");

        for (int j = 0; j < ch; j++) {
            for (int i = 0; i < cw; i++) {
                int X = i * SS;
                int Y = j * SS;
                if (aSS) {
                    int sum = 0, n = 0;
                    for (int y = Y; y < Math.min(Y + SS, h); y++)
                        for (int x = X; x < Math.min(X + SS, w); x++) {
                            sum += CbBuffer.get(y).get(x) & 0xFF;
                            n++;
                        }
                    buffer[pos++] = (byte) Math.round(sum / (float) n);
                } else {
                    buffer[pos++] = CbBuffer.get(Y).get(X);
                }
            }
        }
        tunnel.progressText("Copying...\nCopying red chrominance...");

        for (int j = 0; j < ch; j++) {
            for (int i = 0; i < cw; i++) {
                int X = i * SS;
                int Y = j * SS;
                if (aSS) {
                    int sum = 0;
                    float n = 0;
                    for (int y = Y; y < Math.min(Y + SS, h); y++)
                        for (int x = X; x < Math.min(X + SS, w); x++) {
                            sum += CrBuffer.get(y).get(x) & 0xFF;
                            n++;
                        }
                    buffer[pos++] = (byte) Math.round(sum /n);
                } else {
                    buffer[pos++] = CrBuffer.get(Y).get(X);
                }
            }
        }
        tunnel.progressText("Compressing...");
        boolean doCEE = (CEE != 0);
        tunnel.progressNumbers(-1, 0);


        tunnel.progressText("Compressing...\nPreparing...");
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        for (int i = 0; i < buffer.length; i++) {
            tunnel.progressNumbers(i, buffer.length);

            tunnel.progressText("Compressing...\n" + i + "/" + buffer.length + " Bytes");

            int run = 1;
            if (i > 15) {
                if (!doCEE) {
                    while (i + run < buffer.length && buffer[i + run] == buffer[i] && run < maxRLE) {
                        run++;
                    }
                } else {
                    while (i + run < buffer.length && Math.abs(buffer[i + run] - buffer[i]) <= CEE && run < maxRLE) {
                        run++;
                    }
                }
            }
            if (run >= 3) {
                byte old;
                if (aCEE) {
                    List<Byte> pixels = new ArrayList<>();
                    for (int j = i; j < i + run; j++) {
                        pixels.add(buffer[j]);
                    }
                    long sum = 0;
                    for (Byte b : pixels) {
                        sum += Byte.toUnsignedInt(b);
                    }
                    double avg = (double) sum / pixels.size();
                    old = (byte) avg;
                } else {
                    old = buffer[i];
                }
                output.write((byte) 0xff);
                output.write(old);
                output.write((byte) run);

                i += run - 1;
            } else if (buffer[i] == (byte) 0xff && i>15) {
                output.write((byte) 0xfe);
            } else {
                output.write(buffer[i]);
            }
        }
        try {
            byte[] footer = new byte[36];
            footer[0] = 0x4a;
            footer[1] = 0x45;
            footer[2] = 0x4e;
            footer[3] = 0x44;
            output.write(footer);
        } catch (IOException ex) {
            tunnel.error(ex,"");
        }

        p = pmax;
        tunnel.progressNumbers(p, pmax);
        tunnel.working(false);
        tunnel.progressText("Done");
        tunnel.finish();
        return output.toByteArray();
    }
    public static BufferedImage decode (
            byte[] in,
            CodecInterface tunnel
    ) {
        yBuffer.clear();
        CrBuffer.clear();
        CbBuffer.clear();
        try {
            tunnel.working(true);
            tunnel.progressText("Prepare for decode");
            tunnel.progressText("Image info \nSize: " + in.length + "\nVersion: "+in[3]);

            ByteArrayOutputStream output = new ByteArrayOutputStream();

            for (int i = 0; i < in.length; i++) {
                if (i < 16) { output.write(in[i]); continue; }
                int b = in[i] & 0xFF;
                if (b == 0xFF) {
                    byte v = in[i + 1];
                    int run = in[i + 2] & 0xFF;
                    for (int j = 0; j < run; j++) output.write(v);
                    i += 2;
                } else if (b == 0xFE) {
                    output.write(0xFF);
                } else {
                    output.write(in[i]);
                }
            }
            byte[] buffer = output.toByteArray();
            if (
                buffer[0] == 0x4a &&
                buffer[1] == 0x55 &&
                buffer[2] == 0x44
            ) {
                tunnel.progressText("Checking version");
                if (buffer[3] == 0x04) {
                    System.out.println("found correct format - attempting decode...");
                    int w = (((buffer[4] & 0xFF) << 8) | (buffer[5] & 0xFF));
                    int h = (((buffer[6] & 0xFF) << 8) | (buffer[7] & 0xFF));
                    int q = buffer[8] & 0xff;
                    int c = buffer[9] & 0xFF;
                    System.out.println("using subsample multiplier of " + q);
                    int pos = 16;
                    int cw = (w + q - 1) / q;
                    int ch = (h + q - 1) / q;
                    tunnel.progressText("Copying...\nLuminance data...");
                    byte[] yPlane = new byte[w * h];
                    for (int y = 0; y < h; y++) {
                        System.arraycopy(buffer, pos, yPlane, y * w, w);
                        pos += w;
                        tunnel.progressNumbers(y, h);
                    }
                    tunnel.progressText("Copying...\nBlue chrominance data...");
                    byte[] cbPlane = new byte[cw * ch];
                    for (int j = 0; j < ch; j++) {
                        System.arraycopy(buffer, pos, cbPlane, j * cw, cw);
                        pos += cw;
                        tunnel.progressNumbers(j, ch);
                    }
                    tunnel.progressText("Copying...\nRed chrominance data...");
                    byte[] crPlane = new byte[cw * ch];
                    for (int j = 0; j < ch; j++) {
                        System.arraycopy(buffer, pos, crPlane, j * cw, cw);
                        pos += cw;
                        tunnel.progressNumbers(j, ch);
                    }
                    tunnel.progressText("Decoding...");
                    BufferedImage newImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                    for (int y = 0; y < h; y++) {
                        int cRow = (y / q) * cw;
                        for (int x = 0; x < w; x++) {
                            int Y = yPlane[y * w + x] & 0xFF;
                            int Cb = cbPlane[cRow + x / q] & 0xFF;
                            int Cr = crPlane[cRow + x / q] & 0xFF;

                            int b = Math.clamp(Math.round((Cb - 128) * 2 * (1 - Kb) + Y), 0, 255);
                            int r = Math.clamp(Math.round((Cr - 128) * 2 * (1 - Kr) + Y), 0, 255);
                            int g = Math.clamp(Math.round((Y - (Kb * b) - (Kr * r)) / Kg), 0, 255);

                            newImage.setRGB(x, y, (r << 16) | (g << 8) | b);
                        }
                        tunnel.progressNumbers(y, h);
                        if (y % 8 == 0) tunnel.canvasUpdate(newImage);
                    }
                    tunnel.working(false);
                    tunnel.progressText("Done \nSize: " + w + "x" + h + " Fancy CEE: " + buffer[11] + "\nSubsampling: " + q + " CEE: " + c + "\nMax RLE length: " + (buffer[10] & 0xFF));
                    return newImage;
                } else {
                    tunnel.working(false);
                    tunnel.error(new Exception("Invalid Format"),"\nThe file is encoded in an older version now unsupported");
                }
            } else {
                tunnel.progressText("Invalid Format");
                tunnel.error(new Exception("Invalid Format"),"");
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println(e.getMessage());
            tunnel.error(e,"");
        }
        tunnel.working(false);
        return null;
    }

}
