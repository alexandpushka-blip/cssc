package tech.templar.util.misc;

import net.minecraft.network.chat.Component;

public record Choice(Component label, Runnable action) {
}
