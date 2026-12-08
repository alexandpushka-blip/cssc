package tech.templar.features.module.visuals;
import tech.templar.render.Material;

import com.ferra13671.gltextureutils.atlas.TextureBorder;
import com.mojang.blaze3d.textures.GpuTextureView;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.base.mixins.IItemStackRenderState;
import tech.templar.features.module.misc.NameProtect;
import tech.templar.render.Batch;
import tech.templar.util.math.Bounds;
import tech.templar.base.module.Category;
import tech.templar.base.event.RenderOverlayEvent;
import tech.templar.render.core.Color;
import tech.templar.base.event.Event;
import tech.templar.render.FaceBatche;
import tech.templar.render.Font;
import tech.templar.util.render.FrameEntry;
import tech.templar.render.TextureUniformBinder;
import tech.templar.base.setting.Glow;
import tech.templar.render.TextureIdResolver;
import tech.templar.render.FontRegistry;
import tech.templar.util.text.Label;
import tech.templar.util.text.Labels;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.render.OnRenderUtil;
import tech.templar.ui.PickerTitle;
import tech.templar.util.render.Rects;
import tech.templar.render.RenderedItemLayer;
import tech.templar.util.text.RankSymbols;
import tech.templar.ui.SetGuiPassUtil;
import tech.templar.base.setting.Targets;
import tech.templar.util.text.Texts;

@ModuleInfo(name = "NameTags", category = Category.Visuals)
public class NameTags extends Module {
   public static final RandomSource ITEM_RANDOM = RandomSource.create(0L);
   public static final Identifier SHIELD_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/shield/shield_base_nopattern.png");
   public static final TextureBorder SHIELD_FRONT = new TextureBorder(0.0F, 0.0F, 0.1875F, 0.34375F);
   public static final int WHITE_TINT = -1;
   public static final Color NAME_BG = Color.of(0, 0, 0, 115);
   public static final Color FRIEND_NAME_BG = Color.of(75, 227, 140, 115);
   public static final float ITEM_SIZE = 13.0F;
   public static final float HEAD_RADIUS = 4.5499997F;
   public static final float ITEM_GAP = 2.0F;
   public static final float ITEM_PADDING = 3.0F;
   public static final float ITEM_TAG_GAP = 3.0F;
   public static final float NAME_ICON_GAP = 3.0F;
   public final List<FrameEntry> frameEntries = new ArrayList<>();
   public final Set<RenderedItemLayer> renderedItemLayers = new HashSet<>();
   public final ItemStackRenderState itemRenderState = new ItemStackRenderState();
   public final Labels labels = new Labels();
   public final Targets targets = new Targets("Цели").values(new Glow("Игроки").defaultValue(true), new Glow("Предметы").defaultValue(true));
   public final Glow playerHead = new Glow("Голова игрока").defaultValue(true);
   public final Glow itemIcons = new Glow("Иконки предметов").defaultValue(true);

   @Override
   public void onDisable() {
      this.labels.clear();
      this.itemRenderState.clear();
      this.frameEntries.clear();
      this.renderedItemLayers.clear();
      super.onDisable();
   }

