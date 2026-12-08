package tech.templar.render.ambience.autumn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Bounded local leaf simulation; it never inserts particles or blocks into the world. */
public final class AutumnLeaves implements AutumnLeaf.World {
   private static final double RADIUS = 28.0;
   private final Random random = new Random();
   private final List<Entry> leaves = new ArrayList<>();
   private final List<Entry> visible = new ArrayList<>();
   private final List<BlockPos> canopy = new ArrayList<>();
   private final AutumnLeafBatch batch = new AutumnLeafBatch();
   private final Quaternionf rotation = new Quaternionf();
   private final Vector3f axisX = new Vector3f(), axisY = new Vector3f();
   private ClientLevel level;
   private Vec3 lastCamera;
   private int nextId, ticks;
   private double backgroundBudget;

   public void tick(ClientLevel level, AutumnSettings settings) {
      Minecraft mc = Minecraft.getInstance();
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      if (this.level != level || this.lastCamera != null && this.lastCamera.distanceToSqr(camera) > 4096.0) this.reset();
      this.level = level;
      this.lastCamera = camera;
      this.ticks++;
      this.canopy.clear();
      int probes = Math.round(settings.intensity() * 256.0F);
      int hits = 0;
      for (int i = 0; i < probes; i++) {
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         double radius = Math.sqrt(this.random.nextDouble()) * RADIUS;
         BlockPos pos = BlockPos.containing(camera.x + Math.cos(angle) * radius,
            camera.y - 8.0 + this.random.nextDouble() * 36.0, camera.z + Math.sin(angle) * radius);
         if (!level.hasChunkAt(pos)) continue;
         BlockState state = level.getBlockState(pos);
         if (!isLeaves(state) || !level.getBlockState(pos.below()).isAir()) continue;
         hits++;
         this.canopy.add(pos.immutable());
         if (this.leaves.size() < settings.maxParticles()) {
            this.spawn(new Vec3(pos.getX() + this.random.nextDouble(), pos.getY() - 0.02,
               pos.getZ() + this.random.nextDouble()), pos, state);
         }
      }
      Vec3 wind = AutumnEnvironment.wind(this.ticks, settings);
      // Sparse biomes receive only the 18% background share of the base emission budget.
      if (hits < Math.max(1, probes / 64) && probes > 0) {
         this.backgroundBudget += settings.intensity() * 3.0 * 0.18;
         while (this.backgroundBudget >= 1.0 && this.leaves.size() < settings.maxParticles()) {
            this.backgroundBudget--;
            this.spawnBackground(camera, wind);
         }
         this.backgroundBudget = Math.min(this.backgroundBudget, 1.0);
      } else {
         this.backgroundBudget = 0.0;
      }
      while (this.leaves.size() > settings.maxParticles()) this.leaves.removeFirst();
      int lifetime = Math.round(settings.lifetime() * 20.0F);
      Iterator<Entry> iterator = this.leaves.iterator();
      while (iterator.hasNext()) {
         AutumnLeaf leaf = iterator.next().leaf;
         BlockPos pos = BlockPos.containing(leaf.position);
         if (!level.hasChunkAt(pos) || leaf.position.y < level.getMinY() || leaf.age > 2400
            || horizontalDistanceSqr(leaf.position, camera) > 44.0 * 44.0
            || Math.abs(leaf.position.y - camera.y) > 56.0
            || !leaf.tick(this, wind, settings.windStrength(), lifetime)) {
            iterator.remove();
            continue;
         }
         pos = BlockPos.containing(leaf.position);
         leaf.light = level.getBrightness(LightLayer.BLOCK, pos) << 4 | level.getBrightness(LightLayer.SKY, pos) << 20;
      }
      AutumnEnvironment.canopySources(this.canopy);
   }

   private void spawn(Vec3 position, BlockPos source, BlockState state) {
      var tint = Minecraft.getInstance().getBlockColors().getTintSource(state, 0);
      int color = tint.colorInWorld(state, this.level, source);
      // The same tint hook is used for chunk vertices, birch, spruce and falling leaves.
      color = tech.templar.render.ambience.AmbienceAtmosphere.seasonalTint(state, source, color);
      color = AutumnPalette.brightness(color | 0xFF000000, 0.92F + this.random.nextFloat() * 0.16F);
      AutumnLeaf leaf = new AutumnLeaf(this.nextId++, this.random.nextInt(12), color,
         this.random.nextBoolean() ? 0.05F : 0.075F, position, this.random.nextDouble() * Math.PI * 2.0,
         0.028 + this.random.nextDouble() * 0.022);
      this.leaves.add(new Entry(leaf, state));
   }

   private void spawnBackground(Vec3 camera, Vec3 wind) {
      double angle = Math.atan2(wind.z, wind.x);
      if (wind.horizontalDistanceSqr() < 1.0E-8) angle = this.random.nextDouble() * Math.PI * 2.0;
      double upstream = 12.0 + this.random.nextDouble() * 12.0;
      double side = (this.random.nextDouble() - 0.5) * 28.0;
      Vec3 pos = camera.add(-Math.cos(angle) * upstream - Math.sin(angle) * side,
         6.0 + this.random.nextDouble() * 8.0, -Math.sin(angle) * upstream + Math.cos(angle) * side);
      BlockPos block = BlockPos.containing(pos);
      if (!this.level.hasChunkAt(block) || !this.level.canSeeSky(block) || !this.level.getBlockState(block).isAir()) return;
      this.spawn(pos, block, Blocks.OAK_LEAVES.defaultBlockState());
   }

