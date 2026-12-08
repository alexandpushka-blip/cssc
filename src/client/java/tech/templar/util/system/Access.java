package tech.templar.util.system;
import tech.templar.util.ui.Controller;

import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;

public interface Access {
   Controller templar$settings();

   void templar$setSettings(Controller controller);

   void templar$replaceSettingsWidgets(List<AbstractWidget> list);

   void templar$addSettingsWidget(AbstractWidget abstractWidget);

   void templar$restoreSettingsWidgets();

   boolean templar$hasUnmanagedSettingsRenderables();
}
