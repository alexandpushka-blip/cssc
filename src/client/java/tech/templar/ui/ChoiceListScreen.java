package tech.templar.ui;
import tech.templar.util.system.Access;
import tech.templar.util.ui.Controller;
import tech.templar.util.ui.Entry;

import java.util.List;
import net.minecraft.network.chat.Component;

public final class ChoiceListScreen extends net.minecraft.client.gui.screens.Screen {
   public final net.minecraft.client.gui.screens.Screen previous;
   public final List<Entry> entries;

   public ChoiceListScreen(net.minecraft.client.gui.screens.Screen previous, List<Entry> entries) {
      super(Component.translatable("templar.settings.additional"));
      this.previous = previous;
      this.entries = List.copyOf(entries);
   }

   public void init() {
      this.entries.forEach(entry -> {
         if (entry.delegate != null) {
            this.addRenderableWidget(entry.delegate);
         }
      });
   }

   public void onClose() {
      Controller controller = ((Access)(Object)this).templar$settings();
      if (controller != null) {
         controller.flushPending();
      }

      this.minecraft.gui.setScreen(this.previous);
   }

   public void removed() {
      Controller controller = ((Access)(Object)this).templar$settings();
      if (controller != null) {
         controller.flushPending();
      }

      this.minecraft.options.save();
   }

   static {
      RegisterNativeScreenUtil.registerLayout(ChoiceListScreen.class, screen -> screen.entries);
   }
}