   @Override
   public AutumnLeaf.Surface collide(Vec3 from, Vec3 to) {
      Minecraft mc = Minecraft.getInstance();
      BlockHitResult hit = this.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mc.player));
      double nearest = hit.getType() == HitResult.Type.BLOCK ? from.distanceToSqr(hit.getLocation()) : Double.POSITIVE_INFINITY;
      // Shapes such as fences may extend above the block traversed by the ray.
      for (int x = (int)Math.floor(Math.min(from.x, to.x)); x <= (int)Math.floor(Math.max(from.x, to.x)); x++) {
         for (int z = (int)Math.floor(Math.min(from.z, to.z)); z <= (int)Math.floor(Math.max(from.z, to.z)); z++) {
            for (int y = (int)Math.floor(Math.min(from.y, to.y)) - 1; y <= (int)Math.floor(Math.max(from.y, to.y)); y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockHitResult candidate = this.level.getBlockState(pos).getCollisionShape(this.level, pos).clip(from, to, pos);
               if (candidate != null && from.distanceToSqr(candidate.getLocation()) < nearest) {
                  hit = candidate;
                  nearest = from.distanceToSqr(candidate.getLocation());
               }
            }
         }
      }
      if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) return null;
      FluidState fluid = this.level.getFluidState(hit.getBlockPos());
      boolean water = fluid.is(FluidTags.WATER)
         && Math.abs(hit.getLocation().y - hit.getBlockPos().getY() - fluid.getHeight(this.level, hit.getBlockPos())) < 0.03;
      return new AutumnLeaf.Surface(hit.getLocation(), water, water ? fluid.getFlow(this.level, hit.getBlockPos()) : Vec3.ZERO);
   }

   @Override
   public AutumnLeaf.Surface support(Vec3 position, boolean water) {
      BlockPos pos = BlockPos.containing(position.x, position.y - 0.04, position.z);
      if (!this.level.hasChunkAt(pos)) return null;
      if (water) {
         for (int dy = 0; dy <= 1; dy++) {
            BlockPos at = pos.above(dy);
            FluidState fluid = this.level.getFluidState(at);
            if (fluid.is(FluidTags.WATER)) {
               double y = at.getY() + fluid.getHeight(this.level, at);
               if (Math.abs(y - position.y) < 0.35) return new AutumnLeaf.Surface(new Vec3(position.x, y, position.z), true,
                  fluid.getFlow(this.level, at));
            }
         }
      }
      return this.collide(position.add(0.0, 0.03, 0.0), position.add(0.0, -0.10, 0.0));
   }

   public void render(AutumnSettings settings) {
      if (this.level == null || this.leaves.isEmpty()) return;
      Minecraft mc = Minecraft.getInstance();
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      Vec3 forward = new Vec3(mc.gameRenderer.mainCamera().forwardVector());
      TextureAtlas atlas = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
      TextureAtlasSprite[] sprites = new TextureAtlasSprite[12];
      for (int i = 0; i < sprites.length; i++) sprites[i] = atlas.getSprite(Identifier.withDefaultNamespace("leaf_" + i));
      this.visible.clear();
      for (Entry entry : this.leaves) {
         if (entry.leaf.position.subtract(camera).dot(forward) > -0.3) this.visible.add(entry);
      }
      this.visible.sort(Comparator.comparingDouble((Entry entry) -> entry.leaf.position.distanceToSqr(camera)).reversed());
      this.batch.begin();
      for (Entry entry : this.visible) {
         AutumnLeaf leaf = entry.leaf;
         TextureAtlasSprite sprite = sprites[leaf.sprite];
         boolean fallback = sprite == atlas.missingSprite();
         if (fallback) sprite = mc.getModelManager().getBlockStateModelSet().getParticleMaterial(entry.source).sprite();
         float pitch = lerp(leaf.previousPitch, leaf.pitch, partial);
         float yaw = lerp(leaf.previousYaw, leaf.yaw, partial);
         float roll = lerp(leaf.previousRoll, leaf.roll, partial);
         this.rotation.rotationYXZ(yaw, pitch, roll);
         this.rotation.transform(this.axisX.set(leaf.size, 0.0F, 0.0F));
         this.rotation.transform(this.axisY.set(0.0F, leaf.size, 0.0F));
         float edge = (float)Math.clamp((44.0 - Math.sqrt(horizontalDistanceSqr(leaf.position, camera))) / 5.0, 0.0, 1.0);
         int alpha = Math.round(255.0F * leaf.alpha(partial, Math.round(settings.lifetime() * 20)) * edge);
         this.batch.quad(leaf.previous.lerp(leaf.position, partial).subtract(camera), this.axisX, this.axisY, sprite,
            alpha << 24 | leaf.color & 0xFFFFFF, leaf.light, fallback ? leaf.id : -1);
      }
      this.batch.flush();
   }

   public void reset() {
      this.leaves.clear();
      this.visible.clear();
      this.canopy.clear();
      this.level = null;
      this.lastCamera = null;
      this.ticks = 0;
      this.backgroundBudget = 0.0;
      this.batch.close();
      AutumnEnvironment.canopySources(List.of());
   }

   public static boolean isLeaves(BlockState state) {
      return state.getBlock() instanceof LeavesBlock || state.is(BlockTags.LEAVES);
   }

   private static float lerp(float from, float to, float partial) { return from + (to - from) * partial; }
   private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
      double dx = a.x - b.x, dz = a.z - b.z;
      return dx * dx + dz * dz;
   }
   private record Entry(AutumnLeaf leaf, BlockState source) { }
}
