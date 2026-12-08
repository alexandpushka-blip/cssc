package tech.templar.base.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntityRenderer.class)
public interface ILivingEntityRenderer {
   @Accessor("layers")
   List<RenderLayer<?, ?>> templar$getLayers();

   @Invoker("setupRotations")
   void templar$setupRotations(LivingEntityRenderState state, PoseStack pose, float bodyRot, float scale);

   @Invoker("scale")
   void templar$scale(LivingEntityRenderState state, PoseStack pose);
}
