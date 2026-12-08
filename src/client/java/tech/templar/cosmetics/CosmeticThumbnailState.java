package tech.templar.cosmetics;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/** A full-resolution, independently clipped cosmetic thumbnail. Coordinates are native GUI units. */
public record CosmeticThumbnailState(int index, int x0, int y0, int x1, int y1,
                                     ScreenRectangle scissorArea) implements PictureInPictureRenderState {
    @Override
    public float scale() { return 1.0F; }

    @Override
    public ScreenRectangle bounds() {
        return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea);
    }
}
