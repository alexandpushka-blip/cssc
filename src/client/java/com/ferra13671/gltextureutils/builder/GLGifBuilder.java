package com.ferra13671.gltextureutils.builder;
import tech.templar.world.Path;

import com.ferra13671.gltextureutils.GLGif;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import com.ferra13671.gltextureutils.loader.GifLoader;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.6")
public class GLGifBuilder<T> {
   private String name = null;
   private T path = (T)null;
   private final GifLoader<T> loader;
   private TextureFiltering filtering = null;
   private TextureWrapping wrapping = null;

   public GLGifBuilder(GifLoader<T> loader) {
      this.loader = loader;
   }

   public GLGifBuilder<T> name(String name) {
      this.name = name;
      return this;
   }

   public GLGifBuilder<T> info(T path) {
      this.path = path;
      return this;
   }

   public GLGifBuilder<T> filtering(TextureFiltering filtering) {
      this.filtering = filtering;
      return this;
   }

   public GLGifBuilder<T> wrapping(TextureWrapping wrapping) {
      this.wrapping = wrapping;
      return this;
   }

   public GLGif build() {
      try {
         this.checkArguments();
         GLGif glGif = new GLGif(this.name, this.loader.load(this.path));
         glGif.setFiltering(this.filtering);
         glGif.setWrapping(this.wrapping);
         return glGif;
      } catch (Exception e) {
         throw new UnsupportedOperationException(e);
      }
   }

   private void checkArguments() {
      if (this.name == null) {
         throw new IllegalArgumentException("Name cannot be null.");
      }

      if (this.loader == null) {
         throw new IllegalArgumentException(String.format("Loader in texture '%s' cannot be null.", this.name));
      }

      if (this.path == null) {
         throw new IllegalArgumentException(String.format("Path in texture '%s' cannot be null.", this.name));
      }
   }
}
