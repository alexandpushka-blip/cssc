package tech.templar.ui;

import tech.templar.util.text.ClientText;

import tech.templar.Templar;
import tech.templar.features.module.cosmetics.CosmeticsMenu;
import tech.templar.features.module.visuals.Interface;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Multipoints;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.base.setting.Value;
import tech.templar.render.CustomColor;
import tech.templar.render.BlurAware;
import tech.templar.render.BlurBatch;
import tech.templar.render.BrandLogo;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.HudIcons;
import tech.templar.render.SearchGlyph;
import tech.templar.render.TextureIdResolver;
import tech.templar.render.UiTextBatch;
import tech.templar.render.UiProfiler;
import tech.templar.render.core.Color;
import tech.templar.util.combat.Arrow;
import tech.templar.util.io.OpenLoader;
import tech.templar.util.player.SwapKey;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.render.UiAnimation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * ClickGUI в виде сетки окон: каждый модуль — отдельная карточка с шапкой,
 * описанием и настройками (чекбоксы, слайдеры, выпадающие списки).
 */
public final class TemplarMenuLayout implements BlurAware {
   private static final float WINDOW_W = 760.0F;
   private static final float WINDOW_H = 450.0F;
   private static final float SIDEBAR_W = 148.0F;
   private static final float NAV_ROW_H = 28.0F;
   private static final float NAV_GAP = 4.0F;
   private static final float CONTENT_PAD = 12.0F;
   private static final float COL_GAP = 8.0F;
   private static final float SCROLL_RESERVE = 8.0F;
   private static final float RADIUS = 14.0F;
   private static final float CARD_RADIUS = 10.0F;
   private static final float CARD_PAD = 9.0F;
   private static final float CARD_HEADER_H = 30.0F;
   private static final float SETTINGS_TOP = 6.0F;
   private static final float SETTINGS_BOTTOM = 7.0F;
   private static final float TOGGLE_ROW_H = 20.0F;
   private static final float SLIDER_ROW_H = 30.0F;
   private static final float SELECT_LABEL_H = 16.0F;
   private static final float SELECT_BOX_H = 20.0F;
   private static final float SELECT_GAP = 6.0F;
   private static final float OPTION_H = 18.0F;
   private static final float OPTION_PAD = 3.0F;
   private static final float LIST_GAP = 4.0F;
   private static final float SWITCH_W = 24.0F;
   private static final float SWITCH_H = 12.0F;
   private static final float CHECK_SIZE = 11.0F;
   private static final long APPEAR_MS = 180L;
   private static final long APPEAR_STAGGER_MS = 8L;
   private static final int APPEAR_STAGGER_MAX = 8;
   private static final String GLYPH_CHECK = "\ue5ca";
   private static final String GLYPH_EXPAND = "\ue5cf";
   private static final String GLYPH_COLLAPSE = "\ue5ce";

   private static final List<Category> CATEGORIES = List.of(
      Category.Combat, Category.Movement, Category.Visuals, Category.Player, Category.Misc, Category.Themes, Category.Cosmetics
   );

   private enum Kind {
      CATEGORY,
      MODULE_TOGGLE,
      MODULE_EXPAND,
      SEARCH,
      GLOW,
      SELECT,
      OPTION,
      MULTIPOINTS,
      SLIDER,
      ACTION,
      SWAP_KEY,
      CUSTOM_COLOR,
      ARROW_CLEAR,
      ARROW_ADD,
      ARROW_ITEM,
      ARROW_REMOVE
   }

   private final ClickGui gui;
   private final CosmeticsPanel cosmeticsPanel;
   private final Map<Category, Animation> categoryHover = new EnumMap<>(Category.class);
   private final Map<Object, Animation> hoverAnims = new IdentityHashMap<>();
   private final Map<Object, Animation> stateAnims = new IdentityHashMap<>();
   private final Map<Module, Animation> expansions = new IdentityHashMap<>();
   private final Map<Setting<?>, Animation> selectAnims = new IdentityHashMap<>();
   private final Map<Size, float[]> sliderShown = new IdentityHashMap<>();
   private final Map<Module, List<Setting<?>>> displayedSettings = new IdentityHashMap<>();
   private final Set<Module> openModules = Collections.newSetFromMap(new IdentityHashMap<>());
   private final Set<Setting<?>> openSelects = Collections.newSetFromMap(new IdentityHashMap<>());
   private final List<Hit> hits = new ArrayList<>();
   private final List<List<Module>> moduleColumns = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
   private final Map<Module, Float> frameCardHeights = new IdentityHashMap<>();
   private final Map<Module, Integer> frameModuleIndices = new IdentityHashMap<>();
   private final float[] frameColumnHeights = new float[3];
   private final StringBuilder search = new StringBuilder();
   private final Animation navIndicator = UiAnimation.create(220L);
   private final Animation searchFocus = UiAnimation.create(150L);
   private final Animation contentPresence = UiAnimation.create(120L);
   private final Animation windowWidth = UiAnimation.create(220L);
   private Category pendingCategory;
   private float contentAlpha = 1.0F;
   private final ClickGuiScroll viewportScroll = new ClickGuiScroll();
   public Category category = Category.Combat;
   private boolean searchFocused;
   private Size draggingSlider;
   private final Map<Multipoints, MultipointEditor> multipointEditors = new IdentityHashMap<>();
   private MultipointEditor draggingPoints;
   private float sliderTrackX;
   private float sliderTrackW;
   private Rect windowRect = new Rect(0.0F, 0.0F, 0.0F, 0.0F);
   private Rect contentRect = new Rect(0.0F, 0.0F, 0.0F, 0.0F);
   private float scroll;
   private float scrollTarget;
   private float scrollRange;
   private long appearStart = System.nanoTime();
   private long lastFrame = System.nanoTime();
   private float frameDelta;
   private boolean wasOpening;
   private boolean navInitialized;
   private Fonts fonts;
   private float scale = 1.0F;
   private List<Module> moduleSource;
   private List<Module> cachedModules = List.of();
   private final Map<Module, Boolean> cachedHiddenStates = new IdentityHashMap<>();
   private String cachedQuery;
   private Category cachedCategory;
   private int cachedModuleCount = -1;