   @Override
   public void onEvent(Event event) {
      if (mc.player != null && mc.level != null) {
         if (event instanceof RenderOverlayEvent) {
            Font font = FontRegistry.sfbold(14);
            float tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            boolean firstPerson = mc.options.getCameraType().isFirstPerson();
            Vec3 playerEye = null;
            float tagHeight = font.getTextHeight() + 4.0F;
            List<FrameEntry> entries = this.frameEntries;
            entries.clear();
            boolean showPlayers = this.targets.isEnabled("Игроки");
            boolean showItems = this.targets.isEnabled("Предметы");

            for (Entity entity : mc.level.entitiesForRendering()) {
               if (showPlayers && entity instanceof Player player) {
                  if (player != mc.player || !firstPerson) {
                     Vec2 pos = OnRenderUtil.worldToScreen(player.getPosition(tickDelta).add(0.0, player.getBbHeight() + 0.4F, 0.0));
                     if (pos != null) {
                         Component name = player.getCustomName() != null ? player.getCustomName() : player.getDisplayName();
                         NameProtect np = NameProtect.get();
                         if (np != null && player == mc.player) {
                            name = np.replaceRankSymbol(name);
                         }

                         name = RankSymbols.replaceSymbols(name);
                         if (np != null) {
                            name = np.patchText(name);
                         }

                        MutableComponent nickname = name.copy().append(" §7[§c" + Math.round(player.getHealth() + player.getAbsorptionAmount()) + "§7]");
                        Label label = this.labels.prepare(nickname, font);
                        float width = label.boundsWidth();
                        List<ItemStack> items = this.itemIcons.getValue() ? new ArrayList<>(6) : List.of();
                        if (this.itemIcons.getValue()) {
                           ItemStack slot;
                           if (!(slot = player.getItemBySlot(EquipmentSlot.MAINHAND)).isEmpty()) {
                              items.add(slot);
                           }

                           if (!(slot = player.getItemBySlot(EquipmentSlot.OFFHAND)).isEmpty()) {
                              items.add(slot);
                           }

                           if (!(slot = player.getItemBySlot(EquipmentSlot.HEAD)).isEmpty()) {
                              items.add(slot);
                           }

                           if (!(slot = player.getItemBySlot(EquipmentSlot.CHEST)).isEmpty()) {
                              items.add(slot);
                           }

                           if (!(slot = player.getItemBySlot(EquipmentSlot.LEGS)).isEmpty()) {
                              items.add(slot);
                           }

                           if (!(slot = player.getItemBySlot(EquipmentSlot.FEET)).isEmpty()) {
                              items.add(slot);
                           }
                        }

                        boolean friend = player != mc.player && Templar.getInstance().getFriendManager().isFriend(player);
                        Identifier skin = this.playerHead.getValue() && player instanceof AbstractClientPlayer clientPlayer
                           ? clientPlayer.getSkin().body().texturePath()
                           : null;
                        entries.add(FrameEntry.create(pos, label, width, tagHeight, items, friend, skin, ItemStack.EMPTY));
                     }
                  }
               } else if (showItems && entity instanceof ItemEntity item) {
                  if (playerEye == null) {
                     playerEye = mc.player.getEyePosition(tickDelta);
                  }

                  Vec2 pos = OnRenderUtil.worldToScreen(
                     item.getPosition(tickDelta).add(0.0, item.getBbHeight() + playerEye.distanceTo(item.getBoundingBox().getCenter()) / 20.0, 0.0)
                  );
                  if (pos != null) {
                     Component name = item.getCustomName() != null ? item.getCustomName() : item.getDisplayName();
                     name = RankSymbols.replaceSymbols(name);
                     ItemStack itemStack = item.getItem();
                     if (itemStack.getCount() > 1) {
                        name = name.copy().append(" §7x" + itemStack.getCount());
                     }

                     Label label = this.labels.prepare(name, font);
                     float width = label.boundsWidth();
                     entries.add(
                        FrameEntry.create(pos, label, width, tagHeight, List.of(), false, null, this.itemIcons.getValue() ? itemStack : ItemStack.EMPTY)
                     );
                  }
               }
            }

            for (int index = 0; index < entries.size(); index++) {
               FrameEntry entry = entries.get(index);
               this.renderItems(entry.items(), entry.pos().x, entry.nameBounds().y(), entries, index, entry.friend());
               new Rects()
                  .rectSizedColor(
                     entry.nameBounds().x(),
                     entry.nameBounds().y(),
                     entry.nameBounds().width(),
                     entry.nameBounds().height(),
                     0.0F,
                     entry.friend() ? FRIEND_NAME_BG : NAME_BG
                  )
                  .build()
                  .tryDraw()
                  .close();
               this.renderNameIcon(entry, entries, index);
               new Texts()
                  .text(
                     new PickerTitle(
                           entry.label().text(),
                           entry.pos().x + entry.iconInset() / 2.0F - entry.label().centeredWidth() / 2.0F,
                           entry.nameBounds().y() + (entry.nameBounds().height() - font.getTextHeight()) / 2.0F
                        )
                        .withColor(Color.of(255, 255, 255, 255))
                        .withFont(font)
                  )
                  .build()
                  .tryDraw()
                  .close();
            }

            entries.clear();
         }
      }
   }

