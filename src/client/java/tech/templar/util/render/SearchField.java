package tech.templar.util.render;
import tech.templar.util.math.Easing;
import tech.templar.util.text.Letter;
import tech.templar.util.text.Texts;
import tech.templar.render.BlurAware;
import tech.templar.render.Font;
import tech.templar.ui.ClickGui;
import tech.templar.ui.PickerTitle;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;

public final class SearchField implements BlurAware {
   public final List<Letter> letters = new ArrayList<>();
   public final StringBuilder textBuffer = new StringBuilder();
   public final int maxLength;
   public final boolean nickChars;
   public final boolean lowercase;
   public final boolean numeric;
   public boolean focused;
   public int caret;
   public int selectionAnchor = -1;
   public final Animation placeholderAnimation = new Animation(180L, Easing.EASE_OUT_QUART);
   public long lastInputAt;

   public SearchField(int maxLength, boolean nickChars, boolean lowercase) {
      this(maxLength, nickChars, lowercase, false);
   }

   public SearchField(int maxLength, boolean nickChars, boolean lowercase, boolean numeric) {
      this.maxLength = maxLength;
      this.nickChars = nickChars;
      this.lowercase = lowercase;
      this.numeric = numeric;
      this.placeholderAnimation.setValue(1.0);
   }

   public void reset() {
      this.letters.clear();
      this.caret = 0;
      this.selectionAnchor = -1;
      this.focused = false;
      this.placeholderAnimation.setValue(1.0);
   }

   public void focus() {
      this.focused = true;
      this.caret = this.aliveCount();
      this.selectionAnchor = -1;
      this.lastInputAt = System.currentTimeMillis();
   }

   public void unfocus() {
      this.focused = false;
      this.selectionAnchor = -1;
   }

   public String text() {
      this.textBuffer.setLength(0);

      for (Letter letter : this.letters) {
         if (!letter.removing) {
            this.textBuffer.append(letter.character);
         }
      }

      return this.textBuffer.toString();
   }

   public void setText(String value) {
      this.reset();
      this.typeText(value == null ? "" : value);

      for (Letter letter : this.letters) {
         letter.animation.setValue(1.0);
      }

      this.caret = this.aliveCount();
   }

   public int aliveCount() {
      int count = 0;

      for (Letter letter : this.letters) {
         if (!letter.removing) {
            count++;
         }
      }

      return count;
   }

   public int physicalIndex(int logical) {
      int alive = 0;

      for (int i = 0; i < this.letters.size(); i++) {
         if (!this.letters.get(i).removing) {
            if (alive == logical) {
               return i;
            }

            alive++;
         }
      }

      return this.letters.size();
   }

   public boolean typeText(String value) {
      boolean changed = false;

      for (int i = 0; i < value.length(); i++) {
         changed |= this.type(value.charAt(i));
      }

      return changed;
   }

   public boolean type(char chr) {
      if (this.numeric && !Character.isDigit(chr) && chr != '.' && chr != '-') {
         return false;
      }

      if (this.nickChars && !Character.isLetterOrDigit(chr) && chr != '_' && chr != '.') {
         return false;
      }

      if (!this.nickChars && Character.isISOControl(chr)) {
         return false;
      }

      if (this.lowercase) {
         chr = Character.toLowerCase(chr);
      }

      if (this.selectionAnchor != -1) {
         this.deleteSelection();
      }

      if (this.aliveCount() >= this.maxLength) {
         return false;
      }

      this.letters.add(this.physicalIndex(this.caret), new Letter(String.valueOf(chr)));
      this.caret++;
      this.lastInputAt = System.currentTimeMillis();
      return true;
   }

