package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.NativeHooks;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.exceptions.impl.NoSuchUniformException;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import java.util.function.BiConsumer;
import lombok.Generated;

public class BufferUniform extends GlUniform {
   private final int bufferIndex;
   private Runnable uploadRunnable = null;

   public BufferUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
      this.bufferIndex = glProgram.getBuffersIndexAmount() + 1;
      glProgram.setBuffersIndexAmount(this.bufferIndex);
   }

   public void set(GpuBuffer gpuBuffer) {
      if (!NativeHooks.uniform(this, gpuBuffer)) {
         this.program.addUpdatedUniform(this);
      }
   }

   public <T> void set(BiConsumer<BufferUniform, T> uploadConsumer, T buffer) {
      if (!NativeHooks.uniform(this, buffer)) {
         this.uploadRunnable = () -> uploadConsumer.accept(this, buffer);
         this.program.addUpdatedUniform(this);
      }
   }

   @Override
   public void upload() {
      if (this.uploadRunnable != null) {
         this.uploadRunnable.run();
      }
   }

   @Generated
   public int getBufferIndex() {
      return this.bufferIndex;
   }
}
