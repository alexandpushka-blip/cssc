package tech.templar.render;
import tech.templar.render.core.VertexFormat;
import tech.templar.util.render.Animated;
import tech.templar.util.render.Fade;
import tech.templar.util.world.KeyUtil;
import tech.templar.util.math.Space;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class AnimatedShaderCache {
   public static final Map<Identifier, Animated> SHADERS = new ConcurrentHashMap<>();
   public static final IdentityHashMap<RenderPipeline, RenderPipeline> TERRAIN = new IdentityHashMap<>();
   public static final IdentityHashMap<RenderPipeline, RenderPipeline> MODELS = new IdentityHashMap<>();
   public static final ByteBuffer STAGING = ByteBuffer.allocateDirect(16384).order(ByteOrder.nativeOrder());
   public static GpuBufferSlice frameData;
   public static GpuBuffer emptyData;
   public static boolean used;

   public static void beginFrame(Fade fade, Vec3 camera, long now) {
      if (fade.transitions().isEmpty()) {
         frameData = null;
      } else {
         used = true;
         if (RenderSystem.tryGetDevice() != null) {
            KeyUtil.fill(STAGING, fade, camera, now);
            GpuDevice device = RenderSystem.getDevice();
            CommandEncoder encoder = device.createCommandEncoder();
            frameData = encoder.transientMemory().uploadGpu(STAGING, device.getDeviceInfo().limits().minUniformOffsetAlignment(), 128);
         }
      }
   }

   public static void bind(RenderPass pass) {
      if (frameData != null) {
         pass.setUniform("CameraClipAnimation", frameData);
      } else {
         if (emptyData == null || emptyData.isClosed()) {
            ByteBuffer zeros = ByteBuffer.allocateDirect(16384).order(ByteOrder.nativeOrder());
            zeros.putFloat(28, 1.0F);
            emptyData = RenderSystem.getDevice().createBuffer(() -> "CameraClip empty animation table", 128, zeros);
         }

         pass.setUniform("CameraClipAnimation", emptyData);
      }
   }

   public static void close() {
      frameData = null;
      used = false;
      if (emptyData != null) {
         emptyData.close();
         emptyData = null;
      }
   }

   public static Animated shader(Identifier id) {
      return SHADERS.get(id);
   }

   public static void resetWorld() {
      frameData = null;
      used = false;
   }

   public static boolean isAnimated(RenderPipeline pipeline) {
      return SHADERS.containsKey(pipeline.getFragmentShader());
   }

   public static RenderPipeline substitute(RenderPipeline original) {
      if (used && !isAnimated(original) && blended(original)) {
         String vertex = original.getVertexShader().getPath();
         Space space;
         if (original.getVertexShader().getNamespace().equals("sodium") && vertex.endsWith("blocks/block_layer_opaque")) {
            space = Space.SODIUM;
         } else {
            if (!vertex.equals("core/terrain") && !vertex.equals("terrain") && !vertex.endsWith("terrain_wave")) {
               return original;
            }

            space = Space.TERRAIN;
         }

         return TERRAIN.computeIfAbsent(original, pipeline -> copy(pipeline, space, false));
      } else {
         return original;
      }
   }

   public static RenderPipeline model(RenderPipeline original) {
      used = true;
      return MODELS.computeIfAbsent(original, pipeline -> copy(pipeline, Space.MODEL, true));
   }

   public static boolean blended(RenderPipeline pipeline) {
      for (ColorTargetState color : pipeline.getColorTargetStates()) {
         if (color != null && color.blendFunction().isPresent()) {
            return true;
         }
      }

      return false;
   }

   public static Identifier shaderId(Identifier original, Space space) {
      Identifier id = Identifier.fromNamespaceAndPath(
         "templar", "camera_clip_animated/" + space.name().toLowerCase(Locale.ROOT) + "/" + original.getNamespace() + "/" + original.getPath()
      );
      SHADERS.put(id, new Animated(original, space));
      return id;
   }

   public static RenderPipeline copy(RenderPipeline original, Space space, boolean model) {
      ArrayList<BindGroupLayout> layouts = new ArrayList<>(original.getBindGroupLayouts());
      layouts.add(BindGroupLayout.builder().withUniform("CameraClipAnimation", UniformType.UNIFORM_BUFFER).build());
      ColorTargetState[] colors = (ColorTargetState[])original.getColorTargetStates().clone();
      DepthStencilState depth = original.getDepthStencilState();
      if (model) {
         for (int i = 0; i < colors.length; i++) {
            if (colors[i] != null) {
               colors[i] = new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), colors[i].format(), colors[i].writeMask());
            }
         }

         if (depth != null) {
            depth = new DepthStencilState(depth.depthTest(), false, depth.depthBiasScaleFactor(), depth.depthBiasConstant());
         }
      }

      Snippet snippet = new Snippet(
         Optional.of(shaderId(original.getVertexShader(), space)),
         Optional.of(shaderId(original.getFragmentShader(), space)),
         Optional.of(original.getShaderDefines()),
         Optional.of(layouts),
         colors,
         colors.length,
         Optional.ofNullable(depth),
         Optional.of(original.getPolygonMode()),
         Optional.of(model ? false : original.isCull()),
         (com.mojang.blaze3d.vertex.VertexFormat[])original.getVertexFormatBindings().clone(),
         Optional.of(original.getPrimitiveTopology())
      );
      return RenderPipeline.builder(new Snippet[]{snippet})
         .withLocation(
            Identifier.fromNamespaceAndPath(
               "templar",
               "camera_clip_animated/pipeline/"
                  + space.name().toLowerCase(Locale.ROOT)
                  + "/"
                  + original.getLocation().getNamespace()
                  + "/"
                  + original.getLocation().getPath()
            )
         )
         .build();
   }
}
