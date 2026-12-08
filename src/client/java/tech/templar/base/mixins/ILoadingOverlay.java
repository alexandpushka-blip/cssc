package tech.templar.base.mixins;

import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LoadingOverlay.class)
public interface ILoadingOverlay {
   @Accessor("currentProgress")
   float crm$$$getCurrentProgress();

   @Accessor("fadeOutStart")
   long crm$$$getFadeOutStart();

   @Accessor("fadeInStart")
   long crm$$$getFadeInStart();

   @Accessor("fadeIn")
   boolean crm$$$getFadeIn();
}
