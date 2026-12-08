package com.ferra13671.gltextureutils;

import java.awt.image.BufferedImage;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "1.7")
public record GLGifFrame(GLTexture texture, BufferedImage image, int delay) {
}
