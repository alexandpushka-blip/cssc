package tech.templar.util.math;

import java.util.List;

public record PyramidPlan(int sourceLevel, int targetLevel, boolean down, int width, int height, List<Region> regions) {
}
