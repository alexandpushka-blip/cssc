package tech.templar.neuro;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;

/** Append-only demonstrations, with recovery of interrupted writes and per-recording tick numbering. */
public final class NeuroCsv implements AutoCloseable {
   public static final String HEADER = "t,gcd,clean,yaw,pitch,dyaw,dpitch,has,tid,rx,ry,rz,bw,bh,dist,vis,on,atk,hp,ground,sprint";
   public record Target(int id, double rx, double ry, double rz, double width, double height, double distance, boolean visible, boolean on, double hp) { }
   private BufferedWriter writer;
   private String name;
   private long tick, rows;
   private int tail;
   private boolean measured;
   private double lastYaw, lastPitch;
   public void start(Path data, String value) throws IOException {
      if (writer != null) throw new IOException("Запись уже идёт; сначала .neuro stop");
      String next = NeuroStore.name(value);
      Files.createDirectories(data); Path file = data.resolve(next + ".csv"); repair(file);
      boolean empty = !Files.exists(file) || Files.size(file) == 0;
      writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      if (empty) { writer.write(HEADER); writer.newLine(); }
      name = next; tick = rows = 0; tail = 40; measured = false;
   }
   public static void repair(Path file) throws IOException {
      if (!Files.exists(file)) return;
      try (RandomAccessFile input = new RandomAccessFile(file.toFile(), "rw")) {
         long size = input.length(); if (size == 0) return;
         int count = (int)Math.min(8192, size); byte[] buffer = new byte[count];
         input.seek(size - count); input.readFully(buffer);
         if (buffer[count - 1] == '\n') return;
         for (int i = count - 1; i >= 0; i--) if (buffer[i] == '\n') { input.setLength(size - count + i + 1); return; }
         if (size <= 8192) input.setLength(0);
         else throw new IOException("В последних 8192 байтах нет конца строки; сохраните повреждённый CSV отдельно");
      }
   }
   public void sample(double yaw, double pitch, double gcd, boolean clean, Target target, boolean attack, boolean ground, boolean sprint) throws IOException {
      if (writer == null) return;
      double dyaw = measured ? NeuroMath.wrap(yaw - lastYaw) : 0;
      double dpitch = measured ? pitch - lastPitch : 0;
      measured = true; lastYaw = yaw; lastPitch = pitch;
      long t = tick++;
      if (target == null && tail >= 40) return;
      tail = target == null ? tail + 1 : 0;
      Target g = target == null ? new Target(-1, 0, 0, 0, 0, 0, -1, false, false, -1) : target;
      writer.write(String.format(Locale.ROOT,
         "%d,%.6f,%d,%.4f,%.4f,%.4f,%.4f,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%d,%d,%d,%.1f,%d,%d%n",
         t, gcd, clean ? 1 : 0, yaw, pitch, dyaw, dpitch, target == null ? 0 : 1, g.id,
         g.rx, g.ry, g.rz, g.width, g.height, g.distance, g.visible ? 1 : 0, g.on ? 1 : 0, attack ? 1 : 0,
         g.hp, ground ? 1 : 0, sprint ? 1 : 0));
      if (++rows % 256 == 0) writer.flush();
   }
   public boolean recording() { return writer != null; }
   public String name() { return name; }
   public long rows() { return rows; }
   public long tick() { return tick; }
   public void flush() throws IOException { if (writer != null) writer.flush(); }
   @Override public void close() throws IOException {
      if (writer != null) { BufferedWriter current = writer; writer = null; try { current.flush(); } finally { current.close(); } }
   }
   public static long rawRows(Path directory) throws IOException {
      if (!Files.isDirectory(directory)) return 0;
      long result = 0;
      try (var files = Files.list(directory)) {
         for (Path file : files.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".csv")).toList()) {
            try (var lines = Files.lines(file, StandardCharsets.UTF_8)) { result += Math.max(0, lines.count() - 1); }
            catch (IOException | UncheckedIOException ignored) { }
         }
      }
      return result;
   }
}
