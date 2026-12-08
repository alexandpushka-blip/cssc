package tech.templar.util.render;

import net.minecraft.resources.Identifier;

public record Surface(Identifier texture, int dyeColor, Identifier trimSprite) {
}
