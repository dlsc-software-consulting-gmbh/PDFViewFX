package com.dlsc.pdfviewfx.skins;

import javafx.scene.image.Image;
import org.junit.Test;

import java.awt.image.BufferedImage;

import static org.junit.Assert.assertEquals;

public class PDFViewSkinImageTest {

    @Test
    public void convertsPixelsAndTransparencyFromSubimage() throws Exception {
        BufferedImage source = new BufferedImage(4, 3, BufferedImage.TYPE_INT_ARGB);
        source.setRGB(1, 1, 0xffff0000);
        source.setRGB(2, 1, 0x8000ff00);
        source.setRGB(1, 2, 0x00000000);
        source.setRGB(2, 2, 0xff0000ff);

        Image image = PDFViewSkin.toFXImage(source.getSubimage(1, 1, 2, 2));

        assertEquals(2, (int) image.getWidth());
        assertEquals(2, (int) image.getHeight());
        assertEquals(0xffff0000, image.getPixelReader().getArgb(0, 0));
        assertEquals(0x8000ff00, image.getPixelReader().getArgb(1, 0));
        assertEquals(0x00000000, image.getPixelReader().getArgb(0, 1));
        assertEquals(0xff0000ff, image.getPixelReader().getArgb(1, 1));
    }
}
