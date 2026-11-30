package de.mrjulsen.trafficcraft.data.texture.client.decoder;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.ByteArrayInputStream;
import java.io.IOException;

public class MaskDecoder extends TextureDecoder {

    @Override
    public NativeImage decodeFile(byte[] bytes) throws IOException {
        NativeImage image = NativeImage.read(new ByteArrayInputStream(bytes));
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setPixelRGBA(x, y, isVisible(image.getPixelRGBA(x, y)) ? 0xFFFFFFFF : 0);
            }
        }
        return image;
    }

    @Override
    public NativeImage decodeEmbedded(byte[] bytes, int width, int height) throws IOException {
        if (width < 1 || height < 1 || bytes.length != byteCount(width, height)) {
            throw new IOException("Not a mask of size " + width + "x" + height);
        }
        NativeImage image = new NativeImage(width, height, false);
        for (int i = 0; i < width * height; i++) {
            boolean visible = (bytes[i / 8] >> (i % 8) & 1) == 1;
            image.setPixelRGBA(i % width, i / width, visible ? 0xFFFFFFFF : 0);
        }
        return image;
    }

    private static int byteCount(int width, int height) {
        return (int) (((long) width * height + 7) / 8);
    }

    private static boolean isVisible(int abgr) {
        int red = abgr & 0xFF;
        int green = abgr >> 8 & 0xFF;
        int blue = abgr >> 16 & 0xFF;
        int alpha = abgr >>> 24;
        int brightness = (77 * red + 150 * green + 29 * blue) >> 8;
        return brightness * alpha / 255 >= 128;
    }




    /*
    public static TextureDefinition.Source.Embedded encode(NativeImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        byte[] bits = new byte[byteCount(width, height)];
        for (int i = 0; i < width * height; i++) {
            if (isVisible(image.getPixelRGBA(i % width, i / width))) {
                bits[i / 8] |= (byte) (1 << (i % 8));
            }
        }
        return new TextureDefinition.Source.Embedded(bits, width, height);
    }

     */
}
