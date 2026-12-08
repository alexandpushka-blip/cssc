package tech.templar.ui;

import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.render.BlurAware;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.GetKeyUtil;
import tech.templar.util.script.Macro;
import tech.templar.util.script.MacroField;
import tech.templar.util.render.Rects;
import tech.templar.util.text.Texts;

import java.util.List;
import net.minecraft.util.Mth;
import tech.templar.Templar;

public final class MacroPanel implements BlurAware {
   public static final float ROW_H = 21.0F;
   public static final float FIELD_H = 22.0F;
   public static final float HEADER_H = 30.0F;
   public static final float PAD = 8.0F;
   public static final float NAME_COL_W = 104.0F;
   public static final float ICON_BTN = 16.0F;
   public static final float KEY_COL_W = 52.0F;
   public static final float SCROLL_BTN_H = 14.0F;
   public static final int VISIBLE_ROWS = 8;
   public final StringBuilder nameInput = new StringBuilder();
   public final StringBuilder messageInput = new StringBuilder();
   public int keyInput = -1;
   public MacroField focus = MacroField.NONE;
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
   public float upHover;
   public float downHover;
   public long lastFrame;
   public Macro rebinding;
   public float panelX;
   public float panelY;
   public float panelW;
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
   public float scrollUpY;
   public float scrollDownY;
   public float scrollBtnX;
   public float scrollBtnW;

   public float computeContentHeight() {
      int shown = Math.max(1, Math.min(this.list().size(), 8));
      boolean scrollable = this.list().size() > 8;
      return 66.0F + (scrollable ? 36.0F : 0.0F) + shown * 21.0F + 18.0F;
   }

