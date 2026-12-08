package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.particle.SparkBatch;
import tech.templar.ui.HudManager;
import tech.templar.ui.PickerTitle;
import tech.templar.ui.ThemeManager;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.CrmRuntime;
import tech.templar.util.render.Rects;
import tech.templar.util.render.Strokes;
import tech.templar.util.text.InkBound;
import tech.templar.util.text.Texts;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4fStack;
import org.joml.Vector4d;

public final class UiTextBatch {
   public static boolean batching;
   public static SparkBatch shadowBatch;
   public static SparkBatch sparkBatch;
   public static ListShadowBatch listShadowBatch;
   public static BlurBatch blurBatch;
   public static Strokes flatRectBatch;
   public static Rects rectBatch;
   public static ShimmerBatch shimmerBatch;
   public static Outlines outlineBatch;
   public static SpinBatch spinBatch;
   public static ArcBatch arcBatch;
   public static final Map<Font, Texts> TEXT_BATCHES = new LinkedHashMap<>();
   public static final Map<Font, Font> SCALED_FONTS = new IdentityHashMap<>();
   public static float cachedFontScale = Float.NaN;
   public static long cachedFontGeneration = -1L;
   public static final List<TextureDrawCommand> TEXTURE_COMMANDS = new ArrayList<>();
   public static final List<Runnable> GENERIC_TEXTURES = new ArrayList<>();
   public static final List<Runnable> BACKGROUND_TEXTURES = new ArrayList<>();
   public static int textureCommandCount;
   public static int[] textureOrder = new int[8];
   public static int textureOrderCount;
   public static boolean themeMode;
   public static float glassOpacity = 0.55F;
   public static float themeStrength = 0.45F;
   public static boolean shadowEnabled = true;
   public static boolean backgroundBlur = true;
   public static final float GRADIENT_SPREAD = 1.6F;
   public static final float PILL_PAD = 7.0F;
   public static final float PILL_ICON_GAP = 4.0F;
   private static float batchScale = Float.NaN;

   public static void beginBatchFrame(float scale) {
      batchScale = scale;
      beginFrame();
   }

   public static void endBatchFrame() {
      try {
         if (batching && hasPendingFrameContents()) {
            flushFrame();
         } else if (batching) {
            batching = false;
            closeFrameBatches();
            resetTextureQueues();
            BACKGROUND_TEXTURES.clear();
         }
      } finally {
         batchScale = Float.NaN;
      }
   }

   private static boolean hasPendingFrameContents() {
      return shadowBatch != null || sparkBatch != null || listShadowBatch != null || blurBatch != null
         || flatRectBatch != null || rectBatch != null || shimmerBatch != null || outlineBatch != null
         || spinBatch != null || arcBatch != null || !TEXT_BATCHES.isEmpty()
         || textureOrderCount != 0 || !GENERIC_TEXTURES.isEmpty() || !BACKGROUND_TEXTURES.isEmpty();
   }

   private static float currentScale() {
      return Float.isNaN(batchScale) ? HudManager.getHudScale() : batchScale;
   }

   public static void beginFrame() {
      float fontScale = currentScale();
      long fontGeneration = FontGenerationUtil.fontGeneration();
      if (fontScale != cachedFontScale || fontGeneration != cachedFontGeneration) {
         SCALED_FONTS.clear();
         cachedFontScale = fontScale;
         cachedFontGeneration = fontGeneration;
      }

      closeFrameBatches();
      TEXT_BATCHES.clear();
      resetTextureQueues();
      BACKGROUND_TEXTURES.clear();
      batching = true;
   }

   public static boolean isCollectingFrame() {
      return batching;
   }

   public static void flushFrame() {
      try (var profile = UiProfiler.sample(UiProfiler.Stage.FLUSH)) {
         flushProfiledFrame();
      }
   }

   private static void flushProfiledFrame() {
      batching = false;

      try {
         flushFrameContents();
      } finally {
         try {
            CrmRuntime.endHudDraws();
         } finally {
            closeFrameBatches();
            resetTextureQueues();
            BACKGROUND_TEXTURES.clear();
         }
      }
   }

