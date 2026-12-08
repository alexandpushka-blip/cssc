package tech.templar.base.mixins;

import com.mojang.blaze3d.systems.GpuSurface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GpuSurface.class)
public interface GpuSurfaceAccessor {
   @Accessor("hasBlittedTexture")
   boolean templar$hasBlittedTexture();
}
