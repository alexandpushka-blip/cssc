package tech.templar.util.text;
import tech.templar.render.Font;

import net.minecraft.client.gui.Font.PreparedText;

public interface PreparedTextAccess {
   TextLayoutCache<PreparedText> templar$preparedGuiText();

   TextLayoutCache<PreparedText> templar$preparedWorldText();
}
