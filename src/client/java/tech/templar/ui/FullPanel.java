package tech.templar.ui;

import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.auth.AltManager;
import tech.templar.auth.Alts;
import tech.templar.auth.AuthException;
import tech.templar.auth.AuthFeedbackState;
import tech.templar.auth.Flow;
import tech.templar.auth.GetSkinUtil;
import tech.templar.auth.Login;
import tech.templar.network.ServerIcon;
import tech.templar.network.ServerIconCache;
import tech.templar.render.particle.SparkBatch;
import tech.templar.render.BlurAware;
import tech.templar.render.BlurBatch;
import tech.templar.render.FaceBatche;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.ModelMeshDraw;
import tech.templar.render.TextureIdResolver;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.ui.AllEntry;
import tech.templar.util.io.FileUtil;
import tech.templar.util.ui.Hits;
import tech.templar.util.ui.Hover;
import tech.templar.util.text.InkBound;
import tech.templar.util.player.NicknameGenerator;
import tech.templar.util.render.Rects;
import tech.templar.util.ui.RemovalResult;
import tech.templar.util.render.Search;
import tech.templar.util.player.SwitchToOfflineUtil;
import tech.templar.util.text.Texts;
import tech.templar.util.ui.UnpinnedUtil;
import tech.templar.world.ModalTarget;
import tech.templar.world.Path;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.gltextureutils.atlas.TextureBorder;
import com.mojang.blaze3d.platform.InputConstants;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.util.Util;
import tech.templar.Templar;

public final class FullPanel implements BlurAware {
   public static final float WIDTH = 966.0F;
   public static final float HEIGHT = 550.0F;
   public static final float USER_SCALE = 0.9F;
   public static final float ROW_HEIGHT = 44.0F;
   public static final float ROW_PITCH = 50.0F;
   public static final float ROW_X = 14.0F;
   public static final float ROW_WIDTH = 294.0F;
   public static final float LIST_TOP = 96.0F;
   public static final float LIST_BOTTOM = 444.0F;
   public static final Color GOLD = Color.of(240, 195, 90, 255);
   public static final Color GOLD_SOFT = Color.of(58, 48, 28, 255);
   public static final Color MUTED = Color.of(107, 116, 148, 255);
   public static final Color DANGER = Color.of(255, 92, 122, 255);
   public final Runnable back;
   public final Search nickname;
   public final Search search;
   public final Search clientId;
   public final Login login = new Login();
   public boolean authDialog;
   public boolean pickingCookies;
   public int authGeneration;
   public String authFeedback = "";
   public AuthFeedbackState authFeedbackState;
   public Alts deleting;
   public boolean clearingAccounts;
   public List<Alts> clearTargets = List.of();
   public boolean deleteBusy;
   public String deleteError = "";
   public final List<Hits> hits = new ArrayList<>();
   public final List<ModalTarget> modalTargets = new ArrayList<>();
   public String modalFocus = "";
   public boolean keyboardFocus;
   public final List<ServerIcon> serverIcons = new ArrayList<>();
   public final Random random = new Random();
   public final Map<String, Hover> rowHover = new HashMap<>();
   public final Hover smoothScroll = new Hover(210.0, 26.0);
   public float scrollTarget;
   public float scrollGrabOffset;
   public float thumbTop;
   public float thumbHeight;
   public float ox;
   public float oy;
   public float scale = 1.0F;
   public float alpha;
   public float scroll;
   public float listHeight;
   public float yaw = -0.35F;
   public float dragX;
   public boolean rotating;
   public boolean draggingScroll;
   public boolean revealSelection;
   public String selected = "";
   public String message = "";
   public String armedServer = "";
   public String armedAccount = "";
   public long messageStarted;
   public long messageUntil;
   public Rects rects;
   public Texts texts;
   public float pointerX;
   public float pointerY;

   public FullPanel(AccountsView owner, Runnable back) {
      this.back = back;
      this.nickname = new Search(owner, 16, true, false);
      this.search = new Search(owner, 24, false, true);
      this.clientId = new Search(owner, 36, false, false);
   }

   public void reset() {
      this.nickname.reset();
      this.search.reset();
      this.scroll = 0.0F;
      this.scrollTarget = 0.0F;
      this.smoothScroll.snap(0.0);
      this.rowHover.clear();
      this.closeAuth();
      this.deleting = null;
      this.clearingAccounts = false;
      this.clearTargets = List.of();
      this.cancelServerEntry();
      this.rotating = this.draggingScroll = false;
      this.hits.clear();
      this.selected = this.manager().getActiveName();
      this.revealSelection = true;
   }

   public AltManager manager() {
      return Templar.getInstance().getAltManager();
   }

   public void save() {
      Templar.getInstance().getConfigManager().saveAccounts();
   }

   public Alts selection() {
      for (Alts a : this.manager().getAlts()) {
         if (a.getName().equalsIgnoreCase(this.selected)) {
            return a;
         }
      }

      return null;
   }

   public List<Alts> filtered() {
      String query = this.search.text().toLowerCase(Locale.ROOT);
      return this.manager().getSortedAlts().stream().filter(a -> a.getName().toLowerCase(Locale.ROOT).contains(query)).toList();
   }

   public Color tint(Color color) {
      float[] rgba = color.getColor();
      return Color.of(rgba[0], rgba[1], rgba[2], rgba[3] * this.alpha);
   }

   public static Color surface(float opacity) {
      float[] rgba = UiTextBatch.panelColor().getColor();
      return Color.of(rgba[0], rgba[1], rgba[2], Math.clamp(rgba[3] * opacity, 0.0F, 1.0F));
   }

   public void box(float x, float y, float w, float h, Color color) {
      this.rects
         .rectSizedColor(
            this.ox + x * this.scale,
            this.oy + y * this.scale,
            w * this.scale,
            h * this.scale,
            Math.min(9.0F, Math.min(w, h) / 2.0F) * this.scale,
            this.tint(color)
         );
   }

   public void label(String value, float x, float y, int size, boolean muted) {
      this.label(value, x, y, size, muted ? AccentUtil.textSecondary(255.0) : AccentUtil.textPrimary(255.0));
   }

