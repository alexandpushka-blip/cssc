package tech.templar.ui;

import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.RenderOverlayPostEvent;
import tech.templar.render.BlurAware;
import tech.templar.render.BlurBatch;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.ui.Focus;
import tech.templar.util.render.GetKeyUtil;
import tech.templar.util.script.Macro;
import tech.templar.util.script.MacroManager;
import tech.templar.util.render.Rects;
import tech.templar.util.text.Texts;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.NonNull;
import org.lwjgl.glfw.GLFW;
import tech.templar.Templar;

public class MacroEditorScreen extends net.minecraft.client.gui.screens.Screen implements Listener, BlurAware {
   public static final float PANEL_W = 470.0F;
   public static final float ROW_H = 26.0F;
   public static final int VISIBLE_ROWS = 7;
   public static final float FIELD_H = 22.0F;
   public static final float HEADER_H = 42.0F;
   public static final float NAME_COL_W = 104.0F;
   public static final float ICON_BTN = 16.0F;
   public static final float KEY_COL_W = 52.0F;
   public static final float SCROLL_BTN_H = 14.0F;
   public final StringBuilder nameInput = new StringBuilder();
   public final StringBuilder messageInput = new StringBuilder();
   public int keyInput = -1;
   public Focus focus = Focus.NONE;
   public float anim;
   public int scrollRow;
   public String flash = "";
   public long flashUntil;
   public int dragIndex = -1;
   public float dragGrabOffset;
   public float dragMouseY;
   public float[] rowHover = new float[0];
   public float[] deleteHover = new float[0];
   public float[] eyeHover = new float[0];
   public float[] keyHover = new float[0];
   public float addHover;
   public float closeHover;
   public float upHover;
   public float downHover;
   public long lastFrame;
   public Macro rebinding;
   public float panelX;
   public float panelY;
   public float panelH;
   public float listTop;
   public float nameX;
   public float messageX;
   public float keyX;
   public float fieldsY;
   public float nameW;
   public float messageW;
   public float keyW;
   public float addX;
   public float addY;
   public float addW;
   public float addH;
   public float closeX;
   public float closeY;
   public float scrollUpY;
   public float scrollDownY;
   public float scrollBtnX;
   public float scrollBtnW;

   public MacroEditorScreen() {
      super(Component.literal("macros"));
   }

   public void init() {
      super.init();
      EventBus.register(this);
   }

