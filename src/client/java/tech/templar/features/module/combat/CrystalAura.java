package tech.templar.features.module.combat;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import lombok.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.util.combat.Action;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.util.math.BoundsUtil;
import tech.templar.util.math.CalculateFovUtil;
import tech.templar.base.module.Category;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.event.ContinueAttackEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.TickPostEvent;
import tech.templar.base.event.ScreenCheckEvent;
import tech.templar.base.event.AttackInputEvent;
import tech.templar.world.DidRayTraceHitUtil;
import tech.templar.base.event.Event;
import tech.templar.util.world.FaceDefensive;
import tech.templar.util.world.GetExplosionDamageUtil;
import tech.templar.util.math.GetNearestPointUtil;
import tech.templar.util.world.GetSelfExplosionDamageUtil;
import tech.templar.base.event.AttackUpdateEvent;
import tech.templar.base.event.StartAttackEvent;
import tech.templar.base.setting.Glow;
import tech.templar.util.world.IsInWebUtil;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Move;
import tech.templar.util.world.PlaceData;
import tech.templar.world.RangeTargetFinder;
import tech.templar.render.BoxRenderQueue;
import tech.templar.world.Rotation;
import tech.templar.world.RotationHandler;
import tech.templar.network.SendPacketUtil;
import tech.templar.base.event.SetPressedEvent;
import tech.templar.world.Simulated;
import tech.templar.base.setting.Size;
import tech.templar.world.TargetFinder;
import tech.templar.world.CrystalPlacement;
import tech.templar.util.render.UpdateUtil;
import tech.templar.base.event.EventPhase;
import tech.templar.util.world.PlaceObstruction;
import tech.templar.util.render.VisualData;

@ModuleInfo(name = "CrystalAura", category = Category.Combat)
public class CrystalAura extends Module {
   public final Glow yakorAura = new Glow("Якори").defaultValue(false);
   public final Glow podkop = new Glow("Копать").defaultValue(false);
   public final Size minimumDamage = new Size("Минимальный урон").mmi(1.0F, 36.0F, 0.5F).defaultValue(15.0F);
   public final Size maximumSelfDamage = new Size("Максимальный самоурон").mmi(0.0F, 36.0F, 0.5F).defaultValue(12.0F);
   public final TargetFinder targetFinder = new RangeTargetFinder()
      .range(() -> 8.0)
      .elytraRange(() -> 8.0)
      .saveCurrentTarget(() -> true)
      .filterEntities(Player.class, p -> !Templar.getInstance().getFriendManager().isFriend(p.getScoreboardName()), 0)
      .elytraHighPriority(() -> false);
   public PlaceData placeData;
   public PlaceData prevData;
   public Player transparencyTarget;
   public Rotation rotation;
   public final ConcurrentLinkedQueue<VisualData> visualDatas = new ConcurrentLinkedQueue<>();
   public boolean started;
   public Simulated simulated;
   public Simulated simulated2;
   public Simulated simulated3;

   public CrystalAura() {
      BoxRenderQueue.register(this.visualDatas, this::onWorldRender);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.placeData = null;
      this.transparencyTarget = null;
      UpdateUtil.invalidate();
      this.rotation = null;
      this.started = false;
      this.targetFinder.setTarget(null);
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof TickEvent) {
         this.transparencyTarget = null;
      }

