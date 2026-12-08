package tech.templar.util.render;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.shader.GlShader;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import java.awt.Color;
import java.nio.ByteBuffer;
import java.util.List;

public final class ActiveUtil {
   private ActiveUtil() {
   }

   public static boolean active() {
      return CrmRuntime.active();
   }

   public static int nextId() {
      return CrmRuntime.nextId();
   }

   public static void allocateBuffer(GpuBuffer buffer, ByteBuffer data) {
      CrmRuntime.allocateBuffer(buffer, data);
   }

   public static void allocateBuffer(GpuBuffer buffer, int size) {
      CrmRuntime.allocateBuffer(buffer, size);
   }

   public static void attachFramebuffer(int handle, int texture, boolean depth) {
      CrmRuntime.attachFramebuffer(handle, texture, depth);
   }

   public static void attachShader(int program, GlShader shader) {
      CrmRuntime.attachShader(program, shader);
   }

   public static void blend(int sourceColor, int destColor, int sourceAlpha, int destAlpha) {
      CrmRuntime.blend(sourceColor, destColor, sourceAlpha, destAlpha);
   }

   public static void setSampler(int unit, int sampler) {
      CrmRuntime.setSampler(unit, sampler);
   }

   public static void draw(GlProgram program, Object mesh, boolean close, ScissorStack scissors) {
      CrmRuntime.draw(program, mesh, close, scissors);
   }

   public static void bindUniforms(List<GlUniform> uniforms) {
      CrmRuntime.bindUniforms(uniforms);
   }

   public static void uniformValue(GlUniform uniform, Object value) {
      CrmRuntime.uniformValue(uniform, value);
   }

   public static void closeProgram(GlProgram program) {
      CrmRuntime.closeProgram(program);
   }

   public static void closeBuffer(GpuBuffer buffer) {
      CrmRuntime.closeBuffer(buffer);
   }

   public static void closeFramebuffer(int handle) {
      CrmRuntime.closeFramebuffer(handle);
   }

   public static void clearFramebuffer(int handle, Color color, double depth, boolean clearColor, boolean clearDepth) {
      CrmRuntime.clearFramebuffer(handle, color, depth, clearColor, clearDepth);
   }

   public static void samplerFiltering(int sampler, int mode) {
      CrmRuntime.samplerFiltering(sampler, mode);
   }

   public static void samplerWrapping(int handle, int axis, int glMode) {
      CrmRuntime.samplerWrapping(handle, axis, glMode);
   }
}