   private void label(String value, float x, float y, int size, Color color) {
      this.texts
         .text(
            new PickerTitle(value, this.ox + x * this.scale, this.oy + y * this.scale)
               .withFont(FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale))))
               .withColor(this.tint(color))
         );
   }

   public void icon(String value, float x, float y, boolean accent) {
      this.icon(value, x, y, accent ? AccentUtil.accentText(255.0) : Color.of(154, 144, 164, 255));
   }

   private void icon(String value, float x, float y, Color color) {
      this.texts
         .text(
            new PickerTitle(value, this.ox + x * this.scale, this.oy + y * this.scale)
               .withFont(FontRegistry.icons(Math.max(9, Math.round(18.0F * this.scale))))
               .withColor(this.tint(color))
         );
   }

   public void fieldIcon(String glyph, float centerX, float centerY) {
      Font font = FontRegistry.icons(Math.max(9, Math.round(18.0F * this.scale)));
      InkBound bounds = font.getGlyphInkBounds(glyph.charAt(0));
      this.texts
         .text(
            new PickerTitle(glyph, Math.round(bounds.centeredX(this.ox + centerX * this.scale)), Math.round(bounds.centeredY(this.oy + centerY * this.scale)))
               .withFont(font)
               .withColor(this.tint(Color.of(154, 144, 164, 255)))
         );
   }

   public void smallIcon(String value, float x, float y, Color color) {
      this.smallIcon(value, x, y, color, 13);
   }

   public void smallIcon(String value, float x, float y, Color color, int size) {
      this.texts
         .text(
            new PickerTitle(value, this.ox + x * this.scale, this.oy + y * this.scale)
               .withFont(FontRegistry.icons(Math.max(8, Math.round(size * this.scale))))
               .withColor(this.tint(color))
         );
   }

   public void centered(String value, float center, float y, int size, boolean muted) {
      Font font = FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale)));
      this.label(value, center - font.getTextWidth(value) / (2.0F * this.scale), y, size, muted);
   }

   public void centeredPanelHeading(String glyph, String title, float centerX, float centerY) {
      this.centeredPanelHeading(glyph, title, centerX, centerY, 20);
   }

   public void centeredPanelHeading(String glyph, String title, float centerX, float centerY, int size) {
      InkBound iconInk = FontRegistry.icons(Math.max(9, Math.round(18.0F * this.scale))).getGlyphInkBounds(glyph.charAt(0));
      InkBound textInk = FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale))).getTextInkBounds(title);
      float iconWidth = iconInk.width() / this.scale;
      float textWidth = textInk.width() / this.scale;
      float left = centerX - (iconWidth + 12.0F + textWidth) / 2.0F;
      this.icon(glyph, left - iconInk.x() / this.scale, centerY - (iconInk.y() + iconInk.height() / 2.0F) / this.scale, true);
      this.label(title, left + iconWidth + 12.0F - textInk.x() / this.scale, centerY - (textInk.y() + textInk.height() / 2.0F) / this.scale, size, false);
   }

   public void centeredInkLabel(String value, float centerX, float inkTop, int size, boolean muted) {
      InkBound ink = FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale))).getTextInkBounds(value);
      this.label(value, centerX - (ink.x() + ink.width() / 2.0F) / this.scale, inkTop - ink.y() / this.scale, size, muted);
   }

   public void fittedLabel(String value, float x, float y, float width, int size, boolean muted) {
      Font font = FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale)));
      if (font.getTextWidth(value) > width * this.scale) {
         int end = value.length();

         while (end > 0 && font.getTextWidth(value.substring(0, end) + "…") > width * this.scale) {
            end--;
         }

         value = end == 0 ? "" : value.substring(0, end) + "…";
      }

      this.label(value, x, y, size, muted);
   }

   public void hit(float x, float y, float w, float h, Runnable action) {
      this.hits.add(new Hits(x, y, w, h, action));
   }

   public void button(String text, float x, float y, float w, float h, boolean primary, Runnable action) {
      this.button(text, x, y, w, h, primary, action, 14);
   }

   public void button(String text, float x, float y, float w, float h, boolean primary, Runnable action, int size) {
      boolean hover = this.pointerX >= x && this.pointerX < x + w && this.pointerY >= y && this.pointerY < y + h;
      this.box(x, y, w, h, primary ? AccentUtil.accent(hover ? 255.0 : 230.0) : surface(1.0F));
      if (!primary && hover) {
         this.box(x, y, w, h, AccentUtil.highlight(22.0));
      }

      if (!text.isEmpty()) {
         Font font = FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale)));
         this.label(text, x + (w - font.getTextWidth(text) / this.scale) / 2.0F, y + (h - font.getTextHeight() / this.scale) / 2.0F, size,
            primary ? AccentUtil.textOnAccent(255.0) : AccentUtil.textPrimary(255.0));
      }

      this.hit(x, y, w, h, action);
   }

   public void iconButton(String glyph, String text, float x, float y, float w, float h, boolean primary, Runnable action) {
      this.iconButton(glyph, text, x, y, w, h, primary, action, 0.0F);
   }

   public void iconButton(String glyph, String text, float x, float y, float w, float h, boolean primary, Runnable action, float iconOffset) {
      this.button("", x, y, w, h, primary, action);
      Font font = FontRegistry.sfmedium(Math.max(8, Math.round(12.0F * this.scale)));
      Font glyphFont = FontRegistry.icons(Math.max(9, Math.round(18.0F * this.scale)));
      float glyphWidth = glyphFont.getTextWidth(glyph) / this.scale;
      float left = x + (w - glyphWidth - 8.0F - font.getTextWidth(text) / this.scale) / 2.0F;
      this.icon(glyph, left + iconOffset, y + (h - glyphFont.getTextHeight() / this.scale) / 2.0F,
         primary ? AccentUtil.textOnAccent(255.0) : AccentUtil.accentText(255.0));
      this.label(text, left + glyphWidth + 8.0F, y + (h - font.getTextHeight() / this.scale) / 2.0F, 12,
         primary ? AccentUtil.textOnAccent(255.0) : AccentUtil.textPrimary(255.0));
   }

   public void squareIconButton(String glyph, float x, float y, float w, float h, Runnable action) {
      this.button("", x, y, w, h, true, action);
      Font font = FontRegistry.icons(Math.max(9, Math.round(18.0F * this.scale)));
      float left = this.ox + (x + w / 2.0F) * this.scale - font.getTextWidth(glyph) / 2.0F;
      float top = this.oy + (y + h / 2.0F) * this.scale - font.getGlyph(glyph.charAt(0)).height() / 2.0F;
      this.texts.text(new PickerTitle(glyph, Math.round(left), Math.round(top)).withFont(font).withColor(this.tint(AccentUtil.textOnAccent(255.0))));
   }

   public void modalButton(String id, String text, float x, float y, float w, float h, boolean primary, Runnable action) {
      this.button(text, x, y, w, h, primary, action);
      this.modalTargets.add(new ModalTarget(id, this.hits.getLast(), false));
   }

   public void modalIconButton(String id, String glyph, String text, float x, float y, float w, float h, Runnable action) {
      this.iconButton(glyph, text, x, y, w, h, false, action);
      this.modalTargets.add(new ModalTarget(id, this.hits.getLast(), false));
   }

   public void disabledButton(String text, float x, float y, float w, float h) {
      this.disabledButton(text, x, y, w, h, 14);
   }

   public void disabledButton(String text, float x, float y, float w, float h, int size) {
      this.box(x, y, w, h, surface(0.6F));
      Font font = FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale)));
      this.label(text, x + (w - font.getTextWidth(text) / this.scale) / 2.0F, y + (h - font.getTextHeight() / this.scale) / 2.0F, size, true);
   }

   public void drawModalFocus() {
      if (!this.modalTargets.isEmpty()) {
         ModalTarget target = this.modalTargets.stream().filter(t -> t.id().equals(this.modalFocus)).findFirst().orElse(this.modalTargets.getFirst());
         this.modalFocus = target.id();
         if (this.keyboardFocus) {
            Hits r = target.hit();
            Color color = AccentUtil.textPrimary(210.0);
            this.box(r.x() - 2.0F, r.y() - 2.0F, r.w() + 4.0F, 1.0F, color);
            this.box(r.x() - 2.0F, r.y() + r.h() + 1.0F, r.w() + 4.0F, 1.0F, color);
            this.box(r.x() - 2.0F, r.y() - 1.0F, 1.0F, r.h() + 2.0F, color);
            this.box(r.x() + r.w() + 1.0F, r.y() - 1.0F, 1.0F, r.h() + 2.0F, color);
         }
      }
   }

   public void cycleModalFocus() {
      if (!this.modalTargets.isEmpty()) {
         boolean backwards = InputConstants.isKeyDown(mc.getWindow(), 340) || InputConstants.isKeyDown(mc.getWindow(), 344);
         int index = -1;

         for (int i = 0; i < this.modalTargets.size(); i++) {
            if (this.modalTargets.get(i).id().equals(this.modalFocus)) {
               index = i;
               break;
            }
         }

         int next = index < 0 ? (backwards ? this.modalTargets.size() - 1 : 0) : Math.floorMod(index + (backwards ? -1 : 1), this.modalTargets.size());
         ModalTarget target = this.modalTargets.get(next);
         this.modalFocus = target.id();
         this.keyboardFocus = true;
         this.clientId.unfocus();
         if (target.field()) {
            this.clientId.focus();
         }
      }
   }

   public void activateModalFocus() {
      for (ModalTarget target : this.modalTargets) {
         if (target.id().equals(this.modalFocus)) {
            if (!target.field()) {
               target.hit().action().run();
            }

            return;
         }
      }
   }

   public void microsoftButton(float x, float y, float w, float h, Runnable action) {
      this.button("", x, y, w, h, false, action);
      String text = "Microsoft / Xbox";
      Font font = FontRegistry.sfmedium(Math.max(8, Math.round(12.0F * this.scale)));
      float markSize = this.microsoftMarkSize();
      float left = x + (w - markSize - 8.0F - font.getTextWidth(text) / this.scale) / 2.0F;
      this.microsoftMark(left, y + (h - markSize) / 2.0F);
      this.label(text, left + markSize + 8.0F, y + (h - font.getTextHeight() / this.scale) / 2.0F, 12, false);
   }

   public float microsoftMarkSize() {
      return (2 * Math.max(2, Math.round(7.0F * this.scale)) + Math.max(1, Math.round(this.scale))) / this.scale;
   }

   public void microsoftMark(float x, float y) {
      int tile = Math.max(2, Math.round(7.0F * this.scale));
      int gap = Math.max(1, Math.round(this.scale));
      int left = Math.round(this.ox + x * this.scale);
      int top = Math.round(this.oy + y * this.scale);
      int[][] colors = new int[][]{{242, 80, 34}, {127, 186, 0}, {0, 164, 239}, {255, 185, 0}};

      for (int i = 0; i < 4; i++) {
         this.rects
            .rectSizedColor(
               left + i % 2 * (tile + gap), top + i / 2 * (tile + gap), tile, tile, 0.0F, this.tint(Color.of(colors[i][0], colors[i][1], colors[i][2], 255))
            );
      }
   }

   public void flush() {
      this.rects.build().tryDraw().close();
      this.texts.build().tryDraw().close();
      this.rects = new Rects();
      this.texts = new Texts();
   }

   public void notice(String text) {
      this.notice(text, 2400L);
   }

   public void notice(String text, long duration) {
      long now = System.currentTimeMillis();
      if (!text.equals(this.message) || now >= this.messageUntil) {
         this.message = text;
         this.messageStarted = now;
         this.messageUntil = now + duration;
      }
   }

   public void render(float width, float height, float alpha, float mouseX, float mouseY) {
      this.alpha = alpha;
      this.scale = 0.9F * Math.min(1.0F, Math.min((width - 32.0F) / 966.0F, (height - 80.0F) / 598.0F));
      this.scale = Math.max(0.2F, this.scale);
      this.ox = (width - 966.0F * this.scale) / 2.0F + (1.0F - alpha) * 100.0F;
      this.oy = (height - 550.0F * this.scale) / 2.0F + 18.0F * this.scale;
      this.pointerX = (mouseX - this.ox) / this.scale;
      this.pointerY = (mouseY - this.oy) / this.scale;
      this.serverIcons.clear();
      this.hits.clear();
      this.modalTargets.clear();
      this.rects = new Rects();
      this.texts = new Texts();

      try {
         if (alpha > 0.55F && UiTextBatch.isBackgroundBlurEnabled()) {
            try (BlurBatch blur = new BlurBatch(BlurAware.blurProvider())) {
               blur.rectSized(this.ox, this.oy, 322.0F * this.scale, 550.0F * this.scale, 9.0F * this.scale);
               blur.rectSized(this.ox + 332.0F * this.scale, this.oy, 318.0F * this.scale, 550.0F * this.scale, 9.0F * this.scale);
               blur.rectSized(this.ox + 660.0F * this.scale, this.oy, 306.0F * this.scale, 550.0F * this.scale, 9.0F * this.scale);
               blur.build().tryDraw();
            }
         }

         this.iconButton("\ue5c4", ClientText.label("Назад"), 0.0F, -48.0F, 100.0F, 34.0F, false, this.back, -3.0F);
         this.centered(ClientText.label("Аккаунты"), 483.0F, -42.0F, 23, false);

         for (float x : new float[]{0.0F, 332.0F, 660.0F}) {
            float w = x == 0.0F ? 322.0F : (x == 332.0F ? 318.0F : 306.0F);
            this.box(x, 0.0F, w, 550.0F, surface(1.0F));
         }

         InkBound accountsTitleInk = FontRegistry.sfmedium(Math.max(8, Math.round(20.0F * this.scale))).getTextInkBounds(ClientText.label("Мои аккаунты"));
         InkBound accountsIconInk = FontRegistry.icons(Math.max(9, Math.round(18.0F * this.scale))).getGlyphInkBounds("\uf02e".charAt(0));
         this.icon("\uf02e", 18.0F, 30.0F - (accountsIconInk.y() + accountsIconInk.height() / 2.0F) / this.scale, true);
         this.label(ClientText.label("Мои аккаунты"), 48.0F, 30.0F - (accountsTitleInk.y() + accountsTitleInk.height() / 2.0F) / this.scale, 20, false);
         if (this.manager().getAlts().stream().anyMatch(alt -> !alt.isPinned())) {
            this.button(ClientText.label("Удалить все"), 220.0F, 18.0F, 88.0F, 24.0F, false, this::openClearAccounts, 12);
         } else {
            this.disabledButton(ClientText.label("Удалить все"), 220.0F, 18.0F, 88.0F, 24.0F, 12);
         }

         this.box(14.0F, 60.0F, 294.0F, 28.0F, surface(0.65F));
         this.search
            .render(
               this.rects,
               this.texts,
               FontRegistry.sfmedium(Math.max(8, Math.round(13.0F * this.scale))),
               this.ox + 42.0F * this.scale,
               this.oy + 60.0F * this.scale,
               28.0F * this.scale,
               ClientText.label("Поиск аккаунта..."),
               alpha,
               System.currentTimeMillis()
            );
         this.fieldIcon("\ue8b6", 28.0F, 74.0F);
         this.hit(14.0F, 60.0F, 294.0F, 28.0F, () -> {
            this.cancelServerEntry();
            this.search.focus();
            this.nickname.unfocus();
         });
         if (!this.search.text().isEmpty()) {
            this.fieldIcon("\ue5cd", 291.5F, 74.0F);
            this.hits.addFirst(new Hits(275.0F, 60.0F, 33.0F, 28.0F, () -> {
               this.cancelServerEntry();
               this.search.reset();
               this.search.focus();
               this.scrollTarget = 0.0F;
            }));
         }

         this.box(14.0F, 454.0F, 249.0F, 34.0F, surface(0.65F));
         this.nickname
            .render(
               this.rects,
               this.texts,
               FontRegistry.sfmedium(Math.max(8, Math.round(13.0F * this.scale))),
               this.ox + 24.0F * this.scale,
               this.oy + 454.0F * this.scale,
               34.0F * this.scale,
               ClientText.label("Введи ник..."),
               alpha,
               System.currentTimeMillis()
            );
         this.hit(14.0F, 454.0F, 249.0F, 34.0F, () -> {
            this.cancelServerEntry();
            this.nickname.focus();
            this.search.unfocus();
         });
         this.squareIconButton("\ue145", 271.0F, 454.0F, 37.0F, 34.0F, this::addTyped);
         this.iconButton(
            "\ue043",
            ClientText.label("Случайный ник"),
            14.0F,
            498.0F,
            138.0F,
            38.0F,
            false,
            () -> this.add(NicknameGenerator.random(this.random, this.manager().getAlts().stream().map(Alts::getName).toList()))
         );
         this.microsoftButton(160.0F, 498.0F, 148.0F, 38.0F, this::openAuth);
         this.centeredPanelHeading("\uefc9", ClientText.label("Предпросмотр"), 491.0F, 28.0F);
         this.box(346.0F, 52.0F, 290.0F, 414.0F, surface(0.25F));
         Alts chosen = this.selection();
         if (chosen == null && !this.manager().getAlts().isEmpty()) {
            this.selected = this.manager().getSortedAlts().getFirst().getName();
            chosen = this.selection();
         }

         String name = chosen == null ? "" : chosen.getName();
         boolean hasPreview = chosen != null && GetSkinUtil.getSkinGlId(name) >= 0;
         if (hasPreview) {
            this.centered(name, 491.0F, 70.0F, 19, false);
            this.centered(ClientText.label("Потяни, чтобы повернуть"), 499.0F, 437.0F, 12, true);
            this.icon("\ue41a", 375.0F, 434.0F, false);
         } else {
            String emptyPreview = chosen == null ? ClientText.label("Выбери аккаунт") : ClientText.label("Загрузка скина…");
            float emptyHeight = FontRegistry.sfmedium(Math.max(8, Math.round(19.0F * this.scale))).getTextInkBounds(emptyPreview).height() / this.scale;
            this.centeredInkLabel(emptyPreview, 491.0F, (518.0F - emptyHeight) / 2.0F, 19, true);
         }

         boolean current = chosen != null
            && chosen.getName().equalsIgnoreCase(mc.getUser().getName())
            && (!chosen.isMicrosoft() || !mc.getUser().getAccessToken().isBlank());
         float previewActionY = 485.0F;
         if (current) {
            this.box(346.0F, previewActionY, 290.0F, 46.0F, surface(0.6F));
            Font font = FontRegistry.sfmedium(Math.max(8, Math.round(14.0F * this.scale)));
            float inkHeight = font.getTextInkBounds(ClientText.label("Текущий аккаунт")).height() / this.scale;
            this.centeredInkLabel(ClientText.label("Текущий аккаунт"), 491.0F, previewActionY + (46.0F - inkHeight) / 2.0F, 14, true);
         } else if (chosen != null) {
            this.button(ClientText.label("Использовать аккаунт"), 346.0F, previewActionY, 290.0F, 46.0F, true, () -> this.activate(() -> {}));
         }

         this.centeredPanelHeading("\ue875", ClientText.label("Серверы"), 813.0F, 28.0F);
         String last = chosen == null ? "" : chosen.getLastServer();
         float lastHeight = last.isBlank() ? 98.0F : 180.0F;
         this.box(674.0F, 62.0F, 278.0F, lastHeight, surface(0.25F));
         if (last.isBlank()) {
            float titleHeight = FontRegistry.sfmedium(Math.max(8, Math.round(16.0F * this.scale))).getTextInkBounds(ClientText.label("Последний сервер")).height() / this.scale;
            float statusHeight = FontRegistry.sfmedium(Math.max(8, Math.round(13.0F * this.scale))).getTextInkBounds(ClientText.label("Нет подключений")).height() / this.scale;
            float textTop = 62.0F + (lastHeight - titleHeight - 12.0F - statusHeight) / 2.0F;
            this.centeredInkLabel(ClientText.label("Последний сервер"), 813.0F, textTop, 16, false);
            this.centeredInkLabel(ClientText.label("Нет подключений"), 813.0F, textTop + titleHeight + 12.0F, 13, true);
         } else {
            this.centeredInkLabel(ClientText.label("Последний сервер"), 813.0F, 76.0F, 16, false);
            this.server(last, 684.0F, 108.0F, false);
            this.iconButton(
               "\ue037",
               this.isServerArmed(last) ? ClientText.label("Подтвердить вход") : ClientText.label("Продолжить игру"),
               684.0F,
               188.0F,
               258.0F,
               40.0F,
               true,
               () -> this.requestServerEntry(last)
            );
         }

         float pinnedY = 62.0F + lastHeight + 24.0F;
         this.box(676.0F, pinnedY, 274.0F, 1.0F, AccentUtil.highlight(14.0));
         this.centeredPanelHeading("\uf10d", ClientText.label("Закреплённые"), 813.0F, pinnedY + 29.0F, 16);
         this.server("mc.lonygrief.me", 674.0F, pinnedY + 54.0F, true);
         this.server("mc.reallyworld.me", 674.0F, pinnedY + 124.0F, true);
         long now = System.currentTimeMillis();
         if (now < this.messageUntil && !this.authDialog && !this.deletionOpen()) {
            float fade = Math.min(
               Math.clamp((float)(now - this.messageStarted) / 140.0F, 0.0F, 1.0F), Math.clamp((float)(this.messageUntil - now) / 200.0F, 0.0F, 1.0F)
            );
            fade = fade * fade * (3.0F - 2.0F * fade);
            float originalAlpha = this.alpha;
            this.alpha *= fade;

            try {
               float slide = 4.0F * (1.0F - fade);
               this.box(0.0F, 562.0F + slide, 966.0F, 30.0F, AccentUtil.bg(250.0));
               this.label(this.message, 12.0F, 569.0F + slide, 13, false);
            } finally {
               this.alpha = originalAlpha;
            }
         }

         this.flush();

         for (ServerIcon image : this.serverIcons) {
            this.drawServerIcon(image);
         }

         if (hasPreview) {
            this.drawPreviewGlow(height);
            ModelMeshDraw.draw(chosen.getName(), this.ox + 491.0F * this.scale, this.oy + 262.0F * this.scale, 8.6F * this.scale, this.yaw, alpha);
         }

         this.renderList(height);
         if (this.authDialog) {
            this.renderAuth();
            this.flush();
         } else if (this.deletionOpen()) {
            this.renderDelete();
            this.flush();
         }
      } finally {
         this.rects.close();
         this.texts.close();
      }
   }

   public void renderList(float framebufferHeight) {
      List<Alts> entries = this.filtered();
      this.listHeight = 348.0F;
      float contentHeight = CardLayout.contentHeight(entries.size());
      float max = Math.max(0.0F, contentHeight - this.listHeight);
      if (this.revealSelection) {
         for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).getName().equalsIgnoreCase(this.selected)) {
               this.scrollTarget = CardLayout.reveal(this.scrollTarget, i, this.listHeight);
               break;
            }
         }

         this.scrollTarget = Math.clamp(this.scrollTarget, 0.0F, max);
         this.smoothScroll.snap(this.scrollTarget);
         this.revealSelection = false;
      }

      this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      this.smoothScroll.set(this.scrollTarget);
      this.smoothScroll.update();
      this.scroll = Math.max(0.0F, Math.min(max, this.smoothScroll.floatValue()));
      int clipLeft = (int)Math.floor(this.ox + 12.0F * this.scale);
      int clipRight = (int)Math.ceil(this.ox + 311.0F * this.scale);
      int clipBottom = (int)Math.floor(framebufferHeight - (this.oy + 444.0F * this.scale));
      int clipTop = (int)Math.ceil(framebufferHeight - (this.oy + 96.0F * this.scale));
      CometRenderer.getScissorStack().push(new ScissorRect(clipLeft, clipBottom, clipRight - clipLeft, clipTop - clipBottom));

      try {
         if (entries.isEmpty()) {
            String message = this.search.text().isEmpty() ? ClientText.label("Добавь свой первый аккаунт") : ClientText.label("Ничего не найдено");
            Font font = FontRegistry.sfmedium(Math.max(8, Math.round(14.0F * this.scale)));
            this.centered(message, 161.0F, (540.0F - font.getTextHeight() / this.scale) / 2.0F, 14, true);
         }

         for (int i = 0; i < entries.size(); i++) {
            Alts alt = entries.get(i);
            float y = 96.0F + i * 50.0F - this.scroll;
            if (!(y + 44.0F <= 96.0F) && !(y >= 444.0F)) {
               boolean chosen = alt.getName().equalsIgnoreCase(this.selected);
               boolean hovered = !this.authDialog
                  && !this.deletionOpen()
                  && this.pointerX >= 14.0F
                  && this.pointerX < 308.0F
                  && this.pointerY >= Math.max(96.0F, y)
                  && this.pointerY < Math.min(444.0F, y + 44.0F);
               Hover hover = this.rowHover.computeIfAbsent(alt.key(), ignored -> new Hover(260.0, 22.0));
               hover.set(hovered ? 1.0 : 0.0);
               hover.update();
               float t = Math.clamp(hover.floatValue(), 0.0F, 1.0F);
               Color base = alt.isPinned()
                  ? Color.interpolateColors(GOLD_SOFT, GOLD, 0.2F * t)
                  : Color.interpolateColors(surface(0.7F), AccentUtil.accentSurface(160.0), t * 0.5F);
               Color active = alt.isPinned()
                  ? Color.interpolateColors(GOLD_SOFT, GOLD, 0.55F)
                  : Color.interpolateColors(AccentUtil.accentSurface(255.0), AccentUtil.accent(255.0), 0.45F);
               this.box(14.0F, y, 294.0F, 44.0F, chosen ? Color.interpolateColors(base, active, 0.9F) : base);
               String detail = alt.getName().equalsIgnoreCase(mc.getUser().getName())
                  ? ClientText.label("Текущий аккаунт")
                  : (alt.isMicrosoft() ? ClientText.label("Microsoft · лицензия") : alt.getDate());
               InkBound nameInk = FontRegistry.sfmedium(Math.max(8, Math.round(13.0F * this.scale))).getTextInkBounds(alt.getName());
               InkBound detailInk = FontRegistry.sfmedium(Math.max(8, Math.round(11.0F * this.scale))).getTextInkBounds(detail);
               float nameHeight = nameInk.height() / this.scale;
               float detailHeight = detailInk.height() / this.scale;
               float textTop = y + (44.0F - nameHeight - detailHeight - 4.0F) / 2.0F;
               this.fittedLabel(alt.getName(), 60.0F, textTop - nameInk.y() / this.scale, 178.0F, 13, false);
               this.fittedLabel(detail, 60.0F, textTop + nameHeight + 4.0F - detailInk.y() / this.scale, 178.0F, 11, true);
               boolean pinHovered = this.pointerX >= 246.0F && this.pointerX < 264.0F && this.pointerY >= y + 9.0F && this.pointerY < y + 27.0F;
               boolean deleteHovered = this.pointerX >= 272.0F && this.pointerX < 290.0F && this.pointerY >= y + 9.0F && this.pointerY < y + 27.0F;
               this.smallIcon("\uf10d", 249.0F, y + 12.0F, !alt.isPinned() && !pinHovered ? MUTED : GOLD);
               Color deleteColor = deleteHovered
                  ? DANGER
                  : (chosen ? AccentUtil.textPrimary(255.0) : (alt.isPinned() ? GOLD : AccentUtil.textSecondary(255.0)));
               this.smallIcon("\ue92e", 274.0F, y + 11.0F, deleteColor, 15);
               float iconTop = Math.max(96.0F, y + 9.0F);
               float iconBottom = Math.min(444.0F, y + 27.0F);
               if (iconBottom > iconTop) {
                  this.hit(246.0F, iconTop, 18.0F, iconBottom - iconTop, () -> {
                     this.cancelServerEntry();
                     alt.setPinned(!alt.isPinned());
                     this.revealSelection = true;
                     this.save();
                  });
               }

               if (iconBottom > iconTop) {
                  this.hit(272.0F, iconTop, 18.0F, iconBottom - iconTop, () -> {
                     if (!this.deleteBusy) {
                        this.cancelServerEntry();
                        this.nickname.unfocus();
                        this.search.unfocus();
                        this.deleteError = "";
                        if (alt.isPinned()) {
                           this.deleting = alt;
                           this.modalFocus = "delete-cancel";
                           this.keyboardFocus = false;
                           this.hits.clear();
                           this.modalTargets.clear();
                        } else {
                           this.deleteAccount(alt);
                        }
                     }
                  });
               }

               float clippedY = Math.max(96.0F, y);
               float clippedH = Math.min(444.0F, y + 44.0F) - clippedY;
               this.hit(14.0F, clippedY, 294.0F, clippedH, () -> {
                  this.cancelServerEntry();
                  this.selected = alt.getName();
                  this.nickname.unfocus();
                  this.search.unfocus();
                  this.activate(() -> {});
               });
            }
         }

         this.flush();

         for (int i = 0; i < entries.size(); i++) {
            float y = 96.0F + i * 50.0F - this.scroll;
            if (!(y + 44.0F <= 96.0F) && !(y >= 444.0F)) {
               this.face(entries.get(i).getName(), 22.0F, y + 8.0F);
            }
         }
      } finally {
         CometRenderer.getScissorStack().pop();
      }

      if (max > 0.0F) {
         this.thumbHeight = Math.max(22.0F, this.listHeight * this.listHeight / contentHeight);
         this.thumbTop = 96.0F + (this.listHeight - this.thumbHeight) * this.scroll / max;
         this.box(314.0F, 96.0F, 3.0F, this.listHeight, AccentUtil.surface2(180.0));
         this.box(314.0F, this.thumbTop, 3.0F, this.thumbHeight, AccentUtil.accent(220.0));
         this.hit(
            309.0F,
            96.0F,
            12.0F,
            this.listHeight,
            () -> {
               this.cancelServerEntry();
               this.draggingScroll = true;
               this.scrollGrabOffset = this.pointerY >= this.thumbTop && this.pointerY <= this.thumbTop + this.thumbHeight
                  ? this.pointerY - this.thumbTop
                  : this.thumbHeight / 2.0F;
               this.dragScroll(this.pointerY);
            }
         );
         this.flush();
      }
   }

   public void face(String name, float x, float y) {
      int id = GetSkinUtil.getSkinGlId(name);
      if (id >= 0) {
         TextureIdResolver.filtering(id, 9728);

         try (FaceBatche batch = new FaceBatche()) {
            batch.setTexture(id)
               .rectSizedColor(
                  this.ox + x * this.scale,
                  this.oy + y * this.scale,
                  28.0F * this.scale,
                  28.0F * this.scale,
                  4.0F * this.scale,
                  this.tint(Color.of(255, 255, 255, 255)),
                  new TextureBorder(0.125F, 0.125F, 0.25F, 0.25F)
               )
               .rectSizedColor(
                  this.ox + (x - 0.75F) * this.scale,
                  this.oy + (y - 0.75F) * this.scale,
                  29.5F * this.scale,
                  29.5F * this.scale,
                  4.0F * this.scale,
                  this.tint(Color.of(255, 255, 255, 255)),
                  new TextureBorder(0.625F, 0.125F, 0.75F, 0.25F)
               );
            batch.build().tryDraw();
         }
      }
   }

   public void server(String address, float x, float y, boolean pinned) {
      String title = address.equals("mc.lonygrief.me")
         ? "LonyGrief"
         : (!address.equals("mc.reallyworld.me") && !address.equals("mc.reallyworld.ru") ? address : "ReallyWorld");
      float width = 278 - (pinned ? 0 : 20);
      boolean armed = this.isServerArmed(address);
      if (armed) {
         this.box(x - 1.0F, y - 1.0F, width + 2.0F, 62.0F, AccentUtil.accent(210.0));
      }

      this.box(x, y, width, 60.0F, armed ? AccentUtil.accentSurface(255.0) : surface(0.7F));
      int texture = ServerIconCache.get(address);
      if (texture >= 0) {
         this.serverIcons.add(new ServerIcon(texture, x + 10.0F, y + 10.0F));
      } else {
         this.box(x + 10.0F, y + 10.0F, 40.0F, 40.0F, surface(0.8F));
         this.icon("\ue875", x + 20.0F, y + 20.0F, true);
      }

      float textWidth = width - 104.0F;
      this.fittedLabel(title, x + 60.0F, y + 10.0F, textWidth, 14, false);
      this.fittedLabel(armed ? ClientText.label("Нажми ещё раз для входа") : address, x + 60.0F, y + 33.0F, textWidth, 12, true);
      float copyX = x + width - 36.0F;
      boolean copyHovered = this.pointerX >= copyX - 3.0F && this.pointerX < copyX + 23.0F && this.pointerY >= y + 17.0F && this.pointerY < y + 43.0F;
      this.icon("\ue14d", copyX, y + 20.0F, copyHovered);
      this.hit(copyX - 3.0F, y + 17.0F, 26.0F, 26.0F, () -> {
         this.cancelServerEntry();
         mc.keyboardHandler.setClipboard(address);
         this.notice(ClientText.label("Адрес скопирован: ") + address, 1500L);
      });
      this.hit(x, y, width, 60.0F, () -> this.requestServerEntry(address));
   }

   public void drawServerIcon(ServerIcon image) {
      try (FaceBatche batch = new FaceBatche()) {
         TextureIdResolver.filtering(image.texture(), 9729);
         batch.setTexture(image.texture())
            .rectSizedColor(
               this.ox + image.x() * this.scale,
               this.oy + image.y() * this.scale,
               40.0F * this.scale,
               40.0F * this.scale,
               6.0F * this.scale,
               this.tint(Color.of(255, 255, 255, 255)),
               new TextureBorder(0.0F, 0.0F, 1.0F, 1.0F)
            );
         batch.build().tryDraw();
      }
   }

   public void addTyped() {
      this.add(this.nickname.text());
   }

   public void add(String name) {
      if (!name.matches("[A-Za-z0-9_]{3,16}")) {
         this.notice(ClientText.label("Ник: 3–16 латинских букв, цифр или _"));
      } else {
         this.cancelServerEntry();
         Alts alt = this.manager().addAlt(name);
         this.selected = alt.getName();
         this.nickname.reset();
         this.search.reset();
         this.revealSelection = true;
         this.save();
         this.activate(() -> {});
      }
   }

   public void activate(Runnable after) {
      Alts a = this.selection();
      if (a == null) {
         this.notice(ClientText.label("Сначала выбери аккаунт"));
      } else if (a.isMicrosoft()) {
         this.openAuth();
         this.clientId.unfocus();
         this.login.activate(a.getName(), () -> {
            this.selected = mc.getUser().getName();
            this.closeAuth();
            after.run();
         });
      } else {
         if (!a.getName().equalsIgnoreCase(mc.getUser().getName())) {
            SwitchToOfflineUtil.switchToOffline(a.getName());
         }

         this.manager().setActiveName(a.getName());
         this.save();
         after.run();
      }
   }

   public void connect(String address) {
      this.activate(
         () -> {
            try {
               ConnectScreen.startConnecting(
                  mc.gui.screen(),
                  mc,
                  ServerAddress.parseString(address),
                  new ServerData(address, address, net.minecraft.client.multiplayer.ServerData.Type.OTHER),
                  false,
                  null
               );
            } catch (IllegalArgumentException illegalArgumentException) {
               this.notice(ClientText.label("Некорректный адрес сервера"));
            }
         }
      );
   }

   public boolean isServerArmed(String address) {
      return address.equals(this.armedServer) && this.selected.equalsIgnoreCase(this.armedAccount);
   }

   public void cancelServerEntry() {
      this.armedServer = "";
      this.armedAccount = "";
   }

   public void requestServerEntry(String address) {
      if (this.selection() == null) {
         this.notice(ClientText.label("Сначала выбери аккаунт"));
      } else {
         if (this.isServerArmed(address)) {
            this.cancelServerEntry();
            this.connect(address);
         } else {
            this.armedServer = address;
            this.armedAccount = this.selected;
            this.notice(ClientText.label("Нажми на сервер ещё раз, чтобы войти"), 1600L);
         }
      }
   }

   public boolean mouseClicked(double x, double y, int button) {
      if (button != 0) {
         return this.authDialog || this.deletionOpen();
      }

      float px = (float)(x - this.ox) / this.scale;
      float py = (float)(y - this.oy) / this.scale;
      if (this.authDialog || this.deletionOpen()) {
         this.keyboardFocus = false;
         this.clientId.unfocus();

         for (ModalTarget target : this.modalTargets) {
            if (target.hit().contains(px, py)) {
               this.modalFocus = target.id();
               break;
            }
         }
      }

      if (!this.authDialog && !this.deletionOpen() && this.selection() != null && px >= 346.0F && px <= 636.0F && py >= 110.0F && py <= 430.0F) {
         this.cancelServerEntry();
         this.rotating = true;
         this.dragX = (float)x;
         return true;
      }

      for (Hits hit : this.hits) {
         if (hit.contains(px, py)) {
            hit.action().run();
            return true;
         }
      }

      if (!this.authDialog && !this.deletionOpen()) {
         this.cancelServerEntry();
         this.nickname.unfocus();
         this.search.unfocus();
         return false;
      } else {
         return true;
      }
   }

   public boolean mouseDragged(double x, double y, int button) {
      if (this.authDialog || this.deletionOpen()) {
         return true;
      } else if (button != 0) {
         return false;
      } else if (this.rotating) {
         this.yaw = this.yaw + ((float)x - this.dragX) * 0.012F / this.scale;
         this.dragX = (float)x;
         return true;
      } else if (this.draggingScroll) {
         this.dragScroll((float)(y - this.oy) / this.scale);
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseReleased(int button) {
      boolean handled = this.rotating || this.draggingScroll;
      this.rotating = this.draggingScroll = false;
      return handled;
   }

   public boolean mouseScrolled(double delta, double x, double y) {
      if (!this.authDialog && !this.deletionOpen()) {
         float px = (float)(x - this.ox) / this.scale;
         float py = (float)(y - this.oy) / this.scale;
         if (px >= 0.0F && px < 322.0F && py >= 96.0F && py < 444.0F) {
            this.cancelServerEntry();
            this.scrollTarget -= (float)delta * 36.0F;
            return true;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   public boolean charTyped(String chars) {
      if (this.deletionOpen()) {
         return true;
      }

      if (this.authDialog) {
         if (this.clientId.focused && !this.login.state().busy() && !this.pickingCookies) {
            for (char c : chars.toCharArray()) {
               this.clientId.type(c);
            }
         }

         return true;
      } else {
         Search field = this.nickname.focused ? this.nickname : (this.search.focused ? this.search : null);
         if (field == null) {
            return false;
         }

         for (char c : chars.toCharArray()) {
            field.type(c);
         }

         if (field == this.search) {
            this.scrollTarget = 0.0F;
         }

         return true;
      }
   }

   public boolean keyPressed(int key) {
      boolean enter = key == 257 || key == 335;
      if (this.deletionOpen()) {
         if (!this.deleteBusy) {
            if (key == 256) {
               this.closeDelete();
            } else if (key == 258) {
               this.cycleModalFocus();
            } else if (enter || key == 32) {
               this.activateModalFocus();
            }
         }

         return true;
      } else if (!this.authDialog) {
         if (key == 256) {
            if (!this.armedServer.isEmpty()) {
               this.cancelServerEntry();
            } else {
               this.back.run();
            }

            return true;
         } else if (key == 258) {
            this.cancelServerEntry();
            if (this.nickname.focused) {
               this.nickname.unfocus();
               this.search.focus();
            } else {
               this.search.unfocus();
               this.nickname.focus();
            }

            return true;
         } else if (key == 257) {
            if (this.nickname.focused) {
               this.addTyped();
            } else {
               this.activate(() -> {});
            }

            return true;
         } else if (this.nickname.focused) {
            this.nickname.keyPressed(key);
            return true;
         } else if (this.search.focused) {
            this.search.keyPressed(key);
            this.scrollTarget = 0.0F;
            return true;
         } else {
            return false;
         }
      } else {
         if (key == 256) {
            this.closeAuth();
         } else if (key == 258) {
            this.cycleModalFocus();
         } else if (enter && this.clientId.focused) {
            this.startLogin();
         } else if ((enter || key == 32) && !this.clientId.focused) {
            this.activateModalFocus();
         } else if (this.clientId.focused && !this.login.state().busy() && !this.pickingCookies) {
            this.clientId.keyPressed(key);
         }

         return true;
      }
   }

   public void dragScroll(float mouseY) {
      int count = this.filtered().size();
      float content = CardLayout.contentHeight(count);
      float max = Math.max(0.0F, content - this.listHeight);
      float travel = this.listHeight - this.thumbHeight;
      this.scrollTarget = travel <= 0.0F ? 0.0F : Math.clamp((mouseY - 96.0F - this.scrollGrabOffset) / travel, 0.0F, 1.0F) * max;
      this.smoothScroll.snap(this.scrollTarget);
      this.scroll = this.scrollTarget;
   }

   public void drawPreviewGlow(float framebufferHeight) {
      CometRenderer.getScissorStack()
         .push(
            new ScissorRect(
               (int)(this.ox + 346.0F * this.scale),
               (int)(framebufferHeight - (this.oy + 466.0F * this.scale)),
               (int)(290.0F * this.scale),
               (int)(414.0F * this.scale)
            )
         );

      try (SparkBatch glow = new SparkBatch()) {
         glow.rectSized(
            this.ox + 446.0F * this.scale,
            this.oy + 195.0F * this.scale,
            90.0F * this.scale,
            170.0F * this.scale,
            45.0F * this.scale,
            80.0F * this.scale,
            this.tint(AccentUtil.accent(36.0))
         );
         glow.build().tryDraw();
      } finally {
         CometRenderer.getScissorStack().pop();
      }
   }

   public void openAuth() {
      this.cancelServerEntry();
      this.authGeneration++;
      this.authFeedback = "";
      this.authFeedbackState = null;
      this.messageUntil = 0L;
      this.modalFocus = "auth-id";
      this.keyboardFocus = false;
      this.hits.clear();
      this.modalTargets.clear();
      this.authDialog = true;
      this.rotating = this.draggingScroll = false;
      this.nickname.unfocus();
      this.search.unfocus();
      this.login.cancel();
      this.clientId.reset();

      for (char c : this.login.clientId().toCharArray()) {
         this.clientId.type(c);
      }

      this.clientId.focus();
   }

   public void closeAuth() {
      this.authGeneration++;
      this.authDialog = false;
      this.login.cancel();
      this.clientId.unfocus();
      this.hits.clear();
      this.modalTargets.clear();
   }

   public boolean deletionOpen() {
      return this.deleting != null || this.clearingAccounts;
   }

   public void closeDelete() {
      this.deleting = null;
      this.clearingAccounts = false;
      this.clearTargets = List.of();
      this.hits.clear();
      this.modalTargets.clear();
   }

   public AllEntry removalEntry(Alts alt) {
      return new AllEntry(alt.key(), alt.isMicrosoft() ? alt.getMicrosoftId() : "", alt.isPinned());
   }

   public void openClearAccounts() {
      if (!this.deleteBusy) {
         Set<String> keys = UnpinnedUtil.unpinned(this.manager().getAlts().stream().map(this::removalEntry).toList())
            .stream()
            .map(AllEntry::key)
            .collect(Collectors.toSet());
         this.clearTargets = this.manager().getAlts().stream().filter(alt -> keys.contains(alt.key())).toList();
         if (!this.clearTargets.isEmpty()) {
            this.cancelServerEntry();
            this.rotating = this.draggingScroll = false;
            this.nickname.unfocus();
            this.search.unfocus();
            this.deleting = null;
            this.clearingAccounts = true;
            this.deleteError = "";
            this.modalFocus = "delete-cancel";
            this.keyboardFocus = false;
            this.hits.clear();
            this.modalTargets.clear();
         }
      }
   }

   public void startLogin() {
      if (!this.login.state().busy() && !this.pickingCookies) {
         this.authFeedback = "";
         String id = this.clientId.text().trim();

         try {
            Flow.validateClientId(id);
         } catch (AuthException e) {
            this.authFeedback(e.getMessage());
            this.modalFocus = "auth-id";
            this.clientId.focus();
            return;
         }

         this.clientId.unfocus();
         this.login.login(id, () -> {
            this.selected = mc.getUser().getName();
            this.closeAuth();
            this.notice(ClientText.label("Вход Microsoft выполнен: ") + this.selected);
         });
      }
   }

   public void chooseCookies() {
      if (!this.login.state().busy() && !this.pickingCookies) {
         String id = this.clientId.text().trim();
         this.clientId.unfocus();

         try {
            Flow.validateClientId(id);
         } catch (AuthException e) {
            this.authFeedback(e.getMessage());
            this.modalFocus = "auth-id";
            this.clientId.focus();
            return;
         }

         int generation = this.authGeneration;
         this.pickingCookies = true;
         this.authFeedback(ClientText.label("Выбери файл cookies в открывшемся окне."));
         SwingUtilities.invokeLater(() -> {
            try {
               JFileChooser picker = new JFileChooser();
               picker.setDialogTitle(ClientText.label("Выбери свой файл Microsoft cookies (Netscape)"));
               picker.setFileFilter(new FileNameExtensionFilter("Netscape cookies (*.txt, *.cookies)", "txt", "cookies"));
               picker.setMultiSelectionEnabled(false);
               if (picker.showOpenDialog(null) == 0) {
                  java.nio.file.Path file = picker.getSelectedFile().toPath();
                  mc.execute(() -> {
                     if (this.authDialog && this.authGeneration == generation) {
                        this.authFeedback = "";
                        this.login.cookies(id, file, () -> {
                           this.selected = mc.getUser().getName();
                           this.closeAuth();
                           this.notice(ClientText.label("Вход Microsoft выполнен: ") + this.selected);
                        });
                     }
                  });
                  return;
               }
            } catch (Exception failure) {
               mc.execute(() -> {
                  if (this.authDialog && this.authGeneration == generation) {
                     this.authFeedback(ClientText.label("Не удалось открыть выбор файла cookies. Повтори попытку."));
                  }
               });
               return;
            } finally {
               mc.execute(() -> {
                  this.pickingCookies = false;
                  if (this.authDialog && this.authGeneration == generation && this.authFeedback.equals(ClientText.label("Выбери файл cookies в открывшемся окне."))) {
                     this.authFeedback = "";
                  }
               });
            }
         });
      }
   }

   public void browse(String url) {
      int generation = this.authGeneration;
      CompletableFuture.runAsync(() -> {
         try {
            Util.getPlatform().openUri(URI.create(url));
         } catch (Exception exception) {
            mc.execute(() -> {
               if (this.authDialog && this.authGeneration == generation) {
                  this.authFeedback(ClientText.label("Не удалось открыть браузер. Открой сайт Microsoft вручную."));
               }
            });
         }
      });
   }

   public void authFeedback(String text) {
      this.authFeedback = text;
      this.authFeedbackState = this.login.state();
   }

   public List<String> paragraphLines(String value, float width, int size) {
      Font font = FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale)));
      List<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();

      for (String word : value.split(" ")) {
         if (!line.isEmpty() && font.getTextWidth(line + " " + word) > width * this.scale) {
            lines.add(line.toString());
            line.setLength(0);
         }

         if (!line.isEmpty()) {
            line.append(' ');
         }

         line.append(word);
      }

      if (!line.isEmpty()) {
         lines.add(line.toString());
      }

      return lines;
   }

   public float paragraphHeight(String value, float width, int size) {
      List<String> lines = this.paragraphLines(value, width, size);
      return lines.isEmpty()
         ? 0.0F
         : (lines.size() - 1) * (size + 5) + FontRegistry.sfmedium(Math.max(8, Math.round(size * this.scale))).getTextHeight() / this.scale;
   }

   public void paragraph(String value, float x, float y, float width, int size, boolean muted) {
      for (String line : this.paragraphLines(value, width, size)) {
         this.label(line, x, y, size, muted);
         y += size + 5;
      }
   }

   public void renderAuth() {
      this.hits.clear();
      this.modalTargets.clear();
      this.box(
         -this.ox / this.scale, -this.oy / this.scale, mc.getWindow().getWidth() / this.scale, mc.getWindow().getHeight() / this.scale, Color.of(0, 0, 0, 170)
      );
      float dialogX = 216.0F;
      float contentX = dialogX + 24.0F;
      this.box(dialogX, 85.0F, 534.0F, 380.0F, AccentUtil.surface2(255.0));
      this.box(dialogX + 1.0F, 86.0F, 532.0F, 378.0F, AccentUtil.bg(255.0));
      Font titleFont = FontRegistry.sfmedium(Math.max(8, Math.round(20.0F * this.scale)));
      this.microsoftMark(contentX, 109.0F + (32.0F - this.microsoftMarkSize()) / 2.0F);
      this.label(ClientText.label("Вход Microsoft / Xbox"), contentX + 27.0F, 109.0F + (32.0F - titleFont.getTextHeight() / this.scale) / 2.0F, 20, false);
      this.modalIconButton("auth-close", "\ue5cd", ClientText.label("Закрыть"), contentX + 386.0F, 109.0F, 100.0F, 32.0F, this::closeAuth);
      AuthFeedbackState state = this.login.state();
      if (this.authFeedbackState != null && this.authFeedbackState != state) {
         this.authFeedback = "";
         this.authFeedbackState = null;
      }

      boolean busy = state.busy() || this.pickingCookies;
      if (busy) {
         this.clientId.unfocus();
      }

      if (state.code() != null) {
         this.paragraph(
            ClientText.label("Открой страницу Microsoft, войди в свой аккаунт и введи этот код. Пароль вводится только на сайте Microsoft."), contentX, 161.0F, 486.0F, 14, true
         );
         this.centered(state.code().code(), 483.0F, 222.0F, 28, false);
         this.modalButton("auth-browser", ClientText.label("Открыть Microsoft"), contentX, 276.0F, 237.0F, 38.0F, true, () -> this.browse("https://www.microsoft.com/link"));
         this.modalButton("auth-copy", ClientText.label("Скопировать код"), contentX + 249.0F, 276.0F, 237.0F, 38.0F, false, () -> {
            mc.keyboardHandler.setClipboard(state.code().code());
            this.authFeedback(ClientText.label("Код скопирован. Вставь его на странице Microsoft."));
         });
         long seconds = Math.max(0L, (state.code().expiresAt() - System.currentTimeMillis()) / 1000L);
         this.label(ClientText.label("Код действует ещё ") + seconds / 60L + ":" + String.format(Locale.ROOT, "%02d", seconds % 60L), contentX, 338.0F, 13, true);
      } else {
         this.paragraph(
            ClientText.label("Вход через официальный сайт Microsoft. Нужен Client ID твоего приложения с разрешением для Minecraft API."), contentX, 161.0F, 486.0F, 14, true
         );
         this.label("Application (client) ID", contentX, 208.0F, 13, false);
         this.box(contentX, 230.0F, 486.0F, 36.0F, AccentUtil.bgDeep(255.0));
         this.clientId
            .render(
               this.rects,
               this.texts,
               FontRegistry.sfmedium(Math.max(8, Math.round(13.0F * this.scale))),
               this.ox + (contentX + 10.0F) * this.scale,
               this.oy + 230.0F * this.scale,
               36.0F * this.scale,
               "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx",
               this.alpha,
               System.currentTimeMillis()
            );
         if (!busy) {
            this.hit(contentX, 230.0F, 486.0F, 36.0F, this.clientId::focus);
            this.modalTargets.add(new ModalTarget("auth-id", this.hits.getLast(), true));
         }

         if (!busy) {
            this.modalButton("auth-login", ClientText.label("Получить код входа"), contentX, 278.0F, 237.0F, 38.0F, true, this::startLogin);
            this.modalButton(
               "auth-register",
               ClientText.label("Зарегистрировать приложение"),
               contentX + 249.0F,
               278.0F,
               237.0F,
               38.0F,
               false,
               () -> this.browse("https://entra.microsoft.com/#view/Microsoft_AAD_RegisteredApps/ApplicationsListBlade")
            );
            this.modalIconButton("auth-cookies", "\ue9fc", ClientText.label("Импорт своего файла cookies"), contentX, 328.0F, 486.0F, 36.0F, this::chooseCookies);
         } else {
            this.disabledButton(this.pickingCookies ? ClientText.label("Выбор файла…") : ClientText.label("Подключение…"), contentX, 278.0F, 237.0F, 38.0F);
            this.disabledButton(ClientText.label("Зарегистрировать приложение"), contentX + 249.0F, 278.0F, 237.0F, 38.0F);
            this.disabledButton(ClientText.label("Импорт своего файла cookies"), contentX, 328.0F, 486.0F, 36.0F);
         }
      }

      this.box(contentX, 382.0F, 486.0F, 1.0F, AccentUtil.surface2(255.0));
      String feedback = !this.authFeedback.isEmpty() ? this.authFeedback : state.message();
      this.paragraph(
         feedback.isEmpty() ? ClientText.label("Cookies: свой файл Netscape, до 256 КБ. Файл не сохраняется. Сохранённый вход защищён профилем Windows.") : feedback,
         contentX,
         397.0F,
         486.0F,
         13,
         feedback.isEmpty()
      );
      this.drawModalFocus();
   }

   public void renderDelete() {
      this.hits.clear();
      this.modalTargets.clear();
      this.box(
         -this.ox / this.scale, -this.oy / this.scale, mc.getWindow().getWidth() / this.scale, mc.getWindow().getHeight() / this.scale, Color.of(0, 0, 0, 170)
      );
      String description = this.clearingAccounts
         ? ClientText.label("Будут удалены аккаунты: ") + this.clearTargets.size() + ClientText.label(". Закреплённые останутся. Текущая игровая сессия не изменится.")
         : (
            this.deleting.isMicrosoft()
               ? ClientText.label("Аккаунт и защищённый сохранённый вход будут удалены с этого компьютера. Лицензия Microsoft останется твоей.")
               : ClientText.label("Ник и его последний сервер будут удалены из списка. Текущая игровая сессия не изменится.")
         );
      float titleHeight = FontRegistry.sfmedium(Math.max(8, Math.round(21.0F * this.scale))).getTextHeight() / this.scale;
      float bodyHeight = this.paragraphHeight(description, 438.0F, 14);
      float errorHeight = this.deleteError.isEmpty() ? 0.0F : 12.0F + this.paragraphHeight(this.deleteError, 438.0F, 12);
      float dialogHeight = 24.0F + titleHeight + 14.0F + bodyHeight + errorHeight + 20.0F + 38.0F + 24.0F;
      float top = (550.0F - dialogHeight) / 2.0F;
      float bodyY = top + 24.0F + titleHeight + 14.0F;
      float actionsY = bodyY + bodyHeight + errorHeight + 20.0F;
      float dialogX = 240.0F;
      float contentX = dialogX + 24.0F;
      this.box(dialogX, top, 486.0F, dialogHeight, AccentUtil.surface2(255.0));
      this.box(dialogX + 1.0F, top + 1.0F, 484.0F, dialogHeight - 2.0F, AccentUtil.bg(255.0));
      this.label(this.clearingAccounts ? ClientText.label("Удалить незакреплённые?") : ClientText.label("Удалить ") + this.deleting.getName() + "?", contentX, top + 24.0F, 21, false);
      this.paragraph(description, contentX, bodyY, 438.0F, 14, true);
      if (!this.deleteError.isEmpty()) {
         this.paragraph(this.deleteError, contentX, bodyY + bodyHeight + 12.0F, 438.0F, 12, false);
      }

      if (this.deleteBusy) {
         float statusHeight = FontRegistry.sfmedium(Math.max(8, Math.round(14.0F * this.scale))).getTextHeight() / this.scale;
         this.label(
            this.clearingAccounts ? ClientText.label("Удаление аккаунтов…") : ClientText.label("Удаление сохранённого входа…"), contentX, actionsY + (38.0F - statusHeight) / 2.0F, 14, true
         );
      } else {
         this.modalButton("delete-cancel", ClientText.label("Отмена"), contentX, actionsY, 204.0F, 38.0F, false, this::closeDelete);
         this.modalButton(
            "delete-confirm", this.clearingAccounts ? ClientText.label("Удалить незакреплённые") : ClientText.label("Удалить аккаунт"), contentX + 220.0F, actionsY, 218.0F, 38.0F, true, () -> {
               if (this.clearingAccounts) {
                  this.deleteAccounts(this.clearTargets, true);
               } else {
                  this.deleteAccount(this.deleting);
               }
            }
         );
         this.drawModalFocus();
      }
   }

   public void deleteAccount(Alts target) {
      if (target != null) {
         this.deleteAccounts(List.of(target), false);
      }
   }

   public void deleteAccounts(List<Alts> targets, boolean preservePinned) {
      if (!this.deleteBusy) {
         List<Alts> current = List.copyOf(this.manager().getAlts());
         List<Alts> requested = targets.stream().filter(current::contains).filter(alt -> !preservePinned || !alt.isPinned()).toList();
         if (requested.isEmpty()) {
            this.closeDelete();
         } else {
            List<AllEntry> allEntries = current.stream().map(this::removalEntry).toList();
            List<AllEntry> requestedEntries = requested.stream().map(this::removalEntry).toList();
            this.deleteBusy = true;
            this.deleteError = "";
            CompletableFuture.runAsync(() -> {
               RemovalResult result = UnpinnedUtil.remove(allEntries, requestedEntries, FileUtil::forget);
               mc.execute(() -> {
                  for (Alts target : requested) {
                     if (result.removed().contains(target.key())) {
                        this.manager().removeAlt(target);
                        if (this.selected.equalsIgnoreCase(target.getName())) {
                           this.selected = "";
                        }

                        this.rowHover.remove(target.key());
                        if (this.manager().getActiveName().equalsIgnoreCase(target.getName())) {
                           this.manager().setActiveName("");
                        }
                     }
                  }

                  this.save();
                  this.deleteBusy = false;
                  this.scrollTarget = 0.0F;
                  this.smoothScroll.snap(0.0);
                  this.revealSelection = true;
                  if (result.failed().isEmpty()) {
                     this.closeDelete();
                  } else {
                     this.clearTargets = requested.stream().filter(alt -> result.failed().contains(alt.key())).toList();
                     String error = ClientText.label("Не удалось удалить сохранённый вход. Повтори попытку.");
                     if (this.deletionOpen()) {
                        this.deleteError = error;
                     } else {
                        this.notice(error);
                     }
                  }
               });
            }).exceptionally(failure -> {
               mc.execute(() -> {
                  this.deleteBusy = false;
                  if (this.deletionOpen()) {
                     this.deleteError = ClientText.label("Не удалось удалить сохранённый вход. Повтори попытку.");
                  } else {
                     this.notice(ClientText.label("Не удалось удалить сохранённый вход. Повтори попытку."));
                  }
               });
               return null;
            });
         }
      }
   }
}