   public boolean keyPressed(int key) {
      boolean ctrl = this.isDown(341) || this.isDown(345);
      boolean shift = this.isDown(340) || this.isDown(344);
      this.lastInputAt = System.currentTimeMillis();
      if (ctrl && key == 65) {
         this.selectionAnchor = 0;
         this.caret = this.aliveCount();
         return false;
      }

      if (ctrl && key == 67) {
         mc.keyboardHandler.setClipboard(this.selectedText());
         return false;
      }

      if (ctrl && key == 88) {
         mc.keyboardHandler.setClipboard(this.selectedText());
         if (this.selectionAnchor != -1) {
            this.deleteSelection();
            return true;
         } else {
            return false;
         }
      } else if (ctrl && key == 86) {
         boolean changed = this.selectionAnchor != -1;
         if (this.selectionAnchor != -1) {
            this.deleteSelection();
         }

         String clipboard = mc.keyboardHandler.getClipboard();

         for (int i = 0; i < clipboard.length(); i++) {
            changed |= this.type(clipboard.charAt(i));
         }

         return changed;
      } else {
         switch (key) {
            case 259:
               if (this.selectionAnchor != -1) {
                  this.deleteSelection();
                  return true;
               }

               if (this.caret > 0) {
                  this.letters.get(this.physicalIndex(this.caret - 1)).removing = true;
                  this.caret--;
                  return true;
               }
            case 260:
            case 264:
            case 265:
            case 266:
            case 267:
            default:
               break;
            case 261:
               if (this.selectionAnchor != -1) {
                  this.deleteSelection();
                  return true;
               }

               if (this.caret < this.aliveCount()) {
                  this.letters.get(this.physicalIndex(this.caret)).removing = true;
                  return true;
               }
               break;
            case 262:
               this.moveCaret(1, shift);
               break;
            case 263:
               this.moveCaret(-1, shift);
               break;
            case 268:
               this.jumpCaret(0, shift);
               break;
            case 269:
               this.jumpCaret(this.aliveCount(), shift);
         }

         return false;
      }
   }

   public void moveCaret(int direction, boolean shift) {
      if (shift) {
         if (this.selectionAnchor == -1) {
            this.selectionAnchor = this.caret;
         }

         this.caret = Mth.clamp(this.caret + direction, 0, this.aliveCount());
         if (this.selectionAnchor == this.caret) {
            this.selectionAnchor = -1;
         }
      } else if (this.selectionAnchor != -1) {
         this.caret = direction < 0 ? Math.min(this.selectionAnchor, this.caret) : Math.max(this.selectionAnchor, this.caret);
         this.selectionAnchor = -1;
      } else {
         this.caret = Mth.clamp(this.caret + direction, 0, this.aliveCount());
      }
   }

   public void jumpCaret(int position, boolean shift) {
      if (shift) {
         if (this.selectionAnchor == -1) {
            this.selectionAnchor = this.caret;
         }
      } else {
         this.selectionAnchor = -1;
      }

      this.caret = Mth.clamp(position, 0, this.aliveCount());
      if (this.selectionAnchor == this.caret) {
         this.selectionAnchor = -1;
      }
   }

   public String selectedText() {
      if (this.selectionAnchor == -1) {
         return this.text();
      }

      int from = Math.min(this.selectionAnchor, this.caret);
      int to = Math.max(this.selectionAnchor, this.caret);
      String value = this.text();
      return value.substring(Mth.clamp(from, 0, value.length()), Mth.clamp(to, 0, value.length()));
   }

   public void deleteSelection() {
      if (this.selectionAnchor != -1) {
         int from = Math.min(this.selectionAnchor, this.caret);
         int to = Math.max(this.selectionAnchor, this.caret);
         int alive = 0;

         for (Letter letter : this.letters) {
            if (!letter.removing) {
               if (alive >= from && alive < to) {
                  letter.removing = true;
               }

               alive++;
            }
         }

         this.caret = from;
         this.selectionAnchor = -1;
      }
   }

   public void clearAnimated() {
      for (Letter letter : this.letters) {
         letter.removing = true;
      }

      this.caret = 0;
      this.selectionAnchor = -1;
   }

