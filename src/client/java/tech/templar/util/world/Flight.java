package tech.templar.util.world;
import tech.templar.util.combat.Impact;

import org.jetbrains.annotations.Nullable;

public record Flight(@Nullable Impact impact, boolean water, double closest) {
}
