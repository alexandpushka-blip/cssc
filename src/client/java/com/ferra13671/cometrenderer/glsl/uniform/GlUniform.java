package com.ferra13671.cometrenderer.glsl.uniform;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.1")
public abstract class GlUniform {
   @NonNull
   protected final String name;
   @API(status = Status.INTERNAL)
   protected final int location;
   @API(status = Status.INTERNAL)
   @NonNull
   protected final GlProgram program;

   @API(status = Status.INTERNAL)
   public abstract void upload();

   @NonNull
   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public int getLocation() {
      return this.location;
   }

   @NonNull
   @Generated
   public GlProgram getProgram() {
      return this.program;
   }

   @Generated
   public GlUniform(@NonNull String name, int location, @NonNull GlProgram program) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      }

      if (program == null) {
         throw new NullPointerException("program is marked non-null but is null");
      }

      this.name = name;
      this.location = location;
      this.program = program;
   }
}