      if (mc.player != null) {
         if (event instanceof TickPostEvent) {
            this.placeData = null;
            this.rotation = null;
            this.simulated = null;
            this.simulated2 = null;
            this.simulated3 = null;
            int obsidianSlot = BasicThrowUtil.find(Items.OBSIDIAN, 0, 9);
            int crystalSlot = BasicThrowUtil.find(Items.END_CRYSTAL, 0, 9);
            int anchorSlot = BasicThrowUtil.find(Items.RESPAWN_ANCHOR, 0, 9);
            int glowStoneSlot = BasicThrowUtil.find(Items.GLOWSTONE, 0, 9);
            if ((obsidianSlot == -1 || crystalSlot == -1) && this.yakorAura.getValue() && (anchorSlot == -1 || glowStoneSlot == -1)) {
               return;
            }

            LivingEntity target = this.targetFinder.findTarget();
            if (target == null) {
               return;
            }

            this.transparencyTarget = (Player)target;
            this.simulated = Simulated.simulateOtherPlayer((Player)target, 2);
            this.simulated2 = Simulated.simulateOtherPlayer((Player)target, 1);
            this.simulated3 = Simulated.simulateOtherPlayer((Player)target, 1);
            PlaceData finalData = null;
            if (obsidianSlot != -1 && crystalSlot != -1) {
               if (this.podkop.getValue()) {
                  finalData = this.findBreak((Player)target);
                  PlaceData obsidianData = this.findPlaceObsidian((Player)target);
                  if (obsidianData.damage() >= this.minimumDamage.getValue().floatValue()) {
                     finalData = obsidianData;
                  }

                  PlaceData crystalData = this.findPlaceCrystal((Player)target);
                  if (crystalData.damage() >= this.minimumDamage.getValue().floatValue()) {
                     finalData = crystalData;
                  }

                  PlaceData crystalAttackData = this.findCrystalAttack((Player)target);
                  if (crystalAttackData.damage() - 5.0 > this.minimumDamage.getValue().floatValue()) {
                     finalData = crystalAttackData;
                  }
               } else {
                  finalData = this.findPlaceObsidian((Player)target);
                  PlaceData crystalData = this.findPlaceCrystal((Player)target);
                  if (crystalData.damage() >= finalData.damage() - 2.0) {
                     finalData = crystalData;
                  }

                  PlaceData crystalAttackData = this.findCrystalAttack((Player)target);
                  if (crystalAttackData.damage() >= finalData.damage() || crystalAttackData.damage() - 5.0 > this.minimumDamage.getValue().floatValue()) {
                     finalData = crystalAttackData;
                  }
               }
            }

            if (anchorSlot != -1 && glowStoneSlot != -1 && this.yakorAura.getValue()) {
               PlaceData yakorPlaceData = this.findPlaceYakor((Player)target);
               if (finalData == null) {
                  finalData = yakorPlaceData;
               }

               if (yakorPlaceData.damage() >= finalData.damage() || yakorPlaceData.damage() > this.minimumDamage.getValue() + 2.0F) {
                  finalData = yakorPlaceData;
               }

               PlaceData yakorData = this.findYakor((Player)target);
               if (yakorData.damage() >= finalData.damage() || yakorData.damage() > this.minimumDamage.getValue() + 2.0F) {
                  finalData = yakorData;
               }
            }

            if (finalData == null) {
               return;
            }

            this.placeData = finalData;
            this.prevData = finalData;
            if (finalData.action().equals(Action.AWAITING)) {
               return;
            }

            if (finalData.action().equals(Action.ATTACK_CRYSTAL)) {
               if (finalData.rotation() != null && !pc.clickedButNotClosedWithPacket && target.hurtTime <= 7 && pc.flagTicks > 3) {
                  if (DidRayTraceHitUtil.rayTrace(mc.player.getLookAngle(), 3.0, finalData.entity().getBoundingBox())) {
                     RotationHandler.update(
                        new Rotation(mc.player.getYRot() + 1.0E-4F, mc.player.getXRot()), 360.0F, 360.0F, 360.0F, 360.0F, 0, 99999, false
                     );
                     mc.gameMode.attack(mc.player, finalData.entity());
                     SendPacketUtil.sendSilentPacket(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
                  }

                  this.rotation = finalData.rotation();
                  RotationHandler.update(finalData.rotation(), 360.0F, 360.0F, 360.0F, 360.0F, 0, 9999, false);
                  return;
               }

               return;
            }

            if (finalData.pos() == null || finalData.face() == null || finalData.rotation() == null || finalData.damage() == 0.0) {
               return;
            }

            if (Math.abs(Math.abs(pc.LastYaw - pc.PreviousYaw) - pc.yawPlace) < 1.0E-4F
               && pc.yawPlace != 0.0
               && Math.abs(pc.LastYaw - pc.PreviousYaw) != 0.0F) {
               finalData.rotation().setYaw(finalData.rotation().getYaw() + 0.005F);
            }

            RotationHandler.update(finalData.rotation(), 360.0F, 360.0F, 360.0F, 360.0F, 0, 99999, false);
            this.rotation = finalData.rotation();
            if (finalData.action().equals(Action.BREAK)) {
               VisualData data = new VisualData(finalData.pos(), 1.0F, 0.0F, 0.0F);
               data.getAnimation().setValue(1.0);
               this.visualDatas.add(data);
               if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
                  RotationHandler.finishCurrentRotation();
               }

               return;
            }

            int prev = mc.player.getInventory().getSelectedSlot();
            int slot = obsidianSlot;
            if (finalData.action() == Action.CRYSTAL) {
               slot = crystalSlot;
            }

            if (finalData.action() == Action.CHARGE) {
               slot = glowStoneSlot;
            }

            if (finalData.action() == Action.ANCHOR) {
               slot = anchorSlot;
            }

            if (finalData.action() == Action.ANCHOR_BOOM) {
               slot = 0;
            }

            if (slot == -1) {
               return;
            }

            if (finalData.action() == Action.OBSIDIAN || finalData.action() == Action.ANCHOR) {
               VisualData data = new VisualData(finalData.pos().relative(finalData.face()), 0.2F, 0.6F, 1.0F);
               data.getAnimation().setValue(1.0);
               this.visualDatas.add(data);
            }

            if (finalData.action() == Action.CRYSTAL) {
               VisualData data = new VisualData(finalData.pos().above(), 0.68F, 0.58F, 1.0F);
               data.getAnimation().setValue(1.0);
               this.visualDatas.add(data);
            }

            if (finalData.action() == Action.ANCHOR_BOOM) {
               VisualData data = new VisualData(finalData.pos(), 1.0F, 0.95F, 0.0F);
               data.getAnimation().setValue(1.0);
               this.visualDatas.add(data);
            }

            if (Math.abs(Math.abs(pc.LastYaw - pc.PreviousYaw) - pc.yawPlace) >= 1.0E-4F
               || pc.yawPlace == 0.0
               || Math.abs(pc.LastYaw - pc.PreviousYaw) == 0.0F
               || Math.abs(pc.LastYaw - pc.PreviousYaw) <= 2.0F) {
               if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
                  RotationHandler.finishCurrentRotation();
                  SendPacketUtil.sendSilentPacket(
                     new PosRot(
                        pc.LastPosX,
                        pc.LastPosY,
                        pc.LastPosZ,
                        mc.player.getYRot()
                           + (
                              Math.abs(mc.player.getYRot() + -Mth.wrapDegrees(mc.player.getYRot() - finalData.rotation().getYaw()) - pc.yawPlace) < 1.0E-4F
                                 ? 5.0E-4F
                                 : 0.0F
                           )
                           + -Mth.wrapDegrees(mc.player.getYRot() - finalData.rotation().getYaw()),
                        finalData.rotation().getPitch(),
                        pc.LastGround,
                        false
                     )
                  );
               }

               mc.player.getInventory().setSelectedSlot(slot);
               BlockHitResult hitResult = new BlockHitResult(
                  DidRayTraceHitUtil.lookToBlock(finalData.rotation(), finalData.pos(), 8.0), finalData.face(), finalData.pos(), false
               );
               RotationHandler.update(new Rotation(mc.player.getYRot() + 1.0E-4F, mc.player.getXRot()), 360.0F, 360.0F, 360.0F, 360.0F, 0, 99999, false);
               mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hitResult);
               SendPacketUtil.sendSilentPacket(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
               if (slot != prev) {
                  swapManager.silentBack(prev);
               }

               if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
                  SendPacketUtil.sendSilentPacket(
                     new PosRot(pc.LastPosX, pc.LastPosY, pc.LastPosZ, mc.player.getYRot(), mc.player.getXRot(), pc.LastGround, false)
                  );
               }
            }
         }

         if (event instanceof UpdateEvent
            && this.rotation != null
            && (pc.viaVersionProtocol() >= 768 || this.placeData != null && this.placeData.action().equals(Action.ATTACK_CRYSTAL))) {
            RotationHandler.update(this.rotation, 360.0F, 360.0F, 360.0F, 360.0F, 0, 99999, false);
         }

         if (event instanceof Move e) {
            float forward = e.getForward();
            float strafe = e.getStrafe();
            if (forward == 0.0F && strafe == 0.0F || this.rotation == null) {
               return;
            }

            if (!e.isKeyStatePass()) {
               return;
            }

            float cameraYaw = Rotation.cameraYaw();
            float serverYaw = mc.player.getYRot();
            float diff = cameraYaw - serverYaw;
            float inputAngle = (float)Math.toDegrees(Math.atan2(forward, strafe));
            float targetAngle = Mth.wrapDegrees(inputAngle + diff);
            float snapped = Math.round(targetAngle / 45.0F) * 45.0F;
            double snappedRad = Math.toRadians(snapped);
            e.setForward(Math.round((float)Math.sin(snappedRad)));
            e.setStrafe(Math.round((float)Math.cos(snappedRad)));
         }

         if (event instanceof AttackInputEvent e && this.started) {
            e.cancel();
         }

         if (event instanceof ScreenCheckEvent e
            && this.placeData != null
            && this.placeData.face() != null
            && this.placeData.pos() != null
            && this.placeData.rotation() != null
            && (this.placeData.action().equals(Action.BREAK) || this.started)) {
            e.cancel();
         }

         if (event instanceof StartAttackEvent
            && this.started
            && this.placeData != null
            && this.placeData.face() != null
            && this.placeData.pos() != null
            && this.placeData.rotation() != null) {
            mc.missTime = 0;
            mc.hitResult = new BlockHitResult(
               DidRayTraceHitUtil.lookToBlock(this.placeData.rotation(), this.placeData.pos(), 8.0), this.placeData.face(), this.placeData.pos(), false
            );
         }

         if (event instanceof ContinueAttackEvent
            && this.started
            && this.placeData != null
            && this.placeData.face() != null
            && this.placeData.pos() != null
            && this.placeData.rotation() != null) {
            mc.missTime = 0;
            mc.hitResult = new BlockHitResult(
               DidRayTraceHitUtil.lookToBlock(this.placeData.rotation(), this.placeData.pos(), 8.0), this.placeData.face(), this.placeData.pos(), false
            );
         }

         if (event instanceof AttackUpdateEvent e
            && pc.viaVersionProtocol() > 0
            && pc.viaVersionProtocol() < 768
            && this.placeData != null
            && this.placeData.rotation() != null
            && this.placeData.action().equals(Action.BREAK)) {
            if (e.getType().equals(EventPhase.POST)) {
               SendPacketUtil.sendSilentPacket(
                  new PosRot(pc.LastPosX, pc.LastPosY, pc.LastPosZ, mc.player.getYRot(), mc.player.getXRot(), pc.LastGround, false)
               );
            } else {
               SendPacketUtil.sendSilentPacket(
                  new PosRot(
                     pc.LastPosX,
                     pc.LastPosY,
                     pc.LastPosZ,
                     mc.player.getYRot() + -Mth.wrapDegrees(mc.player.getYRot() - this.placeData.rotation().getYaw()),
                     this.placeData.rotation().getPitch(),
                     pc.LastGround,
                     false
                  )
               );
            }
         }

         if (event instanceof SetPressedEvent e) {
            if (this.placeData != null
               && this.placeData.pos() != null
               && this.placeData.rotation() != null
               && this.placeData.face() != null
               && this.placeData.damage() != 0.0
               && this.placeData.action().equals(Action.BREAK)) {
               e.setPressed(!this.started);
               this.started = true;
            } else if (mc.gameMode.destroyDelay == 0) {
               this.started = false;
            }
         }
      }
   }

   public AABB getTransparencyBounds() {
      Player target = this.transparencyTarget;
      return this.isEnabled() && mc.level != null && target != null && target.isAlive() && !target.isRemoved() && target.level() == mc.level
         ? BoundsUtil.bounds(target.getBoundingBox(), this.placeData)
         : null;
   }

   public PlaceData findPlaceObsidian(Player target) {
      BlockPos bestPos = null;
      Direction bestFace = null;
      Rotation bestRotation = null;
      double bestDamage = 0.0;
      double bestAwaitingDamage = 0.0;
      boolean isBreak = false;

      for (int x = -5; x < 5; x++) {
         for (int y = -5; y < 5; y++) {
            for (int z = -5; z < 5; z++) {
               BlockPos checkPos = new BlockPos(
                  mc.player.blockPosition().getX() + x, mc.player.blockPosition().getY() + y, mc.player.blockPosition().getZ() + z
               );
               if (mc.level.getBlockState(checkPos).isSolid()) {
                  CrystalPlacement result = IsInWebUtil.bestFaceCAura(
                     checkPos, target, this.minimumDamage.getValue().floatValue(), this.maximumSelfDamage.getValue().floatValue(), true
                  );
                  if (result.awaitingDamage() > bestAwaitingDamage) {
                     bestAwaitingDamage = result.awaitingDamage();
                  }

                  if (result.direction() != null && result.rotation() != null && !(result.damage() < bestDamage)) {
                     if (result.needToBreak()) {
                        bestPos = target.blockPosition();
                        isBreak = true;
                     } else {
                        if (result.defensivePos() != null) {
                           bestPos = new BlockPos(result.defensivePos());
                        } else {
                           bestPos = new BlockPos(checkPos);
                        }

                        isBreak = false;
                     }

                     bestFace = result.direction();
                     bestRotation = result.rotation();
                     bestDamage = result.damage();
                  }
               }
            }
         }
      }

      return new PlaceData(bestPos, bestFace, Math.max(bestDamage, bestAwaitingDamage), bestRotation, isBreak ? Action.BREAK : Action.OBSIDIAN, null, null);
   }

   public PlaceData findPlaceCrystal(Player target) {
      BlockPos bestPos = null;
      Direction bestFace = null;
      Rotation bestRotation = null;
      double bestDamage = 0.0;
      BlockPos defensivePos = null;
      Direction defensiveFace = null;
      Rotation defensiveRotation = null;
      double defensiveDamage = 0.0;
      boolean isBreak = false;

      for (int x = -5; x < 5; x++) {
         for (int y = -5; y < 5; y++) {
            for (int z = -5; z < 5; z++) {
               BlockPos checkPos = new BlockPos(
                  mc.player.blockPosition().getX() + x, mc.player.blockPosition().getY() + y, mc.player.blockPosition().getZ() + z
               );
               BlockState state = mc.level.getBlockState(checkPos);
               if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) {
                  BlockPos placePos = checkPos.above();
                  BlockPos pidorPos = target.blockPosition();
                  BlockState placeState = mc.level.getBlockState(placePos);
                  if (placeState.isAir() && placeState.getBlock() != Blocks.WATER && placeState.getBlock() != Blocks.LAVA) {
                     Pair<Rotation, Direction> face = IsInWebUtil.getBestVisibleFaceCrystal(checkPos, mc.player, true);
                     if (face != null
                        && face.getFirst() != null
                        && face.getSecond() != null
                        && IsInWebUtil.blockedPlace(checkPos).equals(PlaceObstruction.NONE)
                        && IsInWebUtil.blockedPlace(checkPos, this.getSimulated().boundingBox).equals(PlaceObstruction.NONE)
                        && IsInWebUtil.blockedPlace(checkPos, this.getSimulated3().boundingBox).equals(PlaceObstruction.NONE)
                        && IsInWebUtil.blockedPlace(checkPos, this.getSimulated2().boundingBox).equals(PlaceObstruction.NONE)
                        && DidRayTraceHitUtil.canReachBox(
                           new AABB(
                              placePos.getX() - 0.5,
                              placePos.getY(),
                              placePos.getZ() - 0.5,
                              placePos.getX() + 1.5,
                              placePos.getY() + 1.5,
                              placePos.getZ() + 1.5
                           ),
                           3.0
                        )) {
                        float damage = GetSelfExplosionDamageUtil.getDamageIgnoringBlockAt(
                           Vec3.atBottomCenterOf(placePos), target, this.getSimulated().pos, pidorPos, true
                        );
                        if (!(damage < bestDamage) && !(damage < this.minimumDamage.getValue())) {
                           float selfDamage = GetSelfExplosionDamageUtil.getDamageIgnoringBlock(Vec3.atBottomCenterOf(placePos), mc.player, pidorPos, true);
                           if (selfDamage > this.maximumSelfDamage.getValue()) {
                              for (int x2 = -2; x2 < 2; x2++) {
                                 for (int y2 = -2; y2 < 2; y2++) {
                                    for (int z2 = -2; z2 < 2; z2++) {
                                       BlockPos checkPos2 = new BlockPos(
                                          mc.player.blockPosition().getX() + x2, mc.player.blockPosition().getY() + y2, mc.player.blockPosition().getZ() + z2
                                       );
                                       if (mc.level.getBlockState(checkPos2).isSolid()) {
                                          Pair<Rotation, Direction> face0 = IsInWebUtil.getBestVisibleFaceCrystal(checkPos2, mc.player, true);
                                          if (face0 != null && face0.getFirst() != null && face0.getSecond() != null) {
                                             BlockPos place = checkPos2.relative((Direction)face0.getSecond());
                                             if (mc.level.getBlockState(place).isAir()
                                                && !IsInWebUtil.blocked(place).equals(PlaceObstruction.PLAYER)
                                                && !IsInWebUtil.blocked(place, this.getSimulated().boundingBox).equals(PlaceObstruction.PLAYER)
                                                && !IsInWebUtil.blocked(place, this.getSimulated3().boundingBox).equals(PlaceObstruction.PLAYER)
                                                && !IsInWebUtil.blocked(place, this.getSimulated2().boundingBox).equals(PlaceObstruction.PLAYER)) {
                                                float selfDamageNew = GetSelfExplosionDamageUtil.getDamageIgnoringBlocksAndGhostsAt(
                                                   Vec3.atBottomCenterOf(placePos), mc.player, mc.player.position(), List.of(), List.of(place), true
                                                );
                                                if (!(selfDamageNew > this.maximumSelfDamage.getValue())) {
                                                   float damageNew = GetSelfExplosionDamageUtil.getDamageIgnoringBlocksAndGhostsAt(
                                                      Vec3.atBottomCenterOf(placePos), target, this.getSimulated().pos, List.of(), List.of(place), true
                                                   );
                                                   if (!(damageNew < bestDamage)
                                                      && !(damageNew < defensiveDamage)
                                                      && !(damageNew < this.minimumDamage.getValue())) {
                                                      defensivePos = checkPos2;
                                                      defensiveFace = (Direction)face0.getSecond();
                                                      defensiveRotation = (Rotation)face0.getFirst();
                                                      defensiveDamage = damageNew;
                                                   }
                                                }
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           } else {
                              isBreak = mc.level.getBlockState(pidorPos).isSolid()
                                 && GetSelfExplosionDamageUtil.getExplosionDamage(Vec3.atBottomCenterOf(placePos), target, true) <= 1.0F;
                              if (isBreak) {
                                 Pair<Rotation, Direction> faceInside = IsInWebUtil.getBestVisibleFace(pidorPos, mc.player, true);
                                 if (faceInside != null && faceInside.getFirst() != null && faceInside.getSecond() != null) {
                                    bestPos = new BlockPos(pidorPos);
                                    bestFace = (Direction)faceInside.getSecond();
                                    bestRotation = (Rotation)faceInside.getFirst();
                                    bestDamage = damage;
                                 }
                              } else {
                                 bestPos = new BlockPos(checkPos);
                                 bestFace = (Direction)face.getSecond();
                                 bestRotation = (Rotation)face.getFirst();
                                 bestDamage = damage;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return defensiveDamage > bestDamage
         ? new PlaceData(defensivePos, defensiveFace, defensiveDamage, defensiveRotation, Action.OBSIDIAN, null, null)
         : new PlaceData(bestPos, bestFace, bestDamage, bestRotation, isBreak ? Action.BREAK : Action.CRYSTAL, null, null);
   }

   public PlaceData findBreak(Player target) {
      BlockPos bestPos = null;
      Direction bestFace = null;
      Rotation bestRotation = null;
      double bestDamage = 0.0;
      BlockPos bestPosIncludeAir = null;
      Direction bestFaceIncludeAir = null;
      Rotation bestRotationIncludeAir = null;
      double bestDamageIncludeAir = 0.0;
      BlockPos prevBestPos = null;
      Direction prevBestFace = null;
      Rotation prevBestRotation = null;
      double prevDamage = 0.0;
      BlockPos defensivePos = null;
      Direction defensiveFace = null;
      Rotation defensiveRotation = null;
      double defensiveDamage = 0.0;
      BlockPos check = null;
      Simulated sim = this.getSimulated();

      for (int x = -5; x < 5; x++) {
         for (int y = -5; y < 5; y++) {
            for (int z = -5; z < 5; z++) {
               BlockPos checkPos = new BlockPos(
                  mc.player.blockPosition().getX() + x, mc.player.blockPosition().getY() + y, mc.player.blockPosition().getZ() + z
               );
               BlockPos downPos = checkPos.below();
               BlockPos placePos = checkPos.above();
               BlockPos pidorPos = target.blockPosition();
               if (!mc.level.getBlockState(placePos).liquid()) {
                  BlockState checkState = mc.level.getBlockState(checkPos);
                  BlockState downState = mc.level.getBlockState(downPos);
                  if (!checkState.is(Blocks.BEDROCK)
                     && !checkState.is(Blocks.BARRIER)
                     && !downState.is(Blocks.BARRIER)
                     && (checkState.isSolid() || downState.isSolid())) {
                     Pair<Rotation, Direction> face = IsInWebUtil.getBestVisibleFace(checkPos, mc.player, true);
                     if (face != null && face.getFirst() != null && face.getSecond() != null) {
                        double damage = GetSelfExplosionDamageUtil.getDamageIgnoringBlocksAndGhostAt(
                           Vec3.atBottomCenterOf(checkPos), target, sim.pos, List.of(checkPos, pidorPos), downPos, true
                        );
                        if (this.prevData != null
                           && this.prevData.checkPos() != null
                           && this.prevData.action().equals(Action.BREAK)
                           && this.prevData.checkPos().equals(checkPos)
                           && damage > this.minimumDamage.getValue().floatValue()) {
                           damage += 999.0;
                        }

                        if (!(damage < bestDamage)
                           && !(damage < this.minimumDamage.getValue().floatValue())
                           && DidRayTraceHitUtil.canReachBox(
                              new AABB(
                                 checkPos.getX() - 0.5,
                                 checkPos.getY(),
                                 checkPos.getZ() - 0.5,
                                 checkPos.getX() + 1.5,
                                 checkPos.getY() + 1.5,
                                 checkPos.getZ() + 1.5
                              ),
                              3.0
                           )
                           && !IsInWebUtil.blockedPlace(checkPos).equals(PlaceObstruction.PLAYER)
                           && !IsInWebUtil.blockedPlace(checkPos, sim.boundingBox).equals(PlaceObstruction.PLAYER)
                           && !IsInWebUtil.blockedPlace(checkPos, this.getSimulated2().boundingBox).equals(PlaceObstruction.PLAYER)
                           && !IsInWebUtil.blockedPlace(checkPos, this.getSimulated3().boundingBox).equals(PlaceObstruction.PLAYER)) {
                           float selfDamage = GetSelfExplosionDamageUtil.getDamageIgnoringBlocksAndGhostAt(
                              Vec3.atBottomCenterOf(checkPos), mc.player, mc.player.position(), List.of(checkPos, pidorPos), downPos, true
                           );
                           if (!(selfDamage > this.maximumSelfDamage.getValue())) {
                              if (mc.level.getBlockState(pidorPos).isSolid()
                                 && GetSelfExplosionDamageUtil.getDamageIgnoringBlockAndGhostAt(
                                       Vec3.atBottomCenterOf(checkPos), target, sim.pos, checkPos, downPos, true
                                    )
                                    <= 3.0F) {
                                 Pair<Rotation, Direction> facePidor = IsInWebUtil.getBestVisibleFace(pidorPos, mc.player, true);
                                 if (facePidor != null && facePidor.getFirst() != null && facePidor.getSecond() != null) {
                                    bestPos = new BlockPos(pidorPos);
                                    bestFace = (Direction)facePidor.getSecond();
                                    bestRotation = (Rotation)facePidor.getFirst();
                                    bestDamage = damage;
                                 }
                              } else {
                                 Pair<Rotation, Direction> faceDown = null;
                                 if (mc.level.getBlockState(downPos).isSolid()
                                    && mc.level.getBlockState(downPos).getBlock() != Blocks.BEDROCK
                                    && mc.level.getBlockState(downPos).getBlock() != Blocks.OBSIDIAN) {
                                    faceDown = IsInWebUtil.getBestVisibleFace(downPos, mc.player, true);
                                    if (faceDown == null || faceDown.getFirst() == null || faceDown.getSecond() == null) {
                                       continue;
                                    }
                                 }

                                 if (!mc.level.getBlockState(downPos).isAir()
                                    || !IsInWebUtil.blocked(downPos).equals(PlaceObstruction.PLAYER)
                                       && !IsInWebUtil.blocked(downPos, sim.boundingBox).equals(PlaceObstruction.PLAYER)
                                       && !IsInWebUtil.blocked(downPos, this.getSimulated2().boundingBox).equals(PlaceObstruction.PLAYER)
                                       && !IsInWebUtil.blocked(downPos, this.getSimulated3().boundingBox).equals(PlaceObstruction.PLAYER)) {
                                    check = new BlockPos(checkPos);
                                    if (bestPosIncludeAir != null
                                       && bestFaceIncludeAir != null
                                       && bestRotationIncludeAir != null
                                       && bestDamageIncludeAir != 0.0) {
                                       prevBestPos = bestPosIncludeAir;
                                       prevBestFace = bestFaceIncludeAir;
                                       prevBestRotation = bestRotationIncludeAir;
                                       prevDamage = bestDamageIncludeAir;
                                    }

                                    bestPosIncludeAir = new BlockPos(checkPos);
                                    bestFaceIncludeAir = (Direction)face.getSecond();
                                    bestRotationIncludeAir = (Rotation)face.getFirst();
                                    bestDamageIncludeAir = damage;
                                    if (mc.level.getBlockState(checkPos).isSolid()) {
                                       bestPos = new BlockPos(checkPos);
                                       bestFace = (Direction)face.getSecond();
                                       bestRotation = (Rotation)face.getFirst();
                                       bestDamage = damage;
                                    } else if (faceDown != null
                                       && faceDown.getFirst() != null
                                       && faceDown.getSecond() != null
                                       && !mc.level.getBlockState(checkPos).liquid()) {
                                       bestPos = new BlockPos(downPos);
                                       bestFace = (Direction)faceDown.getSecond();
                                       bestRotation = (Rotation)faceDown.getFirst();
                                       bestDamage = damage;
                                    }
                                 }
                              }
                           } else {
                              for (int x2 = -2; x2 < 2; x2++) {
                                 for (int y2 = -2; y2 < 2; y2++) {
                                    for (int z2 = -2; z2 < 2; z2++) {
                                       BlockPos checkPos2 = new BlockPos(
                                          mc.player.blockPosition().getX() + x2, mc.player.blockPosition().getY() + y2, mc.player.blockPosition().getZ() + z2
                                       );
                                       if (mc.level.getBlockState(checkPos2).isSolid()) {
                                          Pair<Rotation, Direction> face0 = IsInWebUtil.getBestVisibleFaceCrystal(checkPos2, mc.player, true);
                                          if (face0 != null && face0.getFirst() != null && face0.getSecond() != null) {
                                             BlockPos place = checkPos2.relative((Direction)face0.getSecond());
                                             if (mc.level.getBlockState(place).isAir()
                                                && !IsInWebUtil.blocked(place).equals(PlaceObstruction.PLAYER)
                                                && !IsInWebUtil.blocked(place, sim.boundingBox).equals(PlaceObstruction.PLAYER)
                                                && !IsInWebUtil.blocked(place, this.getSimulated2().boundingBox).equals(PlaceObstruction.PLAYER)
                                                && !IsInWebUtil.blocked(place, this.getSimulated3().boundingBox).equals(PlaceObstruction.PLAYER)) {
                                                float selfDamageNew = GetSelfExplosionDamageUtil.getDamageIgnoringBlocksAndGhostsAt(
                                                   Vec3.atBottomCenterOf(checkPos), mc.player, mc.player.position(), List.of(), List.of(downPos, place), true
                                                );
                                                if (!(selfDamageNew > this.maximumSelfDamage.getValue())) {
                                                   float damageNew = GetSelfExplosionDamageUtil.getDamageIgnoringBlocksAndGhostsAt(
                                                      Vec3.atBottomCenterOf(checkPos), target, sim.pos, List.of(), List.of(downPos, place), true
                                                   );
                                                   if (!(damageNew < bestDamage)
                                                      && !(damageNew < defensiveDamage)
                                                      && !(damageNew < this.minimumDamage.getValue())) {
                                                      defensivePos = checkPos2;
                                                      defensiveFace = (Direction)face0.getSecond();
                                                      defensiveRotation = (Rotation)face0.getFirst();
                                                      defensiveDamage = damageNew;
                                                   }
                                                }
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      if (defensiveDamage > bestDamage) {
         return new PlaceData(defensivePos, defensiveFace, defensiveDamage, defensiveRotation, Action.OBSIDIAN, null, check);
      } else {
         return bestPos != null
               && prevBestPos != null
               && mc.level.getBlockState(prevBestPos).isSolid()
               && mc.level.getBlockState(prevBestPos).getBlock() != Blocks.OBSIDIAN
               && mc.level.getBlockState(prevBestPos).getBlock() != Blocks.BEDROCK
               && mc.level.getBlockState(prevBestPos).getBlock() != Blocks.OBSIDIAN
               && mc.level.getBlockState(prevBestPos).getBlock() != Blocks.BARRIER
            ? new PlaceData(prevBestPos, prevBestFace, prevDamage, prevBestRotation, Action.BREAK, null, check)
            : new PlaceData(bestPos, bestFace, bestDamage, bestRotation, Action.BREAK, null, check);
      }
   }

   public PlaceData findPlaceYakor(Player target) {
      BlockPos bestPos = null;
      Direction bestFace = null;
      Rotation bestRotation = null;
      double bestDamage = 0.0;

      for (int x = -5; x < 5; x++) {
         for (int y = -5; y < 5; y++) {
            for (int z = -5; z < 5; z++) {
               BlockPos checkPos = new BlockPos(
                  mc.player.blockPosition().getX() + x, mc.player.blockPosition().getY() + y, mc.player.blockPosition().getZ() + z
               );
               if (!mc.level.getBlockState(checkPos).isAir()) {
                  CrystalPlacement result = IsInWebUtil.bestFaceYAura(
                     checkPos, target, this.simulated, this.minimumDamage.getValue().floatValue(), this.maximumSelfDamage.getValue().floatValue(), true
                  );
                  if (result.direction() != null && result.rotation() != null && !(result.damage() < bestDamage)) {
                     bestPos = new BlockPos(checkPos);
                     bestFace = result.direction();
                     bestRotation = result.rotation();
                     bestDamage = result.damage();
                  }
               }
            }
         }
      }

      return new PlaceData(bestPos, bestFace, bestDamage, bestRotation, Action.ANCHOR, null, null);
   }

   public PlaceData findYakor(Player target) {
      BlockPos bestPos = null;
      Direction bestFace = null;
      Rotation bestRotation = null;
      double bestDamage = 0.0;
      boolean isCharged = false;
      boolean isDefensive = false;

      for (int x = -5; x < 5; x++) {
         for (int y = -5; y < 5; y++) {
            for (int z = -5; z < 5; z++) {
               BlockPos checkPos = new BlockPos(
                  mc.player.blockPosition().getX() + x, mc.player.blockPosition().getY() + y, mc.player.blockPosition().getZ() + z
               );
               BlockState state = mc.level.getBlockState(checkPos);
               if (state.getBlock() == Blocks.RESPAWN_ANCHOR) {
                  Pair<Rotation, Direction> face = IsInWebUtil.getBestVisibleFace(checkPos, mc.player, true);
                  if (face != null && face.getFirst() != null && face.getSecond() != null) {
                     boolean charged = (Integer)state.getValue(RespawnAnchorBlock.CHARGE) > 0;
                     float selfDamage = GetExplosionDamageUtil.getDamageIgnoringBlock(Vec3.atCenterOf(checkPos), mc.player, checkPos, true);
                     float damage = GetExplosionDamageUtil.getDamageIgnoringBlockAt(Vec3.atCenterOf(checkPos), target, this.simulated.pos, checkPos, true);
                     if (!(damage < this.minimumDamage.getValue()) && !(damage < bestDamage)) {
                        if (selfDamage > this.maximumSelfDamage.getValue()) {
                           Pair<FaceDefensive, FaceDefensive> faceDefensive = IsInWebUtil.getBestVisibleFaceDefensive(
                              checkPos,
                              mc.player,
                              target,
                              this.simulated,
                              Math.max(bestDamage, this.minimumDamage.getValue().floatValue()),
                              this.maximumSelfDamage.getValue().floatValue(),
                              true
                           );
                           if (((FaceDefensive)faceDefensive.getFirst()).face() != null && ((FaceDefensive)faceDefensive.getFirst()).rotation() != null) {
                              bestPos = checkPos;
                              bestFace = ((FaceDefensive)faceDefensive.getFirst()).face();
                              bestRotation = ((FaceDefensive)faceDefensive.getFirst()).rotation();
                              bestDamage = damage;
                              isCharged = true;
                              isDefensive = true;
                           }
                        } else {
                           bestPos = checkPos;
                           bestFace = (Direction)face.getSecond();
                           bestRotation = (Rotation)face.getFirst();
                           bestDamage = damage;
                           isCharged = charged;
                           isDefensive = false;
                        }
                     }
                  }
               }
            }
         }
      }

      return new PlaceData(
         bestPos, bestFace, bestDamage, bestRotation, !isCharged ? Action.CHARGE : (isDefensive ? Action.OBSIDIAN : Action.ANCHOR_BOOM), null, null
      );
   }

   public PlaceData findCrystalAttack(Player target) {
      double bestDamage = 0.0;
      Rotation bestRotation = null;
      Entity bestEntity = null;

      for (Entity entity : mc.level.entitiesForRendering()) {
         if (entity instanceof EndCrystal end) {
            Rotation rot = CalculateFovUtil.calculate(GetNearestPointUtil.getNearestPoint(end.getBoundingBox(), 0.0));
            if (DidRayTraceHitUtil.rayTrace(rot, 3.0, end.getBoundingBox())) {
               float damage = GetSelfExplosionDamageUtil.getExplosionDamageAt(end.position(), target, this.getSimulated().pos, true);
               if (!(damage < bestDamage)) {
                  float selfDamage = GetSelfExplosionDamageUtil.getExplosionDamage(end.position(), mc.player, true);
                  if (!(selfDamage > this.maximumSelfDamage.getValue())) {
                     bestDamage = damage;
                     bestRotation = rot;
                     bestEntity = end;
                  }
               }
            }
         }
      }

      return new PlaceData(null, null, bestDamage + 5.0, bestRotation, Action.ATTACK_CRYSTAL, bestEntity, null);
   }

   public void addVisual(BlockPos blockPos) {
      BlockPos immutablePos = blockPos.immutable();

      for (VisualData visualData : this.visualDatas) {
         if (visualData.getBlockPos().equals(immutablePos)) {
            visualData.getAnimation().setValue(1.0);
            return;
         }
      }

      VisualData visualData = new VisualData(immutablePos, 1.0F, 1.0F, 1.0F);
      visualData.getAnimation().setValue(1.0);
      this.visualDatas.add(visualData);
   }

   public void onWorldRender() {
      BoxRenderQueue.renderFadingBoxes(this.visualDatas);
   }

   @Generated
   public TargetFinder getTargetFinder() {
      return this.targetFinder;
   }

   @Generated
   public Simulated getSimulated() {
      return this.simulated;
   }

   @Generated
   public Simulated getSimulated2() {
      return this.simulated2;
   }

   @Generated
   public Simulated getSimulated3() {
      return this.simulated3;
   }
}
