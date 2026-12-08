package tech.templar.util.render;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public record Layer(TextureAtlasSprite sprite, int tint) {
}
