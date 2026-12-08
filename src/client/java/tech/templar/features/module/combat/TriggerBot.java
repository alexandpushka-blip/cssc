package tech.templar.features.module.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.base.event.Attack;
import tech.templar.base.event.Event;
import tech.templar.base.event.Move;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.SetConditionEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.render.OnRenderUtil;
import tech.templar.util.net.Sprint;
import tech.templar.util.player.TriggerAttackRules;
import tech.templar.util.player.TriggerAttackRules.Environment;
import tech.templar.util.player.TriggerAttackRules.TargetSelection;
import tech.templar.util.player.TriggerAttackRules.Window;
import tech.templar.util.player.TriggerTiming;
import tech.templar.util.player.TriggerRaycast;
import tech.templar.util.player.TriggerRaycast.Candidate;
import tech.templar.util.player.TriggerRaycast.Hit;
import tech.templar.util.player.TriggerRaycast.Ray;
import tech.templar.util.player.TriggerRotationSync.Rotation;
import tech.templar.util.player.TriggerShieldBreak;
import tech.templar.util.text.ClientText;

@ModuleInfo(name = "Trigger Bot", desc = "Удары под прицелом: только криты или умные криты", category = Category.Combat)
public class TriggerBot extends Module {
   public final Glow customRange = new Glow("Своя дальность").defaultValue(true);
   public final Size range = new Size("Дальность атаки") {
      @Override
      public String getDisplayName() { return ClientText.label("Дальность, блоки"); }
   }.mmi(1.0F, 6.0F, 0.1F).defaultValue(3.0F)
      .setVisible(this.customRange::getValue);
   public final ColorMode hitMode = new ColorMode("Режим ударов").values("Только криты", "Умные криты")
      .defaultValue("Умные криты");
   public final Glow critsOnJump = new Glow("Криты при зажатом прыжке").defaultValue(false);
   public final Glow noEating = new Glow("Не бить когда ешь").defaultValue(true);
   public final Glow noWalls = new Glow("Не бить через стены").defaultValue(true);
   public final Glow breakShield = new Glow("Ломать щит").defaultValue(true);
   public final Targets targets = new Targets("Таргеты").values(
      new Glow("Мобы").defaultValue(false),
      new Glow("Мирные").defaultValue(false),
      new Glow("Игроки").defaultValue(true),
      new Glow("Голые").defaultValue(true),
      new Glow("Голые инвизки").defaultValue(false),
      new Glow("Друзья").defaultValue(false)
   );
   public final Glow onlyWeapon = new Glow("Только с оружием").defaultValue(true);
   protected final TriggerTiming timing = new TriggerTiming();
   private final TriggerAttackRules.FallTracker fall = new TriggerAttackRules.FallTracker();
   private LocalPlayer owner;
   private int selectedSlot = -1;
   private Item heldItem;
   private int webTick = Integer.MIN_VALUE;
   private boolean inWeb;
   private boolean ownAttack;
   private Attack ownAttackEvent;

