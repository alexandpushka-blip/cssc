package tech.templar.util.ui;
import tech.templar.ui.Screen;

import java.util.Objects;
import java.util.function.Function;
import net.minecraft.network.chat.Component;

public record Page(String id, Component label, Function<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen> factory) {

   public Page {
      Objects.requireNonNull(id);
      Objects.requireNonNull(label);
      Objects.requireNonNull(factory);
   }
}
