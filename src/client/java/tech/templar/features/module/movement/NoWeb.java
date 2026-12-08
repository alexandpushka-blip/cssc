package tech.templar.features.module.movement;

import java.util.Arrays;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.base.module.Category;
import tech.templar.base.event.Event;
import tech.templar.base.event.EntityTravelEvent;
import tech.templar.base.event.WebInsideEvent;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;

@ModuleInfo(name = "NoWeb", category = Category.Movement)
public class NoWeb extends Module {
   public static final int V_1_9 = 107;
   public static final int V_1_18_2 = 758;
   public static final int V_1_19_4 = 762;
   public static final double SIMULATION_THRESHOLD = 0.001;
   public static final double NUMERIC_MARGIN = 1.0E-4;
   public static final double COBWEB_XZ = 0.25;
   public static final double COBWEB_Y = 0.05F;
   public static final double WEAVING_XZ = 0.5;
   public static final double WEAVING_Y = 0.25;
   public static final double MODERN_HORIZONTAL_AXIS = 0.149;
   public static final double MODERN_ASCENT = 0.014;
   public static final double MODERN_DESCENT = 0.124;
   public static final double LEGACY_GROUND_HORIZONTAL_AXIS = 0.111;
   public static final double LEGACY_AIR_HORIZONTAL_AXIS = 0.0585;
   public Object webLevel;
   public int webTick = Integer.MIN_VALUE;
   public int webStreak;
   public boolean boostPending;
   public int lastPushableTick = Integer.MIN_VALUE;
   public int lastHardEntityTick = Integer.MIN_VALUE;
   public final int[] recentPushableCounts = new int[3];
   public int pushableCountIndex;

   @Override
   public void onEvent(Event event) {
      if (mc.player != null && mc.level != null) {
         if (event instanceof WebInsideEvent) {
            int protocol = pc.viaVersionProtocol();
            if (protocol > 0 && protocol < 758 && !mc.options.keyShift.isDown()) {
               Vec3 velocity = mc.player.getDeltaMovement();
               mc.player.setDeltaMovement(velocity.x, 0.0, velocity.z);
            }

            if (this.webTick != mc.player.tickCount) {
               this.webStreak = this.webLevel == mc.level && this.webTick == mc.player.tickCount - 1 ? this.webStreak + 1 : 1;
            }

            this.webLevel = mc.level;
            this.webTick = mc.player.tickCount;
            this.boostPending = true;
         } else if (event instanceof EntityTravelEvent travel && travel.getEntity() == mc.player) {
            this.applySimulatedWebMovement(travel.getInput());
         }
      } else {
         this.reset();
      }
   }

