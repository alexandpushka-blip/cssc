package tech.templar.ui;
import tech.templar.render.FontGenerationUtil;
import tech.templar.render.UiTextBatch;
import tech.templar.util.ui.Bound;
import tech.templar.world.Path;

import com.ferra13671.cometrenderer.buffer.allocator.Allocator;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Matrix4fStack;
import org.lwjgl.glfw.GLFW;
import tech.templar.features.module.visuals.Interface;

public final class HudManager {
   public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final java.nio.file.Path FILE = Paths.get("Templar").resolve("hud.json");
   public static float hudScale = 1.0F;
   public static final List<Element> ELEMENTS = new ArrayList<>();
   public static final Watermark WATERMARK = new Watermark();
   public static final OnRenderElement WATERMARK_INFO = new OnRenderElement();
   public static final TargetHudElement TARGET_HUD = new TargetHudElement();
    public static final MusicBarElement MUSIC_BAR = new MusicBarElement();
    public static final DynamicIslandElement DYNAMIC_ISLAND = new DynamicIslandElement();
   public static final ClampPreservesCenterElement NOTIFICATIONS = new ClampPreservesCenterElement();
   public static final float SNAP_DIST = 8.0F;
   public static final float GUIDE_THICK = 1.0F;
   public static boolean editorOpen;
   public static float mouseX;
   public static float mouseY;
   public static boolean leftDown;
   public static boolean rightDown;
   public static boolean wasLeft;
   public static boolean wasRight;
   private static boolean viewModelClick;
   public static Element dragElement;
   public static float grabOffX;
   public static float grabOffY;
   public static final long DOUBLE_CLICK_NS = 350000000L;
   public static Element lastClickElement;
   public static long lastClickAt;
   public static long pressAt;
   public static float lastClickX;
   public static float lastClickY;
   public static float pressX;
   public static float pressY;
   public static boolean dragMoved;
   public static Element settingsElement;
   public static boolean settingsClosing;
   public static boolean alignmentEnabled = true;
   public static float guideX = Float.NaN;
   public static float guideY = Float.NaN;

   public static List<Element> getElements() {
      return ELEMENTS;
   }

   public static void render() {
      tickEditor();
      Matrix4fStack modelView = RenderSystem.getModelViewStack();
      modelView.pushMatrix();
      modelView.scale(hudScale, hudScale, 1.0F);
      int arenaDepth = FontGenerationUtil.ENABLED ? Allocator.beginPooling() : -1;

      try {
         UiTextBatch.beginFrame();

         for (Element element : ELEMENTS) {
            try {
               element.render();
            } catch (Throwable t) {
               t.printStackTrace();
            }
         }

         drawGuides();
         if (editorOpen && settingsElement != null) {
            try {
               settingsElement.renderSettings();
               if (settingsClosing && settingsElement.settingsCloseFinished()) {
                  settingsElement = null;
                  settingsClosing = false;
               }
            } catch (Throwable t) {
               t.printStackTrace();
            }
         }
      } finally {
         try {
            UiTextBatch.flushFrame();
         } finally {
            try {
               modelView.popMatrix();
            } finally {
               if (arenaDepth >= 0) {
                  Allocator.endPooling(arenaDepth);
               }
            }
         }
      }
   }

   public static void setHudScale(float value) {
      hudScale = Math.max(0.5F, Math.min(2.0F, value));
   }

   public static float getHudScale() {
      return hudScale;
   }

   public static void setAlignmentEnabled(boolean enabled) {
      alignmentEnabled = enabled;
      if (!enabled) {
         clearGuides();
      }
   }

   public static boolean isAlignmentEnabled() {
      return alignmentEnabled;
   }

   public static void suppressViewModelClick() {
      viewModelClick = true;
      endDrag(false);
      lastClickElement = null;
   }

