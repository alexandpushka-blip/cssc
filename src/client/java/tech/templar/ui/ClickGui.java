package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.base.setting.ActionType;
import tech.templar.base.setting.Bind;
import tech.templar.base.setting.BindText;
import tech.templar.base.setting.BindingTarget;
import tech.templar.base.module.Category;
import tech.templar.render.core.Color;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.EventPhase;
import tech.templar.base.event.Listener;
import tech.templar.base.module.Module;
import tech.templar.features.module.cosmetics.CosmeticsMenu;
import tech.templar.base.event.Move;
import tech.templar.base.event.Packet;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.event.Click;
import tech.templar.base.event.GetBindEvent;
import tech.templar.base.event.RenderOverlayPostEvent;
import tech.templar.render.BlurAware;
import tech.templar.render.Camera;
import tech.templar.render.CustomColor;
import tech.templar.render.Font;
import tech.templar.render.OnRenderUtil;
import tech.templar.render.UiTextBatch;
import tech.templar.base.setting.CategoryAnimations;
import tech.templar.base.setting.ComponentBindWindows;
import tech.templar.base.setting.RandomizeSelectedSettingsUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.render.UiAnimation;
import tech.templar.util.render.GetKeyUtil;
import tech.templar.util.combat.Arrow;
import tech.templar.util.math.Easing;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.Expansion;
import tech.templar.util.render.Iterator;
import tech.templar.util.ui.Message;
import tech.templar.util.render.SearchField;
import tech.templar.util.player.SwapKey;
import tech.templar.util.text.Texts;

import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.mojang.blaze3d.systems.RenderSystem;
import com.ferra13671.gltextureutils.atlas.TextureBorder;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4d;
import org.joml.Vector4f;
import org.jspecify.annotations.NonNull;
import org.lwjgl.glfw.GLFW;
import tech.templar.Templar;

public class ClickGui extends net.minecraft.client.gui.screens.Screen implements Listener, BlurAware {
   public final Bind bind = new Bind(344, ActionType.TOGGLE);
   public final ComponentContentRenderer componentContentRenderer = new ComponentContentRenderer(this);
   public final ComponentScrollController componentScrollController = new ComponentScrollController(this);
   public final ComponentUtilityWindows componentUtilityWindows = new ComponentUtilityWindows(this);
   public final ComponentBindWindows componentBindWindows = new ComponentBindWindows(this);
   public final ComponentColorPicker componentColorPicker = new ComponentColorPicker(this);
   public final ComponentInput componentInput = new ComponentInput(this);
   public final ClickGuiClip clip = new ClickGuiClip(this);
   public final TemplarMenuLayout menuLayout = new TemplarMenuLayout(this);
   public static final float TEXT_FADE_WIDTH = 14.0F;
   public static final float HEADER_SEARCH_SHIFT = -20.0F;
   public static final float HEADER_GEAR_CLOSED_SHIFT = 20.0F;
   public static final float HEADER_GEAR_OPEN_SHIFT = 66.0F;
   public static final String[] SWAP_MODES = new String[]{"Grim", "Ground"};
   public static final float SWAP_WINDOW_WIDTH = 260.0F;
   public static final float SWAP_WINDOW_HEIGHT = 94.0F;
   public static final Category[] RANDOMIZER_CATEGORIES = new Category[]{Category.Combat, Category.Movement, Category.Visuals, Category.Player, Category.Misc};
   public static final float RANDOMIZER_WINDOW_WIDTH = 392.0F;
   public static final float RANDOMIZER_WINDOW_HEIGHT = 163.0F;
   public static final TextureBorder FULL_UV = new TextureBorder(0.0F, 0.0F, 1.0F, 1.0F);
   public static final Vector4d CONTENT_CORNERS = new Vector4d(0.0, 0.0, 12.0, 0.0);
   public final LinkedHashMap<Category, CategoryAnimations> categoryes = new LinkedHashMap<>();
   public final LinkedHashMap<Module, Animation> hoveredAnimation = new LinkedHashMap<>();
   public final IdentityHashMap<Module, Expansion> moduleExpansions = new IdentityHashMap<>();
   public static final long BRAND_PARTICLE_DURATION_MS = 1666L;
   public long brandParticleTimer = System.currentTimeMillis();
   public long brandParticleDelay = 100L;
   private ClientLevel openedLevel;
   private LocalPlayer openedPlayer;
   private boolean closingToGame;
   private boolean cosmeticsOpenRequested;
   public Category currCategory = Category.Combat;
   public Category categoryToChange = Category.Combat;
   public Size dragging;
   public Size editingSlider;
   public final StringBuilder sliderInput = new StringBuilder();
   public Message editingString;
   public final HashMap<Integer, Long> cursorHandles = new HashMap<>();
   public int cursorShape = 221185;
   public int cursorPriority;
   public int appliedCursor = -1;
   public static final int BIND_MODAL_CURSOR_PRIORITY = 10;
   public static final int BIND_MODAL_ACTION_CURSOR_PRIORITY = 11;
   public SwapKey binding;
   public final HashMap<Object, Long> modeClickPops = new HashMap<>();
   public Module bindingModule;
   public Module bindWindowModule;
   public BindingTarget bindingTarget;
   public BindingTarget bindWindowTarget;
   public final SearchField sliderBindField = new SearchField(16, false, false, true);
   public final Animation animation = UiAnimation.create(220L);
   public boolean guiTransformActive;
   public boolean guiWorldTransformActive;
   public final Matrix4f guiWorldTransform = new Matrix4f();
   public float guiCloseDetailsProgress = 1.0F;
   public Vec3 guiWorldCenter;
   public Vec3 guiWorldHalfRight;
   public Vec3 guiWorldHalfUp;
   public final Animation searchAnimation = UiAnimation.create(180L);
   public final Animation searchHoveredAnimation = UiAnimation.create(150L);
   public final Animation closeHoveredAnimation = UiAnimation.create(150L);
   public final Animation prevCategoryChangeAnimation = UiAnimation.create(180L);
   public final Animation categoryChangeAnimation = UiAnimation.create(180L);
   public final Animation bindingAnimation = UiAnimation.create(180L);
   public final Animation bindWindowAnimation = UiAnimation.create(200L);
   public final Animation swapWindowAnimation = UiAnimation.create(200L);
   public final Animation randomizerWindowAnimation = UiAnimation.create(200L);
   public final Animation gearHoveredAnimation = UiAnimation.create(150L);
   public final Animation wandHoveredAnimation = UiAnimation.create(150L);
   public final Animation swapCloseAnimation = UiAnimation.create(150L);
   public final Animation randomizerCloseAnimation = UiAnimation.create(150L);
   public final Animation randomizerRunAnimation = UiAnimation.create(180L);
   public final Animation randomizerSensibleAnimation = UiAnimation.create(180L);
   public final Animation[] swapModeAnimations = buildSwapModeAnimations();
   public final LinkedHashMap<Category, Animation> randomizerCategoryAnimations = new LinkedHashMap<>();
   public final EnumSet<Category> randomizerCategories = EnumSet.noneOf(Category.class);
   public boolean swapWindowOpen;
   public boolean randomizerWindowOpen;
   public boolean randomizerSensible = true;
   public int lastRandomizedSettings = -1;
   public final Animation scroll = UiAnimation.create(180L);
   public float macrosScroll;
   public float accountsScroll;
   public final MacroPanel macroPanel = new MacroPanel();
   public final AccountsView accountsPanel = new AccountsView(() -> {});
   public Vec2 columns;
   public final SearchField searchField = new SearchField(24, false, false);
   public boolean clicked;
   public boolean searching;
   public boolean scrollDragging;
   public float scrollDragOffset;
   public float scrollTrackX;
   public float scrollThumbY;
   public float scrollThumbHeight;
   public float scrollListY;
   public float scrollListHeight;
   public float scrollHover;
   public Arrow stackWaiting;
   public final IdentityHashMap<Arrow, IdentityHashMap<ItemStack, Animation>> stackRemoveAnimations = new IdentityHashMap<>();
   public final BindText bindText = new BindText(List.of("...", "..."), 85);
   public static final float PICKER_WIDTH = 170.0F;
   public static final float PICKER_HEIGHT = 198.0F;
   public static final float PICKER_SV = 130.0F;
   public CustomColor pickerSetting;
   public float pickerX;
   public float pickerY;
   public float[] pickerHsb = new float[]{0.0F, 0.0F, 0.0F};
   public boolean pickerDragWindow;
   public boolean pickerDragSv;
   public boolean pickerDragHue;
   public float pickerDragOffX;
   public float pickerDragOffY;
   public final Animation pickerAnimation = UiAnimation.create(200L);
   public final Animation pickerCopyHover = UiAnimation.create(150L);
   public final Animation pickerPasteHover = UiAnimation.create(150L);
   public final Animation pickerRandomHover = UiAnimation.create(150L);
   public final Animation pickerCopyFlash = UiAnimation.create(220L);
   public final Animation closeAnimation = UiAnimation.create(150L);
   public final Animation pencil_NO_NE_CASE_Animation = UiAnimation.create(150L);
   public final Animation trashAnimation = UiAnimation.create(150L);
   public final Animation toggleBindAnimation = UiAnimation.create(150L);
   public final Animation holdBindAnimation = UiAnimation.create(150L);
   public final Animation eyeAnimation = UiAnimation.create(150L);
   public final Animation sliderBindFieldAnimation = UiAnimation.create(180L);