   public static void closeFrameBatches() {
      if (listShadowBatch != null) {
         listShadowBatch.close();
         listShadowBatch = null;
      }

      if (shadowBatch != null) {
         shadowBatch.close();
         shadowBatch = null;
      }

      if (sparkBatch != null) {
         sparkBatch.close();
         sparkBatch = null;
      }

      if (blurBatch != null) {
         blurBatch.close();
         blurBatch = null;
      }

      if (flatRectBatch != null) {
         flatRectBatch.close();
         flatRectBatch = null;
      }

      if (rectBatch != null) {
         rectBatch.close();
         rectBatch = null;
      }

      if (shimmerBatch != null) {
         shimmerBatch.close();
         shimmerBatch = null;
      }

      if (outlineBatch != null) {
         outlineBatch.close();
         outlineBatch = null;
      }

      if (spinBatch != null) {
         spinBatch.close();
         spinBatch = null;
      }

      if (arcBatch != null) {
         arcBatch.close();
         arcBatch = null;
      }

      for (Texts batch : TEXT_BATCHES.values()) {
         batch.close();
      }

      TEXT_BATCHES.clear();
   }

   public static void flushFrameContents() {
      if (blurBatch != null) {
         float scale = currentScale();
         Matrix4fStack modelView = RenderSystem.getModelViewStack();
         modelView.pushMatrix();
         modelView.scale(1.0F / scale, 1.0F / scale, 1.0F);

         try {
            BlurAware.hudBlurProvider().ensurePrepared();
         } finally {
            modelView.popMatrix();
         }
      }

      CrmRuntime.beginHudDraws();
      if (shadowBatch != null) {
         drawFrameBatch(shadowBatch);
         shadowBatch = null;
      }

      if (blurBatch != null) {
         drawFrameBatch(blurBatch);
         blurBatch = null;
      }

      if (listShadowBatch != null) {
         drawFrameBatch(listShadowBatch);
         listShadowBatch = null;
      }

      for (Runnable draw : BACKGROUND_TEXTURES) {
         CrmRuntime.flushHudDraws();
         draw.run();
         CrmRuntime.flushHudDraws();
      }

      BACKGROUND_TEXTURES.clear();
      if (flatRectBatch != null) {
         drawFrameBatch(flatRectBatch);
         flatRectBatch = null;
      }

      if (rectBatch != null) {
         drawFrameBatch(rectBatch);
         rectBatch = null;
      }

      if (shimmerBatch != null) {
         drawFrameBatch(shimmerBatch);
         shimmerBatch = null;
      }

      if (outlineBatch != null) {
         drawFrameBatch(outlineBatch);
         outlineBatch = null;
      }

      if (spinBatch != null) {
         drawFrameBatch(spinBatch);
         spinBatch = null;
      }

      if (arcBatch != null) {
         drawFrameBatch(arcBatch);
         arcBatch = null;
      }

      for (int i = 0; i < textureOrderCount; i++) {
         int order = textureOrder[i];
         if (order > 0) {
            TextureDrawCommand first = TEXTURE_COMMANDS.get(order - 1);
            TextureIdResolver.filtering(first.textureId, first.nearestFilter ? 9728 : 9729);

            try (FaceBatche batch = new FaceBatche().setTexture(first.textureId)) {
               first.appendTo(batch);

               while (i + 1 < textureOrderCount && textureOrder[i + 1] > 0) {
                  TextureDrawCommand next = TEXTURE_COMMANDS.get(textureOrder[i + 1] - 1);
                  if (next.textureId != first.textureId || next.nearestFilter != first.nearestFilter) {
                     break;
                  }

                  next.appendTo(batch);
                  i++;
               }

               drawFrameBatch(batch);
            }
         } else {
            CrmRuntime.flushHudDraws();
            GENERIC_TEXTURES.get(-order - 1).run();
            CrmRuntime.flushHudDraws();
         }
      }

      resetTextureQueues();
      float scale = currentScale();
      if (sparkBatch != null) {
         drawSparkBatch(sparkBatch);
         sparkBatch = null;
      }

      Matrix4fStack modelView = RenderSystem.getModelViewStack();
      boolean cancelHudScale = Math.abs(scale - 1.0F) > 0.001F;
      if (cancelHudScale) {
         modelView.pushMatrix();
         modelView.scale(1.0F / scale, 1.0F / scale, 1.0F);
      }

      try {
         for (Texts batch : TEXT_BATCHES.values()) {
            drawFrameBatch(batch);
         }
      } finally {
         if (cancelHudScale) {
            modelView.popMatrix();
         }
      }

      TEXT_BATCHES.clear();
   }

