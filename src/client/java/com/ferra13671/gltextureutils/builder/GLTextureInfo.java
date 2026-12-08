package com.ferra13671.gltextureutils.builder;

import java.nio.ByteBuffer;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "1.6")
public record GLTextureInfo(ByteBuffer pixels, int width, int height, boolean usingStb) {
}
