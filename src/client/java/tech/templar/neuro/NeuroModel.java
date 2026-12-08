package tech.templar.neuro;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;

/** Immutable PyTorch GRU (reset/update/candidate) and mixture head; no Minecraft dependencies. */
public final class NeuroModel {
   public final int hidden, mix, freezeCut;
   public final double yawLimit, pitchLimit, knob;
   private final double[][] wi, wh, ow;
   private final double[] bi, bh, ob, error;

   private NeuroModel(JsonObject root) {
      require("gru".equals(text(root, "kind")), "kind должен быть gru");
      require(integer(root, "features") == 17, "Нужны 17 признаков");
      require("sinh".equals(text(root, "squash")) && "deg".equals(text(root, "units")), "Нужны sinh и единицы deg");
      if (root.has("featureOrder")) {
         JsonArray order = root.getAsJsonArray("featureOrder");
         require(order.size() == 17, "Неверный порядок признаков");
         for (int i = 0; i < 17; i++) require(NeuroMath.FEATURE_ORDER[i].equals(order.get(i).getAsString()), "Неверный признак " + i);
      }
      hidden = integer(root, "hidden"); mix = integer(root, "mix"); freezeCut = integer(root, "freezeCut");
      require(hidden >= 1 && hidden <= 512 && mix >= 1 && mix <= 32 && freezeCut >= 1 && freezeCut <= 10000, "Недопустимые hidden/mix/freezeCut");
      double[] limits = vector(root.get("limits"), 2, "limits");
      yawLimit = limits[0]; pitchLimit = limits[1];
      require(yawLimit > 0 && yawLimit <= 179 && pitchLimit > 0 && pitchLimit <= 90, "Недопустимые пределы движения");
      knob = number(root.get("knob"));
      JsonObject gru = root.getAsJsonObject("gru"), out = root.getAsJsonObject("out");
      wi = matrix(gru.get("wi"), 3 * hidden, 17, "gru.wi");
      wh = matrix(gru.get("wh"), 3 * hidden, hidden, "gru.wh");
      bi = vector(gru.get("bi"), 3 * hidden, "gru.bi");
      bh = vector(gru.get("bh"), 3 * hidden, "gru.bh");
      ow = matrix(out.get("w"), 1 + 6 * mix, hidden, "out.w");
      ob = vector(out.get("b"), 1 + 6 * mix, "out.b");
      JsonArray errors = root.getAsJsonArray("error");
      require(errors.size() == 0 || errors.size() == 65, "error должна содержать 0 или 65 квантилей");
      error = vector(errors, errors.size(), "error");
      for (int i = 0; i < error.length; i++) require(error[i] >= 0 && (i == 0 || error[i] >= error[i - 1]), "Неверные квантили error");
   }
   public static NeuroModel load(Path path) throws IOException {
      if (Files.size(path) > 32_000_000) throw new IOException("Модель слишком большая");
      try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
         return new NeuroModel(JsonParser.parseReader(reader).getAsJsonObject());
      } catch (RuntimeException ex) { throw new IOException("Некорректная модель: " + ex.getMessage(), ex); }
   }
   public double[] state() { return new double[hidden]; }
   public double[] forward(double[] x, double[] state) {
      require(x.length == 17 && state.length == hidden, "Размер входа/памяти не соответствует модели");
      for (double v : x) require(Double.isFinite(v), "Неконечный вход");
      for (double v : state) require(Double.isFinite(v), "Неконечная память");
      double[] a = affine(wi, x, bi), b = affine(wh, state, bh), next = new double[hidden];
      for (int i = 0; i < hidden; i++) {
         double r = NeuroMath.sigmoid(a[i] + b[i]);
         double z = NeuroMath.sigmoid(a[hidden + i] + b[hidden + i]);
         double n = Math.tanh(a[2 * hidden + i] + r * b[2 * hidden + i]);
         next[i] = (1.0 - z) * n + z * state[i];
      }
      System.arraycopy(next, 0, state, 0, hidden);
      double[] head = affine(ow, state, ob);
      for (double v : head) require(Double.isFinite(v), "Переполнение вычислений модели");
      return head;
   }
   public double desiredError(double quantile, double scale) {
      if (error.length == 0) return 0;
      double position = NeuroMath.clamp(quantile, 0, 1) * (error.length - 1);
      int lo = (int)position, hi = Math.min(error.length - 1, lo + 1);
      return (error[lo] + (error[hi] - error[lo]) * (position - lo)) * scale;
   }
   public int parameterCount() { return 3 * hidden * (17 + hidden + 2) + (1 + 6 * mix) * (hidden + 1); }
   private static double[] affine(double[][] w, double[] x, double[] bias) {
      double[] result = Arrays.copyOf(bias, bias.length);
      for (int i = 0; i < result.length; i++) for (int j = 0; j < x.length; j++) result[i] += w[i][j] * x[j];
      return result;
   }
   private static double[][] matrix(JsonElement element, int rows, int cols, String name) {
      JsonArray array = element.getAsJsonArray(); require(array.size() == rows, name + ": число строк");
      double[][] result = new double[rows][];
      for (int i = 0; i < rows; i++) result[i] = vector(array.get(i), cols, name);
      return result;
   }
   private static double[] vector(JsonElement element, int size, String name) {
      JsonArray array = element.getAsJsonArray(); require(array.size() == size, name + ": размер");
      double[] result = new double[size];
      for (int i = 0; i < size; i++) result[i] = number(array.get(i));
      return result;
   }
   private static double number(JsonElement value) {
      require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber(), "Ожидалось число");
      double number = value.getAsDouble(); require(Double.isFinite(number), "Неконечное число"); return number;
   }
   private static int integer(JsonObject root, String key) {
      double value = number(root.get(key)); require(value == Math.rint(value), "Нецелое " + key); return (int)value;
   }
   private static String text(JsonObject root, String key) { return root.get(key).getAsString(); }
   private static void require(boolean condition, String reason) { if (!condition) throw new IllegalArgumentException(reason); }
}
