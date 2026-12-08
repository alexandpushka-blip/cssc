package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.vertex.builder.ChunkMeshBufferBuilder", remap = false)
public abstract class SodiumMeshAllocationMixin {
   @ModifyExpressionValue(method = "reallocate", at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryUtil;nmemRealloc(JJ)J"), require = 1)
   private long templar$checkMeshAllocation(long address) {
      if (address == 0L) {
         throw new OutOfMemoryError("Sodium chunk mesh allocator");
      } else {
         return address;
      }
   }
}
