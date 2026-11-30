package de.mrjulsen.trafficcraft.data.texture.client.decoder;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

public class ArgbDecoder extends TextureDecoder {

    private static final long PNG_SIGNATURE = 0x89504E470D0A1A0AL;
    private static final int PNG_IHDR = 0x49484452;

    @Override
    public NativeImage decodeFile(byte[] bytes) throws IOException {
        return NativeImage.read(new ByteArrayInputStream(bytes));
    }

    @Override
    public NativeImage decodeEmbedded(byte[] bytes, int width, int height) throws IOException {
        ByteBuffer header = ByteBuffer.wrap(bytes);
        boolean valid = bytes.length >= 24
                && header.getLong(0) == PNG_SIGNATURE
                && header.getInt(12) == PNG_IHDR
                && header.getInt(16) == width
                && header.getInt(20) == height;
        if (!valid) throw new IOException("Not a PNG image of size " + width + "x" + height);
        return decodeFile(bytes);
    }

    @Override
    public boolean isVanilla() {
        return true;
    }
}
