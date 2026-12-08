package tech.templar.ui;
import tech.templar.base.module.Category;
import tech.templar.render.core.Color;
import tech.templar.render.BlurAware;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.math.PositionDelta;
import tech.templar.util.render.Rects;
import tech.templar.util.ui.SharedState;

import net.minecraft.util.Mth;

public final class ComponentScrollController implements BlurAware {
   public final ClickGui gui;

   public ComponentScrollController(ClickGui gui) {
      this.gui = gui;
   }

   public void renderScrollBar(float screenWidth, float screenHeight) {
      float width = 742.0F;
      float height = 445.0F;
      float panelX = screenWidth / 2.0F - width / 2.0F + 20.0F;
      float panelY = screenHeight / 2.0F - height / 2.0F;
      float maxScroll = this.gui.maxScrollDistance(panelY, height);
      this.gui.scrollListY = panelY + 51.0F;
      this.gui.scrollListHeight = height - 61.0F;
      this.gui.scrollTrackX = panelX + width - 30.0F;
      if (maxScroll <= 0.0F) {
         this.gui.scrollThumbHeight = 0.0F;
         this.gui.scrollThumbY = this.gui.scrollListY;
         this.gui.scrollHover = ClickGui.smooth(this.gui.scrollHover, 0.0F);
      } else {
         float visible = this.gui.scrollListHeight / (this.gui.scrollListHeight + maxScroll);
         this.gui.scrollThumbHeight = Math.max(24.0F, this.gui.scrollListHeight * visible);
         float progress = Mth.clamp((float)(-this.gui.scroll.getValue() / maxScroll), 0.0F, 1.0F);
         this.gui.scrollThumbY = this.gui.scrollListY + (this.gui.scrollListHeight - this.gui.scrollThumbHeight) * progress;
         boolean hovered = this.gui.scrollDragging
            || PositionDelta.isHovered(
               mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), this.gui.scrollTrackX - 5.0F, this.gui.scrollListY, 13.0F, this.gui.scrollListHeight
            );
         this.gui.scrollHover = ClickGui.smooth(this.gui.scrollHover, hovered ? 1.0F : 0.0F);
         Color trackColor = AccentUtil.bgDeep(255.0);
         Color thumbColor = Color.interpolateColors(
            AccentUtil.accentSurface(255.0), Color.interpolateColors(AccentUtil.accentSurface(255.0), AccentUtil.accent(255.0), 0.65F), this.gui.scrollHover
         );
         new Rects()
            .rectSizedColor(this.gui.scrollTrackX, this.gui.scrollListY, 3.0F, this.gui.scrollListHeight, 1.5F, trackColor)
            .rectSizedColor(this.gui.scrollTrackX, this.gui.scrollThumbY, 3.0F, this.gui.scrollThumbHeight, 1.5F, thumbColor)
            .build()
            .tryDraw()
            .close();
      }
   }

   public boolean startScrollDrag(double mouseX, double mouseY) {
      if (this.gui.maxScrollDistance() <= 0.0F) {
         return false;
      }

      if (!PositionDelta.isHovered(mouseX, mouseY, this.gui.scrollTrackX - 5.0F, this.gui.scrollListY, 13.0F, this.gui.scrollListHeight)) {
         return false;
      }

      if (PositionDelta.isHovered(mouseX, mouseY, this.gui.scrollTrackX - 5.0F, this.gui.scrollThumbY, 13.0F, this.gui.scrollThumbHeight)) {
         this.gui.scrollDragOffset = (float)mouseY - this.gui.scrollThumbY;
      } else {
         this.gui.scrollDragOffset = this.gui.scrollThumbHeight / 2.0F;
         this.gui.updateScrollFromMouse(mouseY);
      }

      this.gui.scrollDragging = true;
      return true;
   }

   public void updateScrollFromMouse(double mouseY) {
      float maxScroll = this.gui.maxScrollDistance();
      if (maxScroll <= 0.0F) {
         this.gui.setActiveScroll(0.0F);
         this.gui.scroll.setValue(0.0);
      } else {
         float travel = Math.max(1.0F, this.gui.scrollListHeight - this.gui.scrollThumbHeight);
         float progress = Mth.clamp(((float)mouseY - this.gui.scrollListY - this.gui.scrollDragOffset) / travel, 0.0F, 1.0F);
         float targetScroll = -progress * maxScroll;
         this.gui.setActiveScroll(targetScroll);
         this.gui.scroll.setValue(targetScroll);
      }
   }

   public float maxScrollDistance() {
      float height = 445.0F;
      float panelY = this.gui.guiScreenHeight() / 2.0F - height / 2.0F;
      return this.gui.maxScrollDistance(panelY, height);
   }

   public float maxScrollDistance(float panelY, float height) {
      return this.gui.columns == null
         ? 0.0F
         : Math.max(0.0F, Math.max(this.gui.columns.x, this.gui.columns.y) - (panelY + height - this.gui.scrollBottomInset()));
   }

   public float scrollBottomInset() {
      return this.gui.currCategory != Category.Macros && this.gui.currCategory != Category.Accounts ? 25.0F : 10.0F;
   }

   public float activeScroll() {
      return this.gui.currCategory == Category.Macros
         ? this.gui.macrosScroll
         : (this.gui.currCategory == Category.Accounts ? this.gui.accountsScroll : SharedState.guiScroll);
   }

   public void setActiveScroll(float value) {
      if (this.gui.currCategory == Category.Macros) {
         this.gui.macrosScroll = value;
      } else if (this.gui.currCategory == Category.Accounts) {
         this.gui.accountsScroll = value;
      } else {
         SharedState.guiScroll = value;
      }
   }
}
