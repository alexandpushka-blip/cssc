package tech.templar.neuro;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Own Python environment and a single asynchronous training process. Messages are marshalled by the supplied sink. */
public final class NeuroTrainer {
   private final NeuroStore store;
   private final Path runtime;
   private final Consumer<String> messages;
   private final Consumer<Runnable> mainThread;
   private final AtomicBoolean busy = new AtomicBoolean();
   private volatile String environment = "не проверена", progress = "ожидание", output = "—";
   public NeuroTrainer(NeuroStore store, Path runDirectory, Consumer<String> messages, Consumer<Runnable> mainThread) {
      this.store = store; runtime = runDirectory.resolve("Rockstar/runtime/python"); this.messages = messages; this.mainThread = mainThread;
   }
   public boolean busy() { return busy.get(); }
   public String status() { return "Среда: " + environment + "; обучение: " + (busy() ? progress : "свободно; " + progress) + "; файл: " + output; }
   public void train(String value, int epochs) throws IOException {
      String name = NeuroStore.name(value);
      if (epochs < 0 || epochs > 100000) throw new IOException("Эпохи: auto, 0 или положительное число до 100000");
      if (!busy.compareAndSet(false, true)) throw new IOException("Обучение уже запущено");
      output = store.directory.resolve(name + ".json").toString(); progress = "подготовка";
      Thread worker = new Thread(() -> {
         try {
            Path python = prepare();
            int code = run(List.of(python.toString(), "-u", "-B", "-", "--data", store.data.toString(), "--out", output,
               "--epochs", Integer.toString(epochs)), resource("neuro_train.py"), true);
            if (code == 0) {
               // Validate on the worker; apply selection and context invalidation on the game thread.
               NeuroModel.load(Path.of(output));
               mainThread.accept(() -> { try { store.select(name); messages.accept("Neuro: выбрана модель " + name); }
                  catch (IOException ex) { messages.accept("!! Не удалось выбрать модель: " + ex.getMessage()); } });
               progress = "завершено";
            } else if (code == 2) progress = "недостаточно пригодных данных";
            else { progress = "ошибка " + code; say("!! Python завершился с кодом " + code); }
         } catch (Exception ex) { progress = "ошибка"; say("!! Neuro: " + ex.getMessage()); }
         finally { busy.set(false); }
      }, "Neuro training");
      worker.setDaemon(true); worker.start();
   }
   private Path prepare() throws IOException, InterruptedException {
      boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
      Path python = runtime.resolve(windows ? "Scripts/python.exe" : "bin/python").toAbsolutePath();
      if (!Files.isRegularFile(python)) {
         environment = "создание"; Files.createDirectories(runtime.getParent());
         List<List<String>> choices = windows
            ? List.of(List.of("py", "-3", "-m", "venv", runtime.toString()), List.of("python", "-m", "venv", runtime.toString()))
            : List.of(List.of("python3", "-m", "venv", runtime.toString()));
         boolean made = false;
         for (List<String> command : choices) {
            try { if (run(command, null, false) == 0 && Files.isRegularFile(python)) { made = true; break; } }
            catch (IOException ex) { say("! " + ex.getMessage()); }
         }
         if (!made) throw new IOException("Установите Python 3.10+; среда ожидается в " + runtime);
      }
      environment = "проверка NumPy/PyTorch";
      if (run(List.of(python.toString(), "-B", "-c", "import numpy, torch; print('NumPy',numpy.__version__,'PyTorch',torch.__version__)"), null, false) != 0) {
         environment = "установка CPU PyTorch"; say("Neuro: установка NumPy и CPU PyTorch; игра продолжает работать");
         if (run(List.of(python.toString(), "-m", "pip", "install", "numpy", "torch", "--index-url", "https://download.pytorch.org/whl/cpu"), null, false) != 0)
            throw new IOException("Не удалось установить NumPy/PyTorch в " + runtime);
      }
      environment = "готова"; return python;
   }
   private int run(List<String> command, String source, boolean training) throws IOException, InterruptedException {
      ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
      builder.environment().put("PYTHONIOENCODING", "utf-8"); builder.environment().put("PYTHONUTF8", "1");
      builder.environment().put("PYTHONUNBUFFERED", "1"); builder.environment().put("PYTHONDONTWRITEBYTECODE", "1");
      Process process = builder.start();
      try {
         try (OutputStream stdin = process.getOutputStream()) { if (source != null) stdin.write(source.getBytes(StandardCharsets.UTF_8)); }
         try (BufferedReader reader = process.inputReader(StandardCharsets.UTF_8)) {
            String line; while ((line = reader.readLine()) != null) {
               if (training) progress = line; say(line);
            }
         }
         return process.waitFor();
      } finally { if (process.isAlive()) process.destroy(); }
   }
   private void say(String message) { mainThread.accept(() -> messages.accept(message)); }
   private static String resource(String name) throws IOException {
      try (InputStream input = NeuroTrainer.class.getResourceAsStream("/neuro/" + name)) {
         if (input == null) throw new IOException("Отсутствует ресурс " + name);
         return new String(input.readAllBytes(), StandardCharsets.UTF_8);
      }
   }
}
