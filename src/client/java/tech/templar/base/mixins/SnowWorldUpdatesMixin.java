package tech.templar.base.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.ambience.AmbienceSurfaces;
import tech.templar.render.ambience.SnowfallField;

/** Invalidate affected snow columns on edits instead of rescanning the visible world every frame. */
@Mixin(ClientLevel.class)
public abstract class SnowWorldUpdatesMixin {
   @Inject(method = "sendBlockUpdated", at = @At("TAIL"))
   private void templar$snowChanged(BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
      AmbienceSurfaces.blockChanged((ClientLevel)(Object)this, pos);
      SnowfallField.blockChanged((ClientLevel)(Object)this, pos);
   }
}
