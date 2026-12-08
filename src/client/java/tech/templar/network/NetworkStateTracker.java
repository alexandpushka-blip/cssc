package tech.templar.network;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.EventPhase;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Move;
import tech.templar.base.event.Packet;
import tech.templar.base.event.PacketEvent;
import tech.templar.base.event.MovementPacketSentEvent;
import tech.templar.base.event.PlayerInputSentEvent;
import tech.templar.util.player.TriggerInputSync;
import tech.templar.util.player.TriggerRotationSync;
import tech.templar.base.event.GetContainerIdEvent;
import tech.templar.base.event.Hotbar;
import tech.templar.base.event.PlayerPositionEvent;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.render.BlurAware;
import tech.templar.util.combat.Action;
import tech.templar.util.render.Input;
import tech.templar.util.render.Timer;
import tech.templar.world.Entity;
import tech.templar.world.Rotation;
import tech.templar.world.Simulated;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class NetworkStateTracker implements Listener, BlurAware {
   public final TriggerRotationSync triggerRotation = new TriggerRotationSync();
   public final TriggerInputSync triggerInput = new TriggerInputSync();
   public int sprintingChangeTicks;
   public int groundTicks = 0;
   public int noGroundTicks = 0;
   public static net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action lastaction = null;
   public Timer lastVelocityTimer = new Timer();
   public Timer lastC02timer = new Timer();
   public boolean serverScreen;
   public int airpackets = 0;
   public int attackticks = 0;
   public int attackplayerticks = 0;
   public int ticksAfterJoin;
   public int flagTicks = 0;
   public double LastPosX = 0.0;
   public double LastPosY = 0.0;
   public double LastPosZ = 0.0;
   public float LastYaw = 0.0F;
   public float LastPitch = 0.0F;
   public double LastMotX = 0.0;
   public double LastMotY = 0.0;
   public double LastMotZ = 0.0;
   public float PreviousYaw = 0.0F;
   public float PreviousPitch = 0.0F;
   public boolean LastGround = false;
   public net.minecraft.world.entity.Entity lastattackentity = null;
   public AABB lastaabb = null;
   public int glidingTicks;
   public boolean flag;
   public boolean forwardPressed;
   public boolean backPressed;
   public boolean leftPressed;
   public boolean rightPressed;
   public boolean sneakPressed;
   public boolean sprinting;
   public int elytraExistsTicks;
   public int lastSlot = -1;
   public int releaseItemTicks;
   public boolean clickedButNotClosedWithPacket;
   public net.minecraft.world.entity.player.Input lastInput = new net.minecraft.world.entity.player.Input(false, false, false, false, false, false, false);
   public Object protocolConnection;
   public int protocol = -1;
   public int velocityTicks;
   public int itemUseTicks;
   public int itemUseOnTicks;
   public int blockPlaceTicks;
   public int ticksChangeSlot;
   public double yawPlace;
   public double pitchPlace;
   public final Map<Integer, Vec3> previousServerPositions = new HashMap<>();
   public final Map<Integer, Vec3> serverPositions = new HashMap<>();
   public final Map<Integer, Rotation> previousServerRotations = new HashMap<>();
   public final Map<Integer, Rotation> serverRotations = new HashMap<>();

   public NetworkStateTracker() {
      EventBus.register(this);
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof PlayerInputSentEvent sent) {
         if (mc.player != null && mc.getConnection() != null && sent.connection == mc.getConnection().getConnection()) {
            this.triggerInput.sent(sent.connection, mc.player, sent.packet);
            if (sent.packet instanceof ServerboundPlayerInputPacket input) this.lastInput = input.input();
            if (sent.packet instanceof ServerboundPlayerCommandPacket command
               && (command.getAction() == ServerboundPlayerCommandPacket.Action.START_SPRINTING
                  || command.getAction() == ServerboundPlayerCommandPacket.Action.STOP_SPRINTING)) {
               this.sprinting = command.getAction() == ServerboundPlayerCommandPacket.Action.START_SPRINTING;
               this.sprintingChangeTicks = 0;
            }
         }
         return;
      }
      if (event instanceof MovementPacketSentEvent sent) {
         if (mc.player != null && mc.getConnection() != null && sent.connection == mc.getConnection().getConnection()) {
            this.triggerRotation.movementSent(sent.connection, mc.player, sent.packet);
         }
         return;
      }
      if (event instanceof PlayerPositionEvent position && position.getType() == EventPhase.PRE) {
         // A teleport/correction invalidates the earlier aim until its resolved rotation is sent normally.
         this.triggerRotation.reset();
      }
      if (event instanceof Packet && mc.getCurrentServer() == null) {
         this.ticksAfterJoin = 0;
      }

      if (mc.player != null) {
         if (event instanceof GetContainerIdEvent e && e.getType() == EventPhase.PRE) {
            this.clickedButNotClosedWithPacket = true;
         }

         if (event instanceof PostMotionEvent) {
            this.ticksAfterJoin++;
            if (mc.gui.screen() == null) {
               this.serverScreen = false;
            }

            this.velocityTicks++;
            this.itemUseTicks++;
            this.blockPlaceTicks++;
            this.itemUseOnTicks++;
            this.ticksChangeSlot++;
            SlotAccess slot = mc.player.getInventory().getSlot(38);
            if (slot != null && slot.get().getItem() == Items.ELYTRA) {
               this.elytraExistsTicks++;
            } else {
               this.elytraExistsTicks = 0;
            }

            if (mc.player.isFallFlying()) {
               this.glidingTicks++;
            } else {
               this.glidingTicks = 0;
            }

            if (!mc.player.onGround()) {
               this.noGroundTicks++;
            } else {
               this.noGroundTicks = 0;
            }

            if (!mc.player.onGround() && !Simulated.simulateLocalPlayer(1).onGround) {
               this.groundTicks = 0;
            } else {
               this.groundTicks++;
            }
         }

         if (event instanceof Packet e && e.getPacket() instanceof ClientboundMoveEntityPacket packet && mc.level != null) {
            net.minecraft.world.entity.Entity entity = packet.getEntity(mc.level);
            if (entity == null) {
               return;
            }

            VecDeltaCodec positionCodec = entity.getPositionCodec();
            Vec3 position = positionCodec.decode(packet.getXa(), packet.getYa(), packet.getZa());
            Vec3 previous = this.serverPositions.put(entity.getId(), position);
            if (previous != null) {
               this.previousServerPositions.put(entity.getId(), previous);
            }

            Rotation rotation = new Rotation(packet.getYRot(), packet.getXRot());
            Rotation previousRot = this.serverRotations.put(entity.getId(), rotation);
            if (previousRot != null) {
               this.previousServerRotations.put(entity.getId(), previousRot);
            }
         }

         if (event instanceof TickEvent) {
            this.sprintingChangeTicks++;
            this.flagTicks++;
         }

         if (event instanceof PlayerPositionEvent e) {
            if (e.getType() == EventPhase.PRE) {
               this.flag = true;
            }

            if (e.getType() == EventPhase.POST) {
               this.flag = false;
            }
         }

         if (event instanceof Packet e) {
            if (e.getPacket() instanceof ServerboundUseItemOnPacket) {
               this.blockPlaceTicks = 0;
            }

            if (e.getPacket() instanceof ClientboundSetEntityMotionPacket vel && vel.id() == mc.player.getId()) {
               this.velocityTicks = 0;
            }

            if (e.getPacket() instanceof ClientboundPlayerPositionPacket pos) {
               this.flagTicks = 0;
               this.LastPosX = pos.change().position().x;
               this.LastPosY = pos.change().position().y;
               this.LastPosZ = pos.change().position().z;
               float yaw = pos.change().yRot();
               float pitch = pos.change().xRot();
               if (pos.relatives().contains(Relative.Y_ROT)) {
                  yaw += mc.player.getYRot();
               }

               if (pos.relatives().contains(Relative.X_ROT)) {
                  pitch += mc.player.getXRot();
               }

               this.LastYaw = this.PreviousYaw = yaw;
               this.LastPitch = this.PreviousPitch = Mth.clamp(pitch, -90.0F, 90.0F);
            }
         }

         if (event instanceof Hotbar) {
            this.ticksChangeSlot = 0;
         }

         if (event instanceof PacketEvent e) {
            if (e.getPacket() instanceof ClientboundContainerClosePacket container) {
               this.clickedButNotClosedWithPacket = false;
               if (container.getContainerId() == 0) {
                  e.cancel();
               }
            }

            if (e.getPacket() instanceof ServerboundSetCarriedItemPacket pack && !e.isCancelled()) {
               if (pack.getSlot() == this.lastSlot) {
                  e.cancel();
               } else {
                  this.lastSlot = pack.getSlot();
               }
            }

            if (e.getPacket() instanceof ServerboundPlayerCommandPacket command) {
               switch (command.getAction()) {
                  case START_SPRINTING:
                     if (mc.getConnection() != null && this.triggerInput.sprinting(mc.getConnection().getConnection(), mc.player)) {
                        e.cancel();
                     }
                     break;
                  case STOP_SPRINTING:
                     if (mc.getConnection() != null && !this.triggerInput.sprinting(mc.getConnection().getConnection(), mc.player)) {
                        e.cancel();
                     }
                     break;
                  default:
                     "хуй".length();
               }
            }

            if (e.getPacket() instanceof ServerboundPlayerInputPacket serverboundPlayerInputPacket) {
               ServerboundPlayerInputPacket localServerboundPlayerInputPacket = serverboundPlayerInputPacket;

               net.minecraft.world.entity.player.Input inputValue;
               try {
                  inputValue = localServerboundPlayerInputPacket.input();
               } catch (Throwable throwable) {
                  throw new MatchException(throwable.toString(), throwable);
               }

               net.minecraft.world.entity.player.Input localInput = inputValue;
               net.minecraft.world.entity.player.Input input = localInput;
               if (mc.getConnection() != null && this.triggerInput.sameInput(mc.getConnection().getConnection(), mc.player, input)) {
                  e.cancel();
               }
            }

            if (e.getPacket() instanceof ClientboundOpenScreenPacket) {
               this.serverScreen = true;
            }

            if (e.getPacket() instanceof ClientboundSetEntityMotionPacket s12 && s12.id() == mc.player.getId() && !e.isCancelled()) {
               this.lastVelocityTimer.reset();
            }

            if (e.getPacket() instanceof ServerboundUseItemPacket) {
               this.itemUseTicks = 0;
            }

            if (e.getPacket() instanceof ServerboundUseItemOnPacket) {
               this.itemUseOnTicks = 0;
            }

            if (!event.isCancelled()) {
               net.minecraft.network.protocol.Packet<?> packetp = e.getPacket();
               if (packetp instanceof ServerboundAttackPacket serverboundAttackPacket) {
                  ServerboundAttackPacket localServerboundAttackPacket = serverboundAttackPacket;

                  int attackEntityId;
                  try {
                     attackEntityId = localServerboundAttackPacket.entityId();
                  } catch (Throwable localThrowable) {
                     throw new MatchException(localThrowable.toString(), localThrowable);
                  }

                  int value = attackEntityId;
                  int entityId = value;
                  this.lastC02timer.reset();
                  this.attackticks = 0;
                  this.lastattackentity = mc.level.getEntity(entityId);
                  if (this.lastattackentity instanceof Player) {
                     this.attackplayerticks = 0;
                  }
               }

               if (packetp instanceof ServerboundMovePlayerPacket c03) {
                  switch (packetp) {
                     case Pos c04:
                        this.lastaabb = mc.player.getBoundingBox();
                        this.LastPosX = c04.getX(0.0);
                        this.LastPosY = c04.getY(0.0);
                        this.LastPosZ = c04.getZ(0.0);
                        this.LastMotX = mc.player.getDeltaMovement().x();
                        this.LastMotY = mc.player.getDeltaMovement().y();
                        this.LastMotZ = mc.player.getDeltaMovement().z();
                        this.LastGround = c04.isOnGround();
                        break;
                     case PosRot c06:
                        this.lastaabb = mc.player.getBoundingBox();
                        this.LastPosX = c06.getX(0.0);
                        this.LastPosY = c06.getY(0.0);
                        this.LastPosZ = c06.getZ(0.0);
                        this.updateRotation(c06.getYRot(0.0F), c06.getXRot(0.0F));
                        this.LastGround = c06.isOnGround();
                        this.LastMotX = mc.player.getDeltaMovement().x();
                        this.LastMotY = mc.player.getDeltaMovement().y();
                        this.LastMotZ = mc.player.getDeltaMovement().z();
                        break;
                     case Rot c05:
                        this.updateRotation(c05.getYRot(0.0F), c05.getXRot(0.0F));
                        this.LastGround = c05.isOnGround();
                        break;
                     default:
                        this.LastGround = c03.isOnGround();
                  }

                  if (this.LastGround) {
                     this.airpackets = 0;
                  } else {
                     this.airpackets++;
                  }
               }
            }

            if (e.getPacket() instanceof ServerboundUseItemOnPacket) {
               this.yawPlace = Math.abs(this.LastYaw - this.PreviousYaw);
               this.pitchPlace = Math.abs(this.LastPitch - this.PreviousPitch);
            }

            if (!e.isCancelled()) {
               if (e.getPacket() instanceof ServerboundContainerClosePacket) {
                  this.clickedButNotClosedWithPacket = false;
               }

               if (e.getPacket() instanceof ServerboundPlayerActionPacket c0b) {
                  lastaction = c0b.getAction();
                  if (c0b.getAction() == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM) {
                     this.releaseItemTicks = 0;
                  }
               }
            }
         }

         if (event instanceof Move e) {
            this.forwardPressed = e.getForward() >= 0.98F;
            this.backPressed = e.getForward() <= -0.98F;
            this.leftPressed = e.getStrafe() >= 0.98F;
            this.rightPressed = e.getStrafe() <= -0.98F;
            this.sneakPressed = e.isSneak();
         }

         if (event instanceof PostMotionEvent) {
            this.attackticks++;
            this.attackplayerticks++;
            this.releaseItemTicks++;
         }
      }
   }

   public Vec3 getServerPosition(Player entity) {
      return this.serverPositions.get(entity.getId()) == null ? entity.position() : this.serverPositions.get(entity.getId());
   }

   public Vec3 getPreviousServerPosition(Player entity) {
      return this.previousServerPositions.get(entity.getId()) == null ? entity.position() : this.previousServerPositions.get(entity.getId());
   }

   public Vec3 getServerVelocity(Player entity) {
      Vec3 current = this.getServerPosition(entity);
      Vec3 previous = this.getPreviousServerPosition(entity);
      return current != null && previous != null ? current.subtract(previous) : Vec3.ZERO;
   }

   public int viaVersionProtocol() {
      Connection connection = mc.getConnection() == null ? null : mc.getConnection().getConnection();
      if (this.protocolConnection == connection && this.protocol != -1) {
         return this.protocol;
      }

      this.protocolConnection = connection;
      this.protocol = this.resolveViaVersionProtocol(connection);
      return this.protocol;
   }

   public int resolveViaVersionProtocol(Connection connection) {
      if (connection != null && connection.isMemoryConnection()) {
         return SharedConstants.getProtocolVersion();
      }

      boolean viaFabricPlusPresent = false;

      try {
         Class<?> implementation = Class.forName("com.viaversion.viafabricplus.ViaFabricPlusImpl");
         viaFabricPlusPresent = true;

         try {
            Object instance = implementation.getMethod("impl").invoke(null);
            Object translation = implementation.getMethod("protocolTranslation").invoke(instance);
            Object version = connection == null
               ? translation.getClass().getMethod("targetVersion").invoke(translation)
               : translation.getClass().getMethod("targetVersion", Connection.class).invoke(translation, connection);
            return this.protocolId(version);
         } catch (NoSuchMethodException noSuchMethodException) {
            Object instance = implementation.getField("INSTANCE").get(null);
            Object version = connection == null
               ? implementation.getMethod("getTargetVersion").invoke(instance)
               : implementation.getMethod("getTargetVersion", Connection.class).invoke(instance, connection);
            return this.protocolId(version);
         }
      } catch (ClassNotFoundException classNotFoundException) {
      } catch (ReflectiveOperationException | LinkageError ignored) {
         viaFabricPlusPresent = true;
      }

      try {
         Class<?> translator = Class.forName("com.viaversion.viafabricplus.protocoltranslator.ProtocolTranslator");
         viaFabricPlusPresent = true;
         Object version = translator.getMethod("getTargetVersion").invoke(null);
         return this.protocolId(version);
      } catch (ClassNotFoundException localClassNotFoundException) {
      } catch (ReflectiveOperationException | LinkageError ignored) {
         viaFabricPlusPresent = true;
      }

      return viaFabricPlusPresent ? -1 : SharedConstants.getProtocolVersion();
   }

   public int protocolId(Object version) throws ReflectiveOperationException {
      return version == null ? -1 : ((Number)version.getClass().getMethod("getVersion").invoke(version)).intValue();
   }

   public void updateRotation(float yaw, float pitch) {
      if (yaw != this.LastYaw || pitch != this.LastPitch) {
         this.PreviousYaw = this.LastYaw;
         this.PreviousPitch = this.LastPitch;
      }

      this.LastYaw = yaw;
      this.LastPitch = pitch;
   }
}
