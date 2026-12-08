package tech.templar.render.ambience;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import tech.templar.features.module.visuals.Ambience.Weather;

/** Local weather objects, independent of the Minecraft particle engine. */
public final class AmbienceScene {
   private static final Minecraft MC = Minecraft.getInstance();
   private static final Identifier[] LEAVES = {image("leaf"), image("leaf2"), image("leaf3")};
   private static final Identifier SNOW = image("snowflake");
   private static final int[] LEAF_COLORS = {0xFFE58A24, 0xFFCE4925, 0xFFEBC444, 0xFF996137, 0xFFF4A131, 0xFFAD382A};
   private static final double RADIUS = 30.0;
   private static final float GROUND_LEAF_SCALE = 1.8F;
   private final SnowfallField snowfall = new SnowfallField();
   private final Random random = new Random();
   private final List<Mote> airborne = new ArrayList<>();
   private final Map<BlockPos, LeafPatch> leaves = new HashMap<>();
   private final List<Mote> visible = new ArrayList<>();
   private final Quaternionf rotation = new Quaternionf();
   private final Vector3f axisX = new Vector3f();
   private final Vector3f axisY = new Vector3f();
   private ClientLevel level;
   private Vec3 lastCamera;
   private int ticks;
   private double spawnRemainder;
   private boolean seeded;

   public void tick(ClientLevel level, Weather mode) {
      this.level = level;
      Vec3 camera = MC.gameRenderer.mainCamera().position();
      if (this.lastCamera != null && this.lastCamera.distanceToSqr(camera) > 64.0 * 64.0) {
         this.airborne.clear();
         this.seeded = false;
      }
       this.lastCamera = camera;
       this.ticks++;

        if (mode == Weather.SNOW) {
           // Snow is a world-anchored field spanning the loaded view distance, not local motes.
           this.snowfall.tick(level);
           return;
       }

      if (!this.seeded) {
         int initial = mode == Weather.AUTUMN ? 180 : 750;
         for (int i = 0; i < initial; i++) {
            this.spawn(camera, mode, true);
         }
         this.seeded = true;
      }

      this.spawnRemainder += mode == Weather.AUTUMN ? 1.1 : 5.5;
      while (this.spawnRemainder >= 1.0) {
         this.spawn(camera, mode, false);
         this.spawnRemainder--;
      }

      Iterator<Mote> iterator = this.airborne.iterator();
      while (iterator.hasNext()) {
         Mote mote = iterator.next();
         mote.previous = mote.position;
         mote.previousAngle = mote.angle;
         mote.age++;
         if (mote.age % 10 == 0) {
            mote.light = level.getBrightness(LightLayer.BLOCK, BlockPos.containing(mote.position)) / 15.0F;
         }
         double phase = mote.phase + this.ticks * 0.035;
         double windX = Math.sin(this.ticks * 0.0035) * 0.012;
         double windZ = Math.cos(this.ticks * 0.0025) * 0.010;
         double sway = mode == Weather.AUTUMN ? 0.018 : 0.009;
         double dx = mote.vx + windX + Math.sin(phase) * sway;
         double dz = mote.vz + windZ + Math.cos(phase * 0.83) * sway;
         if (mode == Weather.AUTUMN) {
            mote.vy = Math.max(-0.072, mote.vy - 0.00025);
         }
         Vec3 next = mote.position.add(dx, mote.vy, dz);
         mote.angle += mote.spin;

         if (horizontalDistanceSqr(next, camera) > 42.0 * 42.0 || next.y < camera.y - 28.0 || next.y < level.getMinY()
            || !level.hasChunkAt(BlockPos.containing(next))) {
            iterator.remove();
            continue;
         }

         BlockHitResult hit = this.clip(mote.position, next);
         if (hit.getType() == HitResult.Type.BLOCK) {
            if (mode == Weather.AUTUMN && hit.getDirection() == Direction.UP && level.getFluidState(hit.getBlockPos()).isEmpty()) {
               this.settle(mote, hit);
            }
            iterator.remove();
         } else {
            mote.position = next;
         }
      }

      if (this.ticks % 20 == 0) {
         this.leaves.entrySet().removeIf(entry -> !level.hasChunkAt(entry.getKey())
            || level.getBlockState(entry.getKey()) != entry.getValue().support);
      }
   }

