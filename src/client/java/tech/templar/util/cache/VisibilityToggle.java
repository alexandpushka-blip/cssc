package tech.templar.util.cache;
import tech.templar.base.setting.Setting;

import java.util.function.BooleanSupplier;

public interface VisibilityToggle {
   Setting<?> setVisible(BooleanSupplier condition);
}
