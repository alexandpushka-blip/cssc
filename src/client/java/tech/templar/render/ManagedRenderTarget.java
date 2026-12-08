package tech.templar.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;

public final class ManagedRenderTarget extends RenderTarget {
   public ManagedRenderTarget(String text, int value, int value2) {
      super(text, false, GpuFormat.R8_UNORM);
      this.resize(value, value2);
   }

   public void createBuffers(int value3, int value) {
      RenderSystem.assertOnRenderThread();
      GpuDevice gpuDevice = RenderSystem.getDevice();
      int value2 = gpuDevice.getDeviceInfo().limits().maxTextureSize();
      if (value3 > 0 && value > 0 && value3 <= value2 && value <= value2) {
         this.width = value3;
         this.height = value;
         this.colorTexture = gpuDevice.createTexture(() -> this.label + " color", 13, GpuFormat.R8_UNORM, value3, value, 1, 1);
         this.colorTextureView = gpuDevice.createTextureView(this.colorTexture);
      } else {
         throw new IllegalArgumentException("Invalid single-channel framebuffer size " + value3 + "x" + value);
      }
   }
}
