package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.auth.AltManager;
import tech.templar.auth.Alts;
import tech.templar.auth.GetSkinUtil;
import tech.templar.render.BlurAware;
import tech.templar.render.FaceBatche;
import tech.templar.render.FaceDraw;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.TextureIdResolver;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.Hover;
import tech.templar.util.render.Iterator;
import tech.templar.util.player.NicknameGenerator;
import tech.templar.util.math.PositionDelta;
import tech.templar.util.render.Rects;
import tech.templar.util.render.Search;
import tech.templar.util.player.SwitchToOfflineUtil;
import tech.templar.util.text.Texts;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.gltextureutils.atlas.TextureBorder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.util.Mth;
import tech.templar.Templar;
import tech.templar.features.command.impl.AltmanagerCommand;

public class AccountsView implements BlurAware {
   public static final Color TEXT = Color.of(160, 168, 192, 255);
   public static final Color TEXT_BRIGHT = Color.of(228, 233, 245, 255);
   public static final Color MUTED = Color.of(107, 116, 148, 255);
   public static final Color DANGER = Color.of(255, 92, 122, 255);
   public static final Color GOLD = Color.of(240, 195, 90, 255);
   public static final Color GOLD_SOFT = Color.of(58, 48, 28, 255);
   public static final float TOTAL_WIDTH = 700.0F;
   public static final float TOTAL_HEIGHT = 420.0F;
   public static final float LEFT_WIDTH = 220.0F;
   public static final float PANEL_GAP = 10.0F;
   public static final float CARD_HEIGHT = 52.0F;
   public static final float CARD_GAP = 8.0F;
   public boolean embedded;
   public float embedW = 700.0F;
   public float embedH = 420.0F;
   public static final TextureBorder FACE_UV = new TextureBorder(0.125F, 0.125F, 0.25F, 0.25F);
   public static final TextureBorder HAT_UV = new TextureBorder(0.625F, 0.125F, 0.75F, 0.25F);
   public final Runnable backAction;
   public final FullPanel fullPanel;
   public final Random random = new Random();
   public final Search nickField = new Search(this, 16, true, false);
   public final Search searchField = new Search(this, 24, false, true);
   public float targetScroll;
   public final Hover scroll = new Hover(210.0, 26.0);
   public final Map<String, Hover> cardHover = new HashMap<>();
   public final Map<String, Float> cardActive = new HashMap<>();
   public final Map<String, float[]> cardPositions = new HashMap<>();
   public final Map<String, Float> pinHover = new HashMap<>();
   public final Map<String, Float> delHover = new HashMap<>();
   public final Map<String, Long> addedAt = new HashMap<>();
   public final Map<String, Long> deletingAt = new HashMap<>();
   public final List<FaceDraw> faceDraws = new ArrayList<>();
   public int faceDrawCount;
   public final List<String> deletionsDone = new ArrayList<>();
   public final List<Alts> sortedAltsScratch = new ArrayList<>();
   public final List<Alts> filteredAltsScratch = new ArrayList<>();
   public final Hover backHover = new Hover(260.0, 22.0);
   public boolean scrollDragging;
   public float scrollDragOffset;
   public float scrollTrackX;
   public float scrollTrackY;
   public float scrollTrackHeight;
   public float scrollThumbY;
   public float scrollThumbHeight;
   public float scrollHover;
   public final float[] buttonAnims = new float[3];
   public float x;
   public float y;
   public float rightX;
   public float rightWidth;
   public float listY;
   public float listHeight;
   public float searchBoxX;
   public float searchBoxY;
   public float searchBoxWidth;
   public float searchBoxHeight;

   public static Color PANEL() {
      return AccentUtil.bg(240.0);
   }

   public static Color PANEL_SOFT() {
      return AccentUtil.surface(255.0);
   }

   public static Color PANEL_HOVER() {
      return AccentUtil.accentSurface(255.0);
   }

   public static Color FIELD() {
      return AccentUtil.bgDeep(255.0);
   }

   public static Color OUTLINE() {
      return AccentUtil.surface2(255.0);
   }

   public static Color ACCENT() {
      return AccentUtil.accent(255.0);
   }

   public AccountsView(Runnable backAction) {
      this.backAction = backAction;
      this.fullPanel = new FullPanel(this, backAction);
   }

   public void reset() {
      this.fullPanel.reset();
      this.nickField.reset();
      this.searchField.reset();
      this.targetScroll = 0.0F;
      this.scroll.snap(0.0);
      this.backHover.snap(0.0);
      this.addedAt.clear();
      this.deletingAt.clear();
      this.cardActive.clear();
      this.cardPositions.clear();
      this.pinHover.clear();
      this.delHover.clear();
      this.scrollDragging = false;
      this.scrollHover = 0.0F;
   }

   public void setEmbeddedBounds(float contentX, float contentY, float contentW, float contentH) {
      this.embedded = true;
      float padX = 6.0F;
      float padTop = 4.0F;
      float padBottom = 8.0F;
      this.embedW = Math.max(280.0F, contentW - padX * 2.0F);
      this.embedH = Math.max(240.0F, contentH - padTop - padBottom);
      this.x = contentX + padX;
      this.y = contentY + padTop;
      this.rightX = this.x + this.leftWidth() + this.panelGap();
      this.rightWidth = this.embedW - this.leftWidth() - this.panelGap();
   }

