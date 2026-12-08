package tech.templar.base.mixins;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tech.templar.cosmetics.CosmeticThumbnailRenderer;

@Mixin(GuiRenderer.class)
public abstract class CosmeticThumbnailRendererMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static List<PictureInPictureRenderer<?>> templar$cosmeticThumbnails(List<PictureInPictureRenderer<?>> renderers) {
        List<PictureInPictureRenderer<?>> extended = new ArrayList<>(renderers);
        extended.add(new CosmeticThumbnailRenderer());
        return extended;
    }
}