   public boolean baseMouseScrolled(double hui, double hui2, double hui3, double hui4) {
      return super.mouseScrolled(hui, hui2, hui3, hui4);
   }

   public boolean baseCharTyped(CharacterEvent event) {
      return super.charTyped(event);
   }

   public boolean baseMouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
      return super.mouseClicked(event, doubleClick);
   }

   public boolean baseKeyPressed(KeyEvent event) {
      return super.keyPressed(event);
   }

   public boolean baseMouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
      return super.mouseDragged(event, dx, dy);
   }

   public boolean baseMouseReleased(@NonNull MouseButtonEvent event) {
      return super.mouseReleased(event);
   }

   public static float categoryEntryTop(Category category, float y, float height) {
      return switch (category) {
         case Macros -> y + height - 80.0F;
         case Accounts -> y + height - 120.0F;
         default -> y + 57.0F + category.ordinal() * 40;
      };
   }

   public ClickGui() {
      super(ClientText.component("пр"));
      EventBus.register(this);

      for (Category category : Category.values()) {
         if (category != Category.Macros && category != Category.Accounts) {
            this.categoryes.put(category, new CategoryAnimations());
         }
      }

      for (Category category : RANDOMIZER_CATEGORIES) {
         this.randomizerCategories.add(category);
         this.randomizerCategoryAnimations.put(category, UiAnimation.create(180L));
      }

      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         this.hoveredAnimation.put(module, UiAnimation.create(150L));
         this.moduleExpansions.put(module, new Expansion());
      }

   }

   public Bind getBind() {
      return this.bind;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   public void open(net.minecraft.client.gui.screens.Screen parent) {
      if (parent == null) {
         this.open();
      }
   }

   public boolean hasGameSession() {
      var connection = mc.getConnection();
      return mc.level != null && mc.player != null && mc.player.level() == mc.level
         && mc.gui.overlay() == null && connection != null && connection.hasClientLoaded()
         && connection.isAcceptingMessages() && connection.getConnection().isConnected();
   }

   public boolean canOpen() {
      return mc.gui.screen() == null && this.hasGameSession();
   }

   public boolean open() {
      if (!this.canOpen()) {
         return false;
      }
      mc.gui.setScreen(this);
      return mc.gui.screen() == this;
   }

   public boolean openCategory(Category category) {
      if (!this.hasGameSession() || mc.gui.screen() != this && !this.open()) {
         return false;
      }
      this.menuLayout.selectCategory(category);
      return true;
   }

   public boolean openCosmeticsFromMenu() {
      this.cosmeticsOpenRequested = this.openCategory(Category.Cosmetics);
      return this.cosmeticsOpenRequested;
   }

   public boolean consumeCosmeticsOpenRequest() {
      boolean requested = this.cosmeticsOpenRequested;
      this.cosmeticsOpenRequested = false;
      return requested;
   }

   @Override
   protected void init() {
      super.init();
      this.openedLevel = mc.level;
      this.openedPlayer = mc.player;
      this.animation.animate(1.0);
   }

   public boolean isRenderActive() {
      return this.hasGameSession() && (mc.gui.screen() == this
         || mc.gui.screen() == null && this.animation.getValue() > 0.001);
   }

   public void onClose() {
      if (mc.gui.screen() != this || !this.hasGameSession()) {
         this.closeImmediately();
         return;
      }
      this.closingToGame = true;
      this.animation.animate(0.0);
      try {
         mc.gui.setScreen(null);
      } finally {
         this.closingToGame = false;
      }
   }

   public void removed() {
      this.menuLayout.closed();
      if (!this.closingToGame) {
         this.resetGuiState();
      }
      super.removed();
   }

   private void resetGuiState() {
      this.cancelDragging();
      this.animation.setValue(0.0);
      this.bindWindowAnimation.setValue(0.0);
      this.swapWindowAnimation.setValue(0.0);
      this.randomizerWindowAnimation.setValue(0.0);
      this.pickerAnimation.setValue(0.0);
      this.swapWindowOpen = false;
      this.randomizerWindowOpen = false;
      this.binding = null;
      this.bindingModule = null;
      this.bindingTarget = null;
      this.bindWindowModule = null;
      this.bindWindowTarget = null;
      this.editingString = null;
      this.editingSlider = null;
      this.pickerSetting = null;
      this.searchField.unfocus();
      this.sliderBindField.unfocus();
      this.openedLevel = null;
      this.openedPlayer = null;
      this.cosmeticsOpenRequested = false;
   }

   public void closeImmediately() {
      this.stackWaiting = null;
      this.menuLayout.closed();
      this.resetGuiState();
      if (mc.gui.screen() == this) {
         mc.gui.setScreen(null);
      }
   }

   public boolean isTextInputFocused() {
      return this.menuLayout.isTextInputFocused() || this.searchField.focused || this.sliderBindField.focused;
   }

   public void cancelDragging() {
      this.menuLayout.cancelDragging();
      this.dragging = null;
      this.scrollDragging = false;
      if (this.pickerDragSv || this.pickerDragHue) {
      }

      this.pickerDragWindow = false;
      this.pickerDragSv = false;
      this.pickerDragHue = false;
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      if (this.hasGameSession()) {
         this.menuLayout.extractPreview(graphics, delta);
      } else {
         this.closeImmediately();
      }
   }

   public static Animation[] buildSwapModeAnimations() {
      Animation[] animations = new Animation[SWAP_MODES.length];

      for (int i = 0; i < animations.length; i++) {
         animations[i] = UiAnimation.create(180L);
      }

      return animations;
   }

   public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
   }

   @Override
   public void onEvent(Event event) {
      if (!this.hasGameSession() || this.openedLevel != null && this.openedLevel != mc.level
         || this.openedPlayer != null && this.openedPlayer != mc.player) {
         this.closeImmediately();
         return;
      }
      if (event instanceof GetBindEvent e
         && this.bind.getKey() != -1
         && e.getBind().getKey() == this.bind.getKey()
         && e.getBind().getActionType() == this.bind.getActionType()) {
         if (mc.gui.screen() == this) {
             this.onClose();
          } else {
            this.open();
          }
          return;
       }

      if (event instanceof GetBindEvent e && (mc.gui.screen() == null || mc.gui.screen() == this)) {
         CosmeticsMenu menu = Templar.getInstance().getModuleManager().find(CosmeticsMenu.class);
         int key = e.getBind().getKey();
         if (menu != null && key != -1 && key != GLFW.GLFW_KEY_LEFT_ALT && key != GLFW.GLFW_KEY_RIGHT_ALT
            && key == menu.getBind().getKey()) {
            if (this.consumeCosmeticsOpenRequest()) {
               return;
            }
            if (menu.getBind().getActionType() == ActionType.HOLD) {
               if (e.getBind().getActionType() == ActionType.TOGGLE && !this.isTextInputFocused()) {
                  menu.setEnabled(true);
                  this.consumeCosmeticsOpenRequest();
               } else if (e.getBind().getActionType() == ActionType.HOLD
                  && mc.gui.screen() == this && this.menuLayout.category == Category.Cosmetics) {
                  menu.setEnabled(false);
                  this.onClose();
               }
            } else if (e.getBind().getActionType() == ActionType.TOGGLE && !this.isTextInputFocused()) {
               if (mc.gui.screen() == this && this.menuLayout.category == Category.Cosmetics) {
                  menu.setEnabled(false);
                  this.onClose();
               } else {
                  menu.setEnabled(!menu.isEnabled());
                  this.consumeCosmeticsOpenRequest();
               }
            }
         }
      }

      if (event instanceof Click e && e.getType() == EventPhase.PRE && this.stackWaiting != null) {
         int slot = e.getSlot();
         if (slot >= 0 && slot <= 45) {
            if (slot >= 36 && slot <= 44) {
               slot -= 36;
            }

            ItemStack item = mc.player.getInventory().getItem(slot);
            if (!item.isEmpty()) {
               this.stackWaiting.addStack(item);
               ItemStack selectedStack = this.stackWaiting.findByItemNameAndAttributes(item);
               this.stackWaiting.setValue(selectedStack != null ? selectedStack : item);
               this.stackWaiting.ensureClonedSettings(selectedStack);
            }

            this.stackWaiting = null;
            mc.player.clientSideCloseContainer();
            e.cancel();
         }
      }

      if (event instanceof Packet e && this.stackWaiting != null && e.getPacket() instanceof ServerboundContainerClosePacket) {
         this.stackWaiting = null;
      }

      if (event instanceof RenderOverlayPostEvent && this.isRenderActive()) {
         this.renderGui();
      }

      if (event instanceof Move e && mc.gui.screen() == this && !this.searchField.focused) {
      }

   }

   public float modeClickScale(Object key) {
      Long clicked = this.modeClickPops.get(key);
      if (clicked == null) {
         return 1.0F;
      } else {
         long elapsed = System.currentTimeMillis() - clicked;
         if (elapsed >= 180L) {
            this.modeClickPops.remove(key);
            return 1.0F;
         } else {
            return 1.0F - (float)Math.sin((float)elapsed / 180.0F * Math.PI) * 0.12F;
         }
      }
   }

   public float brandParticleProgress(long now) {
      long elapsed = now - this.brandParticleTimer;
      if (elapsed >= this.brandParticleDelay) {
         this.brandParticleDelay = ThreadLocalRandom.current().nextLong(3555L, 12223L);
         this.brandParticleTimer = now;
         elapsed = 0L;
      }

      return elapsed < 1666L ? (float)elapsed / 1666.0F : -1.0F;
   }

   public static float bounceIn(float value) {
      return 1.0F - bounceOut(1.0F - Mth.clamp(value, 0.0F, 1.0F));
   }

   public static float bounceOut(float value) {
      float n1 = 7.5625F;
      float d1 = 2.75F;
      if (value < 1.0F / d1) {
         return n1 * value * value;
      } else if (value < 2.0F / d1) {
         value -= 1.5F / d1;
         return n1 * value * value + 0.75F;
      } else if (value < 2.5F / d1) {
         value -= 2.25F / d1;
         return n1 * value * value + 0.9375F;
      } else {
         value -= 2.625F / d1;
         return n1 * value * value + 0.984375F;
      }
   }

   public static void pruneStackRemoveAnimations(IdentityHashMap<ItemStack, Animation> animations, Iterable<ItemStack> stacks) {
      java.util.Iterator<ItemStack> iterator = animations.keySet().iterator();

      while (iterator.hasNext()) {
         ItemStack known = iterator.next();
         boolean present = false;

         for (ItemStack stack : stacks) {
            if (stack == known) {
               present = true;
               break;
            }
         }

         if (!present) {
            iterator.remove();
         }
      }
   }

   public List<java.util.Map.Entry<Module, Animation>> orderedModules() {
      List<java.util.Map.Entry<Module, Animation>> entries = new ArrayList<>(this.hoveredAnimation.entrySet());
      entries.sort(Comparator.<java.util.Map.Entry<Module, Animation>, Boolean>comparing(entry -> entry.getKey().isFavorite()).reversed());
      return entries;
   }

   public Expansion expansion(Module module) {
      return this.moduleExpansions.computeIfAbsent(module, ignored -> new Expansion());
   }

   public static boolean placeModuleLeft(int visibleIndex) {
      return (visibleIndex & 1) == 0;
   }

   public boolean isModuleSettingsOpen(Module module) {
      if (module != null && mc.gui.screen() == this) {
         Expansion moduleExpansion = this.moduleExpansions.get(module);
         if (moduleExpansion == null || !moduleExpansion.expanded) {
            return false;
         } else if (this.currCategory != Category.Macros && this.currCategory != Category.Accounts) {
            String query = this.searchField.text();
            boolean queryEmpty = query == null || query.isEmpty();
            boolean matchesQuery = queryEmpty || module.getInfo().displayName().toLowerCase().contains(query.toLowerCase());
            return module.getInfo().category() == this.currCategory || !queryEmpty && matchesQuery;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean hasVisibleSettings(Module module) {
      for (Setting<?> setting : module.getSettings()) {
         if (setting.isVisible()) {
            return true;
         }
      }

      return false;
   }

   public static float settingRevealProgress(float expansion, float rowOffset, float fullHeight) {
      if (fullHeight <= 0.0F) {
         return 0.0F;
      }

      float position = Mth.clamp(Math.max(0.0F, rowOffset) / fullHeight, 0.0F, 1.0F);
      float delay = position * 0.16F;
      float local = Mth.clamp((expansion - delay) / Math.max(0.001F, 1.0F - delay), 0.0F, 1.0F);
      return 1.0F - (float)Math.pow(1.0F - local, 3.0);
   }

   public static String revealedSettingText(String text, float progress) {
      return text != null && !(progress <= 0.015F) ? text : "";
   }

   public float drawSettingLabel(Texts batch, Font font, String typed, float x, float y, float maxWidth, Color color) {
      if (typed != null && !typed.isEmpty() && !(maxWidth <= 1.0F)) {
         float fullW = font.getTextWidth(typed);
         if (fullW <= maxWidth + 0.5F) {
            batch.text(new PickerTitle(typed, x, y).withFont(font).withColor(color));
            return fullW;
         }

         float overflow = fullW - maxWidth;
         float pixelsPerSec = 28.0F;
         float travel = overflow / pixelsPerSec;
         float pause = 0.85F;
         float cycle = travel * 2.0F + pause * 2.0F;
         float t = (float)(System.currentTimeMillis() % (long)(cycle * 1000.0F)) / 1000.0F;
         float offset;
         if (t < pause) {
            offset = 0.0F;
         } else if (t < pause + travel) {
            offset = (t - pause) / travel * overflow;
         } else if (t < pause * 2.0F + travel) {
            offset = overflow;
         } else {
            offset = overflow - (t - pause * 2.0F - travel) / travel * overflow;
         }

         float start = offset;
         float end = offset + maxWidth;
         StringBuilder slice = new StringBuilder();
         float pen = 0.0F;
         float drawX = x;
         boolean started = false;
         int i = 0;

         while (i < typed.length()) {
            int cp = typed.codePointAt(i);
            int n = Character.charCount(cp);
            String g = typed.substring(i, i + n);
            float gw = font.getTextWidth(g);
            float g0 = pen;
            float g1 = pen + gw;
            if (g1 > start && g0 < end) {
               if (!started) {
                  drawX = x - (start - g0);
                  started = true;
               }

               slice.append(g);
            }

            if (g0 >= end) {
               break;
            }

            pen = g1;
            i += n;
         }

         if (slice.isEmpty()) {
            return 0.0F;
         }

         float fadeEnd = x + maxWidth;
         float fadeStart = fadeEnd - 14.0F;
         batch.text(new PickerTitle(slice.toString(), drawX, y).withFont(font).withColor(color).withRightFade(fadeStart, fadeEnd));
         return maxWidth;
      } else {
         return 0.0F;
      }
   }

   public static float favoriteButtonX(float x, float categoryWidth, float width) {
      float cardWidth = width / 2.0F - categoryWidth + 40.0F;
      return x + categoryWidth + 42.0F + cardWidth - 57.0F;
   }

   public static float favoriteButtonY(float y) {
      return y + 67.0F;
   }

   public void startSliderEdit(Size slider) {
      this.editingSlider = slider;
      this.dragging = null;
      this.sliderInput.setLength(0);
      this.sliderInput.append(this.round(slider.getValue(), 2));
   }

   public void commitSliderEdit() {
      if (this.editingSlider != null) {
         try {
            float value = Float.parseFloat(this.sliderInput.toString());
            value = Math.clamp(value, this.editingSlider.getMin(), this.editingSlider.getMax());
            value = Math.round(value / this.editingSlider.getIncrement()) * this.editingSlider.getIncrement();
            this.editingSlider.setValue(value);
         } catch (NumberFormatException numberFormatException) {
         }
      }

      this.editingSlider = null;
   }

   public static float searchTriggerX(float x, float width, float searchIconWidth) {
      return x + width / 2.0F + -20.0F - searchIconWidth / 2.0F - 4.0F;
   }

   public static float searchFieldX(float x, float width, float searchIconWidth, double progress) {
      return (float)(x + width / 2.0F + -20.0F - searchIconWidth / 2.0F + 10.0F - 70.0 * progress);
   }

   public static float searchFieldWidth(double progress) {
      return (float)(140.0 * progress);
   }

   public static float searchCloseX(float x, float width, float searchIconWidth, double progress) {
      return (float)(x + width / 2.0F + -20.0F - searchIconWidth / 2.0F + 56.0 * progress);
   }

   public static float gearButtonX(float x, float width, double searchProgress) {
      float shift = (float)(20.0 + 46.0 * searchProgress);
      return x + width / 2.0F + shift - 12.0F;
   }

   public static float wandButtonX(float x, float width, double searchProgress) {
      return gearButtonX(x, width, searchProgress) + 28.0F;
   }

   public void wantCursor(int shape, int priority) {
      if (priority > this.cursorPriority) {
         this.cursorShape = shape;
         this.cursorPriority = priority;
      }
   }

   public void applyCursor() {
      int shape = this.animation.getValue() < 0.5 ? 221185 : this.cursorShape;
      if (shape != this.appliedCursor) {
         long handle = this.cursorHandles.computeIfAbsent(shape, GLFW::glfwCreateStandardCursor);
         GLFW.glfwSetCursor(mc.getWindow().handle(), handle);
         this.appliedCursor = shape;
      }

      this.cursorShape = 221185;
      this.cursorPriority = 0;
   }

   public void captureWorldGuiAnchor() {
      net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
      Vec3 forward = Vec3.directionFromRotation(camera.xRot(), camera.yRot()).normalize();
      Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0));
      if (right.lengthSqr() < 1.0E-6) {
         right = new Vec3(1.0, 0.0, 0.0);
      }

      right = right.normalize();
      Vec3 up = right.cross(forward).normalize();
      double distance = 3.25;
      double screenHeight = Math.max(1, this.guiScreenHeight());
      double unitsPerPixel = 2.0 * distance / (Math.max(0.2, OnRenderUtil.projectionScaleY()) * screenHeight);
      this.guiWorldCenter = camera.position().add(forward.scale(distance)).add(right.scale(20.0 * unitsPerPixel));
      this.guiWorldHalfRight = right.scale(371.0 * unitsPerPixel);
      this.guiWorldHalfUp = up.scale(222.5 * unitsPerPixel);
   }

   public boolean updateWorldGuiTransform() {
      if (this.guiWorldCenter != null && this.guiWorldHalfRight != null && this.guiWorldHalfUp != null) {
         Vector4f centerClip = OnRenderUtil.worldToClip(this.guiWorldCenter);
         Vector4f rightClip = OnRenderUtil.worldToClip(this.guiWorldCenter.add(this.guiWorldHalfRight));
         Vector4f downClip = OnRenderUtil.worldToClip(this.guiWorldCenter.subtract(this.guiWorldHalfUp));
         if (validWorldGuiClip(centerClip) && validWorldGuiClip(rightClip) && validWorldGuiClip(downClip)) {
            float screenWidth = this.guiScreenWidth();
            float screenHeight = this.guiScreenHeight();
            float centerXH = (centerClip.x + centerClip.w) * 0.5F * screenWidth;
            float centerYH = (centerClip.w - centerClip.y) * 0.5F * screenHeight;
            float rightXH = (rightClip.x + rightClip.w) * 0.5F * screenWidth;
            float rightYH = (rightClip.w - rightClip.y) * 0.5F * screenHeight;
            float downXH = (downClip.x + downClip.w) * 0.5F * screenWidth;
            float downYH = (downClip.w - downClip.y) * 0.5F * screenHeight;
            float sourceCenterX = screenWidth * 0.5F + 20.0F;
            float sourceCenterY = screenHeight * 0.5F;
            float m00 = (rightXH - centerXH) / 371.0F;
            float m01 = (rightYH - centerYH) / 371.0F;
            float m03 = (rightClip.w - centerClip.w) / 371.0F;
            float m10 = (downXH - centerXH) / 222.5F;
            float m11 = (downYH - centerYH) / 222.5F;
            float m13 = (downClip.w - centerClip.w) / 222.5F;
            float m30 = centerXH - m00 * sourceCenterX - m10 * sourceCenterY;
            float m31 = centerYH - m01 * sourceCenterX - m11 * sourceCenterY;
            float m33 = centerClip.w - m03 * sourceCenterX - m13 * sourceCenterY;
            if (Float.isFinite(m00)
               && Float.isFinite(m01)
               && Float.isFinite(m03)
               && Float.isFinite(m10)
               && Float.isFinite(m11)
               && Float.isFinite(m13)
               && Float.isFinite(m30)
               && Float.isFinite(m31)
               && Float.isFinite(m33)) {
               this.guiWorldTransform.identity().m00(m00).m10(m10).m30(m30).m01(m01).m11(m11).m31(m31).m03(m03).m13(m13).m33(m33);
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean validWorldGuiClip(Vector4f point) {
      return point != null && Float.isFinite(point.x) && Float.isFinite(point.y) && Float.isFinite(point.z) && Float.isFinite(point.w);
   }

   public int guiScreenWidth() {
      int logical = mc.getWindow().getScreenWidth();
      return logical > 0 ? logical : Math.max(1, mc.getWindow().getWidth());
   }

   public int guiScreenHeight() {
      int logical = mc.getWindow().getScreenHeight();
      return logical > 0 ? logical : Math.max(1, mc.getWindow().getHeight());
   }

   public ScissorRect guiScissor(int x, int y, int width, int height) {
      if (!this.guiWorldTransformActive) {
         if (!this.guiTransformActive) {
             float factorX = mc.getWindow().getWidth() / (float)this.guiScreenWidth();
             float factorY = mc.getWindow().getHeight() / (float)this.guiScreenHeight();
             int left = Mth.ceil(x * factorX), top = Mth.ceil(y * factorY);
             int right = Mth.floor((x + width) * factorX), bottom = Mth.floor((y + height) * factorY);
             return new ScissorRect(left, mc.getWindow().getHeight() - bottom, Math.max(0, right - left), Math.max(0, bottom - top));
         } else {
            int screenWidth = this.guiScreenWidth();
            int screenHeight = this.guiScreenHeight();
            return new ScissorRect(-4096, -4096, screenWidth + 8192, screenHeight + 8192);
         }
      } else {
         float[] pointsX = new float[]{x, x + width, x, x + width};
         float[] pointsY = new float[]{y, y, y + height, y + height};
         float minX = Float.POSITIVE_INFINITY;
         float minY = Float.POSITIVE_INFINITY;
         float maxX = Float.NEGATIVE_INFINITY;
         float maxY = Float.NEGATIVE_INFINITY;

         for (int i = 0; i < 4; i++) {
            float px = pointsX[i];
            float py = pointsY[i];
            float w = this.guiWorldTransform.m03() * px + this.guiWorldTransform.m13() * py + this.guiWorldTransform.m33();
            if (!Float.isFinite(w)) {
               return new ScissorRect(0, 0, 0, 0);
            }

            if (w <= 1.0E-4F) {
               int screenWidth = this.guiScreenWidth();
               int screenHeight = this.guiScreenHeight();
               return new ScissorRect(0, 0, screenWidth, screenHeight);
            }

            float tx = (this.guiWorldTransform.m00() * px + this.guiWorldTransform.m10() * py + this.guiWorldTransform.m30()) / w;
            float ty = (this.guiWorldTransform.m01() * px + this.guiWorldTransform.m11() * py + this.guiWorldTransform.m31()) / w;
            if (!Float.isFinite(tx) || !Float.isFinite(ty)) {
               return new ScissorRect(0, 0, 0, 0);
            }

            minX = Math.min(minX, tx);
            minY = Math.min(minY, ty);
            maxX = Math.max(maxX, tx);
            maxY = Math.max(maxY, ty);
         }

         int screenWidth = this.guiScreenWidth();
         int screenHeight = this.guiScreenHeight();
         int clipMinX = Mth.floor(Mth.clamp(minX, 0.0F, screenWidth));
         int clipMinY = Mth.floor(Mth.clamp(minY, 0.0F, screenHeight));
         int clipMaxX = Mth.ceil(Mth.clamp(maxX, 0.0F, screenWidth));
         int clipMaxY = Mth.ceil(Mth.clamp(maxY, 0.0F, screenHeight));
         return new ScissorRect(clipMinX, screenHeight - clipMaxY, Math.max(0, clipMaxX - clipMinX), Math.max(0, clipMaxY - clipMinY));
      }
   }

   public void renderGui() {
      if (!this.isRenderActive()) {
         this.closeImmediately();
         return;
      }
      boolean opened = mc.gui.screen() == this;
      if (!opened || !mc.isWindowActive() || GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) != 1) {
         this.cancelDragging();
      }

      double target = opened ? 1.0 : 0.0;
      if (this.animation.getTarget() != target) {
         this.animation.setDuration(220L);
         this.animation.setEasing(Easing.EASE_OUT_CUBIC);
      }

      this.animation.animate(target);
      this.animation.update();
      boolean renderActive = opened || this.animation.getValue() > 0.001;
      if (renderActive) {
         this.guiCloseDetailsProgress = 1.0F;
         this.guiTransformActive = false;
         this.guiWorldTransformActive = false;

         try {
            this.renderGuiContent();
         } finally {
            this.guiTransformActive = false;
            this.guiWorldTransformActive = false;
            Color.globalAlpha(1.0F);
         }
      }
   }

   public void renderGuiContent() {
      float factorX = mc.getWindow().getWidth() / (float)this.guiScreenWidth();
      float factorY = mc.getWindow().getHeight() / (float)this.guiScreenHeight();
      var matrices = RenderSystem.getModelViewStack();
      matrices.pushMatrix();
      try {
         matrices.scale(factorX, factorY, 1);
         this.menuLayout.render();
      } finally {
         matrices.popMatrix();
      }
      if (mc.gui.screen() != this && this.menuLayout.category == Category.Cosmetics) {
         SetGuiPassUtil.submitGuiPreview(graphics -> this.menuLayout.extractPreview(graphics, 0));
      }
   }

   public void renderScrollBar(float screenWidth, float screenHeight) {
      this.componentScrollController.renderScrollBar(screenWidth, screenHeight);
   }

   public boolean startScrollDrag(double mouseX, double mouseY) {
      return this.componentScrollController.startScrollDrag(mouseX, mouseY);
   }

   public void updateScrollFromMouse(double mouseY) {
      this.componentScrollController.updateScrollFromMouse(mouseY);
   }

   public float maxScrollDistance() {
      return this.componentScrollController.maxScrollDistance();
   }

   public float maxScrollDistance(float panelY, float height) {
      return this.componentScrollController.maxScrollDistance(panelY, height);
   }

   public float scrollBottomInset() {
      return this.componentScrollController.scrollBottomInset();
   }

   public float activeScroll() {
      return this.componentScrollController.activeScroll();
   }

   public void setActiveScroll(float value) {
      this.componentScrollController.setActiveScroll(value);
   }

   public void renderMacros(float screenWidth, float screenHeight, long now) {
      if (mc.gui.screen() instanceof ClickGui) {
         float width = 742.0F;
         float height = 445.0F;
         float categoryWidth = 170.0F;
         float baseX = screenWidth / 2.0F - width / 2.0F + 20.0F;
         float baseY = screenHeight / 2.0F - height / 2.0F;
         float cx = baseX + categoryWidth + 25.0F;
         float cw = width - 20.0F - (categoryWidth + 27.0F);
         float cy = baseY + 45.0F;
         float ch = height - 45.0F;
         double mouseX = mc.mouseHandler.xpos();
         double mouseY = mc.mouseHandler.ypos();
         float contentH = cy + this.macroPanel.computeContentHeight() + 12.0F;
         this.columns = new Vec2(contentH, contentH);
         this.macroPanel.render(cx, cy + (float)this.scroll.getValue(), cw, ch, mouseX, mouseY, now);
      }
   }

   public void renderAccounts(float screenWidth, float screenHeight, long now) {
      if (mc.gui.screen() instanceof ClickGui) {
         float width = 742.0F;
         float height = 445.0F;
         float categoryWidth = 170.0F;
         float baseX = screenWidth / 2.0F - width / 2.0F + 20.0F;
         float baseY = screenHeight / 2.0F - height / 2.0F;
         float cx = baseX + categoryWidth + 14.0F;
         float cw = width - 14.0F - (categoryWidth + 18.0F);
         float cy = baseY + 36.0F;
         float ch = height - 42.0F;
         double mouseX = mc.mouseHandler.xpos();
         double mouseY = mc.mouseHandler.ypos();
         this.columns = new Vec2(cy + ch, cy + ch);
         this.accountsPanel.setEmbeddedBounds(cx, cy, cw, ch);
         this.accountsPanel.render(screenWidth, screenHeight, 1.0F, (float)mouseX, (float)mouseY);
      }
   }

   public String searchSuggestion() {
      String query = this.searchField.text();
      return this.searchSuggestion(query);
   }

   public String searchSuggestion(String query) {
      if (query.isBlank()) {
         return null;
      }

      String lower = query.toLowerCase();

      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         String name = module.getInfo().displayName();
         if (name.toLowerCase().startsWith(lower) && name.length() > query.length()) {
            return name;
         }
      }

      return null;
   }

   public static float smooth(float current, float target) {
      return current + (target - current) * 0.25F;
   }

   public static float clamp01(float value) {
      return Math.clamp(value, 0.0F, 1.0F);
   }

   public static Color withAlpha(Color color, float alpha) {
      float[] c = color.getColor();
      return Color.of(c[0], c[1], c[2], c[3] * clamp01(alpha));
   }

   public void renderSwapWindow(float screenWidth, float screenHeight) {
      this.componentUtilityWindows.renderSwapWindow(screenWidth, screenHeight);
   }

   public void openSwapWindow() {
      this.swapWindowOpen = true;
      this.closeRandomizerWindow();
      this.searchField.unfocus();
      this.clicked = false;
      this.closeColorPicker();
      this.closeBindWindow();
   }

   public void closeSwapWindow() {
      this.swapWindowOpen = false;
   }

   public void renderRandomizerWindow(float screenWidth, float screenHeight) {
      this.componentUtilityWindows.renderRandomizerWindow(screenWidth, screenHeight);
   }

   public void openRandomizerWindow() {
      this.randomizerWindowOpen = true;
      this.lastRandomizedSettings = -1;
      this.closeSwapWindow();
      this.searchField.unfocus();
      this.clicked = false;
      this.closeColorPicker();
      this.closeBindWindow();
   }

   public void closeRandomizerWindow() {
      this.randomizerWindowOpen = false;
   }

   public int randomizeSelectedSettings() {
      this.lastRandomizedSettings = RandomizeSelectedSettingsUtil.randomizeSelectedSettings(this.randomizerCategories, this.randomizerSensible);
      return this.lastRandomizedSettings;
   }

   public void renderBindWindow(float screenWidth, float screenHeight) {
      this.componentBindWindows.renderBindWindow(screenWidth, screenHeight);
   }

   public void renderSettingBindWindow(float screenWidth, float screenHeight) {
      this.componentBindWindows.renderSettingBindWindow(screenWidth, screenHeight);
   }

   public String getBindText(Bind bind) {
      if (bind.getKey() == -1) {
         return "NONE";
      }

      String key = GetKeyUtil.formatKeyName(bind.stringKey());
      return key.isBlank() ? "UNKNOWN" : key;
   }

   public String getModuleBindText(Module module) {
      if (module.getBind().getKey() == -1) {
         return "NONE";
      }

      String key = GetKeyUtil.formatKeyName(module.getBind().stringKey());
      return key.isBlank() ? "UNKNOWN" : key;
   }

   public void openBindWindow(Module module) {
      this.bindWindowTarget = null;
      this.bindingTarget = null;
      this.sliderBindField.reset();
      this.bindWindowModule = module;
      this.bindingModule = null;
      this.binding = null;
      this.clicked = false;
      this.searchField.unfocus();
   }

   public void closeBindWindow() {
      if (this.bindWindowTarget != null && this.bindWindowTarget.slider() != null && this.sliderBindField.focused) {
         this.commitSliderBindValue();
      }

      if (this.bindingModule != null && this.bindingModule.equals(this.bindWindowModule)) {
         this.bindingModule = null;
      }

      if (this.bindingTarget == this.bindWindowTarget) {
         this.bindingTarget = null;
      }

      this.sliderBindField.unfocus();
      this.bindWindowAnimation.animate(0.0);
   }

   public void openSettingBindWindow(Module module, Setting<?> setting) {
      this.openSettingBindWindow(BindingTarget.setting(module, setting));
   }

   public void openSettingBindWindow(Module module, Setting<?> setting, Object option) {
      this.openSettingBindWindow(BindingTarget.option(module, setting, option));
   }

   public void openSettingBindWindow(BindingTarget target) {
      this.bindWindowModule = null;
      this.bindingModule = null;
      this.bindWindowTarget = target;
      this.bindingTarget = null;
      this.binding = null;
      this.sliderBindField.reset();
      if (target.slider() != null) {
         this.sliderBindField.setText(String.valueOf(this.round(target.slider().getBindValue(), 2)));
      }

      this.clicked = false;
      this.searchField.unfocus();
      this.bindWindowAnimation.animate(1.0);
   }

   public void commitSliderBindValue() {
      Size slider = this.bindWindowTarget == null ? null : this.bindWindowTarget.slider();
      if (slider != null) {
         try {
            slider.setBindValue(Float.parseFloat(this.sliderBindField.text()));
         } catch (NumberFormatException numberFormatException) {
         }

         this.sliderBindField.setText(String.valueOf(this.round(slider.getBindValue(), 2)));
      }

      this.sliderBindField.unfocus();
   }

   public void cancelSliderBindValue() {
      Size slider = this.bindWindowTarget == null ? null : this.bindWindowTarget.slider();
      this.sliderBindField.setText(slider == null ? "" : String.valueOf(this.round(slider.getBindValue(), 2)));
      this.sliderBindField.unfocus();
   }

   public boolean isBindingModule(Module module) {
      return this.bindingModule == module;
   }

   public void renderColorPicker(float screenWidth, float screenHeight) {
      this.componentColorPicker.renderColorPicker(screenWidth, screenHeight);
   }

   public void openColorPicker(CustomColor setting, float mouseX, float mouseY) {
      this.componentColorPicker.openColorPicker(setting, mouseX, mouseY);
   }

   public void closeColorPicker() {
      this.componentColorPicker.closeColorPicker();
   }

   public void updatePickerSv(double mouseX, double mouseY) {
      this.componentColorPicker.updatePickerSv(mouseX, mouseY);
   }

   public void updatePickerHue(double mouseY) {
      this.componentColorPicker.updatePickerHue(mouseY);
   }

   public void applyPickerColor() {
      this.componentColorPicker.applyPickerColor();
   }


   public static Color opaqueColor(int rgb) {
      return Color.of(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
   }

   public static Integer parseHexColor(String raw) {
      if (raw == null) {
         return null;
      }

      StringBuilder hex = new StringBuilder();
      String trimmed = raw.trim();

      for (int i = 0; i < trimmed.length(); i++) {
         char c = trimmed.charAt(i);
         if (c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F') {
            hex.append(c);
         }
      }

      if (hex.length() < 6) {
         return null;
      }

      String rgb = hex.length() == 8 ? hex.substring(2) : hex.substring(hex.length() - 6);

      try {
         return Integer.parseInt(rgb, 16) & 16777215;
      } catch (NumberFormatException e) {
         return null;
      }
   }

   public double round(float value, int places) {
      if (places < 0) {
         throw new IllegalArgumentException();
      }

      BigDecimal bd = new BigDecimal(Float.toString(value));
      bd = bd.setScale(places, RoundingMode.HALF_UP);
      return bd.doubleValue();
   }

   public static String fitTextFromEnd(Font font, String value, float maxWidth) {
      if (value != null && !value.isEmpty() && !(font.getTextWidth(value) <= maxWidth)) {
         int start = 0;

         while (start < value.length() && font.getTextWidth(value.substring(start)) > maxWidth) {
            int codePoint = value.codePointAt(start);
            start += Character.charCount(codePoint);
         }

         return value.substring(Math.min(start, value.length()));
      } else {
         return value;
      }
   }

   public boolean mouseScrolled(double hui, double hui2, double hui3, double hui4) {
      return this.menuLayout.mouseScrolled(hui, hui2, hui3, hui4);
   }

   public boolean charTyped(CharacterEvent event) {
      return this.menuLayout.charTyped(event);
   }

   public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
      return this.menuLayout.mouseClicked(event, doubleClick);
   }

   public boolean keyPressed(KeyEvent event) {
      return this.menuLayout.keyPressed(event);
   }

   public boolean mouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
      return this.menuLayout.mouseDragged(event, dx, dy);
   }

   public boolean mouseReleased(@NonNull MouseButtonEvent event) {
      return this.menuLayout.mouseReleased(event);
   }
}
