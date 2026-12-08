package tech.templar.features.module.movement;

import tech.templar.base.event.EventPhase;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.InteractionHand;
import org.lwjgl.glfw.GLFW;
import tech.templar.Templar;
import tech.templar.util.system.TaskScheduler;
import tech.templar.base.module.Category;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.Click;
import tech.templar.base.event.Event;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Move;
import tech.templar.base.event.Packet;
import tech.templar.network.SendPacketUtil;
import tech.templar.util.system.Task;
import tech.templar.util.system.TimeTask;

@ModuleInfo(name = "InventoryMove", category = Category.Movement)
public class InventoryMove extends Module {
   @Override
   public void onEvent(Event event) {
      if (mc.player != null && mc.level != null) {
         if (event instanceof Move move && !move.isCancelled() && mc.gui.screen() instanceof InventoryScreen) {
            applyScreenMovement(move);
         } else {
            if (event instanceof TickEvent
               && pc.clickedButNotClosedWithPacket
               && mc.gui.screen() instanceof InventoryScreen
               && !mc.player.inventoryMenu.getCarried().isEmpty()) {
               swapManager.sprintingTicks = 1;
               InteractionHand hand = InteractionHand.MAIN_HAND;
               if (!mc.player.isSprinting()) {
                  mc.gameMode.useItem(mc.player, hand);
               }
            }

            if (event instanceof Packet e && e.getPacket() instanceof ServerboundContainerClosePacket && mc.gui.screen() instanceof InventoryScreen) {
               TaskScheduler.addTask(new Task(() -> mc.player.isInWater() ? 3 : 2, () -> mc.player.isInWater() ? 2 : 1, () -> {
                  if (pc.sprinting && !mc.player.isInWater()) {
                     SendPacketUtil.sendPacket(new ServerboundPlayerCommandPacket(mc.player, Action.STOP_SPRINTING));
                     swapManager.sprintingTicks = 1;
                  }

                  SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
               }, () -> mc.player != null));
               e.cancel();
            }

            if (event instanceof Click e && e.getType() == EventPhase.PRE && mc.gui.screen() instanceof InventoryScreen) {
                 if (e.isCancelled()) {
                   return;
                }

               TaskScheduler.addTimeTask(
                  new TimeTask(() -> 0, () -> swapManager.swap(e.getContainerId(), e.getSlot(), e.getButton(), e.getContainerInput()), () -> true)
               );
               e.cancel();
            }
         }
      }
   }

   public static void applyScreenMovement(Move e) {
      Screen screen = mc.gui.screen();
      if (mc.player != null && screen != null) {
         if (!isTyping(screen)) {
            float forward = impulse(isPhysicallyDown(mc.options.keyUp), isPhysicallyDown(mc.options.keyDown));
            float strafe = impulse(isPhysicallyDown(mc.options.keyLeft), isPhysicallyDown(mc.options.keyRight));
            e.setForward(forward);
            e.setStrafe(strafe);
            e.setJump(isPhysicallyDown(mc.options.keyJump));
            boolean sprint = isPhysicallyDown(mc.options.keySprint);
            AutoSprint autoSprint = Templar.getInstance().getModuleManager().find(AutoSprint.class);
            if (autoSprint != null && autoSprint.isEnabled()) {
               sprint |= forward > 0.0F;
            }

            e.setSprint(sprint);
         }
      }
   }

   public static float impulse(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0.0F;
      } else {
         return positive ? 1.0F : -1.0F;
      }
   }

   public static boolean isPhysicallyDown(KeyMapping mapping) {
      Key key = mapping.key;
      if (key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM) {
         return InputConstants.isKeyDown(mc.getWindow(), key.getValue());
      } else {
         return key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE
            ? GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == 1
            : false;
      }
   }

   public static boolean isTyping(Screen screen) {
      if (hasFocusedEditBox(screen)) {
         return true;
      }

      GuiEventListener focused = screen.getFocused();

      for (int depth = 0; focused != null && depth < 8; depth++) {
         if (focused instanceof EditBox) {
            return true;
         }

         if (focused instanceof RecipeBookComponent) {
            return true;
         }

         if (!(focused instanceof ContainerEventHandler handler)) {
            break;
         }

         focused = handler.getFocused();
      }

      return false;
   }

   public static boolean hasFocusedEditBox(ContainerEventHandler handler) {
      for (GuiEventListener child : handler.children()) {
         if (child instanceof EditBox box && box.isFocused()) {
            return true;
         }

         if (child instanceof ContainerEventHandler nested && hasFocusedEditBox(nested)) {
            return true;
         }
      }

      return false;
   }
}
