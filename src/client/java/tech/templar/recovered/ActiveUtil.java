package tech.templar.recovered;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.shader.GlShader;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import java.awt.Color;
import java.nio.ByteBuffer;
import java.util.List;

/**
 * Compatibility bridge for the patched CometRenderer build shipped in
 * {@code crm-native.jar}: its native hooks were relocated to call
 * {@code tech.templar.recovered.ActiveUtil}. Every method simply forwards to
 * the real implementation in {@link tech.templar.util.render.ActiveUtil}.
 */
public final class ActiveUtil {
   private ActiveUtil() {
   }

   public static boolean active() {
      return tech.templar.util.render.ActiveUtil.active();
   }

   public static int nextId() {
      return tech.templar.util.render.ActiveUtil.nextId();
   }

   public static void allocateBuffer(GpuBuffer buffer, ByteBuffer data) {
      tech.templar.util.render.ActiveUtil.allocateBuffer(buffer, data);
   }

   public static void allocateBuffer(GpuBuffer buffer, int size) {
      tech.templar.util.render.ActiveUtil.allocateBuffer(buffer, size);
   }

   public static void attachFramebuffer(int handle, int texture, boolean depth) {
      tech.templar.util.render.ActiveUtil.attachFramebuffer(handle, texture, depth);
   }

   public static void attachShader(int program, GlShader shader) {
      tech.templar.util.render.ActiveUtil.attachShader(program, shader);
   }

   public static void blend(int sourceColor, int destColor, int sourceAlpha, int destAlpha) {
      tech.templar.util.render.ActiveUtil.blend(sourceColor, destColor, sourceAlpha, destAlpha);
   }

   public static void setSampler(int unit, int sampler) {
      tech.templar.util.render.ActiveUtil.setSampler(unit, sampler);
   }

   public static void draw(GlProgram program, Object mesh, boolean close, ScissorStack scissors) {
      tech.templar.util.render.ActiveUtil.draw(program, mesh, close, scissors);
   }

   public static void bindUniforms(List<GlUniform> uniforms) {
      tech.templar.util.render.ActiveUtil.bindUniforms(uniforms);
   }

   public static void uniformValue(GlUniform uniform, Object value) {
      tech.templar.util.render.ActiveUtil.uniformValue(uniform, value);
   }

   public static void closeProgram(GlProgram program) {
      tech.templar.util.render.ActiveUtil.closeProgram(program);
   }

   public static void closeBuffer(GpuBuffer buffer) {
      tech.templar.util.render.ActiveUtil.closeBuffer(buffer);
   }

   public static void closeFramebuffer(int handle) {
      tech.templar.util.render.ActiveUtil.closeFramebuffer(handle);
   }

   public static void clearFramebuffer(int handle, Color color, double depth, boolean clearColor, boolean clearDepth) {
      tech.templar.util.render.ActiveUtil.clearFramebuffer(handle, color, depth, clearColor, clearDepth);
   }

   public static void samplerFiltering(int sampler, int mode) {
      tech.templar.util.render.ActiveUtil.samplerFiltering(sampler, mode);
   }

   public static void samplerWrapping(int handle, int axis, int glMode) {
      tech.templar.util.render.ActiveUtil.samplerWrapping(handle, axis, glMode);
   }
}