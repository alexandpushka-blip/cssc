package com.ferra13671.cometrenderer.scissor;

import java.util.Objects;
import java.util.Stack;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.1")
public class ScissorStack extends Stack<ScissorRect> {
   public ScissorRect push(ScissorRect rect) {
      ScissorRect scissorRect = rect;
      if (!this.isEmpty()) {
         scissorRect = Objects.requireNonNullElse(rect.intersection(this.peek()), new ScissorRect(0, 0, 0, 0));
      }

      return super.push(scissorRect);
   }
}
