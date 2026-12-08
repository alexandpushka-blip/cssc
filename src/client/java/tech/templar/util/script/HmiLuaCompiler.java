package tech.templar.util.script;

import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;

public final class HmiLuaCompiler {
   public static final String MARKER = "-- TEMPLAR_HMI_STATIC_BINDINGS";
   public static final String TABLE = "__templar_hmi_constants";
   public static final Pattern LOOKUP = Pattern.compile("(?:Items:get|Tags:getVanillaTag|Tags:getFabricTag)\\(\\s*([\"'])([a-z0-9_./:-]+)\\1\\s*\\)");

   public static LuaValue compile(Globals globals, String source) {
      if (source.startsWith("-- TEMPLAR_HMI_STATIC_BINDINGS") && !source.contains("__templar_hmi_constants")) {
         LinkedHashMap<String, Integer> constants = new LinkedHashMap<>();
         Matcher matcher = LOOKUP.matcher(source);
         StringBuilder body = new StringBuilder(source.length());
         int copied = 0;
         int i = 0;

         while (i < source.length()) {
            if (source.startsWith("--", i)) {
               int end = longBlockEnd(source, i + 2);
               if (end < 0) {
                  end = source.indexOf(10, i + 2);
                  if (end < 0) {
                     end = source.length();
                  }
               }

               i = end;
            } else {
               char c = source.charAt(i);
               if (c != '\'' && c != '"') {
                  int block = c == '[' ? longBlockEnd(source, i) : -1;
                  if (block >= 0) {
                     i = block;
                  } else {
                     boolean boundary = i == 0
                        || !Character.isLetterOrDigit(source.charAt(i - 1)) && source.charAt(i - 1) != '_' && source.charAt(i - 1) != '.';
                     if (boundary && (source.startsWith("Items:get", i) || source.startsWith("Tags:get", i)) && matcher.region(i, source.length()).lookingAt()) {
                        String expression = matcher.group();
                        int index = constants.computeIfAbsent(expression, ignored -> constants.size() + 1);
                        body.append(source, copied, i).append("__templar_hmi_constants").append('[').append(index).append(']');
                        copied = matcher.end();
                        i = copied;
                     } else {
                        i++;
                     }
                  }
               } else {
                  char quote = c;
                  i++;

                  while (i < source.length()) {
                     char next = source.charAt(i++);
                     if (next == '\\') {
                        i = Math.min(source.length(), i + 1);
                     } else if (next == quote) {
                        break;
                     }
                  }
               }
            }
         }

         if (constants.isEmpty()) {
            return globals.load(source);
         }

         body.append(source, copied, source.length());
         String initialization = "local __templar_hmi_constants = {" + String.join(",", constants.keySet()) + "}\nreturn function()\n" + body + "\nend";
         return globals.load(initialization).call();
      } else {
         return globals.load(source);
      }
   }

   public static int longBlockEnd(String source, int start) {
      if (start < source.length() && source.charAt(start) == '[') {
         int cursor = start + 1;

         while (cursor < source.length() && source.charAt(cursor) == '=') {
            cursor++;
         }

         if (cursor < source.length() && source.charAt(cursor) == '[') {
            String close = "]" + "=".repeat(cursor - start - 1) + "]";
            int end = source.indexOf(close, cursor + 1);
            return end < 0 ? source.length() : end + close.length();
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }
}