   public static void drawFrameBatch(Drawable batch) {
      try (var profile = UiProfiler.sample(batch instanceof Rects ? UiProfiler.Stage.RECTS
         : batch instanceof Texts ? UiProfiler.Stage.TEXT : UiProfiler.Stage.OTHER)) {
         drawProfiledBatch(batch);
      }
   }

   private static void drawProfiledBatch(Drawable batch) {
      int previousDepth = CrmRuntime.beginHudUploads();

      try {
         batch.build().tryDraw();
      } finally {
         try {
            batch.close();
         } finally {
            CrmRuntime.endHudUploads(previousDepth);
         }
      }
   }

   public static void drawSparkBatch(SparkBatch batch) {
      CrmRuntime.flushHudDraws();

      try {
         CrmRuntime.blend(770, 1, 0, 1);

         drawFrameBatch(batch);
      } finally {
         try {
            CrmRuntime.flushHudDraws();
         } finally {
            CrmRuntime.blend(770, 771, 1, 771);
         }
      }
   }

   public static void spark(float cx, float cy, float size, Color color) {
      if (!(size <= 0.0F) && !(color.getColor()[3] <= 0.0F)) {
         SparkBatch batch;
         if (batching) {
            if (sparkBatch == null) {
               sparkBatch = new SparkBatch();
            }

            batch = sparkBatch;
         } else {
            batch = new SparkBatch();
         }

         try {
            float[] rgba = color.getColor();
            float radius = size * 0.12F;
            batch.rectSized(cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, radius, size * 1.15F, Color.of(rgba[0], rgba[1], rgba[2], rgba[3] * 0.65F));
            float core = size * 0.22F;
            batch.rectSized(
               cx - core,
               cy - core,
               core * 2.0F,
               core * 2.0F,
               core,
               Math.max(0.45F, size * 0.28F),
               Color.of(rgba[0] + (1.0F - rgba[0]) * 0.78F, rgba[1] + (1.0F - rgba[1]) * 0.78F, rgba[2] + (1.0F - rgba[2]) * 0.78F, rgba[3])
            );
            if (!batching) {
               drawSparkBatch(batch);
            }
         } finally {
            if (!batching) {
               batch.close();
            }
         }
      }
   }

   public static void submitTexture(Runnable draw) {
      if (batching) {
         int index = GENERIC_TEXTURES.size();
         GENERIC_TEXTURES.add(draw);
         appendTextureOrder(-(index + 1));
      } else {
         draw.run();
      }
   }

   public static void submitRoundedTexture(
      int textureId, float x, float y, float width, float height, float radius, Color color, float u1, float v1, float u2, float v2, boolean nearestFilter
   ) {
      if (!batching) {
         drawRoundedTexture(textureId, x, y, width, height, radius, color, u1, v1, u2, v2, nearestFilter);
      } else {
         if (textureCommandCount == TEXTURE_COMMANDS.size()) {
            TEXTURE_COMMANDS.add(new TextureDrawCommand());
         }

         TextureDrawCommand command = TEXTURE_COMMANDS.get(textureCommandCount);
         command.set(textureId, x, y, width, height, radius, color, u1, v1, u2, v2, nearestFilter);
         appendTextureOrder(++textureCommandCount);
      }
   }

   public static void submitRoundedBackgroundTexture(
      int textureId, float x, float y, float width, float height, float radius, Color color, float u1, float v1, float u2, float v2, boolean nearestFilter
   ) {
      if (!batching) {
         drawRoundedTexture(textureId, x, y, width, height, radius, color, u1, v1, u2, v2, nearestFilter);
      } else {
         BACKGROUND_TEXTURES.add(() -> drawRoundedTexture(textureId, x, y, width, height, radius, color, u1, v1, u2, v2, nearestFilter));
      }
   }

   public static void appendTextureOrder(int value) {
      if (textureOrderCount == textureOrder.length) {
         int[] expanded = new int[textureOrder.length * 2];
         System.arraycopy(textureOrder, 0, expanded, 0, textureOrder.length);
         textureOrder = expanded;
      }

      textureOrder[textureOrderCount++] = value;
   }

   public static void resetTextureQueues() {
      for (int i = 0; i < textureCommandCount; i++) {
         TEXTURE_COMMANDS.get(i).color = null;
      }

      textureCommandCount = 0;
      GENERIC_TEXTURES.clear();
      textureOrderCount = 0;
   }

