package tech.templar.util.world;
import tech.templar.world.Path;

import net.minecraft.resources.Identifier;

public record Style(String name, Identifier id, java.nio.file.Path file) {
}
