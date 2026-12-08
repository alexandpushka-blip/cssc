package tech.templar.base.mixins;
import tech.templar.util.text.ClientText;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.features.module.misc.ItemScroller;
import tech.templar.util.player.ContainerActionQueue;
import tech.templar.util.misc.Mode;
import tech.templar.ui.ActionButton;
import tech.templar.util.render.SupportsUtil;
import tech.templar.util.render.Timer;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {
   @Shadow
   protected int leftPos;
   @Shadow
   protected int topPos;
   @Shadow
   @Final
   protected int imageWidth;
   @Shadow
   @Final
   protected int imageHeight;
   @Shadow
   @Final
   protected AbstractContainerMenu menu;
   @Shadow
   protected Slot hoveredSlot;
   @Unique
   private final Timer templar$itemScrollTimer = new Timer();

   @Shadow
   private boolean isHovering(Slot slot, double x, double y) {
      throw new AssertionError();
   }

   @Shadow
   protected abstract void slotClicked(Slot localSlot, int value, int localValue, ContainerInput containerInput);

   protected AbstractContainerScreenMixin(Component title) {
      super(title);
   }

   @Inject(method = "extractContents", at = @At("HEAD"))
   private void templar$itemScroller(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null) {
         ItemScroller scroller = Templar.getInstance().getModuleManager().find(ItemScroller.class);
         if (scroller != null) {
            for (int i = 0; i < client.player.containerMenu.slots.size(); i++) {
               Slot slot = (Slot)client.player.containerMenu.slots.get(i);
               if (this.isHovering(slot, mouseX, mouseY)
                  && slot.isActive()
                  && scroller.isEnabled()
                  && (scroller.isKeyPressed(340) || scroller.isKeyPressed(344))
                  && GLFW.glfwGetMouseButton(client.getWindow().handle(), 0) == 1
                  && this.templar$itemScrollTimer.finished(scroller.delay.getValue().floatValue())) {
                  this.slotClicked(slot, slot.index, 0, ContainerInput.QUICK_MOVE);
                  this.templar$itemScrollTimer.reset();
               }
            }
         }
      }
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void templar$addInventoryButtons(CallbackInfo ci) {
      Object self = this;
      int id = this.menu.containerId;
      if (self instanceof ContainerScreen && SupportsUtil.supports(this.getTitle().getString())) {
         int x = this.leftPos + this.imageWidth - 38;
         int y = this.topPos + 3;
         this.addRenderableWidget(new ActionButton(x, y, () -> SupportsUtil.selectLowest(this.menu, this.getTitle().getString())));
      } else if (self instanceof InventoryScreen) {
         int x = this.leftPos + this.imageWidth / 2 - 40;
         int y = this.topPos - 24;
         this.addRenderableWidget(button(ClientText.label("Выкинуть всё"), x, y, id, Mode.DROP_INVENTORY));
      } else if (self instanceof ContainerScreen || self instanceof ShulkerBoxScreen) {
         int x = this.leftPos + this.imageWidth + 4;
         int y = this.topPos;
         this.addRenderableWidget(button(ClientText.label("Взять всё"), x, y, id, Mode.TAKE));
         this.addRenderableWidget(button(ClientText.label("Выкинуть"), x, y + 22, id, Mode.DROP_CONTAINER));
         this.addRenderableWidget(button(ClientText.label("Сложить всё"), x, y + 44, id, Mode.STORE));
      }
   }

   private static Button button(String label, int x, int y, int containerId, Mode mode) {
      return Button.builder(Component.literal(label), b -> ContainerActionQueue.start(mode, containerId)).bounds(x, y, 80, 20).build();
   }
}
