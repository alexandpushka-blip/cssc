package tech.templar.util.system;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ObsidianDebug {
   public static final Logger LOGGER = LoggerFactory.getLogger("Templar/ObsidianDebug");
   public static final Map<String, String> LAST_MESSAGES = new ConcurrentHashMap<>();
   public static final Map<String, Long> LAST_TIMES = new ConcurrentHashMap<>();

   public static void changed(String module, String channel, String details) {
      changed(module, channel, details, details);
   }

   public static void changed(String module, String channel, String signature, String details) {
      String key = module + ":" + channel;
      if (!signature.equals(LAST_MESSAGES.put(key, signature))) {
         LOGGER.info("OBSIDIAN_DEBUG module={} event={} {}", new Object[]{module, channel, details});
      }
   }

   public static void rateLimited(String module, String channel, long intervalMs, String details) {
      rateLimited(module, channel, details, intervalMs, details);
   }

   public static void rateLimited(String module, String channel, String signature, long intervalMs, String details) {
      String key = module + ":" + channel + ":" + signature;
      long now = System.currentTimeMillis();
      Long previous = LAST_TIMES.put(key, now);
      if (previous == null || now - previous >= intervalMs) {
         LOGGER.info("OBSIDIAN_DEBUG module={} event={} {}", new Object[]{module, channel, details});
      }
   }

   public static void action(String module, String channel, String details) {
      LOGGER.info("OBSIDIAN_DEBUG module={} event={} {}", new Object[]{module, channel, details});
   }

   public static void reset(String module) {
      String prefix = module + ":";
      LAST_MESSAGES.keySet().removeIf(key -> key.startsWith(prefix));
      LAST_TIMES.keySet().removeIf(key -> key.startsWith(prefix));
   }
}
