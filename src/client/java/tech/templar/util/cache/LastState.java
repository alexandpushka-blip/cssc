package tech.templar.util.cache;
import tech.templar.render.core.VertexFormat;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;

public record LastState(
   com.mojang.blaze3d.vertex.VertexFormat format,
   PrimitiveTopology topology,
   GpuFormat colorFormat,
   BlendFunction blend,
   boolean depthTest,
   boolean depthWrite,
   boolean cull
) {
}
