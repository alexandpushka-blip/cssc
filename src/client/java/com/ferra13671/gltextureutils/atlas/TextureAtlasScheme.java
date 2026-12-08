package com.ferra13671.gltextureutils.atlas;

import com.ferra13671.gltextureutils.GLTexture;
import java.util.HashMap;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "1.7.4")
public record TextureAtlasScheme(int textureWidth, int textureHeight, HashMap<GLTexture, TexturePos> poses) {
}
