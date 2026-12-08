package tech.templar.util.world;
import tech.templar.world.Entity;

import java.util.function.Predicate;

public record Filter<T extends net.minecraft.world.entity.Entity>(Class<T> type, Predicate<T> predicate, int priority) {
}
