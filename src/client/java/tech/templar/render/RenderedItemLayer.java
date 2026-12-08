package tech.templar.render;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public record RenderedItemLayer(TextureAtlasSprite sprite, int tint) {
}
