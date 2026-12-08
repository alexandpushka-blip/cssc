package tech.templar.util.render;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;

public record Paint(AbstractWidget widget, ScreenRectangle clip) {
}
