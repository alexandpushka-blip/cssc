package tech.templar.render;
import tech.templar.base.setting.GlowLabel;
import tech.templar.util.math.Bounds;
import tech.templar.util.render.CrmRuntime;
import tech.templar.util.render.Program;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.joml.Vector2f;
import org.joml.Vector4f;

public final class Bloom implements AutoCloseable {
   public static final String VERTEX = "#version 330 core\nuniform vec2 ScreenSize;\nuniform vec4 Bounds;\nout vec2 cloudPoint;\nvoid main() {\n    vec2 p[6] = vec2[](vec2(0,0),vec2(1,0),vec2(1,1),\n                      vec2(0,0),vec2(1,1),vec2(0,1));\n    vec2 uv = p[gl_VertexID];\n    cloudPoint = (uv - 0.5) * Bounds.zw;\n    vec2 pixel = Bounds.xy + uv * Bounds.zw;\n    gl_Position = vec4(pixel / ScreenSize * vec2(2.0,-2.0) + vec2(-1.0,1.0), 0.0, 1.0);\n}\n";
   public static final String FRAGMENT = "#version 330 core\nuniform vec4 Tint;\nuniform vec4 CloudShape;\nin vec2 cloudPoint;\nout vec4 fragColor;\n\nfloat gaussianCdf(float value) {\n    float x = value * 0.7071067812;\n    float a = abs(x);\n    float t = 1.0 / (1.0 + 0.3275911 * a);\n    float polynomial = ((((1.061405429 * t - 1.453152027) * t\n                        + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t;\n    float erf = 1.0 - polynomial * exp(-a * a);\n    return 0.5 + 0.5 * sign(x) * erf;\n}\n\nvoid main() {\n    // Integrate a Gaussian over the rounded rectangle: this is the same\n    // filled roundRect + blur used by the first reference, without FBOs.\n    const float nodes[8] = float[](-0.9602898565, -0.7966664774, -0.5255324099, -0.1834346425,\n                                   0.1834346425,  0.5255324099,  0.7966664774,  0.9602898565);\n    const float weights[8] = float[](0.1012285363, 0.2223810345, 0.3137066459, 0.3626837834,\n                                    0.3626837834, 0.3137066459, 0.2223810345, 0.1012285363);\n    vec2 halfBox = CloudShape.xy;\n    float radius = CloudShape.z, sigma = CloudShape.w;\n    float light = 0.0;\n    for (int i = 0; i < 8; i++) {\n        float y = halfBox.y * nodes[i];\n        float cornerY = max(abs(y) - halfBox.y + radius, 0.0);\n        float span = halfBox.x - radius + sqrt(max(radius * radius - cornerY * cornerY, 0.0));\n        float horizontal = gaussianCdf((cloudPoint.x + span) / sigma)\n                         - gaussianCdf((cloudPoint.x - span) / sigma);\n        float dy = (cloudPoint.y - y) / sigma;\n        light += weights[i] * horizontal * exp(-0.5 * dy * dy);\n    }\n    light *= halfBox.y * 0.3989422804 / sigma;\n    vec2 tail = max(abs(cloudPoint) - halfBox, vec2(0.0)) / sigma;\n    light *= 1.0 - smoothstep(2.5, 3.0, max(tail.x, tail.y));\n    fragColor = vec4(Tint.rgb * (Tint.a * clamp(light, 0.0, 1.0)), 0.0);\n}\n";
   public Program program;
   public long frameGeneration;

