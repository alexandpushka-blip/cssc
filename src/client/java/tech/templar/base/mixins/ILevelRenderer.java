package tech.templar.base.mixins;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface ILevelRenderer {
   @Accessor("entityOutlineTarget")
   RenderTarget templar$entityOutlineTarget();
}
