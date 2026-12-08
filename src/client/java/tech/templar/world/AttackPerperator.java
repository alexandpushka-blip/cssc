package tech.templar.world;
import tech.templar.base.event.Attack;
import tech.templar.base.module.ClickType;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.EventPhase;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Packet;
import tech.templar.base.event.ItemUseEvent;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.render.BlurAware;
import tech.templar.render.Pose;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.util.world.ElytraActiveUtil;
import tech.templar.util.world.IsInWebUtil;
import tech.templar.util.system.SetTimerUtil;
import tech.templar.util.net.Sprint;
import tech.templar.util.system.TaskScheduler;
import tech.templar.util.system.TimeTask;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import lombok.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.features.module.movement.AirStuck;

public class AttackPerperator implements Listener, BlurAware {
   public BooleanSupplier spaceOnly = () -> true;
   public BooleanSupplier onlyCrits = () -> true;
   public BooleanSupplier smartCrits = () -> true;
   public BooleanSupplier raycast = () -> true;
   public DoubleSupplier range = () -> 3.0;
   public BooleanSupplier randomizeClicks = () -> false;
   public BooleanSupplier attackIfEat = () -> true;
   public BooleanSupplier tpsSync = () -> true;
   public BooleanSupplier attackThroughWalls = () -> true;
   public DoubleSupplier fov = () -> 360.0;
   public Supplier<ClickType> clickType = () -> ClickType.v1_9;
   public int cooldownTicks;
   public int cooldownSwapTicks;
   public int shieldBreakerCooldown;
   public int foundedTicks;
   public LivingEntity target;
   public boolean swapped;
   public boolean skipTick;
   public ItemStack itemStack;
   public int attackId;
   public int attackIdPrev;

   public AttackPerperator() {
      EventBus.register(this);
   }

   @Override
   public void onEvent(Event event) {
      if (mc.player != null) {
         if (event instanceof Sprint e && this.target != null && this.canStopSprinting()) {
            e.setSprinting(false);
         }

         if (event instanceof TickEvent) {
            if (this.cooldownTicks > 0) {
               this.cooldownTicks = Math.max(0, this.cooldownTicks - Math.max(1, (int)(1.0F / SetTimerUtil.getTimer())));
            }

            if (this.shieldBreakerCooldown > 0) {
               this.shieldBreakerCooldown = Math.max(0, this.shieldBreakerCooldown - Math.max(1, (int)(1.0F / SetTimerUtil.getTimer())));
            }

            this.skipTick = false;
         }

         if (event instanceof PostMotionEvent) {
            this.attackId++;
         }

         if (event instanceof Packet e && e.getPacket() instanceof ServerboundSetCarriedItemPacket packet) {
            if (this.itemStack != null && mc.player.getInventory().getItem(packet.getSlot()).getItem() == this.itemStack.getItem()) {
               return;
            }

            this.itemStack = mc.player.getMainHandItem();
            this.swapped = true;
         }

         if (event instanceof Attack) {
            this.swapped = false;
         }

         if (event instanceof ItemUseEvent e && e.getType() == EventPhase.PRE && this.skipTick) {
            e.cancel();
            this.skipTick = false;
         }
      }
   }