   @Override
   public void onEnable() {
      Templar templar = Templar.getInstance();
      if (templar != null && templar.getModuleManager() != null) {
         for (Module module : templar.getModuleManager().getModules()) {
            if (module != this && module instanceof TriggerBot && module.isEnabled()) module.setEnabled(false);
         }
      }
      this.suspend();
      this.checkOwner();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.suspend();
      super.onDisable();
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof Attack attack) {
         if (this.ownAttack) {
            this.ownAttackEvent = attack;
         } else if (!attack.isCancelled()) {
            this.checkOwner();
            this.cancelReset();
            this.recordAttack();
         }
         return;
      }
      this.onMovementEvent(event);
      // The current camera and mouse input are available after this frame's world extraction/render.
      if (!(event instanceof WorldRenderEvent)) return;
      if (!this.canRun()) {
         this.suspend();
         return;
      }
      this.checkOwner();
      ItemStack stack = mc.player.getMainHandItem();
      if (this.onlyWeapon.getValue() && !isWeapon(stack)) {
         this.suspend();
         return;
      }
      int slot = mc.player.getInventory().getSelectedSlot();
      if (slot != this.selectedSlot || stack.getItem() != this.heldItem) {
         this.cancelReset();
         this.selectedSlot = slot;
         this.heldItem = stack.getItem();
      }
      Environment environment = this.environment();
      double verticalSpeed = mc.player.getDeltaMovement().y;
      boolean fallen = this.fall.update(mc.player.getY(), mc.player.fallDistance, verticalSpeed, environment.allowsFall());
      Window window = TriggerAttackRules.window(this.hitMode.is("Умные криты"), this.critsOnJump.getValue(),
         mc.options.keyJump.isDown(), environment, fallen,
         verticalSpeed, mc.player.getAttackStrengthScale(0.0F), stack.is(Items.MACE), mc.player.fallDistance);
      LivingEntity target = this.crosshairTarget(stack);
      if (this.breakShield.getValue() && target instanceof Player player && isBlockingShield(player)) {
         int axeSlot = TriggerShieldBreak.findAxeSlot(slot,
            candidate -> mc.player.getInventory().getItem(candidate).getItem() instanceof AxeItem);
         if (axeSlot >= 0 && this.crosshairTarget(mc.player.getInventory().getItem(axeSlot)) == target) {
            if (!this.timing.resetAttacked()) this.cancelReset();
            if (this.timing.ready(System.nanoTime())) this.breakShield(player, axeSlot);
            return;
         }
      }
      if (this.timing.resetting() && !this.timing.resetAttacked()
         && (!this.timing.targets(target) || window != Window.FALLING || !this.forwardRequested())) {
         this.cancelReset();
      }
      if (target == null || window == Window.NONE || !this.timing.ready(System.nanoTime(), window == Window.SMASH)) return;
      if (window == Window.FALLING) {
         if (this.timing.resetting()) {
            if (!this.resetAllowsAttack(target)) return;
         } else if (this.shouldResetSprint()) {
            this.timing.beginReset(target, mc.player.tickCount, ThreadLocalRandom.current().nextInt(2, 5));
            return;
         }
      }
      this.attack(target);
   }

   protected void onMovementEvent(Event event) {
      if (event instanceof Sprint sprint && this.timing.releasing()) sprint.setSprinting(false);
      if (event instanceof SetConditionEvent condition && this.timing.releasing()) condition.setCondition(false);
      if (event instanceof PostMotionEvent && this.timing.releasing() && mc.player == this.owner) {
         this.timing.movementSent(!mc.player.input.keyPresses.forward() && !mc.player.input.hasForwardImpulse(),
            !mc.player.isSprinting());
      }
   }

   protected boolean resetAllowsAttack(LivingEntity target) {
      return this.timing.canAttackReset(target) && !mc.player.input.keyPresses.forward()
         && !mc.player.input.hasForwardImpulse() && !mc.player.isSprinting();
   }

   protected boolean shouldResetSprint() {
      return this.forwardRequested() && mc.player.input.hasForwardImpulse() && mc.player.isSprinting();
   }

   protected boolean canRun() {
      return !(mc.player == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null
         || mc.getConnection() == null || !mc.getConnection().getConnection().isConnected()
         || !mc.isWindowActive() || mc.isPaused() || mc.getCameraEntity() != mc.player
         || !mc.player.isAlive() || mc.player.isSpectator()
         || !TriggerAttackRules.allowsItemUse(this.noEating.getValue(), mc.player.isUsingItem(),
            mc.options.keyUse.isDown(), mc.player.getUseItem().getUseAnimation())
         || !mc.mouseHandler.isMouseGrabbed() || mc.gameMode.isDestroying());
   }

   /** Apply after other movement modules; the physical key mapping stays intact for automatic restoration. */
   public static void filterMovement(Move movement) {
       Templar templar = Templar.getInstance();
       if (templar == null || templar.getModuleManager() == null) return;
       TriggerBot trigger = templar.getModuleManager().find(TriggerBot.class);
       if (trigger == null || !trigger.isEnabled() || !trigger.timing.resetting()) return;
       if (!trigger.canRun() || mc.player != trigger.owner) {
          trigger.suspend();
          return;
       }
       boolean suppress = movement.isKeyStatePass()
           ? trigger.timing.inputTick(mc.player.tickCount) : trigger.timing.releasing();
       if (suppress) {
          movement.setForward(Math.min(0.0F, movement.getForward()));
          movement.setSprint(false);
          mc.player.setSprinting(false);
       }
   }

   private boolean attack(LivingEntity target) {
      // Rebuild all rays immediately before sending; a pending reset never retains attack permission.
      if (!this.canRun() || this.crosshairTarget(mc.player.getMainHandItem()) != target) {
         this.cancelReset();
         return false;
      }
      if (!this.rotationAllowsAttack(target)) return false;
      this.ownAttack = true;
      this.ownAttackEvent = null;
      try {
         mc.gameMode.attack(mc.player, target);
      } finally {
         this.ownAttack = false;
      }
      if (this.ownAttackEvent == null || !this.ownAttackEvent.isCancelled()) {
         this.recordAttack();
         mc.player.swing(InteractionHand.MAIN_HAND);
         return true;
      }
      return false;
   }

   private static boolean isBlockingShield(Player player) {
      return player.isBlocking() && player.getUseItem().getItem() instanceof ShieldItem;
   }

   private void breakShield(Player target, int axeSlot) {
      LocalPlayer attacker = mc.player;
      var gameMode = mc.gameMode;
      var connection = mc.getConnection();
      int previousSlot = attacker.getInventory().getSelectedSlot();
      TriggerShieldBreak.attack(previousSlot, axeSlot, slot -> {
         attacker.getInventory().setSelectedSlot(slot);
         if (mc.player == attacker && mc.gameMode == gameMode && mc.getConnection() == connection) {
            gameMode.ensureHasSentCarriedItem();
         }
      }, () -> mc.player == attacker && mc.gameMode == gameMode && mc.getConnection() == connection
         && isBlockingShield(target) && this.attack(target));
   }

   protected LivingEntity crosshairTarget(ItemStack stack) {
      EntityHitResult hit = this.crosshairHit(stack);
      if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) return null;
      return this.validTarget(target, stack) ? target : null;
   }

    protected boolean validTarget(LivingEntity target, ItemStack stack) {
      if (target == mc.player || target.level() != mc.level || target.isRemoved() || !target.isAlive()
         || target instanceof ArmorStand || !target.isAttackable() || target.isInvulnerable()) return false;
      if (!this.customRange.getValue() && !mc.player.isWithinAttackRange(stack, target.getBoundingBox(), 0.0)) return false;
      Templar templar = Templar.getInstance();
      TargetSelection selection = new TargetSelection(this.targets.isEnabled("Мобы"), this.targets.isEnabled("Мирные"),
         this.targets.isEnabled("Игроки"), this.targets.isEnabled("Голые"), this.targets.isEnabled("Голые инвизки"),
         this.targets.isEnabled("Друзья"));
      if (target instanceof Player player) {
         if (player.isSpectator() || player.isCreative()) return false;
         boolean friend = templar.getFriendManager().isFriend(player);
         if (!selection.allowsPlayer(friend, player.getArmorValue() == 0,
            player.isInvisible() || player.hasEffect(MobEffects.INVISIBILITY))) return false;
         if (!friend && mc.player.isAlliedTo(player)) return false;
      } else if (!(target instanceof Mob) || target.isInvisibleTo(mc.player) || mc.player.isAlliedTo(target)
         || !selection.allowsMob(target instanceof Enemy || target.getType().getCategory() == MobCategory.MONSTER)) {
         return false;
      }
      AntiBot antiBot = templar.getModuleManager().find(AntiBot.class);
      return antiBot == null || !antiBot.isEnabled() || !AntiBot.isBot(target);
   }

   protected EntityHitResult crosshairHit(ItemStack stack) {
        Camera camera = mc.gameRenderer.mainCamera();
        if (!camera.isInitialized() || camera.entity() != mc.player) return null;
        Rotation sent = pc.triggerRotation.rotationFor(mc.getConnection().getConnection(), mc.player);
        if (sent == null) return null;
        double blocks = this.attackRange(stack);
       Vec3 eye = mc.player.getEyePosition();
        Ray playerRay = Ray.aimed(eye, mc.player.getViewVector(1.0F), blocks);
        Ray sentRay = Ray.aimed(eye, mc.player.calculateViewVector(sent.pitch(), sent.yaw()), blocks);
       // Camera distance/view bob only affect the visual ray; attack distance is always measured from the eyes.
       Ray cameraRay = Ray.screenCenter(camera.position(), OnRenderUtil.modelViewMatrix,
          OnRenderUtil.projectionMatrix, eye, blocks);
       if (cameraRay == null) return null;
       float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        AABB search = playerRay.searchBounds().minmax(cameraRay.searchBounds()).minmax(sentRay.searchBounds()).inflate(1.0);
       List<Candidate<Entity>> candidates = new ArrayList<>();
       for (Entity entity : mc.level.getEntities(mc.player, search, EntitySelector.CAN_BE_PICKED)) {
          AABB bounds = entity.getBoundingBox();
          boolean inside = entity.canBePickedFromInside();
          if (entity.getRootVehicle() == mc.player.getRootVehicle() && !(inside && bounds.contains(eye))) continue;
          // EntityRenderer interpolates xOld/yOld/zOld; getPosition(partial) uses different tick history.
          float entityPartial = mc.level.tickRateManager().isEntityFrozen(entity) ? 1.0F : partial;
          AABB renderedBounds = bounds.move(entity.oldPosition().lerp(entity.position(), entityPartial).subtract(entity.position()));
          candidates.add(new Candidate<>(entity, bounds, renderedBounds, inside));
       }
        // A local mouse turn alone never permits an attack before its normal movement update is queued.
        Hit<Entity> hit = TriggerRaycast.pick(playerRay, cameraRay, sentRay, candidates,
           this.wallDistanceSquared(playerRay), this.wallDistanceSquared(cameraRay), this.wallDistanceSquared(sentRay));
       return hit == null ? null : new EntityHitResult(hit.entity(), hit.location());
   }

   protected final double attackRange(ItemStack stack) {
      return TriggerRaycast.rangeBlocks(this.customRange.getValue(), this.range.getValue(),
         mc.player.getAttackRangeWith(stack).effectiveMaxRange(mc.player));
   }

   protected double wallDistanceSquared(Ray ray) {
       if (!this.noWalls.getValue()) return Double.POSITIVE_INFINITY;
       HitResult block = mc.level.clip(new ClipContext(ray.origin(), ray.end(),
          ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
       return block.getType() == HitResult.Type.MISS ? Double.POSITIVE_INFINITY
          : ray.origin().distanceToSqr(block.getLocation());
   }

   protected static boolean isWeapon(ItemStack stack) {
      return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SPEARS) || stack.is(Items.MACE);
   }

   private Environment environment() {
       if (this.webTick != mc.player.tickCount) {
          this.webTick = mc.player.tickCount;
          this.inWeb = false;
          AABB box = mc.player.getBoundingBox().deflate(1.0E-7);
          for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
             Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
             if (mc.level.getBlockState(pos).is(Blocks.COBWEB)) {
                this.inWeb = true;
                break;
             }
          }
       }
       return new Environment(mc.player.onGround(), mc.player.isInWater(), mc.player.isInLava(),
          mc.player.isFallFlying(), mc.player.onClimbable(), this.inWeb, mc.player.isPassenger(),
          mc.player.getAbilities().flying, mc.player.hasEffect(MobEffects.BLINDNESS));
   }

   protected boolean forwardRequested() {
       return mc.options.keyUp.isDown() && !mc.options.keyDown.isDown();
   }

    private void recordAttack() {
      long now = System.nanoTime();
      this.timing.attacked(now, ThreadLocalRandom.current().nextLong(520L, 581L));
      this.onAttackRecorded(now);
    }

   protected boolean rotationAllowsAttack(LivingEntity target) { return true; }
   protected void onAttackRecorded(long now) { }

   protected final void checkOwner() {
       if (this.owner != mc.player) {
          this.suspend();
          this.timing.reset();
          this.owner = mc.player;
       }
   }

   protected void cancelReset() {
      this.timing.cancelReset();
   }

   protected void suspend() {
        this.cancelReset();
       this.fall.reset();
       this.webTick = Integer.MIN_VALUE;
       this.selectedSlot = -1;
       this.heldItem = null;
   }
}
