package net.tropicraft.block;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.Assert;
import org.junit.Test;

public class BlockTropicraftPlankTest {

    private static final String TEXTURE_ROOT = "/assets/tropicraft/textures/blocks/";

    @Test
    public void mahoganyAndPalmPlanksUseDifferentTextures() throws IOException {
        final BufferedImage palm = readTexture("plank_Palm.png");
        final BufferedImage mahogany = readTexture("plank_Mahogany.png");

        Assert.assertEquals(16, palm.getWidth());
        Assert.assertEquals(16, palm.getHeight());
        Assert.assertEquals(16, mahogany.getWidth());
        Assert.assertEquals(16, mahogany.getHeight());
        Assert.assertFalse(
            "Mahogany Planks must not reuse the Palm Planks texture",
            Arrays.equals(pixels(palm), pixels(mahogany)));
    }

    private static BufferedImage readTexture(final String name) throws IOException {
        final InputStream stream = BlockTropicraftPlankTest.class.getResourceAsStream(TEXTURE_ROOT + name);
        Assert.assertNotNull("Missing texture " + name, stream);
        try (InputStream input = stream) {
            final BufferedImage image = ImageIO.read(input);
            Assert.assertNotNull("Invalid PNG texture " + name, image);
            return image;
        }
    }

    private static int[] pixels(final BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