   public void clearEmbedded() {
      this.embedded = false;
      this.embedW = 700.0F;
      this.embedH = 420.0F;
   }

   public float totalW() {
      return this.embedded ? this.embedW : 700.0F;
   }

   public float totalH() {
      return this.embedded ? this.embedH : 420.0F;
   }

   public float leftWidth() {
      return !this.embedded ? 220.0F : Math.max(188.0F, Math.min(220.0F, this.totalW() * 0.34F));
   }

   public float panelGap() {
      return this.embedded ? Math.max(6.0F, 10.0F * (this.totalW() / 700.0F)) : 10.0F;
   }

   public float cardHeight() {
      return this.embedded ? Math.max(42.0F, 52.0F * (this.totalH() / 420.0F)) : 52.0F;
   }

   public float cardGap() {
      return this.embedded ? Math.max(5.0F, 8.0F * (this.totalH() / 420.0F)) : 8.0F;
   }

   public AltManager alts() {
      return Templar.getInstance().getAltManager();
   }

   public void render(float width, float height, float alpha, float mouseX, float mouseY) {
      if (!this.embedded) {
         this.fullPanel.render(width, height, alpha, mouseX, mouseY);
      } else {
         long now = System.currentTimeMillis();
         this.processDeletions(now);
         String searchQuery = this.searchField.text();
         List<Alts> sorted = this.sortedAlts();
         List<Alts> filtered = this.filteredAlts(sorted, searchQuery);
         if (!this.embedded) {
            this.x = width / 2.0F - 350.0F;
            this.y = height / 2.0F - this.totalH() / 2.0F;
            this.rightX = this.x + this.leftWidth() + this.panelGap();
            this.rightWidth = 470.0F;
         }

         float slide = this.embedded ? 0.0F : (1.0F - alpha) * 140.0F;
         float drawX = this.x + slide;
         this.scroll.set(this.targetScroll);
         this.scroll.update();

         try (
            Rects rects = new Rects();
            Texts text = new Texts(FontRegistry.sfbold(15));
         ) {
            if (!this.embedded) {
               this.renderHeader(rects, text, drawX, alpha, mouseX, mouseY);
            }

            this.renderLeftPanels(rects, text, drawX, alpha, mouseX, mouseY, now);
            this.renderRightPanel(rects, text, drawX, alpha, mouseX, mouseY, now, sorted, filtered, searchQuery);
            rects.build().tryDraw().close();
            text.build().tryDraw().close();
            this.renderCards(drawX, alpha, mouseX, mouseY, now, filtered, searchQuery.isEmpty());
         }
      }
   }

   public void renderHeader(Rects rects, Texts text, float drawX, float alpha, float mouseX, float mouseY) {
      Font titleFont = FontRegistry.sfbold(20);
      Font backIconFont = FontRegistry.icons(16);
      Font backTextFont = FontRegistry.sfbold(14);
      this.backHover.set(PositionDelta.isHovered(mouseX, mouseY, drawX, this.y - 44.0F, 92.0F, 30.0F) ? 1.0 : 0.0);
      this.backHover.update();
      float hover = clamp01(this.backHover.floatValue());
      Color backBody = Color.interpolateColors(PANEL(), PANEL_HOVER(), hover * 0.8F);
      Color backOutline = Color.interpolateColors(OUTLINE(), ACCENT(), hover * 0.65F);
      rects.rectSizedColor(drawX - 1.0F, this.y - 45.0F, 94.0F, 32.0F, 9.0F, withAlpha(backOutline, alpha))
         .rectSizedColor(drawX, this.y - 44.0F, 92.0F, 30.0F, 8.0F, withAlpha(backBody, alpha));
      text.text(
            new PickerTitle("\ue5c4", drawX + 10.0F, this.y - 44.0F + 15.0F - backIconFont.getTextHeight() / 2.0F)
               .withFont(backIconFont)
               .withColor(withAlpha(Color.interpolateColors(MUTED, ACCENT(), hover), alpha))
         )
         .text(
            new PickerTitle(ClientText.label("Назад"), drawX + 32.0F, this.y - 44.0F + 15.0F - backTextFont.getTextHeight() / 2.0F)
               .withFont(backTextFont)
               .withColor(withAlpha(Color.interpolateColors(TEXT, TEXT_BRIGHT, hover), alpha))
         )
         .text(new PickerTitle(ClientText.label("Аккаунты"), drawX + 350.0F, this.y - 44.0F).withFont(titleFont).withColor(withAlpha(TEXT_BRIGHT, alpha)).centered());
   }

