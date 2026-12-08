package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import tech.templar.world.BlockSelection;
import tech.templar.util.render.UpdateUtil;
import tech.templar.util.render.OpacitySubmitWrapper;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class CameraClipBlockEntityMixin {
   @WrapMethod(method = "submit")
   private void templar$transparentBlockEntity(
      BlockEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, Operation<Void> original
   ) {
      SubmitNodeCollector actual = state.blockPos != null && BlockSelection.selected().contains(state.blockPos.asLong())
         ? OpacitySubmitWrapper.wrap(collector, UpdateUtil.opacity(state.blockPos))
         : collector;
      original.call(new Object[]{state, pose, actual, camera});
   }
}
