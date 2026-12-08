package tech.templar.render;

import tech.templar.render.core.Color;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector2f;

public final class MsdfIconRenderer {
   public static final int CELL_SIZE = 144;
   public static final int TEXTURE_WIDTH = CELL_SIZE * 6;
   public static final int TEXTURE_HEIGHT = CELL_SIZE;
   public static final float PX_RANGE = 24.0F;
   public static final Identifier CHROME_MSDF = Identifier.fromNamespaceAndPath("templar", "textures/ui/chrome-msdf.png");
   public static final Vector2f TEXTURE_SIZE = new Vector2f(TEXTURE_WIDTH, TEXTURE_HEIGHT);
   private static final Vector2f ICON_TEXTURE_SIZE = new Vector2f(144.0F, 144.0F);
   private static final Map<Icon, Identifier> ICON_TEXTURES = Map.ofEntries(
      Map.entry(Icon.PERSON, iconTexture("person-msdf")),
      Map.entry(Icon.EYE_OUTLINE, iconTexture("eye_outline-msdf")),
      Map.entry(Icon.EYE, iconTexture("eye-msdf")),
      Map.entry(Icon.RUN, iconTexture("run-msdf")),
      Map.entry(Icon.SWORD, iconTexture("sword-msdf")),
      Map.entry(Icon.YOUTUBE, iconTexture("youtube-msdf")),
      Map.entry(Icon.YANDEX_MUSIC, iconTexture("yandexmusic-msdf")),
      Map.entry(Icon.YANDEX, iconTexture("yandex-msdf")),
      Map.entry(Icon.EDGE, iconTexture("microsoftedge-msdf")),
      Map.entry(Icon.SPOTIFY, iconTexture("spotify-msdf")),
      Map.entry(Icon.FIREFOX, iconTexture("firefoxbrowser-msdf")),
      Map.entry(Icon.BRAVE, iconTexture("brave-msdf")),
      Map.entry(Icon.OPERA, iconTexture("opera-msdf")),
      Map.entry(Icon.MUSIC, iconTexture("music-msdf"))
   );
   private static final Layer[] CHROME_LAYERS = new Layer[]{
      new Layer(Color.ofRGB(0xFFFFFF)),
      new Layer(Color.ofRGB(0xEA4335)),
      new Layer(Color.ofRGB(0x34A853)),
      new Layer(Color.ofRGB(0xFBBC05)),
      new Layer(Color.ofRGB(0xFFFFFF)),
      new Layer(Color.ofRGB(0x4285F4))
   };

   private MsdfIconRenderer() {
   }

   public enum Icon {
      PERSON, EYE_OUTLINE, EYE, RUN, SWORD, YOUTUBE, YANDEX_MUSIC, YANDEX, EDGE, SPOTIFY, FIREFOX, BRAVE, OPERA, MUSIC
   }

   private static Identifier iconTexture(String name) {
      return Identifier.fromNamespaceAndPath("templar", "textures/ui/icons/" + name + ".png");
   }

   public static boolean submitChrome(float x, float y, float size) {
      int textureId;
      try {
         AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(CHROME_MSDF);
         textureId = TextureIdResolver.id(texture);
      } catch (RuntimeException ignored) {
         return false;
      }
      if (textureId < 0) {
         return false;
      }

      TextureIdResolver.filtering(textureId, 9729);
      int selectedTexture = textureId;
      UiTextBatch.submitTexture(() -> drawChrome(selectedTexture, x, y, size));
      return true;
   }

   private static void drawChrome(int textureId, float x, float y, float size) {
      try (MsdfIconDraw draw = new MsdfIconDraw(textureId, TEXTURE_SIZE, PX_RANGE)) {
         for (int i = 0; i < CHROME_LAYERS.length; i++) {
            float u1 = (float)(i * CELL_SIZE) / TEXTURE_WIDTH;
            float u2 = (float)((i + 1) * CELL_SIZE) / TEXTURE_WIDTH;
            draw.rectSizedColorUv(x, y, size, size, u1, 0.0F, u2, 1.0F, CHROME_LAYERS[i].color());
         }
         draw.build().tryDraw();
      }
   }

   private record Layer(Color color) {
   }

   public static boolean submitIcon(Icon icon, float centerX, float centerY, float size, Color color) {
      Identifier identifier = ICON_TEXTURES.get(icon);
      if (identifier == null || size <= 0.0F) return false;
      int textureId;
      try {
         AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(identifier);
         textureId = TextureIdResolver.id(texture);
      } catch (RuntimeException ignored) {
         return false;
      }
      if (textureId < 0) return false;
      TextureIdResolver.filtering(textureId, 9729);
      int selectedTexture = textureId;
      UiTextBatch.submitTexture(() -> {
         try (MsdfIconDraw draw = new MsdfIconDraw(selectedTexture, ICON_TEXTURE_SIZE, PX_RANGE)) {
            draw.rectSizedColorUv(centerX - size * 0.5F, centerY - size * 0.5F, size, size,
               0.0F, 0.0F, 1.0F, 1.0F, color);
            draw.build().tryDraw();
         }
      });
      return true;
   }

   private static final class MsdfIconDraw extends DrawCall {
      private final int textureId;
      private final Vector2f textureSize;
      private final float pxRange;

      private MsdfIconDraw(int textureId, Vector2f textureSize, float pxRange) {
         super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.POSITION_TEXTURE_COLOR));
         this.textureId = textureId;
         this.textureSize = textureSize;
         this.pxRange = pxRange;
      }

      private MsdfIconDraw rectSizedColorUv(
         float x, float y, float width, float height, float u1, float v1, float u2, float v2, Color color
      ) {
         this.vertex(x, y, u1, v1, color);
         this.vertex(x, y + height, u1, v2, color);
         this.vertex(x + width, y + height, u2, v2, color);
         this.vertex(x + width, y, u2, v1, color);
         return this;
      }

      private void vertex(float x, float y, float u, float v, Color color) {
         this.meshBuilder.vertex(x, y, 0.0F)
            .element("Texture", VertexElementType.FLOAT, u, v)
            .element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      }

      @Override
      public void draw() {
         CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().MSDF_ICON);
         GlProgram program = CometRenderer.getCurrentProgram();
         program.getSampler(0).set(this.textureId);
         ((Vec2GlUniform)program.getUniform("u_TextureSize", UniformType.VEC2)).set(this.textureSize);
         ((FloatUniform)program.getUniform("u_PxRange", UniformType.FLOAT)).set(this.pxRange);
         CometRenderer.applyShaderColorUniform();
         RenderBootstrap.applyMatrixUniform();
         CometRenderer.draw(this.mesh, false);
      }
   }
}
