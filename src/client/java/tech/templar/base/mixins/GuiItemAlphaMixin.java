package tech.templar.base.mixins;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.GuiItemAtlas.SlotView;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import tech.templar.ui.SetGuiPassUtil;

@Mixin(GuiRenderer.class)
public abstract class GuiItemAlphaMixin {
   @ModifyConstant(method = "submitBlitFromItemAtlas", constant = @Constant(intValue = -1))
   private int templar$applyItemAlpha(int color, GuiItemRenderState state, SlotView slot) {
      return SetGuiPassUtil.consumeAlpha(state, color);
   }
}