   public static SparkBatch shadowBatch() {
      if (shadowBatch == null) {
         shadowBatch = new SparkBatch();
      }

      return shadowBatch;
   }

   public static BlurBatch blurBatch() {
      if (blurBatch == null) {
         blurBatch = new BlurBatch(BlurAware.hudBlurProvider());
      }

      return blurBatch;
   }

   public static Strokes flatRectBatch() {
      if (flatRectBatch == null) {
         flatRectBatch = new Strokes();
      }

      return flatRectBatch;
   }

   public static Rects rectBatch() {
      if (rectBatch == null) {
         rectBatch = new Rects();
      }

      return rectBatch;
   }

   public static ShimmerBatch shimmerBatch() {
      if (shimmerBatch == null) {
         shimmerBatch = new ShimmerBatch();
      }

      return shimmerBatch;
   }

   public static Outlines outlineBatch() {
      if (outlineBatch == null) {
         outlineBatch = new Outlines();
      }

      return outlineBatch;
   }

   public static SpinBatch spinBatch() {
      if (spinBatch == null) {
         spinBatch = new SpinBatch();
      }

      return spinBatch;
   }

   public static ArcBatch arcBatch() {
      if (arcBatch == null) {
         arcBatch = new ArcBatch();
      }

      return arcBatch;
   }

   public static void drawRoundedTexture(
      int textureId, float x, float y, float width, float height, float radius, Color color, float u1, float v1, float u2, float v2, boolean nearestFilter
   ) {
      int filter = nearestFilter ? 9728 : 9729;
      TextureIdResolver.filtering(textureId, filter);

      try (FaceBatche batch = new FaceBatche().setTexture(textureId).rectSizedColorUv(x, y, width, height, radius, color, u1, v1, u2, v2)) {
         drawFrameBatch(batch);
      }
   }

   public static void setBackgroundBlur(boolean enabled) {
      backgroundBlur = enabled;
   }

   public static boolean isBackgroundBlurEnabled() {
      return backgroundBlur && ThemeManager.isBlurBackground();
   }

   public static void setStyle(boolean theme, float opacity, float strength, boolean shadow) {
      themeMode = theme;
      glassOpacity = Math.clamp(opacity, 0.0F, 1.0F);
      themeStrength = theme ? Math.clamp(strength, 0.0F, 1.0F) : 0.0F;
      shadowEnabled = shadow;
   }

   public static float bodyAlpha() {
      return ThemeManager.isBlurBackground() ? glassOpacity : 1.0F;
   }

   public static Color panelBg() {
      return AccentUtil.bg(255.0 * bodyAlpha());
   }

   public static Color panelBgSoft() {
      return AccentUtil.bgDeep(255.0 * bodyAlpha());
   }

   public static Color accent(double alpha) {
      return AccentUtil.accent(alpha);
   }

   public static Color white(double alpha) {
      return AccentUtil.textPrimary(alpha);
   }

   public static Color dim(double alpha) {
      return AccentUtil.textMuted(alpha);
   }

   public static Color outline(double alpha) {
      return AccentUtil.highlight(alpha);
   }

   public static void blur(float x, float y, float w, float h, float round) {
      if (isBackgroundBlurEnabled()) {
         if (batching) {
            float scale = currentScale();
            BlurAware.hudBlurProvider().requestRegion(x * scale, y * scale, w * scale, h * scale);
            blurBatch().rectSized(x, y, w, h, round);
         } else {
            new BlurBatch(BlurAware.blurProvider()).rectSized(x, y, w, h, round).build().tryDraw().close();
         }
      }
   }

   public static void rect(float x, float y, float w, float h, float round, Color color) {
      if (batching) {
         rectBatch().rectSizedColor(x, y, w, h, round, color);
      } else {
         new Rects().rectSizedColor(x, y, w, h, round, color).build().tryDraw().close();
      }
   }

   public static void rect(float x, float y, float w, float h, Vector4d corners, Color color) {
      if (batching) {
         rectBatch().rectSizedColor(x, y, w, h, corners, color);
      } else {
         new Rects().rectSizedColor(x, y, w, h, corners, color).build().tryDraw().close();
      }
   }

