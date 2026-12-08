package tech.templar.render;
import tech.templar.util.render.Channel;

import java.util.List;

public record Clip(String name, List<Channel> channels, float duration) {
}
