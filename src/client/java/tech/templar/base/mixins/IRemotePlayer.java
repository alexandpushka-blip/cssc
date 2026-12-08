package tech.templar.base.mixins;

import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RemotePlayer.class)
public interface IRemotePlayer {
   @Accessor("lerpDeltaMovement")
   Vec3 templar$getLerpDeltaMovement();

   @Accessor("lerpDeltaMovementSteps")
   int templar$getLerpDeltaMovementSteps();
}
