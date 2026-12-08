package com.ferra13671.cometrenderer.plugins.bettercompiler;

import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "2.5")
public final class BetterCompilerTags {
   public static final Tag<GLVersion> GLSL_VERSION = new Tag<>("glsl-version");
   public static final Tag<BetterCompilerProgramInfo> PROGRAM_INFO = new Tag<>("better-compiler-program-info");

   @Generated
   private BetterCompilerTags() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
