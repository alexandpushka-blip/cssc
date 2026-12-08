package com.ferra13671.cometrenderer.plugins.bettercompiler.processors;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.compiler.GlslContent;
import com.ferra13671.cometrenderer.glsl.compiler.RegexCompilerExtension;
import com.ferra13671.cometrenderer.plugins.bettercompiler.BetterCompilerTags;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "2.5")
public final class VersionProcessor {
   private static final Tag<Boolean> FOUNDED_GLSL_VERSION = new Tag<>("founded-glsl-version");
   static final RegexCompilerExtension regexExtension = new RegexCompilerExtension(Pattern.compile("^\\h*#version\\h+.*", 8)) {
      @Override
      public boolean processMatch(MatchResult result, GlslContent content, Registry glslFileRegistry, Registry builderRegistry) {
         glslFileRegistry.set(VersionProcessor.FOUNDED_GLSL_VERSION, true);
         String version = result.group().replaceFirst("#version", "").strip();
         if (version.isBlank()) {
            CometRenderer.getLogger()
               .error(String.format("[better-compiler] Found #version directive without value. [%s]", glslFileRegistry.get(CometTags.NAME).orElseThrow()));
         }

         if (builderRegistry.contains(BetterCompilerTags.GLSL_VERSION)) {
            content.set(
               content.concatLines()
                  .replaceAll(result.group(), "#version ".concat(builderRegistry.get(BetterCompilerTags.GLSL_VERSION).orElseThrow().glslVersion))
            );
            return false;
         } else if (version.equals("auto")) {
            content.set(
               content.concatLines()
                  .replaceAll(result.group(), "#version ".concat(CometRenderer.getRegistry().get(CometTags.GL_VERSION).orElseThrow().glslVersion))
            );
            return false;
         } else {
            return false;
         }
      }
   };
   private static final CompilerExtension extension = new CompilerExtension("better-compiler-version") {
      {
         this.registerRegexExtensions(VersionProcessor.regexExtension);
      }

      @Override
      public void processCompile(Registry shaderRegistry, Registry programRegistry) {
         if (!shaderRegistry.contains(VersionProcessor.FOUNDED_GLSL_VERSION) && programRegistry.contains(BetterCompilerTags.GLSL_VERSION)) {
            GlslContent content = shaderRegistry.get(CometTags.CONTENT).orElseThrow();
            content.set(
               "#version ".concat(programRegistry.get(BetterCompilerTags.GLSL_VERSION).orElseThrow().glslVersion).concat("\n\n").concat(content.concatLines())
            );
         }
      }
   };

   @Generated
   private VersionProcessor() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   @Generated
   public static CompilerExtension getExtension() {
      return extension;
   }
}
