package tech.templar.render.ambience;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

/** GPU-animated world field with distance clipmaps and a cached roof/loaded-chunk mask. */
public final class SnowfallField {
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/snowfall");
   private static final int UNIFORM_BYTES = 96;
   private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder()
      .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/snowfall"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withBindGroupLayout(BindGroupLayout.builder().withSampler("HeightSampler")
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("Fog", UniformType.UNIFORM_BUFFER).withUniform("Snowfall", UniformType.UNIFORM_BUFFER).build())
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).build());
   private static SnowfallField active;
   private final Map<Long, HeightTile> heights = new HashMap<>();
   private final GpuBuffer[] uniforms = new GpuBuffer[4];
   private DynamicTexture mask;
   private ClientLevel level;
   private int ticks, view, centerX, centerZ;
   private boolean dirty;

   public static void blockChanged(ClientLevel level, BlockPos pos) {
      SnowfallField snow = active;
      if (snow == null || snow.level != level) return;
      HeightTile tile = snow.heights.get(key(pos.getX() >> 4, pos.getZ() >> 4));
      if (tile != null) tile.checked = -10000;
   }

   public void tick(ClientLevel nextLevel) {
      Minecraft mc = Minecraft.getInstance();
      int distance = Math.max(1, mc.options.getEffectiveRenderDistance());
      if (level != nextLevel || view != distance) {
         reset();
         level = nextLevel;
         view = distance;
         int edge = (distance * 2 + 1) * 16;
         mask = new DynamicTexture("Templar snow roof mask", edge, edge, true);
         mask.getPixels().fillRect(0, 0, edge, edge, 0);
         dirty = true;
      }
      active = this;
      ticks++;
      Vec3 eye = mc.gameRenderer.mainCamera().position();
      centerX = (int)Math.floor(eye.x / 16.0); centerZ = (int)Math.floor(eye.z / 16.0);
      heights.values().removeIf(tile -> Math.abs(tile.x - centerX) > view || Math.abs(tile.z - centerZ) > view);
      var pending = new ArrayList<HeightTile>();
      for (int z = centerZ - view; z <= centerZ + view; z++) for (int x = centerX - view; x <= centerX + view; x++) {
         final int cx = x, cz = z;
         HeightTile tile = heights.computeIfAbsent(key(x, z), ignored -> new HeightTile(cx, cz));
         LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
         if (chunk != tile.chunk || ticks - tile.checked >= 100) pending.add(tile);
      }
      pending.sort(Comparator.<HeightTile>comparingInt(tile -> tile.checked < 0 ? 0 : 1)
         .thenComparingInt(tile -> (tile.x - centerX) * (tile.x - centerX) + (tile.z - centerZ) * (tile.z - centerZ)));
      // At most 16 heightmaps per tick, never a query for each flake or each frame.
      for (int index = 0; index < Math.min(16, pending.size()); index++) {
         HeightTile tile = pending.get(index);
         LevelChunk chunk = level.getChunkSource().getChunk(tile.x, tile.z, ChunkStatus.FULL, false);
         boolean valid = chunk != null && chunk.hasPrimedHeightmap(Heightmap.Types.WORLD_SURFACE);
         int edge = mask.getPixels().getWidth();
         for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            int y = valid ? chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1 - level.getMinY() : 0;
            // RG stores unsigned height, B is the loaded bit. NativeImage.setPixel is ARGB.
            int color = valid ? 0xFF0000FF | (y & 255) << 16 | (y >> 8 & 255) << 8 : 0;
            mask.getPixels().setPixel(Math.floorMod(tile.x * 16 + x, edge), Math.floorMod(tile.z * 16 + z, edge), color);
         }
         tile.chunk = chunk;
         tile.checked = ticks;
         dirty = true;
      }
   }

   public void render(ClientLevel level, float ticks) {
      if (mask == null || this.level != level) return;
      Minecraft mc = Minecraft.getInstance();
      var target = mc.gameRenderer.mainRenderTarget();
      if (target == null || target.getDepthTextureView() == null) return;
      if (dirty) { mask.upload(); dirty = false; }
      Vec3 eye = mc.gameRenderer.mainCamera().position();
      var transform = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(RenderSystem.getModelViewStack()),
         new Vector4f(1.0F), new Vector3f(), new Matrix4f());
      for (int mode = 0; mode < 4; mode++) {
         int cell = 8 << mode;
         double worldRadius = renderRadius(view);
         double inner = mode == 0 ? 0.0 : mode == 1 ? 28.0 : mode == 2 ? 96.0 : 192.0;
         if (worldRadius <= inner) continue;
         double radius = mode == 0 ? Math.min(48.0, worldRadius)
            : mode == 1 ? Math.min(128.0, worldRadius) : mode == 2 ? Math.min(256.0, worldRadius) : worldRadius;
         int minX = (int)Math.floor((eye.x - radius) / cell), minZ = (int)Math.floor((eye.z - radius) / cell);
         int minY = (int)Math.floor(Math.max(level.getMinY(), eye.y - radius) / cell);
         int nx = (int)Math.floor((eye.x + radius) / cell) - minX + 1;
         int nz = (int)Math.floor((eye.z + radius) / cell) - minZ + 1;
         int ny = (int)Math.floor((eye.y + radius) / cell) - minY + 1;
         if (uniforms[mode] == null) uniforms[mode] = RenderSystem.getDevice().createBuffer(() -> "Templar snowfall parameters",
            GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UNIFORM_BYTES);
         try (MemoryStack stack = MemoryStack.stackPush()) {
            var data = Std140Builder.onStack(stack, UNIFORM_BYTES)
               .putVec4(minX, minY, minZ, cell)
               .putVec4((float)(minX * (double)cell - eye.x), (float)(minY * (double)cell - eye.y), (float)(minZ * (double)cell - eye.z), 0.0F)
               .putVec4(nx, ny, nz, mode)
               .putVec4(ticks * 0.05F, (float)radius, level.getSkyDarken() / 15.0F, (float)inner)
               .putVec4((centerX - view) * 16, (centerZ - view) * 16, level.getMinY(), mask.getPixels().getWidth())
               .putVec4((float)eye.x, (float)eye.y, (float)eye.z, 0.0F).get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(uniforms[mode].slice(), data);
         }
         try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "templar/snowfall",
            target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transform);
            pass.setUniform("Snowfall", uniforms[mode]);
            pass.bindTexture("HeightSampler", mask.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(mode == 0 ? 144 : 6, nx * ny * nz * 2, 0, 0);
         }
      }
   }

   public void reset() {
      if (mask != null) mask.close();
      mask = null;
      for (int i = 0; i < uniforms.length; i++) { if (uniforms[i] != null) uniforms[i].close(); uniforms[i] = null; }
      heights.clear(); level = null; view = 0; ticks = 0;
      if (active == this) active = null;
   }

   public static double renderRadius(int chunks) { return Math.max(1, chunks) * 16.0; }
   private static long key(int x, int z) { return ((long)x << 32) ^ (z & 0xFFFFFFFFL); }
   private static final class HeightTile {
      final int x, z;
      LevelChunk chunk;
      int checked = -10000;
      HeightTile(int x, int z) { this.x = x; this.z = z; }
   }
}