   public void render(float cx, float cy, float cw, float ch, double mouseX, double mouseY, long now) {
      float dt = this.dt();
      float ease = 1.0F - (float)Math.exp(-dt * 16.0F);
      List<Macro> items = this.list();
      this.clampScroll(items.size());
      boolean scrollable = items.size() > 8;
      int shown = Math.max(1, Math.min(items.size(), 8));
      this.panelW = Math.min(cw - 16.0F, 490.0F);
      this.panelX = cx + (cw - this.panelW) / 2.0F;
      this.panelY = cy + 6.0F;
      this.panelH = 66.0F + (scrollable ? 36.0F : 0.0F) + shown * 21.0F + 18.0F;
      float fieldsStart = this.panelX + 8.0F + 4.0F + 0.0F + 4.0F;
      float fieldsEnd = this.panelX + this.panelW - 8.0F;
      float totalW = fieldsEnd - fieldsStart - 50.0F - 6.0F - 52.0F - 6.0F - 6.0F;
      this.nameX = fieldsStart;
      this.nameW = Math.max(80.0F, totalW * 0.28F);
      this.messageX = this.nameX + this.nameW + 6.0F;
      this.messageW = totalW - this.nameW;
      this.keyX = this.messageX + this.messageW + 6.0F;
      this.keyW = 52.0F;
      this.addX = this.keyX + this.keyW + 6.0F;
      this.addW = fieldsEnd - this.addX;
      this.addY = this.panelY + 30.0F + 4.0F;
      this.addH = 22.0F;
      this.fieldsY = this.panelY + 30.0F + 4.0F;
      this.scrollBtnX = this.panelX + 8.0F;
      this.scrollBtnW = this.panelW - 16.0F;
      this.scrollUpY = this.fieldsY + 22.0F + 10.0F;
      this.listTop = scrollable ? this.scrollUpY + 14.0F + 4.0F : this.fieldsY + 22.0F + 14.0F;
      this.scrollDownY = this.listTop + shown * 21.0F + 4.0F;
      Font head = FontRegistry.sfbold(13);
      Font font = FontRegistry.sfbold(12);
      Font icons = FontRegistry.icons(13);
      Color.globalAlpha(1.0F);

      try (
         Rects rects = new Rects();
         Texts texts = new Texts(font);
      ) {
         float hc = this.panelY + 15.0F;
         texts.text(new PickerTitle("\ue312", this.panelX + 8.0F, hc - icons.getTextHeight() / 2.0F).withFont(icons).withColor(AccentUtil.accentText(255.0)));
         texts.text(
            new PickerTitle(ClientText.label("Макросы"), this.panelX + 8.0F + icons.getTextWidth("\ue312") + 5.0F, hc - head.getTextHeight() / 2.0F)
               .withFont(head)
               .withColor(AccentUtil.textPrimary(255.0))
         );
         String cnt = String.valueOf(items.size());
         texts.text(
            new PickerTitle(cnt, this.panelX + this.panelW - 8.0F - font.getTextWidth(cnt), hc - font.getTextHeight() / 2.0F)
               .withFont(font)
               .withColor(AccentUtil.textMuted(255.0))
         );
         this.drawField(rects, texts, font, this.nameX, this.nameW, this.focus == MacroField.NAME, this.nameInput.toString(), ClientText.label("имя"), now);
         this.drawField(rects, texts, font, this.messageX, this.messageW, this.focus == MacroField.MESSAGE, this.messageInput.toString(), ClientText.label("сообщение"), now);
         String klb = this.keyInput == -1 ? "" : GetKeyUtil.getKey(this.keyInput);
         this.drawField(
            rects,
            texts,
            font,
            this.keyX,
            this.keyW,
            this.focus == MacroField.KEY,
            this.focus == MacroField.KEY ? "" : klb,
            this.focus == MacroField.KEY ? ClientText.label("жми...") : ClientText.label("клавиша"),
            now
         );
         boolean aH = hit(mouseX, mouseY, this.addX, this.addY, this.addW, this.addH);
         this.addHover = this.addHover + ((aH ? 1.0F : 0.0F) - this.addHover) * ease;
         Color addBackground = Color.interpolateColors(AccentUtil.accentSurface(255.0), AccentUtil.accent(255.0), this.addHover);
         Color addForeground = AccentUtil.textOn(addBackground, 255.0);
         rects.rectSizedColor(this.addX, this.addY, this.addW, this.addH, 6.0F, addBackground);
         float addLW = icons.getTextWidth("\ue145") + 3.0F + font.getTextWidth("Add");
         texts.text(
            new PickerTitle("\ue145", this.addX + (this.addW - addLW) / 2.0F, this.addY + this.addH / 2.0F - icons.getTextHeight() / 2.0F)
               .withFont(icons)
               .withColor(addForeground)
         );
         texts.text(
            new PickerTitle(
                  "Add",
                  this.addX + (this.addW - addLW) / 2.0F + icons.getTextWidth("\ue145") + 3.0F,
                  this.addY + this.addH / 2.0F - font.getTextHeight() / 2.0F
               )
               .withFont(font)
               .withColor(addForeground)
         );
         if (scrollable) {
            boolean canU = this.scrollRow > 0;
            boolean canD = this.scrollRow < items.size() - 8;
            boolean uH = canU && hit(mouseX, mouseY, this.scrollBtnX, this.scrollUpY, this.scrollBtnW, 14.0F);
            boolean dH = canD && hit(mouseX, mouseY, this.scrollBtnX, this.scrollDownY, this.scrollBtnW, 14.0F);
            this.upHover = this.upHover + ((uH ? 1.0F : 0.0F) - this.upHover) * ease;
            this.downHover = this.downHover + ((dH ? 1.0F : 0.0F) - this.downHover) * ease;
            this.drawScrollBtn(rects, texts, icons, this.scrollBtnX, this.scrollUpY, "\ue316", canU, this.upHover);
            this.drawScrollBtn(rects, texts, icons, this.scrollBtnX, this.scrollDownY, "\ue313", canD, this.downHover);
         }

         if (this.rowHover.length != 8) {
            this.rowHover = new float[8];
            this.deleteHover = new float[8];
            this.eyeHover = new float[8];
            this.keyHover = new float[8];
         }

         if (items.isEmpty()) {
            String empty = ClientText.label("Пока пусто — заполни форму и нажми Add");
            texts.text(
               new PickerTitle(empty, this.panelX + this.panelW / 2.0F - font.getTextWidth(empty) / 2.0F, this.listTop + 10.5F - font.getTextHeight() / 2.0F)
                  .withFont(font)
                  .withColor(AccentUtil.textMuted(255.0))
            );
         }

         int first = Math.max(0, Math.min(this.scrollRow, Math.max(0, items.size() - 8)));

         for (int cell = 0; cell < shown; cell++) {
            int idx = first + cell;
            if (idx >= items.size()) {
               break;
            }

            Macro macro = items.get(idx);
            float ry = this.listTop + cell * 21.0F;
            float rm = ry + 10.5F;
            boolean dragged = idx == this.dragIndex;
            float draggedY = dragged ? Mth.clamp(this.dragMouseY - this.dragGrabOffset, this.listTop - 21.0F, this.listTop + shown * 21.0F) : ry;
            float renderY = dragged ? draggedY : ry;
            boolean rowH2 = !dragged && hit(mouseX, mouseY, this.panelX + 8.0F, ry, this.panelW - 16.0F, 21.0F);
            this.rowHover[cell] = this.rowHover[cell] + ((rowH2 ? 1.0F : 0.0F) - this.rowHover[cell]) * ease;
            if (idx == this.dragIndex && dragged) {
               boolean flag = true;
            } else {
               boolean localFlag = false;
            }

            if (dragged) {
               rects.rectSizedColor(this.panelX + 8.0F - 1.0F, renderY - 1.0F, this.panelW - 16.0F + 2.0F, 21.0F, 7.0F, AccentUtil.accent(190.0));
            }

            rects.rectSizedColor(
               this.panelX + 8.0F,
               renderY,
               this.panelW - 16.0F,
               19.0F,
               6.0F,
               dragged
                  ? AccentUtil.accentSurface(235.0)
                  : Color.interpolateColors(AccentUtil.surface(210.0), AccentUtil.surfaceHover(235.0), this.rowHover[cell])
            );
            float ty = renderY + 10.5F - font.getTextHeight() / 2.0F;
            float delX = this.panelX + this.panelW - 16.0F - 8.0F;
            float delY = rm - 8.0F;
            boolean dH2 = !dragged && hit(mouseX, mouseY, delX, delY, 16.0F, 16.0F);
            this.deleteHover[cell] = this.deleteHover[cell] + ((dH2 ? 1.0F : 0.0F) - this.deleteHover[cell]) * ease;
            if (this.deleteHover[cell] > 0.01F) {
               rects.rectSizedColor(delX, delY, 16.0F, 16.0F, 5.0F, Color.of(235, 75, 85, (int)(200.0F * this.deleteHover[cell])));
            }

            texts.text(
               new PickerTitle("\ue5cd", delX + (16.0F - icons.getTextWidth("\ue5cd")) / 2.0F, delY + (16.0F - icons.getTextHeight()) / 2.0F)
                  .withFont(icons)
                  .withColor(Color.interpolateColors(AccentUtil.textMuted(255.0), Color.of(255, 255, 255, 255), this.deleteHover[cell]))
            );
            float eyeX = delX - 16.0F - 4.0F;
            boolean eH = !dragged && hit(mouseX, mouseY, eyeX, delY, 16.0F, 16.0F);
            this.eyeHover[cell] = this.eyeHover[cell] + ((eH ? 1.0F : 0.0F) - this.eyeHover[cell]) * ease;
            if (this.eyeHover[cell] > 0.01F) {
               rects.rectSizedColor(eyeX, delY, 16.0F, 16.0F, 5.0F, AccentUtil.surfaceHover((int)(180.0F * this.eyeHover[cell])));
            }

            String eyeG = macro.isGuiOnly() ? "\ue8f5" : "\ue8f4";
            texts.text(
               new PickerTitle(eyeG, eyeX + (16.0F - icons.getTextWidth(eyeG)) / 2.0F, delY + (16.0F - icons.getTextHeight()) / 2.0F)
                  .withFont(icons)
                  .withColor(macro.isGuiOnly() ? AccentUtil.accentText(255.0) : AccentUtil.textMuted((int)(160.0F + 95.0F * this.eyeHover[cell])))
            );
            boolean rebindThis = this.rebinding == macro;
            String kl = fit(font, rebindThis ? "..." : (macro.getKeyName() != null && !macro.getKeyName().isBlank() ? macro.getKeyName() : "—"), 44.0F);
            float kbX = eyeX - 6.0F - 52.0F;
            boolean kH = !dragged && hit(mouseX, mouseY, kbX, ry + 4.0F, 52.0F, 11.0F);
            this.keyHover[cell] = this.keyHover[cell] + ((!kH && !rebindThis ? 0.0F : 1.0F) - this.keyHover[cell]) * ease;
            rects.rectSizedColor(
               kbX,
               ry + 4.0F,
               52.0F,
               11.0F,
               4.0F,
               rebindThis
                  ? AccentUtil.accent(255.0)
                  : Color.interpolateColors(AccentUtil.accentDim(255.0), AccentUtil.accentSurface(255.0), this.keyHover[cell])
            );
            texts.text(
               new PickerTitle(kl, kbX + (52.0F - font.getTextWidth(kl)) / 2.0F, rm - font.getTextHeight() / 2.0F)
                  .withFont(font)
                  .withColor(rebindThis ? AccentUtil.textOnAccent(255.0) : AccentUtil.accentText(255.0))
            );
            String name = fit(font, macro.getName(), 98.0F);
            texts.text(new PickerTitle(name, this.nameX, ty).withFont(font).withColor(AccentUtil.textPrimary(255.0)));
            float msgRoom = kbX - 8.0F - (this.nameX + 104.0F + 8.0F);
            if (msgRoom > 24.0F) {
               texts.text(
                  new PickerTitle(fit(font, macro.getMessage(), msgRoom), this.nameX + 104.0F + 8.0F, ty)
                     .withFont(font)
                     .withColor(AccentUtil.textSecondary(215.0))
               );
            }
         }

         String hint = System.currentTimeMillis() < this.flashUntil && !this.flash.isEmpty()
            ? this.flash
            : (this.rebinding != null ? ClientText.label("Жми клавишу    Delete — снять    ESC — отмена") : ClientText.label("имя — отправить    клавиша — бинд    глаз — только окно"));
         String hintCut = fit(font, hint, this.panelW - 16.0F);
         texts.text(
            new PickerTitle(
                  hintCut,
                  this.panelX + this.panelW / 2.0F - font.getTextWidth(hintCut) / 2.0F,
                  this.listTop + shown * 21.0F + (scrollable ? 18.0F : 0.0F) + 5.0F
               )
               .withFont(font)
               .withColor(System.currentTimeMillis() >= this.flashUntil && this.rebinding == null ? AccentUtil.textMuted(215.0) : AccentUtil.accentText(230.0))
         );
         rects.build().tryDraw().close();
         texts.build().tryDraw().close();
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button == 1) {
         return false;
      }

      if (this.rebinding != null) {
         this.rebinding.setKey(button);
         this.rebinding = null;
         this.save();
         return true;
      }

      if (this.focus == MacroField.KEY) {
         this.keyInput = button;
         this.focus = MacroField.NONE;
         return true;
      }

      if (hit(mx, my, this.nameX, this.fieldsY, this.nameW, 22.0F)) {
         this.focus = MacroField.NAME;
         return true;
      }

      if (hit(mx, my, this.messageX, this.fieldsY, this.messageW, 22.0F)) {
         this.focus = MacroField.MESSAGE;
         return true;
      }

      if (hit(mx, my, this.keyX, this.fieldsY, this.keyW, 22.0F)) {
         this.focus = MacroField.KEY;
         return true;
      }

      if (hit(mx, my, this.addX, this.addY, this.addW, this.addH)) {
         this.submit();
         return true;
      }

      List<Macro> items = this.list();
      boolean scrollable = items.size() > 8;
      if (scrollable) {
         boolean canU = this.scrollRow > 0;
         boolean canD = this.scrollRow < items.size() - 8;
         if (canU && hit(mx, my, this.scrollBtnX, this.scrollUpY, this.scrollBtnW, 14.0F)) {
            this.scrollRow--;
            this.clampScroll(items.size());
            return true;
         }

         if (canD && hit(mx, my, this.scrollBtnX, this.scrollDownY, this.scrollBtnW, 14.0F)) {
            this.scrollRow++;
            this.clampScroll(items.size());
            return true;
         }
      }

      int first = Math.max(0, Math.min(this.scrollRow, Math.max(0, items.size() - 8)));
      int shown = Math.min(items.size(), 8);

      for (int cell = 0; cell < shown; cell++) {
         int idx = first + cell;
         if (idx >= items.size()) {
            break;
         }

         Macro macro = items.get(idx);
         float ry = this.listTop + cell * 21.0F;
         float rm = ry + 10.5F;
         float delX = this.panelX + this.panelW - 16.0F - 8.0F;
         if (hit(mx, my, delX, rm - 8.0F, 16.0F, 16.0F)) {
            Templar.getInstance().getMacroManager().removeMacro(macro);
            this.save();
            this.notice(ClientText.label("Удалён: ") + macro.getName());
            this.clampScroll(items.size() - 1);
            if (this.rebinding == macro) {
               this.rebinding = null;
            }

            return true;
         }

         float eyeX = delX - 16.0F - 4.0F;
         if (hit(mx, my, eyeX, rm - 8.0F, 16.0F, 16.0F)) {
            macro.setGuiOnly(!macro.isGuiOnly());
            this.save();
            this.notice(macro.isGuiOnly() ? macro.getName() + ClientText.label(": только из GUI") : macro.getName() + ClientText.label(": по клавише"));
            return true;
         }

         float kbX = eyeX - 6.0F - 52.0F;
         if (hit(mx, my, kbX, ry + 4.0F, 52.0F, 11.0F)) {
            this.rebinding = this.rebinding == macro ? null : macro;
            this.focus = MacroField.NONE;
            return true;
         }

         if (hit(mx, my, this.nameX, ry, 104.0F, 21.0F)) {
            Templar.getInstance().getMacroManager().run(macro);
            this.notice(ClientText.label("Отправлен: ") + macro.getName());
            return true;
         }

         if (hit(mx, my, this.panelX + 8.0F, ry, this.panelW - 16.0F, 21.0F)) {
            this.dragIndex = idx;
            this.dragGrabOffset = (float)my - ry;
            this.dragMouseY = (float)my;
            this.focus = MacroField.NONE;
            this.rebinding = null;
            return true;
         }
      }

      this.focus = MacroField.NONE;
      this.rebinding = null;
      return false;
   }

