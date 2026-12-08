package tech.templar.world;
import tech.templar.render.BlurAware;
import tech.templar.render.Camera;
import tech.templar.util.math.CalculateFovUtil;
import tech.templar.util.world.Filter;
import tech.templar.util.math.GetNearestPointUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import lombok.Generated;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TargetFinder implements BlurAware {
   public LivingEntity target;
   public LivingEntity lastTarget;
   public DoubleSupplier range = () -> 3.0;
   public DoubleSupplier elytraRange = () -> 30.0;
   public BooleanSupplier throughWalls = () -> true;
   public BooleanSupplier elytraHighPriority = () -> true;
   public BooleanSupplier saveCurrentTarget = () -> true;
   public BooleanSupplier fovPriority = () -> true;
   public List<Filter<?>> entityFilters = new ArrayList<>();
   public final ArrayList<LivingEntity> candidateBuffer = new ArrayList<>();
   public boolean candidateBufferInUse;
   public int foundedTicks;

   public LivingEntity findTarget() {
      if (mc.player == null) {
         return null;
      }

      if (this.saveCurrentTarget.getAsBoolean() && this.target != null && this.isValid(this.target)) {
         return this.target;
      }

      boolean borrowed = !this.candidateBufferInUse;
      List<LivingEntity> candidates = borrowed ? this.candidateBuffer : new ArrayList<>();
      if (borrowed) {
         this.candidateBufferInUse = true;
      }

      try {
         this.collectTargets(candidates);
         if (candidates.isEmpty()) {
            this.target = null;
            return null;
         }

         LivingEntity best = candidates.getFirst();

         for (int i = 1; i < candidates.size(); i++) {
            LivingEntity candidate = candidates.get(i);
            if (this.compareTargets(candidate, best) < 0) {
               best = candidate;
            }
         }

         this.foundedTicks = 0;
         this.target = best;
         this.lastTarget = this.target;
         return this.target;
      } finally {
         if (borrowed) {
            candidates.clear();
            this.candidateBufferInUse = false;
         }
      }
   }

   public int compareTargets(LivingEntity a, LivingEntity b) {
      int pa = this.getPriority(a);
      int pb = this.getPriority(b);
      if (pa != pb) {
         return Integer.compare(pb, pa);
      }

      if (this.elytraHighPriority.getAsBoolean()) {
         boolean ae = this.hasElytra(a);
         boolean be = this.hasElytra(b);
         if (ae != be) {
            return ae ? -1 : 1;
         }
      }

      if (this.fovPriority.getAsBoolean()) {
         return Float.compare(this.viewAngleScore(a), this.viewAngleScore(b));
      }

      Vec3 eyes = mc.player.getEyePosition();
      return Double.compare(eyes.distanceToSqr(this.targetingPoint(a)), eyes.distanceToSqr(this.targetingPoint(b)));
   }

   public void updateTicks() {
      this.foundedTicks++;
   }

   public boolean hasElytra(LivingEntity entity) {
      return entity.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA;
   }

   public void collectTargets(List<LivingEntity> list) {
      for (net.minecraft.world.entity.Entity e : mc.level.getEntities().getAll()) {
         if (e instanceof LivingEntity le && le != mc.player && this.isValid(le)) {
            list.add(le);
         }
      }
   }

   public float viewAngleScore(LivingEntity target) {
      Vec3 point = this.targetingPoint(target);
      Rotation rot = CalculateFovUtil.calculate(point);
      net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
      float viewYaw = camera.yaw();
      float viewPitch = camera.xRot();
      return CalculateFovUtil.calculateFov(viewYaw, viewPitch, rot.getYaw(), rot.getPitch());
   }

   public boolean isValid(LivingEntity target) {
      if (this.entityFilters.isEmpty()) {
         throw new IllegalStateException("entityFilters is empty");
      }

      if (!(target instanceof LocalPlayer)
         && target.isAlive()
         && !target.isInvulnerable()
         && !target.isSpectator()
         && !(target instanceof Player player && player.isCreative())) {
         double maxRange = mc.player.isFallFlying() ? this.elytraRange.getAsDouble() : this.range.getAsDouble();
         Vec3 point = this.targetingPoint(target);
         if (mc.player.getEyePosition().distanceTo(point) > maxRange) {
            return false;
         } else {
            return !this.throughWalls.getAsBoolean() && !this.canSeePoint(point) ? false : this.getPriority(target) != Integer.MIN_VALUE;
         }
      } else {
         return false;
      }
   }

   public Vec3 targetingPoint(LivingEntity target) {
      return GetNearestPointUtil.getNearestPoint(target.getBoundingBox(), 0.0);
   }

   public int getPriority(LivingEntity target) {
      int max = Integer.MIN_VALUE;

      for (Filter<?> filter : this.entityFilters) {
         if (filter.type().isInstance(target) && this.testPredicate(filter, target)) {
            max = Math.max(max, filter.priority());
         }
      }

      return max;
   }

   public boolean canSeePoint(Vec3 point) {
      BlockHitResult result = mc.level
         .clip(new ClipContext(mc.player.getEyePosition(), point, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, mc.player));
      return result.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
   }

   public <T extends net.minecraft.world.entity.Entity> boolean testPredicate(Filter<T> filter, net.minecraft.world.entity.Entity entity) {
      return filter.predicate().test(filter.type().cast(entity));
   }

   @Generated
   public LivingEntity getTarget() {
      return this.target;
   }

   @Generated
   public void setTarget(LivingEntity target) {
      this.target = target;
   }

   @Generated
   public LivingEntity getLastTarget() {
      return this.lastTarget;
   }

   @Generated
   public void setLastTarget(LivingEntity lastTarget) {
      this.lastTarget = lastTarget;
   }

   @Generated
   public int getFoundedTicks() {
      return this.foundedTicks;
   }
}
