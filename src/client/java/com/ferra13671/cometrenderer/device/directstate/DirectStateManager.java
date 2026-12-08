package com.ferra13671.cometrenderer.device.directstate;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.gltextureutils.GlTex;
import java.nio.ByteBuffer;

public interface DirectStateManager {
   int createFramebuffer();

   int createBuffer();

   int createVertexArray();

   int createSampler();

   void attachFramebufferTexture(Framebuffer var1, int var2, GlTex var3);

   void bufferData(GpuBuffer var1, long var2);

   void bufferData(GpuBuffer var1, ByteBuffer var2);

   void bufferStorage(GpuBuffer var1, ByteBuffer var2, int var3);

   void enableVertexAttributeArray(int var1, int var2);

   void vertexAttributeFormat(int var1, int var2, int var3, int var4, boolean var5, int var6);

   void vertexAttributeIntFormat(int var1, int var2, int var3, int var4, int var5);

   void vertexAttributeBinding(int var1, int var2, int var3);
}
