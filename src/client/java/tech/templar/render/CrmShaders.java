package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.ui.Rows;
import tech.templar.ui.Screen;
import tech.templar.util.render.Fragment;
import tech.templar.util.world.PreviousStyle;
import tech.templar.util.math.Shape;
import tech.templar.util.world.Style;
import tech.templar.util.render.Transition;

import com.ferra13671.cometrenderer.CometLoaders;
import com.ferra13671.cometrenderer.glsl.shader.GlShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import lombok.Generated;

public final class CrmShaders {
   public static final GlShader BLUR_FRAME_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.blur-frame.vertex", "assets/crm/shaders/blur-frame.vert", ShaderType.Vertex)
      .build();
   public static final GlShader POSITION_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position.vertex", "assets/crm/shaders/position.vert", ShaderType.Vertex)
      .build();
   public static final GlShader POSITION_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position.fragment", "assets/crm/shaders/position.frag", ShaderType.Fragment)
      .build();
   public static final GlShader POSITION_COLOR_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position-color.vertex", "assets/crm/shaders/position-color.vert", ShaderType.Vertex)
      .build();
   public static final GlShader POSITION_COLOR_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position-color.fragment", "assets/crm/shaders/position-color.frag", ShaderType.Fragment)
      .build();
   public static final GlShader POSITION_TEXTURE_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position-texture.vertex", "assets/crm/shaders/position-texture.vert", ShaderType.Vertex)
      .build();
   public static final GlShader POSITION_TEXTURE_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position-texture.fragment", "assets/crm/shaders/position-texture.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .build();
   public static final GlShader POSITION_TEXTURE_COLOR_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position-texture-color.vertex", "assets/crm/shaders/position-texture-color.vert", ShaderType.Vertex)
      .build();
   public static final GlShader MSDF_ICON_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.msdf-icon.fragment", "assets/crm/shaders/msdf-icon.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .uniform("u_TextureSize", UniformType.VEC2)
      .uniform("u_PxRange", UniformType.FLOAT)
      .build();
   public static final GlShader POSITION_TEXTURE_COLOR_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.position-texture-color.fragment", "assets/crm/shaders/position-texture-color.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .build();
   public static final GlShader ROUNDED_RECT_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rounded-rect.vertex", "assets/crm/shaders/rounded-rect.vert", ShaderType.Vertex)
      .build();
   public static final GlShader ROUNDED_RECT_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rounded-rect.fragment", "assets/crm/shaders/rounded-rect.frag", ShaderType.Fragment)
      .build();
   public static final GlShader ROUNDED_TEXTURE_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rounded-texture.vertex", "assets/crm/shaders/rounded-texture.vert", ShaderType.Vertex)
      .build();
   public static final GlShader ROUNDED_TEXTURE_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rounded-texture.fragment", "assets/crm/shaders/rounded-texture.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .build();
   public static final GlShader BLUR_FRAME_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.blur-frame.fragment", "assets/crm/shaders/blur-frame.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .uniform("weights", UniformType.FLOAT_ARRAY)
      .uniform("offsets", UniformType.VEC2)
      .uniform("radius", UniformType.INT)
      .uniform("texelSize", UniformType.VEC2)
      .build();
   public static final GlShader ROUNDED_BLUR_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rounded-blur.vertex", "assets/crm/shaders/rounded-blur.vert", ShaderType.Vertex)
      .build();
   public static final GlShader ROUNDED_BLUR_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rounded-blur.fragment", "assets/crm/shaders/rounded-blur.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .uniform("inverseScreenSize", UniformType.VEC2)
      .build();
   public static final GlShader BLIT_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.blit.fragment", "assets/crm/shaders/blit.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .build();
   public static final GlShader LIQUID_GLASS_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.liquid-glass.fragment", "assets/crm/shaders/liquid-glass.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .uniform("texelFetch", UniformType.VEC2)
      .build();
   public static final GlShader MENU_BACKGROUND_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.menu-background.fragment", "assets/crm/shaders/menu-background.frag", ShaderType.Fragment)
      .uniform("Resolution", UniformType.VEC2)
      .uniform("Time", UniformType.FLOAT)
      .uniform("PreviousStyle", UniformType.INT)
      .uniform("Style", UniformType.INT)
      .uniform("Transition", UniformType.FLOAT)
      .uniform("Shade", UniformType.FLOAT)
      .uniform("ThemeBase", UniformType.VEC4)
      .uniform("ThemeAccent", UniformType.VEC4)
      .uniform("ColorA", UniformType.VEC4)
      .uniform("ColorB", UniformType.VEC4)
      .build();
   public static final GlShader SHADER_ESP_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.shader-esp.fragment", "assets/crm/shaders/shader-esp.frag", ShaderType.Fragment)
      .sampler("u_Texture")
      .uniform("EspColor", UniformType.VEC4)
      .uniform("texelSize", UniformType.VEC2)
      .uniform("glowWidth", UniformType.FLOAT)
      .uniform("mode", UniformType.FLOAT)
      .uniform("fillOpacity", UniformType.FLOAT)
      .uniform("time", UniformType.FLOAT)
      .build();
   public static final GlShader ROUNDED_FX_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rounded-fx.vertex", "assets/crm/shaders/rounded-fx.vert", ShaderType.Vertex)
      .build();
   public static final GlShader RECT_SHADOW_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rect-shadow.fragment", "assets/crm/shaders/rect-shadow.frag", ShaderType.Fragment)
      .build();
   public static final GlShader RECT_OUTLINE_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.rect-outline.fragment", "assets/crm/shaders/rect-outline.frag", ShaderType.Fragment)
      .build();
   public static final GlShader LIST_SHADOW_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.list-shadow.vertex", "assets/crm/shaders/list-shadow.vert", ShaderType.Vertex)
      .build();
   public static final GlShader LIST_SHADOW_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.list-shadow.fragment", "assets/crm/shaders/list-shadow.frag", ShaderType.Fragment)
      .uniform("Rows", UniformType.FLOAT_ARRAY)
      .uniform("RowCount", UniformType.INT)
      .uniform("Shape", UniformType.VEC4)
      .uniform("Color", UniformType.VEC4)
      .uniform("ColorHigh", UniformType.VEC4)
      .uniform("Wave", UniformType.VEC4)
      .build();
   public static final GlShader SHIMMER_RECT_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.shimmer-rect.vertex", "assets/crm/shaders/shimmer-rect.vert", ShaderType.Vertex)
      .build();
   public static final GlShader SHIMMER_RECT_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.shimmer-rect.fragment", "assets/crm/shaders/shimmer-rect.frag", ShaderType.Fragment)
      .uniform("Time", UniformType.FLOAT)
      .build();
   public static final GlShader SPIN_STROKE_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.spin-stroke.fragment", "assets/crm/shaders/spin-stroke.frag", ShaderType.Fragment)
      .uniform("Time", UniformType.FLOAT)
      .build();
   public static final GlShader ARC_RING_VERTEX = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.arc-ring.vertex", "assets/crm/shaders/arc-ring.vert", ShaderType.Vertex)
      .build();
   public static final GlShader ARC_RING_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.arc-ring.fragment", "assets/crm/shaders/arc-ring.frag", ShaderType.Fragment)
      .build();
   public static final GlShader THEME_CARD_FRAGMENT = CometLoaders.IN_JAR
      .createShaderBuilder()
      .info("shader.theme-card.fragment", "assets/crm/shaders/theme-card.frag", ShaderType.Fragment)
      .uniform("Screen", UniformType.VEC2)
      .uniform("Rect", UniformType.VEC4)
      .uniform("Radius", UniformType.FLOAT)
      .uniform("Time", UniformType.FLOAT)
      .uniform("Seed", UniformType.FLOAT)
      .uniform("Style", UniformType.FLOAT)
      .uniform("ColorA", UniformType.VEC4)
      .uniform("ColorB", UniformType.VEC4)
      .build();

   @Generated
   public CrmShaders() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
