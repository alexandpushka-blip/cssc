package tech.templar.base.mixins;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.util.system.Access;
import tech.templar.util.ui.Controller;
import tech.templar.config.SettingsStyleStore;

@Mixin(Screen.class)
public abstract class SettingsScreenMixin extends AbstractContainerEventHandler implements Access {
   @Shadow
   @Final
   private List<GuiEventListener> children;
   @Shadow
   @Final
   private List<Renderable> renderables;
   @Shadow
   @Final
   private List<NarratableEntry> narratables;
   @Unique
   private Controller templar$modernSettings;
   @Unique
   private List<GuiEventListener> templar$nativeChildren;
   @Unique
   private List<Renderable> templar$nativeRenderables;
   @Unique
   private List<NarratableEntry> templar$nativeNarratables;
   @Unique
   private List<AbstractWidget> templar$ownedSettingsWidgets = List.of();
   @Unique
   private final Map<AbstractWidget, int[]> templar$nativeBounds = new IdentityHashMap<>();

   @Override
   public Controller templar$settings() {
      return this.templar$modernSettings;
   }

   @Override
   public void templar$setSettings(Controller controller) {
      this.templar$modernSettings = controller;
   }

   @Override
   public void templar$replaceSettingsWidgets(List<AbstractWidget> widgets) {
      if (this.templar$nativeChildren == null) {
         this.templar$nativeChildren = new ArrayList<>(this.children);
         this.templar$nativeRenderables = new ArrayList<>(this.renderables);
         this.templar$nativeNarratables = new ArrayList<>(this.narratables);
         this.children.forEach(this::templar$saveBounds);
      } else {
         for (GuiEventListener child : this.children) {
            if (!this.templar$ownedSettingsWidgets.contains(child) && !this.templar$nativeChildren.contains(child)) {
               this.templar$nativeChildren.add(child);
               this.templar$saveBounds(child);
            }
         }

         for (Renderable item : this.renderables) {
            if (!this.templar$ownedSettingsWidgets.contains(item) && !this.templar$nativeRenderables.contains(item)) {
               this.templar$nativeRenderables.add(item);
            }
         }

         for (NarratableEntry item : this.narratables) {
            if (!this.templar$ownedSettingsWidgets.contains(item) && !this.templar$nativeNarratables.contains(item)) {
               this.templar$nativeNarratables.add(item);
            }
         }
      }

      this.templar$ownedSettingsWidgets = List.copyOf(widgets);
      this.children.clear();
      this.renderables.clear();
      this.narratables.clear();
      widgets.forEach(this::templar$addSettingsWidget);
   }

   @Unique
   private void templar$saveBounds(GuiEventListener child) {
      if (child instanceof AbstractWidget widget) {
         this.templar$nativeBounds.putIfAbsent(widget, new int[]{widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(), widget.visible ? 1 : 0});
      }

      if (child instanceof ContainerEventHandler container) {
         container.children().forEach(this::templar$saveBounds);
      }
   }

   @Override
   public void templar$restoreSettingsWidgets() {
      if (this.templar$nativeChildren != null) {
         this.children.removeAll(this.templar$ownedSettingsWidgets);
         this.children.addAll(0, this.templar$nativeChildren);
         this.renderables.removeAll(this.templar$ownedSettingsWidgets);
         this.renderables.addAll(0, this.templar$nativeRenderables);
         this.narratables.removeAll(this.templar$ownedSettingsWidgets);
         this.narratables.addAll(0, this.templar$nativeNarratables);
         this.templar$nativeBounds.forEach((widget, bounds) -> {
            widget.setPosition(bounds[0], bounds[1]);
            widget.setWidth(bounds[2]);
            widget.setHeight(bounds[3]);
         });
         this.setFocused(null);
         this.templar$nativeChildren = null;
         this.templar$nativeRenderables = null;
         this.templar$nativeNarratables = null;
         this.templar$nativeBounds.clear();
         this.templar$ownedSettingsWidgets = List.of();
      }
   }

   @Override
   public boolean templar$hasUnmanagedSettingsRenderables() {
      return this.renderables.stream().anyMatch(item -> !this.templar$ownedSettingsWidgets.contains(item) && !this.children.contains(item));
   }

   @Inject(method = "rebuildWidgets", at = @At("HEAD"))
   private void templar$resetNativeSettings(CallbackInfo ci) {
      this.templar$nativeChildren = null;
      this.templar$nativeRenderables = null;
      this.templar$nativeNarratables = null;
      this.templar$nativeBounds.clear();
      this.templar$ownedSettingsWidgets = List.of();
      this.templar$modernSettings = null;
   }

   @Override
   public void templar$addSettingsWidget(AbstractWidget widget) {
      this.children.add(widget);
      this.renderables.add(widget);
      this.narratables.add(widget);
   }

   @Inject(method = "init(II)V", at = @At("RETURN"))
   private void templar$settingsInit(int width, int height, CallbackInfo ci) {
      SettingsStyleStore.initialized((Screen)(Object)this);
   }

   @Inject(method = "rebuildWidgets", at = @At("RETURN"))
   private void templar$settingsRebuild(CallbackInfo ci) {
      SettingsStyleStore.initialized((Screen)(Object)this);
   }

   @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
   private void templar$extractModernSettings(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (SettingsStyleStore.modern() && this.templar$modernSettings != null) {
         this.templar$modernSettings.reconcileWidgets();
         if (this.templar$modernSettings.customLayout()) {
            this.templar$modernSettings.extract(graphics, mouseX, mouseY, delta);
            ci.cancel();
         }
      }
   }

   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
   private void templar$settingsBackground(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo ci) {
      if (SettingsStyleStore.modern() && this.templar$modernSettings != null) {
         ci.cancel();
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      return SettingsStyleStore.modern() && this.templar$modernSettings != null && this.templar$modernSettings.pointerClicked(event, doubleClick)
         ? true
         : super.mouseClicked(event, doubleClick);
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      return SettingsStyleStore.modern() && this.templar$modernSettings != null && this.templar$modernSettings.pointerDragged(event)
         ? true
         : super.mouseDragged(event, dx, dy);
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      return SettingsStyleStore.modern() && this.templar$modernSettings != null && this.templar$modernSettings.pointerReleased(event) ? true : super.mouseReleased(event);
   }

   public boolean charTyped(CharacterEvent event) {
      return SettingsStyleStore.modern() && this.templar$modernSettings != null && this.templar$modernSettings.inputCharacter(event) ? true : super.charTyped(event);
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void templar$settingsKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
      if (SettingsStyleStore.modern() && this.templar$modernSettings != null && this.templar$modernSettings.inputKey(event)) {
         cir.setReturnValue(true);
      }
   }

   public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
      return SettingsStyleStore.modern() && this.templar$modernSettings != null && this.templar$modernSettings.customLayout()
         ? this.templar$modernSettings.scroll(x, y, vertical)
         : super.mouseScrolled(x, y, horizontal, vertical);
   }
}
