package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.Templar;
import tech.templar.features.module.visuals.NameTags;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> {
    @Inject(method = "shouldShowName", at = @At("HEAD"), cancellable = true)
    private void templar$hideItemName(T entity, double distanceToCameraSq, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof ItemEntityRenderer
            && Templar.getInstance().getModuleManager().find(NameTags.class) instanceof NameTags nameTags
            && nameTags.isEnabled()) {
            cir.setReturnValue(false);
        }
    }
}
