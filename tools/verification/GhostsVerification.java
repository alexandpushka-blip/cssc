import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import tech.templar.render.GhostsRenderer;
import tech.templar.render.GhostsRenderer.Sample;

public final class GhostsVerification {
   public static void main(String[] args) throws Exception {
      Sample head = new Sample();
      Sample tail = new Sample();
      Sample previous = new Sample();
      Sample repeated = new Sample();
      double[] verticalRanges = new double[GhostsRenderer.COUNT];
      int samples = 0;
      for (int ghost = 0; ghost < GhostsRenderer.COUNT; ghost++) {
         double low = Double.POSITIVE_INFINITY, high = Double.NEGATIVE_INFINITY;
         for (int frame = 0; frame <= 240; frame++) {
            double seconds = frame / 240.0 * GhostsRenderer.PERIOD_SECONDS;
            GhostsRenderer.sample(ghost, seconds, 0, 0.6F, 1.8F, 0.6F, 1, head);
            low = Math.min(low, head.y); high = Math.max(high, head.y);
            GhostsRenderer.sample(ghost, seconds + GhostsRenderer.PERIOD_SECONDS, 0, 0.6F, 1.8F, 0.6F, 1, repeated);
            require(distance(head, repeated) < 1.0E-5, "Discontinuous phase wrap");
            float previousSize = Float.POSITIVE_INFINITY, previousOpacity = Float.POSITIVE_INFINITY;
            for (int step = 0; step < GhostsRenderer.SAMPLES; step++) {
               float along = (float)Math.pow(step / (double)(GhostsRenderer.SAMPLES - 1), 1.25);
               GhostsRenderer.sample(ghost, seconds, along, 0.6F, 1.8F, 0.6F, 1, tail);
               require(Float.isFinite(tail.x + tail.y + tail.z + tail.halfSize + tail.opacity), "Non-finite geometry");
               require(tail.halfSize <= previousSize && tail.opacity <= previousOpacity, "Trail grows toward the end");
               require(Math.abs(tail.x) < 0.85 && Math.abs(tail.y) < 1.0 && Math.abs(tail.z) < 0.13, "Trail detached from torso");
               if (step > 0 && tail.opacity > 0.03F) {
                  require(distance(previous, tail) < (previous.halfSize + tail.halfSize) * 1.7,
                     "Gap between adjacent glow sprites");
               }
               // Every tail point must follow the head's past route, including counter-rotating streams.
               double delay = GhostsRenderer.TAIL_ARC * along / (Math.PI * 2.0) * GhostsRenderer.PERIOD_SECONDS;
               GhostsRenderer.sample(ghost, seconds - delay, 0, 0.6F, 1.8F, 0.6F, 1, repeated);
               require(distance(tail, repeated) < 1.0E-5, "Tail leads the head or takes a different route");
               GhostsRenderer.sample(ghost, seconds, along, 0.6F, 1.8F, 0.6F, 0, repeated);
               require(repeated.halfSize == 0 && repeated.opacity == 0, "Hidden ghosts remain visible");
               GhostsRenderer.sample(ghost, seconds, along, 0.6F, 1.8F, 0.6F, 0.4F, repeated);
               require(distance(tail, repeated) < 1.0E-6, "Fading freezes or moves the path");
               require(Math.abs(repeated.halfSize - tail.halfSize * 0.4F) < 1.0E-6
                  && Math.abs(repeated.opacity - tail.opacity * 0.4F) < 1.0E-6, "Fade does not shrink and dim together");
               previous.x = tail.x; previous.y = tail.y; previous.z = tail.z;
               previous.halfSize = tail.halfSize;
               previousSize = tail.halfSize; previousOpacity = tail.opacity;
               samples++;
            }
            require(tail.opacity == 0 && head.halfSize > tail.halfSize * 20, "Trail has a hard or oversized ending");
         }
         verticalRanges[ghost] = high - low;
      }
      require(verticalRanges[0] < verticalRanges[1] && verticalRanges[1] < verticalRanges[2]
         && verticalRanges[2] < verticalRanges[3], "Streams do not have distinct vertical reaches");
      require(GhostsRenderer.TAIL_ARC > Math.PI * 2.0 / 3.0, "Trail spans less than a third of a turn");
      require(GhostsRenderer.COUNT * GhostsRenderer.SAMPLES * 2 < 8192, "Glow batch overflows");
      preview();
      System.out.println("PASS: " + samples + " samples; continuous 1.18s loop, four vertical reaches, trailing direction, taper, sprite overlap and fade");
   }

