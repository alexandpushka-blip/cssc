package com.ferra13671.gltextureutils;
import tech.templar.util.render.GlStateController;

import com.ferra13671.gltextureutils.controller.GLController;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.0")
public class GLTextureSystem {
   private static final List<GlTex> ALL_TEXTURES = new CopyOnWriteArrayList<>();
   private static GLController glController = new tech.templar.util.render.GlStateController();

   public static void addTexture(GlTex texture) {
      ALL_TEXTURES.add(texture);
   }

   public static void removeTexture(GlTex texture) {
      ALL_TEXTURES.remove(texture);
   }

   public static void close() {
      ALL_TEXTURES.forEach(GlTex::delete);
      ALL_TEXTURES.clear();
   }

   @Generated
   public static void setGlController(GLController glController) {
      GLTextureSystem.glController = glController;
   }

   @Generated
   public static GLController getGlController() {
      return glController;
   }
}