   public void renderLeftPanels(Rects rects, Texts text, float drawX, float alpha, float mouseX, float mouseY, long now) {
      Font labelFont = FontRegistry.sfbold(14);
      float quickHeight = this.embedded ? this.totalH() : 156.0F;
      this.panel(rects, drawX, this.y, this.leftWidth(), quickHeight, alpha);
      text.text(new PickerTitle(ClientText.label("Быстрое добавление"), drawX + 12.0F, this.y + 12.0F).withFont(labelFont).withColor(withAlpha(TEXT_BRIGHT, alpha)));
      float fieldX = drawX + 12.0F;
      float fieldY = this.y + 36.0F;
      float fieldHeight = 30.0F;
      float addSize = 30.0F;
      float fieldWidth = this.leftWidth() - 24.0F - addSize - 8.0F;
      Color fieldOutline = this.nickField.focused ? ACCENT() : OUTLINE();
      rects.rectSizedColor(fieldX - 1.0F, fieldY - 1.0F, fieldWidth + 2.0F, fieldHeight + 2.0F, 7.0F, withAlpha(fieldOutline, alpha))
         .rectSizedColor(fieldX, fieldY, fieldWidth, fieldHeight, 6.0F, withAlpha(FIELD(), alpha));
      this.nickField.render(rects, text, FontRegistry.sfbold(13), fieldX + 8.0F, fieldY, fieldHeight, ClientText.label("Введи ник..."), alpha, now);
      float addX = fieldX + fieldWidth + 8.0F;
      boolean addHovered = PositionDelta.isHovered(mouseX, mouseY, addX, fieldY, addSize, addSize);
      this.buttonAnims[0] = smooth(this.buttonAnims[0], addHovered ? 1.0F : 0.0F);
      Color addBody = Color.interpolateColors(Color.interpolateColors(PANEL_SOFT(), ACCENT(), 0.35F), ACCENT(), this.buttonAnims[0] * 0.8F);
      rects.rectSizedColor(addX, fieldY, addSize, addSize, 7.0F, withAlpha(addBody, alpha));
      text.text(
         new PickerTitle("\uea4d", addX + addSize / 2.0F, fieldY + addSize / 2.0F - FontRegistry.icons(15).getTextHeight() / 2.0F)
            .withFont(FontRegistry.icons(15))
            .withColor(withAlpha(TEXT_BRIGHT, alpha))
            .centered()
      );
      float actionY = fieldY + fieldHeight + 10.0F;
      this.renderActionButton(rects, text, 1, fieldX, actionY, this.leftWidth() - 24.0F, ClientText.label("Случайный ник"), "\ue043", false, alpha, mouseX, mouseY);
      this.renderActionButton(rects, text, 2, fieldX, actionY + 40.0F, this.leftWidth() - 24.0F, ClientText.label("Очистить всё"), "\ue92e", true, alpha, mouseX, mouseY);
   }

   public void renderActionButton(
      Rects rects,
      Texts text,
      int animIndex,
      float bx,
      float by,
      float bw,
      String label,
      String icon,
      boolean destructive,
      float alpha,
      float mouseX,
      float mouseY
   ) {
      boolean hovered = PositionDelta.isHovered(mouseX, mouseY, bx, by, bw, 32.0F);
      this.buttonAnims[animIndex] = smooth(this.buttonAnims[animIndex], hovered ? 1.0F : 0.0F);
      float hover = this.buttonAnims[animIndex];
      Color target = destructive ? Color.of(122, 46, 56, 255) : PANEL_HOVER();
      Color body = Color.interpolateColors(Color.interpolateColors(PANEL_SOFT(), target, 0.25F), target, hover * 0.8F);
      Font iconFont = FontRegistry.icons(14);
      Font labelFont = FontRegistry.sfbold(13);
      rects.rectSizedColor(bx, by, bw, 32.0F, 7.0F, withAlpha(body, alpha));
      text.text(
            new PickerTitle(icon, bx + 10.0F, by + 16.0F - iconFont.getTextHeight() / 2.0F)
               .withFont(iconFont)
               .withColor(withAlpha(Color.interpolateColors(destructive ? DANGER : MUTED, destructive ? DANGER : ACCENT(), hover), alpha))
         )
         .text(
            new PickerTitle(label, bx + 30.0F, by + 16.0F - labelFont.getTextHeight() / 2.0F)
               .withFont(labelFont)
               .withColor(withAlpha(Color.interpolateColors(TEXT, TEXT_BRIGHT, hover), alpha))
         );
   }

