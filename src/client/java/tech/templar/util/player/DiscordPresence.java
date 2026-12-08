package tech.templar.util.player;
import tech.templar.util.text.ClientText;
import tech.templar.util.io.DiscordNative;
import tech.templar.util.net.Loading;
import tech.templar.util.system.Handlers;
import tech.templar.ui.Windows;
import tech.templar.world.Path;
import tech.templar.world.PlayerIdentity;

import com.sun.jna.Native;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiscordPresence {
   public static final String DEFAULT_LARGE_IMAGE_KEY = "photo_2026-07-19_16-51-11";
   public static final Logger LOGGER = LoggerFactory.getLogger("Templar/DiscordRPC");
   public static final String APPLICATION_ID = System.getProperty("templar.discord.applicationId", "").trim();
   public static final long UPDATE_INTERVAL_MS = 2000L;
   public static final long RETRY_INTERVAL_MS = 5000L;
   public static final long READY_TIMEOUT_MS = 15000L;
   public volatile boolean running;
   public volatile boolean connected;
   public volatile String profileName;
   public volatile CurrentPresence currentPresence = new CurrentPresence(ClientText.label("В главном меню"), "", "photo_2026-07-19_16-51-11", PlayerIdentity.current());
   public volatile Thread worker;
   public long startTimestamp;
   public DiscordNative api;
   public Handlers handlers;

   public DiscordPresence() {
   }

   public DiscordPresence(long ignoredApplicationId) {
   }

   public synchronized void start() {
      if (APPLICATION_ID.isBlank()) {
         LOGGER.info("Discord RPC disabled: set templar.discord.applicationId to enable it");
         return;
      }
      if (!this.running) {
         this.running = true;
         this.connected = false;
         this.profileName = null;
         this.startTimestamp = System.currentTimeMillis() / 1000L;
         Thread thread = new Thread(this::run, "Templar-Discord-RPC");
         thread.setDaemon(true);
         this.worker = thread;
         thread.start();
      }
   }

   public synchronized void stop() {
      this.running = false;
      this.connected = false;
      this.profileName = null;
      Thread thread = this.worker;
      if (thread != null) {
         thread.interrupt();
         if (thread != Thread.currentThread()) {
            try {
               thread.join(1000L);
            } catch (InterruptedException interruptedException) {
               Thread.currentThread().interrupt();
            }
         }
      }

      this.worker = null;
   }

   public void update(String status, String serverIcon) {
      this.update(status, serverIcon, "photo_2026-07-19_16-51-11");
   }

   public void update(String status, String serverIcon, String largeImageKey) {
      this.currentPresence = new CurrentPresence(
         Objects.requireNonNullElse(status, ClientText.label("В главном меню")),
         Objects.requireNonNullElse(serverIcon, ""),
         Objects.requireNonNullElse(largeImageKey, "photo_2026-07-19_16-51-11"),
         PlayerIdentity.current()
      );
   }

   public String getProfileName() {
      return this.profileName;
   }

   public boolean isConnected() {
      return this.connected;
   }

   public void run() {
      Thread self = Thread.currentThread();

      try {
         this.api = loadLibrary();

         while (this.running && this.worker == self) {
            try {
               this.initialize();
               CurrentPresence previous = null;
               long lastUpdate = 0L;
               long connectionStarted = System.currentTimeMillis();

               while (this.running && this.worker == self) {
                  this.api.Discord_RunCallbacks();
                  long now = System.currentTimeMillis();
                  CurrentPresence presence = this.currentPresence;
                  if (!presence.equals(previous) || now - lastUpdate >= 2000L) {
                     RichPresence richPresence = this.buildPresence(presence);
                     this.api.Discord_UpdatePresence(richPresence);
                     previous = presence;
                     lastUpdate = now;
                  }

                  if (!this.connected && now - connectionStarted >= 15000L) {
                     LOGGER.warn("Discord RPC is not ready; reconnecting...");
                     break;
                  }

                  if (this.connected) {
                     connectionStarted = now;
                  }

                  Thread.sleep(500L);
               }
            } catch (InterruptedException interrupted) {
               Thread.currentThread().interrupt();
               break;
            } catch (RuntimeException | LinkageError error) {
               if (this.running) {
                  LOGGER.warn("Discord RPC failed", error);
               }
            } finally {
               this.connected = false;
               this.profileName = null;
               this.shutdownNative();
               this.handlers = null;
            }

            if (!this.running || this.worker != self) {
               break;
            }

            Thread.sleep(5000L);
         }
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
      } catch (IOException | RuntimeException | LinkageError error) {
         LOGGER.error("Cannot load bundled Discord RPC", error);
      } finally {
         this.connected = false;
         this.profileName = null;
         if (this.worker == self) {
            this.worker = null;
         }
      }
   }

   public void initialize() {
      Handlers eventHandlers = new Handlers();
      eventHandlers.ready = user -> {
         if (user != null) {
            user.read();
            String username = Objects.requireNonNullElse(user.username, "");
            String discriminator = Objects.requireNonNullElse(user.discriminator, "");
            if (!discriminator.isBlank() && !"0".equals(discriminator)) {
               this.profileName = username + "#" + discriminator;
            } else {
               this.profileName = username;
            }

            this.connected = true;
            LOGGER.info("Discord RPC ready as {}", this.profileName);
         }
      };
      eventHandlers.disconnected = (code, message) -> {
         this.connected = false;
         LOGGER.warn("Discord RPC disconnected ({}): {}", code, message);
      };
      eventHandlers.errored = (code, message) -> LOGGER.warn("Discord RPC error ({}): {}", code, message);
      this.handlers = eventHandlers;
      this.api.Discord_Initialize(APPLICATION_ID, eventHandlers, false, "");
      LOGGER.info("Discord RPC initialized with Application ID {}", APPLICATION_ID);
   }

   public RichPresence buildPresence(CurrentPresence presence) {
      RichPresence result = new RichPresence();
      result.details = presence.identity().discordText();
      result.state = presence.status();
      result.startTimestamp = this.startTimestamp;
      result.endTimestamp = 0L;
      result.largeImageKey = presence.largeImageKey();
      result.largeImageText = "Templar";
      if (presence.serverIcon() != null && !presence.serverIcon().isBlank()) {
         result.smallImageKey = presence.serverIcon();
         result.smallImageText = ClientText.label("Текущий сервер");
      }

      result.button_label_1 = null;
      result.button_url_1 = null;
      result.button_label_2 = null;
      result.button_url_2 = null;
      result.partyId = null;
      result.partySize = 0;
      result.partyMax = 0;
      result.partyPrivacy = null;
      result.matchSecret = null;
      result.joinSecret = null;
      result.spectateSecret = null;
      result.instance = 0;
      return result;
   }

   public void shutdownNative() {
      DiscordNative currentApi = this.api;
      if (currentApi != null) {
         try {
            currentApi.Discord_ClearPresence();
         } catch (RuntimeException | LinkageError error) {
            LOGGER.debug("Failed to clear Discord presence", error);
         }

         try {
            currentApi.Discord_Shutdown();
         } catch (RuntimeException | LinkageError error) {
            LOGGER.warn("Failed to shut down Discord RPC", error);
         }
      }
   }

   public static DiscordNative loadLibrary() throws IOException {
      String os = System.getProperty("os.name", "").toLowerCase();
      if (!os.contains("win")) {
         throw new IOException("Bundled Discord RPC binaries are Windows-only");
      }

      String arch = System.getProperty("os.arch", "").toLowerCase();
      boolean x64 = arch.contains("64") || arch.contains("amd64") || arch.contains("x86_64");
      String resource = x64 ? "/win32-x86-64/discord-rpc.dll" : "/win32-x86/discord-rpc.dll";

      try (InputStream input = DiscordPresence.class.getResourceAsStream(resource)) {
         if (input == null) {
            throw new IOException("Missing native Discord RPC resource: " + resource);
         }

         java.nio.file.Path extracted = Files.createTempFile("templar-discord-rpc-", ".dll");
         Files.copy(input, extracted, StandardCopyOption.REPLACE_EXISTING);
         extracted.toFile().deleteOnExit();
         LOGGER.info("Loading Discord RPC: {}", extracted);
         return (DiscordNative)Native.load(extracted.toAbsolutePath().toString(), DiscordNative.class);
      }
   }
}
