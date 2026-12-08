package tech.templar.util.render;
import tech.templar.render.FontGenerationUtil;

import java.util.Objects;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;

public final class ItemLayerDeferrer {
   public static boolean defer(ItemStackRenderState state) {
      return FontGenerationUtil.ENABLED && (state.getClass() == ItemStackRenderState.class || state.getClass() == TrackingItemStackRenderState.class);
   }

   public static void ensureFirst(ItemStackRenderState state, LayerRenderState[] layers) {
      if (layers.length > 0 && layers[0] == null) {
         layers[0] = state.new LayerRenderState();
      }
   }

   public static LayerRenderState createInitial(ItemStackRenderState state) {
      LayerRenderState layerRenderState;
      if (defer(state)) {
         layerRenderState = null;
      } else {
         layerRenderState = state.new LayerRenderState();
      }

      return layerRenderState;
   }
}