   public static void topRoundedRect(float x, float y, float w, float h, float radius, Color color) {
      if (batching) {
         rectBatch().rectSizedTopRoundedColor(x, y, w, h, radius, color);
      } else {
         try (Rects rect = new Rects()) {
            rect.rectSizedTopRoundedColor(x, y, w, h, radius, color).build().tryDraw();
         }
      }
   }

   public static void diagonalSplitRect(float x, float y, float w, float h, float radius, Color left, Color right) {
      if (batching) {
         rectBatch().rectSizedDiagonalSplitColor(x, y, w, h, radius, left, right);
      } else {
         try (Rects rect = new Rects()) {
            rect.rectSizedDiagonalSplitColor(x, y, w, h, radius, left, right).build().tryDraw();
         }
      }
   }

   public static void gradientH(float x, float y, float w, float h, float round, Color left, Color right) {
      if (batching) {
         rectBatch().rectSized(x, y, w, h, round, RectColors.horizontalGradient(left, right));
      } else {
         new Rects().rectSized(x, y, w, h, round, RectColors.horizontalGradient(left, right)).build().tryDraw().close();
      }
   }

   public static void gradientV(float x, float y, float w, float h, float round, Color top, Color bottom) {
      if (batching) {
         rectBatch().rectSized(x, y, w, h, round, RectColors.verticalGradient(top, bottom));
      } else {
         new Rects().rectSized(x, y, w, h, round, RectColors.verticalGradient(top, bottom)).build().tryDraw().close();
      }
   }

   public static void gradientVFlat(float x, float y, float w, float h, Color top, Color bottom) {
      RectColors colors = RectColors.verticalGradient(top, bottom);
      gradientFlat(x, y, w, h, colors);
   }

   public static void gradientFlat(float x, float y, float w, float h, RectColors colors) {
      if (batching) {
         flatRectBatch().rectSized(x, y, w, h, colors);
      } else {
         new Strokes().rectSized(x, y, w, h, colors).build().tryDraw().close();
      }
   }

   public static void shadow(float x, float y, float w, float h, float round, float softness, Color color) {
      if (batching) {
         shadowBatch().rectSized(x, y, w, h, round, softness, color);
      } else {
         new SparkBatch().rectSized(x, y, w, h, round, softness, color).build().tryDraw().close();
      }
   }

   public static void stroke(float x, float y, float w, float h, float round, float thickness, Color color) {
      if (batching) {
         outlineBatch().rectSized(x, y, w, h, round, thickness, color);
      } else {
         new Outlines().rectSized(x, y, w, h, round, thickness, color).build().tryDraw().close();
      }
   }

   public static void shimmer(float x, float y, float w, float h, float round, Color colorA, Color colorB, float angleDeg, float speed) {
      float rad = (float)Math.toRadians(angleDeg);
      float flowX = (float)Math.cos(rad) * speed;
      float flowY = (float)Math.sin(rad) * speed;
      if (batching) {
         shimmerBatch().rectSized(x, y, w, h, round, colorA, colorB, flowX, flowY);
      } else {
         new ShimmerBatch().rectSized(x, y, w, h, round, colorA, colorB, flowX, flowY).build().tryDraw().close();
      }
   }

   public static void shimmerH(float x, float y, float w, float h, float round, Color a, Color b) {
      shimmer(x, y, w, h, round, a, b, 0.0F, 2.5F);
   }

   public static void shimmerV(float x, float y, float w, float h, float round, Color a, Color b) {
      shimmer(x, y, w, h, round, a, b, 90.0F, 2.5F);
   }

   public static void spinStroke(float x, float y, float w, float h, float round, float thickness, Color color) {
      if (batching) {
         spinBatch().rectSized(x, y, w, h, round, thickness, color);
      } else {
         new SpinBatch().rectSized(x, y, w, h, round, thickness, color).build().tryDraw().close();
      }
   }

   public static void arc(float cx, float cy, float radius, float thickness, float startDeg, float sweepDeg, Color color) {
      arc(cx, cy, radius, thickness, startDeg, sweepDeg, color, true);
   }

   public static void arc(float cx, float cy, float radius, float thickness, float startDeg, float sweepDeg, Color color, boolean roundCaps) {
      if (!(sweepDeg <= 0.0F)) {
         if (batching) {
            arcBatch().arc(cx, cy, radius, thickness, startDeg, sweepDeg, color, roundCaps);
         } else {
            new ArcBatch().arc(cx, cy, radius, thickness, startDeg, sweepDeg, color, roundCaps).build().tryDraw().close();
         }
      }
   }