   public void complete(String full) {
      this.selectionAnchor = -1;
      this.caret = this.aliveCount();
      String current = this.text();
      if (full.length() > current.length()) {
         for (int i = current.length(); i < full.length(); i++) {
            this.type(full.charAt(i));
         }
      }
   }

   public boolean isDown(int key) {
      return InputConstants.isKeyDown(mc.getWindow(), key);
   }

   public float render(
      Rects rects,
      Texts text,
      Font font,
      float textX,
      float fieldY,
      float fieldHeight,
      String placeholder,
      float alpha,
      long now,
      float fadeStartX,
      float fadeEndX
   ) {
      float fontHeight = font.getTextHeight();
      float baseY = fieldY + fieldHeight / 2.0F - fontHeight / 2.0F;
      boolean placeholderVisible = !this.focused && this.aliveCount() == 0 && this.letters.isEmpty();
      this.placeholderAnimation.animate(placeholderVisible);
      this.placeholderAnimation.update();
      float placeholderAnim = (float)this.placeholderAnimation.getValue();
      if (placeholderAnim > 0.02F && !placeholder.isEmpty()) {
         text.text(
            new PickerTitle(placeholder, textX, baseY)
               .withFont(font)
               .withColor(ClickGui.withAlpha(AccentUtil.textMuted(255.0), alpha * placeholderAnim))
               .withRightFade(fadeStartX, fadeEndX)
         );
      }

      int from = this.selectionAnchor == -1 ? -1 : Math.min(this.selectionAnchor, this.caret);
      int to = this.selectionAnchor == -1 ? -1 : Math.max(this.selectionAnchor, this.caret);
      float advance = 0.0F;
      float caretX = textX;
      float selectionStart = -1.0F;
      float selectionEnd = -1.0F;
      int alive = 0;

      for (int i = 0; i < this.letters.size(); i++) {
         Letter letter = this.letters.get(i);
         letter.animation.animate(!letter.removing);
         letter.animation.update();
         float letterAnim = (float)letter.animation.getValue();
         float letterWidth = letter.width(font);
         if (!letter.removing) {
            if (alive == from) {
               selectionStart = textX + advance;
            }

            if (alive == this.caret) {
               caretX = textX + advance;
            }
         }

         if (letterAnim > 0.02F) {
            text.text(
               new PickerTitle(letter.character, textX + advance, baseY + 4.0F - letterAnim * 4.0F)
                  .withFont(font)
                  .withColor(ClickGui.withAlpha(AccentUtil.textPrimary(255.0), alpha * letterAnim))
                  .withRightFade(fadeStartX, fadeEndX)
            );
         }

         advance += letterWidth * letterAnim;
         if (!letter.removing) {
            if (++alive == to) {
               selectionEnd = textX + advance;
            }

            if (alive == this.caret) {
               caretX = textX + advance;
            }
         }
      }

      if (this.caret >= alive) {
         caretX = textX + advance;
      }

      if (from == 0 && selectionStart < 0.0F) {
         selectionStart = textX;
      }

      for (int i = this.letters.size() - 1; i >= 0; i--) {
         Letter letter = this.letters.get(i);
         if (letter.removing && letter.animation.getValue() <= 0.02F) {
            this.letters.remove(i);
         }
      }

      if (this.focused && this.selectionAnchor != -1 && selectionStart >= 0.0F && selectionEnd > selectionStart) {
         rects.rectSizedColor(
            selectionStart - 1.0F, baseY, selectionEnd - selectionStart + 2.0F, fontHeight, 0.0F, ClickGui.withAlpha(AccentUtil.accent(255.0), alpha * 0.35F)
         );
      }

      boolean caretVisible = this.focused && (now - this.lastInputAt < 600L || now / 500L % 2L == 0L);
      if (caretVisible) {
         text.text(
            new PickerTitle("|", caretX - font.getTextWidth("|") / 2.0F, baseY - 1.0F)
               .withFont(font)
               .withColor(ClickGui.withAlpha(AccentUtil.accent(255.0), alpha))
         );
      }

      return advance;
   }
}
