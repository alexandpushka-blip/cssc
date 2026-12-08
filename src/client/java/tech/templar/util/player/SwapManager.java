package tech.templar.util.player;
import tech.templar.util.combat.Action;
import tech.templar.util.net.Sprint;
import tech.templar.util.render.Input;
import tech.templar.util.system.Task;
import tech.templar.util.system.TaskScheduler;
import tech.templar.util.system.TasksPostMotion;
import tech.templar.util.system.TimeTask;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Packet;
import tech.templar.base.event.Click;
import tech.templar.base.event.StartAttackEvent;
import tech.templar.base.event.StartDestroyBlockEvent;
import tech.templar.base.event.TickStartEvent;
import tech.templar.network.SendPacketUtil;
import tech.templar.render.BlurAware;
import tech.templar.world.Simulated;

import lombok.Generated;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.Vec3;

public class SwapManager implements Listener, BlurAware {
   public static final net.minecraft.world.entity.player.Input stopInput = new net.minecraft.world.entity.player.Input(
      false, false, false, false, false, false, false
   );
   public final ColorMode swapMode = new ColorMode("Свапы").values("Grim", "Ground").defaultValue("Grim");
   public int sprintingTicks;
   public boolean skip;
   public int selectSlot = -1;

   public SwapManager() {
      EventBus.register(this);
   }

   public void swap(int containerId, int slot, int button, ContainerInput containerInput) {
      switch ((String)this.swapMode.getValue()) {
         case "Grim":
            this.grimSwap(containerId, slot, button, containerInput);
            break;
         case "Ground":
            this.groundSwap(containerId, slot, button, containerInput);
      }
   }

   public void swap(int containerId, int slot, int button, ContainerInput containerInput, Runnable runnable) {
      switch ((String)this.swapMode.getValue()) {
         case "Grim":
            this.grimSwap(containerId, slot, button, containerInput, runnable);
            break;
         case "Ground":
            this.groundSwap(containerId, slot, button, containerInput, false, runnable);
      }
   }

   public void swap(int containerId, int slot, int button, ContainerInput containerInput, boolean ignoreClose, Runnable runnable) {
      switch ((String)this.swapMode.getValue()) {
         case "Grim":
            this.grimSwap(containerId, slot, button, containerInput, runnable);
            break;
         case "Ground":
            this.groundSwap(containerId, slot, button, containerInput, ignoreClose, runnable);
      }
   }

   public void groundSwap(int containerId, int slot, int button, ContainerInput containerInput) {
      this.groundSwap(containerId, slot, button, containerInput, false, null);
   }

   public void groundSwap(int containerId, int slot, int button, ContainerInput containerInput, boolean ignoreClose) {
      this.groundSwap(containerId, slot, button, containerInput, ignoreClose, null);
   }

   public void groundSwap(int containerId, int slot, int button, ContainerInput containerInput, boolean ignoreClose, Runnable runnable) {
      if (mc.player != null) {
         if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
            if (pc.sprinting) {
               SendPacketUtil.sendPacket(
                  new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING)
               );
               this.sprintingTicks = 2;
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                  for (int i = 0; i < 5; i++) {
                     SendPacketUtil.sendSilentPacket(new ServerboundClientTickEndPacket());
                  }

                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
               }

               if (runnable != null) {
                  TaskScheduler.addTimeTask(new TimeTask(() -> 0, runnable, () -> true));
               }
            } else {
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                  for (int i = 0; i < 5; i++) {
                     SendPacketUtil.sendSilentPacket(new ServerboundClientTickEndPacket());
                  }

                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
               }

