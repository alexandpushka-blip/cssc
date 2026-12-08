package tech.templar.render;

import com.ferra13671.cometrenderer.glsl.uniform.uniforms.BufferUniform;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import java.util.function.BiConsumer;

public class BufferUniformBinder {
   public static final BiConsumer<BufferUniform, GpuBufferSlice> GPU_BUFFER_SLICE = (bufferUniform, gpuBufferSlice) -> {
   };
}
