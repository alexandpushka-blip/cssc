package tech.templar.auth;
import tech.templar.util.text.ClientText;
import tech.templar.ui.Windows;
import tech.templar.util.io.FileUtil;
import tech.templar.util.cache.Saved;
import tech.templar.util.player.SwitchToOfflineUtil;
import tech.templar.world.Path;

import java.nio.file.Files;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import tech.templar.Templar;

public final class Login {
   public static final java.nio.file.Path CLIENT_ID = java.nio.file.Path.of("Templar", "microsoft-client-id.txt");
   public static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Templar Microsoft login");
      t.setDaemon(true);
      return t;
   });
   public final AtomicInteger generation = new AtomicInteger();
   public Future<?> pending;
   public volatile AuthFeedbackState state = new AuthFeedbackState(false, "", null);

   public AuthFeedbackState state() {
      return this.state;
   }

   public String clientId() {
      String configured = System.getProperty("templar.microsoftClientId", "").trim();
      if (!configured.isEmpty()) {
         return configured;
      }

      try {
         return Files.size(CLIENT_ID) <= 64L ? Files.readString(CLIENT_ID).trim() : "";
      } catch (Exception exception) {
         return "";
      }
   }

   public synchronized void cancel() {
      this.generation.incrementAndGet();
      if (this.pending != null) {
         this.pending.cancel(true);
      }

      this.state = new AuthFeedbackState(false, "", null);
   }

   public synchronized void publish(int request, AuthFeedbackState next) {
      if (request == this.generation.get()) {
         this.state = next;
      }
   }

   public void login(String clientId, Runnable done) {
      if (!this.state.busy()) {
         try {
            Flow.validateClientId(clientId);
         } catch (AuthException e) {
            this.state = new AuthFeedbackState(false, e.getMessage(), null);
            return;
         }

         this.run(clientId, null, null, done);
      }
   }

   public void activate(String name, Runnable done) {
      if (!this.state.busy()) {
         Alts selected = Templar.getInstance().getAltManager().getAlts().stream().filter(alt -> alt.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
         if (selected != null && !selected.getMicrosoftId().isBlank()) {
            this.run(null, selected.getMicrosoftId(), null, done);
         } else {
            this.state = new AuthFeedbackState(false, ClientText.label("Сохранённый вход не найден. Выполни вход Microsoft заново."), null);
         }
      }
   }

   public void cookies(String clientId, java.nio.file.Path file, Runnable done) {
      if (!this.state.busy()) {
         try {
            Flow.validateClientId(clientId);
         } catch (AuthException e) {
            this.state = new AuthFeedbackState(false, e.getMessage(), null);
            return;
         }

         this.run(clientId, null, file, done);
      }
   }

   public void run(String clientId, String savedName, java.nio.file.Path cookieFile, Runnable done) {
      int request = this.generation.incrementAndGet();
      this.state = new AuthFeedbackState(true, ClientText.label("Подключение к Microsoft…"), null);
      this.pending = WORKER.submit(
         () -> {
            try {
               Flow flow = new Flow();
               Consumer<String> progress = text -> this.publish(request, new AuthFeedbackState(true, text, null));
               Account account;
               if (cookieFile != null) {
                  account = flow.loginCookies(clientId, cookieFile, progress, () -> request != this.generation.get());
               } else if (savedName == null) {
                  account = flow.login(
                     clientId,
                     code -> this.publish(request, new AuthFeedbackState(true, ClientText.label("Войди на странице Microsoft и введи код"), code)),
                     progress,
                     () -> request != this.generation.get()
                  );
               } else {
                  Saved saved = FileUtil.load(savedName);
                  account = flow.refresh(saved.clientId, saved.refreshToken, progress, () -> request != this.generation.get());
                  if (!saved.uuid.equals(account.uuid)) {
                     throw new AuthException(ClientText.label("Сохранённый вход принадлежит другому профилю. Войди заново."));
                  }
               }

               if (request != this.generation.get()) {
                  return;
               }

               progress.accept(ClientText.label("Загрузка профиля Minecraft…"));
               Session session = SwitchToOfflineUtil.prepareOnline(account);
               if (request != this.generation.get()) {
                  return;
               }

               FileUtil.save(account);
               Files.createDirectories(CLIENT_ID.getParent());
               Files.writeString(CLIENT_ID, account.clientId);
               Minecraft.getInstance()
                  .execute(
                     () -> {
                        if (request == this.generation.get()) {
                           try {
                              SwitchToOfflineUtil.switchToOnline(session);
                              AltManager manager = Templar.getInstance().getAltManager();
                              Alts previous = manager.getAlts()
                                 .stream()
                                 .filter(a -> a.isMicrosoft() && a.getMicrosoftId().equals(account.uuid.toString()))
                                 .findFirst()
                                 .orElse(null);
                              Alts alt = manager.addAlt(account.name);
                              alt.setMicrosoft(true);
                              alt.setMicrosoftId(account.uuid.toString());
                              if (previous != null && previous != alt) {
                                 alt.setPinned(alt.isPinned() || previous.isPinned());
                                 if (alt.getLastServer().isBlank()) {
                                    alt.setLastServer(previous.getLastServer());
                                 }

                                 manager.removeAlt(previous);
                              }

                              manager.setActiveName(account.name);
                              Templar.getInstance().getConfigManager().saveAccounts();
                              this.state = new AuthFeedbackState(false, ClientText.label("Вход выполнен: ") + account.name, null);
                              done.run();
                           } catch (Exception e) {
                              this.state = new AuthFeedbackState(false, ClientText.label("Не удалось переключить сессию. Выйди из мира и повтори вход."), null);
                           }
                        }
                     }
                  );
            } catch (CancellationException | InterruptedException e) {
               Thread.currentThread().interrupt();
            } catch (Exception e) {
               this.publish(
                  request,
                  new AuthFeedbackState(
                     false,
                     e instanceof AuthException ? e.getMessage() : ClientText.label("Не удалось завершить вход. Проверь интернет и безопасное хранилище Windows; повтори попытку."),
                     null
                  )
               );
            }
         }
      );
   }
}