   private static double distance(Sample a, Sample b) {
      return Math.sqrt((a.x-b.x)*(a.x-b.x) + (a.y-b.y)*(a.y-b.y) + (a.z-b.z)*(a.z-b.z));
   }

   private static void preview() throws Exception {
      BufferedImage glow = ImageIO.read(Path.of("src/client/resources/assets/crm/textures/particle/bloom.png").toFile());
      int panel = 320;
      BufferedImage sheet = new BufferedImage(panel * 4, panel * 2, BufferedImage.TYPE_INT_RGB);
      Sample point = new Sample();
      for (int frame = 0; frame < 8; frame++) {
         float[] pixels = new float[panel * panel * 3];
         for (int y = 48; y < 272; y++) for (int x = 126; x < 194; x++) {
            int offset = (y * panel + x) * 3;
            pixels[offset] = 0.035F; pixels[offset + 1] = 0.04F; pixels[offset + 2] = 0.055F;
         }
         for (int ghost = 0; ghost < GhostsRenderer.COUNT; ghost++) {
            for (int step = GhostsRenderer.SAMPLES - 1; step >= 0; step--) {
               float along = (float)Math.pow(step / (double)(GhostsRenderer.SAMPLES - 1), 1.25);
               GhostsRenderer.sample(ghost, frame / 8.0 * GhostsRenderer.PERIOD_SECONDS, along, 0.6F, 1.8F, 0.6F, 1, point);
               sprite(pixels, panel, glow, point.x, point.y, point.halfSize * 1.7F, point.opacity * 0.065F, 0);
               sprite(pixels, panel, glow, point.x, point.y, point.halfSize * 0.62F, point.opacity * 0.22F, point.coreLightness);
            }
         }
         for (int y = 0; y < panel; y++) for (int x = 0; x < panel; x++) {
            int offset = (y * panel + x) * 3;
            int r = (int)(Math.min(1, pixels[offset]) * 255);
            int g = (int)(Math.min(1, pixels[offset + 1]) * 255);
            int b = (int)(Math.min(1, pixels[offset + 2]) * 255);
            sheet.setRGB(frame % 4 * panel + x, frame / 4 * panel + y, r << 16 | g << 8 | b);
         }
      }
      Path output = Path.of("build/visual-verification/ghosts-preview.png");
      Files.createDirectories(output.getParent()); ImageIO.write(sheet, "PNG", output.toFile());
   }

   private static void sprite(float[] pixels, int panel, BufferedImage glow, float x, float y, float half, float opacity, float lightness) {
      float centerX = panel * 0.5F + x * 110, centerY = panel * 0.5F - y * 110, radius = half * 110;
      if (radius <= 0 || opacity <= 0) return;
      float[] theme = {0x72 / 255.0F, 0xC8 / 255.0F, 0xEA / 255.0F};
      for (int py = Math.max(0, (int)(centerY-radius)); py < Math.min(panel, (int)Math.ceil(centerY+radius)); py++) {
         for (int px = Math.max(0, (int)(centerX-radius)); px < Math.min(panel, (int)Math.ceil(centerX+radius)); px++) {
            int tx = Math.clamp((int)((px + 0.5F-centerX+radius)/(radius*2) * glow.getWidth()), 0, glow.getWidth()-1);
            int ty = Math.clamp((int)((py + 0.5F-centerY+radius)/(radius*2) * glow.getHeight()), 0, glow.getHeight()-1);
            float alpha = (glow.getRGB(tx, ty) >>> 24) / 255.0F * ((int)(opacity*255) / 255.0F);
            for (int channel = 0; channel < 3; channel++) pixels[(py*panel+px)*3+channel] += (theme[channel] + (1-theme[channel])*lightness)*alpha;
         }
      }
   }

   private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
