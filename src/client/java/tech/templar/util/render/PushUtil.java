package tech.templar.util.render;

import com.mojang.blaze3d.textures.GpuTextureView;

public final class PushUtil {
   public static GpuTextureView colorOverride;
   public static GpuTextureView depthOverride;

   public static void push(GpuTextureView color, GpuTextureView depth) {
      colorOverride = color;
      depthOverride = depth;
   }

   public static void pop() {
      colorOverride = null;
      depthOverride = null;
   }

   public static GpuTextureView color(GpuTextureView fallback) {
      return colorOverride != null ? colorOverride : fallback;
   }

   public static GpuTextureView depth(GpuTextureView fallback) {
      return depthOverride != null ? depthOverride : fallback;
   }
}