   public TemplarMenuLayout(ClickGui gui) {
      this.gui = gui;
      this.cosmeticsPanel = new CosmeticsPanel(gui);
      this.contentPresence.setValue(1);
      this.windowWidth.setValue(WINDOW_W);

      // Карточки модулей открыты сразу: настройки видны без клика по шестерёнке.
      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         if (ClickGui.hasVisibleSettings(module)) {
            this.openModules.add(module);
         }
      }
   }

   private record Rect(float x, float y, float w, float h) {
      boolean has(double px, double py) {
         return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
      }
   }

   private record CardEdges(float left, float right) {
      float width() { return this.right - this.left; }
   }

   private CardEdges cardEdges(float x, float width) {
      float padding = this.s(CARD_PAD);
      return new CardEdges(x + padding, x + width - padding);
   }

   /** Frosts a rounded region; an optional viewport keeps scrolled cards from blurring outside their window. */
   private void blurRegion(float x, float y, float w, float h, float radius, Rect clip) {
      if (!UiTextBatch.isBackgroundBlurEnabled()) {
         return;
      }
      float x1 = x;
      float y1 = y;
      float x2 = x + w;
      float y2 = y + h;
      if (clip != null) {
         x1 = Math.max(x1, clip.x());
         y1 = Math.max(y1, clip.y());
         x2 = Math.min(x2, clip.x() + clip.w());
         y2 = Math.min(y2, clip.y() + clip.h());
      }
      if (x2 - x1 > 1.0F && y2 - y1 > 1.0F) {
         new BlurBatch(BlurAware.hudBlurProvider()).rectSized(x1, y1, x2 - x1, y2 - y1, radius).build().tryDraw().close();
      }
   }

   /** Surfaces stay mostly clear on the blur theme so the frosted backdrop is actually visible. */
   private float glassAlpha() {
      return UiTextBatch.isBackgroundBlurEnabled() ? Math.min(UiTextBatch.bodyAlpha(), 0.32F) : 1.0F;
   }

   private record Fonts(Font title, Font nav, Font name, Font desc, Font label, Font value, Font small) {
   }

   private static final class Hit {
      final Kind kind;
      Rect rect;
      Category category;
      Module module;
      Setting<?> setting;
      Glow glow;
      Size size;
      ColorMode mode;
      SwapKey swapKey;
      CustomColor customColor;
      Arrow arrow;
      ItemStack stack;
      String option;

      Hit(Kind kind, Rect rect) {
         this.kind = kind;
         this.rect = rect;
      }

      static Hit category(Category category, Rect rect) {
         Hit hit = new Hit(Kind.CATEGORY, rect);
         hit.category = category;
         return hit;
      }

      static Hit module(Kind kind, Module module, Rect rect) {
         Hit hit = new Hit(kind, rect);
         hit.module = module;
         return hit;
      }

      static Hit glow(Glow glow, Rect rect) {
         Hit hit = new Hit(Kind.GLOW, rect);
         hit.glow = glow;
         return hit;
      }

      static Hit slider(Size size, Rect rect) {
         Hit hit = new Hit(Kind.SLIDER, rect);
         hit.size = size;
         return hit;
      }

      static Hit select(Setting<?> setting, Rect rect) {
         Hit hit = new Hit(Kind.SELECT, rect);
         hit.setting = setting;
         return hit;
      }

      static Hit option(ColorMode mode, String option, Rect rect) {
         Hit hit = new Hit(Kind.OPTION, rect);
         hit.mode = mode;
         hit.option = option;
         return hit;
      }

      static Hit swapKey(SwapKey setting, Rect rect) {
         Hit hit = new Hit(Kind.SWAP_KEY, rect);
         hit.swapKey = setting;
         return hit;
      }

      static Hit customColor(CustomColor setting, Rect rect) {
         Hit hit = new Hit(Kind.CUSTOM_COLOR, rect);
         hit.customColor = setting;
         return hit;
      }

      static Hit arrow(Kind kind, Arrow setting, ItemStack stack, Rect rect) {
         Hit hit = new Hit(kind, rect);
         hit.arrow = setting;
         hit.stack = stack;
         return hit;
      }
   }

   private Animation categoryHoverAnim(Category value) {
      return this.categoryHover.computeIfAbsent(value, ignored -> UiAnimation.create(150L));
   }

   private float hover(Object key, boolean hovered) {
      Animation animation = this.hoverAnims.computeIfAbsent(key, ignored -> UiAnimation.create(150L));
      return UiAnimation.animate(animation, hovered);
   }

   private float state(Object key, boolean selected) {
      Animation animation = this.stateAnims.computeIfAbsent(key, ignored -> {
         Animation created = UiAnimation.create(180L);
         created.setValue(selected ? 1 : 0);
         return created;
      });
      return UiAnimation.animate(animation, selected);
   }

   private Animation expandAnim(Module module) {
      Animation animation = this.expansions.get(module);
      if (animation == null) {
         animation = UiAnimation.create(220L);
         animation.setValue(this.openModules.contains(module) ? 1.0 : 0.0);
         this.expansions.put(module, animation);
      }

      animation.update();
      return animation;
   }

   private Animation selectAnim(Setting<?> setting) {
      Animation animation = this.selectAnims.computeIfAbsent(setting, ignored -> UiAnimation.create(180L));
      UiAnimation.animate(animation, this.openSelects.contains(setting));
      return animation;
   }

   private float s(float value) {
      return value * this.scale;
   }

   private Font bold(float size, int min) {
      return FontRegistry.sfbold(Math.max(min, Math.round(size * this.scale)));
   }

   private Font medium(float size, int min) {
      return FontRegistry.sfmedium(Math.max(min, Math.round(size * this.scale)));
   }

   private void restartAppear() {
      this.appearStart = System.nanoTime();
      this.cosmeticsPanel.reveal();
   }

   public void selectCategory(Category category) {
      this.pendingCategory = null;
      this.contentPresence.setValue(1);
      boolean changed = this.category != category || !this.search.isEmpty();
      if (this.category != category) {
         this.cosmeticsPanel.deactivate();
         if (this.category == Category.Cosmetics) {
            this.disableCosmeticsMenu();
         }
      }
      this.category = category;
      this.gui.currCategory = category;
      this.gui.categoryToChange = category;
      this.search.setLength(0);
      this.searchFocused = false;
      if (changed) {
         this.cancelDragging();
         this.scroll = 0.0F;
         this.scrollTarget = 0.0F;
         this.openSelects.clear();
         this.restartAppear();
      }
   }

   private void disableCosmeticsMenu() {
      CosmeticsMenu menu = Templar.getInstance().getModuleManager().find(CosmeticsMenu.class);
      if (menu != null && menu.isEnabled()) {
         menu.setEnabled(false);
      }
   }

   private void requestCategory(Category next) {
      if (next == this.category || this.gui.animation.getValue() < 0.05) {
         this.selectCategory(next);
         return;
      }
      this.pendingCategory = next;
      UiAnimation.animate(this.contentPresence, false);
      this.cancelDragging();
      this.searchFocused = false;
   }

   private void updateCategoryTransition() {
      this.contentPresence.update();
      if (this.pendingCategory != null && this.contentPresence.isFinished()) {
         Category next = this.pendingCategory;
         this.selectCategory(next);
         this.contentPresence.setValue(0);
         this.contentPresence.animate(1);
      }
   }

   public void closed() {
      this.pendingCategory = null;
      this.contentPresence.setValue(1);
      this.cancelDragging();
      this.searchFocused = false;
      this.cosmeticsPanel.deactivate();
      this.disableCosmeticsMenu();
   }

   public boolean isTextInputFocused() {
      return this.searchFocused || this.category == Category.Cosmetics && this.cosmeticsPanel.isSearchFocused();
   }

   private void updateGeometry(float alpha) {
      int sw = this.gui.guiScreenWidth();
      int sh = this.gui.guiScreenHeight();
        float logicalWidth = UiAnimation.animate(this.windowWidth, this.category == Category.Cosmetics ? 900.0F : WINDOW_W);
       float fit = Math.min((sw - 48.0F) / logicalWidth, (sh - 48.0F) / WINDOW_H);
       float baseScale = Math.min(Math.clamp(Math.min(sw / 1000.0F, sh / 620.0F), 0.80F, 1.35F), fit);
        float openScale = 0.965F + 0.035F * Math.clamp(alpha, 0.0F, 1.0F);
       this.scale = baseScale * openScale;
       float width = this.s(logicalWidth);
      float height = this.s(WINDOW_H);
      float x = (sw - width) * 0.5F;
      float y = (sh - height) * 0.5F + (1.0F - alpha) * this.s(18.0F);
      this.windowRect = new Rect(x, y, width, height);
       this.contentRect = new Rect(x + this.s(SIDEBAR_W + CONTENT_PAD) + 1.0F, y + this.s(RADIUS),
          width - this.s(SIDEBAR_W + CONTENT_PAD * 2.0F) - 1.0F, height - this.s(RADIUS * 2.0F));
   }

   public void extractPreview(GuiGraphicsExtractor graphics, float partialTick) {
      this.updateCategoryTransition();
      if (this.category != Category.Cosmetics || this.gui.bindWindowAnimation.getValue() > 0.001 || this.gui.swapWindowOpen) {
         return;
      }
      this.updateGeometry((float)this.gui.animation.getValue());
      this.cosmeticsPanel.setBounds(this.contentRect.x(), this.contentRect.y(), this.contentRect.w(), this.contentRect.h(), this.scale);
      this.cosmeticsPanel.setPresence((float)this.contentPresence.getValue());
      this.cosmeticsPanel.extractPreview(graphics, partialTick);
   }

   public void render() {
      try (var profile = UiProfiler.sample(UiProfiler.Stage.GUI)) {
         this.renderProfiled();
      }
   }

   private void renderProfiled() {
      Interface hud = Templar.getInstance().getModuleManager().find(Interface.class);
      if (hud != null) {
         hud.syncHudSettings();
      }

      UiTextBatch.beginBatchFrame(1.0F);

      try {
      float alpha = (float)this.gui.animation.getValue();
      this.updateCategoryTransition();
      this.contentAlpha = alpha * (float)this.contentPresence.getValue();
      int sw = this.gui.guiScreenWidth();
      int sh = this.gui.guiScreenHeight();
       double mx = mc.mouseHandler.xpos();
       double my = mc.mouseHandler.ypos();
       this.hits.clear();
       this.displayedSettings.clear();

      long nanos = System.nanoTime();
       float dt = Math.clamp((nanos - this.lastFrame) / 1.0E9F, 0.0F, 0.1F);
       this.lastFrame = nanos;
       this.frameDelta = dt;

      // Каждое открытие меню заново проигрывает появление карточек.
      boolean opening = this.gui.animation.getTarget() == 1.0;
      if (opening && !this.wasOpening) {
         this.restartAppear();
      }

      this.wasOpening = opening;

      this.gui.swapWindowAnimation.animate(this.gui.swapWindowOpen);
      this.gui.swapWindowAnimation.update();
      this.gui.bindWindowAnimation.update();

      this.updateGeometry(alpha);
      this.fonts = new Fonts(
         this.bold(17.0F, 12),
         this.bold(11.5F, 10),
         this.bold(12.0F, 10),
         this.medium(9.5F, 8),
         this.bold(10.5F, 9),
         this.medium(10.0F, 8),
         this.medium(9.0F, 8)
      );

      float winW = this.windowRect.w();
      float winH = this.windowRect.h();
      float winX = this.windowRect.x();
      float winY = this.windowRect.y();

       this.scroll = UiAnimation.approach(this.scroll, this.scrollTarget, dt, 145.0F);
      if (Math.abs(this.scrollTarget - this.scroll) < 0.05F) {
         this.scroll = this.scrollTarget;
      }

      Color.globalAlpha(alpha);
       UiTextBatch.rect(0.0F, 0.0F, sw, sh, 0.0F, AccentUtil.backdrop(80.0F * alpha));

       if (UiTextBatch.isBackgroundBlurEnabled() && (this.gui.animation.getTarget() != 0.0 || !(alpha < 0.4F))) {
          new BlurBatch(BlurAware.hudBlurProvider()).rectSized(winX, winY, winW, winH, this.s(RADIUS)).build().tryDraw().close();
      }

       UiTextBatch.rect(winX, winY, winW, winH, this.s(RADIUS), UiTextBatch.panelBg());
      UiTextBatch.stroke(winX, winY, winW, winH, this.s(RADIUS), 1.0F, AccentUtil.highlight(18));

      float sideW = this.s(SIDEBAR_W);
      UiTextBatch.rect(winX + sideW, winY + 1.0F, 0.8F, winH - 2.0F, 0.0F, AccentUtil.highlight(14));

      try (var profile = UiProfiler.sample(UiProfiler.Stage.SIDEBAR)) {
         this.drawSidebar(winX, winY, sideW, winH, mx, my, alpha);
      }
       Color.globalAlpha(this.contentAlpha);
       this.drawMain(winX + sideW + 1.0F, winY, winW - sideW - 1.0F, winH, mx, my, this.contentAlpha, dt);
       Color.globalAlpha(alpha);

      if (this.gui.swapWindowAnimation.getValue() > 0.001) {
         this.gui.renderSwapWindow(sw, sh);
      }

       if (this.gui.bindWindowAnimation.getValue() > 0.001) {
          this.gui.componentBindWindows.renderBindWindow(sw, sh);
       }
       if (this.gui.pickerSetting != null) {
          this.gui.renderColorPicker(sw, sh);
       }

       } finally {
          Color.globalAlpha(1.0F);
          try {
             UiTextBatch.endBatchFrame();
          } finally {
             this.gui.clip.reset();
          }
      }

      this.gui.applyCursor();
   }

   // ---- sidebar -----------------------------------------------------------

   private void drawSidebar(float x, float y, float w, float h, double mx, double my, float alpha) {
      float logoH = this.s(32.0F);
      float logoW = BrandLogo.width(logoH);
      BrandLogo.draw(x + w * 0.5F - logoW * 0.5F, y + this.s(36.0F) - logoH * 0.5F, logoH, AccentUtil.accent(255.0));

      Font navFont = this.fonts.nav();
      float navTop = y + this.s(110.0F);
      float rowH = this.s(NAV_ROW_H);
      float step = rowH + this.s(NAV_GAP);
      float padX = this.s(10.0F);

        Category highlighted = this.pendingCategory == null ? this.category : this.pendingCategory;
        float selectedY = navTop + Math.max(0, CATEGORIES.indexOf(highlighted)) * step;
      if (!this.navInitialized) {
         this.navIndicator.setValue(selectedY);
         this.navInitialized = true;
      }

      this.navIndicator.animate((double)selectedY);
      this.navIndicator.update();
      if (this.search.isEmpty() || this.category == Category.Cosmetics || this.category == Category.Themes) {
         UiTextBatch.rect(x + padX, (float)this.navIndicator.getValue(), w - padX * 2.0F, rowH, this.s(7.0F), AccentUtil.accentSurface(200.0));
      }

      for (int i = 0; i < CATEGORIES.size(); i++) {
         Category value = CATEGORIES.get(i);
          float rowY = navTop + i * step;
         Rect row = new Rect(x + padX, rowY, w - padX * 2.0F, rowH);
         boolean hovered = row.has(mx, my);
          boolean selected = value == highlighted && (this.search.isEmpty() || value == Category.Cosmetics || value == Category.Themes);

         Animation hoverAnim = this.categoryHoverAnim(value);
         hoverAnim.animate(hovered && !selected);
         hoverAnim.update();
         float hv = (float)hoverAnim.getValue();
         if (hovered) {
            this.gui.wantCursor(221188, 1);
         }

         if (hv > 0.01F) {
            UiTextBatch.rect(row.x(), row.y(), row.w(), row.h(), this.s(7.0F), AccentUtil.highlight(9.0F * hv));
         }

         float av = 1.0F - Math.clamp(Math.abs((float)this.navIndicator.getValue() - row.y()) / step, 0.0F, 1.0F);
         if (!this.search.isEmpty() && this.category != Category.Cosmetics && this.category != Category.Themes) {
            av = 0.0F;
         }

       float rowMidY = row.y() + row.h() * 0.5F;
         float shift = this.s(2.0F) * Math.max(av, hv);
          Color iconColor = Color.interpolateColors(AccentUtil.textMuted(255.0), AccentUtil.accentIcon(255.0), av);
          Color labelColor = Color.interpolateColors(
             Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.textPrimary(255.0), hv),
             AccentUtil.accentText(255.0), av);
         HudIcons.category(value).draw(Math.max(11, Math.round(this.s(13.0F))), row.x() + this.s(16.0F) + shift, rowMidY, iconColor);
         UiTextBatch.text(navFont, categoryLabel(value), row.x() + this.s(30.0F) + shift, UiTextBatch.centerYCap(navFont, rowMidY), labelColor);

         this.hits.add(Hit.category(value, row));
      }

      float searchY = y + this.s(68.0F);
      this.drawSearch(new Rect(x + padX, searchY, w - padX * 2.0F, rowH), mx, my);

      // Профиль игрока внизу боковой панели.
      float footH = this.s(34.0F);
      Rect foot = new Rect(x + padX, y + h - padX - footH, w - padX * 2.0F, footH);
      UiTextBatch.rect(foot.x(), foot.y(), foot.w(), foot.h(), this.s(8.0F), AccentUtil.highlight(8));
      float headSize = this.s(20.0F);
      float headX = foot.x() + this.s(7.0F);
      float footMid = foot.y() + footH * 0.5F;
      this.drawLocalPlayerHead(headX, footMid - headSize * 0.5F, headSize, alpha);
      String user = mc.getUser() != null && !mc.getUser().getName().isBlank() ? mc.getUser().getName() : "Player";
      float textX = headX + headSize + this.s(7.0F);
      float textW = foot.x() + foot.w() - this.s(7.0F) - textX;
      Font nameFont = this.fonts.label();
       UiTextBatch.text(nameFont, this.fit(nameFont, user, textW), textX,
          UiTextBatch.centerYCap(nameFont, footMid), AccentUtil.textPrimary(255.0));
   }

   // ---- main area ---------------------------------------------------------

   private void drawMain(float x, float y, float w, float h, double mx, double my, float alpha, float dt) {
      boolean cosmetics = this.category == Category.Cosmetics;
      boolean themes = this.category == Category.Themes;
      boolean searching = !cosmetics && !themes && !this.search.isEmpty();
      List<Module> modules = cosmetics || themes ? List.of() : this.listModules();

      // Отрисовываем шапку/сайдбар отдельным пакетом: дальше включается scissor
      // контента, и смешивать его с уже накопленными вызовами нельзя.
      UiTextBatch.flushFrame();

      // ---- content -------------------------------------------------------
      float contentX = x + this.s(CONTENT_PAD);
       // The viewport sits inside the corner tangents, including while the window scales.
       float contentY = y + this.s(RADIUS);
      float contentW = w - this.s(CONTENT_PAD) * 2.0F;
       float contentH = h - this.s(RADIUS * 2.0F);
      this.contentRect = new Rect(contentX, contentY, contentW, contentH);

      if (cosmetics) {
         this.scrollRange = 0.0F;
         this.cosmeticsPanel.setBounds(contentX, contentY, contentW, contentH, this.scale);
         this.cosmeticsPanel.setPresence((float)this.contentPresence.getValue());
         this.cosmeticsPanel.render();
         UiTextBatch.beginBatchFrame(1.0F);
         return;
      }
      if (themes) {
         this.drawThemesTab(contentX, contentY, contentW, contentH, mx, my);
         UiTextBatch.beginBatchFrame(1.0F);
         return;
      }

      UiTextBatch.beginFrame();

       if (modules.isEmpty()) {
          this.scrollRange = 0;
          this.scroll = this.scrollTarget = 0;
          this.viewportScroll.update(contentX, contentY, contentW, contentH, 0, 0, this.scale, mx, my);
         Font emptyFont = this.fonts.name();
         String text = searching ? ClientText.label("Ничего не найдено") : ClientText.label("Нет модулей");
         UiTextBatch.text(
            emptyFont,
            text,
            contentX + contentW * 0.5F - emptyFont.getTextWidth(text) * 0.5F,
            UiTextBatch.centerYCap(emptyFont, contentY + contentH * 0.5F),
            AccentUtil.textMuted(185.0)
         );
         return;
      }

      var layoutProfile = UiProfiler.sample(UiProfiler.Stage.LAYOUT);
      int columns = contentW / this.scale >= 520.0F ? 3 : 2;
      float gap = this.s(COL_GAP);
      float colW = (contentW - this.s(SCROLL_RESERVE) - gap * (columns - 1)) / columns;

      // Masonry: каждая карточка уходит в самую короткую колонку. Раскладка
      // считается по «статичной» высоте, чтобы карточки не прыгали между
      // колонками во время анимации раскрытия списков.
        List<List<Module>> layout = this.moduleColumns;
        Map<Module, Float> cardHeights = this.frameCardHeights;
        Map<Module, Integer> moduleIndices = this.frameModuleIndices;
        float[] staticHeights = this.frameColumnHeights;
        cardHeights.clear();
        moduleIndices.clear();
        Arrays.fill(staticHeights, 0.0F);
        for (List<Module> column : layout) {
           column.clear();
        }

       for (int moduleIndex = 0; moduleIndex < modules.size(); moduleIndex++) {
          Module module = modules.get(moduleIndex);
          cardHeights.put(module, this.cardHeight(module, colW, true));
          moduleIndices.put(module, moduleIndex);
          int target = 0;
         for (int i = 1; i < columns; i++) {
            if (staticHeights[i] < staticHeights[target] - 0.5F) {
               target = i;
            }
         }

         layout.get(target).add(module);
         staticHeights[target] += this.cardHeight(module, colW, false) + gap;
      }

      float innerTop = contentY + this.s(10.0F);
      float viewH = contentH - this.s(10.0F);
      float maxHeight = 0.0F;
      for (List<Module> column : layout) {
         float height = 0.0F;
         for (Module module : column) {
            height += cardHeights.get(module) + gap;
         }

         maxHeight = Math.max(maxHeight, height);
      }

      this.scrollRange = Math.max(0.0F, maxHeight + this.s(4.0F) - viewH);
      this.scrollTarget = Math.clamp(this.scrollTarget, -this.scrollRange, 0.0F);
      this.scroll = Math.clamp(this.scroll, -this.scrollRange, 0.0F);

      layoutProfile.close();
      var cardsProfile = UiProfiler.sample(UiProfiler.Stage.CARDS);
      int visibleCards = 0;
       this.viewportScroll.update(contentX, contentY, contentW, contentH, -this.scroll, this.scrollRange, this.scale, mx, my);
       this.gui.clip.push(contentX, contentY, contentW, contentH);
       long now = System.nanoTime();
      for (int c = 0; c < columns; c++) {
          float cardX = contentX + c * (colW + gap);
          float cardY = innerTop + this.scroll;
          for (Module module : layout.get(c)) {
             float cardH = cardHeights.get(module);
              if (cardY + cardH >= contentY - 2.0F && cardY <= contentY + contentH + 2.0F) {
                 visibleCards++;
                float appear = this.appearProgress(moduleIndices.get(module), now);
               this.drawModule(module, cardX, cardY, colW, cardH, mx, my, alpha, appear);
            }

            cardY += cardH + gap;
         }
      }

       // The scrollbar is inside the content clip. Submit it with the cards so
       // this frame needs one fewer full UI flush/render pass.
        cardsProfile.close();
       UiProfiler.cards(visibleCards, modules.size());
       UiTextBatch.flushFrame();
        this.viewportScroll.fades();
        this.viewportScroll.bar();
        UiTextBatch.flushFrame();
        this.gui.clip.pop();
   }

    private void drawThemesTab(float x, float y, float w, float h, double mx, double my) {
        String query = this.search.toString().trim().toLowerCase(Locale.ROOT);
        List<Theme> themes = List.of(ThemeManager.THEMES).stream()
           .filter(theme -> query.isEmpty() || theme.name().toLowerCase(Locale.ROOT).contains(query)
              || ClientText.label(theme.name()).toLowerCase(Locale.ROOT).contains(query))
           .toList();
        int columns = Math.max(1, Math.min(3, (int)(w / this.s(150.0F))));
        float gap = this.s(8.0F);
        float choiceW = (w - this.s(SCROLL_RESERVE) - gap * (columns - 1)) / columns;
        float choiceH = this.s(72.0F);
        int rows = (themes.size() + columns - 1) / columns;
        float themeHeight = rows == 0 ? choiceH : rows * choiceH + Math.max(0, rows - 1) * gap;
        float choicesY = this.s(96.0F);
        float contentHeight = choicesY + themeHeight + this.s(18.0F);
       this.scrollRange = Math.max(0.0F, contentHeight - h);
      this.scrollTarget = Math.clamp(this.scrollTarget, -this.scrollRange, 0.0F);
      this.scroll = Math.clamp(this.scroll, -this.scrollRange, 0.0F);

      UiTextBatch.beginFrame();
        this.viewportScroll.update(x, y, w, h, -this.scroll, this.scrollRange, this.scale, mx, my);
       this.gui.clip.push(x, y, w, h);
        try {
           Color.globalAlpha(this.contentAlpha * UiAnimation.progress(this.appearStart, System.nanoTime(), 200L));
         float top = y + this.s(10.0F) + this.scroll;
          ColorMode background = ThemeManager.backgroundSetting();
          UiTextBatch.text(this.fonts.name(), background.getDisplayName(), x,
             UiTextBatch.centerYCap(this.fonts.name(), top + this.s(8.0F)), AccentUtil.textPrimary(255.0));
          float backgroundW = (w - this.s(SCROLL_RESERVE) - gap * 2.0F) / 3.0F;
          for (int i = 0; i < background.getValues().size(); i++) {
              Value value = background.getValues().get(i);
              float reveal = this.appearProgress(i, System.nanoTime());
              Color.globalAlpha(this.contentAlpha * reveal);
              this.drawAppearanceChoice(background, value.getValue(), value,
                 new Rect(x + i * (backgroundW + gap), top + this.s(24.0F + 6 * (1 - reveal)), backgroundW, this.s(34.0F)), mx, my);
           }
            Color.globalAlpha(this.contentAlpha * UiAnimation.progress(this.appearStart, System.nanoTime(), 200L));
           float headingY = top + this.s(78.0F);
            UiTextBatch.text(this.fonts.name(), ThemeManager.themeSetting().getDisplayName(), x,
             UiTextBatch.centerYCap(this.fonts.name(), headingY), AccentUtil.textPrimary(255.0));
          String current = ClientText.label(ThemeManager.current().name());
          UiTextBatch.text(this.fonts.small(), current, x + w - this.s(12.0F) - this.fonts.small().getTextWidth(current),
             UiTextBatch.centerYCap(this.fonts.small(), headingY), AccentUtil.accentText(245.0));
           for (int i = 0; i < themes.size(); i++) {
              Theme theme = themes.get(i);
              float reveal = this.appearProgress(i, System.nanoTime());
              Color.globalAlpha(this.contentAlpha * reveal);
              Rect rect = new Rect(x + i % columns * (choiceW + gap), top + choicesY + i / columns * (choiceH + gap) + this.s(6 * (1 - reveal)), choiceW, choiceH);
            this.drawAppearanceChoice(ThemeManager.themeSetting(), theme.name(), theme, rect, mx, my);
         }
         if (themes.isEmpty()) {
            UiTextBatch.text(this.fonts.label(), ClientText.label("Ничего не найдено"), x,
                UiTextBatch.centerYCap(this.fonts.label(), top + choicesY + choiceH * 0.5F), AccentUtil.textMuted(190.0));
         }

         } finally {
            UiTextBatch.flushFrame();
            Color.globalAlpha(this.contentAlpha);
          this.viewportScroll.fades();
          this.viewportScroll.bar();
          this.gui.clip.pop();
       }
   }

    private void drawAppearanceChoice(ColorMode setting, String value, Object key, Rect rect, double mx, double my) {
      boolean hovered = rect.has(mx, my) && this.contentRect.has(mx, my);
       boolean selected = setting.is(value);
       float hv = this.hover(key, hovered);
       float selection = this.state(key, selected);
       Color background = Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.surfaceHover(255.0), hv);
       UiTextBatch.rect(rect.x(), rect.y(), rect.w(), rect.h(), this.s(8.0F), background);
      UiTextBatch.stroke(rect.x(), rect.y(), rect.w(), rect.h(), this.s(8.0F), this.s(1.0F),
          Color.interpolateColors(AccentUtil.surfaceLine(120.0 + 60.0 * hv), AccentUtil.accent(235.0), selection));
        if (key instanceof Theme theme && rect.h() >= this.s(60.0F)) {
           float px = rect.x() + this.s(8.0F);
           float py = rect.y() + this.s(7.0F);
           float pw = rect.w() - this.s(16.0F);
            UiTextBatch.rect(px, py, pw, this.s(29.0F), this.s(5.0F), AccentUtil.surface2(255.0));
            UiTextBatch.rect(px + this.s(7.0F), py + this.s(7.0F), this.s(14.0F), this.s(14.0F), this.s(4.0F), AccentUtil.of(theme.primary(), 255.0));
            UiTextBatch.rect(px + this.s(27.0F), py + this.s(8.0F), pw * 0.45F, this.s(3.0F), this.s(1.5F), AccentUtil.textPrimary(180.0));
            UiTextBatch.rect(px + this.s(27.0F), py + this.s(17.0F), pw * 0.33F, this.s(3.0F), this.s(1.5F), AccentUtil.of(theme.secondary(), 255.0));
           UiTextBatch.text(this.fonts.label(), this.fit(this.fonts.label(), ClientText.label(value), rect.w() - this.s(31.0F)),
              px, UiTextBatch.centerYCap(this.fonts.label(), rect.y() + this.s(48.0F)), AccentUtil.textPrimary(250.0));
           UiTextBatch.text(this.fonts.small(), this.fit(this.fonts.small(), theme.subtitle(), rect.w() - this.s(16.0F)),
              px, UiTextBatch.centerYCap(this.fonts.small(), rect.y() + this.s(62.0F)), AccentUtil.textMuted(205.0));
           if (selection > 0.001F) {
              Font icons = FontRegistry.icons(Math.max(10, Math.round(this.s(13.0F))));
              UiTextBatch.text(icons, GLYPH_CHECK, rect.x() + rect.w() - this.s(20.0F),
                 UiTextBatch.centerYText(icons, GLYPH_CHECK, rect.y() + this.s(48.0F)), AccentUtil.accentIcon(255.0 * selection));
           }
           if (hovered) this.gui.wantCursor(221188, 3);
           this.hits.add(Hit.option(setting, value, rect));
           return;
        }
        if (key instanceof Theme) {
          float centerY = rect.y() + rect.h() * 0.5F;
           float textX = rect.x() + this.s(10.0F);
           textX += this.drawAppearanceSwatch(setting, value, textX, centerY);
           UiTextBatch.text(this.fonts.label(), this.fit(this.fonts.label(), ClientText.label(value), rect.x() + rect.w() - textX - this.s(25.0F)),
              textX, UiTextBatch.centerYCap(this.fonts.label(), centerY), AccentUtil.textPrimary(255.0));
           if (selection > 0.001F) {
             Font icons = FontRegistry.icons(Math.max(10, Math.round(this.s(13.0F))));
             UiTextBatch.text(icons, GLYPH_CHECK, rect.x() + rect.w() - this.s(20.0F),
                 UiTextBatch.centerYText(icons, GLYPH_CHECK, centerY), AccentUtil.accentText(255.0 * selection));
         }
         if (hovered) this.gui.wantCursor(221188, 3);
         this.hits.add(Hit.option(setting, value, rect));
         return;
      }
      float centerY = rect.y() + rect.h() * 0.5F;
      float textX = rect.x() + this.s(10.0F);
      textX += this.drawAppearanceSwatch(setting, value, textX, centerY);
      UiTextBatch.text(this.fonts.label(), this.fit(this.fonts.label(), ClientText.label(value), rect.x() + rect.w() - textX - this.s(24.0F)),
         textX, UiTextBatch.centerYCap(this.fonts.label(), centerY), selected ? AccentUtil.accentText(255.0) : AccentUtil.textPrimary(240.0));
      if (selected) {
         Font icons = FontRegistry.icons(Math.max(10, Math.round(this.s(13.0F))));
         UiTextBatch.text(icons, GLYPH_CHECK, rect.x() + rect.w() - this.s(19.0F),
            UiTextBatch.centerYText(icons, GLYPH_CHECK, centerY), AccentUtil.accentIcon(255.0));
      }
      if (hovered) {
         this.gui.wantCursor(221188, 3);
      }
      this.hits.add(Hit.option(setting, value, rect));
   }

   private void drawSearch(Rect rect, double mx, double my) {
      if (this.category == Category.Cosmetics) {
         this.cosmeticsPanel.renderSearch(rect.x(), rect.y(), rect.w(), rect.h(), this.scale, mx, my);
         return;
      }
      boolean hovered = rect.has(mx, my);
      if (hovered) {
         this.gui.wantCursor(this.searchFocused ? 221186 : 221188, 3);
      }

      this.searchFocus.animate(this.searchFocused);
      this.searchFocus.update();
       float focus = (float)this.searchFocus.getValue();
        float hv = this.hover(this.search, hovered);
        this.blurRegion(rect.x(), rect.y(), rect.w(), rect.h(), this.s(7.0F), null);
        float glass = 255.0F * this.glassAlpha();
        UiTextBatch.rect(rect.x(), rect.y(), rect.w(), rect.h(), this.s(7),
           Color.interpolateColors(AccentUtil.surface(glass), AccentUtil.surfaceHover(glass), Math.max(focus, hv)));
        UiTextBatch.stroke(rect.x(), rect.y(), rect.w(), rect.h(), this.s(7), this.s(1),
           Color.interpolateColors(AccentUtil.surfaceLine(140), AccentUtil.accent(175), focus));
       float mid = rect.y() + rect.h() * 0.5F;
       String shown = this.search.isEmpty() ? (this.category == Category.Cosmetics ? ClientText.label("Поиск косметики...")
          : this.category == Category.Themes ? ClientText.label("Поиск тем...") : ClientText.label("Поиск модулей")) : this.search.toString();
       Font font = this.fonts.nav();
       float iconSize = this.s(13.0F);
       float iconX = rect.x() + this.s(16.0F);
       Color stateColor = Color.interpolateColors(AccentUtil.textSecondary(220.0), AccentUtil.textPrimary(255.0), Math.max(focus, hv * 0.6F));
        SearchGlyph.draw(iconX, mid, iconSize, Color.interpolateColors(AccentUtil.accentIcon(205.0), AccentUtil.accentIcon(255.0), Math.max(focus, hv)));
       float textX = rect.x() + this.s(30.0F);
       float textMaxW = rect.x() + rect.w() - this.s(8.0F) - textX;
       Color shownColor = this.search.isEmpty() ? AccentUtil.textMuted(185.0) : stateColor;
        String visibleText = this.search.isEmpty() ? this.fit(font, shown, textMaxW) : ClickGui.fitTextFromEnd(font, shown, textMaxW);
        this.gui.clip.push(textX, rect.y(), textMaxW, rect.h());
       UiTextBatch.text(font, visibleText, textX, UiTextBatch.centerYCap(font, mid), shownColor);
       if (this.searchFocused && (System.currentTimeMillis() / 500L & 1L) == 0L) {
          float typedW = this.search.isEmpty() ? 0.0F : Math.min(textMaxW, font.getTextWidth(ClickGui.fitTextFromEnd(font, this.search.toString(), textMaxW)));
           UiTextBatch.rect(textX + typedW + 1.0F, mid - this.s(5.5F), 1.0F, this.s(11.0F), 0.5F, AccentUtil.accent(230.0));
       }
       this.gui.clip.pop();

      this.hits.add(new Hit(Kind.SEARCH, rect));
   }

    private float appearProgress(int index, long now) {
       long delay = Math.min(Math.max(0, index), APPEAR_STAGGER_MAX) * APPEAR_STAGGER_MS;
       return UiAnimation.progress(this.appearStart + delay * 1_000_000L, now, APPEAR_MS);
   }

   private void drawLocalPlayerHead(float x, float y, float size, float alpha) {
      int skin = this.localSkinTextureId();
      if (skin != -1) {
          Color tint = AccentUtil.textureTint(255.0);
         float r = size * 0.5F;
         UiTextBatch.submitRoundedTexture(skin, x, y, size, size, r, tint, 0.125F, 0.125F, 0.25F, 0.25F, true);
         UiTextBatch.submitRoundedTexture(skin, x, y, size, size, r, tint, 0.625F, 0.125F, 0.75F, 0.25F, false);
      } else {
         UiTextBatch.rect(x, y, size, size, size * 0.5F, AccentUtil.accentSurface(255.0));
         HudIcons.PLAYER.draw(Math.max(8, Math.round(size * 0.6F)), x + size * 0.5F, y + size * 0.5F, AccentUtil.accentIcon(255.0));
      }
   }

   private int localSkinTextureId() {
      try {
         UUID uuid = mc.player != null ? mc.player.getUUID() : (mc.getUser() != null ? mc.getUser().getProfileId() : null);
         if (uuid == null) {
            return -1;
         }

         PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(uuid) : null;
         Identifier texture = info != null ? info.getSkin().body().texturePath() : DefaultPlayerSkin.get(uuid).body().texturePath();
         AbstractTexture loaded = mc.getTextureManager().getTexture(texture);
         return TextureIdResolver.id(loaded);
      } catch (Throwable ignored) {
         return -1;
      }
   }

   // ---- measurement -------------------------------------------------------

   private float innerWidth(float cardW) {
      return cardW - this.s(CARD_PAD) * 2.0F;
   }

   private float headerHeight(Module module, float cardW) {
      return this.s(CARD_HEADER_H);
   }

   private static int optionCount(Setting<?> setting) {
      if (setting instanceof ColorMode mode) {
         return mode.getValues().size();
      } else if (setting instanceof Targets targets) {
         return targets.getValues().size();
      } else {
         return -1;
      }
   }

   private static String optionLabel(Setting<?> setting, int index) {
      if (setting instanceof ColorMode mode) {
         return mode.getValues().get(index).getDisplayName();
      }
      return ((Targets)setting).getValues().get(index).getDisplayName();
   }

   private static Object optionKey(Setting<?> setting, int index) {
      if (setting instanceof ColorMode mode) {
         return mode.getValues().get(index);
      }
      return ((Targets)setting).getValues().get(index);
   }

   private static boolean optionSelected(Setting<?> setting, int index) {
      if (setting instanceof ColorMode mode) {
         return mode.getValues().get(index).getValue().equals(mode.getValue());
      }
      return ((Targets)setting).getValues().get(index).getValue();
   }

   private float listHeight(int options) {
      return this.s(options * OPTION_H + OPTION_PAD * 2.0F);
   }

   private float settingHeight(Setting<?> setting, boolean animated, float cardW) {
      if (setting instanceof Glow) {
         return this.s(TOGGLE_ROW_H);
      } else if (setting instanceof Size) {
         return this.s(SLIDER_ROW_H);
      } else if (setting instanceof Multipoints) {
         return this.s(MultipointEditor.HEIGHT);
       } else if (setting instanceof SwapKey || setting instanceof CustomColor || setting instanceof OpenLoader) {
         return this.s(22.0F);
      } else if (setting instanceof Arrow arrow) {
         float tile = this.s(25.0F);
         float gap = this.s(4.0F);
         int columns = Math.max(1, (int)((this.innerWidth(cardW) + gap) / (tile + gap)));
         int entries = arrow.getStacks().size() + 2;
         int rows = Math.max(1, (entries + columns - 1) / columns);
         return this.s(17.0F) + rows * (tile + gap) + this.s(2.0F);
      }

      int options = optionCount(setting);
      if (options < 0) {
         return 0.0F;
      }

      float base = this.s(SELECT_LABEL_H + SELECT_BOX_H + SELECT_GAP);
      if (!animated) {
         return base;
      }

      return base + (this.listHeight(options) + this.s(LIST_GAP)) * (float)this.selectAnim(setting).getValue();
   }

   private List<Setting<?>> displaySettings(Module module) {
      List<Setting<?>> cached = this.displayedSettings.get(module);
      if (cached != null) {
         return cached;
      }

      List<Setting<?>> settings = module.getSettings();
      if (!(module instanceof Interface hud)) {
         this.displayedSettings.put(module, settings);
         return settings;
      }

      List<Setting<?>> displayed = new ArrayList<>();
      for (Setting<?> setting : settings) {
         // Keep legacy config/bind ownership while showing appearance controls in their own tab.
         if (setting == ThemeManager.themeSetting() || setting == ThemeManager.backgroundSetting()) {
            continue;
         } else if (setting == hud.elements && setting.isVisible()) {
            displayed.addAll(hud.elements.getValues());
         } else {
            displayed.add(setting);
         }
      }

      this.displayedSettings.put(module, displayed);
      return displayed;
   }

   private float settingsHeight(Module module, boolean animated, float cardW) {
      if (!ClickGui.hasVisibleSettings(module)) {
         return 0.0F;
      }

      float height = this.s(SETTINGS_TOP);
      for (Setting<?> setting : this.displaySettings(module)) {
         if (setting.isVisible()) {
             height += this.settingHeight(setting, animated, cardW);
         }
      }

       height += this.s(SETTINGS_BOTTOM);
       return animated ? height * (float)this.expandAnim(module).getValue() : height;
   }

   private float cardHeight(Module module, float cardW, boolean animated) {
       // Animated height also drives every following card in the same column.
       return this.headerHeight(module, cardW) + this.settingsHeight(module, animated, cardW);
   }

   // ---- module card -------------------------------------------------------

   private void drawModule(Module module, float x, float y, float w, float h, double mx, double my, float alpha, float appear) {
      if (appear <= 0.001F) {
         return;
      }

      // Появление карточки: лёгкий сдвиг снизу и проявление.
      y += (1.0F - appear) * this.s(12.0F);
      Color.globalAlpha(alpha * appear);
      float cardAlpha = alpha * appear;

      Rect card = new Rect(x, y, w, h);
      boolean cardHovered = card.has(mx, my) && this.contentRect.has(mx, my);
      float hv = this.hover(module, cardHovered);
      boolean on = module.isEnabled();
       float active = this.state(module, on);
      float headerH = this.headerHeight(module, w);
       Animation expansionAnimation = this.expandAnim(module);
       expansionAnimation.animate(this.openModules.contains(module));
       float expansion = (float)expansionAnimation.getValue();
       float settingsH = Math.max(0.0F, h - headerH);
       boolean hasSettings = settingsH > 0.5F;
      float r = this.s(CARD_RADIUS);
      this.blurRegion(x, y, w, h, r, this.contentRect);

      Color border = Color.interpolateColors(AccentUtil.highlight(14), AccentUtil.accent(80.0), Math.max(hv * 0.55F, active * 0.35F));
      float glass = 255.0F * this.glassAlpha();
      UiTextBatch.rect(x, y, w, h, r, border);
       UiTextBatch.rect(x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, r - 1.0F, AccentUtil.surface(glass));

      // Шапка карточки чуть светлее области настроек.
       Color headColor = Color.interpolateColors(AccentUtil.surface(glass), AccentUtil.surfaceHover(glass), hv);
      if (settingsH > 0.5F) {
          UiTextBatch.topRoundedRect(x + 1.0F, y + 1.0F, w - 2.0F, headerH - 1.0F, r - 1.0F, headColor);
         UiTextBatch.rect(x + 1.0F, y + headerH, w - 2.0F, 0.8F, 0.0F, AccentUtil.highlight(12));
      } else {
         UiTextBatch.rect(x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, r - 1.0F, headColor);
      }

      CardEdges edges = this.cardEdges(x, w);
      float rowMidY = y + this.s(CARD_HEADER_H) * 0.5F + this.s(1.0F);
      float switchW = this.s(SWITCH_W);
      float switchH = this.s(SWITCH_H);
      float switchX = edges.right() - switchW;
      this.drawSwitch(switchX, rowMidY - switchH * 0.5F, switchW, switchH, active, hv);
      Rect switchHit = new Rect(switchX - this.s(3.0F), y, switchW + this.s(6.0F), this.s(CARD_HEADER_H));
      this.hits.add(Hit.module(Kind.MODULE_TOGGLE, module, switchHit));

      float textLeft = edges.left();
      float textRight = switchX - this.s(8.0F);

       // Reserve a bounded keycap next to the switch; the title keeps a stable left edge.
      if (module.getBind().getKey() != -1) {
         String key = this.gui.getModuleBindText(module);
         Font small = this.fonts.small();
         float chipH = this.s(16.0F);
          float keyWidth = Math.min(this.s(68.0F), (textRight - textLeft) * 0.38F);
         if (keyWidth >= chipH) {
            key = this.fit(small, key, keyWidth - this.s(8.0F));
            float chipW = Math.max(chipH, small.getTextWidth(key) + this.s(8.0F));
             float chipX = textRight - chipW;
             UiTextBatch.rect(chipX, rowMidY - chipH * 0.5F, chipW, chipH, this.s(4.0F), AccentUtil.surface2(255.0));
             UiTextBatch.stroke(chipX, rowMidY - chipH * 0.5F, chipW, chipH, this.s(4.0F), this.s(1.0F), AccentUtil.surfaceLine(255.0));
             UiTextBatch.text(small, key, chipX + (chipW - small.getTextWidth(key)) * 0.5F, UiTextBatch.centerYCap(small, rowMidY), AccentUtil.textSecondary(255.0));
             textRight = chipX - this.s(7.0F);
         }
      }

      Font nameFont = this.fonts.name();
      Color nameColor = Color.interpolateColors(AccentUtil.textSecondary(235.0), AccentUtil.textPrimary(255.0), Math.max(active, hv * 0.5F));
      UiTextBatch.text(nameFont, this.fit(nameFont, module.getInfo().displayName(), Math.max(this.s(24.0F), textRight - textLeft)), textLeft, UiTextBatch.centerYCap(nameFont, rowMidY), nameColor);

      Rect headerHit = new Rect(x, y, w, headerH);
      if (headerHit.has(mx, my) && this.contentRect.has(mx, my)) {
         this.gui.wantCursor(221188, 1);
      }

      this.hits.add(0, Hit.module(Kind.MODULE_EXPAND, module, headerHit));

        if (hasSettings && settingsH > 0.5F) {
           float slide = (1.0F - expansion) * this.s(-8.0F);
           UiTextBatch.flushFrame();
            this.gui.clip.push(x + this.s(1.0F), y + headerH, w - this.s(2.0F), settingsH - this.s(1.0F));
            int firstHit = this.hits.size();
            this.drawSettings(module, x, y + headerH + slide, w, mx, my, cardAlpha * (0.35F + 0.65F * expansion), expansion > 0.6F);
            this.clipHits(firstHit);
            this.gui.clip.pop();
        }

      Color.globalAlpha(alpha);
   }

   private void drawSettings(Module module, float x, float y, float w, double mx, double my, float settingsAlpha, boolean interactive) {
      Color.globalAlpha(settingsAlpha);
      Font label = this.fonts.label();
      Font valueFont = this.fonts.value();
      CardEdges edges = this.cardEdges(x, w);
      float left = edges.left();
      float right = edges.right();
      float avail = edges.width();
      float rowY = y + this.s(SETTINGS_TOP);

      for (Setting<?> setting : this.displaySettings(module)) {
         if (!setting.isVisible()) {
            continue;
         }

         if (setting instanceof Glow glow) {
            float rowH = this.s(TOGGLE_ROW_H);
             Rect row = new Rect(left, rowY, avail, rowH);
            boolean hovered = interactive && row.has(mx, my) && this.contentRect.has(mx, my);
            float hv = this.hover(glow, hovered);
            if (hovered) {
               this.gui.wantCursor(221188, 2);
            }

            if (hv > 0.01F) {
               UiTextBatch.rect(row.x(), row.y(), row.w(), row.h(), this.s(5.0F), AccentUtil.highlight(7.0F * hv));
            }

            float rowMid = rowY + rowH * 0.5F;
            float checkSize = this.s(CHECK_SIZE);
            UiTextBatch.text(
               label, this.fit(label, glow.getDisplayName(), avail - checkSize - this.s(6.0F)), left, UiTextBatch.centerYCap(label, rowMid), AccentUtil.textSecondary(240.0)
            );
            this.drawCheckbox(right - checkSize, rowMid - checkSize * 0.5F, checkSize, this.checkProgress(glow), hv);
            if (interactive) {
               this.hits.add(Hit.glow(glow, row));
            }

            rowY += rowH;
          } else if (setting instanceof OpenLoader button) {
             float rowH = this.s(22.0F);
             Rect row = new Rect(left, rowY + this.s(1.0F), avail, this.s(20.0F));
             boolean hovered = interactive && row.has(mx, my) && this.contentRect.has(mx, my);
             float hv = this.hover(button, hovered);
             UiTextBatch.rect(row.x(), row.y(), row.w(), row.h(), this.s(5.0F),
                Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.surfaceHover(255.0), hv));
             UiTextBatch.stroke(row.x(), row.y(), row.w(), row.h(), this.s(5.0F), this.s(1.0F),
                Color.interpolateColors(AccentUtil.surfaceLine(180.0), AccentUtil.accent(220.0), hv));
             String text = this.fit(label, ClientText.label(button.getLabel()), avail - this.s(12.0F));
             UiTextBatch.text(label, text, row.x() + (avail - label.getTextWidth(text)) * .5F,
                UiTextBatch.centerYCap(label, row.y() + row.h() * .5F), AccentUtil.textPrimary(245.0));
             if (hovered) this.gui.wantCursor(221188, 2);
             if (interactive) {
                Hit hit = new Hit(Kind.ACTION, row);
                hit.setting = button;
                this.hits.add(hit);
             }
             rowY += rowH;
          } else if (setting instanceof Size size) {
            float rowH = this.s(SLIDER_ROW_H);
            float[] shown = this.sliderShown.computeIfAbsent(size, ignored -> new float[]{size.getValue()});
            shown[0] = UiAnimation.approach(shown[0], size.getValue(), this.frameDelta, 120.0F);
            if (Math.abs(size.getValue() - shown[0]) < Math.max(0.0001F, size.getIncrement() * 0.01F)) shown[0] = size.getValue();
            String text = this.formatSize(size, shown[0]);
            float labelMid = rowY + this.s(8.0F);
            float textW = valueFont.getTextWidth(text);
            UiTextBatch.text(label, this.fit(label, size.getDisplayName(), avail - textW - this.s(6.0F)), left, UiTextBatch.centerYCap(label, labelMid), AccentUtil.textSecondary(240.0));

            float trackY = rowY + this.s(19.0F);
            float trackH = this.s(3.0F);
            Rect hit = new Rect(left - 2.0F, trackY - this.s(6.0F), avail + 4.0F, this.s(15.0F));
            boolean hovered = interactive && hit.has(mx, my) && this.contentRect.has(mx, my);
            boolean dragging = this.draggingSlider == size;
            float hv = this.hover(size, hovered || dragging);
            if (hovered) {
               this.gui.wantCursor(221188, 2);
            }

            Color valueColor = Color.interpolateColors(AccentUtil.textMuted(240.0), AccentUtil.accentText(255.0), hv);
            UiTextBatch.text(valueFont, text, right - textW, UiTextBatch.centerYCap(valueFont, labelMid), valueColor);

            float fraction = Math.clamp((shown[0] - size.getMin()) / Math.max(1.0E-4F, size.getMax() - size.getMin()), 0.0F, 1.0F);
            float fill = avail * fraction;
            UiTextBatch.rect(left, trackY, avail, trackH, trackH * 0.5F, AccentUtil.highlight(16));
            if (fill > 0.5F) {
               UiTextBatch.gradientH(left, trackY, Math.max(trackH, fill), trackH, trackH * 0.5F,
                  AccentUtil.accentSecondary(255.0), AccentUtil.accent(255.0));
            }

            if (hv > 0.01F) {
               float knob = this.s(4.0F + 4.0F * hv);
               float knobX = Math.clamp(left + fill - knob * 0.5F, left, right - knob);
               UiTextBatch.rect(knobX, trackY + trackH * 0.5F - knob * 0.5F, knob, knob, knob * 0.5F, AccentUtil.textPrimary(255.0 * hv));
            }

            if (interactive) {
               this.hits.add(Hit.slider(size, hit));
            }

            rowY += rowH;
          } else if (setting instanceof SwapKey swapKey) {
             float rowH = this.s(22.0F);
                 String key = tech.templar.util.render.GetKeyUtil.formatKeyName(this.gui.binding == swapKey ? "..."
                    : swapKey.getValue().stringKey());
             if (key == null || key.isBlank()) {
                key = "UNKNOWN";
             }
              float badgeW = Math.min(avail * 0.52F, Math.max(this.s(38.0F), valueFont.getTextWidth(key) + this.s(12.0F)));
              key = this.fit(valueFont, key, Math.max(0.0F, badgeW - this.s(12.0F)));
             Rect badge = new Rect(right - badgeW, rowY + this.s(1.0F), badgeW, this.s(19.0F));
             boolean hovered = interactive && badge.has(mx, my) && this.contentRect.has(mx, my);
             float hv = this.hover(swapKey, hovered || this.gui.binding == swapKey);
             Color badgeColor = this.gui.binding == swapKey
                ? AccentUtil.accentSurface(255.0)
                : Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.surfaceHover(255.0), hv);
             UiTextBatch.rect(badge.x(), badge.y(), badge.w(), badge.h(), this.s(5.0F), badgeColor);
             UiTextBatch.text(valueFont, key, badge.x() + (badge.w() - valueFont.getTextWidth(key)) * 0.5F,
                UiTextBatch.centerYCap(valueFont, badge.y() + badge.h() * 0.5F),
                this.gui.binding == swapKey ? AccentUtil.accentText(255.0) : AccentUtil.textPrimary(245.0));
             UiTextBatch.text(label, this.fit(label, swapKey.getDisplayName(), Math.max(0.0F, badge.x() - left - this.s(7.0F))),
                left, UiTextBatch.centerYCap(label, rowY + rowH * 0.5F), AccentUtil.textSecondary(240.0));
             if (hovered) {
                this.gui.wantCursor(221188, 1);
             }
             if (interactive) {
                this.hits.add(Hit.swapKey(swapKey, badge));
             }
             rowY += rowH;
          } else if (setting instanceof CustomColor customColor) {
             float rowH = this.s(22.0F);
             float swatchSize = this.s(16.0F);
             Rect swatch = new Rect(right - swatchSize, rowY + (rowH - swatchSize) * 0.5F, swatchSize, swatchSize);
             boolean hovered = interactive && swatch.has(mx, my) && this.contentRect.has(mx, my);
             float hv = this.hover(customColor, hovered || this.gui.pickerSetting == customColor);
             UiTextBatch.text(label, this.fit(label, customColor.getDisplayName(), avail - swatchSize - this.s(8.0F)),
                left, UiTextBatch.centerYCap(label, rowY + rowH * 0.5F), AccentUtil.textSecondary(240.0));
             UiTextBatch.rect(swatch.x() - this.s(1.0F), swatch.y() - this.s(1.0F), swatch.w() + this.s(2.0F), swatch.h() + this.s(2.0F), this.s(5.0F),
                this.gui.pickerSetting == customColor ? AccentUtil.accent(255.0) : Color.interpolateColors(AccentUtil.surfaceLine(255.0), AccentUtil.accent(255.0), hv));
             UiTextBatch.rect(swatch.x(), swatch.y(), swatch.w(), swatch.h(), this.s(4.0F), ClickGui.opaqueColor(customColor.getValue()));
             if (hovered) {
                this.gui.wantCursor(221188, 1);
             }
             if (interactive) {
                this.hits.add(Hit.customColor(customColor, new Rect(swatch.x() - this.s(2.0F), swatch.y() - this.s(2.0F), swatch.w() + this.s(4.0F), swatch.h() + this.s(4.0F))));
             }
             rowY += rowH;
          } else if (setting instanceof Arrow arrow) {
             float tile = this.s(25.0F);
             float gap = this.s(4.0F);
             int columns = Math.max(1, (int)((avail + gap) / (tile + gap)));
             UiTextBatch.text(label, this.fit(label, arrow.getDisplayName(), avail), left,
                UiTextBatch.centerYCap(label, rowY + this.s(8.0F)), AccentUtil.textSecondary(240.0));
             rowY += this.s(17.0F);

             int entryIndex = 0;
             int clearRow = entryIndex / columns;
             int clearColumn = entryIndex % columns;
             float clearX = left + clearColumn * (tile + gap);
             float clearY = rowY + clearRow * (tile + gap);
             Rect clearRect = new Rect(clearX, clearY, tile, tile);
             UiTextBatch.rect(clearX, clearY, tile, tile, this.s(5.0F), arrow.getValue() == null ? AccentUtil.accentSurface(180.0) : AccentUtil.surface(255.0));
             UiTextBatch.text(this.fonts.small(), "×", clearX + tile * 0.5F - this.fonts.small().getTextWidth("×") * 0.5F,
                UiTextBatch.centerYCap(this.fonts.small(), clearY + tile * 0.5F), AccentUtil.textSecondary(240.0));
             if (interactive) this.hits.add(Hit.arrow(Kind.ARROW_CLEAR, arrow, null, clearRect));
             entryIndex++;

             for (ItemStack stack : arrow.getStacks()) {
                int stackRow = entryIndex / columns;
                int stackColumn = entryIndex % columns;
                float stackX = left + stackColumn * (tile + gap);
                float stackY = rowY + stackRow * (tile + gap);
                boolean selected = arrow.getValue() != null && ItemStack.isSameItemSameComponents(arrow.getValue(), stack);
                Rect stackRect = new Rect(stackX, stackY, tile, tile);
                UiTextBatch.rect(stackX, stackY, tile, tile, this.s(5.0F), selected ? AccentUtil.accentSurface(220.0) : AccentUtil.surface(255.0));
                 ClickGuiClip.Bounds clip = this.gui.clip.current();
                 SetGuiPassUtil.submitGuiItem(stack, stackX + tile * 0.5F, stackY + tile * 0.5F, this.s(20.0F),
                    Color.getGlobalAlpha() * this.viewportScroll.opacityAt(stackY + tile * 0.5F),
                    clip.x(), clip.y(), clip.w(), clip.h());
                Rect removeRect = new Rect(stackX + tile - this.s(9.0F), stackY - this.s(1.0F), this.s(10.0F), this.s(10.0F));
                boolean removeHovered = interactive && removeRect.has(mx, my) && this.contentRect.has(mx, my);
                if (removeHovered) {
                   UiTextBatch.rect(removeRect.x(), removeRect.y(), removeRect.w(), removeRect.h(), this.s(4.0F), AccentUtil.accent(230.0));
                   UiTextBatch.text(this.fonts.small(), "×", removeRect.x() + (removeRect.w() - this.fonts.small().getTextWidth("×")) * 0.5F,
                      UiTextBatch.centerYCap(this.fonts.small(), removeRect.y() + removeRect.h() * 0.5F), AccentUtil.textOnAccent(255.0));
                }
                if (interactive) {
                   this.hits.add(Hit.arrow(Kind.ARROW_ITEM, arrow, stack, stackRect));
                   this.hits.add(Hit.arrow(Kind.ARROW_REMOVE, arrow, stack, removeRect));
                }
                entryIndex++;
             }

             int addRow = entryIndex / columns;
             int addColumn = entryIndex % columns;
             float addX = left + addColumn * (tile + gap);
             float addY = rowY + addRow * (tile + gap);
             Rect addRect = new Rect(addX, addY, tile, tile);
             boolean addHovered = interactive && addRect.has(mx, my) && this.contentRect.has(mx, my);
             UiTextBatch.rect(addX, addY, tile, tile, this.s(5.0F), addHovered ? AccentUtil.accentSurface(210.0) : AccentUtil.surface(255.0));
             UiTextBatch.text(this.fonts.small(), "+", addX + (tile - this.fonts.small().getTextWidth("+")) * 0.5F,
                UiTextBatch.centerYCap(this.fonts.small(), addY + tile * 0.5F), AccentUtil.textSecondary(255.0));
             if (interactive) this.hits.add(Hit.arrow(Kind.ARROW_ADD, arrow, null, addRect));

             int rows = Math.max(1, (entryIndex + 1 + columns - 1) / columns);
             rowY += rows * (tile + gap);
          } else if (setting instanceof Multipoints points) {
             MultipointEditor editor = this.multipointEditors.computeIfAbsent(points, MultipointEditor::new);
             editor.draw(left, rowY, avail, this.scale);
             if (interactive) {
                Hit hit = new Hit(Kind.MULTIPOINTS, new Rect(left, rowY, avail, this.s(MultipointEditor.HEIGHT)));
                hit.setting = points;
                this.hits.add(hit);
             }
             rowY += this.s(MultipointEditor.HEIGHT);
          } else if (optionCount(setting) >= 0) {
            rowY = this.drawSelect(setting, x, left, right, rowY, w, mx, my, settingsAlpha, interactive);
         }
      }
   }

   private float drawSelect(Setting<?> setting, float x, float left, float right, float rowY, float w, double mx, double my, float settingsAlpha, boolean interactive) {
      Font label = this.fonts.label();
      Font valueFont = this.fonts.value();
      float avail = right - left;
      UiTextBatch.text(label, this.fit(label, setting.getDisplayName(), avail), left, UiTextBatch.centerYCap(label, rowY + this.s(SELECT_LABEL_H) * 0.5F), AccentUtil.textSecondary(240.0));

      Rect box = new Rect(left, rowY + this.s(SELECT_LABEL_H), avail, this.s(SELECT_BOX_H));
      boolean boxHovered = interactive && box.has(mx, my) && this.contentRect.has(mx, my);
      float hv = this.hover(setting, boxHovered);
      float open = (float)this.selectAnim(setting).getValue();
      if (boxHovered) {
         this.gui.wantCursor(221188, 2);
      }

      float r = this.s(6.0F);
      Color border = Color.interpolateColors(AccentUtil.highlight(14 + Math.round(10.0F * hv)), AccentUtil.accent(140.0), open);
      UiTextBatch.rect(box.x(), box.y(), box.w(), box.h(), r, border);
       UiTextBatch.rect(box.x() + 1.0F, box.y() + 1.0F, box.w() - 2.0F, box.h() - 2.0F, r - 1.0F, Color.interpolateColors(AccentUtil.dropdown(255.0), AccentUtil.dropdownHover(255.0), hv));

       String shown;
       int optionCount = optionCount(setting);
       boolean multi = setting instanceof Targets;
       if (setting instanceof ColorMode mode) {
          shown = ClientText.label(mode.getValue());
       } else {
          Targets targets = (Targets)setting;
          StringBuilder joined = new StringBuilder();
          for (Glow glow : targets.getValues()) {
             if (glow.getValue()) {
               if (!joined.isEmpty()) {
                  joined.append(", ");
               }

               joined.append(glow.getDisplayName());
            }
         }

         shown = joined.isEmpty() ? ClientText.label("Не выбрано") : joined.toString();
      }

      Font icons = FontRegistry.icons(Math.max(10, Math.round(this.s(14.0F))));
      String chevron = open > 0.5F ? GLYPH_COLLAPSE : GLYPH_EXPAND;
      float chevronW = icons.getTextWidth(chevron);
      float boxMid = box.y() + box.h() * 0.5F;
      float textX = box.x() + this.s(8.0F);
      textX += this.drawAppearanceSwatch(setting, setting instanceof ColorMode mode ? mode.getValue() : shown, textX, boxMid);
      float textMax = box.x() + box.w() - this.s(6.0F) - chevronW - this.s(4.0F) - textX;
      UiTextBatch.text(valueFont, this.fit(valueFont, shown == null ? "" : shown, textMax), textX, UiTextBatch.centerYCap(valueFont, boxMid), AccentUtil.textPrimary(240.0));
      Color chevronColor = Color.interpolateColors(AccentUtil.accentIcon(220.0), AccentUtil.accentIcon(255.0), Math.max(open, hv * 0.4F));
      UiTextBatch.text(icons, chevron, box.x() + box.w() - this.s(6.0F) - chevronW, UiTextBatch.centerYText(icons, chevron, boxMid), chevronColor);
      if (interactive) {
         this.hits.add(Hit.select(setting, box));
      }

      float next = rowY + this.s(SELECT_LABEL_H + SELECT_BOX_H + SELECT_GAP);
      if (open > 0.005F) {
         float listY = box.y() + box.h() + this.s(LIST_GAP);
          float fullH = this.listHeight(optionCount);
         float visibleH = (fullH + this.s(LIST_GAP)) * open;
         UiTextBatch.flushFrame();
          this.gui.clip.push(x, listY, w, visibleH);
          int firstHit = this.hits.size();
         Color.globalAlpha(settingsAlpha * Math.min(1.0F, open * 1.4F));
         float slide = (1.0F - open) * this.s(-6.0F);
         float listTop = listY + slide;
          UiTextBatch.rect(box.x(), listTop, box.w(), fullH, r, AccentUtil.surfaceLine(230.0));
          UiTextBatch.rect(box.x() + 1.0F, listTop + 1.0F, box.w() - 2.0F, fullH - 2.0F, r - 1.0F, AccentUtil.dropdown(255.0));

          float optionH = this.s(OPTION_H);
          float checkSize = this.s(CHECK_SIZE - 1.0F);
          for (int i = 0; i < optionCount; i++) {
             String optionLabel = optionLabel(setting, i);
             Object optionKey = optionKey(setting, i);
             boolean selected = optionSelected(setting, i);
             Rect option = new Rect(box.x() + this.s(3.0F), listTop + this.s(OPTION_PAD) + i * optionH, box.w() - this.s(6.0F), optionH);
             boolean optionHovered = interactive && open > 0.9F && option.has(mx, my) && this.contentRect.has(mx, my);
             float ohv = this.hover(optionKey, optionHovered);
            if (optionHovered) {
               this.gui.wantCursor(221188, 3);
            }

            if (ohv > 0.01F || selected) {
                 Color bg = selected ? AccentUtil.accentSurface(255.0)
                    : AccentUtil.dropdownHover(255.0 * ohv);
               UiTextBatch.rect(option.x(), option.y(), option.w(), option.h(), this.s(4.5F), bg);
            }

            float optionMid = option.y() + optionH * 0.5F;
            float shift = this.s(2.0F) * ohv;
              Color textColor = selected ? AccentUtil.accentText(255.0) : AccentUtil.textSecondary(255.0);
             float optionTextX = option.x() + this.s(6.0F) + shift;
             optionTextX += this.drawAppearanceSwatch(setting,
                optionKey instanceof Value value ? value.getValue() : optionLabel, optionTextX, optionMid);
             float optionTextMax = option.x() + option.w() - checkSize - this.s(8.0F) - optionTextX;
             UiTextBatch.text(valueFont, this.fit(valueFont, optionLabel, optionTextMax), optionTextX, UiTextBatch.centerYCap(valueFont, optionMid), textColor);
            if (selected && !multi) {
               UiTextBatch.text(icons, GLYPH_CHECK, option.x() + option.w() - chevronW - this.s(4.0F), UiTextBatch.centerYText(icons, GLYPH_CHECK, optionMid), AccentUtil.accentIcon(255.0));
            }

             if (multi) {
                Glow glow = (Glow)optionKey;
               this.drawCheckbox(option.x() + option.w() - this.s(5.0F) - checkSize, optionMid - checkSize * 0.5F, checkSize, this.checkProgress(glow), ohv);
               if (interactive && open > 0.9F) {
                  this.hits.add(Hit.glow(glow, option));
               }
             } else {
                if (interactive && open > 0.9F) {
                   this.hits.add(Hit.option((ColorMode)setting, ((Value)optionKey).getValue(), option));
               }
            }
         }

         Color.globalAlpha(settingsAlpha);
          this.clipHits(firstHit);
          this.gui.clip.pop();
         next += (fullH + this.s(LIST_GAP)) * open;
      }

      return next;
   }

   private float drawAppearanceSwatch(Setting<?> setting, String value, float x, float centerY) {
       Color primary;
        if (setting == ThemeManager.themeSetting()) {
           Theme theme = null;
          for (Theme candidate : ThemeManager.THEMES) {
             if (theme != null) break;
             if (candidate.name().equals(value)) {
               theme = candidate;
               break;
            }
         }
          if (theme == null) {
            return 0.0F;
          }
          primary = AccentUtil.of(theme.primary(), 255.0);
       } else if (setting == ThemeManager.backgroundSetting()) {
          primary = switch (value) {
             case "Белый" -> AccentUtil.lightBackground(255.0);
             case "Чёрный" -> AccentUtil.darkBackground(255.0);
            default -> AccentUtil.accent(110.0);
         };
       } else {
         return 0.0F;
      }

      float size = this.s(10.0F);
      float y = centerY - size * 0.5F;
      UiTextBatch.rect(x - 1.0F, y - 1.0F, size + 2.0F, size + 2.0F, this.s(4.0F), AccentUtil.surfaceLine(240.0));
       UiTextBatch.rect(x, y, size, size, this.s(3.0F), primary);
      return size + this.s(7.0F);
   }

   private float checkProgress(Glow glow) {
      return this.state(glow, Boolean.TRUE.equals(glow.getValue()));
   }

   private void drawCheckbox(float x, float y, float size, float t, float hover) {
      float r = this.s(3.5F);
      Color border = Color.interpolateColors(AccentUtil.highlight(30 + Math.round(30.0F * hover)), AccentUtil.accent(255.0), t);
      UiTextBatch.rect(x, y, size, size, r, border);
      UiTextBatch.rect(x + 1.0F, y + 1.0F, size - 2.0F, size - 2.0F, Math.max(0.5F, r - 1.0F), AccentUtil.surface2(255.0));

      if (t > 0.02F) {
         // Включённый чекбокс закрашивается: заливка растёт из центра.
         float fill = (size - 2.0F) * t;
         float offset = (size - fill) * 0.5F;
         UiTextBatch.rect(x + offset, y + offset, fill, fill, Math.max(0.5F, (r - 1.0F) * t), AccentUtil.accent(255.0 * t));
      }
   }

   private void drawSwitch(float x, float y, float w, float h, float t, float hover) {
      t = Math.clamp(t, 0.0F, 1.0F);
       Color track = Color.interpolateColors(Color.interpolateColors(AccentUtil.surface2(255.0), AccentUtil.surfaceHover(255.0), hover), AccentUtil.accent(255.0), t);
      UiTextBatch.rect(x, y, w, h, h * 0.5F, track);
      float inset = this.s(2.0F);
      float knob = h - inset * 2.0F;
       float knobX = x + inset + (w - knob - inset * 2.0F) * t;
       UiTextBatch.rect(knobX, y + inset, knob, knob, knob * 0.5F, Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.textOnAccent(255.0), t));
   }

   // ---- data --------------------------------------------------------------

    private static String categoryLabel(Category category) {
       return category == Category.Themes ? "Themes" : category.name();
   }

   private List<Module> modulesOf(Category value) {
      List<Module> result = new ArrayList<>();

      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         if (!module.hidden && module.getInfo().category() == value) {
            result.add(module);
         }
      }

      result.sort((a, b) -> a.getInfo().displayName().compareToIgnoreCase(b.getInfo().displayName()));
      return result;
   }

   private List<Module> listModules() {
       String query = this.search.toString().trim().toLowerCase(Locale.ROOT);
       List<Module> source = Templar.getInstance().getModuleManager().getModules();
       boolean invalidated = source != this.moduleSource || source.size() != this.cachedModuleCount
          || !query.equals(this.cachedQuery) || this.category != this.cachedCategory;
       if (!invalidated) {
          for (Module module : source) {
             if (!this.cachedHiddenStates.containsKey(module)
                || Boolean.TRUE.equals(this.cachedHiddenStates.get(module)) != module.hidden) {
                invalidated = true;
                break;
             }
          }
       }

       if (!invalidated) {
          return this.cachedModules;
       }

       List<Module> result = new ArrayList<>();
       for (Module module : source) {
          if (module.hidden) continue;
          if (query.isEmpty() ? module.getInfo().category() == this.category
              : module.getInfo().displayName().toLowerCase(Locale.ROOT).contains(query)) {
             result.add(module);
          }
       }
       result.sort((a, b) -> a.getInfo().displayName().compareToIgnoreCase(b.getInfo().displayName()));

       this.moduleSource = source;
       this.cachedModuleCount = source.size();
       this.cachedQuery = query;
       this.cachedCategory = this.category;
       this.cachedModules = result;
       this.cachedHiddenStates.clear();
       for (Module module : source) {
          this.cachedHiddenStates.put(module, module.hidden);
       }
       return this.cachedModules;
   }

   private String fit(Font font, String text, float maxWidth) {
       if (maxWidth <= 0.0F) {
          return "";
       }

       if (font.getTextWidth(text) <= maxWidth) {
          return text;
       }

       int low = 0;
       int high = text.codePointCount(0, text.length());
       while (low < high) {
          int middle = (low + high + 1) >>> 1;
          int end = text.offsetByCodePoints(0, middle);
          String candidate = text.substring(0, end).stripTrailing() + "...";
          if (font.getTextWidth(candidate) <= maxWidth) {
             low = middle;
          } else {
             high = middle - 1;
          }
       }

       return low == 0 ? "" : text.substring(0, text.offsetByCodePoints(0, low)).stripTrailing() + "...";
   }

   private String formatSize(Size size, float value) {
       java.math.BigDecimal increment = new java.math.BigDecimal(Float.toString(size.getIncrement())).stripTrailingZeros();
       int places = Math.clamp(increment.scale(), 0, 4);
       return java.math.BigDecimal.valueOf(value).setScale(places, java.math.RoundingMode.HALF_UP).toPlainString();
   }

   // ---- input -------------------------------------------------------------

   private void clipHits(int first) {
      ClickGuiClip.Bounds clip = this.gui.clip.current();
      if (clip == null) return;
      for (int i = first; i < this.hits.size(); i++) {
         Hit hit = this.hits.get(i);
         float left = Math.max(hit.rect.x(), clip.x()), top = Math.max(hit.rect.y(), clip.y());
         hit.rect = new Rect(left, top,
            Math.max(0, Math.min(hit.rect.x() + hit.rect.w(), clip.x() + clip.w()) - left),
            Math.max(0, Math.min(hit.rect.y() + hit.rect.h(), clip.y() + clip.h()) - top));
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mx = mc.mouseHandler.xpos();
      double my = mc.mouseHandler.ypos();

       if (this.gui.bindWindowAnimation.getValue() > 0.001) {
          if (this.gui.componentBindWindows.clickControl(event, mx, my)) return true;
          if (this.gui.bindingTarget != null) {
            this.gui.bindingTarget.bind().setKey(event.button());
            this.gui.bindingTarget = null;
            return true;
         }

         if (this.gui.bindingModule != null) {
            this.gui.bindingModule.getBind().setKey(event.button());
            this.gui.bindingModule = null;
            return true;
         }
      }

      if (this.gui.bindWindowAnimation.getValue() > 0.001 && this.gui.componentBindWindows.clickModuleBind(event, mx, my)) {
         return true;
      }

      if (this.gui.swapWindowOpen && this.gui.componentUtilityWindows.clickSwap(event, mx, my)) {
         return true;
      }

      if (this.gui.pickerAnimation.getValue() > 0.001F && this.gui.componentColorPicker.mouseClicked(event, mx, my)) {
         return true;
      }

      if (this.gui.binding != null) {
         this.gui.binding.getValue().setKey(event.button());
         this.gui.binding = null;
         return true;
      }

       if (this.pendingCategory != null && this.contentRect.has(mx, my)) return true;
       if (this.category == Category.Cosmetics) {
          if (this.contentRect.has(mx, my) || this.cosmeticsPanel.containsSearch(mx, my)) {
            return this.cosmeticsPanel.mouseClicked(event, doubleClick);
         }
          this.cosmeticsPanel.deactivate();
       }

        if (this.category != Category.Cosmetics && event.button() == 0 && this.viewportScroll.press(mx, my)) {
          this.scroll = this.scrollTarget = -this.viewportScroll.drag(my);
          return true;
       }

      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit hit = this.hits.get(i);
         if (!hit.rect.has(mx, my)) {
            continue;
         }

         boolean inContent = hit.kind != Kind.CATEGORY && hit.kind != Kind.SEARCH;
         if (inContent && this.pendingCategory != null) continue;
         if (inContent && !this.contentRect.has(mx, my)) {
            continue;
         }

         this.handleHit(hit, event.button(), mx, my);
         return true;
      }

      this.searchFocused = false;
      if (!this.windowRect.has(mx, my) && event.button() == 0) {
         this.gui.onClose();
         return true;
      }

      return false;
   }

   private void handleHit(Hit hit, int button, double mx, double my) {
      if (hit.kind != Kind.SEARCH) {
         this.searchFocused = false;
      }

      switch (hit.kind) {
         case CATEGORY -> {
            if (hit.category == Category.Cosmetics && button == 1) {
                  CosmeticsMenu menu = Templar.getInstance().getModuleManager().find(CosmeticsMenu.class);
                  if (menu != null) {
                     this.gui.openBindWindow(menu);
                     this.gui.bindWindowAnimation.animate(1.0);
                  }
               return;
            }

            this.requestCategory(hit.category);
         }
         case MODULE_TOGGLE -> {
            if (button == 0) {
               hit.module.setEnabled(!hit.module.isEnabled());
            }
         }
          case MODULE_EXPAND -> {
             if (button == 0) {
                if (!this.openModules.remove(hit.module)) {
                   this.openModules.add(hit.module);
                }
                this.expandAnim(hit.module).animate(this.openModules.contains(hit.module));
             } else if (button == 2) {
               this.gui.openBindWindow(hit.module);
               this.gui.bindWindowAnimation.animate(1.0);
            }
         }
          case SEARCH -> this.searchFocused = true;
          case ACTION -> {
             if (button == 0 && hit.setting.isVisible()) ((OpenLoader)hit.setting).press();
          }
         case GLOW -> {
            if (button == 0) {
               hit.glow.setValue(!hit.glow.getValue());
            }
         }
         case SELECT -> {
            if (button == 0 || button == 1) {
               if (!this.openSelects.remove(hit.setting)) {
                  this.openSelects.add(hit.setting);
               }
            }
         }
         case OPTION -> {
            if (button == 0) {
               hit.mode.setValue(hit.option);
               this.openSelects.remove(hit.mode);
            }
         }
         case SLIDER -> {
            if (button == 0) {
               this.draggingSlider = hit.size;
               this.sliderTrackX = hit.rect.x() + 2.0F;
               this.sliderTrackW = Math.max(1.0F, hit.rect.w() - 4.0F);
               this.applySlider(hit.size, mx);
            }
         }
          case MULTIPOINTS -> {
             MultipointEditor editor = this.multipointEditors.get((Multipoints)hit.setting);
             editor.click(mx, mc.mouseHandler.ypos(), button);
             if (button == 0) this.draggingPoints = editor;
          }
          case SWAP_KEY -> this.gui.binding = hit.swapKey;
          case CUSTOM_COLOR -> this.gui.openColorPicker(hit.customColor, (float)mx, (float)my);
          case ARROW_CLEAR -> {
             if (button == 0) hit.arrow.setValue(null);
          }
          case ARROW_ADD -> {
             if (button == 0 && mc.player != null) {
                mc.gui.setScreen(new InventoryScreen(mc.player));
                this.gui.stackWaiting = hit.arrow;
             }
          }
          case ARROW_ITEM -> {
             if (button == 0) hit.arrow.setValue(hit.stack);
          }
          case ARROW_REMOVE -> {
             if (button == 0) hit.arrow.removeStack(hit.stack);
          }
          default -> {
         }
      }
   }

   private void applySlider(Size size, double mx) {
      float fraction = Math.clamp((float)((mx - this.sliderTrackX) / this.sliderTrackW), 0.0F, 1.0F);
      size.setValue(size.normalize(size.getMin() + (size.getMax() - size.getMin()) * fraction));
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
       if (this.viewportScroll.dragging()) {
          this.scroll = this.scrollTarget = -this.viewportScroll.drag(mc.mouseHandler.ypos());
          return true;
       }
      if (this.gui.pickerDragWindow || this.gui.pickerDragSv || this.gui.pickerDragHue) {
         return true;
      }
      if (this.category == Category.Cosmetics && this.cosmeticsPanel.mouseDragged(event, dx, dy)) {
         return true;
      }
      if (this.draggingPoints != null) {
         this.draggingPoints.drag(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
         return true;
      }
      if (this.draggingSlider != null) {
         this.applySlider(this.draggingSlider, mc.mouseHandler.xpos());
         return true;
      }

      return false;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
       boolean was = this.draggingSlider != null || this.draggingPoints != null || this.viewportScroll.dragging();
      if (this.category == Category.Cosmetics) {
         was |= this.cosmeticsPanel.mouseReleased(event);
      }
      was |= this.gui.pickerDragWindow || this.gui.pickerDragSv || this.gui.pickerDragHue;
      this.gui.pickerDragWindow = false;
      this.gui.pickerDragSv = false;
      this.gui.pickerDragHue = false;
      this.cancelDragging();
      return was;
   }

   public void cancelDragging() {
       this.viewportScroll.release();
      this.cosmeticsPanel.cancelDragging();
      if (this.draggingPoints != null) this.draggingPoints.release();
      this.draggingPoints = null;
      this.draggingSlider = null;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (this.draggingPoints != null) return true;
      if (this.gui.bindWindowAnimation.getValue() > 0.001) {
         return true;
      }

      if (this.category == Category.Cosmetics && this.cosmeticsPanel.contains(mc.mouseHandler.xpos(), mc.mouseHandler.ypos())) {
         return this.cosmeticsPanel.mouseScrolled(mouseX, mouseY, horizontal, vertical);
      }
      if (!this.contentRect.has(mc.mouseHandler.xpos(), mc.mouseHandler.ypos())) {
         return false;
      }

      this.scrollTarget = Math.clamp(this.scrollTarget + (float)vertical * this.s(48.0F), -this.scrollRange, 0.0F);
      return true;
   }

   private void onSearchChanged() {
      this.scroll = 0.0F;
      this.scrollTarget = 0.0F;
      this.restartAppear();
   }

   public boolean charTyped(CharacterEvent event) {
       if (this.gui.bindWindowAnimation.getValue() > 0.001) {
          if (this.gui.sliderBindField.focused && this.gui.bindingTarget == null && this.gui.bindingModule == null) {
             this.gui.sliderBindField.typeText(event.codepointAsString());
          }
          return true;
       }
      if (this.category == Category.Cosmetics) {
         return this.cosmeticsPanel.charTyped(event);
      }
      if (this.gui.binding != null) {
         return true;
      }
      if (!this.searchFocused) {
         return false;
      }

      String text = event.codepointAsString();
      if (text.length() != 1 || text.charAt(0) < ' ') {
         return true;
      }

      this.search.append(text);
      this.onSearchChanged();
      return true;
   }

   public boolean keyPressed(KeyEvent event) {
       if (this.gui.bindWindowAnimation.getValue() > 0.001) {
          if (this.gui.sliderBindField.focused && this.gui.bindingTarget == null && this.gui.bindingModule == null) {
             if (event.key() == 256 || event.key() == 257 || event.key() == 335) this.gui.commitSliderBindValue();
             else this.gui.sliderBindField.keyPressed(event.key());
             return true;
          }
         if (this.gui.bindingTarget != null) {
            if (event.key() == 256) {
               this.gui.bindingTarget = null;
            } else {
               this.gui.bindingTarget.bind().setKey(event.key() == 261 ? -1 : event.key());
               this.gui.bindingTarget = null;
            }

            return true;
         }

         if (this.gui.bindingModule != null) {
            if (event.key() == 256) {
               this.gui.bindingModule = null;
            } else if (event.key() == 261) {
               this.gui.bindingModule.getBind().setKey(-1);
               this.gui.bindingModule = null;
            } else {
               this.gui.bindingModule.getBind().setKey(event.key());
               this.gui.bindingModule = null;
            }

            return true;
         }

         if (event.key() == 256) {
            this.gui.closeBindWindow();
         }

         return true;
      }

      if (this.gui.swapWindowOpen && event.key() == 256) {
         this.gui.closeSwapWindow();
         return true;
      }

      if (this.gui.binding != null) {
         if (event.key() == 256) {
            this.gui.binding = null;
         } else {
            this.gui.binding.getValue().setKey(event.key() == 261 ? -1 : event.key());
            this.gui.binding = null;
         }
         return true;
      }

      if (this.gui.pickerAnimation.getValue() > 0.001F && event.key() == 256) {
         this.gui.closeColorPicker();
         return true;
      }

      if (this.category == Category.Cosmetics) {
         return this.cosmeticsPanel.keyPressed(event) || this.gui.baseKeyPressed(event);
      }

      if (this.searchFocused) {
         if (event.key() == 259 && !this.search.isEmpty()) {
            this.search.deleteCharAt(this.search.length() - 1);
            this.onSearchChanged();
            return true;
         }

         if (event.key() == 256 || event.key() == 257 || event.key() == 335) {
            this.searchFocused = false;
            if (event.key() == 256 && !this.search.isEmpty()) {
               this.search.setLength(0);
               this.onSearchChanged();
            }

            return true;
         }

         return false;
      }

      // Ctrl+F — сразу в поиск.
      if (event.key() == 70 && (event.modifiers() & 2) != 0) {
         this.searchFocused = true;
         return true;
      }

      if (event.key() == 256) {
         if (!this.openSelects.isEmpty()) {
            this.openSelects.clear();
            return true;
         }

         this.gui.onClose();
         return true;
      }

      return this.gui.baseKeyPressed(event);
   }
}
