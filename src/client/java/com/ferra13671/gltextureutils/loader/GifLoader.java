package com.ferra13671.gltextureutils.loader;

import com.ferra13671.gltextureutils.builder.GLGifBuilder;
import java.io.InputStream;
import java.net.URI;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.6")
public interface GifLoader<T> {
   GifLoader<InputStream> INPUT_STREAM = path -> path;
   GifLoader<URI> URI = path -> path.toURL().openStream();
   GifLoader<FileEntry> FILE_ENTRY = path -> path.pathMode().streamCreateFunction.apply(path.path());

   InputStream load(T var1) throws Exception;

   default GLGifBuilder<T> createGifBuilder() {
      return new GLGifBuilder<>(this);
   }
}
