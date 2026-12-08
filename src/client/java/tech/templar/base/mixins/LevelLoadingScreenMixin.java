package tech.templar.base.mixins;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
   protected LevelLoadingScreenMixin(Component title) {
      super(title);
   }

   protected void init() {
      super.init();
      this.addRenderableWidget(
         Button.builder(Component.literal("Close"), button -> this.minecraft.gui.setScreen(null))
            .bounds(Math.max(0, this.width - 90), Math.max(0, this.height - 30), 80, 20)
            .build()
      );
   }
}
