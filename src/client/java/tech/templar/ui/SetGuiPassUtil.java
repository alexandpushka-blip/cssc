package tech.templar.ui;
import tech.templar.render.Icon;
import tech.templar.render.UiTextBatch;
import tech.templar.util.text.FormattedText;
import tech.templar.util.text.TextEntry;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.locale.Language;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class SetGuiPassUtil {
   private static final class PixelItem {
      ItemStack stack;
      float x;
      float y;
      float size;
      boolean decorations;
      boolean durabilityBar;

      void set(ItemStack stack, float x, float y, float size, boolean decorations, boolean durabilityBar) {
         this.stack = stack;
         this.x = x;
         this.y = y;
         this.size = size;
         this.decorations = decorations;
         this.durabilityBar = durabilityBar;
      }

      void clearReference() {
         this.stack = null;
      }
   }
   private static final List<PixelItem> PIXEL_ITEMS = new ArrayList<>();
   private static int pixelItemCount;
   private static final List<Consumer<GuiGraphicsExtractor>> GUI_PREVIEWS = new ArrayList<>();

   public static void submitGuiPreview(Consumer<GuiGraphicsExtractor> preview) {
      GUI_PREVIEWS.add(preview);
   }

   /** ClickGui uses window pixels and deliberately ignores the independent HUD scale. */
   public static void submitGuiItem(ItemStack stack, float x, float y, float size, float alpha,
                                    float clipX, float clipY, float clipWidth, float clipHeight) {
      if (stack == null || stack.isEmpty() || alpha <= 0) return;
      var window = Minecraft.getInstance().getWindow();
      float sx = window.getWidth() / (float)Math.max(1, window.getScreenWidth());
      float sy = window.getHeight() / (float)Math.max(1, window.getScreenHeight());
      GuiScissor icon = nextIcon();
      icon.stack = stack;
      icon.centerX = x * sx;
      icon.centerY = y * sy;
      icon.sizePx = size * sx;
      icon.alpha = Math.clamp(alpha, 0, 1);
      icon.clip = null;
      icon.primitiveClip = true;
      icon.clipX = clipX * sx;
      icon.clipY = clipY * sy;
      icon.clipWidth = clipWidth * sx;
      icon.clipHeight = clipHeight * sy;
      icon.world = false;
   }
   public static final List<GuiScissor> QUEUE = new ArrayList<>();
   public static final List<TextEntry> TEXT_QUEUE = new ArrayList<>();
   public static final List<tech.templar.render.Icon> ENTITY_QUEUE = new ArrayList<>();
   public static final Map<GuiItemRenderState, Float> ITEM_ALPHA = new IdentityHashMap<>();
   public static final Map<GuiEntityRenderState, Float> ENTITY_ALPHA = new IdentityHashMap<>();
   public static int queueSize;
   public static boolean worldSource;
   public static int textQueueSize;
   public static int entityQueueSize;
   public static boolean guiPass;

   public static void setGuiPass(boolean value) {
      guiPass = value;
   }

   public static boolean inGuiPass() {
      return guiPass;
   }

   /** Top-left and size in physical pixels; independent of the HUD layout scale. */
   public static void submitItemPixels(ItemStack stack, float x, float y, float sizePx, boolean decorations) {
      submitItemPixels(stack, x, y, sizePx, decorations, false);
   }

   /** Queues the vanilla durability bar without item count or other decorations. */
   public static void submitItemPixels(ItemStack stack, float x, float y, float sizePx,
                                       boolean decorations, boolean durabilityBar) {
      if (stack != null && !stack.isEmpty() && sizePx > 0.0F) {
         PixelItem icon;
         if (pixelItemCount == PIXEL_ITEMS.size()) {
            icon = new PixelItem();
            PIXEL_ITEMS.add(icon);
         } else {
            icon = PIXEL_ITEMS.get(pixelItemCount);
         }
         icon.set(stack, x, y, sizePx, decorations, durabilityBar);
         pixelItemCount++;
      }
   }

   public static void submit(ItemStack stack, float centerX, float centerY, float sizePx) {
      submit(stack, centerX, centerY, sizePx, null);
   }

   public static void submitWorld(ItemStack stack, float centerX, float centerY, float sizePx) {
      worldSource = true;

      try {
         submit(stack, centerX, centerY, sizePx, (float[])null);
      } finally {
         worldSource = false;
      }
   }

   public static void submitWorld(ItemStack stack, float centerX, float centerY, float sizePx, float alpha) {
      worldSource = true;

      try {
         submit(stack, centerX, centerY, sizePx, alpha);
      } finally {
         worldSource = false;
      }
   }

   public static void submit(ItemStack stack, float centerX, float centerY, float sizePx, float alpha) {
      if (stack != null && !stack.isEmpty() && !(alpha <= 0.0F)) {
         float hudScale = currentHudScale();
         GuiScissor icon = nextIcon();
         icon.stack = stack;
         icon.centerX = centerX * hudScale;
         icon.centerY = centerY * hudScale;
         icon.sizePx = sizePx * hudScale;
         icon.alpha = Math.clamp(alpha, 0.0F, 1.0F);
         icon.clip = null;
         icon.primitiveClip = false;
         icon.world = worldSource;
      }
   }

   public static void submit(ItemStack stack, float centerX, float centerY, float sizePx, float[] clip) {
      if (stack != null && !stack.isEmpty()) {
         float hudScale = currentHudScale();
         GuiScissor icon = nextIcon();
         icon.stack = stack;
         icon.centerX = centerX * hudScale;
         icon.centerY = centerY * hudScale;
         icon.sizePx = sizePx * hudScale;
         icon.alpha = 1.0F;
         icon.clip = scaledClip(clip, hudScale);
         icon.primitiveClip = false;
         icon.world = worldSource;
      }
   }

   public static void submit(ItemStack stack, float centerX, float centerY, float sizePx, float clipX, float clipY, float clipWidth, float clipHeight) {
      submit(stack, centerX, centerY, sizePx, 1.0F, clipX, clipY, clipWidth, clipHeight);
   }

   public static void submit(ItemStack stack, float centerX, float centerY, float sizePx, float alpha,
                             float clipX, float clipY, float clipWidth, float clipHeight) {
      if (stack != null && !stack.isEmpty()) {
         float hudScale = currentHudScale();
         GuiScissor icon = nextIcon();
         icon.stack = stack;
         icon.centerX = centerX * hudScale;
         icon.centerY = centerY * hudScale;
         icon.sizePx = sizePx * hudScale;
         icon.alpha = Math.clamp(alpha, 0.0F, 1.0F);
         icon.clip = null;
         icon.primitiveClip = true;
         icon.clipX = clipX * hudScale;
         icon.clipY = clipY * hudScale;
         icon.clipWidth = clipWidth * hudScale;
         icon.clipHeight = clipHeight * hudScale;
         icon.world = worldSource;
      }
   }

   public static void submitText(String text, float x, float y, int color) {
      submitText(text, x, y, color, 1.0F);
   }

   public static void submitText(String text, float x, float y, int color, float scale) {
      if (text != null && !text.isEmpty()) {
         float hudScale = currentHudScale();
         TextEntry label = nextLabel();
         label.text = text;
         label.x = x * hudScale;
         label.y = y * hudScale;
         label.color = color;
         label.scale = scale * hudScale;
      }
   }

   public static void submitEntity(
      LivingEntity entity, float x0, float y0, float x1, float y1, float scalePx, float yOffsetBlocks, float lookX, float lookY, float[] clip
   ) {
      if (entity != null) {
         float hudScale = currentHudScale();
         tech.templar.render.Icon icon = nextEntityIcon();
         setEntity(
            icon, entity, x0 * hudScale, y0 * hudScale, x1 * hudScale, y1 * hudScale, scalePx * hudScale, yOffsetBlocks, lookX * hudScale, lookY * hudScale
         );
         icon.clip = scaledClip(clip, hudScale);
         icon.primitiveClip = false;
         icon.world = worldSource;
      }
   }

   public static void submitEntityRotated(
      LivingEntity entity,
      float x0,
      float y0,
      float x1,
      float y1,
      float scalePx,
      float yOffsetBlocks,
      float yawDegrees,
      float pitchDegrees,
      float alpha,
      float clipX,
      float clipY,
      float clipWidth,
      float clipHeight
   ) {
      if (entity != null) {
         float hudScale = currentHudScale();
         tech.templar.render.Icon icon = nextEntityIcon();
         float centerX = (x0 + x1) * 0.5F * hudScale;
         float centerY = (y0 + y1) * 0.5F * hudScale;
         setEntity(icon, entity, x0 * hudScale, y0 * hudScale, x1 * hudScale, y1 * hudScale, scalePx * hudScale, yOffsetBlocks, centerX, centerY);
         icon.explicitRotation = true;
         icon.yawDegrees = yawDegrees;
         icon.pitchDegrees = pitchDegrees;
         icon.alpha = Math.clamp(alpha, 0.0F, 1.0F);
         icon.clip = null;
         icon.primitiveClip = true;
         icon.clipX = clipX * hudScale;
         icon.clipY = clipY * hudScale;
         icon.clipWidth = clipWidth * hudScale;
         icon.clipHeight = clipHeight * hudScale;
         icon.world = worldSource;
      }
   }

   public static void submitEntityPortrait(LivingEntity entity, float aX, float aY, float aSz, float viewPitchDegrees, float alpha) {
      submitEntityPortrait(entity, aX, aY, aSz, viewPitchDegrees, alpha, 1.0F);
   }

   public static void submitEntityPortrait(LivingEntity entity, float aX, float aY, float aSz, float viewPitchDegrees, float alpha, float clipHeight) {
      submitEntityPortrait(entity, aX, aY, aSz, viewPitchDegrees, alpha, clipHeight, 0.0F, 0.0F);
   }

   public static void submitEntityPortrait(
      LivingEntity entity, float aX, float aY, float aSz, float viewPitchDegrees, float alpha, float clipHeight, float offsetX, float offsetY
   ) {
      if (entity != null && !(aSz <= 0.0F)) {
         boolean gl = entity.isFallFlying();
         float cX = aX + aSz * 0.5F + offsetX;
         float cY = aY + aSz * 0.5F + offsetY;
         float mX = cX + aSz * 0.55F;
         float lift = aSz * (gl ? 0.19F : 0.09F);
         float mY = cY - aSz * (gl ? 0.12F : 0.28F) + viewPitchDegrees * 0.02F - lift;
         float bY = (float)Math.atan((cX - mX) / 40.0F);
         float hP = (float)Math.atan((cY - mY) / 40.0F);
         float hudScale = currentHudScale();
         tech.templar.render.Icon icon = nextEntityIcon();
         setEntity(
            icon,
            entity,
            (aX + offsetX + aSz * 0.16F) * hudScale,
            (aY + offsetY - aSz * (gl ? 0.38F : 0.5F) - lift) * hudScale,
            (aX + offsetX + aSz * 0.84F) * hudScale,
            (aY + offsetY + aSz * (gl ? 1.08F : 1.02F) - lift) * hudScale,
            Math.max(1.0F, Math.round(aSz * (gl ? 0.58F : 0.66F))) * hudScale,
            1.0F,
            mX * hudScale,
            mY * hudScale
         );
         icon.explicitRotation = true;
         icon.yawDegrees = 0.0F;
         icon.pitchDegrees = hP * 20.0F;
         icon.bodyYawDegrees = bY * (gl ? 14.0F : 18.0F);
         icon.headYawDegrees = bY * (gl ? 28.0F : 36.0F);
         icon.entityPitchDegrees = gl ? -88.0F - hP * 6.0F : -hP * 16.0F;
         icon.alpha = Math.clamp(alpha, 0.0F, 1.0F);
         icon.underItems = true;
         icon.clip = null;
         icon.primitiveClip = true;
         icon.clipX = aX * hudScale;
         icon.clipY = aY * hudScale;
         icon.clipWidth = aSz * hudScale;
         icon.clipHeight = aSz * Math.clamp(clipHeight, 0.0F, 1.0F) * hudScale;
         icon.world = worldSource;
      }
   }

   public static void submitEntity(
      LivingEntity entity,
      float x0,
      float y0,
      float x1,
      float y1,
      float scalePx,
      float yOffsetBlocks,
      float lookX,
      float lookY,
      float clipX,
      float clipY,
      float clipWidth,
      float clipHeight
   ) {
      if (entity != null) {
         float hudScale = currentHudScale();
         tech.templar.render.Icon icon = nextEntityIcon();
         setEntity(
            icon, entity, x0 * hudScale, y0 * hudScale, x1 * hudScale, y1 * hudScale, scalePx * hudScale, yOffsetBlocks, lookX * hudScale, lookY * hudScale
         );
         icon.clip = null;
         icon.primitiveClip = true;
         icon.clipX = clipX * hudScale;
         icon.clipY = clipY * hudScale;
         icon.clipWidth = clipWidth * hudScale;
         icon.clipHeight = clipHeight * hudScale;
         icon.world = worldSource;
      }
   }

   public static void flush(GuiRenderState state) {
      ITEM_ALPHA.clear();
      ENTITY_ALPHA.clear();
      if (queueSize != 0 || textQueueSize != 0 || entityQueueSize != 0 || pixelItemCount != 0 || !GUI_PREVIEWS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.gui.screen() != null
            && !(mc.gui.screen() instanceof ChatScreen)
            && !(mc.gui.screen() instanceof ClickGui)) {
            resetQueues();
         } else {
            float guiScale = mc.getWindow().getGuiScale();

            try {
               boolean screenOpen = mc.gui.screen() != null;

               for (int i = 0; i < entityQueueSize; i++) {
                  tech.templar.render.Icon icon = ENTITY_QUEUE.get(i);
                  if (icon.underItems) {
                     submitEntityState(state, icon, guiScale, mc);
                  }
               }

               for (int i = 0; i < queueSize; i++) {
                  GuiScissor icon = QUEUE.get(i);
                  if (!screenOpen || !icon.world) {
                     float scale = icon.sizePx / guiScale / 16.0F;
                     float x = icon.centerX / guiScale - 8.0F * scale;
                     float y = icon.centerY / guiScale - 8.0F * scale;
                     TrackingItemStackRenderState renderState = new TrackingItemStackRenderState();
                     mc.getItemModelResolver().updateForTopItem(renderState, icon.stack, ItemDisplayContext.GUI, mc.level, mc.player, 0);
                     if (!renderState.isEmpty()) {
                        ScreenRectangle scissor = icon.scissor(guiScale);
                        GuiItemRenderState guiState = new GuiItemRenderState(new Matrix3x2f().translation(x, y).scale(scale), renderState, 0, 0, scissor);
                        if (icon.alpha < 1.0F) {
                           ITEM_ALPHA.put(guiState, icon.alpha);
                        }

                        state.addItem(guiState);
                     }
                  }
               }

                if (pixelItemCount != 0) {
                   // A fresh extractor has its own pose and scissor, independent of HUD extraction.
                   GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(mc, state, 0, 0);
                   for (int i = 0; i < pixelItemCount; i++) {
                      PixelItem icon = PIXEL_ITEMS.get(i);
                      graphics.pose().identity();
                     graphics.pose().translate(icon.x / guiScale, icon.y / guiScale);
                     float scale = icon.size / guiScale / 16.0F;
                      graphics.pose().scale(scale, scale);
                      graphics.item(icon.stack, 0, 0);
                      if (icon.durabilityBar && icon.stack.isDamageableItem()
                         && icon.stack.isDamaged() && icon.stack.isBarVisible()) {
                         int barWidth = icon.stack.getBarWidth();
                         graphics.fill(RenderPipelines.GUI, 2, 13, 15, 15, 0xFF000000);
                         graphics.fill(RenderPipelines.GUI, 2, 13, 2 + barWidth, 14,
                            0xFF000000 | icon.stack.getBarColor());
                      }
                      if (icon.decorations) graphics.itemDecorations(mc.font, icon.stack, 0, 0);
                  }
               }

               for (int i = 0; i < entityQueueSize; i++) {
                  tech.templar.render.Icon icon = ENTITY_QUEUE.get(i);
                  if (!icon.underItems) {
                     submitEntityState(state, icon, guiScale, mc);
                  }
               }

               for (int i = 0; i < textQueueSize; i++) {
                  TextEntry label = TEXT_QUEUE.get(i);
                  state.addText(
                     new GuiTextRenderState(
                        mc.font,
                        Language.getInstance().getVisualOrder(net.minecraft.network.chat.FormattedText.of(label.text)),
                        new Matrix3x2f().translation(label.x / guiScale, label.y / guiScale).scale(label.scale),
                        0,
                        0,
                        label.color,
                        0,
                        true,
                        false,
                        null
                     )
                  );
               }
               if (!GUI_PREVIEWS.isEmpty()) {
                  GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(mc, state, 0, 0);
                  for (Consumer<GuiGraphicsExtractor> preview : GUI_PREVIEWS) preview.accept(graphics);
               }
            } catch (Throwable throwable) {
               throwable.printStackTrace();
            } finally {
               resetQueues();
            }
         }
      }
   }

   public static void discardPending() {
      ITEM_ALPHA.clear();
      ENTITY_ALPHA.clear();
      resetQueues();
   }

   public static void submitEntityState(GuiRenderState state, tech.templar.render.Icon icon, float guiScale, Minecraft mc) {
      LivingEntity entity = icon.entity;
      float cx = (icon.x0 + icon.x1) / 2.0F;
      float cy = (icon.y0 + icon.y1) / 2.0F;
      float relX = (float)Math.atan((cx - icon.lookX) / (40.0F * guiScale));
      float relY = (float)Math.atan((cy - icon.lookY) / (40.0F * guiScale));
      float cameraYaw = icon.explicitRotation ? icon.yawDegrees : 0.0F;
      float cameraPitch = icon.explicitRotation ? icon.pitchDegrees : relY * 20.0F;
      float bodyYaw = icon.explicitRotation ? icon.bodyYawDegrees : relX * 20.0F;
      float headYaw = icon.explicitRotation ? icon.headYawDegrees : relX * 40.0F;
      Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
      Quaternionf camera = new Quaternionf().rotateY(cameraYaw * (float) (Math.PI / 180.0)).rotateX(cameraPitch * (float) (Math.PI / 180.0));
      pose.mul(camera);
      float bodyRot = entity.yBodyRot;
      float bodyRotO = entity.yBodyRotO;
      float yRot = entity.getYRot();
      float yRotO = entity.yRotO;
      float xRot = entity.getXRot();
      float xRotO = entity.xRotO;
      float headRot = entity.yHeadRot;
      float headRotO = entity.yHeadRotO;

      EntityRenderState renderState;
      try {
         entity.yBodyRot = 180.0F + bodyYaw;
         entity.yBodyRotO = entity.yBodyRot;
         entity.setYRot(180.0F + headYaw);
         entity.yRotO = entity.getYRot();
         entity.setXRot(icon.explicitRotation ? icon.entityPitchDegrees : -relY * 20.0F);
         entity.xRotO = entity.getXRot();
         entity.yHeadRot = entity.getYRot();
         entity.yHeadRotO = entity.getYRot();
         EntityRenderer renderer = mc.getEntityRenderDispatcher().getRenderer(entity);
         renderState = renderer.createRenderState(entity, 1.0F);
      } finally {
         entity.yBodyRot = bodyRot;
         entity.yBodyRotO = bodyRotO;
         entity.setYRot(yRot);
         entity.yRotO = yRotO;
         entity.setXRot(xRot);
         entity.xRotO = xRotO;
         entity.yHeadRot = headRot;
         entity.yHeadRotO = headRotO;
      }

      float value = entity.getScale();
      Vector3f translation = new Vector3f(0.0F, entity.getBbHeight() / 2.0F + icon.yOffsetBlocks * value, 0.0F);
      int gx0 = (int)(icon.x0 / guiScale);
      int gy0 = (int)(icon.y0 / guiScale);
      int gx1 = (int)Math.ceil(icon.x1 / guiScale);
      int gy1 = (int)Math.ceil(icon.y1 / guiScale);
      ScreenRectangle scissor = icon.scissor(guiScale, gx0, gy0, gx1, gy1);
      GuiEntityRenderState guiState = new GuiEntityRenderState(
         renderState, translation, pose, camera, gx0, gy0, gx1, gy1, icon.scalePx / guiScale * value, scissor
      );
      if (icon.alpha < 1.0F) {
         ENTITY_ALPHA.put(guiState, icon.alpha);
      }

      state.addPicturesInPictureState(guiState);
   }

   public static GuiScissor nextIcon() {
      if (queueSize == QUEUE.size()) {
         QUEUE.add(new GuiScissor());
      }

      return QUEUE.get(queueSize++);
   }

   public static TextEntry nextLabel() {
      if (textQueueSize == TEXT_QUEUE.size()) {
         TEXT_QUEUE.add(new TextEntry());
      }

      return TEXT_QUEUE.get(textQueueSize++);
   }

   public static tech.templar.render.Icon nextEntityIcon() {
      if (entityQueueSize == ENTITY_QUEUE.size()) {
         ENTITY_QUEUE.add(new tech.templar.render.Icon());
      }

      return ENTITY_QUEUE.get(entityQueueSize++);
   }

   public static float currentHudScale() {
      return UiTextBatch.isCollectingFrame() ? HudManager.getHudScale() : 1.0F;
   }

   public static float[] scaledClip(float[] clip, float scale) {
      return clip != null && scale != 1.0F ? new float[]{clip[0] * scale, clip[1] * scale, clip[2] * scale, clip[3] * scale} : clip;
   }

   public static void setEntity(
      tech.templar.render.Icon icon,
      LivingEntity entity,
      float x0,
      float y0,
      float x1,
      float y1,
      float scalePx,
      float yOffsetBlocks,
      float lookX,
      float lookY
   ) {
      icon.entity = entity;
      icon.x0 = x0;
      icon.y0 = y0;
      icon.x1 = x1;
      icon.y1 = y1;
      icon.scalePx = scalePx;
      icon.yOffsetBlocks = yOffsetBlocks;
      icon.lookX = lookX;
      icon.lookY = lookY;
      icon.explicitRotation = false;
      icon.yawDegrees = 0.0F;
      icon.pitchDegrees = 0.0F;
      icon.bodyYawDegrees = 0.0F;
      icon.headYawDegrees = 0.0F;
      icon.entityPitchDegrees = 0.0F;
      icon.alpha = 1.0F;
      icon.underItems = false;
   }

   public static void resetQueues() {
      GUI_PREVIEWS.clear();
      for (int i = 0; i < pixelItemCount; i++) {
         PIXEL_ITEMS.get(i).clearReference();
      }
      pixelItemCount = 0;
      for (int i = 0; i < queueSize; i++) {
         QUEUE.get(i).clearReferences();
      }

      for (int i = 0; i < textQueueSize; i++) {
         TEXT_QUEUE.get(i).text = null;
      }

      for (int i = 0; i < entityQueueSize; i++) {
         ENTITY_QUEUE.get(i).clearReferences();
      }

      queueSize = 0;
      textQueueSize = 0;
      entityQueueSize = 0;
   }

   public static int consumeAlpha(GuiItemRenderState state, int color) {
      Float alpha = ITEM_ALPHA.remove(state);
      return alpha == null ? color : applyAlpha(color, alpha);
   }

   public static int consumeEntityAlpha(GuiEntityRenderState state, int color) {
      Float alpha = ENTITY_ALPHA.remove(state);
      return alpha == null ? color : applyAlpha(color, alpha);
   }

   public static int applyAlpha(int color, float alpha) {
      float factor = Math.clamp(alpha, 0.0F, 1.0F);
      int a = Math.round((color >>> 24) * factor);
      int r = Math.round((color >>> 16 & 0xFF) * factor);
      int g = Math.round((color >>> 8 & 0xFF) * factor);
      int b = Math.round((color & 0xFF) * factor);
      return a << 24 | r << 16 | g << 8 | b;
   }
}