   public void draw(List<GlowLabel> labels, float strength) {
      RenderTarget main = BlurAware.mc.gameRenderer.mainRenderTarget();
      if (main != null && main.width > 0 && main.height > 0) {
         int screenWidth = BlurAware.mc.getWindow().getWidth();
         int screenHeight = BlurAware.mc.getWindow().getHeight();
         if (screenWidth > 0 && screenHeight > 0) {
            CrmRuntime.flushHudDraws();
            if (this.program == null) {
               this.program = new Program(
                  RenderSystem.getDevice(),
                  "#version 330 core\nuniform vec2 ScreenSize;\nuniform vec4 Bounds;\nout vec2 cloudPoint;\nvoid main() {\n    vec2 p[6] = vec2[](vec2(0,0),vec2(1,0),vec2(1,1),\n                      vec2(0,0),vec2(1,1),vec2(0,1));\n    vec2 uv = p[gl_VertexID];\n    cloudPoint = (uv - 0.5) * Bounds.zw;\n    vec2 pixel = Bounds.xy + uv * Bounds.zw;\n    gl_Position = vec4(pixel / ScreenSize * vec2(2.0,-2.0) + vec2(-1.0,1.0), 0.0, 1.0);\n}\n",
                  "#version 330 core\nuniform vec4 Tint;\nuniform vec4 CloudShape;\nin vec2 cloudPoint;\nout vec4 fragColor;\n\nfloat gaussianCdf(float value) {\n    float x = value * 0.7071067812;\n    float a = abs(x);\n    float t = 1.0 / (1.0 + 0.3275911 * a);\n    float polynomial = ((((1.061405429 * t - 1.453152027) * t\n                        + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t;\n    float erf = 1.0 - polynomial * exp(-a * a);\n    return 0.5 + 0.5 * sign(x) * erf;\n}\n\nvoid main() {\n    // Integrate a Gaussian over the rounded rectangle: this is the same\n    // filled roundRect + blur used by the first reference, without FBOs.\n    const float nodes[8] = float[](-0.9602898565, -0.7966664774, -0.5255324099, -0.1834346425,\n                                   0.1834346425,  0.5255324099,  0.7966664774,  0.9602898565);\n    const float weights[8] = float[](0.1012285363, 0.2223810345, 0.3137066459, 0.3626837834,\n                                    0.3626837834, 0.3137066459, 0.2223810345, 0.1012285363);\n    vec2 halfBox = CloudShape.xy;\n    float radius = CloudShape.z, sigma = CloudShape.w;\n    float light = 0.0;\n    for (int i = 0; i < 8; i++) {\n        float y = halfBox.y * nodes[i];\n        float cornerY = max(abs(y) - halfBox.y + radius, 0.0);\n        float span = halfBox.x - radius + sqrt(max(radius * radius - cornerY * cornerY, 0.0));\n        float horizontal = gaussianCdf((cloudPoint.x + span) / sigma)\n                         - gaussianCdf((cloudPoint.x - span) / sigma);\n        float dy = (cloudPoint.y - y) / sigma;\n        light += weights[i] * horizontal * exp(-0.5 * dy * dy);\n    }\n    light *= halfBox.y * 0.3989422804 / sigma;\n    vec2 tail = max(abs(cloudPoint) - halfBox, vec2(0.0)) / sigma;\n    light *= 1.0 - smoothstep(2.5, 3.0, max(tail.x, tail.y));\n    fragColor = vec4(Tint.rgb * (Tint.a * clamp(light, 0.0, 1.0)), 0.0);\n}\n"
               );
            }

            BlendFunction blend = new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_COLOR, BlendFactor.ZERO, BlendFactor.ONE);
            RenderPipeline pipeline = this.program.pipeline(null, PrimitiveTopology.TRIANGLES, main.getColorTexture().getFormat(), blend, false, false, false);
            Vector2f screen = new Vector2f(screenWidth, screenHeight);
            GpuBufferSlice[] parameters = new GpuBufferSlice[labels.size()];
            int count = 0;
            long generation = ++this.frameGeneration;
            float gain = Math.clamp(strength, 0.25F, 2.0F) * 0.3F;

            for (GlowLabel label : labels) {
               float[] rgba = label.color().getColor();
               if (Float.isFinite(label.centerX())
                  && Float.isFinite(label.centerY())
                  && Float.isFinite(label.width())
                  && Float.isFinite(label.height())
                  && Float.isFinite(rgba[3])
                  && !(rgba[3] <= 0.0F)
                  && !(label.width() <= 0.0F)
                  && !(label.height() <= 0.0F)) {
                  float height = Math.max(8.0F, label.height());
                  float unit = Math.clamp(height / 21.0F, 0.65F, 1.25F);
                  float sigma = 10.0F * unit;
                  float boxHalfWidth = label.width() * 0.5F + 7.0F * unit;
                  float boxHalfHeight = label.height() * 0.5F + 4.0F * unit;
                  float radius = Math.min(9.0F * unit, Math.min(boxHalfWidth, boxHalfHeight));
                  float halfWidth = boxHalfWidth + 3.0F * sigma;
                  float halfHeight = boxHalfHeight + 3.0F * sigma;
                  parameters[count++] = this.program
                     .uploadHud(
                        Map.of(
                           "ScreenSize",
                           screen,
                           "Bounds",
                           new Vector4f(label.centerX() - halfWidth, label.centerY() - halfHeight, halfWidth * 2.0F, halfHeight * 2.0F),
                           "CloudShape",
                           new Vector4f(boxHalfWidth, boxHalfHeight, radius, sigma),
                           "Tint",
                           new Vector4f(rgba[0], rgba[1], rgba[2], Math.clamp(rgba[3], 0.0F, 1.0F) * gain)
                        ),
                        generation
                     );
               }
            }

            if (count != 0) {
               RenderPass pass = RenderSystem.getDevice()
                  .createCommandEncoder()
                  .createRenderPass(() -> "DamagePop soft text-area bloom", main.getColorTextureView(), Optional.empty());

               try {
                  pass.setPipeline(pipeline);

                  for (int i = 0; i < count; i++) {
                     pass.setUniform("CrmParameters", parameters[i]);
                     pass.draw(6, 1, 0, 0);
                  }
               } catch (Throwable throwable) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable localThrowable) {
                        throwable.addSuppressed(localThrowable);
                     }
                  }

                  throw throwable;
               }

               if (pass != null) {
                  pass.close();
               }
            }
         }
      }
   }

   @Override
   public void close() {
      if (this.program != null) {
         this.program.close();
         this.program = null;
      }
   }
}