   public void renderNameIcon(FrameEntry entry, List<FrameEntry> entries, int index) {
      if (entry.iconInset() != 0.0F) {
         float x = entry.nameBounds().x() + 4.0F;
         float y = entry.nameBounds().y() + (entry.nameBounds().height() - 13.0F) / 2.0F;
         if (entry.skin() != null) {
            int skinTexture = TextureIdResolver.id(mc.getTextureManager().getTexture(entry.skin()));
            if (skinTexture == -1) {
               return;
            }

            Color white = Color.ofRGBA(-1);
            TextureIdResolver.filtering(skinTexture, 9728);

            try {
               new FaceBatche()
                  .setTexture(skinTexture)
                  .rectSizedColorUvClipped(x, y, 13.0F, 13.0F, 4.5499997F, white, 0.125F, 0.125F, 0.25F, 0.25F)
                  .rectSizedColorUvClipped(x, y, 13.0F, 13.0F, 4.5499997F, white, 0.625F, 0.125F, 0.75F, 0.25F)
                  .build()
                  .tryDraw()
                  .close();
            } finally {
               TextureIdResolver.filtering(skinTexture, 9729);
            }
         } else if (mc.gui.screen() == null && !this.isCoveredByLaterNameTag(Bounds.of(x, y, 13.0F, 13.0F), entries, index)) {
            SetGuiPassUtil.submitWorld(entry.nameItem(), x + 6.5F, y + 6.5F, 13.0F);
         }
      }
   }

   public void renderItems(List<ItemStack> items, float centerX, float nameTopY, List<FrameEntry> entries, int currentIndex, boolean friend) {
      if (!items.isEmpty()) {
         float width = items.size() * 13.0F + (items.size() - 1) * 2.0F + 6.0F;
         float height = 19.0F;
         float x = centerX - width / 2.0F;
         float y = nameTopY - height - 3.0F;
         new Rects().rectSizedColor(x, y, width, height, 0.0F, friend ? FRIEND_NAME_BG : NAME_BG).build().tryDraw().close();
         Map<GpuTextureView, Batch> batches = new HashMap<>();

         try {
            Font countFont = FontRegistry.sfbold(9);

            try (Texts countText = new Texts(countFont)) {
               float itemX = x + 3.0F;
               float itemY = y + 3.0F;

               for (ItemStack stack : items) {
                  if (!this.queuePlayerHead(stack, itemX, itemY, entries, currentIndex) && !this.drawShield(batches, stack, itemX, itemY)) {
                     this.drawBakedItem(batches, stack, itemX, itemY);
                  }

                  if (stack.getCount() > 1) {
                     String count = String.valueOf(stack.getCount());
                     float countX = itemX + 13.0F - countFont.getTextWidth(count) + 1.0F;
                     float countY = itemY + 13.0F - countFont.getTextHeight() + 4.0F;
                     countText.text(new PickerTitle(count, countX, countY).withColor(Color.of(255, 255, 255, 255)).withFont(countFont).withShadow(true));
                  }

                  itemX += 15.0F;
               }

               for (Batch batch : batches.values()) {
                  batch.build().tryDraw().close();
               }

               countText.build().tryDraw().close();
            }
         } finally {
            for (Batch batch : batches.values()) {
               batch.close();
            }

            batches.clear();
         }
      }
   }

   public boolean queuePlayerHead(ItemStack stack, float x, float y, List<FrameEntry> entries, int currentIndex) {
      if (stack.getItem() != Items.PLAYER_HEAD) {
         return false;
      }

      Bounds headBounds = Bounds.of(x + 1.0F, y + 1.0F, 11.0F, 11.0F);
      if (!this.isCoveredByLaterNameTag(headBounds, entries, currentIndex) && mc.gui.screen() == null) {
         SetGuiPassUtil.submitWorld(stack, x + 6.5F, y + 6.5F, 13.0F);
      }

      return true;
   }

   public boolean isCoveredByLaterNameTag(Bounds bounds, List<FrameEntry> entries, int currentIndex) {
      for (int i = currentIndex + 1; i < entries.size(); i++) {
         if (entries.get(i).bounds().intersects(bounds)) {
            return true;
         }
      }

      return false;
   }

   public boolean drawShield(Map<GpuTextureView, Batch> batches, ItemStack stack, float x, float y) {
      if (!(stack.getItem() instanceof ShieldItem)) {
         return false;
      }

      float width = 7.0909095F;
      this.addTextureRect(batches, SHIELD_TEXTURE, x + (13.0F - width) / 2.0F, y, width, 13.0F, SHIELD_FRONT, -1);
      return true;
   }

