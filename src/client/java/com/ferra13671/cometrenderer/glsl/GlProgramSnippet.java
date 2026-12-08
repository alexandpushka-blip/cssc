package com.ferra13671.cometrenderer.glsl;

import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "1.1")
public record GlProgramSnippet(Registry registry) {
   @API(status = Status.INTERNAL)
   public <T> void applyTo(GlProgramBuilder<T> builder) {
      this.registry.forEachTags(tag -> this.processTag(tag, builder));
   }

   private <S, T> void processTag(Tag<T> tag, GlProgramBuilder<S> builder) {
      T tagValue = this.registry.get(tag).orElseThrow();
      if (tag == CometTags.NAME) {
         builder.name(CometTags.NAME.map(tagValue));
      } else if (tag == CometTags.SHADERS) {
         CometTags.SHADERS.map(tagValue).forEach((type, glslFileEntry) -> builder.shader(glslFileEntry, type));
      } else if (tag == CometTags.UNIFORMS) {
         CometTags.UNIFORMS.map(tagValue).forEach(builder::uniform);
      } else {
         builder.tag(tag, tagValue);
      }
   }
}
