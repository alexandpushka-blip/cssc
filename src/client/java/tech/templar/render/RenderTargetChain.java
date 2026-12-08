package tech.templar.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.ArrayList;
import java.util.List;

public final class RenderTargetChain {
   public final String name;
   public final boolean singleChannel;
   public final GpuFormat format;
   public final List<RenderTarget> targets = new ArrayList<>(2);
   public RenderTarget scratchTarget;
   public GpuBuffer pingBuffer;
   public GpuBuffer pongBuffer;
   public int cachedWidth;
   public int cachedHeight;
   public float cachedScale = Float.NaN;

   public RenderTargetChain(String name, boolean singleChannel) {
      this(name, singleChannel ? GpuFormat.R8_UNORM : GpuFormat.RGBA8_UNORM);
   }

   public RenderTargetChain(String name, GpuFormat format) {
      this.name = name;
      this.format = format;
      this.singleChannel = format == GpuFormat.R8_UNORM;
   }
}
