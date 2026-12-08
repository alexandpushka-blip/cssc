package tech.templar.features.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import org.lwjgl.glfw.GLFW;
import tech.templar.base.event.Event;
import tech.templar.base.event.Move;
import tech.templar.base.event.PacketDirection;
import tech.templar.base.event.TickEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.network.SendPacketUtil;
import tech.templar.ui.ClickGui;
import tech.templar.ui.MacroEditorScreen;

@ModuleInfo(name = "GuiMove", category = Category.Movement, desc = "Позволяет двигаться с открытым инвентарём")
public class GuiMove extends Module {
   public final ColorMode mode = new ColorMode("Mode").values("Packet", "Grim full", "Funtime").defaultValue("Packet");

   private final Deque<Packet<?>> delayedPackets = new ArrayDeque<>();
   private final Deque<Packet<?>> funtimeQueue = new ArrayDeque<>();
   private ClientPacketListener connection;
   private LocalPlayer player;
   private String activeMode;
   private int grimStage;
   private boolean lockMovement;
   private boolean controllingKeys;
   private boolean savedSprintDown;

   @Override
   public void onEnable() {
      clearQueues();
      this.connection = mc.getConnection();
      this.player = mc.player;
      this.activeMode = this.mode.getValue();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      try {
         // Do not abandon already-cancelled inventory actions, or send them into a new session.
         if (hasSameSession()) {
            flushQueues();
         }
      } finally {
         clearQueues();
         releaseKeys();
         this.connection = null;
         this.player = null;
         if (mc.player != null && mc.player.input instanceof KeyboardInput) {
            mc.player.input.tick();
         }
      }
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof tech.templar.base.event.Packet packetEvent) {
         if (packetEvent.isCancelled()) {
            return;
         }
         if (packetEvent.getType() == PacketDirection.SEND && mc.isSameThread() && prepareSession()) {
            onPacketSend(packetEvent);
         }
      } else if (event instanceof TickEvent) {
         if (!prepareSession()) {
            return;
         }
         if (this.grimStage == 1) {
            // Donor's first queued task: leave a complete input tick locked.
            this.lockMovement = true;
            this.grimStage = 2;
         } else if (this.grimStage == 2) {
            // Donor's second task: clicks precede the original inventory close packet.
            sendAll(this.delayedPackets);
            this.grimStage = 0;
            this.lockMovement = false;
         }
         updateKeys();
         if (isFuntime() && !hasPlayerMovement()) {
            funtimeTick();
         }
      } else if (event instanceof Move move && prepareSession()) {
         updateKeys();
         Screen screen = mc.gui.screen();
         if (this.lockMovement || !mc.isWindowActive() || screen != null && !canMoveIn(screen)) {
            move.setForward(0.0F);
            move.setStrafe(0.0F);
            move.setJump(false);
            move.setSprint(false);
         } else if (screen != null && move.isKeyStatePass()) {
            move.setForward(impulse(mc.options.keyUp.isDown(), mc.options.keyDown.isDown()));
            move.setStrafe(impulse(mc.options.keyLeft.isDown(), mc.options.keyRight.isDown()));
            move.setJump(mc.options.keyJump.isDown());
            // Keep the existing KeyboardInputMixin AutoSprint contribution.
            move.setSprint(move.isSprint() || mc.options.keySprint.isDown());
         }
      }
   }

   private void onPacketSend(tech.templar.base.event.Packet event) {
      Packet<?> packet = event.getPacket();
      boolean inventory = mc.gui.screen() instanceof InventoryScreen;
      boolean moving = hasPlayerMovement();
      if (isFuntime()) {
         if (packet instanceof ServerboundContainerClickPacket && inventory && (moving || !this.funtimeQueue.isEmpty())) {
            this.funtimeQueue.addLast(packet);
            event.cancel();
         } else if (packet instanceof ServerboundContainerClosePacket) {
            // Retain the actual close behind the clicks even if movement has just stopped.
            if (!this.funtimeQueue.isEmpty() || moving && inventory) {
               this.funtimeQueue.addLast(packet);
               event.cancel();
            }
         }
      } else if ("Grim full".equalsIgnoreCase(this.activeMode)) {
         if (packet instanceof ServerboundContainerClickPacket && inventory
            && (!this.delayedPackets.isEmpty() || moving && mc.player.containerMenu.slots.size() >= 27)) {
            this.delayedPackets.addLast(packet);
            event.cancel();
         } else if (packet instanceof ServerboundContainerClosePacket close && close.getContainerId() == 0
            && !this.delayedPackets.isEmpty()) {
            this.delayedPackets.addLast(packet);
            event.cancel();
            if (this.grimStage == 0) {
               this.grimStage = 1;
            }
         }
      }
   }

   private void funtimeTick() {
      if (this.funtimeQueue.isEmpty()) {
         return;
      }
      // Release at most one click per stationary tick; the final close may follow it.
      Packet<?> packet = this.funtimeQueue.removeFirst();
      SendPacketUtil.sendSilentPacket(packet);
      boolean closed = packet instanceof ServerboundContainerClosePacket;
      while (this.funtimeQueue.peekFirst() instanceof ServerboundContainerClosePacket) {
         SendPacketUtil.sendSilentPacket(this.funtimeQueue.removeFirst());
         closed = true;
      }
      if (this.funtimeQueue.isEmpty() && !closed && mc.gui.screen() == null) {
         SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
      }
   }

   private boolean prepareSession() {
      if (!hasSameSession()) {
         clearQueues();
         releaseKeys();
         this.connection = mc.getConnection();
         this.player = mc.player;
      }
      if (this.player == null || this.connection == null || mc.level == null) {
         return false;
      }
      String selectedMode = this.mode.getValue();
      if (!selectedMode.equalsIgnoreCase(this.activeMode)) {
         flushQueues();
         clearQueues();
         releaseKeys();
         this.activeMode = selectedMode;
      }
      return true;
   }

   private boolean hasSameSession() {
      return this.player != null && this.player == mc.player && this.connection != null && this.connection == mc.getConnection();
   }

   private boolean hasPlayerMovement() {
      return mc.player != null && mc.player.input != null && mc.player.input.getMoveVector().lengthSquared() > 1.0E-7F;
   }

   private boolean isFuntime() {
      return "Funtime".equalsIgnoreCase(this.activeMode);
   }

   private boolean canMoveIn(Screen screen) {
      if (screen == null || screen instanceof ChatScreen || screen instanceof AbstractSignEditScreen
         || screen instanceof AnvilScreen || screen instanceof BookEditScreen
         || screen instanceof MacroEditorScreen) {
         return false;
      }
      if (isFuntime() && (screen instanceof CreativeModeInventoryScreen
         || screen instanceof AbstractContainerScreen<?> container
            && container.getMenu() == mc.player.containerMenu && container.getMenu() != mc.player.inventoryMenu)) {
         return false;
      }
      // These custom editors do not expose their text fields as vanilla focusable widgets.
      if (screen instanceof ClickGui gui && (gui.isTextInputFocused()
         || gui.editingString != null || gui.editingSlider != null || gui.binding != null
         || gui.bindingModule != null || gui.bindingTarget != null
         || gui.currCategory == Category.Accounts || gui.currCategory == Category.Macros)) {
         return false;
      }
      GuiEventListener focused = screen.getFocused();
      while (focused != null) {
         if (focused instanceof EditBox || focused instanceof MultiLineEditBox) {
            return false;
         }
         if (!(focused instanceof ContainerEventHandler container)) {
            break;
         }
         GuiEventListener child = container.getFocused();
         if (child == focused) {
            break;
         }
         focused = child;
      }
      return true;
   }

   private KeyMapping[] movementKeys() {
      return new KeyMapping[]{mc.options.keyUp, mc.options.keyDown, mc.options.keyRight,
         mc.options.keyLeft, mc.options.keyJump, mc.options.keySprint};
   }

   private void updateKeys() {
      boolean moveInScreen = mc.isWindowActive() && canMoveIn(mc.gui.screen());
      if (this.lockMovement || moveInScreen) {
         if (!this.controllingKeys) {
            this.savedSprintDown = mc.options.keySprint.isDown();
            this.controllingKeys = true;
         }
         for (KeyMapping key : movementKeys()) {
            setKeyDown(key, !this.lockMovement && moveInScreen && physicalKeyDown(key));
         }
      } else {
         releaseKeys();
      }
   }

   private void releaseKeys() {
      if (!this.controllingKeys) {
         return;
      }
      boolean inGame = mc.player != null && mc.level != null && mc.isWindowActive() && mc.gui.screen() == null;
      for (KeyMapping key : movementKeys()) {
         boolean down = inGame && physicalKeyDown(key);
         if (inGame && key == mc.options.keySprint && mc.options.toggleSprint().get()) {
            down |= this.savedSprintDown;
         }
         setKeyDown(key, down);
      }
      this.controllingKeys = false;
   }

   private void setKeyDown(KeyMapping key, boolean down) {
      // ToggleKeyMapping.setDown(true) flips its state; false does not release it.
      if (key == mc.options.keySprint && mc.options.toggleSprint().get()) {
         if (key.isDown() != down) {
            key.setDown(true);
         }
      } else {
         key.setDown(down);
      }
   }

   private boolean physicalKeyDown(KeyMapping binding) {
      if (binding.isUnbound()) {
         return false;
      }
      // saveString() is the current binding, unlike the donor's hard-coded default key.
      InputConstants.Key key = InputConstants.getKey(binding.saveString());
      if (key.getType() == InputConstants.Type.MOUSE) {
         return GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == GLFW.GLFW_PRESS;
      }
      if (key.getType() == InputConstants.Type.SCANCODE) {
         for (int code = GLFW.GLFW_KEY_SPACE; code <= GLFW.GLFW_KEY_LAST; code++) {
            if (GLFW.glfwGetKeyScancode(code) == key.getValue()) {
               return InputConstants.isKeyDown(mc.getWindow(), code);
            }
         }
         return false;
      }
      return InputConstants.isKeyDown(mc.getWindow(), key.getValue());
   }

   private static float impulse(boolean positive, boolean negative) {
      return positive == negative ? 0.0F : positive ? 1.0F : -1.0F;
   }

   private void sendAll(Deque<Packet<?>> packets) {
      while (!packets.isEmpty()) {
         SendPacketUtil.sendSilentPacket(packets.removeFirst());
      }
   }

   private void flushQueues() {
      sendAll(this.delayedPackets);
      boolean hadFuntimePackets = !this.funtimeQueue.isEmpty();
      boolean endsWithClose = this.funtimeQueue.peekLast() instanceof ServerboundContainerClosePacket;
      sendAll(this.funtimeQueue);
      if (hadFuntimePackets && !endsWithClose && mc.gui.screen() == null) {
         SendPacketUtil.sendSilentPacket(new ServerboundContainerClosePacket(0));
      }
   }

   private void clearQueues() {
      this.delayedPackets.clear();
      this.funtimeQueue.clear();
      this.grimStage = 0;
      this.lockMovement = false;
   }
}