   public void onClose() {
      EventBus.unregister(this);
      super.onClose();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof RenderOverlayPostEvent && mc.gui.screen() == this) {
         this.render();
      }
   }

   public MacroManager macros() {
      return Templar.getInstance().getMacroManager();
   }

   public List<Macro> list() {
      return this.macros().snapshot();
   }

   public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
      double mx = event.x() * mc.getWindow().getGuiScale();
      double my = event.y() * mc.getWindow().getGuiScale();
      if (event.button() != 0) {
         return super.mouseClicked(event, doubleClick);
      }

      if (this.rebinding != null) {
         this.rebinding.setKey(event.button());
         this.rebinding = null;
         Templar.getInstance().getConfigManager().save("autocfg");
         return true;
      }

      if (this.focus == Focus.KEY) {
         this.keyInput = event.button();
         this.focus = Focus.NONE;
         return true;
      }

      if (hit(mx, my, this.closeX, this.closeY, 20.0F, 20.0F)) {
         this.onClose();
         return true;
      }

      if (hit(mx, my, this.nameX, this.fieldsY, this.nameW, 22.0F)) {
         this.focus = Focus.NAME;
         return true;
      }

      if (hit(mx, my, this.messageX, this.fieldsY, this.messageW, 22.0F)) {
         this.focus = Focus.MESSAGE;
         return true;
      }

      if (hit(mx, my, this.keyX, this.fieldsY, this.keyW, 22.0F)) {
         this.focus = Focus.KEY;
         return true;
      }

      if (hit(mx, my, this.addX, this.addY, this.addW, this.addH)) {
         this.submit();
         return true;
      }

      List<Macro> items = this.list();
      if (items.size() > 7) {
         if (hit(mx, my, this.scrollBtnX, this.scrollUpY, this.scrollBtnW, 14.0F)) {
            this.scrollRow--;
            this.clampScroll(items.size());
            return true;
         }

         if (hit(mx, my, this.scrollBtnX, this.scrollDownY, this.scrollBtnW, 14.0F)) {
            this.scrollRow++;
            this.clampScroll(items.size());
            return true;
         }
      }

      int shown = Math.min(items.size(), 7);

      for (int cell = 0; cell < shown; cell++) {
         int index = this.scrollRow + cell;
         if (index >= items.size()) {
            break;
         }

         Macro macro = items.get(index);
         float rowY = this.listTop + cell * 26.0F;
         float rowMid = rowY + 12.0F;
         float delX = this.panelX + 470.0F - 16.0F - 14.0F;
         float delY = rowMid - 8.0F;
         if (hit(mx, my, delX, delY, 16.0F, 16.0F)) {
            this.macros().removeMacro(macro);
            Templar.getInstance().getConfigManager().save("autocfg");
            this.notice(ClientText.label("Удалён: ") + macro.getName());
            if (this.rebinding == macro) {
               this.rebinding = null;
            }

            this.clampScroll(items.size() - 1);
            return true;
         }

         float eyeX = delX - 16.0F - 4.0F;
         if (hit(mx, my, eyeX, delY, 16.0F, 16.0F)) {
            macro.setGuiOnly(!macro.isGuiOnly());
            Templar.getInstance().getConfigManager().save("autocfg");
            this.notice(macro.isGuiOnly() ? macro.getName() + ClientText.label(": только из этого окна") : macro.getName() + ClientText.label(": работает по клавише"));
            return true;
         }

         float keyBadgeW = this.keyBadgeWidth(macro);
         float keyBadgeX = eyeX - 6.0F - keyBadgeW;
         if (hit(mx, my, keyBadgeX, rowY + 4.0F, keyBadgeW, 16.0F)) {
            this.rebinding = this.rebinding == macro ? null : macro;
            this.focus = Focus.NONE;
            return true;
         }

         if (hit(mx, my, this.panelX + 34.0F, rowY, 104.0F, 24.0F)) {
            this.macros().run(macro);
            this.notice(ClientText.label("Отправлен: ") + macro.getName());
            return true;
         }

         if (hit(mx, my, this.panelX + 12.0F, rowY, 446.0F, 26.0F)) {
            this.dragIndex = index;
            this.dragGrabOffset = (float)my - rowY;
            this.dragMouseY = (float)my;
            this.focus = Focus.NONE;
            this.rebinding = null;
            return true;
         }
      }

      this.focus = Focus.NONE;
      this.rebinding = null;
      return super.mouseClicked(event, doubleClick);
   }

   public boolean mouseDragged(@NonNull MouseButtonEvent event, double dx, double dy) {
      if (this.dragIndex >= 0) {
         this.dragMouseY = (float)(event.y() * mc.getWindow().getGuiScale());
         return true;
      } else {
         return super.mouseDragged(event, dx, dy);
      }
   }

   public boolean mouseReleased(@NonNull MouseButtonEvent event) {
      if (this.dragIndex >= 0) {
         int size = this.list().size();
         float centerY = this.dragMouseY - this.dragGrabOffset + 13.0F;
         int cell = (int)Math.floor((centerY - this.listTop) / 26.0F);
         int target = Mth.clamp(this.scrollRow + cell, 0, Math.max(0, size - 1));
         if (target != this.dragIndex) {
            this.macros().moveMacro(this.dragIndex, target);
            Templar.getInstance().getConfigManager().save("autocfg");
         }

         this.dragIndex = -1;
         return true;
      } else {
         return super.mouseReleased(event);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      int size = this.list().size();
      if (size > 7) {
         this.scrollRow = this.scrollRow - (int)Math.signum(vertical);
         this.clampScroll(size);
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
      }
   }

   public boolean charTyped(CharacterEvent event) {
      StringBuilder target = this.focus == Focus.NAME ? this.nameInput : (this.focus == Focus.MESSAGE ? this.messageInput : null);
      if (target == null) {
         return super.charTyped(event);
      }

      String typed = event.codepointAsString();

      for (int i = 0; i < typed.length(); i++) {
         char c = typed.charAt(i);
         if (!Character.isISOControl(c) && (this.focus != Focus.NAME || !Character.isWhitespace(c)) && target.length() < (this.focus == Focus.NAME ? 24 : 180)) {
            target.append(c);
         }
      }

      return true;
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.rebinding != null) {
         if (event.key() == 256) {
            this.rebinding = null;
         } else {
            this.rebinding.setKey(event.key() == 261 ? -1 : event.key());
            this.rebinding = null;
            Templar.getInstance().getConfigManager().save("autocfg");
         }

         return true;
      } else if (this.focus == Focus.KEY) {
         if (event.key() == 256) {
            this.focus = Focus.NONE;
         } else if (event.key() == 261) {
            this.keyInput = -1;
            this.focus = Focus.NONE;
         } else {
            this.keyInput = event.key();
            this.focus = Focus.NONE;
         }

         return true;
      } else {
         StringBuilder target = this.focus == Focus.NAME ? this.nameInput : (this.focus == Focus.MESSAGE ? this.messageInput : null);
         if (target == null) {
            return super.keyPressed(event);
         }

         boolean ctrl = GLFW.glfwGetKey(mc.getWindow().handle(), 341) == 1 || GLFW.glfwGetKey(mc.getWindow().handle(), 345) == 1;
         if (ctrl && event.key() == 86) {
            String clip = mc.keyboardHandler.getClipboard();

            for (int i = 0; i < clip.length(); i++) {
               char c = clip.charAt(i);
               if (!Character.isISOControl(c)
                  && (this.focus != Focus.NAME || !Character.isWhitespace(c))
                  && target.length() < (this.focus == Focus.NAME ? 24 : 180)) {
                  target.append(c);
               }
            }

            return true;
         } else {
            switch (event.key()) {
               case 256:
                  this.focus = Focus.NONE;
                  return true;
               case 257:
               case 335:
                  this.submit();
                  return true;
               case 258:
                  this.focus = this.focus == Focus.NAME ? Focus.MESSAGE : Focus.KEY;
                  return true;
               case 259:
                  if (target.length() > 0) {
                     target.setLength(target.length() - 1);
                  }

                  return true;
               default:
                  return true;
            }
         }
      }
   }

   public void submit() {
      String name = this.nameInput.toString().trim();
      String message = this.messageInput.toString().trim();
      if (name.isEmpty()) {
         this.notice(ClientText.label("Впиши имя макроса"));
         this.focus = Focus.NAME;
      } else if (message.isEmpty()) {
         this.notice(ClientText.label("Впиши сообщение или /команду"));
         this.focus = Focus.MESSAGE;
      } else if (this.keyInput == -1) {
         this.notice(ClientText.label("Назначь клавишу"));
         this.focus = Focus.KEY;
      } else if (this.macros().getMacro(name).isPresent()) {
         this.notice(ClientText.label("Макрос «") + name + ClientText.label("» уже есть"));
         this.focus = Focus.NAME;
      } else {
         this.macros().addMacro(name, message, this.keyInput);
         Templar.getInstance().getConfigManager().save("autocfg");
         this.notice(ClientText.label("Добавлен: ") + name);
         this.nameInput.setLength(0);
         this.messageInput.setLength(0);
         this.keyInput = -1;
         this.focus = Focus.NONE;
         this.clampScroll(this.list().size());
      }
   }

   public void notice(String text) {
      this.flash = text;
      this.flashUntil = System.currentTimeMillis() + 2600L;
   }

   public void clampScroll(int size) {
      this.scrollRow = Math.max(0, Math.min(Math.max(0, size - 7), this.scrollRow));
   }

   public static boolean hit(double mx, double my, float x, float y, float w, float h) {
      return mx >= x && mx <= x + w && my >= y && my <= y + h;
   }

   public String keyLabel(Macro macro) {
      if (this.rebinding == macro) {
         return "...";
      }

      String key = macro.getKeyName();
      return key != null && !key.isBlank() ? key : "—";
   }

   public float keyBadgeWidth(Macro macro) {
      return 52.0F;
   }

   public void render() {
      long now = System.currentTimeMillis();
      float dt = this.lastFrame == 0L ? 0.016F : Math.min((float)(now - this.lastFrame) / 1000.0F, 0.05F);
      this.lastFrame = now;
      float ease = 1.0F - (float)Math.exp(-dt * 16.0F);
      this.anim = Math.min(1.0F, this.anim + dt * 5.5F);
      float a = this.anim;
      List<Macro> items = this.list();
      this.clampScroll(items.size());
      int shown = Math.max(1, Math.min(items.size(), 7));
      if (this.rowHover.length != 7) {
         this.rowHover = new float[7];
         this.deleteHover = new float[7];
         this.eyeHover = new float[7];
         this.keyHover = new float[7];
      }

      float sw = mc.getWindow().getScreenWidth();
      float sh = mc.getWindow().getScreenHeight();
      boolean scrollable = items.size() > 7;
      float scrollExtra = scrollable ? 36.0F : 0.0F;
      this.panelH = 92.0F + shown * 26.0F + 34.0F + scrollExtra;
      this.panelX = sw / 2.0F - 235.0F;
      this.panelY = sh / 2.0F - this.panelH / 2.0F;
      float mx = (float)mc.mouseHandler.xpos();
      float my = (float)mc.mouseHandler.ypos();
      this.fieldsY = this.panelY + 42.0F + 6.0F;
      this.nameX = this.panelX + 12.0F;
      this.nameW = 96.0F;
      this.messageX = this.nameX + this.nameW + 6.0F;
      this.messageW = 446.0F - this.nameW - 6.0F - 74.0F - 6.0F - 58.0F - 6.0F;
      this.keyX = this.messageX + this.messageW + 6.0F;
      this.keyW = 74.0F;
      this.addX = this.keyX + this.keyW + 6.0F;
      this.addY = this.fieldsY;
      this.addW = 58.0F;
      this.addH = 22.0F;
      this.scrollBtnX = this.panelX + 12.0F;
      this.scrollBtnW = 446.0F;
      this.scrollUpY = this.fieldsY + 22.0F + 12.0F;
      this.listTop = scrollable ? this.scrollUpY + 14.0F + 4.0F : this.fieldsY + 22.0F + 16.0F;
      this.scrollDownY = this.listTop + Math.min(items.size(), 7) * 26.0F + 4.0F;
      this.closeX = this.panelX + 470.0F - 30.0F;
      this.closeY = this.panelY + 11.0F;
      Font title = FontRegistry.sfbold(15);
      Font body = FontRegistry.sfbold(13);
      Font small = FontRegistry.sfbold(12);
      Font icons = FontRegistry.icons(14);
      Font icons13 = FontRegistry.icons(13);
      Color.globalAlpha(1.0F);
      if (a > 0.25F) {
         new BlurBatch(BlurAware.blurProvider()).rectSized(this.panelX, this.panelY, 470.0F, this.panelH, 12.0F).build().tryDraw().close();
      }

      try (
         Rects rects = new Rects()
            .rectSizedColor(this.panelX - 1.0F, this.panelY - 1.0F, 472.0F, this.panelH + 2.0F, 13.0F, AccentUtil.surfaceLine(255.0F * a))
            .rectSizedColor(this.panelX, this.panelY, 470.0F, this.panelH, 12.0F, AccentUtil.bg(242.0F * a))
            .rectSizedColor(this.panelX + 12.0F, this.panelY + 42.0F - 8.0F, 446.0F, 0.1F, 0.0F, AccentUtil.surface2(255.0F * a));
         Texts texts = new Texts(body);
      ) {
         float headCenter = this.panelY + 17.0F;
         texts.text(
            new PickerTitle("\ue312", this.panelX + 12.0F, headCenter - icons.getTextHeight() / 2.0F).withFont(icons).withColor(AccentUtil.accentText(255.0F * a))
         );
         texts.text(
            new PickerTitle(ClientText.label("Макросы"), this.panelX + 12.0F + icons.getTextWidth("\ue312") + 6.0F, headCenter - title.getTextHeight() / 2.0F)
               .withFont(title)
               .withColor(AccentUtil.textPrimary(255.0F * a))
         );
         texts.text(
            new PickerTitle(
                  items.size() + ClientText.label(" шт."), this.panelX + 470.0F - 46.0F - small.getTextWidth(items.size() + ClientText.label(" шт.")), headCenter - small.getTextHeight() / 2.0F
               )
               .withFont(small)
               .withColor(AccentUtil.textMuted(255.0F * a))
         );
         boolean closeH = hit(mx, my, this.closeX, this.closeY, 20.0F, 20.0F);
         this.closeHover = this.closeHover + ((closeH ? 1.0F : 0.0F) - this.closeHover) * ease;
         if (this.closeHover > 0.01F) {
            rects.rectSizedColor(this.closeX, this.closeY, 20.0F, 20.0F, 6.0F, AccentUtil.surfaceHover(170.0F * this.closeHover * a));
         }

         texts.text(
            new PickerTitle("\ue5cd", this.closeX + (20.0F - icons.getTextWidth("\ue5cd")) / 2.0F, this.closeY + (20.0F - icons.getTextHeight()) / 2.0F)
               .withFont(icons)
               .withColor(Color.interpolateColors(AccentUtil.textMuted(255.0F * a), AccentUtil.accentText(255.0F * a), this.closeHover))
         );
         this.drawField(rects, texts, small, this.nameX, this.nameW, this.focus == Focus.NAME, this.nameInput.toString(), ClientText.label("имя"), a, now);
         this.drawField(
            rects, texts, small, this.messageX, this.messageW, this.focus == Focus.MESSAGE, this.messageInput.toString(), ClientText.label("сообщение или /команда"), a, now
         );
         String keyLabel = this.keyInput == -1 ? "" : GetKeyUtil.getKey(this.keyInput);
         this.drawField(
            rects,
            texts,
            small,
            this.keyX,
            this.keyW,
            this.focus == Focus.KEY,
            this.focus == Focus.KEY ? "" : keyLabel,
            this.focus == Focus.KEY ? ClientText.label("жми...") : ClientText.label("клавиша"),
            a,
            now
         );
         boolean addH2 = hit(mx, my, this.addX, this.addY, this.addW, this.addH);
         this.addHover = this.addHover + ((addH2 ? 1.0F : 0.0F) - this.addHover) * ease;
         Color addBackground = Color.interpolateColors(AccentUtil.accentSurface(255.0F * a), AccentUtil.accent(255.0F * a), this.addHover);
         Color addForeground = AccentUtil.textOn(addBackground, 255.0F * a);
         rects.rectSizedColor(this.addX, this.addY, this.addW, this.addH, 6.0F, addBackground);
         float addLabelW = icons13.getTextWidth("\ue145") + 3.0F + small.getTextWidth("Add");
         texts.text(
            new PickerTitle("\ue145", this.addX + (this.addW - addLabelW) / 2.0F, this.addY + this.addH / 2.0F - icons13.getTextHeight() / 2.0F)
               .withFont(icons13)
               .withColor(addForeground)
         );
         texts.text(
            new PickerTitle(
                  "Add",
                  this.addX + (this.addW - addLabelW) / 2.0F + icons13.getTextWidth("\ue145") + 3.0F,
                  this.addY + this.addH / 2.0F - small.getTextHeight() / 2.0F
               )
               .withFont(small)
               .withColor(addForeground)
         );
         if (items.isEmpty()) {
            String empty = fit(small, ClientText.label("Пока пусто — заполни форму сверху и нажми Add"), 442.0F);
            texts.text(
               new PickerTitle(empty, this.panelX + 235.0F - small.getTextWidth(empty) / 2.0F, this.listTop + 13.0F - small.getTextHeight() / 2.0F)
                  .withFont(small)
                  .withColor(AccentUtil.textMuted(255.0F * a))
            );
         }

         int visible = Math.min(items.size(), 7);

         for (int cell = 0; cell < visible; cell++) {
            int index = this.scrollRow + cell;
            if (index >= items.size()) {
               break;
            }

            Macro macro = items.get(index);
            boolean dragged = index == this.dragIndex;
            float rowY = dragged
               ? Mth.clamp(this.dragMouseY - this.dragGrabOffset, this.listTop - 26.0F, this.listTop + visible * 26.0F)
               : this.listTop + cell * 26.0F;
            boolean rowH = !dragged && hit(mx, my, this.panelX + 12.0F, rowY, 446.0F, 26.0F);
            this.rowHover[cell] = this.rowHover[cell] + ((rowH ? 1.0F : 0.0F) - this.rowHover[cell]) * ease;
            float rowAlpha = dragged ? 235.0F : 255.0F;
            if (dragged) {
               rects.rectSizedColor(this.panelX + 11.0F, rowY - 1.0F, 448.0F, 26.0F, 7.0F, AccentUtil.accent(190.0F * a));
            }

            rects.rectSizedColor(
               this.panelX + 12.0F,
               rowY,
               446.0F,
               24.0F,
               6.0F,
               dragged
                  ? AccentUtil.accentSurface(rowAlpha * a)
                  : Color.interpolateColors(AccentUtil.surface(210.0F * a), AccentUtil.surfaceHover(235.0F * a), this.rowHover[cell])
            );
            texts.text(
               new PickerTitle("\ue945", this.panelX + 17.0F, rowY + 12.0F - icons13.getTextHeight() / 2.0F)
                  .withFont(icons13)
                  .withColor(dragged ? AccentUtil.accentText(255.0F * a) : AccentUtil.textMuted((150.0F + 105.0F * this.rowHover[cell]) * a))
            );
            float textY = rowY + 12.0F - body.getTextHeight() / 2.0F;
            boolean nameH = !dragged && hit(mx, my, this.panelX + 34.0F, rowY, 104.0F, 24.0F);
            texts.text(
               new PickerTitle(fit(body, macro.getName(), 98.0F), this.panelX + 34.0F, textY)
                  .withFont(body)
                  .withColor(nameH ? AccentUtil.accentText(255.0F * a) : AccentUtil.textPrimary(255.0F * a))
            );
            float delX = this.panelX + 470.0F - 16.0F - 14.0F;
            float rowMid = rowY + 12.0F;
            float delY = rowMid - 8.0F;
            boolean delH = !dragged && hit(mx, my, delX, delY, 16.0F, 16.0F);
            this.deleteHover[cell] = this.deleteHover[cell] + ((delH ? 1.0F : 0.0F) - this.deleteHover[cell]) * ease;
            if (this.deleteHover[cell] > 0.01F) {
               rects.rectSizedColor(delX, delY, 16.0F, 16.0F, 5.0F, Color.of(235, 75, 85, (int)(200.0F * this.deleteHover[cell] * a)));
            }

            texts.text(
               new PickerTitle("\ue5cd", delX + (16.0F - icons13.getTextWidth("\ue5cd")) / 2.0F, delY + (16.0F - icons13.getTextHeight()) / 2.0F)
                  .withFont(icons13)
                  .withColor(Color.interpolateColors(AccentUtil.textMuted(255.0F * a), Color.of(255, 255, 255, (int)(255.0F * a)), this.deleteHover[cell]))
            );
            float eyeX = delX - 16.0F - 4.0F;
            boolean eyeH = !dragged && hit(mx, my, eyeX, delY, 16.0F, 16.0F);
            this.eyeHover[cell] = this.eyeHover[cell] + ((eyeH ? 1.0F : 0.0F) - this.eyeHover[cell]) * ease;
            if (this.eyeHover[cell] > 0.01F) {
               rects.rectSizedColor(eyeX, delY, 16.0F, 16.0F, 5.0F, AccentUtil.surfaceHover(180.0F * this.eyeHover[cell] * a));
            }

            String eyeGlyph = macro.isGuiOnly() ? "\ue8f5" : "\ue8f4";
            texts.text(
               new PickerTitle(eyeGlyph, eyeX + (16.0F - icons13.getTextWidth(eyeGlyph)) / 2.0F, delY + (16.0F - icons13.getTextHeight()) / 2.0F)
                  .withFont(icons13)
                  .withColor(macro.isGuiOnly() ? AccentUtil.accentText(255.0F * a) : AccentUtil.textMuted((160.0F + 95.0F * this.eyeHover[cell]) * a))
            );
            boolean rebindingThis = this.rebinding == macro;
            String key = fit(small, this.keyLabel(macro), 44.0F);
            float keyBadgeW = 52.0F;
            float keyBadgeX = eyeX - 6.0F - keyBadgeW;
            boolean keyH = !dragged && hit(mx, my, keyBadgeX, rowY + 4.0F, keyBadgeW, 16.0F);
            this.keyHover[cell] = this.keyHover[cell] + ((!keyH && !rebindingThis ? 0.0F : 1.0F) - this.keyHover[cell]) * ease;
            rects.rectSizedColor(
               keyBadgeX,
               rowY + 4.0F,
               keyBadgeW,
               16.0F,
               4.0F,
               rebindingThis
                  ? AccentUtil.accent(255.0F * a)
                  : Color.interpolateColors(AccentUtil.accentDim(255.0F * a), AccentUtil.accentSurface(255.0F * a), this.keyHover[cell])
            );
            texts.text(
               new PickerTitle(key, keyBadgeX + (keyBadgeW - small.getTextWidth(key)) / 2.0F, rowMid - small.getTextHeight() / 2.0F)
                  .withFont(small)
                  .withColor(rebindingThis ? AccentUtil.textOnAccent(255.0F * a) : AccentUtil.accentText(255.0F * a))
            );
            float msgX = this.panelX + 34.0F + 104.0F + 8.0F;
            float msgRoom = keyBadgeX - 8.0F - msgX;
            if (msgRoom > 24.0F) {
               texts.text(
                  new PickerTitle(fit(small, macro.getMessage(), msgRoom), msgX, rowMid - small.getTextHeight() / 2.0F)
                     .withFont(small)
                     .withColor(AccentUtil.textSecondary(215.0F * a))
               );
            }
         }

         if (items.size() > 7) {
            boolean canUp = this.scrollRow > 0;
            boolean canDown = this.scrollRow < items.size() - 7;
            boolean upH = canUp && hit(mx, my, this.scrollBtnX, this.scrollUpY, this.scrollBtnW, 14.0F);
            boolean downH = canDown && hit(mx, my, this.scrollBtnX, this.scrollDownY, this.scrollBtnW, 14.0F);
            this.upHover = this.upHover + ((upH ? 1.0F : 0.0F) - this.upHover) * ease;
            this.downHover = this.downHover + ((downH ? 1.0F : 0.0F) - this.downHover) * ease;
            this.drawScrollButton(rects, texts, icons13, this.scrollBtnX, this.scrollUpY, "\ue316", canUp, this.upHover, a);
            this.drawScrollButton(rects, texts, icons13, this.scrollBtnX, this.scrollDownY, "\ue313", canDown, this.downHover, a);
            float trackH = visible * 26.0F;
            float thumbH = Math.max(16.0F, trackH * (7.0F / items.size()));
            float progress = (float)this.scrollRow / (items.size() - 7);
            rects.rectSizedColor(this.panelX + 470.0F - 7.0F, this.listTop, 2.0F, trackH, 1.0F, AccentUtil.bgDeep(255.0F * a))
               .rectSizedColor(this.panelX + 470.0F - 7.0F, this.listTop + (trackH - thumbH) * progress, 2.0F, thumbH, 1.0F, AccentUtil.accent(200.0F * a));
         }

         String rawHint = now < this.flashUntil && !this.flash.isEmpty()
            ? this.flash
            : (this.rebinding != null ? ClientText.label("Жми клавишу    Delete — снять    ESC — отмена") : ClientText.label("имя — отправить    клавиша — бинд    глаз — только окно"));
         String hint = fit(small, rawHint, 442.0F);
         Color hintColor = (now >= this.flashUntil || this.flash.isEmpty()) && this.rebinding == null
            ? AccentUtil.textMuted(230.0F * a)
            : AccentUtil.accentText(255.0F * a);
         texts.text(
            new PickerTitle(hint, this.panelX + 235.0F - small.getTextWidth(hint) / 2.0F, this.panelY + this.panelH - 22.0F)
               .withFont(small)
               .withColor(hintColor)
         );
         rects.build().tryDraw().close();
         texts.build().tryDraw().close();
      }
   }

   public void drawScrollButton(Rects rects, Texts texts, Font icons, float x, float y, String glyph, boolean enabled, float hover, float a) {
      float alpha = enabled ? a : a * 0.35F;
      rects.rectSizedColor(
         x, y, this.scrollBtnW, 14.0F, 4.0F, Color.interpolateColors(AccentUtil.surface(190.0F * alpha), AccentUtil.surfaceHover(235.0F * alpha), hover)
      );
      texts.text(
         new PickerTitle(glyph, x + (this.scrollBtnW - icons.getTextWidth(glyph)) / 2.0F, y + (14.0F - icons.getTextHeight()) / 2.0F)
            .withFont(icons)
            .withColor(
               enabled
                  ? Color.interpolateColors(AccentUtil.textSecondary(255.0F * alpha), AccentUtil.accentText(255.0F * alpha), hover)
                  : AccentUtil.textMuted(255.0F * alpha)
            )
      );
   }

   public void drawField(Rects rects, Texts texts, Font font, float x, float w, boolean focused, String value, String placeholder, float a, long now) {
      rects.rectSizedColor(x, this.fieldsY, w, 22.0F, 6.0F, focused ? AccentUtil.accent(255.0F * a) : AccentUtil.surfaceLine(255.0F * a));
      rects.rectSizedColor(x + 1.0F, this.fieldsY + 1.0F, w - 2.0F, 20.0F, 5.0F, AccentUtil.surface(255.0F * a));
      boolean showPlaceholder = value.isEmpty();
      String caret = focused && now / 500L % 2L == 0L ? "|" : "";
      String shown = showPlaceholder ? fit(font, placeholder, w - 12.0F) : fitFromEnd(font, value, w - 12.0F - font.getTextWidth(caret)) + caret;
      texts.text(
         new PickerTitle(shown, x + 6.0F, this.fieldsY + 11.0F - font.getTextHeight() / 2.0F)
            .withFont(font)
            .withColor(showPlaceholder ? AccentUtil.textMuted(255.0F * a) : AccentUtil.textPrimary(255.0F * a))
      );
   }

   public static String fit(Font font, String value, float maxWidth) {
      if (value != null && !value.isEmpty() && !(font.getTextWidth(value) <= maxWidth)) {
         String result = value;

         while (result.length() > 1 && font.getTextWidth(result + "..") > maxWidth) {
            result = result.substring(0, result.length() - 1);
         }

         return result + "..";
      } else {
         return value;
      }
   }

   public static String fitFromEnd(Font font, String value, float maxWidth) {
      if (value != null && !value.isEmpty() && !(font.getTextWidth(value) <= maxWidth)) {
         int start = 0;

         while (start < value.length() && font.getTextWidth(value.substring(start)) > maxWidth) {
            start++;
         }

         return value.substring(Math.min(start, value.length()));
      } else {
         return value;
      }
   }
}
