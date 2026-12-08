package com.ferra13671.cometrenderer;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.device.GLDevice;
import com.ferra13671.cometrenderer.device.NativeDevice;
import com.ferra13671.cometrenderer.device.SamplerObject;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.shader.GlShader;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import java.awt.Color;
import java.util.List;
import tech.templar.util.render.ActiveUtil;

public final class NativeHooks {
   private static int glErrors;

   private NativeHooks() {
   }

   public static boolean on() {
      return ActiveUtil.active();
   }

   public static GLDevice newDevice() {
      return new NativeDevice();
   }

   public static void attachShader(int var0, GlShader var1) {
      ActiveUtil.attachShader(var0, var1);
   }

   public static void blendFunc(int var0, int var1) {
      ActiveUtil.blend(var0, var1, var0, var1);
   }

   public static void blendFuncSeparate(int var0, int var1, int var2, int var3) {
      ActiveUtil.blend(var0, var1, var2, var3);
   }

   public static void bindSampler(int var0, int var1) {
      ActiveUtil.setSampler(var0, var1);
   }

   public static void draw(GlProgram var0, Object var1, boolean var2, ScissorStack var3) {
      var0.bind();
      ActiveUtil.draw(var0, var1, var2, var3);
      var0.unbind();
   }

   public static void bindNative(GlProgram var0, List<GlUniform> var1) {
      ActiveUtil.bindUniforms(var1);
      var1.clear();
   }

   public static void closeProgram(GlProgram var0) {
      ActiveUtil.closeProgram(var0);
   }

   public static void closeBuffer(GpuBuffer var0) {
      ActiveUtil.closeBuffer(var0);
   }

   public static void deleteBuffers(int var0) {
   }

   public static void deleteFramebuffers(int var0) {
   }

   public static void closeFramebuffer(int var0) {
      ActiveUtil.closeFramebuffer(var0);
   }

   public static boolean uniform(GlUniform var0, Object var1) {
      ActiveUtil.uniformValue(var0, var1);
      return true;
   }

   public static boolean uniform(GlUniform var0, int var1) {
      return uniform(var0, Integer.valueOf(var1));
   }

   public static boolean samplerFiltering(SamplerObject var0, TextureFiltering var1) {
      ActiveUtil.samplerFiltering(var0.getId(), var1.id);
      return true;
   }

   public static boolean samplerWrapping(SamplerObject var0, TextureWrapping var1) {
      ActiveUtil.samplerWrapping(var0.getId(), 0, var1.id);
      ActiveUtil.samplerWrapping(var0.getId(), 1, var1.id);
      return true;
   }

   public static boolean clear(int var0, Color var1, double var2, boolean var4, boolean var5) {
      ActiveUtil.clearFramebuffer(var0, var1, var2, var4, var5);
      return true;
   }
}
