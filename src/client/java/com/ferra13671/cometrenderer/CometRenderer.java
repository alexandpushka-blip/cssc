package com.ferra13671.cometrenderer;
import tech.templar.util.render.CrmRuntime;

import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.device.GLDevice;
import com.ferra13671.cometrenderer.device.SamplerObject;
import com.ferra13671.cometrenderer.exceptions.ExceptionManager;
import com.ferra13671.cometrenderer.exceptions.impl.UnsupportedOpenGLVersionException;
import com.ferra13671.cometrenderer.exceptions.impl.WrongGpuBufferTargetException;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.GlProgramSnippet;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import com.ferra13671.cometrenderer.utils.BufferRenderer;
import com.ferra13671.cometrenderer.utils.ColorMask;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.utils.Logger;
import com.ferra13671.cometrenderer.utils.Mesa3DVersion;
import com.ferra13671.cometrenderer.utils.blend.DstFactor;
import com.ferra13671.cometrenderer.utils.blend.SrcFactor;
import com.ferra13671.cometrenderer.utils.stencil.StencilFunction;
import com.ferra13671.cometrenderer.utils.stencil.StencilOp;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.mesh.IMesh;
import com.ferra13671.cometrenderer.vertex.mesh.IMeshBuilder;
import com.ferra13671.cometrenderer.vertex.mesh.Mesh;
import java.util.function.Consumer;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.1")
public final class CometRenderer {
   @API(status = Status.STABLE, since = "1.9")
   private static final Registry registry = new Registry();
   @API(status = Status.STABLE, since = "1.9")
   private static final Config config = new Config();
   @API(status = Status.MAINTAINED, since = "2.5")
   private static final ShaderColor shaderColor = new ShaderColor();
   @API(status = Status.STABLE, since = "1.1")
   private static final GlProgramSnippet colorSnippet = CometLoaders.IN_JAR.createProgramBuilder().uniform("shaderColor", UniformType.VEC4).buildSnippet();
   @API(status = Status.STABLE, since = "2.6")
   private static GlProgram currentProgram;
   @API(status = Status.STABLE, since = "1.1")
   private static final ScissorStack scissorStack = new ScissorStack();
   @API(status = Status.MAINTAINED, since = "2.9")
   private static GLDevice device;
   @API(status = Status.MAINTAINED, since = "2.5")
   private static final ExceptionManager exceptionManager = new ExceptionManager();
   @API(status = Status.MAINTAINED, since = "2.1")
   private static Logger logger = new Logger() {
      @Override
      public void log(String message) {
         System.out.println(message);
      }

      @Override
      public void warn(String message) {
         System.err.println("[WARN] " + message);
      }

      @Override
      public void error(String message) {
         System.err.println(message);
      }
   };
   @API(status = Status.INTERNAL, since = "2.0")
   private static final BufferRenderer<IMesh> COMET_BUFFER_RENDERER = (mesh, close) -> {
      if (close) {
         mesh.close();
      }
   };

   @API(status = Status.STABLE, since = "2.0")
   public static void init() {
      if (registry.contains(CometTags.INITIALIZED)) {
         throw new IllegalStateException("CometRenderer has already initialized.");
      }

      tech.templar.util.render.CrmRuntime.initialize(registry);
      device = NativeHooks.newDevice();
      registry.setImmutable(CometTags.INITIALIZED, true);
   }


   @API(status = Status.STABLE, since = "2.6")
   public static void applyShaderColorUniform() {
      currentProgram.consumeIfUniformPresent("shaderColor", UniformType.VEC4, colorUniform -> colorUniform.set(getShaderColor().getColor()));
   }

   @API(status = Status.MAINTAINED, since = "2.6")
   public static void setDefaultBlend() {
      State.BLEND.enable();
      NativeHooks.blendFunc(SrcFactor.SRC_ALPHA.glId, DstFactor.ONE_MINUS_SRC_ALPHA.glId);
   }

   @API(status = Status.MAINTAINED, since = "2.6")
   public static void setBlend(SrcFactor srcFactor, DstFactor dstFactor) {
      State.BLEND.enable();
      NativeHooks.blendFunc(srcFactor.glId, dstFactor.glId);
   }

