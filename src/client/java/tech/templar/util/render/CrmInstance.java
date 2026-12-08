package tech.templar.util.render;
import tech.templar.render.RenderBootstrap;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import java.util.function.Supplier;
import org.joml.Vector2f;

public class CrmInstance {
   public final Supplier<Integer> scaleGetter;

   public CrmInstance(Supplier<Integer> scaleGetter) {
      this.scaleGetter = scaleGetter;
   }

   public void setupUIMatrix() {
      RenderBootstrap.controller.setupUIMatrix(this.scaleGetter.get());
   }

   public void restoreUIMatrix() {
      RenderBootstrap.controller.restoreUIMatrix();
   }

   public Vector2f getScaledMousePos() {
      return RenderBootstrap.controller.getScaledMousePos(this.scaleGetter.get());
   }

   public void pushScissor(ScissorRect scissorRect) {
      CometRenderer.getScissorStack().push(RenderBootstrap.fixScissorRect(scissorRect, this.scaleGetter.get()));
   }
}
