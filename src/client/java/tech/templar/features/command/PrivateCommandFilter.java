package tech.templar.features.command;

import java.util.Locale;
import java.util.Set;

public final class PrivateCommandFilter {
   public static final Set<String> PRIVATE_COMMANDS = Set.of("/warp", "/l", "/login", "/reg", "/register");
   public static boolean hidden;

   public static boolean hidden() {
      return hidden;
   }

   public static boolean toggle() {
      hidden = !hidden;
      return hidden;
   }

   public static boolean hidesSuggestions(String value) {
      return hidden && commandEnd(value) >= 0;
   }

   public static int privateArgumentsStart(String value) {
      int commandEnd = commandEnd(value);
      if (commandEnd < 0) {
         return -1;
      }

      int argumentsStart = commandEnd;

      while (argumentsStart < value.length() && Character.isWhitespace(value.charAt(argumentsStart))) {
         argumentsStart++;
      }

      return argumentsStart < value.length() ? argumentsStart : -1;
   }

   public static int commandEnd(String value) {
      if (value != null && !value.isEmpty()) {
         int commandStart = 0;

         while (commandStart < value.length() && Character.isWhitespace(value.charAt(commandStart))) {
            commandStart++;
         }

         if (commandStart < value.length() && value.charAt(commandStart) == '/') {
            int commandEnd = commandStart;

            while (commandEnd < value.length() && !Character.isWhitespace(value.charAt(commandEnd))) {
               commandEnd++;
            }

            String command = value.substring(commandStart, commandEnd).toLowerCase(Locale.ROOT);
            return PRIVATE_COMMANDS.contains(command) ? commandEnd : -1;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }
}