   @API(status = Status.MAINTAINED, since = "2.6")
   public static void setBlend(SrcFactor srcColor, DstFactor dstColor, SrcFactor srcAlpha, DstFactor dstAlpha) {
      State.BLEND.enable();
      NativeHooks.blendFuncSeparate(srcColor.glId, dstColor.glId, srcAlpha.glId, dstAlpha.glId);
   }

   @API(status = Status.MAINTAINED, since = "2.6")
   public static void disableBlend() {
      State.BLEND.disable();
   }

   @API(status = Status.EXPERIMENTAL, since = "2.9")
   public static void setStencil(StencilInfo stencil) {
      State.STENCIL.enable();
      if (stencil.stencilMask() != null) {
         if (stencil.stencilMask()) {
            State.STENCIL.enableMask();
         } else {
            State.STENCIL.disableMask();
         }
      }

      if (stencil.depthMask() != null) {
         if (stencil.depthMask()) {
            State.DEPTH_TEST.enableMask();
         } else {
            State.DEPTH_TEST.disableMask();
         }
      }

      ColorMask colorMask = stencil.colorMask();
      if (colorMask != null) {
         State.COLOR_MASK.colorMask(colorMask.red(), colorMask.green(), colorMask.blue(), colorMask.alpha());
      }

      StencilFunction function = stencil.func();
      if (function != null) {
         State.STENCIL.function(function.function(), function.ref(), function.mask());
      }

      StencilOp op = stencil.op();
      if (op != null) {
         State.STENCIL.op(op.stencilFailed(), op.stencilPassedDepthFailed(), op.allPassed());
      }
   }

   @API(status = Status.EXPERIMENTAL, since = "2.9")
   public static void disableStencil() {
      State.STENCIL.disable();
   }

   @API(status = Status.EXPERIMENTAL, since = "2.9")
   public static void clearStencil(int clearStencil) {
   }

   @API(status = Status.MAINTAINED, since = "2.9")
   public static void setSampler(int unit, SamplerObject sampler) {
      NativeHooks.bindSampler(unit, sampler == null ? 0 : sampler.getId());
   }

   @API(status = Status.STABLE, since = "1.7")
   public static IMesh createMesh(DrawMode drawMode, VertexFormat vertexFormat, Consumer<IMeshBuilder> buildConsumer) {
      IMeshBuilder meshBuilder = Mesh.builder(drawMode, vertexFormat);
      buildConsumer.accept(meshBuilder);
      return meshBuilder.buildNullable();
   }

   @API(status = Status.STABLE, since = "1.7")
   public static void draw(IMesh mesh) {
      draw(COMET_BUFFER_RENDERER, mesh, true);
   }

   @API(status = Status.STABLE, since = "1.7")
   public static void draw(IMesh mesh, boolean close) {
      draw(COMET_BUFFER_RENDERER, mesh, close);
   }

   @API(status = Status.MAINTAINED, since = "1.7")
   public static <T> void draw(BufferRenderer<T> bufferRenderer, T buffer, boolean close) {
      if (NativeHooks.on()) {
         NativeHooks.draw(currentProgram, buffer, close, scissorStack);
      } else {
         if (!scissorStack.isEmpty()) {
            State.SCISSOR.enable();
            scissorStack.peek().bind();
         } else {
            State.SCISSOR.disable();
         }

         currentProgram.bind();
         bufferRenderer.draw(buffer, close);
         currentProgram.unbind();
      }
   }

   @Generated
   private CometRenderer() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   @Generated
   public static Registry getRegistry() {
      return registry;
   }

   @Generated
   public static Config getConfig() {
      return config;
   }

   @Generated
   public static ShaderColor getShaderColor() {
      return shaderColor;
   }

   @Generated
   public static GlProgramSnippet getColorSnippet() {
      return colorSnippet;
   }

   @Generated
   public static GlProgram getCurrentProgram() {
      return currentProgram;
   }

   @Generated
   public static void setCurrentProgram(GlProgram currentProgram) {
      CometRenderer.currentProgram = currentProgram;
   }

   @Generated
   public static ScissorStack getScissorStack() {
      return scissorStack;
   }

   @Generated
   public static GLDevice getDevice() {
      return device;
   }

   @Generated
   public static ExceptionManager getExceptionManager() {
      return exceptionManager;
   }

   @Generated
   public static Logger getLogger() {
      return logger;
   }

   @Generated
   public static void setLogger(Logger logger) {
      CometRenderer.logger = logger;
   }
}
