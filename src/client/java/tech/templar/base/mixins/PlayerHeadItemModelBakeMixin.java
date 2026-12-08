package tech.templar.base.mixins;

import com.mojang.math.Transformation;
import java.util.Optional;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModel.BakingContext;
import net.minecraft.client.renderer.item.SpecialModelWrapper.Unbaked;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.render.ItemModelOverride;

@Mixin(ModelBakery.class)
public abstract class PlayerHeadItemModelBakeMixin {
   @Shadow
   @Final
   private EntityModelSet entityModelSet;
   @Shadow
   @Final
   private SpriteGetter sprites;
   @Shadow
   @Final
   private PlayerSkinRenderCache playerSkinRenderCache;

   @Inject(method = "lambda$bakeModels$1", at = @At("RETURN"), require = 0, expect = 0)
   private void templar$captureVanillaPlayerHead(
      @Coerce Object baker, @Coerce Object missingModels, Identifier identifier, @Coerce Object clientItem, CallbackInfoReturnable<ItemModel> cir
   ) {
      if (ItemModelOverride.get() == null && identifier.equals(Identifier.withDefaultNamespace("player_head"))) {
         try {
            BakingContext context = new BakingContext((ModelBaker)baker, this.entityModelSet, this.sprites, this.playerSkinRenderCache, null, null);
            Transformation transformation = new Transformation(
               new Vector3f(0.5F, 0.0F, 0.5F), new Quaternionf(1.0F, 0.0F, 0.0F, 0.0F), new Vector3f(1.0F, 1.0F, 1.0F), new Quaternionf()
            );
            Unbaked unbaked = new Unbaked(
               Identifier.withDefaultNamespace("item/template_skull"),
               Optional.of(transformation),
               new net.minecraft.client.renderer.special.PlayerHeadSpecialRenderer.Unbaked()
            );
            ItemModel baked = unbaked.bake(context, Transformation.IDENTITY.getMatrix());
            if (baked != null) {
               ItemModelOverride.set(baked);
            }
         } catch (Throwable throwable) {
         }
      }
   }
}
