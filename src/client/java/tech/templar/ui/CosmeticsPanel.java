package tech.templar.ui;

import tech.templar.util.text.ClientText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;
import org.lwjgl.glfw.GLFW;
import tech.templar.cosmetics.CosmeticCatalog;
import tech.templar.cosmetics.CosmeticPreviewBounds;
import tech.templar.cosmetics.CosmeticThumbnailState;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import tech.templar.cosmetics.ItemSkinCatalog;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.SearchGlyph;
import tech.templar.render.UiTextBatch;
import tech.templar.render.core.Color;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.render.SearchField;
import tech.templar.util.render.UiAnimation;

public final class CosmeticsPanel implements tech.templar.render.BlurAware {
   private static final long CAMERA_TIME_NANOS = 220_000_000L;
   private static final float PANEL_RADIUS = 10.0F;
   private static final float CARD_RADIUS = 10.0F;
   private static final float FILTER_ROW_H = 25.0F;
   private static final List<Tab> TABS = List.of(
      new Tab("Голова", "Шапки", Kind.HATS, List.of("hat", "cap", "animal"), View.HEAD),
      new Tab("Голова", "Маски", Kind.MASKS, List.of("mask"), View.FRONT),
      new Tab("Голова", "Очки", Kind.GLASSES, List.of("glasses", "eyewear"), View.FRONT),
      new Tab("Тело", "Плащи", Kind.CAPES, List.of("cape"), View.BACK),
      new Tab("Тело", "Крылья", Kind.WINGS, List.of("wings"), View.BACK),
      new Tab("Тело", "Рюкзаки", Kind.BACKPACKS, List.of("bodywear", "bag", "backpack"), View.BACK),
      new Tab("Тело", "Пояса", Kind.BELTS, List.of("belt"), View.FRONT),
      new Tab("Тело", "Одежда", Kind.CLOTHES, List.of("clothing", "clothes", "body"), View.FRONT),
      new Tab("Тело", "Обувь", Kind.FOOTWEAR, List.of("shoes", "footwear"), View.FRONT),
      new Tab("Тело", "Украшения", Kind.JEWELRY, List.of("jewelry", "jewel", "accessory", "decoration"), View.FRONT),
      new Tab("Прочее", "Питомцы", Kind.PETS, List.of("pet"), View.FRONT),
      new Tab("Прочее", "Мечи", Kind.ITEMS, List.of("sword"), View.FRONT),
      new Tab("Прочее", "Булавы", Kind.MACES, List.of("mace"), View.FRONT),
      new Tab("Прочее", "Луки", Kind.BOWS, List.of("bow"), View.FRONT)
   );

   private final ClickGui gui;
   private final SearchField search = new SearchField(80, false, false);
   private final Map<Tab, Animation> tabHover = new HashMap<>();
   private final Map<Integer, Animation> cardHover = new HashMap<>();
   private final Map<Integer, Animation> cardSelection = new HashMap<>();
   private final Map<Tab, Animation> tabSelection = new HashMap<>();
   private final Map<String, Animation> filterSelection = new HashMap<>();
   private final Map<String, Animation> filterHover = new HashMap<>();
   private final ClickGuiScroll itemViewport = new ClickGuiScroll();
   private final ClickGuiScroll categoryViewport = new ClickGuiScroll();
   private final ClickGuiScroll filterViewport = new ClickGuiScroll(true);
   private final Animation sortAnimation = UiAnimation.create(180L);
   private final Animation tabIndicator = UiAnimation.create(200L);
   private final Animation searchFocusAnimation = UiAnimation.create(150L);
   private boolean tabIndicatorInitialized;
   private long cardsAppearStart = System.nanoTime();
   private final List<TabHit> tabHits = new ArrayList<>();
   private final List<CardHit> cardHits = new ArrayList<>();
   private final List<TypeHit> typeHits = new ArrayList<>();
   private final Map<Tab, List<CosmeticCatalog.Entry>> tabEntries = new HashMap<>();
   private final Map<Tab, Float> tabScroll = new HashMap<>();
   private final List<Tab> availableTabs;
   private Tab activeTab;
   private List<CosmeticCatalog.Entry> visibleEntries = List.of();
   private float guiScale = 1.0F;
   private float presence = 1.0F;
   private float windowX;
   private float windowY;
   private float windowW;
   private float windowH;
   private float navX;
   private float navY;
   private float navW;
   private float navH;
   private float gridX;
   private float gridY;
   private float gridW;
   private float gridH;
   private float searchX;
   private float searchY;
   private float searchW;
   private float searchH;
   private float searchScroll;
   private boolean searchDragging;
   private int searchDragAnchor;
   private float previewX;
   private float previewY;
   private float previewW;
   private float previewH;
   private float categoryScroll;
   private float categoryScrollTarget;
   private float itemScroll;
   private float itemScrollTarget;
   private float itemScrollMax;
   private float filterScroll;
   private float filterScrollTarget;
   private float filterScrollMax;
   private boolean categoryScrollDragging;
   private boolean itemScrollDragging;
   private boolean previewDragging;
   private boolean sortOpen;
   private int columns = 1;
   private float cardW;
   private float cardH;
   private float cameraFromYaw;
   private float cameraTargetYaw;
   private float cameraFromZoom = 1.0F;
   private float cameraTargetZoom = 1.0F;
   private float cameraFromYOffset;
   private float cameraTargetYOffset;
   private float previewYaw;
   private float previewYawVelocity;
   private long lastPreviewDragNanos;
   private String selectedType = "*";
   private CosmeticSort sort = CosmeticSort.POPULAR;
   private Rect sortRect = new Rect(0.0F, 0.0F, 0.0F, 0.0F);
   private long cameraTransitionStart;
   private long lastFrameNanos;

   private enum Kind {
      HATS, MASKS, GLASSES, CAPES, WINGS, BACKPACKS, BELTS, CLOTHES, FOOTWEAR, JEWELRY, PETS, ITEMS, MACES, BOWS
   }

   /** Item tabs read their entries from the matching weapon catalog; cosmetic tabs use the accessory registry. */
   private static ItemSkinCatalog catalog(Kind kind) {
      return switch (kind) {
         case ITEMS -> ItemSkinCatalog.SWORDS;
         case MACES -> ItemSkinCatalog.MACES;
         case BOWS -> ItemSkinCatalog.BOWS;
         default -> null;
      };
   }

   private static boolean itemsTab(Kind kind) {
      return catalog(kind) != null;
   }

   private ItemSkinCatalog itemCatalog() {
      return catalog(this.activeTab.kind());
   }

   private enum View {
      FRONT, BACK, HEAD
   }

   private enum CosmeticSort { POPULAR, NEWEST, OLDEST }

   private record Tab(String group, String label, Kind kind, List<String> types, View view) {
   }

   private record Rect(float x, float y, float w, float h) {
      boolean contains(double px, double py) {
         return px >= this.x && py >= this.y && px < this.x + this.w && py < this.y + this.h;
      }
   }

   private record TabHit(Tab tab, Rect rect) {
   }

   private record CardHit(int index, int order, Rect rect) {
   }

   private record TypeHit(String type, Rect rect) {
   }

   private record Camera(float yaw, float zoom, float yOffset) {
   }

   private record CardTooltip(String name, String action, Rect bounds) {
   }

   private record SwordPreview(ItemEntityRenderState state, float scale, Vector3f translation, Quaternionf rotation) {
   }

   public CosmeticsPanel(ClickGui gui) {
      this.gui = gui;
      for (Tab tab : TABS) {
         ItemSkinCatalog catalog = catalog(tab.kind());
         this.tabEntries.put(tab, catalog != null
            ? catalog.entries().stream().map(entry -> new CosmeticCatalog.Entry(entry.index(), entry.name(), catalog.type(),
               catalog.type(), entry.addedDate(), entry.popularity())).toList()
            : CosmeticCatalog.entries().stream().filter(entry -> this.entryBelongsToTab(entry, tab)).toList());
      }
      this.availableTabs = TABS.stream().filter(tab -> itemsTab(tab.kind()) || !this.tabEntries.get(tab).isEmpty()).toList();
      this.activeTab = this.availableTabs.isEmpty() ? TABS.get(0) : this.availableTabs.get(0);
      this.selectedType = itemsTab(this.activeTab.kind()) ? "*" : this.activeTab.types().get(0);
      this.cameraTransitionStart = System.nanoTime();
      this.setCamera(this.activeTab.view());
   }

   public void deactivate() {
      this.search.unfocus();
      this.cancelDragging();
      this.lastFrameNanos = 0L;
      this.sortOpen = false;
      this.previewYawVelocity = 0;
   }

   public void reveal() {
      this.cardsAppearStart = System.nanoTime();
   }

   public void setPresence(float presence) { this.presence = presence; }

   private float cardReveal(int index) {
      return UiAnimation.progress(this.cardsAppearStart + Math.min(index, 8) * 8_000_000L, System.nanoTime(), 180L);
   }

   private float selection(int index, boolean selected) {
      Animation animation = this.cardSelection.computeIfAbsent(index, ignored -> {
         Animation created = UiAnimation.create(180L);
         created.setValue(selected ? 1 : 0);
         return created;
      });
      return UiAnimation.animate(animation, selected);
   }

   public boolean isSearchFocused() {
      return this.search.focused;
   }

   public void cancelDragging() {
      this.searchDragging = false;
      this.itemScrollDragging = false;
      this.previewDragging = false;
      this.categoryScrollDragging = false;
      this.itemViewport.release();
      this.categoryViewport.release();
   }

   public void setBounds(float x, float y, float width, float height, float scale) {
      this.windowX = x;
      this.windowY = y;
      this.windowW = width;
      this.windowH = height;
      this.guiScale = scale;
      this.updateLayout();
      this.updateContentLayout();
   }

   public boolean contains(double x, double y) {
      return x >= this.windowX && y >= this.windowY && x <= this.windowX + this.windowW && y <= this.windowY + this.windowH;
   }

