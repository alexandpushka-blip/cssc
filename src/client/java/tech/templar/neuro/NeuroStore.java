package tech.templar.neuro;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

/** One cached immutable model; selecting any file invalidates all policy contexts through generation. */
public final class NeuroStore {
   public final Path directory, data;
   private String active = "my_neuro";
   private NeuroModel cached;
   private long generation;
   public NeuroStore(Path runDirectory) throws IOException {
      directory = runDirectory.resolve("Rockstar/neuro"); data = directory.resolve("data"); Files.createDirectories(data);
      Path selection = directory.resolve("active.txt");
      if (Files.isRegularFile(selection)) {
         try { active = name(Files.readString(selection, StandardCharsets.UTF_8).trim()); } catch (IllegalArgumentException ignored) { }
      }
   }
   public static String name(String name) {
      if (name.endsWith(".json")) name = name.substring(0, name.length() - 5);
      if (!name.matches("[\\p{L}\\p{N}_-]{1,64}")) throw new IllegalArgumentException("Имя: 1–64 буквы, цифры, _ или -");
      return name;
   }
   public synchronized String active() { return active; }
   public synchronized long generation() { return generation; }
   public synchronized NeuroModel model() throws IOException {
      if (cached == null) cached = NeuroModel.load(directory.resolve(active + ".json"));
      return cached;
   }
   public synchronized void select(String value) throws IOException {
      String next = name(value); NeuroModel checked = NeuroModel.load(directory.resolve(next + ".json"));
      Path temporary = directory.resolve("active.txt.tmp"); Files.writeString(temporary, next + "\n", StandardCharsets.UTF_8);
      try { Files.move(temporary, directory.resolve("active.txt"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
      catch (AtomicMoveNotSupportedException ex) { Files.move(temporary, directory.resolve("active.txt"), StandardCopyOption.REPLACE_EXISTING); }
      cached = checked; active = next; generation++;
   }
   public List<String> list() throws IOException {
      try (var stream = Files.list(directory)) {
         return stream.filter(p -> p.getFileName().toString().endsWith(".json")).map(p -> p.getFileName().toString()).sorted().toList();
      }
   }
}
