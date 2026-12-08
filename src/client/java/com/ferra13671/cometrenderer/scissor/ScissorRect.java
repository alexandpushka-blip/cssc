package com.ferra13671.cometrenderer.scissor;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.1")
public record ScissorRect(int x, int y, int width, int height) {
   public void bind() {
   }

   @API(status = Status.INTERNAL)
   public ScissorRect intersection(ScissorRect other) {
      int x1 = Math.max(this.x, other.x);
      int y1 = Math.max(this.y, other.y);
      int x2 = Math.min(this.x + this.width, other.x + other.width);
      int y2 = Math.min(this.y + this.height, other.y + other.height);
      return x1 < x2 && y1 < y2 ? new ScissorRect(x1, y1, x2 - x1, y2 - y1) : null;
   }
}