   public void extractPreview(GuiGraphicsExtractor graphics, float partialTick) {
       this.updateFrameLayout();
       this.extractCardPreviews(graphics);
       if (itemsTab(this.activeTab.kind())) {
          return;
      }
      if (mc.player == null || this.previewW <= 0.0F || this.previewH <= 0.0F) {
         return;
      }

      EntityRenderState renderState = mc.getEntityRenderDispatcher().extractEntity(mc.player, partialTick);
      if (!(renderState instanceof AvatarRenderState state)) {
         return;
      }

      this.preparePreviewState(state);
      Camera camera = this.camera(System.nanoTime());
       state.bodyRot = 180.0F + camera.yaw() + this.previewYaw;
      state.yRot = 0.0F;
      state.xRot = 0.0F;

       float inset = 12.0F * this.guiScale;
      float guiFactorX = mc.getWindow().getGuiScaledWidth() / (float)Math.max(1, mc.getWindow().getScreenWidth());
      float guiFactorY = mc.getWindow().getGuiScaledHeight() / (float)Math.max(1, mc.getWindow().getScreenHeight());
      int x0 = Mth.ceil((this.previewX + inset) * guiFactorX);
       int y0 = Mth.ceil((this.previewY + 36.0F * this.guiScale) * guiFactorY);
      int x1 = Mth.floor((this.previewX + this.previewW - inset) * guiFactorX);
      int y1 = Mth.floor((this.previewY + this.previewH - 28.0F * this.guiScale) * guiFactorY);
      if (x1 <= x0 || y1 <= y0) {
         return;
      }
       float scale = Math.max(1.0F, (y1 - y0) * 0.46F);
       Vector3f translation = new Vector3f(0.0F, state.boundingBoxHeight * 0.5F, 0.0F);
       if (mc.getEntityRenderDispatcher().getRenderer(state) instanceof AvatarRenderer<?> renderer) {
          boolean headOnly = this.activeTab.kind() == Kind.HATS
             && (this.selectedType.isEmpty() || this.activeTab.types().contains(this.selectedType));
          AABB bounds = CosmeticPreviewBounds.screenBounds(state, renderer.getModel(), headOnly);
          if (bounds != null) {
           // Fit against the larger horizontal axis so turning the avatar does not
           // change its apparent scale as the projected X bounds expand and contract.
           float horizontalSize = (float)Math.max(bounds.getXsize(), bounds.getZsize());
           float fitted = (float)Math.min((x1 - x0) * 0.92 / Math.max(0.01, horizontalSize),
             (y1 - y0) * 0.94 / Math.max(0.01, bounds.getYsize()));
               scale = Math.max(1.0F, fitted);
              translation.set((float)-(bounds.minX + bounds.maxX) * 0.5F,
                 (float)-(bounds.minY + bounds.maxY) * 0.5F, 0.0F);
          }
       }
      Quaternionf rotation = new Quaternionf().rotationZ((float)Math.PI);
      Quaternionf cameraAngle = new Quaternionf();
      GuiTransitionState frame = GuiTransitionState.of(graphics.guiRenderState);
      float previousOpacity = frame.opacity;
      frame.opacity = previousOpacity * (float)this.gui.animation.getValue() * this.presence;
      graphics.enableScissor(x0, y0, x1, y1);
      try {
         graphics.entity(state, scale, translation, rotation, cameraAngle, x0, y0, x1, y1);
      } finally {
         graphics.disableScissor();
         frame.opacity = previousOpacity;
      }
   }