   public void handleAttack() {
      if (mc.player != null && this.target != null) {
         if (pc.itemUseTicks != 0) {
            if (mc.player.isUsingItem()) {
               if (mc.player.getActiveItem().getItem() == Items.SHIELD
                  && (
                     Simulated.simulateLocalPlayer(1).fallDistance > 0.0F
                           && this.isRaycastHit()
                           && mc.player.getAttackStrengthScale(0.5F) > (this.swapped ? 0.94F : 0.9F)
                        || this.canAttack()
                  )
                  && this.cooldownTicks == 0) {
                  mc.gameMode.releaseUsingItem(mc.player);
                  this.skipTick = true;
                  return;
               }

               if (!this.attackIfEat.getAsBoolean()) {
                  return;
               }
            }

            if (this.target.isBlocking() && this.isRaycastHit() && this.shieldBreakerCooldown == 0) {
               int slot = BasicThrowUtil.find(stack -> stack.getItem() instanceof AxeItem, 9, 45);
               int slotHotbar = BasicThrowUtil.find(stack -> stack.getItem() instanceof AxeItem, 0, 9);
               int previousSlot = mc.player.getInventory().getSelectedSlot();
               boolean attacked = false;
               if (mc.player.getMainHandItem().getItem() instanceof AxeItem) {
                  mc.gameMode.attack(mc.player, this.target);
                  mc.player.swing(InteractionHand.MAIN_HAND);
                  attacked = true;
               }

               if (mc.player.getOffhandItem().getItem() instanceof AxeItem) {
                  mc.gameMode.attack(mc.player, this.target);
                  mc.player.swing(InteractionHand.MAIN_HAND);
                  attacked = true;
               }

               if (slotHotbar != -1) {
                  mc.player.getInventory().setSelectedSlot(slotHotbar);
                  mc.gameMode.attack(mc.player, this.target);
                  mc.player.swing(InteractionHand.MAIN_HAND);
                  if (slot != previousSlot) {
                     swapManager.silentBack(previousSlot);
                  }

                  attacked = true;
               }

               if (slot != -1) {
                  swapManager.swap(0, slot, 8, ContainerInput.SWAP);
                  TaskScheduler.addTimeTask(new TimeTask(() -> 0, () -> {
                     mc.player.getInventory().setSelectedSlot(8);
                     mc.gameMode.attack(mc.player, this.target);
                     mc.player.swing(InteractionHand.MAIN_HAND);
                     if (slot != previousSlot) {
                        swapManager.silentBack(previousSlot);
                     }

                     swapManager.swap(0, slot, 8, ContainerInput.SWAP);
                  }, () -> this.target != null));
                  attacked = true;
               }

               if (attacked) {
                  this.shieldBreakerCooldown = 8;
                  return;
               }
            }

            if (this.canAttack()) {
               if (this.foundedTicks > 0) {
                  if (pc.clickedButNotClosedWithPacket) {
                     return;
                  }

                  mc.gameMode.attack(mc.player, this.target);
                  mc.player.swing(InteractionHand.MAIN_HAND);
                  this.cooldownTicks = 10;
                  this.attackIdPrev = this.attackId;
                  this.attackId = 0;
               }
            }
         }
      }
   }

   public boolean canAttack() {
      double effectiveJumpHeight = mc.player.maxUpStep();
      Vec3 jumpVec = new Vec3(0.0, effectiveJumpHeight, 0.0);
      Vec3 allowedMovement = mc.player.collide(jumpVec);
      boolean notCrit = mc.player.isInLava()
         || mc.player.onClimbable()
         || Templar.getInstance().getModuleManager().find(AirStuck.class).isEnabled()
         || mc.player.getPose() == net.minecraft.world.entity.Pose.SWIMMING && mc.player.isUnderWater()
         || mc.player.hasEffect(MobEffects.LEVITATION)
         || mc.player.hasEffect(MobEffects.BLINDNESS)
         || IsInWebUtil.isInWeb()
         || mc.player.isFallFlying()
         || mc.player.isPassenger()
         || mc.player.getAbilities().flying
         || allowedMovement.y < mc.player.maxUpStep() - 0.5 && mc.player.onGround()
         || mc.player.onGround() && !mc.options.keyJump.isDown() && !this.spaceOnly.getAsBoolean();
      return (
            mc.player.getAttackStrengthScale(0.5F / SetTimerUtil.getTimer()) > (this.swapped && !notCrit ? 0.94F : (notCrit ? 0.85F : 0.91F))
               || (
                     pc.viaVersionProtocol() >= 0 && pc.viaVersionProtocol() < 767
                        ? mc.player.getMainHandItem().getDisplayName().getString().equals("1.21 Mace")
                           && mc.player.getMainHandItem().getItem() == Items.NETHERITE_AXE
                        : mc.player.getMainHandItem().getItem() instanceof MaceItem
                  )
                  && mc.player.fallDistance > 2.5
         )
         && this.canCrit(notCrit)
         && this.cooldownTicks <= 0
         && Math.abs(this.attackId - this.attackIdPrev) >= 0
         && this.isRaycastHit();
   }

   public boolean isRaycastHit() {
      AABB box = this.target.getBoundingBox();
      Rotation rotation = new Rotation(mc.player.getYRot(), mc.player.getXRot());
      boolean raycast = !this.raycast.getAsBoolean()
         || DidRayTraceHitUtil.rayTrace(rotation, this.range.getAsDouble(), box)
         || this.rayTraceTarget(new Rotation(pc.LastYaw, pc.LastPitch));
      if (!raycast) {
         return false;
      } else if (this.attackThroughWalls.getAsBoolean()) {
         return true;
      } else if (DidRayTraceHitUtil.raycastLikeMinecraft(rotation.getYaw(), rotation.getPitch(), this.range.getAsDouble()) instanceof BlockHitResult blockHit) {
         BlockState state = mc.level.getBlockState(blockHit.getBlockPos());
         return state.isAir();
      } else {
         return true;
      }
   }

