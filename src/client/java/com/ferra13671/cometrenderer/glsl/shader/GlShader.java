package com.ferra13671.cometrenderer.glsl.shader;

import com.ferra13671.cometrenderer.glsl.compiler.GlslContent;
import com.ferra13671.cometrenderer.utils.Compilable;
import com.ferra13671.cometrenderer.utils.compile.CompileResult;
import com.ferra13671.cometrenderer.utils.compile.CompileStatus;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import java.io.Closeable;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import tech.templar.util.render.CrmRuntime;

@API(status = Status.MAINTAINED, since = "2.7")
public class GlShader implements Compilable, Closeable {
   private final String name;
   private final ShaderType shaderType;
   private final Registry registry;
   private int id;
   private GlslContent content = null;
   private CompileResult compileResult = null;

   @API(status = Status.INTERNAL)
   public GlShader(String name, ShaderType shaderType, Registry registry) {
      this.name = name;
      this.shaderType = shaderType;
      this.registry = registry;
      this.id = CrmRuntime.nextId();
   }

   @API(status = Status.INTERNAL)
   public void setContent(GlslContent content) {
      this.content = content;
      this.compileResult = null;
   }

   @API(status = Status.INTERNAL)
   public void compile() {
      if (this.compileResult == null) {
         this.compileResult = new CompileResult(CompileStatus.SUCCESSFUL, "");
      }
   }

   @API(status = Status.INTERNAL)
   @Override
   public void close() {
      this.id = -1;
      this.compileResult = null;
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public ShaderType getShaderType() {
      return this.shaderType;
   }

   @Generated
   public Registry getRegistry() {
      return this.registry;
   }

   @Generated
   public int getId() {
      return this.id;
   }

   @Generated
   public GlslContent getContent() {
      return this.content;
   }

   @Generated
   @Override
   public CompileResult getCompileResult() {
      return this.compileResult;
   }
}