    private void extractCardPreviews(GuiGraphicsExtractor graphics) {
      float s = this.guiScale;
      Font name = this.nameFont();
      CardTooltip tooltip = this.cardTooltip(name, this.bodyFont(), mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
      Rect cover = this.sortAnimation.getValue() > 0.001 ? this.sortPopupBounds()
         : tooltip == null ? null : new Rect(tooltip.bounds().x() - 2.0F, tooltip.bounds().y() - 2.0F,
         tooltip.bounds().w() + 4.0F, tooltip.bounds().h() + 4.0F);
      float factorX = mc.getWindow().getGuiScaledWidth() / (float)Math.max(1, mc.getWindow().getScreenWidth());
      float factorY = mc.getWindow().getGuiScaledHeight() / (float)Math.max(1, mc.getWindow().getScreenHeight());
      for (CardHit hit : this.cardHits) {
         Rect card = hit.rect();
          boolean sword = itemsTab(this.activeTab.kind());
          Rect image = sword
             ? new Rect(card.x() + 8.0F * s, card.y() + 8.0F * s, 48.0F * s, 48.0F * s)
             : new Rect(card.x() + 8.0F * s, card.y() + 22.0F * s, card.w() - 16.0F * s, card.h() - 50.0F * s);
         float x0 = Math.max(image.x(), this.gridX);
         float y0 = Math.max(image.y(), this.gridY);
         float x1 = Math.min(image.x() + image.w(), this.gridX + this.gridW);
         float y1 = Math.min(image.y() + image.h(), this.gridY + this.gridH);
         boolean hovered = !this.searchDragging && !this.itemScrollDragging
            && card.contains(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
          SwordPreview preview = sword ? this.swordPreview(hit.index(), image, factorX, factorY, hovered) : null;
         if (cover == null || cover.x() >= x1 || cover.x() + cover.w() <= x0 || cover.y() >= y1 || cover.y() + cover.h() <= y0) {
             this.extractCardPreview(graphics, hit.index(), preview, image, x0, y0, x1, y1, factorX, factorY, this.cardReveal(hit.order()));
            continue;
         }

         // Native items render after Comet tooltips, so leave their covered pixels clear.
         float top = Math.max(y0, cover.y());
         float bottom = Math.min(y1, cover.y() + cover.h());
          float reveal = this.cardReveal(hit.order());
          this.extractCardPreview(graphics, hit.index(), preview, image, x0, y0, x1, top, factorX, factorY, reveal);
          this.extractCardPreview(graphics, hit.index(), preview, image, x0, bottom, x1, y1, factorX, factorY, reveal);
          this.extractCardPreview(graphics, hit.index(), preview, image, x0, top, Math.max(x0, cover.x()), bottom, factorX, factorY, reveal);
          this.extractCardPreview(graphics, hit.index(), preview, image, Math.min(x1, cover.x() + cover.w()), top, x1, bottom, factorX, factorY, reveal);
      }
   }

   private SwordPreview swordPreview(int index, Rect image, float factorX, float factorY, boolean hovered) {
      ItemEntityRenderState state = new ItemEntityRenderState();
      state.entityType = EntityTypes.ITEM;
      state.count = 1;
      state.lightCoords = 15728880;
      mc.getItemModelResolver().updateForTopItem(state.item, this.itemCatalog().preview(index), ItemDisplayContext.NONE, mc.level, null, 0);
      AABB bounds = state.item.getModelBoundingBox();
      float time = System.nanoTime() / 1.0E9F;
      float yaw = 0.6F + (hovered ? (float)Math.sin(time * 1.5F) * 0.45F : 0.0F);
      Quaternionf rotation = new Quaternionf().rotationZ((float)Math.PI).rotateX(-0.18F).rotateY(yaw);
      Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
      Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
      // Cancel the dropped-item renderer's resting offset when centering the actual geometry.
      float restOffset = 0.1625F - (float)bounds.minY;
      for (int corner = 0; corner < 8; corner++) {
         Vector3f point = new Vector3f(
            (float)((corner & 1) == 0 ? bounds.minX : bounds.maxX),
            (float)((corner & 2) == 0 ? bounds.minY : bounds.maxY) + restOffset,
            (float)((corner & 4) == 0 ? bounds.minZ : bounds.maxZ)
         ).rotate(rotation);
         min.min(point);
         max.max(point);
      }
      float width = Math.max(0.01F, max.x - min.x);
      float height = Math.max(0.01F, max.y - min.y);
      float scale = 0.88F * Math.min(image.w() * factorX / width, image.h() * factorY / height);
       Vector3f translation = new Vector3f(min).add(max).mul(-0.5F);
       if (hovered) translation.y += (float)Math.sin(time * 3.2F) * 0.025F;
       return new SwordPreview(state, scale, translation, rotation);
   }

     private void extractCardPreview(GuiGraphicsExtractor graphics, int index, SwordPreview preview, Rect image,
                                    float x0, float y0, float x1, float y1, float factorX, float factorY, float reveal) {
      if (x1 <= x0 || y1 <= y0) {
         return;
      }
      int left = Mth.ceil(x0 * factorX);
      int top = Mth.ceil(y0 * factorY);
      int right = Mth.floor(x1 * factorX);
      int bottom = Mth.floor(y1 * factorY);
       if (right <= left || bottom <= top) {
          return;
       }
      GuiTransitionState frame = GuiTransitionState.of(graphics.guiRenderState);
      float previousOpacity = frame.opacity;
      float alpha = previousOpacity * (float)this.gui.animation.getValue() * this.presence * reveal;
      int innerTop = Mth.ceil((this.gridY + 14 * this.guiScale) * factorY);
      int innerBottom = Mth.floor((this.gridY + this.gridH - 14 * this.guiScale) * factorY);
      // Only the edge strips need subdivision. Cached thumbnails reuse the same texture.
      try {
         for (int bandTop = top; bandTop < bottom;) {
            int bandBottom = bandTop < innerTop || bandTop >= innerBottom
               ? Math.min(bottom, bandTop + 1) : Math.min(bottom, innerBottom);
            if (bandBottom <= bandTop) bandBottom = bandTop + 1;
            frame.opacity = alpha * this.itemViewport.opacityAt((bandTop + bandBottom) * 0.5F / factorY);
            if (preview == null) {
               graphics.guiRenderState.addPicturesInPictureState(new CosmeticThumbnailState(index,
                  Mth.floor(image.x() * factorX), Mth.floor(image.y() * factorY),
                  Mth.ceil((image.x() + image.w()) * factorX), Mth.ceil((image.y() + image.h()) * factorY),
                  new ScreenRectangle(left, bandTop, right - left, bandBottom - bandTop)));
            } else {
               graphics.enableScissor(left, bandTop, right, bandBottom);
               try {
                  graphics.entity(preview.state(), preview.scale(), preview.translation(), preview.rotation(), new Quaternionf(),
                     Mth.floor(image.x() * factorX), Mth.floor(image.y() * factorY),
                     Mth.ceil((image.x() + image.w()) * factorX), Mth.ceil((image.y() + image.h()) * factorY));
               } finally {
                  graphics.disableScissor();
               }
            }
            bandTop = bandBottom;
         }
      } finally {
         frame.opacity = previousOpacity;
      }
   }

   private void preparePreviewState(AvatarRenderState state) {
      state.isInvisible = false;
      state.isSpectator = false;
      state.isCrouching = false;
      state.isFallFlying = false;
      state.isVisuallySwimming = false;
      state.isPassenger = false;
      state.isUsingItem = false;
       state.isInWater = false;
       state.pose = net.minecraft.world.entity.Pose.STANDING;
       state.bedOrientation = null;
       state.deathTime = 0.0F;
       state.isUpsideDown = false;
       state.isAutoSpinAttack = false;
       state.hasRedOverlay = false;
       state.isFullyFrozen = false;
       state.arrowCount = 0;
       state.stingerCount = 0;
       state.capeFlap = 0.0F;
       state.capeLean = 0.0F;
       state.capeLean2 = 0.0F;
       state.swimAmount = 0.0F;
       state.walkAnimationSpeed = 0.0F;
       state.walkAnimationPos = 0.0F;
       state.lightCoords = 15728880;
      state.headEquipment = ItemStack.EMPTY;
      state.chestEquipment = ItemStack.EMPTY;
      state.legsEquipment = ItemStack.EMPTY;
      state.feetEquipment = ItemStack.EMPTY;
      state.rightHandItemStack = ItemStack.EMPTY;
      state.leftHandItemStack = ItemStack.EMPTY;
      state.rightArmPose = HumanoidModel.ArmPose.EMPTY;
      state.leftArmPose = HumanoidModel.ArmPose.EMPTY;
      state.rightHandItemState.clear();
      state.leftHandItemState.clear();
      state.headItem.clear();
      state.heldOnHead.clear();
      state.shadowPieces.clear();
      state.outlineColor = 0;
   }

   public boolean containsSearch(double x, double y) {
      return new Rect(this.searchX, this.searchY, this.searchW, this.searchH).contains(x, y);
   }

   public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
      double mouseX = mc.mouseHandler.xpos();
      double mouseY = mc.mouseHandler.ypos();
      this.updateLayout();
      this.updateContentLayout();

      if (event.button() != 0) {
         return false;
      }
      this.cancelDragging();

      if (!this.search.text().isEmpty() && this.searchClearBounds().contains(mouseX, mouseY)) {
         this.clearSearch();
         return true;
      }

      Rect searchRect = new Rect(this.searchX, this.searchY, this.searchW, this.searchH);
      if (searchRect.contains(mouseX, mouseY)) {
         boolean extendSelection = this.search.focused
            && (this.search.isDown(GLFW.GLFW_KEY_LEFT_SHIFT) || this.search.isDown(GLFW.GLFW_KEY_RIGHT_SHIFT));
          this.updateSearchViewport(this.searchFont());
         if (!this.search.focused) {
            this.search.focus();
         }
         if (doubleClick) {
            this.search.jumpCaret(0, false);
            this.search.jumpCaret(this.search.aliveCount(), true);
         } else {
            this.search.jumpCaret(this.searchCaretAt(mouseX), extendSelection);
            this.searchDragAnchor = this.search.selectionAnchor == -1 ? this.search.caret : this.search.selectionAnchor;
            this.searchDragging = true;
         }
         this.search.lastInputAt = System.currentTimeMillis();
         return true;
      }
      this.search.unfocus();

      Rect preview = new Rect(this.previewX, this.previewY, this.previewW, this.previewH);
      if (!itemsTab(this.activeTab.kind()) && preview.contains(mouseX, mouseY)) {
         this.previewDragging = true;
         this.previewYawVelocity = 0.0F;
         this.lastPreviewDragNanos = System.nanoTime();
         return true;
      }

      if (this.sortOpen && this.sortAnimation.getValue() > 0.85) {
         List<CosmeticSort> options = List.of(CosmeticSort.POPULAR, CosmeticSort.NEWEST, CosmeticSort.OLDEST);
         float rowH = 22.0F * this.guiScale;
         for (int i = 0; i < options.size(); i++) {
            Rect option = new Rect(this.sortRect.x(), this.sortRect.y() + this.sortRect.h() + 7.0F * this.guiScale + i * rowH, this.sortRect.w(), rowH);
            if (option.contains(mouseX, mouseY)) {
               this.sort = options.get(i);
               this.sortOpen = false;
               this.itemScroll = this.itemScrollTarget = 0;
               this.reveal();
               this.updateContentLayout();
               return true;
            }
         }
      }

      // The popup owns its pixels throughout opening and closing, including transparent frames.
      if ((this.sortOpen || this.sortAnimation.getValue() > 0.001) && this.sortPopupBounds().contains(mouseX, mouseY)) {
         return true;
      }

      if (this.filterRowBounds().contains(mouseX, mouseY)) {
         if (this.sortRect.contains(mouseX, mouseY)) {
            this.sortOpen = !this.sortOpen;
            return true;
         }
         for (int i = this.typeHits.size() - 1; i >= 0; i--) {
            TypeHit hit = this.typeHits.get(i);
            if (hit.rect().contains(mouseX, mouseY)) {
               this.sortOpen = false;
               this.selectedType = hit.type().isEmpty() ? "*" : hit.type();
               if (!this.selectedType.equals("*")) {
                  Tab destination = this.availableTabs.stream()
                     .filter(tab -> tab.types().contains(this.selectedType)).findFirst().orElse(this.activeTab);
                  if (destination != this.activeTab) {
                     this.tabScroll.put(this.activeTab, this.itemScrollTarget);
                     this.activeTab = destination;
                  }
                  this.setCamera(destination.view());
               } else {
                  this.setCamera(View.FRONT);
               }
               this.itemScroll = this.itemScrollTarget = 0.0F;
               this.reveal();
               this.updateContentLayout();
               return true;
            }
         }
      } else if (this.sortOpen) {
         this.sortOpen = false;
      }

      if (this.categoryViewport.press(mouseX, mouseY)) {
         this.categoryScrollDragging = true;
         this.categoryScroll = this.categoryScrollTarget = this.categoryViewport.drag(mouseY);
         return true;
      }
      if (this.itemViewport.press(mouseX, mouseY)) {
         this.itemScrollDragging = true;
         this.updateItemScrollFromMouse(mouseY);
         return true;
      }
      if (new Rect(this.navX, this.navY, this.navW, this.navH).contains(mouseX, mouseY)) {
         for (int i = this.tabHits.size() - 1; i >= 0; i--) {
            TabHit hit = this.tabHits.get(i);
            if (hit.rect().contains(mouseX, mouseY)) {
               this.selectTab(hit.tab());
               return true;
            }
         }
         return true;
      }

      if (new Rect(this.gridX, this.gridY, this.gridW, this.gridH).contains(mouseX, mouseY)) {
         for (int i = this.cardHits.size() - 1; i >= 0; i--) {
            CardHit hit = this.cardHits.get(i);
            if (hit.rect().contains(mouseX, mouseY)) {
               if (itemsTab(this.activeTab.kind())) {
                  this.itemCatalog().toggle(hit.index());
               } else {
                  CosmeticCatalog.toggle(hit.index());
               }
               return true;
            }
         }
         return true;
      }

      return true;
   }

   public boolean mouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
       if (event.button() == 0 && (this.searchDragging || this.itemScrollDragging || this.previewDragging || this.categoryScrollDragging)) {
         this.updateLayout();
         this.updateContentLayout();
         if (this.searchDragging) {
            this.search.selectionAnchor = this.searchDragAnchor;
            this.search.jumpCaret(this.searchCaretAt(mc.mouseHandler.xpos()), true);
            this.search.lastInputAt = System.currentTimeMillis();
             this.updateSearchViewport(this.searchFont());
          } else if (this.previewDragging) {
             long now = System.nanoTime();
             float dt = Math.clamp((now - this.lastPreviewDragNanos) / 1.0E9F, 0.001F, 0.1F);
             this.lastPreviewDragNanos = now;
             // Native mouse deltas use scaled GUI units; convert back to window pixels.
             float pixelDelta = (float)dx * mc.getWindow().getScreenWidth() / Math.max(1, mc.getWindow().getGuiScaledWidth());
             float rotation = pixelDelta / Math.max(0.1F, this.guiScale) * 0.65F;
             this.previewYaw += rotation;
             this.previewYawVelocity = UiAnimation.approach(this.previewYawVelocity, Math.clamp(rotation / dt, -900, 900), dt, 100);
          } else if (this.categoryScrollDragging) {
             this.categoryScroll = this.categoryScrollTarget = this.categoryViewport.drag(mc.mouseHandler.ypos());
          } else {
             this.updateItemScrollFromMouse(mc.mouseHandler.ypos());
         }
         return true;
      }
      return false;
   }

   public boolean mouseReleased(@NonNull MouseButtonEvent event) {
       if (event.button() == 0 && (this.searchDragging || this.itemScrollDragging || this.previewDragging || this.categoryScrollDragging)) {
          if (this.previewDragging && System.nanoTime() - this.lastPreviewDragNanos > 100_000_000L) this.previewYawVelocity = 0;
          this.cancelDragging();
          return true;
      }
      return false;
   }

   private void selectTab(Tab tab) {
      if (tab == this.activeTab) {
         return;
      }
      this.tabScroll.put(this.activeTab, this.itemScrollTarget);
      this.activeTab = tab;
      this.selectedType = "";
      this.sortOpen = false;
      this.itemScroll = this.tabScroll.getOrDefault(tab, 0.0F);
      this.itemScrollTarget = this.itemScroll;
      this.itemScrollDragging = false;
      this.cardHover.clear();
      this.cardSelection.clear();
      this.reveal();
      this.setCamera(tab.view());
      this.updateContentLayout();
   }

   public boolean charTyped(CharacterEvent event) {
      if (!this.search.focused) {
         return false;
      }

      String before = this.search.text();
      this.search.typeText(event.codepointAsString());
      this.searchChanged(before);
      return true;
   }

   public boolean keyPressed(KeyEvent event) {
      if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
         if (this.sortOpen) {
            this.sortOpen = false;
         } else if (!this.search.text().isEmpty()) {
            this.clearSearch();
         } else {
            this.gui.onClose();
         }
         return true;
      }

