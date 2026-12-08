package tech.templar.util.player;

import java.util.List;

public record Online(String name, String displayName, boolean vanished, String status, List<PrefixSegment> prefix) {
}