   public boolean rayTraceTarget(Rotation rotation) {
      if (mc.player.isFallFlying() && this.target.isFallFlying()) {
         return mc.player.getEyePosition().distanceTo(ElytraActiveUtil.elytraPredict(this.target)) < 2.0;
      }

      AABB box = this.target.getBoundingBox();
      return DidRayTraceHitUtil.rayTrace(rotation, this.range.getAsDouble(), box);
   }

   public boolean canCrit(boolean notCrit) {
      if (this.onlyCrits.getAsBoolean() && !notCrit) {
         if (mc.player.getDeltaMovement().y > 0.4 && pc.velocityTicks <= 1) {
            BlockPos position = mc.player.blockPosition();
            MutableBlockPos block = new MutableBlockPos(position.getX(), position.getY(), position.getZ());

            for (int y = position.getY(); y > 0; y--) {
               block.setY(y);
               if (mc.level.getBlockState(block).isSolid()) {
                  return true;
               }
            }
         }

         if (mc.player.isInWater()) {
            boolean ticksNotCritical = true;
            Simulated simulated = Simulated.simulateLocalPlayer(0);

            for (int i = 0; i < 10; i++) {
               if (simulated.fallDistance > 0.0F && !simulated.touchingWater) {
                  ticksNotCritical = false;
                  break;
               }

               if (i < 9) {
                  simulated.tick();
               }
            }

            if (ticksNotCritical && !pc.sprinting) {
               return true;
            }
         }

         return mc.player.fallDistance > 0.0 && !pc.sprinting && (pc.airpackets <= 2 || !Simulated.simulateLocalPlayer(1).onGround);
      } else {
         return true;
      }
   }

   public boolean canStopSprinting() {
      double effectiveJumpHeight = mc.player.maxUpStep();
      Vec3 jumpVec = new Vec3(0.0, effectiveJumpHeight, 0.0);
      Vec3 allowedMovement = mc.player.collide(jumpVec);
      boolean notCrit = mc.player.isInLava()
         || mc.player.onClimbable()
         || Templar.getInstance().getModuleManager().find(AirStuck.class).isEnabled()
         || mc.player.getPose() == net.minecraft.world.entity.Pose.SWIMMING && mc.player.isUnderWater()
         || mc.player.hasEffect(MobEffects.LEVITATION)
         || mc.player.hasEffect(MobEffects.BLINDNESS)
         || IsInWebUtil.isInWeb()
         || mc.player.isFallFlying()
         || mc.player.isPassenger()
         || mc.player.getAbilities().flying
         || allowedMovement.y < mc.player.maxUpStep() - 0.5 && mc.player.onGround()
         || mc.player.onGround() && !mc.options.keyJump.isDown() && !this.spaceOnly.getAsBoolean();
      return this.onlyCrits.getAsBoolean() && !notCrit && Simulated.simulateLocalPlayer(1).fallDistance > 0.0F && this.cooldownTicks == 0
         || mc.player.isUnderWater() && this.isRaycastHit() && this.cooldownTicks <= 1
         || mc.player.isUnderWater() && this.cooldownTicks >= 9;
   }

   @Generated
   public void setRange(DoubleSupplier range) {
      this.range = range;
   }

   @Generated
   public int getCooldownTicks() {
      return this.cooldownTicks;
   }

   @Generated
   public void setCooldownTicks(int cooldownTicks) {
      this.cooldownTicks = cooldownTicks;
   }

   @Generated
   public int getCooldownSwapTicks() {
      return this.cooldownSwapTicks;
   }

   @Generated
   public void setCooldownSwapTicks(int cooldownSwapTicks) {
      this.cooldownSwapTicks = cooldownSwapTicks;
   }

   @Generated
   public int getShieldBreakerCooldown() {
      return this.shieldBreakerCooldown;
   }

   @Generated
   public int getFoundedTicks() {
      return this.foundedTicks;
   }

   @Generated
   public void setFoundedTicks(int foundedTicks) {
      this.foundedTicks = foundedTicks;
   }

   @Generated
   public void setTarget(LivingEntity target) {
      this.target = target;
   }
}
