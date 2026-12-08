package com.ferra13671.cometrenderer.glsl.shader;
import tech.templar.util.math.Geometry;
import tech.templar.util.render.Fragment;

import com.ferra13671.cometrenderer.utils.GLCapabilities;
import java.util.function.Supplier;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.1")
public enum ShaderType {
   Vertex("vertex", 35633, () -> true),
   Fragment("fragment", 35632, () -> true),
   Geometry("geometry", 36313, () -> true),
   TessellateEvaluation("tesselation", 36487, GLCapabilities::supportsTesselationShader),
   TessellateControl("tesselation", 36488, GLCapabilities::supportsTesselationShader),
   Compute("compute", 37305, GLCapabilities::supportsComputeShader);

   public final String name;
   public final int glId;
   public final Supplier<Boolean> supportConsumer;

   @Generated
   ShaderType(final String name, final int glId, final Supplier<Boolean> supportConsumer) {
      this.name = name;
      this.glId = glId;
      this.supportConsumer = supportConsumer;
   }
}
