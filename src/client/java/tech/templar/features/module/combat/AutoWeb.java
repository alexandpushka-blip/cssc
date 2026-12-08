package tech.templar.features.module.combat;

import java.util.concurrent.ConcurrentLinkedQueue;
import lombok.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.util.math.CalculateFovUtil;
import tech.templar.base.module.Category;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.event.TickStartEvent;
import tech.templar.world.DidRayTraceHitUtil;
import tech.templar.base.event.Event;
import tech.templar.util.world.IsInWebUtil;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Packet;
import tech.templar.world.RangeTargetFinder;
import tech.templar.render.BoxRenderQueue;
import tech.templar.world.Rotation;
import tech.templar.world.RotationHandler;
import tech.templar.network.SendPacketUtil;
import tech.templar.world.Simulated;
import tech.templar.world.TargetFinder;
import tech.templar.util.world.WebPlacement;
import tech.templar.util.math.VerticalDirection;
import tech.templar.util.render.VisualData;

@ModuleInfo(name = "AutoWeb", category = Category.Combat)
public class AutoWeb extends Module {
   public final ConcurrentLinkedQueue<VisualData> visualDatas = new ConcurrentLinkedQueue<>();
   public final TargetFinder targetFinder = new RangeTargetFinder()
      .range(() -> 12.0)
      .elytraRange(() -> 12.0)
      .saveCurrentTarget(() -> true)
      .filterEntities(Player.class, p -> !Templar.getInstance().getFriendManager().isFriend(p.getScoreboardName()), 0)
      .elytraHighPriority(() -> false);
   public Rotation rotation;
   public int confirmationTicks;

   public AutoWeb() {
      BoxRenderQueue.register(this.visualDatas);
   }

   @Override
   public void onEvent(Event event) {
      if (mc.player != null) {
          {
            if (event instanceof Packet e && e.getPacket() instanceof ClientboundMoveEntityPacket packet) {
               LivingEntity target = this.targetFinder.getTarget();
               if (target == null) {
                  return;
               }

               Entity entity = packet.getEntity(mc.level);
               if (entity != null && entity.equals(target) && this.confirmationTicks > 0) {
                  this.confirmationTicks--;
               }
            }

            if (event instanceof TickStartEvent) {
               if (pc.blockPlaceTicks == 0) {
                  this.rotation = null;
                  return;
               }

               LivingEntity target = this.targetFinder.findTarget();
               this.rotation = null;
               if (target != null) {
                  WebPlacement pos = this.findBestBlockToPlaceCrystalTheBiggestChinaWall(target);
                  BlockPos bp = pos.blockPos();
                  Direction face = pos.face();
                  Rotation rot = pos.rotation();
                  if (bp == null || face == null || rot == null) {
                     this.rotation = null;
                     return;
                  }

                  int slot = BasicThrowUtil.find(Items.COBWEB, 0, 9);
                  if (slot != -1) {
                     int prev = mc.player.getInventory().getSelectedSlot();
                     RotationHandler.update(rot, 360.0F, 360.0F, 360.0F, 360.0F, 0, 999999, false);
                     this.rotation = rot;
                     if (DidRayTraceHitUtil.raycastBlock(bp, 2.147483647E9) != null) {
                        if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
                           RotationHandler.finishCurrentRotation();
                           SendPacketUtil.sendSilentPacket(
                              new PosRot(
                                 pc.LastPosX,
                                 pc.LastPosY,
                                 pc.LastPosZ,
                                 mc.player.getYRot() + -Mth.wrapDegrees(mc.player.getYRot() - rot.getYaw()),
                                 rot.getPitch(),
                                 pc.LastGround,
                                 false
                              )
                           );
                        }

                        mc.player.getInventory().setSelectedSlot(slot);
                        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bp), face, bp, false));
                        mc.player.swing(InteractionHand.MAIN_HAND);
                        if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
                           SendPacketUtil.sendSilentPacket(
                              new PosRot(pc.LastPosX, pc.LastPosY, pc.LastPosZ, mc.player.getYRot(), mc.player.getXRot(), pc.LastGround, false)
                           );
                        }

                        this.addVisual(bp.relative(face));
                        if (slot != prev) {
                           swapManager.silentBack(prev);
                        }

                        this.confirmationTicks = target.isFallFlying() ? 3 : 1;
                     }
                  }
               }
            }

            if (event instanceof UpdateEvent && pc.viaVersionProtocol() >= 768 && this.rotation != null) {
               RotationHandler.update(this.rotation, 360.0F, 360.0F, 360.0F, 360.0F, 0, 99999, false);
            }
         }
      }
   }

   public WebPlacement findBestBlockToPlaceCrystalTheBiggestChinaWall(LivingEntity target) {
      BlockPos bestPos = null;
      Rotation bestRotation = null;
      Direction bestFace = null;
      Simulated simulated = Simulated.simulateOtherPlayer((Player)target, 4);
      BlockPos basePos = mc.player.blockPosition();
      MutableBlockPos checkPos = new MutableBlockPos();

      for (int x = -5; x <= 5; x++) {
         int px = basePos.getX() + x;

         for (int y = -5; y <= 5; y++) {
            int py = basePos.getY() + y;

            for (int z = -5; z <= 5; z++) {
               checkPos.set(px, py, basePos.getZ() + z);
               BlockState state = mc.level.getBlockState(checkPos);
               if (state.getBlock().defaultBlockState().isSolid()) {
                  if (state.getBlock().equals(Blocks.COBWEB)) {
                     Direction face = IsInWebUtil.getBestVisibleFaceAutoWeb(checkPos, mc.player, simulated, VerticalDirection.UP, true);
                     if (face != null) {
                        Vec3 rotatePoint = IsInWebUtil.getNearestFacePoint(checkPos, face, mc.player.getEyePosition(1.0F));
                        Rotation rot = CalculateFovUtil.calculate(rotatePoint);
                        bestPos = new BlockPos(checkPos.getX(), checkPos.getY(), checkPos.getZ());
                        bestRotation = rot;
                        bestFace = face;
                        break;
                     }
                  } else if (this.confirmationTicks == 0) {
                     Direction face = IsInWebUtil.getBestVisibleFaceAutoWeb(checkPos, mc.player, simulated, VerticalDirection.DOWN, true);
                     if (face != null) {
                        Vec3 rotatePoint = IsInWebUtil.getNearestFacePoint(checkPos, face, mc.player.getEyePosition(1.0F));
                        Rotation rot = CalculateFovUtil.calculate(rotatePoint);
                        bestPos = new BlockPos(checkPos.getX(), checkPos.getY(), checkPos.getZ());
                        bestFace = face;
                        bestRotation = rot;
                     }
                  }
               }
            }
         }
      }

      return new WebPlacement(bestPos, bestRotation, bestFace);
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

   @Override
   public void onEnable() {
      super.onEnable();
      this.targetFinder.setTarget(null);
      this.rotation = null;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.targetFinder.setTarget(null);
      this.rotation = null;
   }

   @Generated
   public TargetFinder getTargetFinder() {
      return this.targetFinder;
   }

   @Generated
   public Rotation getRotation() {
      return this.rotation;
   }
}
