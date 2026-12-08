package tech.templar.render;

import com.ferra13671.cometrenderer.CometLoaders;
import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.GlProgramSnippet;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.plugins.bettercompiler.GlShaderLibraryBuilder;
import lombok.Generated;

public final class CrmShaderLibraries {
   public static final GlslFileEntry SHADER_COLOR = new GlShaderLibraryBuilder(CometLoaders.IN_JAR, new GlProgramSnippet[]{CometRenderer.getColorSnippet()})
      .name("shaderColor")
      .library("assets/crm/shader-libraries/shader-color.glsl")
      .singleIncludeOnly()
      .build();
   public static final GlslFileEntry ROUNDED = new GlShaderLibraryBuilder(CometLoaders.IN_JAR, new GlProgramSnippet[0])
      .name("rounded")
      .library("assets/crm/shader-libraries/rounded.glsl")
      .singleIncludeOnly()
      .build();
   public static final GlslFileEntry ROUNDED_BASE = new GlShaderLibraryBuilder(CometLoaders.IN_JAR, new GlProgramSnippet[0])
      .name("rounded-base")
      .library("assets/crm/shader-libraries/rounded-base.glsl")
      .singleIncludeOnly()
      .build();

   @Generated
   public CrmShaderLibraries() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