   public void renderRightPanel(
      Rects rects, Texts text, float drawX, float alpha, float mouseX, float mouseY, long now, List<Alts> sorted, List<Alts> filtered, String searchQuery
   ) {
      float rx = drawX + this.leftWidth() + this.panelGap();
      this.panel(rects, rx, this.y, this.rightWidth, this.totalH(), alpha);
      Font titleFont = FontRegistry.sfbold(14);
      String title = ClientText.label("Список аккаунтов");
      text.text(new PickerTitle(title, rx + 12.0F, this.y + 12.0F).withFont(titleFont).withColor(withAlpha(TEXT_BRIGHT, alpha)));
      String count = String.valueOf(filtered.size());
      Font countFont = FontRegistry.sfbold(12);
      float badgeWidth = 18.0F + countFont.getTextWidth(count);
      float badgeX = rx + this.rightWidth - badgeWidth - 12.0F;
      rects.rectSizedColor(badgeX, this.y + 10.0F, badgeWidth, 18.0F, 6.0F, withAlpha(FIELD(), alpha));
      text.text(
         new PickerTitle(count, badgeX + badgeWidth / 2.0F, this.y + 19.0F - countFont.getTextHeight() / 2.0F)
            .withFont(countFont)
            .withColor(withAlpha(TEXT, alpha))
            .centered()
      );
      float titleEnd = rx + 12.0F + titleFont.getTextWidth(title);
      float inlineAvailable = badgeX - 8.0F - (titleEnd + 12.0F);
      boolean stackedHeader = inlineAvailable < 116.0F;
      this.searchBoxHeight = stackedHeader ? 24.0F : 22.0F;
      this.searchBoxY = stackedHeader ? this.y + 36.0F : this.y + 8.0F;
      this.searchBoxWidth = stackedHeader ? Math.max(64.0F, this.rightWidth - 24.0F) : Math.min(170.0F, inlineAvailable);
      this.searchBoxX = stackedHeader ? rx + 12.0F : badgeX - this.searchBoxWidth - 8.0F;
      Color searchOutline = this.searchField.focused ? ACCENT() : OUTLINE();
      rects.rectSizedColor(
            this.searchBoxX - 1.0F, this.searchBoxY - 1.0F, this.searchBoxWidth + 2.0F, this.searchBoxHeight + 2.0F, 6.0F, withAlpha(searchOutline, alpha)
         )
         .rectSizedColor(this.searchBoxX, this.searchBoxY, this.searchBoxWidth, this.searchBoxHeight, 5.0F, withAlpha(FIELD(), alpha));
      float typedWidth = this.searchField.render(rects, text, countFont, this.searchBoxX + 6.0F, this.searchBoxY, this.searchBoxHeight, ClientText.label("Поиск..."), alpha, now);
      String suggestion = this.searchSuggestion(sorted, searchQuery);
      if (this.searchField.focused && suggestion != null) {
         String tail = suggestion.substring(searchQuery.length());
         float baseY = this.searchBoxY + this.searchBoxHeight / 2.0F - countFont.getTextHeight() / 2.0F;
         text.text(
            new PickerTitle(this.trim(tail, countFont, this.searchBoxWidth - 12.0F - typedWidth), this.searchBoxX + 6.0F + typedWidth + 1.0F, baseY)
               .withFont(countFont)
               .withColor(withAlpha(MUTED, alpha * 0.6F))
         );
      }

      float headerHeight = stackedHeader ? 68.0F : 40.0F;
      this.listY = this.y + headerHeight;
      this.listHeight = this.totalH() - headerHeight;
      this.scrollTrackY = this.listY + 2.0F;
      this.scrollTrackHeight = this.listHeight - 10.0F;
      float maxScroll = this.getMaxScroll(filtered.size());
      if (maxScroll > 0.0F) {
         float visible = this.listHeight / (this.listHeight + maxScroll);
         this.scrollThumbHeight = Math.max(24.0F, this.scrollTrackHeight * visible);
         float progress = clamp01((float)(this.scroll.getValue() / maxScroll));
         this.scrollTrackX = rx + this.rightWidth - 6.0F;
         this.scrollThumbY = this.scrollTrackY + (this.scrollTrackHeight - this.scrollThumbHeight) * progress;
         boolean scrollbarHovered = this.scrollDragging
            || PositionDelta.isHovered(mouseX, mouseY, this.scrollTrackX - 5.0F, this.scrollTrackY, 13.0F, this.scrollTrackHeight);
         this.scrollHover = smooth(this.scrollHover, scrollbarHovered ? 1.0F : 0.0F);
         Color trackColor = FIELD();
         Color thumbColor = Color.interpolateColors(PANEL_HOVER(), Color.interpolateColors(PANEL_HOVER(), ACCENT(), 0.65F), this.scrollHover);
         rects.rectSizedColor(this.scrollTrackX, this.scrollTrackY, 3.0F, this.scrollTrackHeight, 1.5F, withAlpha(trackColor, alpha))
            .rectSizedColor(this.scrollTrackX, this.scrollThumbY, 3.0F, this.scrollThumbHeight, 1.5F, withAlpha(thumbColor, alpha));
      } else {
         this.scrollThumbHeight = 0.0F;
         this.scrollThumbY = this.scrollTrackY;
         this.scrollTrackX = rx + this.rightWidth - 6.0F;
         this.scrollHover = smooth(this.scrollHover, 0.0F);
      }
   }

