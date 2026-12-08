package tech.templar.neuro;

import java.util.Random;
import static tech.templar.neuro.NeuroMath.*;

/** Stateful numerical aim policy. The caller supplies the target and current game angles once per tick. */
public final class NeuroPolicy {
   public record Frame(long targetId, long tick, Geometry geometry, double yaw, double pitch, double mouseStep, double multiplier) { }
   public record Delta(double yaw, double pitch, boolean on) { }
   private final Random random;
   private NeuroModel model;
   private double[] state;
   private long targetId = Long.MIN_VALUE, tick = Long.MIN_VALUE;
   private Geometry previous;
   private double errorYaw, errorPitch, olderYaw, olderPitch, lastYaw, lastPitch, priorYaw, priorPitch;
   private boolean on, attack;
   private int age = 20, freeze;
   public NeuroPolicy(NeuroModel model, Random random) { this.random = random; use(model); }
   public void use(NeuroModel next) { model = next; reset(); }
   public void reset() {
      state = model.state(); targetId = tick = Long.MIN_VALUE; previous = null;
      errorYaw = errorPitch = olderYaw = olderPitch = lastYaw = lastPitch = priorYaw = priorPitch = 0;
      on = attack = false; age = 20; freeze = 0;
   }
   public void attacked() { attack = true; }
   public double[] hiddenState() { return state.clone(); }
   public int freeze() { return freeze; }
   public int attackAge() { return age; }
   public Delta step(Frame frame) {
      if (frame.tick == tick && frame.targetId == targetId) return new Delta(0, 0, on);
      boolean pendingAttack = attack;
      if (frame.targetId != targetId || tick != Long.MIN_VALUE && frame.tick != tick + 1) {
         reset(); attack = pendingAttack; targetId = frame.targetId;
         previous = frame.geometry;
         errorYaw = olderYaw = wrap(previous.yaw() - frame.yaw);
         errorPitch = olderPitch = previous.pitch() - frame.pitch;
         on = Math.abs(errorYaw) <= previous.halfWidth() && Math.abs(errorPitch) <= previous.halfHeight();
      }
      Geometry g = frame.geometry;
      double[] x = features(errorYaw, errorPitch, olderYaw, olderPitch,
         wrap(g.yaw() - previous.yaw()), g.pitch() - previous.pitch(), lastYaw, lastPitch, priorYaw, priorPitch,
         g, on, age, freeze, model.freezeCut);
      double[] head = model.forward(x, state);
      boolean forced = freeze >= Math.min(12, model.freezeCut);
      double dy = 0, dp = 0;
      double ey = wrap(g.yaw() - frame.yaw), ep = g.pitch() - frame.pitch;
      if (forced || random.nextDouble() >= sigmoid(head[0])) {
         double[] weights = new double[model.mix]; double max = -Double.MAX_VALUE, sum = 0;
         for (int i = 0; i < model.mix; i++) max = Math.max(max, head[1 + 6 * i]);
         for (int i = 0; i < model.mix; i++) { weights[i] = Math.exp(head[1 + 6 * i] - max); sum += weights[i]; }
         double desired = model.desiredError(random.nextDouble(), 0.45), best = Double.POSITIVE_INFINITY;
         for (int candidate = 0; candidate < 4; candidate++) {
            double choice = random.nextDouble() * sum; int component = model.mix - 1;
            for (int i = 0; i < model.mix; i++) if ((choice -= weights[i]) <= 0) { component = i; break; }
            int p = 1 + 6 * component;
            double rho = 0.95 * Math.tanh(head[p + 5]), z1 = random.nextGaussian(), z2 = random.nextGaussian();
            double y = head[p + 1] + Math.exp(clamp(head[p + 3], -4, 1.5)) * 0.7 * z1;
            double v = head[p + 2] + Math.exp(clamp(head[p + 4], -4, 1.5)) * 0.7 * (rho * z1 + Math.sqrt(1 - rho * rho) * z2);
            double step = Math.max(1.0E-8, frame.mouseStep);
            y = Math.round(clamp(Math.sinh(clamp(y, -8, 8)), -model.yawLimit, model.yawLimit) * frame.multiplier / step) * step;
            v = Math.round(clamp(Math.sinh(clamp(v, -8, 8)), -model.pitchLimit, model.pitchLimit) * frame.multiplier / step) * step;
            double score = Math.abs(Math.hypot(wrap(ey - y) / g.halfWidth(), (ep - v) / g.halfHeight()) - desired);
            if (score < best) { best = score; dy = y; dp = v; }
         }
         if (forced && still(dy, dp)) {
            if (Math.abs(ey) >= Math.abs(ep)) dy = Math.copySign(frame.mouseStep, ey);
            else dp = Math.copySign(frame.mouseStep, ep);
         }
      }
      dp = clamp(frame.pitch + dp, -90, 90) - frame.pitch;
      freeze = still(dy, dp) ? Math.min(model.freezeCut, freeze + 1) : 0;
      olderYaw = errorYaw; olderPitch = errorPitch;
      errorYaw = wrap(g.yaw() - (frame.yaw + dy)); errorPitch = g.pitch() - (frame.pitch + dp);
      priorYaw = lastYaw; priorPitch = lastPitch; lastYaw = dy; lastPitch = dp;
      on = Math.abs(errorYaw) <= g.halfWidth() && Math.abs(errorPitch) <= g.halfHeight();
      age = attack ? 0 : Math.min(20, age + 1); attack = false;
      previous = g; tick = frame.tick;
      return new Delta(dy, dp, on);
   }
}
