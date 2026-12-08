package com.ferra13671.cometrenderer;

import com.ferra13671.cometrenderer.exceptions.impl.LoadGlslContentException;
import com.ferra13671.cometrenderer.glsl.GlProgramBuilder;
import com.ferra13671.cometrenderer.glsl.GlProgramSnippet;
import com.ferra13671.cometrenderer.glsl.compiler.GlslContent;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.glsl.shader.GlShaderBuilder;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.1")
public abstract class CometLoader<T> {
   @API(status = Status.MAINTAINED, since = "1.3")
   public GlProgramBuilder<T> createProgramBuilder(GlProgramSnippet... snippets) {
      return new GlProgramBuilder<>(this, snippets);
   }

   @API(status = Status.EXPERIMENTAL, since = "2.7")
   public GlShaderBuilder<T> createShaderBuilder() {
      return new GlShaderBuilder<>(this);
   }

   @API(status = Status.MAINTAINED, since = "1.8.2")
   public GlslFileEntry createGlslFileEntry(String name, T path) {
      return new GlslFileEntry(name, GlslContent.fromString(this.getContent(path)), "DEFAULT", new Registry());
   }

   @API(status = Status.MAINTAINED, since = "1.9")
   public String getContent(T path) {
      String content = null;

      try {
         content = this.load(path);
      } catch (Exception e) {
         CometRenderer.getExceptionManager().manageException(new LoadGlslContentException(e));
      }

      return content;
   }

   @API(status = Status.MAINTAINED, since = "1.9")
   public abstract String load(T var1) throws Exception;
}
