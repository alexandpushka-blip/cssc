package tech.templar.render;
import tech.templar.util.cache.History;
import tech.templar.util.render.Layer;
import tech.templar.util.render.Surface;
import tech.templar.util.ui.Armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import tech.templar.base.mixins.IEntityRenderDispatcherEquipment;

public final class ArmorHistoryRenderer {
   public static final PoseStack POSE = new PoseStack();
   public static ArmorModelSet<PlayerModel> wideModels;
   public static ArmorModelSet<PlayerModel> slimModels;

   public static List<Armor> capture(AvatarRenderState state) {
      if (!state.isSpectator && state.skin != null) {
         IEntityRenderDispatcherEquipment dispatcher = (IEntityRenderDispatcherEquipment)Minecraft.getInstance().getEntityRenderDispatcher();
         EquipmentAssetManager assets = dispatcher.templar$getEquipmentAssets();
         ArrayList<Armor> pieces = new ArrayList<>(4);
         captureSlot(pieces, assets, state, EquipmentSlot.CHEST, state.chestEquipment);
         captureSlot(pieces, assets, state, EquipmentSlot.LEGS, state.legsEquipment);
         captureSlot(pieces, assets, state, EquipmentSlot.FEET, state.feetEquipment);
         captureSlot(pieces, assets, state, EquipmentSlot.HEAD, state.headEquipment);
         return List.copyOf(pieces);
      } else {
         return List.of();
      }
   }

   public static void captureSlot(List<Armor> result, EquipmentAssetManager assets, AvatarRenderState state, EquipmentSlot slot, ItemStack stack) {
      Equippable equippable = (Equippable)stack.get(DataComponents.EQUIPPABLE);
      if (equippable != null && equippable.slot() == slot && !equippable.assetId().isEmpty()) {
         ResourceKey<EquipmentAsset> asset = (ResourceKey<EquipmentAsset>)equippable.assetId().orElseThrow();
         LayerType type = slot == EquipmentSlot.LEGS ? LayerType.HUMANOID_LEGGINGS : LayerType.HUMANOID;
         ArrayList<Surface> surfaces = new ArrayList<>(3);
         int dyed = DyedItemColor.getOrDefault(stack, 0);

         for (net.minecraft.client.resources.model.EquipmentClientInfo.Layer layer : assets.get(asset).getLayers(type)) {
            int layerColor = layer.dyeable().map(dye -> dyed != 0 ? dyed : dye.colorWhenUndyed().<Integer>map(ARGB::opaque).orElse(0)).orElse(-1);
            if (layerColor != 0) {
               Identifier texture = layer.usePlayerTexture() ? state.skin.body().texturePath() : layer.getTextureLocation(type);
               surfaces.add(new Surface(texture, layerColor, null));
            }
         }

         ArmorTrim trim = (ArmorTrim)stack.get(DataComponents.TRIM);
         if (trim != null && !surfaces.isEmpty()) {
            surfaces.add(new Surface(null, -1, trim.layerAssetId(type.trimAssetPrefix(), asset)));
         }

         if (!surfaces.isEmpty()) {
            result.add(new Armor(slot, List.copyOf(surfaces), stack.hasFoil()));
         }
      }
   }

   public static void render(History frame, double x, double y, double z, float expansion, int tint, float glowStrength) {
      if (!frame.armor.isEmpty()) {
         IEntityRenderDispatcherEquipment dispatcher = (IEntityRenderDispatcherEquipment)Minecraft.getInstance().getEntityRenderDispatcher();
         TextureAtlas trimAtlas = dispatcher.templar$getAtlasManager().getAtlasOrThrow(AtlasIds.ARMOR_TRIMS);
         ArmorModelSet<PlayerModel> models = models(frame.slimArms);

         for (Armor piece : frame.armor) {
            PlayerModel model = (PlayerModel)models.get(piece.slot());
            ModelPart[] parts = History.parts(model);

            for (int i = 0; i < parts.length; i++) {
               parts[i].loadPose(frame.parts[i]);
               parts[i].visible = frame.visible[i];
            }

            for (Surface surface : piece.surfaces()) {
               TextureAtlasSprite sprite = surface.trimSprite() == null ? null : trimAtlas.getSprite(surface.trimSprite());
               Identifier texture = sprite == null ? surface.texture() : sprite.atlasLocation();
               if (texture != null) {
                  VertexConsumer consumer = sprite == null ? GhostModelBatch.CONSUMER : sprite.wrap(GhostModelBatch.CONSUMER);
                  int surfaceTint = multiply(tint, surface.dyeColor());
                  POSE.setIdentity();
                  POSE.pushPose();
                  frame.applyTransform(POSE, x, y, z, expansion);
                  GhostModelBatch.begin();

                  for (int i = 0; i < 6; i++) {
                     if (parts[i].visible) {
                        parts[i].render(POSE, consumer, 15728880, 0, surfaceTint);
                     }
                  }

                  POSE.popPose();
                  GhostModelBatch.sealGeometry();
                  GhostModelBatch.flush(texture, glowStrength * (piece.foil() ? 1.15F : 1.0F));
               }
            }
         }
      }
   }

   public static ArmorModelSet<PlayerModel> models(boolean slim) {
      if (slim) {
         if (slimModels == null) {
            slimModels = ArmorModelSet.bake(ModelLayers.PLAYER_SLIM_ARMOR, Minecraft.getInstance().getEntityModels(), part -> new PlayerModel(part, true));
         }

         return slimModels;
      } else {
         if (wideModels == null) {
            wideModels = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, Minecraft.getInstance().getEntityModels(), part -> new PlayerModel(part, false));
         }

         return wideModels;
      }
   }

   public static int multiply(int tint, int dye) {
      int r = (tint >> 16 & 0xFF) * (dye >> 16 & 0xFF) / 255;
      int g = (tint >> 8 & 0xFF) * (dye >> 8 & 0xFF) / 255;
      int b = (tint & 0xFF) * (dye & 0xFF) / 255;
      return tint & 0xFF000000 | r << 16 | g << 8 | b;
   }
}
