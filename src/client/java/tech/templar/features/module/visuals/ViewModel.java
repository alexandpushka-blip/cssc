package tech.templar.features.module.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedList;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.phys.BlockHitResult;
import org.lwjgl.glfw.GLFW;
import tech.templar.Templar;
import tech.templar.util.render.ViewModelColors;
import tech.templar.util.render.AlphaAtUtil;
import tech.templar.base.module.Category;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.RenderOverlayPostEvent;
import tech.templar.render.core.Color;
import tech.templar.ui.ThemeManager;
import tech.templar.base.event.Event;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.ui.PickerTitle;
import tech.templar.util.render.Rects;
import tech.templar.base.setting.Size;
import tech.templar.util.text.Texts;
import tech.templar.base.setting.Value;

@ModuleInfo(name = "ViewModel", category = Category.Visuals)
public class ViewModel extends Module {
   public final Size mainX = new Size("Основная рука X").mmi(-3.0F, 3.0F, 0.05F).defaultValue(0.0F);
   public final Size mainY = new Size("Основная рука Y").mmi(-2.0F, 2.0F, 0.05F).defaultValue(0.0F);
   public final Size mainZ = new Size("Основная рука Z").mmi(-2.0F, 2.0F, 0.05F).defaultValue(0.0F);
   public final Size offX = new Size("Вторая рука X").mmi(-3.0F, 3.0F, 0.05F).defaultValue(0.0F);
   public final Size offY = new Size("Вторая рука Y").mmi(-2.0F, 2.0F, 0.05F).defaultValue(0.0F);
   public final Size offZ = new Size("Вторая рука Z").mmi(-2.0F, 2.0F, 0.05F).defaultValue(0.0F);
   public final Size mainScale = new Size("Масштаб основной руки").mmi(0.4F, 2.0F, 0.05F).defaultValue(1.0F);
   public final Size offScale = new Size("Масштаб второй руки").mmi(0.1F, 2.0F, 0.05F).defaultValue(1.0F);
   public HumanoidArm lastArm;
   public boolean grabbing;
   public InteractionHand grabHand;
   public InteractionHand hoverHand;
   public double grabMouseX;
   public double grabMouseY;
   public float grabValX;
   public float grabValY;
   public int hoverMissFrames;
   public boolean panelOpen;
   public float panelX;
   public float panelY;
   public float panelAnim;
   public int panelHoverIndex = -1;
   public float[] panelRowHover;
   public float panelScroll;
   public float panelScrollTarget;
   public float panelWidth = 118.0F;
   public float panelCloseHover;
   public static final float PANEL_MIN_WIDTH = 118.0F;
   public static final float PANEL_ROW_HEIGHT = 19.0F;
   public static final float PANEL_HEADER = 25.0F;
   public static final float PANEL_PAD = 6.0F;
   public static final int PANEL_VISIBLE_ROWS = 8;
   public static final float PANEL_CLOSE_SIZE = 16.0F;
   public boolean animInit;
   public long lastFrameMs;
   public float aMainX;
   public float aMainY;
   public float aMainZ;
   public float aOffX;
   public float aOffY;
   public float aOffZ;
   public float aMainS = 1.0F;
   public float aOffS = 1.0F;
   public float hoverMain;
   public float hoverOff;

