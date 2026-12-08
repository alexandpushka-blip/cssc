package com.ferra13671.gltextureutils;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.6")
public record ColorMode(int externalFormatId, int internalFormatId, int pixelSize, int dataType) {
   public static final ColorMode RGB = new ColorMode(6407, 32849, 3, 5121);
   public static final ColorMode RGBA = new ColorMode(6408, 32856, 4, 5121);
   public static final ColorMode DEPTH = new ColorMode(6402, 33191, 1, 5125);
   public static final ColorMode DEPTH_AND_STENCIL = new ColorMode(34041, 35056, 1, 34042);
}
