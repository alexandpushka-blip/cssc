package tech.templar.util.ui;
import tech.templar.base.setting.Setting;

import java.util.function.BooleanSupplier;
import lombok.Generated;

public class Message extends Setting<String> {
   public int maxLength = 256;
   public String placeholder = "Введите текст...";

   public Message(String name) {
      super(name);
      this.setValue("");
   }

   public Message defaultValue(String value) {
      this.setValue(this.limit(value));
      return this;
   }

   public Message maxLength(int maxLength) {
      this.maxLength = Math.max(1, maxLength);
      this.setValue(this.limit(this.getValue()));
      return this;
   }

   public Message placeholder(String placeholder) {
      this.placeholder = placeholder == null ? "" : placeholder;
      return this;
   }

   public void append(String text) {
      if (text != null && !text.isEmpty()) {
         StringBuilder result = new StringBuilder(this.getValue() == null ? "" : this.getValue());
         int offset = 0;

         while (offset < text.length() && result.length() < this.maxLength) {
            int codePoint = text.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (!Character.isISOControl(codePoint)) {
               result.appendCodePoint(codePoint);
            }
         }

         this.setValue(this.limit(result.toString()));
      }
   }

   public void backspace() {
      String value = this.getValue();
      if (value != null && !value.isEmpty()) {
         int end = value.offsetByCodePoints(value.length(), -1);
         this.setValue(value.substring(0, end));
      }
   }

   public void clear() {
      this.setValue("");
   }

   public String limit(String value) {
      if (value == null) {
         return "";
      } else {
         return value.length() <= this.maxLength ? value : value.substring(0, this.maxLength);
      }
   }

   public Message exclusion() {
      super.exclusion();
      return this;
   }

   public Message setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public Message copy() {
      return new Message(this.getName()).maxLength(this.maxLength).placeholder(this.placeholder).defaultValue(this.getValue());
   }

   @Generated
   public int getMaxLength() {
      return this.maxLength;
   }

   @Generated
   public String getPlaceholder() {
      return this.placeholder;
   }
}
