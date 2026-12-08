package tech.templar.features.module.combat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.Vec2;
import tech.templar.Templar;
import tech.templar.base.event.Event;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.PreMotionEvent;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.ColorMode;
import tech.templar.util.player.AuraFreeCorrection;
import tech.templar.util.player.TriggerInputSync;
import tech.templar.util.player.TriggerRaycast;
import tech.templar.util.player.TriggerRaycast.Candidate;
import tech.templar.util.player.TriggerRaycast.Hit;
import tech.templar.util.player.TriggerRaycast.Ray;
import tech.templar.util.player.TriggerRotationSync.Rotation;
import tech.templar.world.RotationBuilder;
import tech.templar.world.RotationHandler;
import tech.templar.world.RotationResolver;
import tech.templar.world.DroidMultipoint;
import tech.templar.world.AimRotationController;
import tech.templar.world.ContactAim;
import tech.templar.world.DroidRotationController;

/** Shared attack rules, contact-aware aim, and a free camera. */
@ModuleInfo(name = "KillAura", desc = "Плавная наводка и удары с логикой Trigger Bot, свободная камера", category = Category.Combat)
public final class KillAura extends TriggerBot {
   public final ColorMode rotationType = new ColorMode("Ротация") {
      @Override
      public void setValue(String value) {
         super.setValue("Droid".equalsIgnoreCase(value) ? "Droid" : "Smooth");
      }
   }.values("Smooth", "Droid").defaultValue("Smooth");
   private final DroidRotationController droid = new DroidRotationController();
   private final ContactAim contact = new ContactAim();
   private final AuraFreeCorrection movementCorrection = new AuraFreeCorrection();
   private String lastRotationType = "Smooth";
   public LivingEntity target;
   private boolean serverInputSuppressed;
   private LocalPlayer suppressedPlayer;
   private ClientPacketListener suppressedConnection;

   @Override
   public List<Setting<?>> getSettings() {
      if (this.settingsCache == null) {
         this.settingsCache = new ArrayList<>(List.of(this.rotationType, this.customRange, this.range, this.hitMode, this.critsOnJump,
            this.noEating, this.noWalls, this.breakShield, this.targets, this.onlyWeapon));
         for (Setting<?> setting : this.settingsCache) setting.setModule(this);
      }
      return this.settingsCache;
   }