      if (event.key() == GLFW.GLFW_KEY_F
         && (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0) {
         this.searchDragging = false;
         this.search.focus();
         this.search.jumpCaret(0, true);
         return true;
      }

      if (this.search.focused) {
         this.searchDragging = false;
         String before = this.search.text();
         if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            this.search.unfocus();
            return true;
         }
         this.search.keyPressed(event.key());
         this.searchChanged(before);
         return true;
      }

      return false;
   }

   private void clearSearch() {
      String before = this.search.text();
      this.search.reset();
      this.search.focus();
      this.searchScroll = 0.0F;
      this.searchDragging = false;
      this.searchChanged(before);
   }

   private void searchChanged(String before) {
      // Search text is rendered directly, so removed animated letters need no retention.
      this.search.letters.removeIf(letter -> letter.removing);
      if (!before.equals(this.search.text())) {
         this.itemScroll = 0.0F;
         this.itemScrollTarget = 0.0F;
         this.itemScrollDragging = false;
         this.tabScroll.clear();
         this.cardHover.clear();
         this.reveal();
         this.updateContentLayout();
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      this.updateLayout();
      this.updateContentLayout();
      double x = mc.mouseHandler.xpos();
      double y = mc.mouseHandler.ypos();
       if (this.filterRowBounds().contains(x, y)) {
         this.filterScrollTarget = Math.clamp(this.filterScrollTarget - (float)(horizontal != 0 ? horizontal : vertical) * 54.0F * this.guiScale, 0.0F, this.filterScrollMax);
         return true;
      }
      if (new Rect(this.navX, this.navY, this.navW, this.navH).contains(x, y)) {
         this.categoryScrollTarget = Math.clamp(this.categoryScrollTarget - (float)vertical * 38.0F * this.guiScale, 0.0F, this.categoryScrollMax());
         return true;
      }
      if (new Rect(this.gridX, this.gridY, this.gridW, this.gridH).contains(x, y)) {
         this.itemScrollTarget = Math.clamp(this.itemScrollTarget - (float)vertical * 44.0F * this.guiScale, 0.0F, this.itemScrollMax);
         return true;
      }
      return true;
   }

   private void updateContentLayout() {
      this.visibleEntries = this.entriesForTab(this.activeTab);
      float s = this.guiScale;
      float gap = 8.0F * s;
      // Keep a dedicated gutter even when the scrollbar is hidden, avoiding column jumps.
      float cardsWidth = Math.max(1.0F, this.gridW - 8.0F * s);
      boolean swords = itemsTab(this.activeTab.kind());
      float desiredCardW = (swords ? 210.0F : 96.0F) * s;
      this.columns = Math.max(1, (int)((cardsWidth + gap) / (desiredCardW + gap)));
      this.cardW = Math.max(1.0F, (cardsWidth - gap * (this.columns - 1)) / this.columns);
       this.cardH = swords ? 64.0F * s : this.cardW + 30.0F * s;
      int rows = (this.visibleEntries.size() + this.columns - 1) / this.columns;
      float contentHeight = rows == 0 ? 0.0F : rows * this.cardH + Math.max(0, rows - 1) * gap;
      this.itemScrollMax = Math.max(0.0F, contentHeight - this.gridH);
      this.itemScrollTarget = Math.clamp(this.itemScrollTarget, 0.0F, this.itemScrollMax);
      this.itemScroll = Math.clamp(this.itemScroll, 0.0F, this.itemScrollMax);
      this.categoryScrollTarget = Math.clamp(this.categoryScrollTarget, 0.0F, this.categoryScrollMax());
      this.categoryScroll = Math.clamp(this.categoryScroll, 0.0F, this.categoryScrollMax());
      if (this.itemScrollMax <= 0.5F) {
         this.itemScrollDragging = false;
      }

      this.tabHits.clear();
      float y = this.navY + 9.0F * s - this.categoryScroll;
      String group = "";
      for (Tab tab : this.availableTabs) {
         if (!tab.group().equals(group)) {
            if (!group.isEmpty()) {
               y += 7.0F * s;
            }
            group = tab.group();
            y += 18.0F * s;
         }
         this.tabHits.add(new TabHit(tab, new Rect(this.navX + 6.0F * s, y, this.navW - 12.0F * s, 29.0F * s)));
         y += 29.0F * s;
      }

      this.cardHits.clear();
      for (int i = 0; i < this.visibleEntries.size(); i++) {
         Rect card = this.cardBounds(i);
         if (card.y() + card.h() >= this.gridY && card.y() <= this.gridY + this.gridH) {
            this.cardHits.add(new CardHit(this.visibleEntries.get(i).resourceIndex(), i, card));
         }
      }
   }

   private Rect cardBounds(int index) {
      float gap = 8.0F * this.guiScale;
      return new Rect(this.gridX + index % this.columns * (this.cardW + gap),
         this.gridY + index / this.columns * (this.cardH + gap) - this.itemScroll + (1 - this.cardReveal(index)) * 6 * this.guiScale,
         this.cardW, this.cardH);
   }

   private Rect filterRowBounds() {
      float s = this.guiScale;
      return new Rect(this.gridX, this.navY + 36.0F * s, this.gridW, FILTER_ROW_H * s);
   }

   private void drawFilters(Font font, double mouseX, double mouseY) {
      float s = this.guiScale;
      Rect row = this.filterRowBounds();
      float sortW = Math.min(126.0F * s, row.w() * 0.52F);
      float sortX = row.x() + row.w() - sortW;
      this.sortRect = new Rect(sortX, row.y() + 1.0F * s, sortW, row.h() - 2.0F * s);
      String sortLabel = switch (this.sort) {
         case POPULAR -> "Популярные";
         case NEWEST -> "Сначала новые";
         case OLDEST -> "Сначала старые";
      };
      boolean sortHovered = this.sortRect.contains(mouseX, mouseY);
      float sortHover = this.filterHover("sort", sortHovered);
      UiTextBatch.rect(this.sortRect.x(), this.sortRect.y(), this.sortRect.w(), this.sortRect.h(), 6.0F * s,
         Color.interpolateColors(AccentUtil.dropdown(255.0), AccentUtil.dropdownHover(255.0), sortHover));
      UiTextBatch.stroke(this.sortRect.x(), this.sortRect.y(), this.sortRect.w(), this.sortRect.h(), 6.0F * s, s,
         Color.interpolateColors(AccentUtil.surfaceLine(210.0), AccentUtil.accent(180.0), this.sortAnimation.getValue()));
      String shownSort = this.fit(font, sortLabel, sortW - 22.0F * s);
      UiTextBatch.text(font, shownSort, this.sortRect.x() + 8.0F * s,
         UiTextBatch.centerYCap(font, this.sortRect.y() + this.sortRect.h() * 0.5F), AccentUtil.textPrimary(255.0));
      Font icons = FontRegistry.icons(Math.max(10, Math.round(13.0F * s)));
      String chevron = "\ue5cf";
      UiTextBatch.text(icons, chevron, this.sortRect.x() + this.sortRect.w() - 17.0F * s,
         UiTextBatch.centerYText(icons, chevron, this.sortRect.y() + this.sortRect.h() * 0.5F), AccentUtil.accentIcon(255.0));
      if (sortHovered) this.gui.wantCursor(221188, 3);

      this.typeHits.clear();
      float chipX = row.x() + 1.0F * s - this.filterScroll;
      float chipY = row.y() + 1.0F * s;
      float chipH = row.h() - 2.0F * s;
      float maxChipX = sortX - 7.0F * s;
      this.gui.clip.push(row.x(), row.y(), Math.max(0, maxChipX - row.x()), row.h());
      List<String> types = new ArrayList<>();
      types.add("");
      types.addAll(itemsTab(this.activeTab.kind())
         ? this.tabEntries.getOrDefault(this.activeTab, List.of()).stream().map(CosmeticCatalog.Entry::type).distinct().toList()
         : CosmeticCatalog.types());
      for (String type : types) {
         String label = type.isEmpty() ? "Все" : ClientText.label(CosmeticCatalog.typeTitle(type));
         float chipW = font.getTextWidth(label) + 18.0F * s;
         Rect chip = new Rect(chipX, chipY, chipW, chipH);
         boolean selected = (type.isEmpty() ? "*" : type).equals(this.selectedType);
         if (this.selectedType.isEmpty()) selected = this.activeTab.types().contains(type);
         boolean hovered = chip.contains(mouseX, mouseY) && this.gui.clip.contains(mouseX, mouseY);
          float hv = this.filterHover("type:" + type, hovered && !selected);
          Animation selectedAnimation = this.filterSelection.computeIfAbsent(type, ignored -> UiAnimation.create(180L));
          float selection = UiAnimation.animate(selectedAnimation, selected);
         if (chip.x() + chip.w() >= row.x() && chip.x() <= maxChipX) {
            Color base = Color.interpolateColors(AccentUtil.surface2(255.0), AccentUtil.accentSurface(255.0), selection);
            UiTextBatch.rect(chip.x(), chip.y(), chip.w(), chip.h(), 6.0F * s,
               Color.interpolateColors(base, AccentUtil.surfaceHover(255.0), hv * (1 - selection)));
            if (selection > 0.001F) {
               UiTextBatch.stroke(chip.x(), chip.y(), chip.w(), chip.h(), 6.0F * s, s, AccentUtil.accent(205.0 * selection));
            }
            UiTextBatch.text(font, label, chip.x() + (chip.w() - font.getTextWidth(label)) * 0.5F,
               UiTextBatch.centerYCap(font, chipY + chipH * 0.5F), Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.accentText(255.0), selection));
            if (hovered) this.gui.wantCursor(221188, 3);
            float left = Math.max(row.x(), chip.x()), right = Math.min(maxChipX, chip.x() + chip.w());
            this.typeHits.add(new TypeHit(type, new Rect(left, chip.y(), Math.max(0, right - left), chip.h())));
         }
         chipX += chipW + 5.0F * s;
      }
      float overflow = Math.max(0.0F, chipX + this.filterScroll - 5.0F * s - maxChipX);
      this.filterScrollMax = overflow;
      this.filterScrollTarget = Math.clamp(this.filterScrollTarget, 0.0F, overflow);
      this.filterScroll = Math.clamp(this.filterScroll, 0.0F, overflow);
      UiTextBatch.flushFrame();
      this.filterViewport.update(row.x(), row.y(), Math.max(0, maxChipX - row.x()), row.h(), this.filterScroll, overflow, s, mouseX, mouseY);
      this.filterViewport.fades();
      this.gui.clip.pop();
   }

   private void drawSortPopup(Font font, double mouseX, double mouseY) {
      float s = this.guiScale;
      List<CosmeticSort> options = List.of(CosmeticSort.POPULAR, CosmeticSort.NEWEST, CosmeticSort.OLDEST);
      float rowH = 22.0F * s;
      float open = (float)this.sortAnimation.getValue();
      Rect popup = this.sortPopupBounds();
      this.gui.clip.push(popup.x(), popup.y(), popup.w(), popup.h());
      float previousAlpha = Color.getGlobalAlpha();
      Color.globalAlpha(previousAlpha * open);
      float top = popup.y() - (1 - open) * 5 * s;
      float fullHeight = options.size() * rowH + 6 * s;
      UiTextBatch.rect(popup.x(), top, popup.w(), fullHeight, 6 * s, AccentUtil.dropdown(255));
      UiTextBatch.stroke(popup.x(), top, popup.w(), fullHeight, 6 * s, s, AccentUtil.surfaceLine(255));
      for (int i = 0; i < options.size(); i++) {
         CosmeticSort option = options.get(i);
         Rect bounds = new Rect(this.sortRect.x() + 3.0F * s,
            top + 3 * s + i * rowH, this.sortRect.w() - 6.0F * s, rowH);
         boolean hovered = this.sortOpen && open > 0.85F && bounds.contains(mouseX, mouseY) && this.gui.clip.contains(mouseX, mouseY);
         float hv = this.filterHover("sort-option:" + option, hovered);
         boolean selected = option == this.sort;
         if (hv > 0.001F || selected) {
            UiTextBatch.rect(bounds.x(), bounds.y(), bounds.w(), bounds.h(), 4.0F * s,
               selected ? AccentUtil.accentSurface(255.0) : AccentUtil.dropdownHover(255.0 * hv));
         }
         String text = switch (option) {
            case POPULAR -> "Популярные";
            case NEWEST -> "Сначала новые";
            case OLDEST -> "Сначала старые";
         };
         UiTextBatch.text(font, this.fit(font, text, bounds.w() - 12 * s), bounds.x() + 6.0F * s,
            UiTextBatch.centerYCap(font, bounds.y() + bounds.h() * 0.5F), selected ? AccentUtil.accentText(255.0) : AccentUtil.textSecondary(255.0));
         if (hovered) this.gui.wantCursor(221188, 4);
      }
      Color.globalAlpha(previousAlpha);
      this.gui.clip.pop();
   }

   private Rect sortPopupBounds() {
      return new Rect(this.sortRect.x(), this.sortRect.y() + this.sortRect.h() + 4 * this.guiScale,
         this.sortRect.w(), 72 * this.guiScale * (float)this.sortAnimation.getValue());
   }

   private float filterHover(String key, boolean hovered) {
      Animation animation = this.filterHover.computeIfAbsent(key, ignored -> UiAnimation.create(150L));
      return UiAnimation.animate(animation, hovered);
   }

   private void updateItemScrollFromMouse(double mouseY) {
      this.itemScroll = this.itemViewport.drag(mouseY);
      this.itemScrollTarget = this.itemScroll;
      this.updateContentLayout();
   }

   private Font bodyFont() {
      return FontRegistry.sfmedium(Math.max(9, Math.round(10.5F * this.guiScale)));
   }

   private Font nameFont() {
      return FontRegistry.sfbold(Math.max(10, Math.round(11.5F * this.guiScale)));
   }

   private Rect searchClearBounds() {
      float s = this.guiScale;
      return new Rect(this.searchX + this.searchW - 26.0F * s, this.searchY + 3.0F * s, 22.0F * s, this.searchH - 6.0F * s);
   }

   private float searchTextWidth() {
      return Math.max(1.0F, this.searchW - (this.search.text().isEmpty() ? 38.0F : 60.0F) * this.guiScale);
   }

   private void updateSearchViewport(Font font) {
      String query = this.search.text();
      int caret = Mth.clamp(this.search.caret, 0, query.length());
      float caretX = font.getTextWidth(query.substring(0, caret));
      float caretWidth = Math.max(1.0F, this.guiScale);
      float width = this.searchTextWidth();
      float maxScroll = Math.max(0.0F, font.getTextWidth(query) + caretWidth - width);
      this.searchScroll = Math.clamp(this.searchScroll, 0.0F, maxScroll);
      if (caretX < this.searchScroll) {
         this.searchScroll = caretX;
      } else if (caretX + caretWidth > this.searchScroll + width) {
         this.searchScroll = caretX + caretWidth - width;
      }
   }

   private int searchCaretAt(double mouseX) {
      Font font = this.searchFont();
      String query = this.search.text();
      float targetX = (float)mouseX - this.searchX - 30.0F * this.guiScale + this.searchScroll;
      float previousWidth = 0.0F;
      for (int i = 0; i < query.length(); i++) {
         float width = font.getTextWidth(query.substring(0, i + 1));
         if (targetX < (previousWidth + width) * 0.5F) {
            return i;
         }
         previousWidth = width;
      }
      return query.length();
   }

   private void updateFrameLayout() {
      this.updateLayout();
      long now = System.nanoTime();
      float dt = this.lastFrameNanos == 0L ? 0.016F : Math.clamp((now - this.lastFrameNanos) / 1.0E9F, 0.0F, 0.1F);
      this.lastFrameNanos = now;
      this.categoryScroll = tech.templar.util.render.UiAnimation.approach(this.categoryScroll, this.categoryScrollTarget, dt, 150.0F);
      this.itemScroll = tech.templar.util.render.UiAnimation.approach(this.itemScroll, this.itemScrollTarget, dt, 150.0F);
      this.filterScroll = tech.templar.util.render.UiAnimation.approach(this.filterScroll, this.filterScrollTarget, dt, 150.0F);
      if (!this.previewDragging && Math.abs(this.previewYawVelocity) > 0.01F) {
         float retention = (float)Math.exp(-dt * 18.0F);
         this.previewYaw += this.previewYawVelocity * (1 - retention) / 18.0F;
         this.previewYawVelocity *= retention;
      }
      this.updateContentLayout();
      this.itemViewport.update(this.gridX, this.gridY, this.gridW, this.gridH, this.itemScroll, this.itemScrollMax,
         this.guiScale, mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
      UiAnimation.animate(this.sortAnimation, this.sortOpen);
   }

   public void render() {
      this.updateLayout();
      this.updateContentLayout();
      UiAnimation.animate(this.sortAnimation, this.sortOpen);

      double mouseX = mc.mouseHandler.xpos();
      double mouseY = mc.mouseHandler.ypos();
      float s = this.guiScale;
      Font body = this.bodyFont();
      Font name = this.nameFont();
      Font groupFont = FontRegistry.sfbold(Math.max(8, Math.round(9.0F * s)));

      UiTextBatch.beginBatchFrame(1.0F);
      this.drawPanelChrome(body);
      UiTextBatch.flushFrame();

      this.categoryViewport.update(this.navX, this.navY, this.navW, this.navH, this.categoryScroll, this.categoryScrollMax(), s, mouseX, mouseY);
      this.gui.clip.push(this.navX, this.navY, this.navW, this.navH);
      this.drawTabs(groupFont, body, mouseX, mouseY);
      UiTextBatch.flushFrame();
      this.categoryViewport.fades();
      this.categoryViewport.bar();
      this.gui.clip.pop();

      this.itemViewport.update(this.gridX, this.gridY, this.gridW, this.gridH, this.itemScroll, this.itemScrollMax, s, mouseX, mouseY);
      this.gui.clip.push(this.gridX, this.gridY, this.gridW, this.gridH);
      this.drawCards(name, body, mouseX, mouseY);
      UiTextBatch.flushFrame();
      // Badges must be submitted after textures: batches draw all rectangles before images.
      UiTextBatch.beginBatchFrame(1.0F);
      this.drawSelectionBadges();
      UiTextBatch.flushFrame();
      this.itemViewport.fades();
      this.itemViewport.bar();
      UiTextBatch.flushFrame();
      this.gui.clip.pop();
       UiTextBatch.beginBatchFrame(1.0F);
       this.drawFilters(body, mouseX, mouseY);
       UiTextBatch.flushFrame();
       if (this.sortAnimation.getValue() > 0.001) {
          UiTextBatch.beginBatchFrame(1.0F);
          this.drawSortPopup(body, mouseX, mouseY);
          UiTextBatch.flushFrame();
       }
      UiTextBatch.beginBatchFrame(1.0F);
      this.drawCardTooltip(name, body, mouseX, mouseY);
      UiTextBatch.endBatchFrame();
   }

   public void renderSearch(float x, float y, float width, float height, float scale, double mouseX, double mouseY) {
      this.guiScale = scale;
      this.searchX = x;
      this.searchY = y;
      this.searchW = width;
      this.searchH = height;
      float s = this.guiScale;
      Font body = this.searchFont();
      Font iconFont = FontRegistry.icons(Math.max(10, Math.round(13.0F * s)));
      float searchMidY = this.searchY + this.searchH * 0.5F;
      boolean searchHovered = new Rect(this.searchX, this.searchY, this.searchW, this.searchH).contains(mouseX, mouseY);
      this.gui.searchHoveredAnimation.animate(searchHovered && !this.search.focused);
      this.gui.searchHoveredAnimation.update();
      float hover = (float)this.gui.searchHoveredAnimation.getValue();
      float focus = UiAnimation.animate(this.searchFocusAnimation, this.search.focused);
      UiTextBatch.rect(this.searchX, this.searchY, this.searchW, this.searchH, 7.0F * s, AccentUtil.surfaceLine(70.0 + 30.0 * focus));
      UiTextBatch.rect(this.searchX + s, this.searchY + s, this.searchW - 2.0F * s, this.searchH - 2.0F * s,
         6.0F * s, Color.interpolateColors(AccentUtil.surface(255.0),
            AccentUtil.surfaceHover(255.0), Math.max(focus, hover)));
      if (searchHovered) {
         this.gui.wantCursor(this.search.focused ? 221186 : 221188, 3);
      }
      SearchGlyph.draw(this.searchX + 16.0F * s, searchMidY, 13.0F * s,
         this.search.focused ? AccentUtil.accentText(245.0) : AccentUtil.accentIcon(205.0 + 35.0F * hover));
      String cross = "\ue5cd";
      if (!this.search.text().isEmpty()) {
         Rect clear = this.searchClearBounds();
         boolean clearHovered = clear.contains(mouseX, mouseY);
         float clearHover = this.filterHover("clear-search", clearHovered);
         if (clearHover > 0.001F) {
            UiTextBatch.rect(clear.x(), clear.y(), clear.w(), clear.h(), 5.0F * s, AccentUtil.highlight(14.0 * clearHover));
         }
         UiTextBatch.text(iconFont, cross,
            clear.x() + (clear.w() - iconFont.getTextWidth(cross)) * 0.5F,
            UiTextBatch.centerYCap(iconFont, clear.y() + clear.h() * 0.5F),
            clearHovered ? AccentUtil.textPrimary(255.0) : AccentUtil.textMuted(205.0));
      }
      UiTextBatch.flushFrame();
      this.gui.clip.push(this.searchX + 30.0F * s, this.searchY, this.searchTextWidth(), this.searchH);
      try {
         UiTextBatch.beginBatchFrame(1.0F);
         this.drawSearchText(body);
         UiTextBatch.flushFrame();
      } finally {
         this.gui.clip.pop();
      }
   }

    private void drawPanelChrome(Font body) {
       float s = this.guiScale;
       // Keep world colors out of the inventory surfaces and text.
       UiTextBatch.rect(this.windowX, this.windowY, this.windowW, this.windowH, PANEL_RADIUS * s, AccentUtil.bg(255.0));
       UiTextBatch.rect(this.navX + this.navW + 3.0F * s, this.navY, s, this.navH, 0.0F, AccentUtil.surfaceLine(255.0));
       Font heading = FontRegistry.sfbold(Math.max(10, Math.round(14.0F * s)));
       Font countFont = FontRegistry.sfmedium(Math.max(8, Math.round(10.0F * s)));
       int total = itemsTab(this.activeTab.kind()) ? this.tabEntries.getOrDefault(this.activeTab, List.of()).size()
          : this.selectedType.equals("*")
          ? CosmeticCatalog.size()
          : this.selectedType.isEmpty()
             ? this.tabEntries.getOrDefault(this.activeTab, List.of()).size()
             : (int)CosmeticCatalog.entries().stream().filter(entry -> this.selectedType.equals(entry.type())).count();
       String count = this.search.text().isBlank() ? Integer.toString(total) : this.visibleEntries.size() + " / " + total;
       float countW = countFont.getTextWidth(count) + 12.0F * s;
         float titleX = this.gridX + 22.0F * s;
         float midY = this.navY + 14.0F * s;
         String sectionLabel = this.selectedType.equals("*") && !itemsTab(this.activeTab.kind())
            ? ClientText.label("Косметика") : this.selectedType.isEmpty() || itemsTab(this.activeTab.kind())
            ? ClientText.label(this.activeTab.label()) : ClientText.label(CosmeticCatalog.typeTitle(this.selectedType));
         String title = this.fit(heading, sectionLabel, this.gridW - 38.0F * s - countW);
        float countX = titleX + heading.getTextWidth(title) + 8.0F * s;
        this.drawTabIcon(this.activeTab.kind(), this.gridX, midY - 7.0F * s,
           14.0F * s, AccentUtil.accentIcon(255.0), AccentUtil.bg(255.0));
        UiTextBatch.text(heading, title, titleX, UiTextBatch.centerYText(heading, title, midY), AccentUtil.textPrimary(255.0));
       UiTextBatch.rect(countX, midY - 9.0F * s, countW, 18.0F * s, 5.0F * s, AccentUtil.surface2(255.0));
        UiTextBatch.text(countFont, count, countX + 6.0F * s, UiTextBatch.centerYText(countFont, count, midY), AccentUtil.textSecondary(255.0));
      if (itemsTab(this.activeTab.kind())) {
         return;
      }

      UiTextBatch.rect(this.previewX, this.previewY, this.previewW, this.previewH, PANEL_RADIUS * s,
          AccentUtil.surface(255.0));
       UiTextBatch.stroke(this.previewX, this.previewY, this.previewW, this.previewH, PANEL_RADIUS * s, s, AccentUtil.surfaceLine(255.0));
       String previewLabel = this.fit(body, ClientText.label("Превью"), this.previewW - 24.0F * s);
       UiTextBatch.text(body, previewLabel,
          this.previewX + 12.0F * s,
          UiTextBatch.centerYCap(body, this.previewY + 16.0F * s), AccentUtil.textSecondary(255.0));
       UiTextBatch.rect(this.previewX + 12.0F * s, this.previewY + 30.0F * s, this.previewW - 24.0F * s,
          s, 0.0F, AccentUtil.surfaceLine(255.0));
       String hint = this.fit(countFont, ClientText.label("Перетащите для вращения"), this.previewW - 20.0F * s);
       UiTextBatch.text(countFont, hint, this.previewX + (this.previewW - countFont.getTextWidth(hint)) * 0.5F,
          UiTextBatch.centerYCap(countFont, this.previewY + this.previewH - 13.0F * s), AccentUtil.textMuted(255.0));
   }

   private void drawSearchText(Font font) {
      this.updateSearchViewport(font);
      float s = this.guiScale;
      float midY = this.searchY + this.searchH * 0.5F;
      float textX = this.searchX + 30.0F * s - this.searchScroll;
      String query = this.search.text();
      int caret = Mth.clamp(this.search.caret, 0, query.length());
      float caretX = textX + font.getTextWidth(query.substring(0, caret));
      float textH = Math.min(this.searchH - 2.0F * s, font.getTextHeight() + 2.0F * s);
      if (this.search.focused && this.search.selectionAnchor != -1) {
         int anchor = Mth.clamp(this.search.selectionAnchor, 0, query.length());
         float anchorX = textX + font.getTextWidth(query.substring(0, anchor));
         UiTextBatch.rect(Math.min(anchorX, caretX), midY - textH * 0.5F, Math.abs(caretX - anchorX), textH,
            1.0F * s, AccentUtil.accent(75.0));
      }
      if (query.isEmpty()) {
          String placeholder = ClientText.label(switch (this.activeTab.kind()) {
             case ITEMS -> "Найти меч...";
             case MACES -> "Найти булаву...";
             case BOWS -> "Найти лук...";
             default -> "Найти косметику...";
          });
         UiTextBatch.text(font, this.fit(font, placeholder, this.searchTextWidth()), textX,
            UiTextBatch.centerYCap(font, midY), AccentUtil.textMuted(190.0));
      } else {
         UiTextBatch.text(font, query, textX, UiTextBatch.centerYCap(font, midY), AccentUtil.textPrimary(255.0));
      }
      long now = System.currentTimeMillis();
      if (this.search.focused && (now - this.search.lastInputAt < 600L || (now / 500L & 1L) == 0L)) {
         UiTextBatch.rect(caretX, midY - textH * 0.5F, Math.max(1.0F, s), textH, 0.5F, AccentUtil.accentText(230.0));
      }
   }

   private void drawTabs(Font groupFont, Font body, double mouseX, double mouseY) {
      float s = this.guiScale;
      for (TabHit hit : this.tabHits) {
         if (hit.tab() == this.activeTab) {
            float target = (hit.rect().y() - this.navY + this.categoryScroll) / s;
            if (!this.tabIndicatorInitialized) {
               this.tabIndicator.setValue(target);
               this.tabIndicatorInitialized = true;
            }
            UiAnimation.animate(this.tabIndicator, target);
            UiTextBatch.rect(hit.rect().x(), this.navY + (float)this.tabIndicator.getValue() * s - this.categoryScroll,
               hit.rect().w(), hit.rect().h(), 7 * s, AccentUtil.accentSurface(255));
            break;
         }
      }
      String currentGroup = "";
      for (TabHit hit : this.tabHits) {
         Tab tab = hit.tab();
         Rect row = hit.rect();
         if (!tab.group().equals(currentGroup)) {
            currentGroup = tab.group();
            UiTextBatch.text(groupFont, this.fit(groupFont, ClientText.label(currentGroup), this.navW - 24.0F * s), this.navX + 12.0F * s,
               UiTextBatch.centerYCap(groupFont, row.y() - 10.5F * s), AccentUtil.textMuted(155.0));
         }

         boolean hovered = row.contains(mouseX, mouseY)
            && new Rect(this.navX, this.navY, this.navW, this.navH).contains(mouseX, mouseY);
         boolean selected = tab == this.activeTab;
         Animation selectedAnimation = this.tabSelection.computeIfAbsent(tab, ignored -> {
            Animation created = UiAnimation.create(180L);
            created.setValue(tab == this.activeTab ? 1 : 0);
            return created;
         });
         float selection = UiAnimation.animate(selectedAnimation, selected);
         float hv = this.hover(tab, hovered && !selected);
         if (hv > 0.01F) {
              UiTextBatch.rect(row.x(), row.y(), row.w(), row.h(), 7.0F * s, AccentUtil.surfaceHover(255.0 * hv));
         }

          float shift = 0.0F;
         Color iconColor = Color.interpolateColors(AccentUtil.textMuted(255), AccentUtil.accentText(255), Math.max(selection, hv * 0.7F));
         Color labelColor = Color.interpolateColors(
            Color.interpolateColors(AccentUtil.textSecondary(255), AccentUtil.textPrimary(255), hv * 0.6F), AccentUtil.accentText(255), selection);
          Color iconCutout = Color.interpolateColors(AccentUtil.bg(255), AccentUtil.accentSurface(255), selection);
         this.drawTabIcon(tab.kind(), row.x() + 12.0F * s + shift, row.y() + (row.h() - 14.0F * s) * 0.5F,
            14.0F * s, iconColor, iconCutout);
          String count = Integer.toString(this.tabEntries.getOrDefault(tab, List.of()).size());
          float countW = Math.max(21.0F * s, groupFont.getTextWidth(count) + 8.0F * s);
          float countX = row.x() + row.w() - 6.0F * s - countW;
          UiTextBatch.rect(countX, row.y() + (row.h() - 16.0F * s) * 0.5F, countW, 16.0F * s, 4.0F * s,
             selected ? AccentUtil.surface(255.0) : AccentUtil.surface2(255.0));
          UiTextBatch.text(groupFont, count, countX + (countW - groupFont.getTextWidth(count)) * 0.5F,
             UiTextBatch.centerYCap(groupFont, row.y() + row.h() * 0.5F), AccentUtil.textSecondary(255.0));
          UiTextBatch.text(body, this.fit(body, ClientText.label(tab.label()), countX - row.x() - 39.0F * s), row.x() + 34.0F * s,
             UiTextBatch.centerYCap(body, row.y() + row.h() * 0.5F), labelColor);
         if (hovered) this.gui.wantCursor(221188, 2);
      }
   }

   private void drawTabIcon(Kind kind, float x, float y, float size, Color color, Color cutout) {
      float u = size / 14.0F;
      switch (kind) {
          case HATS -> {
             // Visible bounds are centered at (7, 7), the same optical center as the slot.
             this.iconRect(x + 3*u, y + 2*u, 8*u, 8*u, color);
             this.iconRect(x + 1*u, y + 10*u, 12*u, 2*u, color);
             this.iconRect(x + 3*u, y + 7*u, 8*u, 1.5F*u, cutout);
         }
         case MASKS -> {
            this.iconRect(x + 2*u, y + 3*u, 10*u, 7*u, color);
            this.iconRect(x + 4*u, y + 5*u, 2*u, 1.4F*u, cutout);
            this.iconRect(x + 8*u, y + 5*u, 2*u, 1.4F*u, cutout);
            this.iconRect(x + 5*u, y + 8*u, 4*u, 1*u, cutout);
         }
         case GLASSES -> {
            this.iconRect(x + 1*u, y + 4*u, 5*u, 4*u, color);
            this.iconRect(x + 8*u, y + 4*u, 5*u, 4*u, color);
            this.iconRect(x + 2*u, y + 5*u, 3*u, 2*u, cutout);
            this.iconRect(x + 9*u, y + 5*u, 3*u, 2*u, cutout);
            this.iconRect(x + 6*u, y + 5*u, 2*u, 1*u, color);
         }
         case CAPES -> {
            this.iconRect(x + 3*u, y + 1*u, 8*u, 2*u, color);
            this.iconRect(x + 4*u, y + 3*u, 6*u, 2*u, color);
            this.iconRect(x + 5*u, y + 5*u, 4*u, 2*u, color);
            this.iconRect(x + 6*u, y + 7*u, 2*u, 3*u, color);
         }
         case WINGS -> {
            this.iconRect(x + 6*u, y + 2*u, 2*u, 10*u, color);
            this.iconRect(x + 1*u, y + 3*u, 4*u, 2*u, color);
            this.iconRect(x + 2*u, y + 6*u, 3*u, 2*u, color);
            this.iconRect(x + 9*u, y + 3*u, 4*u, 2*u, color);
            this.iconRect(x + 9*u, y + 6*u, 3*u, 2*u, color);
         }
         case BACKPACKS -> {
            this.iconRect(x + 3*u, y + 2*u, 8*u, 9*u, color);
            this.iconRect(x + 5*u, y + 1*u, 4*u, 2*u, color);
            this.iconRect(x + 4*u, y + 6*u, 6*u, 1.4F*u, cutout);
            this.iconRect(x + 5*u, y + 8*u, 4*u, 2*u, cutout);
         }
         case BELTS -> {
            this.iconRect(x + 1*u, y + 5*u, 12*u, 4*u, color);
            this.iconRect(x + 6*u, y + 4*u, 3*u, 6*u, cutout);
            this.iconRect(x + 7*u, y + 5*u, 1*u, 4*u, color);
         }
         case CLOTHES -> {
            this.iconRect(x + 4*u, y + 2*u, 6*u, 9*u, color);
            this.iconRect(x + 1*u, y + 3*u, 4*u, 3*u, color);
            this.iconRect(x + 9*u, y + 3*u, 4*u, 3*u, color);
            this.iconRect(x + 6*u, y + 4*u, 2*u, 4*u, cutout);
         }
         case FOOTWEAR -> {
            this.iconRect(x + 2*u, y + 4*u, 5*u, 5*u, color);
            this.iconRect(x + 6*u, y + 7*u, 6*u, 2*u, color);
            this.iconRect(x + 2*u, y + 10*u, 10*u, 2*u, color);
         }
         case JEWELRY -> {
            this.iconRect(x + 5*u, y + 1*u, 4*u, 2*u, color);
            this.iconRect(x + 3*u, y + 3*u, 8*u, 2*u, color);
            this.iconRect(x + 4*u, y + 5*u, 6*u, 2*u, color);
            this.iconRect(x + 5*u, y + 7*u, 4*u, 2*u, color);
            this.iconRect(x + 6*u, y + 9*u, 2*u, 2*u, color);
         }
         case PETS -> {
            this.iconRect(x + 4*u, y + 6*u, 6*u, 5*u, color);
            this.iconRect(x + 2*u, y + 3*u, 2*u, 2*u, color);
            this.iconRect(x + 5*u, y + 1*u, 2*u, 3*u, color);
            this.iconRect(x + 8*u, y + 1*u, 2*u, 3*u, color);
            this.iconRect(x + 11*u, y + 3*u, 2*u, 2*u, color);
         }
         case ITEMS -> {
            this.iconRect(x + 6*u, y + 1*u, 2*u, 7*u, color);
            this.iconRect(x + 5*u, y + 3*u, 4*u, 5*u, color);
            this.iconRect(x + 3*u, y + 8*u, 8*u, 2*u, color);
            this.iconRect(x + 6*u, y + 10*u, 2*u, 3*u, color);
         }
         case MACES -> {
            this.iconRect(x + 6*u, y + 6*u, 2*u, 7*u, color);
            this.iconRect(x + 3*u, y + 1*u, 8*u, 5*u, color);
            this.iconRect(x + 4*u, y + 3*u, 6*u, 1.4F*u, cutout);
         }
         case BOWS -> {
            this.iconRect(x + 3*u, y + 1*u, 2*u, 12*u, color);
            this.iconRect(x + 5*u, y + 1*u, 4*u, 1.5F*u, color);
            this.iconRect(x + 5*u, y + 11.5F*u, 4*u, 1.5F*u, color);
            this.iconRect(x + 8*u, y + 3*u, 2*u, 8*u, color);
            this.iconRect(x + 5*u, y + 6.5F*u, 6*u, 1*u, cutout);
         }
      }
   }

   private void iconRect(float x, float y, float w, float h, Color color) {
      UiTextBatch.rect(x, y, w, h, Math.min(w, h) * 0.25F, color);
   }

   private void drawCards(Font nameFont, Font body, double mouseX, double mouseY) {
      float s = this.guiScale;
      if (this.visibleEntries.isEmpty()) {
          String empty = ClientText.label("Ничего не найдено");
          String hint = this.search.text().isBlank() ? ClientText.label("Попробуйте другой фильтр") : ClientText.label("Попробуйте другой запрос");
         empty = this.fit(body, empty, this.gridW - 12.0F * s);
         hint = this.fit(nameFont, hint, this.gridW - 12.0F * s);
         float midY = this.gridY + this.gridH * 0.5F;
         float lineGap = Math.min(this.gridH * 0.25F, Math.max(18.0F * s, body.getTextHeight() + 4.0F * s));
         UiTextBatch.text(body, empty,
            this.gridX + this.gridW * 0.5F - body.getTextWidth(empty) * 0.5F,
            UiTextBatch.centerYCap(body, midY - lineGap * 0.5F), AccentUtil.textSecondary(220.0));
         UiTextBatch.text(nameFont, hint,
            this.gridX + this.gridW * 0.5F - nameFont.getTextWidth(hint) * 0.5F,
            UiTextBatch.centerYCap(nameFont, midY + lineGap * 0.5F), AccentUtil.textMuted(170.0));
         return;
      }

      for (int i = 0; i < this.visibleEntries.size(); i++) {
         CosmeticCatalog.Entry entry = this.visibleEntries.get(i);
         Rect card = this.cardBounds(i);
          float reveal = this.cardReveal(i);
          float x = card.x();
          float y = card.y();
         if (y + this.cardH < this.gridY || y > this.gridY + this.gridH) {
            continue;
         }

         boolean hovered = !this.searchDragging && !this.itemScrollDragging && card.contains(mouseX, mouseY)
            && new Rect(this.gridX, this.gridY, this.gridW, this.gridH).contains(mouseX, mouseY);
          boolean selected = this.isSelected(entry.resourceIndex());
          float selection = this.selection(entry.resourceIndex(), selected);
          float hv = this.hover(entry.resourceIndex(), hovered);
           float bodyAlpha = 1.0F;
          Color fill = Color.interpolateColors(AccentUtil.surface(255.0 * bodyAlpha * reveal), AccentUtil.surfaceHover(255.0 * bodyAlpha * reveal), hv);
          UiTextBatch.rect(x, y, this.cardW, this.cardH, CARD_RADIUS * s, fill);
          UiTextBatch.stroke(x, y, this.cardW, this.cardH, CARD_RADIUS * s, (1 + 0.2F * selection) * s,
             Color.interpolateColors(AccentUtil.surfaceLine(180.0 * reveal), AccentUtil.accent(255.0 * reveal), selection));

         if (itemsTab(this.activeTab.kind())) {
            float badgeSpace = selected ? 70.0F * s : 0.0F;
            float textX = x + 68.0F * s;
            float textWidth = this.cardW - 80.0F * s;
            String shown = this.fit(nameFont, entry.resourceIndex() == 0 ? ClientText.label(entry.name()) : entry.name(), textWidth - badgeSpace);
            UiTextBatch.text(nameFont, shown, textX,
               UiTextBatch.centerYCap(nameFont, y + this.cardH * 0.34F), AccentUtil.textPrimary(245.0));
            String detail = this.fit(body, ClientText.label(entry.resourceIndex() == 0 ? "Стандартный вид" : switch (this.activeTab.kind()) {
               case MACES -> "Булава";
               case BOWS -> "Лук";
               default -> "Незеритовый меч";
            }), textWidth);
            UiTextBatch.text(body, detail, textX,
               UiTextBatch.centerYCap(body, y + this.cardH * 0.72F), AccentUtil.textMuted(185.0));
            continue;
         }

          // Full model thumbnails are submitted during native GUI extraction.
         String shown = this.fit(nameFont, entry.name(), this.cardW - 10.0F * s);
          UiTextBatch.text(nameFont, shown, x + this.cardW * 0.5F - nameFont.getTextWidth(shown) * 0.5F,
             UiTextBatch.centerYCap(nameFont, y + this.cardH - 12.5F * s), AccentUtil.textPrimary(245.0 * reveal));
      }

   }

   private void drawSelectionBadges() {
      float s = this.guiScale;
       Font font = FontRegistry.icons(Math.max(11, Math.round(14.0F * s)));
       for (CardHit hit : this.cardHits) {
         float selection = this.selection(hit.index(), this.isSelected(hit.index()));
         if (selection <= 0.001F) {
             continue;
          }
          String check = "\ue5ca";
          float x = hit.rect().x() + hit.rect().w() - 16.0F * s;
          float y = hit.rect().y() + 5.0F * s;
          UiTextBatch.text(font, check, x, UiTextBatch.centerYText(font, check, y + 5.0F * s), AccentUtil.accentText(255.0 * selection));
      }
   }

   private void drawCardTooltip(Font nameFont, Font body, double mouseX, double mouseY) {
      CardTooltip tooltip = this.cardTooltip(nameFont, body, mouseX, mouseY);
      if (tooltip == null) {
         return;
      }
      Rect bounds = tooltip.bounds();
      float s = this.guiScale;
      float padding = 9.0F * s;
      UiTextBatch.rect(bounds.x() - 1.0F, bounds.y() - 1.0F, bounds.w() + 2.0F, bounds.h() + 2.0F, 7.0F * s + 1.0F, AccentUtil.surfaceLine(190.0));
      UiTextBatch.rect(bounds.x(), bounds.y(), bounds.w(), bounds.h(), 7.0F * s, AccentUtil.surface(255.0 * UiTextBatch.bodyAlpha()));
      UiTextBatch.text(nameFont, tooltip.name(), bounds.x() + padding,
         UiTextBatch.centerYCap(nameFont, bounds.y() + padding + nameFont.getTextHeight() * 0.5F), AccentUtil.textPrimary(255.0));
      UiTextBatch.text(body, tooltip.action(), bounds.x() + padding,
         UiTextBatch.centerYCap(body, bounds.y() + bounds.h() - padding - body.getTextHeight() * 0.5F), AccentUtil.textSecondary(220.0));
   }

   private CardTooltip cardTooltip(Font nameFont, Font body, double mouseX, double mouseY) {
      if (this.sortOpen || this.sortAnimation.getValue() > 0.001 || this.searchDragging || this.itemScrollDragging || this.categoryScrollDragging || this.previewDragging
         || !new Rect(this.gridX, this.gridY, this.gridW, this.gridH).contains(mouseX, mouseY)) {
         return null;
      }
      for (CardHit hit : this.cardHits) {
         if (!hit.rect().contains(mouseX, mouseY)) {
            continue;
         }
         float s = this.guiScale;
         float padding = 9.0F * s;
          float maxWidth = Math.max(1.0F, this.gridW - 2.0F * padding - 8.0F * s);
         boolean swords = itemsTab(this.activeTab.kind());
         String name = swords ? this.itemCatalog().name(hit.index()) : CosmeticCatalog.name(hit.index());
         name = this.fit(nameFont, swords && hit.index() == 0 ? ClientText.label(name) : name, maxWidth);
         String hint = swords
            ? (this.isSelected(hit.index()) ? (hit.index() == 0 ? "Стандартный вид выбран" : "Нажмите, чтобы вернуть стандартный вид") : "Нажмите, чтобы выбрать")
            : (this.isSelected(hit.index()) ? "Нажмите, чтобы снять" : "Нажмите, чтобы надеть");
          String action = this.fit(body, ClientText.label(hint), maxWidth);
         float width = Math.max(nameFont.getTextWidth(name), body.getTextWidth(action)) + 2.0F * padding;
         float nameH = nameFont.getTextHeight();
         float height = nameH + body.getTextHeight() + 5.0F * s + 2.0F * padding;
          float x = Math.clamp((float)mouseX + 12.0F * s, this.gridX, Math.max(this.gridX, this.gridX + this.gridW - width));
         float y = (float)mouseY + 16.0F * s;
         if (y + height > this.windowY + this.windowH) {
            y = (float)mouseY - height - 10.0F * s;
         }
         y = Math.max(this.windowY, y);
         return new CardTooltip(name, action, new Rect(x, y, width, height));
      }
      return null;
   }

   private float categoryScrollMax() {
      int groups = 0;
      String group = "";
      for (Tab tab : this.availableTabs) {
         if (!tab.group().equals(group)) {
            group = tab.group();
            groups++;
         }
      }
      float content = (9.0F + groups * 18.0F + Math.max(0, groups - 1) * 7.0F + this.availableTabs.size() * 29.0F) * this.guiScale;
      return Math.max(0.0F, content - this.navH);
   }

   private boolean isSelected(int index) {
      return itemsTab(this.activeTab.kind()) ? this.itemCatalog().isSelected(index) : CosmeticCatalog.isSelected(index);
   }

   private List<CosmeticCatalog.Entry> entriesForTab(Tab tab) {
      List<CosmeticCatalog.Entry> entries = itemsTab(tab.kind()) ? this.tabEntries.getOrDefault(tab, List.of())
         : this.selectedType.equals("*")
         ? CosmeticCatalog.entries()
         : this.selectedType.isEmpty() ? this.tabEntries.getOrDefault(tab, List.of())
         : CosmeticCatalog.entries().stream().filter(entry -> this.selectedType.equals(entry.type())).toList();
      String query = this.search.text().trim().toLowerCase(Locale.ROOT);
      Comparator<CosmeticCatalog.Entry> comparator = switch (this.sort) {
         case POPULAR -> Comparator.comparingInt(CosmeticCatalog.Entry::popularity).reversed()
            .thenComparing(CosmeticCatalog.Entry::name, String.CASE_INSENSITIVE_ORDER);
         case NEWEST -> Comparator.comparing(CosmeticCatalog.Entry::addedDate).reversed()
            .thenComparing(Comparator.comparingInt(CosmeticCatalog.Entry::resourceIndex).reversed());
         case OLDEST -> Comparator.comparing(CosmeticCatalog.Entry::addedDate)
            .thenComparingInt(CosmeticCatalog.Entry::resourceIndex);
      };
      return entries.stream().filter(entry -> query.isEmpty() || entry.name().toLowerCase(Locale.ROOT).contains(query)
            || ClientText.label(entry.name()).toLowerCase(Locale.ROOT).contains(query))
         .sorted(comparator).toList();
   }

   private boolean entryBelongsToTab(CosmeticCatalog.Entry entry, Tab tab) {
      return tab.types().contains(entry.type().toLowerCase(Locale.ROOT));
   }

   private void setCamera(View view) {
      long now = System.nanoTime();
      Camera current = this.camera(now);
      this.cameraFromYaw = current.yaw();
      this.cameraFromZoom = current.zoom();
      this.cameraFromYOffset = current.yOffset();
      this.cameraTargetYaw = view == View.BACK ? 180.0F : 0.0F;
       this.cameraTargetZoom = 1.0F;
       this.cameraTargetYOffset = 0.0F;
      this.cameraTransitionStart = now;
   }

   private Camera camera(long now) {
      float t = Math.clamp((now - this.cameraTransitionStart) / (float)CAMERA_TIME_NANOS, 0.0F, 1.0F);
      float eased = UiAnimation.easeOutCubic(t);
      return new Camera(
         Mth.lerp(eased, this.cameraFromYaw, this.cameraTargetYaw),
         Mth.lerp(eased, this.cameraFromZoom, this.cameraTargetZoom),
         Mth.lerp(eased, this.cameraFromYOffset, this.cameraTargetYOffset)
      );
   }

   private float hover(Object key, boolean hovered) {
      Animation animation = key instanceof Tab tab
         ? this.tabHover.computeIfAbsent(tab, ignored -> UiAnimation.create(150L))
         : this.cardHover.computeIfAbsent((Integer)key, ignored -> UiAnimation.create(150L));
      return UiAnimation.animate(animation, hovered);
   }

   private void updateLayout() {
      float s = this.guiScale;
      float gap = 8.0F * s;
      this.navX = this.windowX;
      this.navY = this.windowY + 10.0F * s;
       this.navW = Math.min(136.0F * s, this.windowW * 0.25F);
      this.navH = Math.max(1.0F, this.windowH - 10.0F * s);
       this.previewW = itemsTab(this.activeTab.kind()) ? 0.0F
          : Math.min(228.0F * s, this.windowW * 0.33F);
      this.previewX = this.windowX + this.windowW - this.previewW;
      this.previewY = this.navY;
      this.previewH = this.navH;
      this.gridX = this.navX + this.navW + gap;
       this.gridY = this.navY + (36.0F + FILTER_ROW_H + 4.0F) * s;
      this.gridW = Math.max(1.0F, this.windowX + this.windowW - this.gridX
         - (this.previewW > 0.0F ? this.previewW + gap : 0.0F));
         this.gridH = Math.max(1.0F, this.navH - (36.0F + FILTER_ROW_H + 4.0F) * s);
      Rect filters = this.filterRowBounds();
      float sortW = Math.min(126 * s, this.gridW * 0.52F);
      this.sortRect = new Rect(filters.x() + filters.w() - sortW, filters.y() + s, sortW, filters.h() - 2 * s);
   }

   private Font searchFont() {
      return FontRegistry.sfbold(Math.max(10, Math.round(11.5F * this.guiScale)));
   }

   private String fit(Font font, String text, float maxWidth) {
      if (maxWidth <= 0.0F) {
         return "";
      }
      if (font.getTextWidth(text) <= maxWidth) {
         return text;
      }
      for (int end = text.length(); end > 0; end--) {
         String shown = text.substring(0, end).stripTrailing() + "…";
         if (font.getTextWidth(shown) <= maxWidth) {
            return shown;
         }
      }
      return "";
   }
}
