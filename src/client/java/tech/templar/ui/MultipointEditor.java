package tech.templar.ui;

import net.minecraft.world.phys.Vec3;
import tech.templar.base.setting.Multipoints;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.AccentUtil;

/** Two orthogonal views allow editing all three coordinates without entering a world. */
public final class MultipointEditor {
   public static final float HEIGHT = 204.0F;
   private final Multipoints points;
   private int selected = -1;
   private int draggingView = -1;
   private float x, y, width, scale;

   public MultipointEditor(Multipoints points) {
      this.points = points;
   }

   public void draw(float x, float y, float width, float scale) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.scale = scale;
      this.selected = Math.min(this.selected, this.points.getValue().size() - 1);
      Font font = FontRegistry.sfmedium(Math.max(8, Math.round(9.0F * scale)));
      this.text(font, "Точки: " + this.points.getValue().size(), 0, 4);
      for (int view = 0; view < 2; view++) {
         float left = this.viewLeft(view);
         float viewWidth = (width - 6 * scale) * 0.5F;
         UiTextBatch.rect(left, y + 19 * scale, viewWidth, 131 * scale, 5 * scale, AccentUtil.surface(230));
         String label = view == 0 ? "Спереди" : "Сбоку";
         UiTextBatch.text(font, label, left + (viewWidth - UiTextBatch.textWidth(font, label)) * 0.5F,
            UiTextBatch.centerY(font, y + 21 * scale, 15 * scale), AccentUtil.textMuted(255));
         float bodyX = this.bodyLeft(view), bodyY = y + 39 * scale;
         float bodyW = 34 * scale, bodyH = 103 * scale;
         UiTextBatch.stroke(bodyX, bodyY, bodyW, bodyH, 2 * scale, scale, AccentUtil.surfaceLine(210));
         this.bodyPart(bodyX, bodyY, bodyW, bodyH, view == 0 ? 0.25F : 0.17F, 0, view == 0 ? 0.5F : 0.66F, 0.24F);
         this.bodyPart(bodyX, bodyY, bodyW, bodyH, 0.25F, 0.25F, 0.5F, 0.38F);
         if (view == 0) {
            this.bodyPart(bodyX, bodyY, bodyW, bodyH, 0.02F, 0.25F, 0.2F, 0.38F);
            this.bodyPart(bodyX, bodyY, bodyW, bodyH, 0.78F, 0.25F, 0.2F, 0.38F);
            this.bodyPart(bodyX, bodyY, bodyW, bodyH, 0.25F, 0.65F, 0.23F, 0.35F);
            this.bodyPart(bodyX, bodyY, bodyW, bodyH, 0.52F, 0.65F, 0.23F, 0.35F);
         } else {
            this.bodyPart(bodyX, bodyY, bodyW, bodyH, 0.25F, 0.65F, 0.5F, 0.35F);
         }
         for (int i = 0; i < this.points.getValue().size(); i++) {
            Vec3 point = this.points.getValue().get(i);
            float px = bodyX + (float)(view == 0 ? point.x : point.z) * bodyW;
            float py = bodyY + (1.0F - (float)point.y) * bodyH;
            float radius = (i == this.selected ? 4.0F : 3.0F) * scale;
            UiTextBatch.rect(px - radius - scale, py - radius - scale, 2 * (radius + scale),
               2 * (radius + scale), radius + scale, AccentUtil.bgDeep(255));
            UiTextBatch.rect(px - radius, py - radius, 2 * radius, 2 * radius, radius,
               i == this.selected ? AccentUtil.textPrimary(255) : AccentUtil.accent(255));
         }
      }
      this.text(font, "ЛКМ: точка / перенос", 0, 157);
      this.text(font, "ПКМ по точке: удалить", 0, 170);
      float half = (width - 6 * scale) * 0.5F;
      this.button(font, "Сбросить", x, y + 184 * scale, half);
      this.button(font, "Очистить", x + half + 6 * scale, y + 184 * scale, half);
   }

   private void bodyPart(float x, float y, float w, float h, float u, float v, float sw, float sh) {
      UiTextBatch.rect(x + w * u, y + h * v, w * sw, h * sh, this.scale, AccentUtil.accentSurface(230));
   }

   private void text(Font font, String text, float x, float y) {
      UiTextBatch.text(font, text, this.x + x * this.scale,
         UiTextBatch.centerY(font, this.y + (y - 3) * this.scale, 13 * this.scale), AccentUtil.textSecondary(255));
   }

   private void button(Font font, String text, float x, float y, float w) {
      UiTextBatch.rect(x, y, w, 17 * this.scale, 4 * this.scale, AccentUtil.surfaceHover(255));
      UiTextBatch.text(font, text, x + (w - UiTextBatch.textWidth(font, text)) * 0.5F,
         UiTextBatch.centerY(font, y, 17 * this.scale), AccentUtil.textPrimary(255));
   }

   private float viewLeft(int view) {
      return this.x + view * (this.width + 6 * this.scale) * 0.5F;
   }

   private float bodyLeft(int view) {
      return this.viewLeft(view) + ((this.width - 6 * this.scale) * 0.5F - 34 * this.scale) * 0.5F;
   }

   public void click(double mx, double my, int button) {
      this.draggingView = -1;
      if (my >= this.y + 184 * this.scale && my <= this.y + 201 * this.scale && button == 0) {
         if (mx < this.x + this.width * 0.5F) this.points.reset();
         else this.points.setValue(java.util.List.of());
         this.selected = -1;
         return;
      }
      for (int view = 0; view < 2; view++) {
         float bx = this.bodyLeft(view), by = this.y + 39 * this.scale;
         int hit = -1;
         double best = 8 * this.scale;
         for (int i = 0; i < this.points.getValue().size(); i++) {
            Vec3 point = this.points.getValue().get(i);
            double px = bx + (view == 0 ? point.x : point.z) * 34 * this.scale;
            double py = by + (1 - point.y) * 103 * this.scale;
            double distance = Math.hypot(mx - px, my - py);
            if (distance < best) { best = distance; hit = i; }
         }
         if (hit >= 0) {
            if (button == 1) {
               this.points.remove(hit);
               this.selected = -1;
            } else if (button == 0) {
               this.selected = hit;
               this.draggingView = view;
            }
            return;
         }
         if (button == 0 && mx >= bx && mx <= bx + 34 * this.scale && my >= by && my <= by + 103 * this.scale) {
            if (view == 1 && this.selected >= 0 && this.selected < this.points.getValue().size()) {
               this.draggingView = view;
               this.drag(mx, my);
            } else {
               double horizontal = (mx - bx) / (34 * this.scale), height = 1 - (my - by) / (103 * this.scale);
               this.selected = this.points.add(new Vec3(view == 0 ? horizontal : 0.5, height, view == 1 ? horizontal : 0.5));
               if (this.selected >= 0) this.draggingView = view;
            }
            return;
         }
      }
   }

   public void drag(double mx, double my) {
      if (this.draggingView < 0 || this.selected < 0 || this.selected >= this.points.getValue().size()) return;
      Vec3 old = this.points.getValue().get(this.selected);
      double horizontal = (mx - this.bodyLeft(this.draggingView)) / (34 * this.scale);
      double height = 1 - (my - this.y - 39 * this.scale) / (103 * this.scale);
      this.points.move(this.selected, new Vec3(this.draggingView == 0 ? horizontal : old.x,
         height, this.draggingView == 1 ? horizontal : old.z));
   }

   public void release() {
      this.draggingView = -1;
   }
}
