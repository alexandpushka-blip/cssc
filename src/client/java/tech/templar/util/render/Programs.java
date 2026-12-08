package tech.templar.util.render;
import tech.templar.render.CrmShaders;

import com.ferra13671.cometrenderer.CometLoaders;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.GlProgramSnippet;

public class Programs {
   public final GlProgram POSITION = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("position")
      .shader(CrmShaders.POSITION_VERTEX)
      .shader(CrmShaders.POSITION_FRAGMENT)
      .build();
   public final GlProgram POSITION_COLOR = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("position-color")
      .shader(CrmShaders.POSITION_COLOR_VERTEX)
      .shader(CrmShaders.POSITION_COLOR_FRAGMENT)
      .build();
   public final GlProgram POSITION_TEXTURE = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("position-texture")
      .shader(CrmShaders.POSITION_TEXTURE_VERTEX)
      .shader(CrmShaders.POSITION_TEXTURE_FRAGMENT)
      .build();
   public final GlProgram POSITION_TEXTURE_COLOR = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("position-texture-color")
      .shader(CrmShaders.POSITION_TEXTURE_COLOR_VERTEX)
      .shader(CrmShaders.POSITION_TEXTURE_COLOR_FRAGMENT)
      .build();
   public final GlProgram ROUNDED_RECT = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("rounded-rect")
      .shader(CrmShaders.ROUNDED_RECT_VERTEX)
      .shader(CrmShaders.ROUNDED_RECT_FRAGMENT)
      .build();
   public final GlProgram MSDF_ICON = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("msdf-icon")
      .shader(CrmShaders.POSITION_TEXTURE_COLOR_VERTEX)
      .shader(CrmShaders.MSDF_ICON_FRAGMENT)
      .build();
   public final GlProgram ROUNDED_TEXTURE = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("rounded-texture")
      .shader(CrmShaders.ROUNDED_TEXTURE_VERTEX)
      .shader(CrmShaders.ROUNDED_TEXTURE_FRAGMENT)
      .build();
   public final GlProgram BLUR_FRAME = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("blur-frame")
      .shader(CrmShaders.BLUR_FRAME_VERTEX)
      .shader(CrmShaders.BLUR_FRAME_FRAGMENT)
      .build();
   public final GlProgram ROUNDED_BLUR = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("rounded-blur")
      .shader(CrmShaders.ROUNDED_BLUR_VERTEX)
      .shader(CrmShaders.ROUNDED_BLUR_FRAGMENT)
      .build();
   public final GlProgram BLIT = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("blit")
      .shader(CrmShaders.POSITION_VERTEX)
      .shader(CrmShaders.BLIT_FRAGMENT)
      .build();
   public final GlProgram LIQUID_GLASS = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("liquid-glass")
      .shader(CrmShaders.ROUNDED_RECT_VERTEX)
      .shader(CrmShaders.LIQUID_GLASS_FRAGMENT)
      .build();
   public final GlProgram MENU_BACKGROUND = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("menu-background")
      .shader(CrmShaders.POSITION_VERTEX)
      .shader(CrmShaders.MENU_BACKGROUND_FRAGMENT)
      .build();
   public final GlProgram THEME_CARD = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("theme-card")
      .shader(CrmShaders.POSITION_VERTEX)
      .shader(CrmShaders.THEME_CARD_FRAGMENT)
      .build();
   public final GlProgram RECT_SHADOW = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("rect-shadow")
      .shader(CrmShaders.ROUNDED_FX_VERTEX)
      .shader(CrmShaders.RECT_SHADOW_FRAGMENT)
      .build();
   public final GlProgram LIST_SHADOW = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("list-shadow")
      .shader(CrmShaders.LIST_SHADOW_VERTEX)
      .shader(CrmShaders.LIST_SHADOW_FRAGMENT)
      .build();
   public final GlProgram RECT_OUTLINE = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("rect-outline")
      .shader(CrmShaders.ROUNDED_FX_VERTEX)
      .shader(CrmShaders.RECT_OUTLINE_FRAGMENT)
      .build();
   public final GlProgram SHIMMER_RECT = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("shimmer-rect")
      .shader(CrmShaders.SHIMMER_RECT_VERTEX)
      .shader(CrmShaders.SHIMMER_RECT_FRAGMENT)
      .build();
   public final GlProgram SPIN_STROKE = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("spin-stroke")
      .shader(CrmShaders.ROUNDED_FX_VERTEX)
      .shader(CrmShaders.SPIN_STROKE_FRAGMENT)
      .build();
   public final GlProgram ARC_RING = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("arc-ring")
      .shader(CrmShaders.ARC_RING_VERTEX)
      .shader(CrmShaders.ARC_RING_FRAGMENT)
      .build();
   public final GlProgram SHADER_ESP = CometLoaders.STRING
      .createProgramBuilder(new GlProgramSnippet[0])
      .name("shader-esp")
      .shader(CrmShaders.POSITION_VERTEX)
      .shader(CrmShaders.SHADER_ESP_FRAGMENT)
      .build();
}
