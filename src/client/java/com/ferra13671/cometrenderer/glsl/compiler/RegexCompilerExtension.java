package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.utils.tag.Registry;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "2.8")
public abstract class RegexCompilerExtension {
   private final Pattern pattern;

   public abstract boolean processMatch(MatchResult var1, GlslContent var2, Registry var3, Registry var4);

   @Generated
   public RegexCompilerExtension(Pattern pattern) {
      this.pattern = pattern;
   }

   @Generated
   public Pattern getPattern() {
      return this.pattern;
   }
}
