package tech.templar.base.setting;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.module.Module;
import tech.templar.base.setting.Setting;
import tech.templar.ui.RowLabel;

import java.util.ArrayList;
import java.util.List;

public final class SettingRow {
   public final RowLabel row = new RowLabel();
   public final List<ColorMode> modes = new ArrayList<>();
   public float value;

   public SettingRow(Module module) {
      for (Setting<?> setting : module.getSettings()) {
         if (setting instanceof ColorMode mode) {
            this.modes.add(mode);
         }
      }
   }
}