   public void renderCards(float drawX, float alpha, float mouseX, float mouseY, long now, List<Alts> filtered, boolean searchEmpty) {
      float rx = drawX + this.leftWidth() + this.panelGap();
      float fbHeight = mc.getWindow().getScreenHeight();
      CometRenderer.getScissorStack()
         .push(new ScissorRect((int)(rx + 4.0F), (int)(fbHeight - (this.listY + this.listHeight)), (int)(this.rightWidth - 8.0F), (int)this.listHeight));

      try (Rects rects = new Rects()) {
         Font cardFont = FontRegistry.sfbold(14);
         Font dateFont = FontRegistry.sfbold(11);
         Font iconFont = FontRegistry.icons(14);
         Font emptyFont = FontRegistry.sfbold(13);

         try (Texts text = new Texts(cardFont)) {
            this.faceDrawCount = 0;
            float columnGap = 8.0F;
            float cellWidth = (this.rightWidth - 24.0F - columnGap) / 2.0F;
            float scrollValue = this.scroll.floatValue();
            String activeName = this.alts().getActiveName();

            for (int i = 0; i < filtered.size(); i++) {
               Alts alt = filtered.get(i);
               String altName = alt.getName();
               String key = alt.key();
               boolean deleting = this.deletingAt.containsKey(key);
               int col = i % 2;
               int row = i / 2;
               float targetX = rx + 12.0F + col * (cellWidth + columnGap);
               float targetY = this.listY + 6.0F + row * (this.cardHeight() + this.cardGap());
               float[] position = this.cardPositions.get(key);
               if (position == null) {
                  position = new float[]{targetX, targetY};
                  this.cardPositions.put(key, position);
               }

               if (!deleting) {
                  position[0] = smooth(position[0], targetX);
                  position[1] = smooth(position[1], targetY);
               }

               float cardX = position[0];
               float cardY = position[1] - scrollValue;
               if (!(cardY + this.cardHeight() < this.listY - 12.0F) && !(cardY > this.listY + this.listHeight + 12.0F)) {
                  float addRaw = this.progress(this.addedAt.get(key), now, 260.0F);
                  float addSlide = easeOutBack(addRaw);
                  float delOut = deleting ? this.progress(this.deletingAt.get(key), now, 320.0F) : 0.0F;
                  float cardAlpha = alpha * clamp01(addRaw * 1.6F) * (1.0F - clamp01(delOut));
                  if (!(cardAlpha <= 0.01F)) {
                     float cardYAnim = cardY + (deleting ? 0.0F : (1.0F - addSlide) * 22.0F);
                     Hover hover = this.cardHover.get(key);
                     if (hover == null) {
                        hover = new Hover(260.0, 22.0);
                        this.cardHover.put(key, hover);
                     }

                     boolean hovered = delOut == 0.0F
                        && PositionDelta.isHovered(mouseX, mouseY, cardX, cardYAnim, cellWidth, this.cardHeight())
                        && mouseY >= this.listY
                        && mouseY <= this.listY + this.listHeight;
                     hover.set(hovered ? 1.0 : 0.0);
                     hover.update();
                     float hoverValue = clamp01(hover.floatValue());
                     boolean isActive = altName.equalsIgnoreCase(activeName);
                     boolean pinned = alt.isPinned();
                     float active = updateValue(this.cardActive, key, isActive ? 1.0F : 0.0F);
                     Color base = pinned
                        ? Color.interpolateColors(GOLD_SOFT, Color.interpolateColors(GOLD_SOFT, GOLD, 0.25F), hoverValue * 0.85F)
                        : Color.interpolateColors(PANEL_SOFT(), PANEL_HOVER(), hoverValue * 0.85F);
                     Color activeColor = pinned ? Color.interpolateColors(GOLD_SOFT, GOLD, 0.55F) : Color.interpolateColors(PANEL_HOVER(), ACCENT(), 0.45F);
                     Color body = Color.interpolateColors(base, activeColor, active * 0.9F);
                     rects.rectSizedColor(cardX, cardYAnim, cellWidth, this.cardHeight(), 8.0F, withAlpha(body, cardAlpha));
                     float faceX = cardX + 10.0F;
                     float faceY = cardYAnim + 10.0F;
                     FaceDraw faceDraw;
                     if (this.faceDrawCount == this.faceDraws.size()) {
                        faceDraw = new FaceDraw();
                        this.faceDraws.add(faceDraw);
                     } else {
                        faceDraw = this.faceDraws.get(this.faceDrawCount);
                     }

                     faceDraw.name = altName;
                     faceDraw.x = faceX;
                     faceDraw.y = faceY;
                     faceDraw.size = 32.0F;
                     faceDraw.alpha = cardAlpha;
                     this.faceDrawCount++;
                     float textX = cardX + 52.0F;
                     Color nameColor = Color.interpolateColors(hovered ? TEXT_BRIGHT : TEXT, TEXT_BRIGHT, active);
                     text.text(
                           new PickerTitle(this.trim(altName, cardFont, cellWidth - 104.0F), textX, cardYAnim + 10.0F)
                              .withColor(withAlpha(nameColor, cardAlpha))
                        )
                        .text(
                           new PickerTitle(alt.getDate(), textX, cardYAnim + 29.0F)
                              .withFont(dateFont)
                              .withColor(withAlpha(this.dateColor(pinned, hoverValue, active), cardAlpha))
                        );
                     float pinX = cardX + cellWidth - 44.0F;
                     float delX = cardX + cellWidth - 24.0F;
                     float iconY = cardYAnim + 8.0F;
                     boolean pinHovered = PositionDelta.isHovered(mouseX, mouseY, pinX - 3.0F, iconY - 3.0F, 18.0F, 18.0F);
                     boolean delHovered = PositionDelta.isHovered(mouseX, mouseY, delX - 3.0F, iconY - 3.0F, 18.0F, 18.0F);
                     float pinAnim = updateValue(this.pinHover, key, pinHovered ? 1.0F : 0.0F);
                     float delAnim = updateValue(this.delHover, key, delHovered ? 1.0F : 0.0F);
                     Color pinColor = pinned ? GOLD : Color.interpolateColors(MUTED, GOLD, pinAnim);
                     Color delColor = pinned
                        ? Color.interpolateColors(Color.of(150, 117, 54, 255), Color.of(214, 176, 88, 255), delAnim)
                        : Color.interpolateColors(MUTED, DANGER, delAnim);
                     text.text(new PickerTitle("\uf10d", pinX, iconY).withFont(iconFont).withColor(withAlpha(pinColor, cardAlpha)))
                        .text(new PickerTitle("\ue92e", delX, iconY).withFont(iconFont).withColor(withAlpha(delColor, cardAlpha)));
                  }
               }
            }

            if (filtered.isEmpty()) {
               text.text(
                  new PickerTitle(searchEmpty ? ClientText.label("Пока нет аккаунтов") : ClientText.label("Ничего не найдено"), rx + this.rightWidth / 2.0F, this.listY + 60.0F)
                     .withFont(emptyFont)
                     .withColor(withAlpha(MUTED, alpha))
                     .centered()
               );
            }

            rects.build().tryDraw().close();
            text.build().tryDraw().close();

            for (int i = 0; i < this.faceDrawCount; i++) {
               FaceDraw faceDraw = this.faceDraws.get(i);
               this.drawFace(faceDraw.name, faceDraw.x, faceDraw.y, faceDraw.size, faceDraw.alpha);
            }

            CometRenderer.getScissorStack().pop();
         }
      }
   }

