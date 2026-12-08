package tech.templar.base.mixins;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface IItemStackRenderState {
   @Accessor("displayContext")
   ItemDisplayContext templar$getDisplayContext();

   @Accessor("activeLayerCount")
   int templar$getActiveLayerCount();

   @Accessor("layers")
   LayerRenderState[] templar$getLayers();
}
