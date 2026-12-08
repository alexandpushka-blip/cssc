package com.ferra13671.cometrenderer.device;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.device.directstate.DirectStateManager;
import com.ferra13671.cometrenderer.device.vertexformat.VertexFormatManager;
import com.ferra13671.gltextureutils.GlTex;
import java.nio.ByteBuffer;
import tech.templar.util.render.ActiveUtil;

public class NativeDevice extends GLDevice {
   private final DirectStateManager state = new DirectStateManager() {
      @Override
      public int createFramebuffer() {
         return ActiveUtil.nextId();
      }

      @Override
      public int createBuffer() {
         return ActiveUtil.nextId();
      }

      @Override
      public int createVertexArray() {
         return ActiveUtil.nextId();
      }

      @Override
      public int createSampler() {
         return ActiveUtil.nextId();
      }

      @Override
      public void attachFramebufferTexture(Framebuffer var1, int var2, GlTex var3) {
         if (var3 != null) {
            ActiveUtil.attachFramebuffer(var1.getId(), var3.getTexId(), var2 != 36064);
         }
      }

      @Override
      public void bufferData(GpuBuffer var1, long var2) {
         ActiveUtil.allocateBuffer(var1, Math.toIntExact(var2));
      }

      @Override
      public void bufferData(GpuBuffer var1, ByteBuffer var2) {
         ActiveUtil.allocateBuffer(var1, var2);
      }

      @Override
      public void bufferStorage(GpuBuffer var1, ByteBuffer var2, int var3) {
         ActiveUtil.allocateBuffer(var1, var2);
      }

      @Override
      public void enableVertexAttributeArray(int var1, int var2) {
      }

      @Override
      public void vertexAttributeFormat(int var1, int var2, int var3, int var4, boolean var5, int var6) {
      }

      @Override
      public void vertexAttributeIntFormat(int var1, int var2, int var3, int var4, int var5) {
      }

      @Override
      public void vertexAttributeBinding(int var1, int var2, int var3) {
      }
   };
   private final VertexFormatManager formats = (var0, var1) -> {};
   private final MeshBufferManager meshBuffers = (var1, var2) -> this.state.bufferData(var1, var2);

   @Override
   public DirectStateManager getDirectStateManager() {
      return this.state;
   }

   @Override
   public VertexFormatManager getVertexFormatManager() {
      return this.formats;
   }

   @Override
   public MeshBufferManager getMeshBufferManager() {
      return this.meshBuffers;
   }
}