   @Override
   public void onEnable() {
      RotationHandler.getInstance();
      super.onEnable();
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof UpdateEvent) this.updateAim();
      super.onEvent(event);
   }

   private void updateAim() {
      this.checkOwner();
      if (!this.rotationType.getValue().equals(this.lastRotationType)) {
         this.droid.reset();
         this.cancelReset();
         RotationHandler handler = RotationHandler.instance;
         if (handler != null && handler.priorityOwner == this) handler.stopRotation();
         this.lastRotationType = this.rotationType.getValue();
      }
      if (!this.canRun() || this.onlyWeapon.getValue() && !isWeapon(mc.player.getMainHandItem())) {
         this.suspend();
         return;
      }
      ItemStack stack = mc.player.getMainHandItem();
      LivingEntity previous = this.target;
      if (!this.selectable(this.target, stack)) {
         this.target = null;
         double nearest = Double.POSITIVE_INFINITY;
         double range = this.attackRange(stack);
         for (Entity entity : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(range), EntitySelector.CAN_BE_PICKED)) {
            if (entity instanceof LivingEntity candidate && this.selectable(candidate, stack)) {
               double distance = nearestPoint(mc.player.getEyePosition(), candidate.getBoundingBox()).distanceToSqr(mc.player.getEyePosition());
               if (distance < nearest || distance == nearest && this.target != null && candidate.getId() < this.target.getId()) {
                  nearest = distance;
                  this.target = candidate;
               }
            }
         }
      }
      if (this.target == null) {
         this.suspend();
         return;
      }
      if (previous != this.target && !this.timing.resetAttacked()) this.cancelReset();
      if (previous != this.target) this.contact.reset();
      long now = System.nanoTime();
      if (this.contact.update(this.target.getBoundingBox(), mc.player.getEyePosition(),
         ContactAim.overlaps(mc.player.getBoundingBox(), this.target.getBoundingBox()), now)) this.cancelReset();
      if (this.rotationType.is("Droid")) {
         Vec3 point = this.droid.prepare(this.aimFrame(now, this.attackReady(now)));
         if (point != null) {
            RotationHandler.builder(point).owner(this).droid(this.droid).speed(52.0F, 44.0F)
               .returnSpeed(48.0F, 36.0F).timeout(2).priority(2).quantize(true).silent().apply();
         }
      } else {
          RotationBuilder smooth = this.contact.holding()
             ? RotationHandler.builder(new tech.templar.world.Rotation(mc.player.getYRot(), mc.player.getXRot()))
             : RotationHandler.builder(this.aimPoint(this.target));
          smooth
            .owner(this).profile(RotationBuilder.Profile.SMOOTH)
            .speed(48.0F, 36.0F).returnSpeed(48.0F, 36.0F).acceleration(14.0F)
            .timeout(2).priority(2).quantize(true).silent().apply();
       }
    }

   private AimRotationController.Frame aimFrame(long now, boolean attackReady) {
      return new AimRotationController.Frame(this.target,
          this.target.getUUID().getMostSignificantBits() ^ this.target.getUUID().getLeastSignificantBits(), now,
          mc.player.tickCount, this.target.getBoundingBox(), this.target.position(),
          this.target.getDeltaMovement().scale(20.0), mc.player.getDeltaMovement().scale(20.0),
          mc.player.getEyePosition(), mc.player.getYRot(), mc.player.getXRot(),
          this.attackRange(mc.player.getMainHandItem()), attackReady, this::visible,
          ContactAim.overlaps(mc.player.getBoundingBox(), this.target.getBoundingBox()));
     }

   private boolean attackReady(long now) {
      boolean mace = mc.player.getMainHandItem().is(Items.MACE) && mc.player.getDeltaMovement().y < 0.0 && mc.player.fallDistance >= 1.5;
      return this.timing.ready(now, mace) && (mace || mc.player.getAttackStrengthScale(0.0F) > .80F);
   }

   private boolean selectable(LivingEntity candidate, ItemStack stack) {
      if (candidate == null || !EntitySelector.CAN_BE_PICKED.test(candidate) || !this.validTarget(candidate, stack)) return false;
      double range = this.attackRange(stack);
      Vec3 eye = mc.player.getEyePosition();
       if (nearestPoint(eye, candidate.getBoundingBox()).distanceToSqr(eye) > range * range) return false;
       if (this.rotationType.is("Droid")) {
         return DroidMultipoint.visiblePoint(candidate.getBoundingBox(), eye, range, this::visible) != null;
       }
       return !this.noWalls.getValue() || mc.level.clip(new ClipContext(eye, this.aimPoint(candidate),
          ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
    }

    private Vec3 aimPoint(LivingEntity candidate) {
       if (candidate == this.target && this.contact.holding())
          return ContactAim.forward(mc.player.getEyePosition(), mc.player.getYRot(), mc.player.getXRot());
      AABB box = candidate.getBoundingBox();
      Vec3 chest = new Vec3((box.minX + box.maxX) * 0.5, box.minY + box.getYsize() * 0.6, (box.minZ + box.maxZ) * 0.5);
      Vec3 eye = mc.player.getEyePosition();
      double range = this.attackRange(mc.player.getMainHandItem());
      return chest.distanceToSqr(eye) <= range * range ? chest : nearestPoint(eye, box);
   }

   private boolean visible(Vec3 point) {
      return !this.noWalls.getValue() || mc.level.clip(new ClipContext(mc.player.getEyePosition(), point,
         ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
   }

   @Override
    protected boolean rotationAllowsAttack(LivingEntity target) {
       long now = System.nanoTime();
       if (this.contact.blocked(now) || ContactAim.overlaps(mc.player.getBoundingBox(), target.getBoundingBox())) return false;
       return !this.rotationType.is("Droid") || this.droid.allowsAttack(target, now, mc.player.getEyePosition(),
         target.getBoundingBox(), this.attackRange(mc.player.getMainHandItem()), mc.player.getYRot(), mc.player.getXRot(), this::visible);
   }

   @Override
    protected void onAttackRecorded(long now) {
       if (this.rotationType.is("Droid")) this.droid.attacked(now);
   }

   private static Vec3 nearestPoint(Vec3 eye, AABB box) {
      return new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y, box.minY, box.maxY),
         Mth.clamp(eye.z, box.minZ, box.maxZ));
   }

   @Override
    protected EntityHitResult crosshairHit(ItemStack stack) {
       if (!this.ownsRotation() || !this.selectable(this.target, stack)) return null;
       long now = System.nanoTime();
       if (this.contact.update(this.target.getBoundingBox(), mc.player.getEyePosition(),
          ContactAim.overlaps(mc.player.getBoundingBox(), this.target.getBoundingBox()), now)) this.cancelReset();
       if (this.contact.blocked(now)) return null;
      Rotation sent = pc.triggerRotation.rotationFor(mc.getConnection().getConnection(), mc.player);
      if (sent == null) return null;
      double range = this.attackRange(stack);
      Vec3 eye = mc.player.getEyePosition();
      Ray currentRay = Ray.aimed(eye, mc.player.getViewVector(1.0F), range);
      Ray sentRay = Ray.aimed(eye, mc.player.calculateViewVector(sent.pitch(), sent.yaw()), range);
      List<Candidate<Entity>> candidates = new ArrayList<>();
      for (Entity entity : mc.level.getEntities(mc.player, currentRay.searchBounds().minmax(sentRay.searchBounds()).inflate(1.0),
         EntitySelector.CAN_BE_PICKED)) {
         boolean inside = entity.canBePickedFromInside();
         AABB box = entity.getBoundingBox();
         if (entity.getRootVehicle() == mc.player.getRootVehicle() && !(inside && box.contains(eye))) continue;
         candidates.add(new Candidate<>(entity, box, box, inside));
      }
      Hit<Entity> hit = TriggerRaycast.pickAim(currentRay, sentRay, candidates,
         this.wallDistanceSquared(currentRay), this.wallDistanceSquared(sentRay));
      return hit != null && hit.entity() == this.target ? new EntityHitResult(hit.entity(), hit.location()) : null;
   }

   @Override
   protected void onMovementEvent(Event event) {
      if (event instanceof PreMotionEvent) {
         this.checkOwner();
         if (!this.canRun()) this.suspend();
         else this.sendServerInput();
      }
      if (event instanceof PostMotionEvent && this.timing.releasing() && mc.player != null && mc.getConnection() != null) {
         this.timing.movementSent(pc.triggerInput.released(mc.getConnection().getConnection(), mc.player), true);
      }
   }

   @Override
   protected boolean forwardRequested() {
      return mc.player.input.keyPresses.forward();
   }

   @Override
   protected boolean resetAllowsAttack(LivingEntity target) {
      return this.timing.canAttackReset(target) && pc.triggerInput.released(mc.getConnection().getConnection(), mc.player);
   }

   private void sendServerInput() {
      if (this.timing.releasing()) {
         this.rememberSuppression();
         mc.getConnection().send(new ServerboundPlayerInputPacket(TriggerInputSync.serverInput(mc.player.input.keyPresses, true)));
         mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
      } else {
         this.restoreServerInput();
      }
   }

   private void rememberSuppression() {
      this.serverInputSuppressed = true;
      this.suppressedPlayer = mc.player;
      this.suppressedConnection = mc.getConnection();
   }

   private void restoreServerInput() {
      if (!this.serverInputSuppressed) return;
      if (mc.player == this.suppressedPlayer && mc.getConnection() == this.suppressedConnection
         && mc.getConnection() != null && mc.getConnection().getConnection().isConnected()) {
         mc.getConnection().send(new ServerboundPlayerInputPacket(mc.player.input.keyPresses));
         mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, mc.player.isSprinting()
            ? ServerboundPlayerCommandPacket.Action.START_SPRINTING : ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
         if (!pc.triggerInput.sameInput(mc.getConnection().getConnection(), mc.player, mc.player.input.keyPresses)
            || pc.triggerInput.sprinting(mc.getConnection().getConnection(), mc.player) != mc.player.isSprinting()) return;
      }
      this.serverInputSuppressed = false;
      this.suppressedPlayer = null;
      this.suppressedConnection = null;
   }

   @Override
   protected void cancelReset() {
      super.cancelReset();
      this.restoreServerInput();
   }

   @Override
   protected void suspend() {
      super.suspend();
      this.droid.reset();
      this.contact.reset();
      this.target = null;
      RotationHandler handler = RotationHandler.instance;
      if (handler != null && handler.priorityOwner == this) handler.stopRotation();
   }

   private boolean ownsRotation() {
      RotationHandler handler = RotationHandler.instance;
      return handler != null && handler.priorityOwner == this && handler.isRotating() && handler.silentRotation;
   }

   private static KillAura active() {
      Templar templar = Templar.getInstance();
      if (templar == null || templar.getModuleManager() == null) return null;
      KillAura aura = templar.getModuleManager().find(KillAura.class);
      return aura != null && aura.isEnabled() && mc.player != null ? aura : null;
   }

   public static Input correctInput(Input input, Vec2 finalMovement) {
      KillAura aura = instance();
      if (aura == null) return input;
      if (!aura.isEnabled() || mc.player == null) {
         aura.movementCorrection.clear();
         return input;
      }
       aura.checkOwner();
       if (!aura.canRun()) {
         aura.suspend();
         aura.movementCorrection.clear();
         return input;
      }
      aura.timing.inputTick(mc.player.tickCount);
      if (!aura.ownsRotation()) {
         aura.movementCorrection.clear();
         return input;
      }
      return aura.movementCorrection.capture(mc.player, mc.getConnection(), mc.player.tickCount, input, finalMovement,
         RotationResolver.getFreeYaw(), mc.player.getYRot());
   }

   public static float movementYaw(float original) {
      KillAura aura = instance();
      // A completed input frame stays valid until this tick ends, including a mid-tick disable/target loss.
      return aura != null && mc.player != null
         ? aura.movementCorrection.yaw(mc.player, mc.getConnection(), mc.player.tickCount, original) : original;
   }

   private static KillAura instance() {
      Templar templar = Templar.getInstance();
      return templar != null && templar.getModuleManager() != null ? templar.getModuleManager().find(KillAura.class) : null;
   }

   public static Input serverInput(Input input) {
      KillAura aura = active();
      boolean releasing = aura != null && aura.timing.releasing();
      if (releasing) aura.rememberSuppression();
      return TriggerInputSync.serverInput(input, releasing);
   }

   public static boolean serverSprinting(boolean original) {
      KillAura aura = active();
      return original && !(aura != null && aura.timing.releasing());
   }

   /** Complete a cancelled restoration on later motion ticks, including after the module is disabled. */
   public static void flushServerInput() {
      Templar templar = Templar.getInstance();
      if (templar == null || templar.getModuleManager() == null) return;
      KillAura aura = templar.getModuleManager().find(KillAura.class);
      if (aura != null && !aura.timing.releasing()) aura.restoreServerInput();
   }
}