   public static void progressRing(float cx, float cy, float radius, float thickness, float progress, Color track, Color fill) {
      arc(cx, cy, radius, thickness, 0.0F, 360.0F, track);
      float sweep = Math.clamp(progress, 0.0F, 1.0F) * 360.0F;
      if (sweep > 0.01F) {
         arc(cx, cy, radius, thickness, 0.0F, sweep, fill, false);
      }
   }

   public static void panel(float x, float y, float w, float h, float round) {
      panelBody(x, y, w, h, round);
   }

   public static void settingsToggle(float x, float y, float w, float h, String label, float active, boolean hovered) {
      active = Math.clamp(active, 0.0F, 1.0F);
      if (hovered) {
         rect(x, y, w, h, 5.0F, AccentUtil.highlight(10.0));
      }

      Font font = FontRegistry.sfmedium(12);
      text(font, label, x + 6.0F, centerY(font, y, h), AccentUtil.textSecondary(255.0));
      float bx = x + w - 22.0F;
      float by = y + (h - 16.0F) * 0.5F;
      rect(bx, by, 16.0F, 16.0F, 4.5F, AccentUtil.surfaceLine(255.0));
      rect(bx + 1.0F, by + 1.0F, 14.0F, 14.0F, 4.0F, Color.interpolateColors(AccentUtil.surface2(255.0), AccentUtil.accent(255.0), active));
      rect(bx + 6.5F, by + 6.5F, 3.0F, 3.0F, 1.5F, AccentUtil.textOnAccent(255.0F * active));
   }

   public static void panelShadow(float x, float y, float w, float h, float round, float presence, float softnessScale) {
      // Shadows disabled to match the flat target-HUD style.
   }

   public static void listShadow(float x, float y, float w, float h, boolean leftSide, float[] rows, int rowCount, Wave wave, int alpha) {
      if (!(w <= 0.0F) && !(h <= 0.0F) && rowCount > 0) {
         ListShadowBatch batch = new ListShadowBatch(x, y, w, h, leftSide, rows, rowCount, wave, alpha);
         if (batching) {
            if (listShadowBatch != null) {
               listShadowBatch.close();
            }

            listShadowBatch = batch;
         } else {
            try (batch) {
               batch.build().tryDraw();
            }
         }
      }
   }

   public static void listCard(float x, float y, float w, float h, float headerH, float round, float presence) {
      presence = Math.clamp(presence, 0.0F, 1.0F);
      if (!(w <= 1.0F) && !(h <= 1.0F) && !(presence <= 0.0F)) {
         float hh = Math.clamp(headerH, 0.0F, h);
         float bodyH = h - hh;
         float r = Math.min(round, Math.min(w, h) * 0.5F);
         panelShadow(x, y, w, h, r, presence, 1.0F);
         blur(x, y, w, h, r);

         Color head = listCardHead(presence);
         Color body = listCardBody(presence);
         if (bodyH > 0.5F) {
            float br = Math.min(r, bodyH * 0.5F);
            rect(x, y + hh + 1.75F, w, bodyH - 1.75F, new Vector4d(0.0, br, br, 0.0), body);
         }

         if (hh > 0.5F) {
            float hr = Math.min(r, hh * 0.5F);
            rect(x, y, w, hh, bodyH > 0.5F ? new Vector4d(hr, 0.0, 0.0, hr) : new Vector4d(hr, hr, hr, hr), head);
         }
      }
   }

   public static Color listCardHead(float presence) {
      return AccentUtil.bg(255.0 * Math.clamp(bodyAlpha() * presence, 0.0F, 1.0F));
   }

   public static Color listCardBody(float presence) {
      return AccentUtil.bgDeep(255.0 * Math.clamp(bodyAlpha() * presence, 0.0F, 1.0F));
   }

   public static void panelFading(float x, float y, float w, float h, float round, float presence) {
      presence = Math.clamp(presence, 0.0F, 1.0F);
      if (!(w <= 0.0F) && !(h <= 0.0F) && !(presence <= 0.0F)) {
         panelFlatFading(x, y, w, h, round, presence);
      }
   }

   public static void panelFlatFading(float x, float y, float w, float h, float round, float presence) {
      panelFlatFading(x, y, w, h, round, presence, true);
   }

