package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.utils.tag.Registry;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "1.9")
public class CompilerExtension {
   private final String name;
   private final Set<RegexCompilerExtension> regexExtensions = new HashSet<>();

   public void processCompile(Registry shaderRegistry, Registry programRegistry) {
   }

   public void onCreateGlslBuilder(Registry builderRegistry) {
   }

   protected void registerRegexExtensions(RegexCompilerExtension... extensions) {
      this.regexExtensions.addAll(List.of(extensions));
   }

   public Set<RegexCompilerExtension> getRegexExtensions() {
      return Collections.unmodifiableSet(this.regexExtensions);
   }

   @Generated
   public CompilerExtension(String name) {
      this.name = name;
   }

   @Generated
   public String getName() {
      return this.name;
   }
}