   public void drawBakedItem(Map<GpuTextureView, Batch> batches, ItemStack stack, float x, float y) {
      ItemStackRenderState renderState = this.itemRenderState;
      renderState.clear();
      mc.getItemModelResolver().updateForTopItem(renderState, stack, ItemDisplayContext.GUI, mc.level, mc.player, 0);
      if (!renderState.isEmpty()) {
         boolean rendered = false;
         Set<RenderedItemLayer> renderedLayers = this.renderedItemLayers;
         renderedLayers.clear();
         IItemStackRenderState access = (IItemStackRenderState)renderState;
          LayerRenderState[] layers = access.templar$getLayers();
          int count = Math.min(access.templar$getActiveLayerCount(), layers.length);

         for (int i = 0; i < count; i++) {
            LayerRenderState layerState = layers[i];
            IntList tintLayers = layerState.tintLayers();

            for (BakedQuad quad : layerState.prepareQuadList()) {
               MaterialInfo materialInfo = quad.materialInfo();
               TextureAtlasSprite sprite = materialInfo.sprite();
               if (sprite != null) {
                  int tint = -1;
                  if (materialInfo.isTinted()) {
                     int tintIndex = materialInfo.tintIndex();
                     if (tintIndex >= 0 && tintIndex < tintLayers.size()) {
                        tint = tintLayers.getInt(tintIndex);
                     }
                  }

                  RenderedItemLayer layer = new RenderedItemLayer(sprite, tint);
                  if (renderedLayers.add(layer)) {
                     this.addTextureRect(
                        batches, sprite.atlasLocation(), x, y, 13.0F, 13.0F, sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1(), tint
                     );
                     rendered = true;
                  }
               }
            }
         }

         if (rendered) {
            renderedLayers.clear();
         } else {
            renderedLayers.clear();
            ITEM_RANDOM.setSeed(Item.getId(stack.getItem()));
            Baked material = renderState.pickParticleMaterial(ITEM_RANDOM);
            if (material != null) {
               TextureAtlasSprite sprite = material.sprite();
               if (sprite != null) {
                  this.addTextureRect(batches, sprite.atlasLocation(), x, y, 13.0F, 13.0F, sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1(), -1);
               }
            }
         }
      }
   }

   public void addTextureRect(
      Map<GpuTextureView, Batch> batches, Identifier textureId, float x, float y, float width, float height, TextureBorder textureBorder, int color
   ) {
      AbstractTexture texture = mc.getTextureManager().getTexture(textureId);
      GpuTextureView textureView = texture.getTextureView();
      if (textureView != null) {
         this.addTextureRect(batches, textureView, x, y, width, height, textureBorder, color);
      }
   }

   public void addTextureRect(
      Map<GpuTextureView, Batch> batches, GpuTextureView textureView, float x, float y, float width, float height, TextureBorder textureBorder, int color
   ) {
      Batch batch = batches.computeIfAbsent(textureView, view -> new Batch().setTexture(TextureUniformBinder.GL_TEXTURE_VIEW, view));
      batch.rectSizedColor(x, y, width, height, Color.ofRGBA(color), textureBorder);
   }

   public void addTextureRect(
      Map<GpuTextureView, Batch> batches, Identifier textureId, float x, float y, float width, float height, float u1, float v1, float u2, float v2, int color
   ) {
      AbstractTexture texture = mc.getTextureManager().getTexture(textureId);
      GpuTextureView textureView = texture.getTextureView();
      if (textureView != null) {
         this.addTextureRect(batches, textureView, x, y, width, height, u1, v1, u2, v2, color);
      }
   }

   public void addTextureRect(
      Map<GpuTextureView, Batch> batches,
      GpuTextureView textureView,
      float x,
      float y,
      float width,
      float height,
      float u1,
      float v1,
      float u2,
      float v2,
      int color
   ) {
      Batch batch = batches.computeIfAbsent(textureView, view -> new Batch().setTexture(TextureUniformBinder.GL_TEXTURE_VIEW, view));
      batch.rectSizedColorUv(x, y, width, height, Color.ofRGBA(color), u1, v1, u2, v2);
   }
}
