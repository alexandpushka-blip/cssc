package tech.templar.render.ambience;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import tech.templar.render.TexturedShapeBatch;

/** Camera-relative weather geometry; snow cover has its own opaque, depth-writing pass. */
public final class AmbienceBatch {
   private static final RenderPipeline SNOW_COVER = RenderPipelines.register(
      RenderPipeline.builder()
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/ambience_snow_cover"))
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withBindGroupLayout(BindGroupLayout.builder()
            .withSampler("Sampler0")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(ColorTargetState.DEFAULT)
         .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES).build());
   private static boolean opaque;
   private static Identifier texture;
   private static Vec3 camera = Vec3.ZERO;

   private AmbienceBatch() {
   }

   public static void begin(Identifier image) {
      opaque = false;
      texture = image;
      camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
      TexturedShapeBatch.begin();
   }

   public static void beginSnow(Identifier image) {
      begin(image);
      opaque = true;
   }

   public static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
      reserve();
      TexturedShapeBatch.quad(
         x(a), y(a), z(a), 0.0F, 0.0F, color,
         x(b), y(b), z(b), 1.0F, 0.0F, color,
         x(c), y(c), z(c), 1.0F, 1.0F, color,
         x(d), y(d), z(d), 0.0F, 1.0F, color
      );
   }

   public static void triangle(Vec3 a, Vec3 b, Vec3 c, int color) {
      reserve();
      TexturedShapeBatch.quad(
         x(a), y(a), z(a), 0.0F, 0.0F, color,
         x(b), y(b), z(b), 1.0F, 0.0F, color,
         x(c), y(c), z(c), 1.0F, 1.0F, color,
         x(c), y(c), z(c), 1.0F, 1.0F, color
      );
   }

   public static void billboard(double x, double y, double z, Vector3f right, Vector3f up, float size, int color) {
      reserve();
      float cx = (float)(x - camera.x);
      float cy = (float)(y - camera.y);
      float cz = (float)(z - camera.z);
      float rx = right.x * size, ry = right.y * size, rz = right.z * size;
      float ux = up.x * size, uy = up.y * size, uz = up.z * size;
      TexturedShapeBatch.quad(
         cx - rx + ux, cy - ry + uy, cz - rz + uz, 0.0F, 0.0F, color,
         cx + rx + ux, cy + ry + uy, cz + rz + uz, 1.0F, 0.0F, color,
         cx + rx - ux, cy + ry - uy, cz + rz - uz, 1.0F, 1.0F, color,
         cx - rx - ux, cy - ry - uy, cz - rz - uz, 0.0F, 1.0F, color
      );
   }

   public static void triangle(Vec3 a, Vec3 b, Vec3 c, int color, int blockX, int blockZ) {
      reserve();
      // UVs stay anchored to the block even when growth or footprints split a face.
      TexturedShapeBatch.putVertex(x(a), y(a), z(a), (float)(a.x - blockX), (float)(a.z - blockZ), color);
      TexturedShapeBatch.putVertex(x(b), y(b), z(b), (float)(b.x - blockX), (float)(b.z - blockZ), color);
      TexturedShapeBatch.putVertex(x(c), y(c), z(c), (float)(c.x - blockX), (float)(c.z - blockZ), color);
      TexturedShapeBatch.vertexCount += 3;
   }

   private static void reserve() {
      if (TexturedShapeBatch.vertexCount + 6 > TexturedShapeBatch.MAX_VERTICES) {
         flush();
         TexturedShapeBatch.begin();
      }
   }

   public static void flush() {
      TexturedShapeBatch.flushWith(opaque ? SNOW_COVER : TexturedShapeBatch.PIPELINE, texture);
   }

   private static float x(Vec3 point) {
      return (float)(point.x - camera.x);
   }

   private static float y(Vec3 point) {
      return (float)(point.y - camera.y);
   }

   private static float z(Vec3 point) {
      return (float)(point.z - camera.z);
   }
}