   public static void panelFlatFadingNoShadow(float x, float y, float w, float h, float round, float presence) {
      panelFlatFading(x, y, w, h, round, presence, false);
   }

   public static void panelFlatFading(float x, float y, float w, float h, float round, float presence, boolean withShadow) {
      presence = Math.clamp(presence, 0.0F, 1.0F);
      if (!(w <= 0.0F) && !(h <= 0.0F) && !(presence <= 0.0F)) {
         blur(x, y, w, h, round);
         rect(x, y, w, h, round, AccentUtil.bg(255.0 * bodyAlpha() * presence));
      }
   }

   public static Color panelColor() {
      return AccentUtil.surface(255.0 * bodyAlpha());
   }

   public static void panelBody(float x, float y, float w, float h, float round) {
      blur(x, y, w, h, round);
      rect(x, y, w, h, round, panelBg());
   }

   public static void text(Font font, String str, float x, float y, Color color) {
      if (batching) {
         float scale = currentScale();
         Font scaledFont = renderFont(font);
         textBatch(scaledFont).text(str, x * scale, y * scale, color);
      } else {
         new Texts(font).text(str, x, y, color).build().tryDraw().close();
      }
   }

   public static void textGradient(Font font, String str, float x, float y, Color left, Color right) {
      float scale = batching ? currentScale() : 1.0F;
      Font drawFont = batching ? FontRegistry.scaled(font, scale) : font;
      float drawX = x * scale;
      PickerTitle text = new PickerTitle(str, drawX, y * scale).withColor(left).withHorizontalGradient(drawX, drawX + drawFont.getTextWidth(str), right);
      if (batching) {
         textBatch(drawFont).text(text);
      } else {
         try (Texts batch = new Texts(drawFont)) {
            batch.text(text).build().tryDraw();
         }
      }
   }

   public static void textCentered(Font font, String str, float cx, float y, Color color) {
      if (batching) {
         float scale = currentScale();
         Font scaledFont = renderFont(font);
         if (str.indexOf(167) < 0) {
            textBatch(scaledFont).text(str, cx * scale - scaledFont.getTextWidth(str) / 2.0F, y * scale, color);
         } else {
            textBatch(scaledFont).text(new PickerTitle(str, cx * scale, y * scale).withFont(scaledFont).withColor(color).centered());
         }
      } else if (str.indexOf(167) < 0) {
         new Texts(font).text(str, cx - font.getTextWidth(str) / 2.0F, y, color).build().tryDraw().close();
      } else {
         new Texts(font).text(new PickerTitle(str, cx, y).withFont(font).withColor(color).centered()).build().tryDraw().close();
      }
   }

   public static Texts textBatch(Font font) {
      Texts batch = TEXT_BATCHES.get(font);
      if (batch == null) {
         batch = new Texts(font);
         TEXT_BATCHES.put(font, batch);
      }

      return batch;
   }

   public static Font renderFont(Font font) {
      if (!batching) {
         return font;
      }

      Font scaled = SCALED_FONTS.get(font);
      if (scaled == null) {
         scaled = FontRegistry.scaled(font, currentScale());
         if (SCALED_FONTS.size() >= 64) {
            SCALED_FONTS.clear();
         }

         SCALED_FONTS.put(font, scaled);
      }

      return scaled;
   }

   public static float textScale() {
      return batching ? currentScale() : 1.0F;
   }

   public static void text(Font font, char character, float x, float y, Color color) {
      Font actual = renderFont(font);
      float scale = textScale();
      if (batching) {
         textBatch(actual).text(character, x * scale, y * scale, color);
      } else {
         new Texts(actual).text(character, x, y, color).build().tryDraw().close();
      }
   }

   public static void tabularText(Font font, String value, float x, float y, Color color) {
      Font actual = renderFont(font);
      float scale = textScale();
      if (batching) {
         textBatch(actual).tabularText(value, x, y, scale, color);
      } else {
         new Texts(actual).tabularText(value, x, y, scale, color).build().tryDraw().close();
      }
   }

   public static float textWidth(Font font, char character) {
      return character != '\n' && character != 167 ? renderFont(font).getGlyph(character).width() / textScale() : 0.0F;
   }

   public static float textWidth(Font font, String text) {
      if (!batching) {
         return font.getTextWidth(text);
      }

      float scale = currentScale();
      return renderFont(font).getTextWidth(text) / scale;
   }

