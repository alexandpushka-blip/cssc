package com.ferra13671.cometrenderer.plugins.bettercompiler.processors;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.exceptions.impl.DoubleUniformAdditionException;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.compiler.GlslContent;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.glsl.compiler.RegexCompilerExtension;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.plugins.bettercompiler.BetterCompilerPlugin;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "2.5")
public final class ShaderLibraryProcessor {
   public static final Tag<List<String>> INCLUDED_LIBRARIES = new Tag<>("included-libraries");
   public static final Tag<Boolean> SINGLE_INCLUDE_ONLY = new Tag<>("single-include-only");
   static final RegexCompilerExtension regexExtension = new RegexCompilerExtension(Pattern.compile("^\\h*#include\\h*<(?<libs>[^<>]*)>", 8)) {
      @Override
      public boolean processMatch(MatchResult result, GlslContent content, Registry glslFileRegistry, Registry builderRegistry) {
         List<String> includedLibraries = glslFileRegistry.computeIfAbsent(ShaderLibraryProcessor.INCLUDED_LIBRARIES, new ArrayList<>(), true);
         Map<String, UniformType<?>> uniforms = builderRegistry.computeIfAbsent(CometTags.UNIFORMS, new HashMap<>(), true);
         String libsLine = result.group("libs").strip();
         if (libsLine.isEmpty()) {
            CometRenderer.getLogger()
               .error(String.format("[better-compiler] Found empty #version directive. [%s]", glslFileRegistry.get(CometTags.NAME).orElseThrow()));
            return false;
         }

         String[] libs = libsLine.split(",");
         StringBuilder libsContent = new StringBuilder();

         for (String l : libs) {
            String lib = l.strip();
            Optional<GlslFileEntry> shaderLibOpt = BetterCompilerPlugin.getShaderLibrary(lib);
            if (shaderLibOpt.isEmpty()) {
               CometRenderer.getLogger()
                  .error(
                     String.format(
                        "[better-compiler] Found #include directive with unknown library '%s'. [%s]", lib, glslFileRegistry.get(CometTags.NAME).orElseThrow()
                     )
                  );
            } else {
               GlslFileEntry shaderLib = shaderLibOpt.get();
               if (shaderLib.getRegistry().get(ShaderLibraryProcessor.SINGLE_INCLUDE_ONLY).orElseThrow() && includedLibraries.contains(shaderLib.getName())) {
                  CometRenderer.getLogger()
                     .warn(
                        String.format(
                           "[better-compiler] Shader library '%s' cannot be re-included because it is prohibited by the library itself. [%s]",
                           lib,
                           glslFileRegistry.get(CometTags.NAME).orElseThrow()
                        )
                     );
               } else {
                  libsContent.append(shaderLib.getContent().concatLines()).append('\n');
                  shaderLib.getRegistry().get(CometTags.UNIFORMS).orElseThrow().forEach((s1, uniformType) -> {
                     if (uniforms.containsKey(s1)) {
                        CometRenderer.getExceptionManager().manageException(new DoubleUniformAdditionException(s1));
                     }

                     uniforms.put(s1, (UniformType<?>)uniformType);
                  });
                  includedLibraries.add(shaderLib.getName());
               }
            }
         }

         if (!libsContent.isEmpty()) {
            content.set(content.concatLines().replace(result.group(), libsContent.toString()));
            return true;
         } else {
            return false;
         }
      }
   };
   private static final CompilerExtension extension = new CompilerExtension("better-compiler-shader-library") {
      {
         this.registerRegexExtensions(ShaderLibraryProcessor.regexExtension);
      }
   };

   @Generated
   private ShaderLibraryProcessor() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   @Generated
   public static CompilerExtension getExtension() {
      return extension;
   }
}