   public static void tickEditor() {
      Minecraft mc = Minecraft.getInstance();
      editorOpen = mc.gui.screen() instanceof ChatScreen && mc.getWindow() != null;
      if (!editorOpen) {
         endDrag(false);
         lastClickElement = null;
         wasRight = false;
         wasLeft = false;
         rightDown = false;
         leftDown = false;
         viewModelClick = false;
         settingsElement = null;
         settingsClosing = false;
         clearGuides();
      } else {
          // GLFW reports window coordinates; the HUD projection uses framebuffer pixels.
          mouseX = (float)(mc.mouseHandler.xpos() * mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getScreenWidth()));
          mouseY = (float)(mc.mouseHandler.ypos() * mc.getWindow().getHeight() / Math.max(1, mc.getWindow().getScreenHeight()));
         long win = mc.getWindow().handle();
         leftDown = GLFW.glfwGetMouseButton(win, 0) == 1;
         rightDown = GLFW.glfwGetMouseButton(win, 1) == 1;
         boolean leftPress = leftDown && !wasLeft;
         boolean leftRelease = !leftDown && wasLeft;
         boolean rightPress = rightDown && !wasRight;
         if (rightPress) {
            onRightPress();
         }

         if (leftPress && !viewModelClick) {
            onLeftPress();
         }

         if (leftDown && !viewModelClick && dragElement != null) {
            onDragMove();
         }

         if (leftDown && !viewModelClick && settingsElement != null && !settingsClosing) {
            settingsElement.settingsDrag(mouseX, mouseY);
         }

         if (leftRelease) {
            endDrag(true);
         }

         if (!leftDown) {
            viewModelClick = false;
         }

         wasLeft = leftDown;
         wasRight = rightDown;
      }
   }

   public static void onRightPress() {
      lastClickElement = null;
      if (settingsElement == null || settingsClosing || !settingsElement.isSettingsHovered(mouseX, mouseY)) {
         Element hit = pickTop(mouseX, mouseY);
         if (hit != null && hit.hasSettings()) {
            if (settingsElement == hit) {
               if (settingsClosing) {
                  settingsClosing = false;
                  hit.settingsOpened();
               } else {
                  beginSettingsClose();
               }
            } else {
               settingsElement = hit;
               settingsClosing = false;
               hit.settingsOpened();
            }
         } else {
            if (settingsElement != null && !settingsElement.isSettingsHovered(mouseX, mouseY)) {
               beginSettingsClose();
            }
         }
      }
   }

   public static void onLeftPress() {
      if (settingsElement != null && !settingsClosing) {
         if (settingsElement.isSettingsHovered(mouseX, mouseY)) {
            settingsElement.settingsClick(mouseX, mouseY);
            return;
         }

         if (!settingsElement.isHovered(mouseX, mouseY)) {
            beginSettingsClose();
         }
      }

      if (dragElement == null) {
         Element hit = pickTop(mouseX, mouseY);
         if (hit == null) {
            lastClickElement = null;
         } else {
            long now = System.nanoTime();
            float dx = mouseX - lastClickX;
            float dy = mouseY - lastClickY;
            if (hit == lastClickElement && now - lastClickAt <= 350000000L && dx * dx + dy * dy <= 36.0F && hit.doubleClick(mouseX, mouseY)) {
               lastClickElement = null;
               save();
            } else {
               lastClickElement = null;
               if (!hit.contentClick(mouseX, mouseY) && hit.draggable()) {
                  if (settingsElement == null || settingsClosing || !settingsElement.isSettingsHovered(mouseX, mouseY)) {
                     dragElement = hit;
                     pressAt = now;
                     pressX = mouseX;
                     pressY = mouseY;
                     dragMoved = false;
                     grabOffX = mouseX - hit.rawX();
                     grabOffY = mouseY - hit.rawY();
                     hit.beginDrag();
                     beginSettingsClose();
                     clearGuides();
                  }
               }
            }
         }
      }
   }

   public static void onDragMove() {
      if (dragElement != null) {
         float dx = mouseX - pressX;
         float dy = mouseY - pressY;
         if (dx * dx + dy * dy > 36.0F) {
            dragMoved = true;
         }

         float nx = mouseX - grabOffX;
         float ny = mouseY - grabOffY;
         if (alignmentEnabled) {
            float[] snapped = snap(dragElement, nx, ny);
            nx = snapped[0];
            ny = snapped[1];
         } else {
            clearGuides();
         }

         float[] clamped = clampRaw(dragElement, nx, ny);
         dragElement.setRawPosition(clamped[0], clamped[1], true);
      }
   }

   public static void endDrag(boolean save) {
      if (dragElement == null) {
         clearGuides();
      } else {
         long now = System.nanoTime();
         if (save && !dragMoved && now - pressAt <= 350000000L) {
            lastClickElement = dragElement;
            lastClickAt = now;
            lastClickX = mouseX;
            lastClickY = mouseY;
         } else {
            lastClickElement = null;
         }

         dragElement.endDrag();
         dragElement = null;
         clearGuides();
         if (save) {
            save();
         }
      }
   }

   public static Element pickTop(float mx, float my) {
      for (int i = ELEMENTS.size() - 1; i >= 0; i--) {
         Element e = ELEMENTS.get(i);
         if (e.enabledInHud() && !(e.getWidth() < 2.0F) && !(e.getHeight() < 2.0F) && e.isHovered(mx, my)) {
            return e;
         }
      }

      return null;
   }

   /** Dispatch an in-game click to the visible music controls without opening the HUD editor. */
   public static boolean clickMusicBar(double mouseX, double mouseY) {
      if (!MUSIC_BAR.enabledInHud() || pickTop((float)mouseX, (float)mouseY) != MUSIC_BAR) {
         return false;
      }
      MUSIC_BAR.contentClick(mouseX, mouseY);
      return true;
   }

   public static float[] snap(Element moving, float px, float py) {
       Minecraft mc = Minecraft.getInstance();
       List<Bound> targets = new ArrayList<>();
       for (Element t : ELEMENTS) {
          if (t != moving && t.enabledInHud() && !isAttachedWatermarkPair(moving, t)) {
             float tw = t.getWidth();
             float th = t.getHeight();
             if (!(tw < 2.0F) && !(th < 2.0F)) {
                targets.add(new Bound(t.rawX(), t.rawY(), tw, th));
             }
          }
       }
       HudAlignment.Result result = HudAlignment.snap(new Bound(px, py, moving.getWidth(), moving.getHeight()),
          mc.getWindow().getWidth(), mc.getWindow().getHeight(), targets);
       guideX = result.guideX();
       guideY = result.guideY();
       return new float[]{result.x(), result.y()};
   }

   public static void onElementSizeChanged(Element element) {
       if (dragElement == element) {
          onDragMove();
       }
   }

   public static boolean isAttachedWatermarkPair(Element first, Element second) {
      return !WATERMARK_INFO.isAttachedToWatermark() ? false : first == WATERMARK && second == WATERMARK_INFO || first == WATERMARK_INFO && second == WATERMARK;
   }

   public static float[] clampRaw(Element e, float px, float py) {
      Minecraft mc = Minecraft.getInstance();
       float sw = mc.getWindow().getWidth();
       float sh = mc.getWindow().getHeight();
      if (!(sw < 100.0F) && !(sh < 100.0F)) {
         float w = Math.max(1.0F, e.getWidth());
         float h = Math.max(1.0F, e.getHeight());
         if (e.clampPreservesCenterPublic()) {
            float cx = Math.max(w * 0.5F, Math.min(px + e.getWidth() * 0.5F, sw - w * 0.5F));
            float cy = Math.max(h * 0.5F, Math.min(py + e.getHeight() * 0.5F, sh - h * 0.5F));
            return new float[]{cx - e.getWidth() * 0.5F, cy - e.getHeight() * 0.5F};
         } else {
            return new float[]{Math.max(0.0F, Math.min(px, sw - w)), Math.max(0.0F, Math.min(py, sh - h))};
         }
      } else {
         return new float[]{px, py};
      }
   }

   public static void drawGuides() {
      if (editorOpen && alignmentEnabled && dragElement != null) {
         Minecraft mc = Minecraft.getInstance();
          float sw = mc.getWindow().getWidth() / hudScale;
          float sh = mc.getWindow().getHeight() / hudScale;
          float thick = GUIDE_THICK / hudScale;
          float markerSize = 7.0F / hudScale;
          if (Float.isFinite(guideX)) {
             float centerX = guideX / hudScale;
             float x = Math.clamp(centerX - thick / 2.0F, 0.0F, sw - thick);
             UiTextBatch.rect(x, 0.0F, thick, sh, 0.0F, UiTextBatch.accent(200.0));
             float cy = (float)((dragElement.rawY() + dragElement.getHeight() / 2.0) / hudScale);
             UiTextBatch.rect(centerX - markerSize / 2.0F, cy - markerSize / 2.0F, markerSize, markerSize, 2.0F / hudScale, UiTextBatch.accent(255.0));
          }

          if (Float.isFinite(guideY)) {
             float centerY = guideY / hudScale;
             float y = Math.clamp(centerY - thick / 2.0F, 0.0F, sh - thick);
             UiTextBatch.rect(0.0F, y, sw, thick, 0.0F, UiTextBatch.accent(200.0));
             float cx = (float)((dragElement.rawX() + dragElement.getWidth() / 2.0) / hudScale);
             UiTextBatch.rect(cx - markerSize / 2.0F, centerY - markerSize / 2.0F, markerSize, markerSize, 2.0F / hudScale, UiTextBatch.accent(255.0));
         }
      }
   }

   public static void clearGuides() {
      guideX = Float.NaN;
      guideY = Float.NaN;
   }

   public static void beginSettingsClose() {
      if (settingsElement != null && !settingsClosing) {
         settingsClosing = true;
         settingsElement.settingsClosing();
      }
   }

   public static boolean isSettingsPanelHovered(double mx, double my) {
      return settingsElement != null && !settingsClosing && settingsElement.isSettingsHovered(mx, my);
   }

   public static void closeSettings(Element element) {
      if (settingsElement == element) {
         beginSettingsClose();
      }
   }

   public static Watermark watermark() {
      return WATERMARK;
   }

   public static float bossBarShift(int guiWidth, int guiHeight, Collection<LerpingBossEvent> events) {
      if (!events.isEmpty() && !Interface.clickGuiVisible()) {
         Minecraft mc = Minecraft.getInstance();
         float halfWidth = 91.0F;
         float barY = 12.0F;
         float bottom = 17.0F;

         for (LerpingBossEvent event : events) {
            halfWidth = Math.max(halfWidth, mc.font.width(event.getName()) / 2.0F);
            bottom = barY + 5.0F;
            barY += 19.0F;
            if (barY >= guiHeight / 3.0F) {
               break;
            }
         }

          float pixelToGuiX = (float)guiWidth / mc.getWindow().getWidth();
          float pixelToGuiY = (float)guiHeight / mc.getWindow().getHeight();
         List<Bound> bounds = new ArrayList<>();

         for (Element element : ELEMENTS) {
            if (element.enabledInHud() && !(element.getWidth() < 2.0F) && !(element.getHeight() < 2.0F)) {
               bounds.add(
                  new Bound(
                     element.getX() * hudScale * pixelToGuiX,
                     element.getY() * hudScale * pixelToGuiY,
                     element.getWidth() * pixelToGuiX,
                     element.getHeight() * pixelToGuiY
                  )
               );
            }
         }

         return PanelStacking.shift(guiWidth / 2.0F - halfWidth, guiWidth / 2.0F + halfWidth, 3.0F, bottom, bounds);
      } else {
         return 0.0F;
      }
   }

   public static boolean isEditorOpen() {
      return editorOpen;
   }

   public static float getMouseX() {
      return mouseX;
   }

   public static float getMouseY() {
      return mouseY;
   }

   public static boolean isLeftMouseDown() {
      return leftDown;
   }

   public static boolean hasDragOwner() {
      return dragElement != null;
   }

   public static boolean isDragging(Element element) {
      return dragElement == element;
   }

   /** @deprecated */
   public static void setDragOwner(Element element) {
      if (element == null) {
         endDrag(false);
      }
   }

   public static JsonObject saveState() {
      JsonObject root = new JsonObject();
      for (Element element : ELEMENTS) {
         root.add(element.getId(), element.saveState());
      }
      return root;
   }

   public static void loadState(JsonObject root) {
      if (root == null) {
         return;
      }
      for (Element element : ELEMENTS) {
         if (root.has(element.getId()) && root.get(element.getId()).isJsonObject()) {
            element.loadState(root.getAsJsonObject(element.getId()));
         }
      }
   }

   public static void save() {
      try {
         Files.createDirectories(FILE.getParent());
         Files.writeString(FILE, GSON.toJson(saveState()), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   public static void load() {
      try {
         if (Files.exists(FILE)) {
            loadState(JsonParser.parseString(Files.readString(FILE)).getAsJsonObject());
         }
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   static {
      ELEMENTS.add(WATERMARK);
      ELEMENTS.add(WATERMARK_INFO);
      ELEMENTS.add(TARGET_HUD);
       ELEMENTS.add(MUSIC_BAR);
       ELEMENTS.add(DYNAMIC_ISLAND);
      ELEMENTS.add(NOTIFICATIONS);
      load();
   }
}
