package tech.templar.ui;
import tech.templar.render.core.Color;
import tech.templar.render.Font;
import tech.templar.util.text.FormattedText;

import lombok.Generated;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

public class PickerTitle {
   public FormattedText text;
   public float x;
   public float y;
   public Color color = Color.ofRGBA(-1);
   public boolean shadow = false;
   public Font font;
   public Matrix4f transform;
   public float rightFadeStart = Float.NaN;
   public float rightFadeEnd = Float.NaN;
   public Color gradientEndColor;
   public float gradientStartX;
   public float gradientEndX;

   public PickerTitle(String s, float x, float y) {
      this(new FormattedText(s), x, y);
   }

   public PickerTitle(Component component, float x, float y) {
      this(new FormattedText(component), x, y);
   }

   public PickerTitle(FormattedText text, float x, float y) {
      this.text = text;
      this.x = x;
      this.y = y;
   }

   public PickerTitle withText(String s) {
      return this.withText(new FormattedText(s));
   }

   public PickerTitle withText(Component component) {
      return this.withText(new FormattedText(component));
   }

   public PickerTitle withText(FormattedText text) {
      this.text = text;
      return this;
   }

   public PickerTitle withX(float x) {
      this.x = x;
      return this;
   }

   public PickerTitle withY(float y) {
      this.y = y;
      return this;
   }

   public PickerTitle withColor(Color color) {
      this.color = color;
      return this;
   }

   public PickerTitle withShadow(boolean shadow) {
      this.shadow = shadow;
      return this;
   }

   public PickerTitle withFont(Font font) {
      this.font = font;
      return this;
   }

   public PickerTitle withTransform(Matrix4f transform) {
      this.transform = transform;
      return this;
   }

   public PickerTitle withRightFade(float startX, float endX) {
      this.rightFadeStart = Math.min(startX, endX);
      this.rightFadeEnd = Math.max(startX, endX);
      if (this.rightFadeEnd - this.rightFadeStart < 0.001F) {
         this.rightFadeEnd = this.rightFadeStart + 0.001F;
      }

      return this;
   }

   public boolean hasRightFade() {
      return Float.isFinite(this.rightFadeStart) && Float.isFinite(this.rightFadeEnd);
   }

   public PickerTitle withHorizontalGradient(float startX, float endX, Color endColor) {
      this.gradientStartX = startX;
      this.gradientEndX = Math.max(startX + 0.001F, endX);
      this.gradientEndColor = endColor;
      return this;
   }

   public boolean hasHorizontalGradient() {
      return this.gradientEndColor != null;
   }

   public PickerTitle centered() {
      this.x = this.x - this.font.getTextWidth(this.text) / 2.0F;
      return this;
   }

   @Generated
   public FormattedText getText() {
      return this.text;
   }

   @Generated
   public float getX() {
      return this.x;
   }

   @Generated
   public float getY() {
      return this.y;
   }

   @Generated
   public Color getColor() {
      return this.color;
   }

   @Generated
   public boolean isShadow() {
      return this.shadow;
   }

   @Generated
   public Font getFont() {
      return this.font;
   }

   @Generated
   public Matrix4f getTransform() {
      return this.transform;
   }

   @Generated
   public float getRightFadeStart() {
      return this.rightFadeStart;
   }

   @Generated
   public float getRightFadeEnd() {
      return this.rightFadeEnd;
   }

   @Generated
   public Color getGradientEndColor() {
      return this.gradientEndColor;
   }

   @Generated
   public float getGradientStartX() {
      return this.gradientStartX;
   }

   @Generated
   public float getGradientEndX() {
      return this.gradientEndX;
   }
}