   public static float textHeight(Font font) {
      if (!batching) {
         return font.getTextHeight();
      }

      float scale = currentScale();
      return renderFont(font).getTextHeight() / scale;
   }

   public static float centerY(Font font, float rowY, float rowH) {
      return rowY + (rowH - textHeight(font)) / 2.0F;
   }

   /**
    * Vertical position that optically centres capitals in the given line. Unlike {@link #centerY(Font, float, float)}
    * it ignores the font descent, so text sits at the same distance from the top and the bottom.
    */
   public static float centerYCap(Font font, float centerY) {
      Font drawFont = renderFont(font);
      InkBound ink = drawFont.getGlyphInkBounds('H');
      return centerY - (ink.y() + ink.height() * 0.5F) / textScale();
   }

   /** Same as {@link #centerYCap(Font, float)} but uses the actual ink of the given text. */
   public static float centerYText(Font font, String text, float centerY) {
      Font drawFont = renderFont(font);
      InkBound ink = drawFont.getTextInkBounds(text);
      return centerY - (ink.y() + ink.height() * 0.5F) / textScale();
   }

   public static void gradientText(Font font, String str, float x, float y, float speed, Color... stops) {
      if (str != null && !str.isEmpty()) {
         if (stops.length == 0) {
            text(font, str, x, y, white(255.0));
         } else if (stops.length == 1) {
            text(font, str, x, y, stops[0]);
         } else {
            float phase = (float)(System.currentTimeMillis() % 1000000L) / 1000.0F * speed;
            float cx = x;
            int n = str.length();

            for (int i = 0; i < n; i++) {
               char ch = str.charAt(i);
               float t = (n > 1 ? (float)i / n : 0.0F) * 1.6F - phase;
               text(font, ch, cx, y, sampleGradient(t, stops));
               cx += textWidth(font, ch);
            }
         }
      }
   }

   public static void gradientTextCentered(Font font, String str, float cx, float y, float speed, Color... stops) {
      if (str != null && !str.isEmpty()) {
         gradientText(font, str, cx - textWidth(font, str) / 2.0F, y, speed, stops);
      }
   }

   public static float gradientWidth(Font font, String str) {
      return textWidth(font, str);
   }

   public static Color sampleGradient(float t, Color[] stops) {
      t -= (float)Math.floor(t);
      float scaled = t * stops.length;
      float segment = (float)Math.floor(scaled);
      int idx = (int)segment % stops.length;
      int nxt = (idx + 1) % stops.length;
      return Color.interpolateColors(stops[idx], stops[nxt], scaled - segment);
   }

   public static void header(float x, float y, float w, Font titleFont, String title, Font iconFont, String iconGlyph) {
      text(titleFont, title, x + 8.0F, y + 7.0F, white(255.0));
      float iw = textWidth(iconFont, iconGlyph);
      text(iconFont, iconGlyph, x + w - 8.0F - iw, y + 6.5F, accent(255.0));
   }

   public static float pillWidth(Font iconFont, String glyph, Font textFont, String str) {
      float iw = glyph.isEmpty() ? 0.0F : textWidth(iconFont, glyph);
      float gap = glyph.isEmpty() ? 0.0F : 4.0F;
      return 7.0F + iw + gap + textWidth(textFont, str) + 7.0F;
   }

   public static float pill(Font iconFont, String glyph, Font textFont, String str, float x, float y, float h) {
      float w = pillWidth(iconFont, glyph, textFont, str);
      drawPill(x, y, w, h, glyph.isEmpty() ? null : iconFont, glyph, textFont, str);
      return w;
   }

   public static void pill(Font iconFont, String glyph, Font textFont, String str, float x, float y, float w, float h) {
      drawPill(x, y, w, h, glyph.isEmpty() ? null : iconFont, glyph, textFont, str);
   }

   public static void drawPill(float x, float y, float w, float h, Font iconFont, String glyph, Font textFont, String str) {
      panel(x, y, w, h, Math.min(6.5F, h / 2.0F));
      float cx = x + 7.0F;
      if (iconFont != null) {
         text(iconFont, glyph, cx, centerY(iconFont, y, h), accent(255.0));
         cx += textWidth(iconFont, glyph) + 4.0F;
      }

      text(textFont, str, cx, centerY(textFont, y, h), white(255.0));
   }
}
