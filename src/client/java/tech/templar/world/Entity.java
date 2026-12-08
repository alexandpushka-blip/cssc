package tech.templar.world;

import java.util.function.Predicate;

public record Entity(Predicate<net.minecraft.world.entity.Entity> filter, String label) {
}