   public boolean mouseDragged(double mx, double my) {
      if (this.dragIndex < 0) {
         return false;
      }

      this.dragMouseY = (float)my;
      return true;
   }

   public boolean mouseReleased(double mx, double my) {
      if (this.dragIndex < 0) {
         return false;
      }

      List<Macro> items = this.list();
      Math.min(items.size(), 8);
      float cy = this.dragMouseY - this.dragGrabOffset + 10.5F;
      int first = Math.max(0, Math.min(this.scrollRow, Math.max(0, items.size() - 8)));
      int cell = (int)Math.floor((cy - this.listTop) / 21.0F);
      int target = Mth.clamp(first + cell, 0, Math.max(0, items.size() - 1));
      if (target != this.dragIndex) {
         Templar.getInstance().getMacroManager().moveMacro(this.dragIndex, target);
         this.save();
      }

      this.dragIndex = -1;
      return true;
   }

   public boolean mouseScrolled(double delta) {
      int sz = this.list().size();
      if (sz > 8) {
         this.scrollRow = this.scrollRow - (int)Math.signum(delta);
         this.clampScroll(sz);
         return true;
      } else {
         return false;
      }
   }

   public boolean keyPressed(int key) {
      if (this.rebinding != null) {
         if (key == 256) {
            this.rebinding = null;
         } else {
            this.rebinding.setKey(key == 261 ? -1 : key);
            this.rebinding = null;
            this.save();
         }

         return true;
      } else if (this.focus == MacroField.KEY) {
         if (key == 256) {
            this.focus = MacroField.NONE;
            return true;
         } else {
            this.keyInput = key == 261 ? -1 : key;
            this.focus = MacroField.NONE;
            return true;
         }
      } else {
         StringBuilder target = this.focus == MacroField.NAME ? this.nameInput : (this.focus == MacroField.MESSAGE ? this.messageInput : null);
         if (target != null) {
            switch (key) {
               case 256:
                  this.focus = MacroField.NONE;
                  return true;
               case 257:
               case 335:
                  this.submit();
                  return true;
               case 258:
                  this.focus = this.focus == MacroField.NAME ? MacroField.MESSAGE : MacroField.KEY;
                  return true;
               case 259:
                  if (target.length() > 0) {
                     target.setLength(target.length() - 1);
                  }

                  return true;
               default:
                  return true;
            }
         } else {
            return false;
         }
      }
   }

