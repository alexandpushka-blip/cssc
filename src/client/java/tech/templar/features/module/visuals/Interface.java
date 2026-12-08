package tech.templar.features.module.visuals;

import java.util.function.BooleanSupplier;
import tech.templar.Templar;
import tech.templar.render.UiTextBatch;
import tech.templar.base.module.Category;
import tech.templar.base.event.Render2DEvent;
import tech.templar.ui.ClickGui;
import tech.templar.ui.Element;
import tech.templar.base.event.Event;
import tech.templar.ui.HudManager;
import tech.templar.ui.ThemeManager;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.util.net.OnReceiveUtil;
import tech.templar.base.event.Packet;
import tech.templar.base.setting.Targets;
import tech.templar.base.event.PacketDirection;

@ModuleInfo(name = "Interface", category = Category.Visuals)
public class Interface extends Module {
   public static final String CLICK_GUI_OLD = "Плавная";
    public final ColorMode colorTheme = ThemeManager.themeSetting();
    public final ColorMode background = ThemeManager.backgroundSetting();
   public final Targets elements = new Targets("Элементы")
      .values(
         new Glow("Ватермарка").defaultValue(true),
         new Glow("Цель").defaultValue(true),
         new Glow("Бинды предметов").defaultValue(true),
         new Glow("Тотемы").defaultValue(true),
         new Glow("Уведомления").defaultValue(true),
          new Glow("Музыка").defaultValue(true),
          new Glow("Dynamic Island").defaultValue(true)
      );
   public boolean lastTheme;
   public float lastGlass = Float.NaN;
   public float lastThemeAmt = Float.NaN;
   public boolean lastShadow = true;
   public float lastHudSize = Float.NaN;
   public boolean lastHudAlignment;

   public Interface() {
      this.bind("watermark", "Ватермарка");
      this.bind("watermark2", "Ватермарка");
      this.bind("targethud", "Цель");
      this.bind("itembinds", "Бинды предметов");
      this.bind("totemcounter", "Тотемы");
      this.bind("totemrow", "Тотемы");
      this.bind("notifications", "Уведомления");
      this.bind("musicbar", "Музыка");
      this.bind("dynamicisland", "Dynamic Island");
   }

   public void bind(String id, String option) {
      this.bind(id, option, () -> true);
   }

   public void bind(String id, String option, BooleanSupplier visible) {
      Glow resolved = null;

      for (Glow setting : this.elements.getValues()) {
         if (setting.getName().equals(option)) {
            resolved = setting;
            break;
         }
      }

      Glow toggle = resolved;

      for (Element element : HudManager.getElements()) {
         if (element.getId().equals(id)) {
            element.setEnabledSupplier(() -> this.isEnabled() && (toggle == null || toggle.getValue()) && visible.getAsBoolean());
            return;
         }
      }
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof Packet packet && packet.getType() == PacketDirection.RECEIVE) {
         OnReceiveUtil.onReceive(packet.getPacket());
      }

      if (event instanceof Render2DEvent && !clickGuiVisible()) {
         this.syncHudSettings();
         HudManager.render();
      }
   }

   public void syncHudSettings() {
      UiTextBatch.setBackgroundBlur(true);
      boolean themeMode = true;
      float glassOpacity = 0.55F;
      float themeAmount = 0.45F;
      boolean shadowEnabled = true;
      float size = 1.0F;
      boolean alignment = true;
      if (this.lastTheme != themeMode
         || Float.isNaN(this.lastGlass)
         || this.lastGlass != glassOpacity
         || Float.isNaN(this.lastThemeAmt)
         || this.lastThemeAmt != themeAmount
         || this.lastShadow != shadowEnabled) {
         UiTextBatch.setStyle(themeMode, glassOpacity, themeAmount, shadowEnabled);
         this.lastTheme = themeMode;
         this.lastGlass = glassOpacity;
         this.lastThemeAmt = themeAmount;
         this.lastShadow = shadowEnabled;
      }

      if (Float.isNaN(this.lastHudSize) || this.lastHudSize != size) {
         HudManager.setHudScale(size);
         this.lastHudSize = size;
      }

      if (this.lastHudAlignment != alignment) {
         HudManager.setAlignmentEnabled(alignment);
         this.lastHudAlignment = alignment;
      }
   }

   public static boolean clickGuiVisible() {
      ClickGui gui = Templar.getInstance().getClickGui();
      return gui != null && gui.isRenderActive();
   }

   public static String clickGuiAnimationMode() {
      return "Плавная";
   }
}
