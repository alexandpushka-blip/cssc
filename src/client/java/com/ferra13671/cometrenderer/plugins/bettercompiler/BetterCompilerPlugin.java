package com.ferra13671.cometrenderer.plugins.bettercompiler;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.plugins.bettercompiler.processors.AbstractMethodProcessor;
import com.ferra13671.cometrenderer.plugins.bettercompiler.processors.BlocksConvertProcessor;
import com.ferra13671.cometrenderer.plugins.bettercompiler.processors.ConstantProcessor;
import com.ferra13671.cometrenderer.plugins.bettercompiler.processors.ShaderLibraryProcessor;
import com.ferra13671.cometrenderer.plugins.bettercompiler.processors.VersionProcessor;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import java.util.HashMap;
import java.util.Optional;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "2.5")
public final class BetterCompilerPlugin {
   private static final Tag<HashMap<String, GlslFileEntry>> LIBRARIES_TAG = new Tag<>("shader-libraries");
   public static final String SHADER_LIBRARY_GLSL_FILE_ENTRY = "SHADER_LIB";

   public static void init() {
      CometRenderer.getRegistry().setImmutable(LIBRARIES_TAG, new HashMap<>());
      CometCompiler.addExtensions(
         new CompilerExtension("better-compiler-main") {
            @Override
            public void onCreateGlslBuilder(Registry builderRegistry) {
               builderRegistry.setImmutable(BetterCompilerTags.PROGRAM_INFO, new BetterCompilerProgramInfo());
            }
         },
         VersionProcessor.getExtension(),
         ConstantProcessor.getExtension(),
         AbstractMethodProcessor.getExtension(),
         ShaderLibraryProcessor.getExtension(),
         BlocksConvertProcessor.getExtension()
      );
   }

   public static void registerShaderLibraries(@NonNull GlslFileEntry... fileEntries) {
      if (fileEntries == null) {
         throw new NullPointerException("fileEntries is marked non-null but is null");
      }

      for (GlslFileEntry fileEntry : fileEntries) {
         if (!fileEntry.getType().equals("SHADER_LIB")) {
            throw new IllegalStateException(
               String.format("Encountered a GlslFileEntry of type '%s' when '%s' was expected.", fileEntry.getType(), "SHADER_LIB")
            );
         }

         CometRenderer.getRegistry().get(LIBRARIES_TAG).orElseThrow().put(fileEntry.getName(), fileEntry);
      }
   }

   public static void unregisterShaderLibraries(@NonNull GlslFileEntry... fileEntries) {
      if (fileEntries == null) {
         throw new NullPointerException("fileEntries is marked non-null but is null");
      }

      for (GlslFileEntry fileEntry : fileEntries) {
         if (!fileEntry.getType().equals("SHADER_LIB")) {
            throw new IllegalStateException(
               String.format("Encountered a GlslFileEntry of type '%s' when '%s' was expected.", fileEntry.getType(), "SHADER_LIB")
            );
         }

         CometRenderer.getRegistry().get(LIBRARIES_TAG).orElseThrow().remove(fileEntry.getName());
      }
   }

   public static void unregisterShaderLibraries(@NonNull String... names) {
      if (names == null) {
         throw new NullPointerException("names is marked non-null but is null");
      }

      for (String name : names) {
         CometRenderer.getRegistry().get(LIBRARIES_TAG).orElseThrow().remove(name);
      }
   }

   public static Optional<GlslFileEntry> getShaderLibrary(@NonNull String name) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      } else {
         return Optional.ofNullable(CometRenderer.getRegistry().get(LIBRARIES_TAG).orElseThrow().get(name));
      }
   }

   @Generated
   private BetterCompilerPlugin() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
