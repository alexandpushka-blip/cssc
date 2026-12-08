package tech.templar.render;
import tech.templar.util.render.State;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.PlayerSkinRenderCache.RenderInfo;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer.BakingContext;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock.Types;
import org.joml.Vector3fc;

public final class SkullModel implements SpecialModelRenderer<RenderInfo> {
   public final net.minecraft.world.level.block.SkullBlock.Type kind;
   public final SkullModelBase model;
   public final PlayerSkinRenderCache skinCache;
   public final Identifier textureOverride;
   public final float animation;

   public SkullModel(
      net.minecraft.world.level.block.SkullBlock.Type kind, SkullModelBase model, PlayerSkinRenderCache skinCache, Identifier textureOverride, float animation
   ) {
      this.kind = kind;
      this.model = model;
      this.skinCache = skinCache;
      this.textureOverride = textureOverride;
      this.animation = animation;
   }

   public static SpecialModelRenderer<?> bake(
      BakingContext context, net.minecraft.world.level.block.SkullBlock.Type kind, Optional<Identifier> textureOverride, float animation
   ) {
      SkullModelBase model = SkullBlockRenderer.createModel(context.entityModelSet(), kind);
      if (model == null) {
         return null;
      }

      Identifier texture = textureOverride.map(SkullModel::toEntityTexture).orElse(null);
      return new SkullModel(kind, model, context.playerSkinRenderCache(), texture, animation);
   }

   public RenderInfo extractArgument(ItemStack stack) {
      ResolvableProfile profile = (ResolvableProfile)stack.get(DataComponents.PROFILE);
      return profile == null ? null : this.skinCache.getOrDefault(profile);
   }

   public void submit(RenderInfo profile, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light, int overlay, boolean glint, int outlineColor) {
      poseStack.pushPose();
      poseStack.translate(0.5F, 0.0F, 0.5F);
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      net.minecraft.client.model.object.skull.SkullModelBase.State state = this.modelState();
      submitNodeCollector.submitModel(
         this.model, state, poseStack, this.renderType(profile), light, OverlayTexture.NO_OVERLAY, outlineColor, (CrumblingOverlay)null
      );
      poseStack.popPose();
   }

   public void getExtents(Consumer<Vector3fc> output) {
      PoseStack poseStack = new PoseStack();
      poseStack.translate(0.0F, -0.5F, 0.0F);
      poseStack.scale(-1.0F, -1.0F, 1.0F);
      net.minecraft.client.model.object.skull.SkullModelBase.State state = this.modelState();
      this.model.setupAnim(state);
      this.model.root().getExtentsForGui(poseStack, output);
   }

   public net.minecraft.client.model.object.skull.SkullModelBase.State modelState() {
      net.minecraft.client.model.object.skull.SkullModelBase.State state = new net.minecraft.client.model.object.skull.SkullModelBase.State();
      state.animationPos = this.animation;
      state.yRot = 180.0F;
      state.xRot = 0.0F;
      return state;
   }

   public RenderType renderType(RenderInfo profile) {
      if (this.kind != Types.PLAYER || profile == null) {
         return SkullBlockRenderer.getSkullRenderType(this.kind, this.textureOverride);
      } else {
         return this.textureOverride != null ? SkullBlockRenderer.getPlayerSkinRenderType(this.textureOverride) : profile.renderType();
      }
   }

   public static Identifier toEntityTexture(Identifier texture) {
      return texture.withPath(path -> "textures/entity/" + path + ".png");
   }
}