               if (runnable != null) {
                  runnable.run();
               }
            }
         } else if (!pc.sprinting && mc.player.getLastSentInput().equals(stopInput)) {
            Click.skip = true;
            mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
            if (mc.player.inventoryMenu.getCarried().isEmpty()
               && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
               if (button == 40) {
                  TaskScheduler.addTask(new Task(() -> 2, () -> 1, () -> {
                     SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                     if (runnable != null) {
                        runnable.run();
                     }
                  }));
               } else {
                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                  if (ignoreClose) {
                     runnable.run();
                  } else if (runnable != null) {
                     TaskScheduler.addTimeTask(new TimeTask(() -> 0, runnable, () -> true));
                  }
               }
            }
         } else {
            TaskScheduler.addTask(
               new Task(
                  () -> 2,
                  () -> 0,
                  () -> {
                     if (mc.player != null) {
                        this.sprintingTicks = 2;
                        Click.skip = true;
                        mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
                        if (mc.player.inventoryMenu.getCarried().isEmpty()
                           && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                           TaskScheduler.addTimeTask(new TimeTask(() -> 0, () -> {
                              SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                              if (!ignoreClose && runnable != null) {
                                 runnable.run();
                              }
                           }, () -> true));
                        }

                        if (ignoreClose && runnable != null) {
                           runnable.run();
                        }
                     }
                  }
               )
            );
         }
      }
   }

   public void grimSwap(int containerId, int slot, int button, ContainerInput containerInput) {
      this.grimSwap(containerId, slot, button, containerInput, null);
   }

   public void grimSwap(int containerId, int slot, int button, ContainerInput containerInput, Runnable runnable) {
      if (mc.player != null) {
         if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
            if (pc.sprinting) {
               SendPacketUtil.sendPacket(
                  new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING)
               );
               this.sprintingTicks = 2;
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
               }

               if (runnable != null) {
                  TaskScheduler.addTimeTask(new TimeTask(() -> 0, runnable, () -> true));
               }
            } else {
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
               }

               if (runnable != null) {
                  runnable.run();
               }
            }
         } else if (!pc.sprinting && mc.player.getLastSentInput().equals(stopInput)) {
            Click.skip = true;
            mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
            if (mc.player.inventoryMenu.getCarried().isEmpty()
               && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
               SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
            }

            if (runnable != null) {
               runnable.run();
            }
         } else {
            TaskScheduler.addTask(
               new Task(
                  () -> 1,
                  () -> 0,
                  () -> {
                     if (mc.player != null) {
                        this.sprintingTicks = 2;
                        Click.skip = true;
                        mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
                        if (mc.player.inventoryMenu.getCarried().isEmpty()
                           && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                           SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                        }

                        if (runnable != null) {
                           TaskScheduler.addTimeTask(new TimeTask(() -> 0, runnable, () -> true));
                        }
                     }
                  }
               )
            );
         }
      }
   }

   public void matrixSwap(int containerId, int slot, int button, ContainerInput containerInput) {
      this.performMatrixSwap(containerId, slot, button, containerInput, null);
   }

   public void matrixSwap(int containerId, int slot, int button, ContainerInput containerInput, Runnable runnable) {
      this.performMatrixSwap(containerId, slot, button, containerInput, runnable);
   }

   public void performMatrixSwap(int containerId, int slot, int button, ContainerInput containerInput, Runnable runnable) {
      if (pc.viaVersionProtocol() >= 768) {
         if (!mc.player.onGround() && !Simulated.simulateLocalPlayer(1).onGround && !Simulated.simulateLocalPlayer(2).onGround) {
            TaskScheduler.addTask(new Task(() -> 1, () -> 0, () -> {
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()) {
                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
               }

               if (runnable != null) {
                  runnable.run();
               }
            }));
         } else {
            TaskScheduler.addTask(new Task(() -> 3, () -> 0, () -> {
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()) {
                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
               }

               if (runnable != null) {
                  runnable.run();
               }
            }));
         }
      } else {
         if (pc.sprinting) {
            SendPacketUtil.sendPacket(
               new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING)
            );
            this.sprintingTicks = 2;
            Click.skip = true;
            mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
            if (mc.player.inventoryMenu.getCarried().isEmpty()) {
               SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
            }

            if (runnable != null) {
               TaskScheduler.addTimeTask(new TimeTask(() -> 0, runnable, () -> true));
            }

            if (mc.player.onGround() || Simulated.simulateLocalPlayer(1).onGround) {
               TaskScheduler.addTask(new Task(() -> 2, () -> 0, () -> {}));
            }

            return;
         }

         Click.skip = true;
         mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
         if (mc.player.inventoryMenu.getCarried().isEmpty()) {
            SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
         }

         if (runnable != null) {
            runnable.run();
         }

         if (mc.player.onGround() || Simulated.simulateLocalPlayer(1).onGround) {
            TaskScheduler.addTask(new Task(() -> 2, () -> 0, () -> {}));
         }
      }

      if (mc.player.onGround() && Simulated.simulateLocalPlayer(1).fallDistance == 0.0F && !mc.player.isFallFlying()) {
         this.stopMatrixHorizontalMotion();
      }
   }

   public void stopMatrixHorizontalMotion() {
      if (mc.player != null) {
         Vec3 velocity = mc.player.getDeltaMovement();
         if (velocity.x != 0.0 || velocity.z != 0.0) {
            mc.player.setDeltaMovement(0.0, velocity.y, 0.0);
         }
      }
   }

   public void hwSwap(int containerId, int slot, int button, ContainerInput containerInput) {
      this.hwSwap(containerId, slot, button, containerInput, false, null);
   }

   public void hwSwap(int containerId, int slot, int button, boolean ignoreClose, ContainerInput containerInput) {
      this.hwSwap(containerId, slot, button, containerInput, ignoreClose, null);
   }

   public void hwSwap(int containerId, int slot, int button, ContainerInput containerInput, boolean ignoreClose, Runnable runnable) {
      if (mc.player != null) {
         if (pc.viaVersionProtocol() > 0 && pc.viaVersionProtocol() < 768) {
            if (pc.sprinting) {
               SendPacketUtil.sendPacket(
                  new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING)
               );
               this.sprintingTicks = 2;
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()
                  && mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                  TaskScheduler.addTaskPostMotion(new TasksPostMotion(() -> 1, () -> 1, () -> {
                     SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                     if (!ignoreClose && runnable != null) {
                        runnable.run();
                     }
                  }));
               }
            } else {
               Click.skip = true;
               mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
               if (mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()
                  && mc.player.inventoryMenu.getCarried().isEmpty()
                  && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                  && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                  TaskScheduler.addTaskPostMotion(new TasksPostMotion(() -> 1, () -> 1, () -> {
                     SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                     if (!ignoreClose && runnable != null) {
                        runnable.run();
                     }
                  }));
               }

               if (ignoreClose && runnable != null) {
                  runnable.run();
               }
            }
         } else if (!pc.sprinting && mc.player.getLastSentInput().equals(stopInput)) {
            Click.skip = true;
            mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
            if (mc.player.inventoryMenu.getCarried().isEmpty()
               && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
               && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
               TaskScheduler.addTask(new Task(() -> 2, () -> 1, () -> {
                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                  if (runnable != null) {
                     runnable.run();
                  }
               }));
            }
         } else {
            TaskScheduler.addTask(
               new Task(
                  () -> 2,
                  () -> 0,
                  () -> {
                     if (mc.player != null) {
                        this.sprintingTicks = 2;
                        Click.skip = true;
                        mc.gameMode.handleContainerInput(containerId, slot, button, containerInput, mc.player);
                        if (mc.player.inventoryMenu.getCarried().isEmpty()
                           && mc.player.containerMenu.getSlot(1).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(2).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(3).getItem().isEmpty()
                           && mc.player.containerMenu.getSlot(4).getItem().isEmpty()) {
                           TaskScheduler.addTimeTask(new TimeTask(() -> 0, () -> {
                              SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
                              if (!ignoreClose && runnable != null) {
                                 runnable.run();
                              }
                           }, () -> true));
                        }

                        if (ignoreClose && runnable != null) {
                           runnable.run();
                        }
                     }
                  }
               )
            );
         }
      }
   }

   public void silentBack(int slot) {
      this.skip = true;
      mc.player.getInventory().setSelectedSlot(slot);
      this.selectSlot = slot;
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof TickStartEvent) {
         if (this.sprintingTicks > 0) {
            this.sprintingTicks--;
         }

         if (this.selectSlot != -1) {
            if (mc.player == null) {
               return;
            }

            SendPacketUtil.sendPacket(new ServerboundSetCarriedItemPacket(mc.player.getInventory().getSelectedSlot()));
            this.selectSlot = -1;
         }
      }

      if (event instanceof Sprint e && this.sprintingTicks > 0) {
         e.setSprinting(false);
      }

      if (event instanceof StartAttackEvent e && this.sprintingTicks > 0) {
         e.cancel();
      }

      if (event instanceof StartDestroyBlockEvent e && this.sprintingTicks > 0) {
         e.cancel();
      }

      if (event instanceof Packet e && e.getPacket() instanceof ServerboundSetCarriedItemPacket) {
         if (this.skip) {
            e.cancel();
         }

         this.skip = false;
      }
   }

   @Generated
   public static net.minecraft.world.entity.player.Input getStopInput() {
      return stopInput;
   }

   @Generated
   public ColorMode getSwapMode() {
      return this.swapMode;
   }
}
