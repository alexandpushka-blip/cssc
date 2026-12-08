package tech.templar.util.text;
import tech.templar.render.Font;

public record FallbackLabel(Font font, String text, float x, float y, int color, float width) {
}
