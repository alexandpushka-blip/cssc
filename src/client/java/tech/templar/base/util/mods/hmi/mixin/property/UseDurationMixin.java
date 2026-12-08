package tech.templar.base.util.mods.hmi.mixin.property;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.UseDuration;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.render.HandRenderOverrides;
import tech.templar.util.script.HmiPackManager;

@Mixin(UseDuration.class)
public class UseDurationMixin {
   @Inject(method = "get", at = @At("RETURN"), cancellable = true)
   private void swapProperty(ItemStack stack, ClientLevel world, ItemOwner context, int seed, CallbackInfoReturnable<Float> cir) {
      if (HmiPackManager.active()
         && Minecraft.getInstance().player != null
         && Minecraft.getInstance().player.getUseItem() == stack
         && HandRenderOverrides.useDuration.containsKey(stack.getItem().toString())) {
         cir.setReturnValue(Float.parseFloat(HandRenderOverrides.useDuration.get(stack.getItem().toString()).toString()));
      }
   }
}
