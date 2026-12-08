package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.util.cache.TickCache;

@Mixin(Minecraft.class)
public abstract class WorldRenderCacheLifecycleMixin {
   @Inject(method = {"updateLevelInEngines", "close"}, at = @At("HEAD"))
   private void templar$releaseCachedWorld(CallbackInfo ci) {
      TickCache.clearAll();
   }
}