   public void applySimulatedWebMovement(Vec3 travelInput) {
      if (this.boostPending) {
         this.boostPending = false;
         if (this.webLevel == mc.level
            && mc.player.tickCount - this.webTick == 1
            && this.canSimulate()
            && this.intersectsWeb(mc.player.getBoundingBox().deflate(1.0E-5))) {
            int protocol = pc.viaVersionProtocol();
            if (protocol > 0) {
               int verticalIntent = mc.options.keyJump.isDown() ? 1 : (mc.options.keyShift.isDown() ? -1 : 0);
               boolean weaving = mc.player.hasEffect(MobEffects.WEAVING);
               double stuckXZ = weaving ? 0.5 : (verticalIntent <= 0 ? 0.24 : 0.25);
               double stuckY = weaving ? 0.25 : 0.05F;
               Vec3 input = this.movementFromInput(travelInput, this.frictionInfluencedSpeed(protocol));
               Vec3 current = mc.player.getDeltaMovement();
               Vec3 ordinaryMovement = current.add(input).multiply(stuckXZ, stuckY, stuckXZ);
               Vec3 heading = new Vec3(input.x, 0.0, input.z);
               if (heading.horizontalDistanceSqr() > 1.0E-10) {
                  heading = heading.normalize();
               } else {
                  heading = Vec3.ZERO;
               }

               boolean legacy = protocol < 758;
               double horizontalUncertainty = 0.0;
               int nearbyPushables = this.countPushableEntities(mc.player.getBoundingBox());
               this.recentPushableCounts[this.pushableCountIndex++ % this.recentPushableCounts.length] = nearbyPushables;
               if (nearbyPushables > 0) {
                  this.lastPushableTick = mc.player.tickCount;
               }

               boolean hardEntityNow = this.nearHardEntity(mc.player.getBoundingBox());
               if (hardEntityNow) {
                  this.lastHardEntityTick = mc.player.tickCount;
               }

               boolean hardEntityRecent = this.lastHardEntityTick != Integer.MIN_VALUE && mc.player.tickCount - this.lastHardEntityTick <= 3;
               if (hardEntityRecent && mc.player.tickCount - this.lastHardEntityTick <= 2) {
                  horizontalUncertainty += 0.1;
               }

               double verticalUncertainty = 0.0;
               if (hardEntityRecent && mc.player.tickCount - this.lastHardEntityTick <= 2) {
                  verticalUncertainty += 0.1;
               }

               double horizontalAxisAllowance = protocol >= 758
                  ? Math.max(horizontalUncertainty, mc.player.hasEffect(MobEffects.LEVITATION) ? 0.03725 : 0.149)
                  : Math.max(
                     horizontalUncertainty,
                     protocol >= 107 && this.webStreak > 1 ? (mc.player.onGround() ? 0.086 : (mc.player.isSprinting() ? 0.0585 : 0.0575)) : 0.0
                  );
               double largestHeadingAxis = Math.max(Math.abs(heading.x), Math.abs(heading.z));
               if (protocol < 758 && protocol >= 107) {
                  horizontalAxisAllowance = Math.max(0.0, horizontalAxisAllowance - Math.max(Math.abs(ordinaryMovement.x), Math.abs(ordinaryMovement.z)));
               }

               double horizontalScale = largestHeadingAxis > 1.0E-7 ? horizontalAxisAllowance / largestHeadingAxis : 0.0;
               if (protocol >= 758) {
                  if (verticalIntent > 0) {
                     verticalUncertainty = Math.max(verticalUncertainty, 0.014);
                  } else if (verticalIntent < 0) {
                     verticalUncertainty = Math.max(verticalUncertainty, this.webStreak > 1 ? 0.124 : 0.014);
                  }
               }

               double verticalCorrection = legacy
                  ? (verticalIntent < 0 ? -0.118 : 0.0) - ordinaryMovement.y
                  : (verticalIntent == 0 ? -ordinaryMovement.y : verticalIntent * verticalUncertainty);
               Vec3 freeMovement = new Vec3(heading.x * horizontalScale, verticalCorrection, heading.z * horizontalScale);
               double directReduction = 0.0;
               if (hardEntityRecent) {
                  directReduction += 1.2;
               }

               boolean glitchBlock = protocol < 107 && this.nearLegacyGlitchBlock(mc.player.getBoundingBox());
               if (glitchBlock) {
                  directReduction += 0.25;
               }

               double budget = Math.max(0.0, 9.0E-4 + directReduction);
               Vec3 objective = new Vec3(heading.x, legacy ? 0.0 : verticalIntent, heading.z).normalize();
               Vec3 proposed = ordinaryMovement.add(freeMovement).add(objective.scale(budget));
               Vec3 chosen = this.largestValidMovement(ordinaryMovement, proposed, hardEntityNow, glitchBlock);
               Vec3 targetBeforeStuck = new Vec3(chosen.x / stuckXZ, chosen.y / stuckY, chosen.z / stuckXZ);
               Vec3 adjustedVelocity = targetBeforeStuck.subtract(input);
               if (!(adjustedVelocity.subtract(current).lengthSqr() < 1.0E-7)) {
                  mc.player.setDeltaMovement(adjustedVelocity);
               }
            }
         } else {
            this.reset();
         }
      }
   }

   public boolean nearHardEntity(AABB box) {
      for (Entity entity : mc.level.getEntities(mc.player, box.inflate(1.0))) {
         if (entity instanceof AbstractBoat || entity instanceof Shulker || entity instanceof HappyGhast) {
            return true;
         }
      }

      return false;
   }

