package com.ferra13671.cometrenderer.glsl.compiler;

import java.util.Arrays;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "2.5")
public class GlslContent {
   private String[] lines;

   public GlslContent(GlslContent content) {
      this(Arrays.copyOf(content.lines, content.lines.length));
   }

   public String concatLines() {
      return String.join("\n", this.lines);
   }

   public void set(String content) {
      this.setLines(content.split("\n"));
   }

   public static GlslContent fromString(String string) {
      return new GlslContent(string.split("\n"));
   }

   @Generated
   public GlslContent(String[] lines) {
      this.lines = lines;
   }

   @Generated
   public String[] getLines() {
      return this.lines;
   }

   @Generated
   public void setLines(String[] lines) {
      this.lines = lines;
   }
}