   @Override
   public void onEvent(Event event) {
      if (event instanceof RenderOverlayPostEvent) {
         this.editorFrame();
      } else if (event instanceof TickEvent) {
         HumanoidArm arm = (HumanoidArm)mc.options.mainHand().get();
         if (this.lastArm == null) {
            this.lastArm = arm;
         } else if (arm != this.lastArm) {
            this.mainX.setValue(-this.mainX.getValue());
            this.offX.setValue(-this.offX.getValue());
            this.lastArm = arm;
         }
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.grabbing = false;
      this.hoverHand = null;
      this.animInit = false;
      this.lastFrameMs = 0L;
   }

   public static ViewModel self() {
      return Templar.getInstance().getModuleManager().find(ViewModel.class);
   }

   public static boolean editorMouseClicked(double guiX, double guiY, int button) {
      ViewModel s = self();
      if (s == null || mc.gui.screen() == null || mc.player == null) {
         return false;
      }

      if (button != 0) {
         return false;
      }

      if (s.panelOpen) {
         if (s.panelCloseHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos())) {
            s.closePanel();
            return true;
         } else {
            int row = s.panelRowAt(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
            if (row >= 0) {
               s.applyPanelMode(row);
               return true;
            } else if (!s.panelContains(mc.mouseHandler.xpos(), mc.mouseHandler.ypos())) {
               s.closePanel();
               return true;
            } else {
               return true;
            }
         }
      } else {
         if (!s.editorActive()) {
            return false;
         }

         InteractionHand hand = s.hoverHand;
         if (hand == null) {
            return false;
         }

         s.grabbing = true;
         s.grabHand = hand;
         s.grabMouseX = mc.mouseHandler.xpos();
         s.grabMouseY = mc.mouseHandler.ypos();
         s.grabValX = (hand == InteractionHand.MAIN_HAND ? s.mainX : s.offX).getValue();
         s.grabValY = (hand == InteractionHand.MAIN_HAND ? s.mainY : s.offY).getValue();
         return true;
      }
   }

   public static boolean editorScrolled(double guiX, double guiY, double deltaY) {
      ViewModel s = self();
      if (s == null || mc.player == null) {
         return false;
      }

      if (!s.editorActive()) {
         return false;
      }

      InteractionHand hand = s.grabbing ? s.grabHand : s.hoverHand;
      if (hand == null) {
         return false;
      }

      Size slider = hand == InteractionHand.MAIN_HAND ? s.mainScale : s.offScale;
      float value = Mth.clamp(slider.getValue() + (float)deltaY * 0.06F, 0.4F, 2.0F);
      slider.setValue(value);
      return true;
   }

   public boolean panelUsable() {
      return this.editorActive();
   }

   public static boolean editorEscape() {
      ViewModel s = self();
      if (s != null && s.editorActive() && s.panelOpen) {
         s.closePanel();
         return true;
      } else {
         return false;
      }
   }

   public boolean editorActive() {
      return this.isEnabled() && mc.gui.screen() instanceof ChatScreen && mc.player != null;
   }

   public static boolean editorWantsHands() {
      ViewModel s = self();
      return s != null && s.editorActive();
   }

   public static void editorBeforeHands() {
      ViewModel s = self();
      if (s != null) {
         s.updateGrabFromMouse();
      }
   }

   public static void handsCaptured() {
      ViewModel s = self();
      if (s != null && s.editorActive()) {
         double px = mc.mouseHandler.xpos();
         double py = mc.mouseHandler.ypos();
         float alpha = AlphaAtUtil.alphaAt(px, py);
         if (s.grabbing) {
            s.hoverHand = s.grabHand;
         } else if (alpha > 0.06F) {
            s.hoverHand = s.handNearestTo(px, py);
            s.hoverMissFrames = 0;
         } else if (s.hoverHand == null || s.hoverMissFrames++ >= 8) {
            s.hoverHand = null;
            s.hoverMissFrames = 0;
         }

         InteractionHand lit = s.grabbing ? s.grabHand : s.hoverHand;
         if (lit != null) {
            float strength = lit == InteractionHand.MAIN_HAND ? s.hoverMain : s.hoverOff;
            if (!(strength <= 0.02F)) {
               boolean rightMain = mc.options.mainHand().get() == HumanoidArm.RIGHT;
               boolean litRight = lit == InteractionHand.MAIN_HAND == rightMain;
               float minU = litRight ? 0.5F : 0.0F;
               float maxU = litRight ? 1.0F : 0.5F;
               int accent = ThemeManager.primary();
               boolean grabbedNow = s.grabbing;
               float r = grabbedNow ? (accent >> 16 & 0xFF) / 255.0F : 1.0F;
               float g = grabbedNow ? (accent >> 8 & 0xFF) / 255.0F : 1.0F;
               float b = grabbedNow ? (accent & 0xFF) / 255.0F : 1.0F;
               AlphaAtUtil.highlight(minU, maxU, r, g, b, (grabbedNow ? 1.6F : 1.1F) * strength, 0.1F * strength);
            }
         }
      }
   }

   public InteractionHand handNearestTo(double px, double py) {
      boolean rightMain = mc.options.mainHand().get() == HumanoidArm.RIGHT;
      double mainDistance = this.handAnchorDistanceSquared(InteractionHand.MAIN_HAND, px, py, rightMain);
      double offDistance = this.handAnchorDistanceSquared(InteractionHand.OFF_HAND, px, py, !rightMain);
      return mainDistance <= offDistance ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
   }

   public double handAnchorDistanceSquared(InteractionHand hand, double px, double py, boolean rightSide) {
      float x = hand == InteractionHand.MAIN_HAND ? this.aMainX : this.aOffX;
      float y = hand == InteractionHand.MAIN_HAND ? this.aMainY : this.aOffY;
      float z = 0.72F - (hand == InteractionHand.MAIN_HAND ? this.aMainZ : this.aOffZ);
      z = Mth.clamp(z, 0.25F, 2.5F);
      float focal = mc.getWindow().getScreenHeight() * 0.7141F;
      float anchorX = mc.getWindow().getScreenWidth() / 2.0F + focal * ((rightSide ? 0.56F : -0.56F) + x) / z;
      float anchorY = mc.getWindow().getScreenHeight() / 2.0F - focal * (-0.52F + y) / z;
      double dx = px - anchorX;
      double dy = py - anchorY;
      return dx * dx + dy * dy;
   }

   public boolean isMainHandSide(double px) {
      boolean right = px >= mc.getWindow().getScreenWidth() / 2.0;
      return right == (mc.options.mainHand().get() == HumanoidArm.RIGHT);
   }

   public SwingAnimations swing() {
      return Templar.getInstance().getModuleManager().find(SwingAnimations.class);
   }

   public int swingModeCount() {
      SwingAnimations sa = this.swing();
      return sa == null ? 0 : sa.mode.getValues().size();
   }

   public void openPanel() {
      SwingAnimations sa = this.swing();
      if (sa != null && !sa.mode.getValues().isEmpty()) {
         int rows = Math.min(sa.mode.getValues().size(), 8);
         float height = 25.0F + rows * 19.0F + 6.0F;
         Font font = FontRegistry.sfbold(12);
         float longest = 0.0F;

         for (Value value : sa.mode.getValues()) {
            longest = Math.max(longest, font.getTextWidth(value.getValue()));
         }

         boolean scrollable = sa.mode.getValues().size() > 8;
         float rowsNeed = longest + 22.0F + (scrollable ? 8.0F : 0.0F);
         Font headFont = FontRegistry.sfbold(13);
         Font headIcons = FontRegistry.icons(13);
         float headNeed = 9.0F + headIcons.getTextWidth("\uf889") + 5.0F + headFont.getTextWidth("Swing") + 8.0F + 16.0F + 6.0F;
         this.panelWidth = Math.max(118.0F, Math.max(rowsNeed, headNeed));
         float sw = mc.getWindow().getScreenWidth();
         float sh = mc.getWindow().getScreenHeight();
         this.panelX = Mth.clamp((float)mc.mouseHandler.xpos() + 14.0F, 6.0F, sw - this.panelWidth - 6.0F);
         this.panelY = Mth.clamp((float)mc.mouseHandler.ypos() - height / 2.0F, 6.0F, sh - height - 6.0F);
         this.panelRowHover = new float[sa.mode.getValues().size()];
         int selected = this.selectedSwingIndex();
         float max = Math.max(0.0F, sa.mode.getValues().size() * 19.0F - 152.0F);
         this.panelScrollTarget = Mth.clamp((selected - 4.0F) * 19.0F, 0.0F, max);
         this.panelScroll = this.panelScrollTarget;
         this.panelHoverIndex = -1;
         this.panelOpen = true;
         this.grabbing = false;
      }
   }

   public void closePanel() {
      this.panelOpen = false;
      this.panelHoverIndex = -1;
      this.panelCloseHover = 0.0F;
   }

   public int selectedSwingIndex() {
      SwingAnimations sa = this.swing();
      if (sa == null) {
         return 0;
      }

      LinkedList<Value> values = sa.mode.getValues();

      for (int i = 0; i < values.size(); i++) {
         if (values.get(i).getValue().equalsIgnoreCase(sa.mode.getValue())) {
            return i;
         }
      }

      return 0;
   }

   public void applyPanelMode(int index) {
      SwingAnimations sa = this.swing();
      if (sa != null) {
         LinkedList<Value> values = sa.mode.getValues();
         if (index >= 0 && index < values.size()) {
            sa.mode.setValue(values.get(index).getValue());
            if (!sa.isEnabled()) {
               sa.setEnabled(true);
            }

            this.closePanel();
         }
      }
   }

   public float panelHeight() {
      int rows = Math.min(this.swingModeCount(), 8);
      return 25.0F + rows * 19.0F + 6.0F;
   }

   public boolean panelContains(double px, double py) {
      float y = this.panelDrawY();
      return px >= this.panelX && px <= this.panelX + this.panelWidth && py >= y && py <= y + this.panelHeight();
   }

   public float panelDrawY() {
      float e = 1.0F - (1.0F - this.panelAnim) * (1.0F - this.panelAnim);
      return this.panelY + (1.0F - e) * 10.0F;
   }

   public float panelCloseX() {
      return this.panelX + this.panelWidth - 16.0F - 6.0F;
   }

   public float panelCloseY() {
      return this.panelDrawY() + 1.5F + 1.0F;
   }

   public boolean panelCloseHovered(double px, double py) {
      float cx = this.panelCloseX();
      float cy = this.panelCloseY();
      return px >= cx && px <= cx + 16.0F && py >= cy && py <= cy + 16.0F;
   }

   public int panelRowAt(double px, double py) {
      if (!this.panelContains(px, py)) {
         return -1;
      } else {
         float localY = (float)py - (this.panelDrawY() + 25.0F);
         if (!(localY < 0.0F) && !(localY > Math.min(this.swingModeCount(), 8) * 19.0F)) {
            int index = (int)((localY + this.panelScroll) / 19.0F);
            return index >= 0 && index < this.swingModeCount() ? index : -1;
         } else {
            return -1;
         }
      }
   }

   public void editorFrame() {
      long now = System.currentTimeMillis();
      if (this.lastFrameMs == 0L) {
         this.lastFrameMs = now;
      }

      float dt = Math.min((float)(now - this.lastFrameMs) / 1000.0F, 0.05F);
      this.lastFrameMs = now;
      if (!this.animInit) {
         this.snapAnims();
         this.animInit = true;
      }

      float ease = 1.0F - (float)Math.exp(-dt * 14.0F);
      this.aMainX = this.aMainX + (this.mainX.getValue() - this.aMainX) * ease;
      this.aMainY = this.aMainY + (this.mainY.getValue() - this.aMainY) * ease;
      this.aMainZ = this.aMainZ + (this.mainZ.getValue() - this.aMainZ) * ease;
      this.aOffX = this.aOffX + (this.offX.getValue() - this.aOffX) * ease;
      this.aOffY = this.aOffY + (this.offY.getValue() - this.aOffY) * ease;
      this.aOffZ = this.aOffZ + (this.offZ.getValue() - this.aOffZ) * ease;
      this.aMainS = this.aMainS + (this.mainScale.getValue() - this.aMainS) * ease;
      this.aOffS = this.aOffS + (this.offScale.getValue() - this.aOffS) * ease;
      boolean active = this.editorActive();
      if (!active) {
         this.grabbing = false;
         this.hoverHand = null;
      }

      float hm = this.hoverHand == InteractionHand.MAIN_HAND ? 1.0F : 0.0F;
      float ho = this.hoverHand == InteractionHand.OFF_HAND ? 1.0F : 0.0F;
      float easeUi = 1.0F - (float)Math.exp(-dt * 16.0F);
      this.hoverMain = this.hoverMain + (hm - this.hoverMain) * easeUi;
      this.hoverOff = this.hoverOff + (ho - this.hoverOff) * easeUi;
      if (!this.panelUsable()) {
         this.closePanel();
      }

      if (this.panelOpen && GLFW.glfwGetKey(mc.getWindow().handle(), 256) == 1) {
         this.closePanel();
      }

      float panelTarget = this.panelOpen ? 1.0F : 0.0F;
      this.panelAnim = this.panelAnim + (panelTarget - this.panelAnim) * (1.0F - (float)Math.exp(-dt * 15.0F));
      if (this.panelAnim < 0.001F) {
         this.panelAnim = panelTarget;
      }

      this.panelScroll = this.panelScrollTarget;
      if (this.panelOpen) {
         this.panelHoverIndex = this.panelRowAt(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
      }

      float closeTarget = this.panelOpen && this.panelCloseHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos()) ? 1.0F : 0.0F;
      this.panelCloseHover = this.panelCloseHover + (closeTarget - this.panelCloseHover) * easeUi;
      if (this.panelRowHover != null) {
         for (int i = 0; i < this.panelRowHover.length; i++) {
            float target = this.panelOpen && i == this.panelHoverIndex ? 1.0F : 0.0F;
            this.panelRowHover[i] = this.panelRowHover[i] + (target - this.panelRowHover[i]) * easeUi;
         }
      }
   }

   public void snapAnims() {
      this.aMainX = this.mainX.getValue();
      this.aMainY = this.mainY.getValue();
      this.aMainZ = this.mainZ.getValue();
      this.aOffX = this.offX.getValue();
      this.aOffY = this.offY.getValue();
      this.aOffZ = this.offZ.getValue();
      this.aMainS = this.mainScale.getValue();
      this.aOffS = this.offScale.getValue();
   }

   public float unitsPerPixel(InteractionHand hand) {
      float z = 0.72F - (hand == InteractionHand.MAIN_HAND ? this.aMainZ : this.aOffZ);
      z = Mth.clamp(z, 0.25F, 2.5F);
      float focal = mc.getWindow().getScreenHeight() * 0.7141F;
      return z / focal;
   }

   public void drawSwingPanel() {
      if (!(this.panelAnim <= 0.002F)) {
         SwingAnimations sa = this.swing();
         if (sa != null) {
            LinkedList<Value> values = sa.mode.getValues();
            int rowsVisible = Math.min(values.size(), 8);
            float height = 25.0F + rowsVisible * 19.0F + 6.0F;
            float e = 1.0F - (1.0F - this.panelAnim) * (1.0F - this.panelAnim);
            float alpha = Mth.clamp(e, 0.0F, 1.0F);
            float x = this.panelX;
            float y = this.panelDrawY();
            Font font = FontRegistry.sfbold(12);
            Font head = FontRegistry.sfbold(13);
            Font icons = FontRegistry.icons(13);
            Font closeIcons = FontRegistry.icons(14);
            Color.globalAlpha(1.0F);
            float listTop = y + 25.0F;
            float listHeight = rowsVisible * 19.0F;
            int selected = this.selectedSwingIndex();
            boolean scrollable = values.size() > 8;
            float rowWidth = this.panelWidth - 10.0F - (scrollable ? 6.0F : 0.0F);

            try (
               Rects rects = new Rects()
                  .rectSizedColor(x - 1.0F, y - 1.0F, this.panelWidth + 2.0F, height + 2.0F, 9.0F, ViewModelColors.surfaceLine(255.0F * alpha))
                  .rectSizedColor(x, y, this.panelWidth, height, 8.0F, ViewModelColors.bg(248.0F * alpha))
                  .rectSizedColor(x + 8.0F, y + 25.0F - 6.0F, this.panelWidth - 16.0F, 0.1F, 0.0F, ViewModelColors.surface2(255.0F * alpha));
               Texts texts = new Texts(font);
            ) {
               float headY = y + 12.5F - 3.0F;
               texts.text(
                  new PickerTitle("\uf889", x + 9.0F, headY - icons.getTextHeight() / 2.0F).withFont(icons).withColor(ViewModelColors.accent(255.0F * alpha))
               );
               texts.text(
                  new PickerTitle("Swing", x + 9.0F + icons.getTextWidth("\uf889") + 5.0F, headY - head.getTextHeight() / 2.0F)
                     .withFont(head)
                     .withColor(ViewModelColors.accent(255.0F * alpha))
               );
               float closeX = this.panelCloseX();
               float closeY = this.panelCloseY();
               if (this.panelCloseHover > 0.01F) {
                  rects.rectSizedColor(closeX, closeY, 16.0F, 16.0F, 5.0F, ViewModelColors.surfaceHover(170.0F * this.panelCloseHover * alpha));
               }

               texts.text(
                  new PickerTitle("\ue5cd", closeX + (16.0F - closeIcons.getTextWidth("\ue5cd")) / 2.0F, closeY + (16.0F - closeIcons.getTextHeight()) / 2.0F)
                     .withFont(closeIcons)
                     .withColor(Color.interpolateColors(ViewModelColors.textMuted(255.0F * alpha), ViewModelColors.accent(255.0F * alpha), this.panelCloseHover))
               );

               for (int i = 0; i < values.size(); i++) {
                  float rowY = listTop + i * 19.0F - this.panelScroll;
                  if (!(rowY < listTop - 0.5F) && !(rowY + 19.0F > listTop + listHeight + 0.5F)) {
                     boolean isSelected = i == selected;
                     float hover = this.panelRowHover != null && i < this.panelRowHover.length ? this.panelRowHover[i] : 0.0F;
                     if (isSelected) {
                        rects.rectSizedColor(x + 5.0F, rowY + 1.5F, rowWidth, 16.0F, 5.0F, ViewModelColors.accentSurface(255.0F * alpha));
                     } else if (hover > 0.01F) {
                        rects.rectSizedColor(x + 5.0F, rowY + 1.5F, rowWidth, 16.0F, 5.0F, ViewModelColors.surfaceHover(150.0F * hover * alpha));
                     }

                     float textY = rowY + 9.5F - font.getTextHeight() / 2.0F;
                     Color color = isSelected
                        ? ViewModelColors.accent(255.0F * alpha)
                        : Color.interpolateColors(ViewModelColors.textSecondary(255.0F * alpha), ViewModelColors.textPrimary(255.0F * alpha), hover);
                     texts.text(new PickerTitle(values.get(i).getValue(), x + 11.0F, textY).withFont(font).withColor(color));
                  }
               }

               if (scrollable) {
                  float thumbH = Math.max(14.0F, listHeight * ((float)rowsVisible / values.size()));
                  float max = values.size() * 19.0F - listHeight;
                  float progress = max <= 0.0F ? 0.0F : Mth.clamp(this.panelScroll / max, 0.0F, 1.0F);
                  rects.rectSizedColor(x + this.panelWidth - 5.0F, listTop, 2.0F, listHeight, 1.0F, ViewModelColors.bgDeep(255.0F * alpha))
                     .rectSizedColor(
                        x + this.panelWidth - 5.0F, listTop + (listHeight - thumbH) * progress, 2.0F, thumbH, 1.0F, ViewModelColors.accent(200.0F * alpha)
                     );
               }

               rects.build().tryDraw().close();
               texts.build().tryDraw().close();
            }
         }
      }
   }

   public void applyOffset(PoseStack pose, InteractionHand hand) {
      if (this.isEnabled()) {
         this.ensureAnims();
         if (!this.skipMainCrossbow(hand)) {
            if (hand == InteractionHand.MAIN_HAND) {
               pose.translate(this.aMainX, this.aMainY, this.aMainZ);
            } else {
               pose.translate(this.aOffX, this.aOffY, this.aOffZ);
            }
         }
      }
   }

   public void applyScale(PoseStack pose, InteractionHand hand) {
      if (this.isEnabled()) {
         this.ensureAnims();
         if (!this.skipMainCrossbow(hand)) {
            float s = hand == InteractionHand.MAIN_HAND ? this.aMainS : this.aOffS;
            if (!(Math.abs(s - 1.0F) < 1.0E-4F)) {
               pose.scale(s, s, s);
            }
         }
      }
   }

   public void applyEmptyHandScaleAlignment(PoseStack pose, InteractionHand hand, float swingProgress) {
      if (this.isEnabled()) {
         this.ensureAnims();
         if (!this.skipMainCrossbow(hand)) {
            float s = hand == InteractionHand.MAIN_HAND ? this.aMainS : this.aOffS;
            if (!(Math.abs(s - 1.0F) < 1.0E-4F)) {
               float swing = Mth.sin(Mth.sqrt(Mth.clamp(swingProgress, 0.0F, 1.0F)) * (float) Math.PI);
               pose.translate(
                  0.0F,
                  (1.0F - s)
                     * 0.6F
                     * (1.0F - (mc.hitResult instanceof BlockHitResult hitResult && !mc.level.getBlockState(hitResult.getBlockPos()).isAir() ? swing : 0.0F)),
                  0.0F
               );
            }
         }
      }
   }

   public void applyHeldItemScaleAlignment(PoseStack pose, InteractionHand hand) {
      if (this.isEnabled()) {
         this.ensureAnims();
         if (!this.skipMainCrossbow(hand)) {
            float s = hand == InteractionHand.MAIN_HAND ? this.aMainS : this.aOffS;
            if (!(Math.abs(s - 1.0F) < 1.0E-4F)) {
               HumanoidArm mainArm = (HumanoidArm)mc.options.mainHand().get();
               HumanoidArm renderedArm = hand == InteractionHand.MAIN_HAND ? mainArm : mainArm.getOpposite();
               float direction = renderedArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
               float scaleDelta = 1.0F - s;
               pose.translate(-direction * scaleDelta * 0.35F, 0.0F, 0.0F);
            }
         }
      }
   }

   public boolean skipMainCrossbow(InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND && mc.player != null
         && mc.player.getItemInHand(hand).getItem() instanceof CrossbowItem;
   }

   public void updateGrabFromMouse() {
      if (!this.editorActive()) {
         this.grabbing = false;
      } else if (this.panelOpen) {
         this.grabbing = false;
      } else if (this.grabbing && this.grabHand != null) {
         boolean held = GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) == 1;
         if (!held) {
            this.grabbing = false;
         } else {
            double px = mc.mouseHandler.xpos();
            double py = mc.mouseHandler.ypos();
            float k = this.unitsPerPixel(this.grabHand);
            float vx = this.grabValX + (float)(px - this.grabMouseX) * k;
            float vy = Mth.clamp(this.grabValY - (float)(py - this.grabMouseY) * k, -2.0F, 2.0F);
            this.setAnimatedPosition(this.grabHand, vx, vy);
         }
      }
   }

   public void setAnimatedPosition(InteractionHand hand, float x, float y) {
      Size sx = hand == InteractionHand.MAIN_HAND ? this.mainX : this.offX;
      Size sy = hand == InteractionHand.MAIN_HAND ? this.mainY : this.offY;
      sx.setValue(x);
      sy.setValue(y);
      if (hand == InteractionHand.MAIN_HAND) {
         this.aMainX = x;
         this.aMainY = y;
      } else {
         this.aOffX = x;
         this.aOffY = y;
      }
   }

   public void ensureAnims() {
      if (!this.animInit) {
         this.snapAnims();
         this.animInit = true;
      }
   }
}