   public void drawFace(String name, float fx, float fy, float size, float alpha) {
      int glId = GetSkinUtil.getSkinGlId(name);
      if (glId != -1) {
         TextureIdResolver.filtering(glId, 9728);
         Color tint = Color.of(255, 255, 255, (int)(255.0F * clamp01(alpha)));
         new FaceBatche().setTexture(glId).rectSizedColor(fx, fy, size, size, 5.0F, tint, FACE_UV).build().tryDraw().close();
         float hatSize = size * 1.06F;
         float hatOffset = (hatSize - size) / 2.0F;
         new FaceBatche().setTexture(glId).rectSizedColor(fx - hatOffset, fy - hatOffset, hatSize, hatSize, 5.0F, tint, HAT_UV).build().tryDraw().close();
      }
   }

   public void panel(Rects rects, float px, float py, float pw, float ph, float alpha) {
      rects.rectSizedColor(px - 1.0F, py - 1.0F, pw + 2.0F, ph + 2.0F, 13.0F, withAlpha(OUTLINE(), alpha))
         .rectSizedColor(px, py, pw, ph, 12.0F, withAlpha(PANEL(), alpha));
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (!this.embedded) {
         return this.fullPanel.mouseClicked(mouseX, mouseY, button);
      }

      if (button != 0) {
         return false;
      }

      if (!this.embedded && PositionDelta.isHovered(mouseX, mouseY, this.x, this.y - 44.0F, 92.0F, 30.0F)) {
         this.backAction.run();
         return true;
      }

      float fieldX = this.x + 12.0F;
      float fieldY = this.y + 36.0F;
      float addSize = 30.0F;
      float fieldWidth = this.leftWidth() - 24.0F - addSize - 8.0F;
      if (PositionDelta.isHovered(mouseX, mouseY, fieldX, fieldY, fieldWidth, 30.0F)) {
         this.nickField.focus();
         this.searchField.unfocus();
         return true;
      }

      if (PositionDelta.isHovered(mouseX, mouseY, fieldX + fieldWidth + 8.0F, fieldY, addSize, addSize)) {
         this.addAlt(this.nickField.text());
         return true;
      }

      float actionY = fieldY + 40.0F;
      if (PositionDelta.isHovered(mouseX, mouseY, fieldX, actionY, this.leftWidth() - 24.0F, 32.0F)) {
         this.addAlt(this.randomNick());
         return true;
      }

      if (PositionDelta.isHovered(mouseX, mouseY, fieldX, actionY + 40.0F, this.leftWidth() - 24.0F, 32.0F)) {
         this.alts().getAlts().removeIf(altx -> !altx.isMicrosoft());
         if (this.alts().getAlts().stream().noneMatch(altx -> altx.getName().equalsIgnoreCase(this.alts().getActiveName()))) {
            this.alts().setActiveName("");
         }

         this.cardHover.clear();
         this.cardActive.clear();
         this.cardPositions.clear();
         this.targetScroll = 0.0F;
         this.saveAccounts();
         return true;
      } else {
         List<Alts> filtered = this.filteredAlts();
         if (PositionDelta.isHovered(mouseX, mouseY, this.searchBoxX, this.searchBoxY, this.searchBoxWidth, this.searchBoxHeight)) {
            this.searchField.focus();
            this.nickField.unfocus();
            return true;
         }

         if (this.startScrollDrag(mouseX, mouseY)) {
            this.nickField.unfocus();
            this.searchField.unfocus();
            return true;
         }

         this.nickField.unfocus();
         this.searchField.unfocus();
         float rx = this.x + this.leftWidth() + this.panelGap();
         float columnGap = 8.0F;
         float cellWidth = (this.rightWidth - 24.0F - columnGap) / 2.0F;
         float scrollValue = this.scroll.floatValue();
         if (mouseY >= this.listY && mouseY <= this.listY + this.listHeight) {
            for (int i = 0; i < filtered.size(); i++) {
               Alts alt = filtered.get(i);
               if (!this.deletingAt.containsKey(alt.key())) {
                  int col = i % 2;
                  int row = i / 2;
                  float[] position = this.cardPositions.get(alt.key());
                  float cardX = position != null ? position[0] : rx + 12.0F + col * (cellWidth + columnGap);
                  float cardY = (position != null ? position[1] : this.listY + 6.0F + row * (this.cardHeight() + this.cardGap())) - scrollValue;
                  if (PositionDelta.isHovered(mouseX, mouseY, cardX, cardY, cellWidth, this.cardHeight())) {
                     float pinX = cardX + cellWidth - 44.0F;
                     float delX = cardX + cellWidth - 24.0F;
                     float iconY = cardY + 8.0F;
                     if (PositionDelta.isHovered(mouseX, mouseY, pinX - 3.0F, iconY - 3.0F, 18.0F, 18.0F)) {
                        alt.setPinned(!alt.isPinned());
                        this.saveAccounts();
                        return true;
                     }

                     if (PositionDelta.isHovered(mouseX, mouseY, delX - 3.0F, iconY - 3.0F, 18.0F, 18.0F)) {
                        if (alt.isMicrosoft()) {
                           CreatePrefixUtil.send(ClientText.label("Удаление Microsoft-аккаунта доступно с подтверждением в главном меню."));
                           return true;
                        }

                        this.deletingAt.put(alt.key(), System.currentTimeMillis());
                        return true;
                     }

                     this.selectAlt(alt);
                     return true;
                  }
               }
            }
         }

         return PositionDelta.isHovered(
            mouseX, mouseY, this.x, this.embedded ? this.y : this.y - 45.0F, this.totalW(), this.embedded ? this.totalH() : this.totalH() + 45.0F
         );
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button) {
      if (!this.embedded) {
         return this.fullPanel.mouseDragged(mouseX, mouseY, button);
      } else if (button == 0 && this.scrollDragging) {
         this.updateScrollFromMouse(mouseY);
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseReleased(int button) {
      if (!this.embedded) {
         return this.fullPanel.mouseReleased(button);
      } else if (button == 0 && this.scrollDragging) {
         this.scrollDragging = false;
         return true;
      } else {
         return false;
      }
   }

   public boolean charTyped(String chars) {
      if (!this.embedded) {
         return this.fullPanel.charTyped(chars);
      }

      if (chars != null && !chars.isEmpty()) {
         char chr = chars.charAt(0);
         if (this.nickField.focused) {
            this.nickField.type(chr);
            return true;
         }

         if (this.searchField.focused) {
            if (this.searchField.type(chr)) {
               this.targetScroll = 0.0F;
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean keyPressed(int key) {
      if (!this.embedded) {
         return this.fullPanel.keyPressed(key);
      }

      if (!this.nickField.focused) {
         if (this.searchField.focused) {
            if (key == 256) {
               this.searchField.clearAnimated();
               this.searchField.unfocus();
               this.targetScroll = 0.0F;
               return true;
            }

            if (key == 258) {
               String suggestion = this.searchSuggestion();
               if (suggestion != null) {
                  this.searchField.complete(suggestion);
                  this.targetScroll = 0.0F;
               }

               return true;
            } else {
               if (this.searchField.keyPressed(key)) {
                  this.targetScroll = 0.0F;
               }

               return true;
            }
         } else {
            return false;
         }
      } else if ((key == 257 || key == 335) && !this.nickField.text().isBlank()) {
         this.addAlt(this.nickField.text());
         return true;
      } else if (key == 256) {
         this.nickField.unfocus();
         return true;
      } else {
         this.nickField.keyPressed(key);
         return true;
      }
   }

   public boolean mouseScrolled(double delta, double mouseX, double mouseY) {
      if (!this.embedded) {
         return this.fullPanel.mouseScrolled(delta, mouseX, mouseY);
      } else {
         float rx = this.x + this.leftWidth() + this.panelGap();
         if (PositionDelta.isHovered(mouseX, mouseY, rx, this.y, this.rightWidth, this.totalH())) {
            this.targetScroll = Mth.clamp(this.targetScroll - (float)delta * 46.0F, 0.0F, this.getMaxScroll());
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean startScrollDrag(double mouseX, double mouseY) {
      if (this.getMaxScroll() <= 0.0F) {
         return false;
      }

      if (!PositionDelta.isHovered(mouseX, mouseY, this.scrollTrackX - 5.0F, this.scrollTrackY, 13.0F, this.scrollTrackHeight)) {
         return false;
      }

      if (PositionDelta.isHovered(mouseX, mouseY, this.scrollTrackX - 5.0F, this.scrollThumbY, 13.0F, this.scrollThumbHeight)) {
         this.scrollDragOffset = (float)mouseY - this.scrollThumbY;
      } else {
         this.scrollDragOffset = this.scrollThumbHeight / 2.0F;
         this.updateScrollFromMouse(mouseY);
      }

      this.scrollDragging = true;
      return true;
   }

   public void updateScrollFromMouse(double mouseY) {
      float maxScroll = this.getMaxScroll();
      if (maxScroll <= 0.0F) {
         this.targetScroll = 0.0F;
         this.scroll.snap(0.0);
      } else {
         float travel = Math.max(1.0F, this.scrollTrackHeight - this.scrollThumbHeight);
         float progress = Mth.clamp(((float)mouseY - this.scrollTrackY - this.scrollDragOffset) / travel, 0.0F, 1.0F);
         this.targetScroll = progress * maxScroll;
         this.scroll.snap(this.targetScroll);
      }
   }

   public void addAlt(String name) {
      Alts alt = this.alts().addAlt(name);
      if (alt != null) {
         this.addedAt.put(alt.key(), System.currentTimeMillis());
         this.selectAlt(alt);
      }

      this.nickField.clearAnimated();
   }

   public void selectAlt(Alts alt) {
      if (alt.isMicrosoft()) {
         CreatePrefixUtil.send(ClientText.label("Microsoft-аккаунт: выйди в главное меню и выбери его на экране аккаунтов."));
      } else {
         String nick = alt.getName();
         this.alts().setActiveName(nick);
         this.saveAccounts();
         if (mc.getCurrentServer() != null) {
            AltmanagerCommand.reconnectAs(nick, false);
         } else {
            SwitchToOfflineUtil.switchToOffline(nick);
         }
      }
   }

   public void processDeletions(long now) {
      this.deletionsDone.clear();

      for (java.util.Map.Entry<String, Long> entry : this.deletingAt.entrySet()) {
         if (now - entry.getValue() >= 320L) {
            this.deletionsDone.add(entry.getKey());
         }
      }

      if (!this.deletionsDone.isEmpty()) {
         AltManager altManager = this.alts();

         for (String key : this.deletionsDone) {
            altManager.getAlts().removeIf(altx -> altx.key().equals(key));
            this.deletingAt.remove(key);
            this.cardHover.remove(key);
            this.cardActive.remove(key);
            this.cardPositions.remove(key);
            this.pinHover.remove(key);
            this.delHover.remove(key);
         }

         String activeName = altManager.getActiveName();
         boolean activeExists = false;

         for (Alts alt : altManager.getAlts()) {
            if (alt.getName().equalsIgnoreCase(activeName)) {
               activeExists = true;
               break;
            }
         }

         if (!activeExists) {
            altManager.setActiveName("");
         }

         this.saveAccounts();
         this.deletionsDone.clear();
      }

      java.util.Iterator<java.util.Map.Entry<String, Long>> addedIterator = this.addedAt.entrySet().iterator();

      while (addedIterator.hasNext()) {
         if (now - addedIterator.next().getValue() >= 260L) {
            addedIterator.remove();
         }
      }
   }

   public void saveAccounts() {
      if (Templar.getInstance().getConfigManager() != null) {
         Templar.getInstance().getConfigManager().saveAccounts();
      }
   }

   public List<Alts> filteredAlts() {
      return this.filteredAlts(this.sortedAlts(), this.searchField.text());
   }

   public List<Alts> sortedAlts() {
      this.alts().copySortedAlts(this.sortedAltsScratch);
      return this.sortedAltsScratch;
   }

   public List<Alts> filteredAlts(List<Alts> sorted, String query) {
      if (query.isBlank()) {
         return sorted;
      }

      query = query.toLowerCase(Locale.ROOT);
      this.filteredAltsScratch.clear();

      for (Alts alt : sorted) {
         if (alt.getName().toLowerCase(Locale.ROOT).contains(query)) {
            this.filteredAltsScratch.add(alt);
         }
      }

      return this.filteredAltsScratch;
   }

   public String searchSuggestion() {
      String query = this.searchField.text();
      return query.isBlank() ? null : this.searchSuggestion(this.sortedAlts(), query);
   }

   public String searchSuggestion(List<Alts> sorted, String query) {
      if (query.isBlank()) {
         return null;
      }

      for (Alts alt : sorted) {
         String name = alt.getName();
         if (name.length() > query.length() && name.toLowerCase(Locale.ROOT).startsWith(query)) {
            return name;
         }
      }

      return null;
   }

   public float getMaxScroll() {
      return this.getMaxScroll(this.filteredAlts().size());
   }

   public float getMaxScroll(int count) {
      int rows = (int)Math.ceil(count / 2.0F);
      float contentHeight = 6.0F + rows * (this.cardHeight() + this.cardGap()) - this.cardGap() + 8.0F;
      return Math.max(0.0F, contentHeight - this.listHeight);
   }

   public String randomNick() {
      return NicknameGenerator.random(this.random, this.alts().getAlts().stream().map(Alts::getName).toList());
   }

   public String trim(String text, Font font, float maxWidth) {
      if (text != null && !text.isEmpty()) {
         if (font.getTextWidth(text) <= maxWidth) {
            return text;
         }

         String value = text;

         while (value.length() > 2 && font.getTextWidth(value + "...") > maxWidth) {
            value = value.substring(0, value.length() - 1);
         }

         return value + "...";
      } else {
         return "";
      }
   }

   public Color dateColor(boolean pinned, float hover, float active) {
      if (!pinned) {
         return MUTED;
      }

      Color base = Color.of(226, 186, 92, 255);
      Color bright = Color.of(255, 220, 124, 255);
      return Color.interpolateColors(base, bright, Math.min(1.0F, 0.25F + hover * 0.35F + active * 0.25F));
   }

   public float progress(Long startedAt, long now, float duration) {
      return startedAt == null ? 1.0F : clamp01((float)(now - startedAt) / duration);
   }

   public static float easeOutBack(float value) {
      value = clamp01(value);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float inverted = value - 1.0F;
      return 1.0F + c3 * inverted * inverted * inverted + c1 * inverted * inverted;
   }

   public static float smooth(float current, float target) {
      return current + (target - current) * 0.25F;
   }

   public static float updateValue(Map<String, Float> values, String key, float target) {
      Float current = values.get(key);
      float updated = current == null ? target : smooth(current, target);
      values.put(key, updated);
      return updated;
   }

   public static Color withAlpha(Color color, float alpha) {
      float[] c = color.getColor();
      return Color.of(c[0], c[1], c[2], c[3] * clamp01(alpha));
   }

   public static float clamp01(float value) {
      return Math.clamp(value, 0.0F, 1.0F);
   }
}