   public Vec3 largestValidMovement(Vec3 ordinary, Vec3 proposed, boolean hardEntity, boolean glitchBlock) {
      if (this.validMovement(proposed, hardEntity, glitchBlock)) {
         return proposed;
      }

      double low = 0.0;
      double high = 1.0;

      for (int i = 0; i < 18; i++) {
         double mid = (low + high) * 0.5;
         Vec3 candidate = ordinary.lerp(proposed, mid);
         if (this.validMovement(candidate, hardEntity, glitchBlock)) {
            low = mid;
         } else {
            high = mid;
         }
      }

      return ordinary.lerp(proposed, low);
   }

   public boolean validMovement(Vec3 movement, boolean hardEntity, boolean glitchBlock) {
      AABB box = mc.player.getBoundingBox();
      Vec3 clipped = mc.player.collide(movement);
      AABB destination = box.move(clipped);
      return hardEntity && !this.nearHardEntity(destination) ? false : !glitchBlock || this.nearLegacyGlitchBlock(destination);
   }

   public int countPushableEntities(AABB box) {
      int count = 0;

      for (Entity entity : mc.level.getEntities(mc.player, box.inflate(0.5))) {
         if (entity.isPushable() && !(entity instanceof AbstractBoat)) {
            count++;
         }
      }

      return count;
   }

   public boolean nearLegacyGlitchBlock(AABB box) {
      AABB search = box.inflate(0.2);
      MutableBlockPos cursor = new MutableBlockPos();

      for (int x = Mth.floor(search.minX); x <= Mth.floor(search.maxX); x++) {
         for (int y = Mth.floor(search.minY); y <= Mth.floor(search.maxY); y++) {
            for (int z = Mth.floor(search.minZ); z <= Mth.floor(search.maxZ); z++) {
               Block block = mc.level.getBlockState(cursor.set(x, y, z)).getBlock();
               if (block == Blocks.CHEST
                  || block == Blocks.TRAPPED_CHEST
                  || block == Blocks.ANVIL
                  || block == Blocks.CHIPPED_ANVIL
                  || block == Blocks.DAMAGED_ANVIL) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public boolean intersectsWeb(AABB box) {
      MutableBlockPos cursor = new MutableBlockPos();

      for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX - 1.0E-7); x++) {
         for (int y = Mth.floor(box.minY); y <= Mth.floor(box.maxY - 1.0E-7); y++) {
            for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ - 1.0E-7); z++) {
               if (mc.level.getBlockState(cursor.set(x, y, z)).is(Blocks.COBWEB)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public Vec3 movementFromInput(Vec3 input, float speed) {
      double squared = input.lengthSqr();
      if (squared < 1.0E-7) {
         return Vec3.ZERO;
      }

      Vec3 scaled = (squared > 1.0 ? input.normalize() : input).scale(speed);
      float yaw = mc.player.getYRot() * (float) (Math.PI / 180.0);
      float sin = Mth.sin(yaw);
      float cos = Mth.cos(yaw);
      return new Vec3(scaled.x * cos - scaled.z * sin, 0.0, scaled.z * cos + scaled.x * sin);
   }

   public float frictionInfluencedSpeed(int protocol) {
      if (mc.player.onGround()) {
         float friction = mc.level.getBlockState(mc.player.getOnPos()).getBlock().getFriction();
         return (float)(mc.player.getAttributeValue(Attributes.MOVEMENT_SPEED) * (0.21600002F / (friction * friction * friction)));
      } else if (protocol >= 762) {
         return mc.player.isSprinting() ? 0.025999999F : 0.02F;
      } else {
         return mc.player.isSprinting() ? 0.026F : 0.02F;
      }
   }

   public boolean canSimulate() {
      return !mc.player.isPassenger()
         && !mc.player.isSpectator()
         && !mc.player.getAbilities().flying
         && !mc.player.isFallFlying()
         && !mc.player.isInWater()
         && !mc.player.isInLava();
   }

   public void reset() {
      this.webLevel = null;
      this.webTick = Integer.MIN_VALUE;
      this.webStreak = 0;
      this.boostPending = false;
      this.lastPushableTick = Integer.MIN_VALUE;
      this.lastHardEntityTick = Integer.MIN_VALUE;
      Arrays.fill(this.recentPushableCounts, 0);
      this.pushableCountIndex = 0;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reset();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.reset();
   }
}