   private BlockHitResult clip(Vec3 from, Vec3 to) {
      ClipContext context = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, MC.player);
      BlockHitResult hit = this.level.clip(context);
      double nearest = hit.getType() == HitResult.Type.BLOCK ? from.distanceToSqr(hit.getLocation()) : Double.POSITIVE_INFINITY;
      // Fences and walls extend into the air cell above their owning block, outside normal ray traversal.
      int minY = (int)Math.floor(Math.min(from.y, to.y)) - 1;
      int maxY = (int)Math.floor(Math.max(from.y, to.y)) - 1;
      for (int x = (int)Math.floor(Math.min(from.x, to.x)); x <= (int)Math.floor(Math.max(from.x, to.x)); x++) {
         for (int z = (int)Math.floor(Math.min(from.z, to.z)); z <= (int)Math.floor(Math.max(from.z, to.z)); z++) {
            for (int y = minY; y <= maxY; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockHitResult candidate = context.getBlockShape(this.level.getBlockState(pos), this.level, pos).clip(from, to, pos);
               if (candidate != null && from.distanceToSqr(candidate.getLocation()) < nearest) {
                  hit = candidate;
                  nearest = from.distanceToSqr(candidate.getLocation());
               }
            }
         }
      }
      return hit;
   }

   private void spawn(Vec3 camera, Weather mode, boolean initial) {
      double angle = this.random.nextDouble() * Math.PI * 2.0;
      double radius = Math.sqrt(this.random.nextDouble()) * RADIUS;
      double x = camera.x + Math.cos(angle) * radius;
      double z = camera.z + Math.sin(angle) * radius;
      double y = camera.y + (initial ? -3.0 + this.random.nextDouble() * 25.0 : 15.0 + this.random.nextDouble() * 10.0);
      BlockPos pos = BlockPos.containing(x, y, z);
      if (!this.level.hasChunkAt(pos) || !this.level.canSeeSky(pos) || !this.level.getBlockState(pos).getCollisionShape(this.level, pos).isEmpty()
         || !this.level.getFluidState(pos).isEmpty()) {
         return;
      }

      Mote mote = new Mote();
      mote.position = mote.previous = new Vec3(x, y, z);
      mote.phase = this.random.nextDouble() * Math.PI * 2.0;
      mote.angle = mote.previousAngle = this.random.nextFloat() * (float)(Math.PI * 2.0);
      mote.spin = (this.random.nextFloat() - 0.5F) * 0.11F;
      mote.vx = 0.006 + this.random.nextDouble() * 0.018;
      mote.vz = -0.008 + this.random.nextDouble() * 0.015;
      if (mode == Weather.AUTUMN) {
         mote.sprite = this.random.nextInt(LEAVES.length);
         mote.size = 0.075F + this.random.nextFloat() * 0.105F;
         mote.vy = -0.027 - this.random.nextDouble() * 0.030;
         mote.color = LEAF_COLORS[this.random.nextInt(LEAF_COLORS.length)];
      } else {
         mote.size = 0.028F + this.random.nextFloat() * 0.052F;
         mote.vy = -0.018 - this.random.nextDouble() * 0.024;
         mote.color = 0xFFF5F8FF;
      }
      mote.light = this.level.getBrightness(LightLayer.BLOCK, pos) / 15.0F;
      this.airborne.add(mote);
   }

   private void settle(Mote mote, BlockHitResult hit) {
      BlockPos support = hit.getBlockPos().immutable();
      mote.position = mote.previous = hit.getLocation().add(0.0, 0.007 + this.random.nextDouble() * 0.009, 0.0);
      mote.angle = mote.previousAngle = this.random.nextFloat() * (float)(Math.PI * 2.0);
      this.leaves.computeIfAbsent(support, key -> new LeafPatch(this.level.getBlockState(key))).objects.add(mote);
   }

   public void render(Weather mode) {
      if (this.level == null) {
         return;
      }
      Vec3 camera = MC.gameRenderer.mainCamera().position();
       float partial = MC.getDeltaTracker().getGameTimeDeltaPartialTick(true);
       if (mode == Weather.SNOW) {
          this.snowfall.render(this.level, this.ticks + partial);
          return;
       }
      Vector3f right = MC.gameRenderer.mainCamera().rotation().transform(new Vector3f(1.0F, 0.0F, 0.0F));
      Vector3f up = MC.gameRenderer.mainCamera().rotation().transform(new Vector3f(0.0F, 1.0F, 0.0F));
      Vec3 forward = new Vec3(MC.gameRenderer.mainCamera().forwardVector());

      if (mode == Weather.AUTUMN) {
         for (int sprite = 0; sprite < LEAVES.length; sprite++) {
            AmbienceBatch.begin(LEAVES[sprite]);
            for (Map.Entry<BlockPos, LeafPatch> entry : this.leaves.entrySet()) {
               if (entry.getKey().distToCenterSqr(camera.x, camera.y, camera.z) > 48.0 * 48.0) {
                  continue;
               }
               for (Mote leaf : entry.getValue().objects) {
                  if (leaf.sprite != sprite || !this.inFront(leaf.position, camera, forward)) {
                     continue;
                  }
                   double cos = Math.cos(leaf.angle) * leaf.size * GROUND_LEAF_SCALE;
                   double sin = Math.sin(leaf.angle) * leaf.size * GROUND_LEAF_SCALE;
                  Vec3 a = new Vec3(cos, 0.0, sin);
                  Vec3 b = new Vec3(-sin * 0.72, 0.0, cos * 0.72);
                  this.quad(leaf.position, a, b, this.color(leaf, mode, camera, 1.0F));
               }
            }
            AmbienceBatch.flush();
         }
      }

      this.visible.clear();
      for (Mote mote : this.airborne) {
         if (this.inFront(mote.position, camera, forward)) {
            this.visible.add(mote);
         }
      }
      Comparator<Mote> order = Comparator.comparingDouble((Mote mote) -> mote.position.distanceToSqr(camera)).reversed();
      this.visible.sort(order);
      int sprite = 0;
      AmbienceBatch.begin(mode == Weather.AUTUMN ? LEAVES[sprite] : SNOW);
      for (Mote mote : this.visible) {
         if (mode == Weather.AUTUMN && mote.sprite != sprite) {
            AmbienceBatch.flush();
            sprite = mote.sprite;
            AmbienceBatch.begin(LEAVES[sprite]);
         }
         Vec3 position = mote.previous.lerp(mote.position, partial);
         float fade = Math.min(1.0F, (mote.age + partial) / 10.0F);
         int color = this.color(mote, mode, camera, fade);
         Vec3 a;
         Vec3 b;
         if (mode == Weather.AUTUMN) {
            float angle = mote.previousAngle + (mote.angle - mote.previousAngle) * partial;
            this.rotation.identity().rotationXYZ(angle * 0.71F, angle * 0.43F + (float)mote.phase, angle);
            this.rotation.transform(this.axisX.set(mote.size, 0.0F, 0.0F));
            this.rotation.transform(this.axisY.set(0.0F, mote.size * 0.76F, 0.0F));
            a = new Vec3(this.axisX);
            b = new Vec3(this.axisY);
         } else {
            a = new Vec3(right).scale(mote.size);
            b = new Vec3(up).scale(mote.size);
         }
         this.quad(position, a, b, color);
      }
      AmbienceBatch.flush();
   }

   private boolean inFront(Vec3 position, Vec3 camera, Vec3 forward) {
      Vec3 relative = position.subtract(camera);
      return relative.dot(forward) > -0.5 && relative.lengthSqr() < 52.0 * 52.0;
   }

   private int color(Mote mote, Weather mode, Vec3 camera, float fade) {
      double distance = Math.sqrt(mote.position.distanceToSqr(camera));
      double edge = Math.clamp((42.0 - horizontalDistance(mote.position, camera)) / 9.0, 0.0, 1.0);
      float ambient = mode == Weather.AUTUMN ? 0.88F : 0.85F;
      float light = Math.max(ambient, mote.light);
      int fog = mode == Weather.AUTUMN ? 0xDCC6A5 : 0x8795AB;
      float fogAmount = (float)Math.clamp((distance - 12.0) / 55.0, 0.0, 0.62);
      int r = blend((int)((mote.color >> 16 & 255) * light), fog >> 16 & 255, fogAmount);
      int g = blend((int)((mote.color >> 8 & 255) * light), fog >> 8 & 255, fogAmount);
      int b = blend((int)((mote.color & 255) * light), fog & 255, fogAmount);
      int alpha = (int)((mote.color >>> 24) * fade * edge);
      return alpha << 24 | r << 16 | g << 8 | b;
   }

   private void quad(Vec3 position, Vec3 a, Vec3 b, int color) {
      AmbienceBatch.quad(position.subtract(a).add(b), position.add(a).add(b), position.add(a).subtract(b), position.subtract(a).subtract(b), color);
   }

   public void reset() {
      this.snowfall.reset();
      this.airborne.clear();
      this.leaves.clear();
      this.visible.clear();
      this.level = null;
      this.lastCamera = null;
      this.seeded = false;
      this.spawnRemainder = 0.0;
      this.ticks = 0;
   }

   private static Identifier image(String name) {
      return Identifier.fromNamespaceAndPath("templar", "textures/ambience/" + name + ".png");
   }

   private static int blend(int a, int b, float factor) {
      return (int)(a + (b - a) * factor);
   }

   private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
      double x = a.x - b.x;
      double z = a.z - b.z;
      return x * x + z * z;
   }

   private static double horizontalDistance(Vec3 a, Vec3 b) {
      return Math.sqrt(horizontalDistanceSqr(a, b));
   }

   private static final class Mote {
      private Vec3 previous;
      private Vec3 position;
      private double vx;
      private double vy;
      private double vz;
      private double phase;
      private float size;
      private float angle;
      private float previousAngle;
      private float spin;
      private float light;
      private int color;
      private int sprite;
      private int age;
   }

   private static final class LeafPatch {
      private final BlockState support;
      private final List<Mote> objects = new ArrayList<>();

      private LeafPatch(BlockState support) {
         this.support = support;
      }
   }
}
