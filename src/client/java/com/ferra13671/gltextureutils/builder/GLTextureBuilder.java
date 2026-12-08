package com.ferra13671.gltextureutils.builder;
import tech.templar.render.core.Texture;

import com.ferra13671.gltextureutils.ColorMode;
import com.ferra13671.gltextureutils.GLTexture;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import com.ferra13671.gltextureutils.loader.TextureLoader;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.6")
public class GLTextureBuilder<T> {
   private String name = null;
   private GLTextureInfo info = null;
   private final TextureLoader<T> loader;
   private ColorMode colorMode = ColorMode.RGBA;
   private TextureFiltering filtering = null;
   private TextureWrapping wrapping = null;

   public GLTextureBuilder(TextureLoader<T> loader) {
      this.loader = loader;
   }

   public GLTextureBuilder<T> name(String name) {
      this.name = name;
      return this;
   }

   public GLTextureBuilder<T> info(T path) {
      return this.info(path, this.colorMode);
   }

   public GLTextureBuilder<T> info(T path, ColorMode colorMode) {
      try {
         this.info = this.loader.load(path, colorMode);
         this.colorMode = colorMode;
         return this;
      } catch (Exception e) {
         throw new UnsupportedOperationException(e);
      }
   }

   public GLTextureBuilder<T> info(int width, int height) {
      return this.info(width, height, this.colorMode);
   }

   public GLTextureBuilder<T> info(int width, int height, ColorMode colorMode) {
      this.info = new GLTextureInfo(null, width, height, false);
      this.colorMode = colorMode;
      return this;
   }

   public GLTextureBuilder<T> colorMode(ColorMode colorMode) {
      this.colorMode = colorMode;
      return this;
   }

   public GLTextureBuilder<T> filtering(TextureFiltering filtering) {
      this.filtering = filtering;
      return this;
   }

   public GLTextureBuilder<T> wrapping(TextureWrapping wrapping) {
      this.wrapping = wrapping;
      return this;
   }

   public GLTexture build() {
      try {
         this.checkArguments();
         GLTexture texture = GLTexture.of(this.name, this.colorMode, this.info);
         texture.setFiltering(this.filtering);
         texture.setWrapping(this.wrapping);
         return texture;
      } catch (Exception e) {
         throw new UnsupportedOperationException(e);
      }
   }

   private void checkArguments() {
      if (this.name == null) {
         throw new IllegalArgumentException("Name cannot be null.");
      }

      if (this.info == null) {
         throw new IllegalArgumentException(String.format("Texture information in texture '%s' cannot be null", this.name));
      }

      if (this.colorMode == null) {
         throw new IllegalArgumentException(String.format("ColorMode in texture '%s' cannot be null.", this.name));
      }
   }

   public static GLTextureBuilder<?> empty() {
      return new GLTextureBuilder(null);
   }
}