   public boolean charTyped(char c) {
      if (this.focus == MacroField.NONE && this.rebinding == null) {
         return false;
      }

      if (this.focus != MacroField.KEY && this.rebinding == null) {
         StringBuilder target = this.focus == MacroField.NAME ? this.nameInput : (this.focus == MacroField.MESSAGE ? this.messageInput : null);
         if (target == null || Character.isISOControl(c)) {
            return false;
         }

         if (this.focus == MacroField.NAME && Character.isWhitespace(c)) {
            return false;
         }

         if (target.length() < (this.focus == MacroField.NAME ? 24 : 180)) {
            target.append(c);
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean isCapturingInput() {
      return this.focus != MacroField.NONE || this.rebinding != null;
   }

   public static float keyX(float panelX, float panelW) {
      float addW2 = 50.0F;
      return panelX + panelW - 8.0F - addW2 - 6.0F - 52.0F;
   }

   public void submit() {
      String name = this.nameInput.toString().trim();
      String msg = this.messageInput.toString().trim();
      if (name.isEmpty()) {
         this.notice(ClientText.label("Введи имя"));
         this.focus = MacroField.NAME;
      } else if (msg.isEmpty()) {
         this.notice(ClientText.label("Введи сообщение"));
         this.focus = MacroField.MESSAGE;
      } else if (this.keyInput == -1) {
         this.notice(ClientText.label("Назначь клавишу"));
         this.focus = MacroField.KEY;
      } else if (Templar.getInstance().getMacroManager().getMacro(name).isPresent()) {
         this.notice(ClientText.label("Уже есть"));
         this.focus = MacroField.NAME;
      } else {
         Templar.getInstance().getMacroManager().addMacro(name, msg, this.keyInput);
         this.save();
         this.notice(ClientText.label("Добавлен: ") + name);
         this.nameInput.setLength(0);
         this.messageInput.setLength(0);
         this.keyInput = -1;
         this.focus = MacroField.NONE;
         this.clampScroll(this.list().size());
      }
   }

   public void notice(String text) {
      this.flash = text;
      this.flashUntil = System.currentTimeMillis() + 2200L;
   }

   public void save() {
      Templar.getInstance().getConfigManager().save("autocfg");
   }

   public void clampScroll(int sz) {
      this.scrollRow = Math.max(0, Math.min(Math.max(0, sz - 8), this.scrollRow));
   }

   public List<Macro> list() {
      return Templar.getInstance().getMacroManager().snapshot();
   }

   public float dt() {
      long now = System.currentTimeMillis();
      float dt = this.lastFrame == 0L ? 0.016F : Math.min((float)(now - this.lastFrame) / 1000.0F, 0.05F);
      this.lastFrame = now;
      return dt;
   }

   public static boolean hit(double mx, double my, float x, float y, float w, float h) {
      return mx >= x && mx <= x + w && my >= y && my <= y + h;
   }

   public void drawField(Rects rects, Texts texts, Font font, float x, float w, boolean focused, String value, String placeholder, long now) {
      rects.rectSizedColor(x, this.fieldsY, w, 22.0F, 6.0F, focused ? AccentUtil.accent(255.0) : AccentUtil.surfaceLine(255.0));
      rects.rectSizedColor(x + 1.0F, this.fieldsY + 1.0F, w - 2.0F, 20.0F, 5.0F, AccentUtil.surface(255.0));
      boolean ph = value.isEmpty();
      String caret = focused && now / 500L % 2L == 0L ? "|" : "";
      String shown = ph ? fit(font, placeholder, w - 12.0F) : fitFromEnd(font, value, w - 12.0F - font.getTextWidth(caret)) + caret;
      texts.text(
         new PickerTitle(shown, x + 6.0F, this.fieldsY + 11.0F - font.getTextHeight() / 2.0F)
            .withFont(font)
            .withColor(ph ? AccentUtil.textMuted(255.0) : AccentUtil.textPrimary(255.0))
      );
   }

   public void drawScrollBtn(Rects rects, Texts texts, Font icons, float x, float y, String glyph, boolean enabled, float hover) {
      float alpha = enabled ? 1.0F : 0.35F;
      rects.rectSizedColor(
         x,
         y,
         this.scrollBtnW,
         14.0F,
         4.0F,
         Color.interpolateColors(AccentUtil.surface((int)(190.0F * alpha)), AccentUtil.surfaceHover((int)(235.0F * alpha)), hover)
      );
      texts.text(
         new PickerTitle(glyph, x + (this.scrollBtnW - icons.getTextWidth(glyph)) / 2.0F, y + (14.0F - icons.getTextHeight()) / 2.0F)
            .withFont(icons)
            .withColor(enabled ? Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.accentText(255.0), hover) : AccentUtil.textMuted(255.0))
      );
   }

   public static String fit(Font font, String v, float maxW) {
      if (v != null && !v.isEmpty() && !(font.getTextWidth(v) <= maxW)) {
         String r = v;

         while (r.length() > 1 && font.getTextWidth(r + "..") > maxW) {
            r = r.substring(0, r.length() - 1);
         }

         return r + "..";
      } else {
         return v == null ? "" : v;
      }
   }

   public static String fitFromEnd(Font font, String v, float maxW) {
      if (v != null && !v.isEmpty() && !(font.getTextWidth(v) <= maxW)) {
         int start = 0;

         while (start < v.length() && font.getTextWidth(v.substring(start)) > maxW) {
            start++;
         }

         return v.substring(Math.min(start, v.length()));
      } else {
         return v == null ? "" : v;
      }
   }
}
