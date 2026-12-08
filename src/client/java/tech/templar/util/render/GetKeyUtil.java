package tech.templar.util.render;
import tech.templar.util.ui.Entry;
import tech.templar.render.BlurAware;

import java.util.HashMap;
import java.util.Map;

public class GetKeyUtil implements BlurAware {
   public static final Map<String, Integer> keyMap = new HashMap<>();
   public static final Map<Integer, String> reverseKeyMap = new HashMap<>();

   public static String getKey(int integer) {
      return formatKeyName(integer == -1 ? "NONE"
         : integer >= 0 && integer <= 7 ? "M" + (integer + 1) : getReverseKey(integer));
   }

   /** Canonical display-only key label. Stored key codes are never changed. */
   public static String formatKeyName(String name) {
      if (name == null) return "UNKNOWN";
      String key = name.trim().toUpperCase(java.util.Locale.ROOT);
      if (key.startsWith("MOUSE") && key.length() == 6 && key.charAt(5) >= '1' && key.charAt(5) <= '8') {
         return "M" + key.charAt(5);
      }
      return key.isEmpty() ? "UNKNOWN" : key;
   }

   public static String getReverseKey(int key) {
      return reverseKeyMap.getOrDefault(key, "");
   }

   public static Integer getKey(String key) {
      String normalized = formatKeyName(key);
      if (normalized.length() == 2 && normalized.charAt(0) == 'M'
         && normalized.charAt(1) >= '1' && normalized.charAt(1) <= '8') {
         return normalized.charAt(1) - '1';
      }
      return keyMap.getOrDefault(normalized, -1);
   }

   public static void putMappings() {
      for (char c = 'A'; c <= 'Z'; c++) {
         keyMap.put(String.valueOf(c), 65 + (c - 'A'));
      }

      for (char c = '0'; c <= '9'; c++) {
         keyMap.put(String.valueOf(c), 48 + (c - '0'));
      }

      for (int i = 1; i <= 12; i++) {
         keyMap.put("F" + i, 290 + (i - 1));
      }

      keyMap.put("MOUSE1", 0);
      keyMap.put("MOUSE2", 1);
      keyMap.put("MOUSE3", 2);
      keyMap.put("MOUSE4", 3);
      keyMap.put("MOUSE5", 4);
      keyMap.put("MOUSE6", 5);
      keyMap.put("MOUSE7", 6);
      keyMap.put("MOUSE8", 7);
      keyMap.put("NUMPAD1", 321);
      keyMap.put("NUMPAD2", 322);
      keyMap.put("NUMPAD3", 323);
      keyMap.put("NUMPAD4", 324);
      keyMap.put("NUMPAD5", 325);
      keyMap.put("NUMPAD6", 326);
      keyMap.put("NUMPAD7", 327);
      keyMap.put("NUMPAD8", 328);
      keyMap.put("NUMPAD9", 329);
      keyMap.put("NUMPAD_DECIMAL", 330);
      keyMap.put("NUMPAD_DIVIDE", 331);
      keyMap.put("NUMPAD_MULTIPLY", 332);
      keyMap.put("NUMPAD_SUBTRACT", 333);
      keyMap.put("NUMPAD_ADD", 334);
      keyMap.put("NUMPAD_ENTER", 335);
      keyMap.put("NUMPAD_EQUAL", 336);
      keyMap.put("SPACE", 32);
      keyMap.put("ENTER", 257);
      keyMap.put("ESCAPE", 256);
      keyMap.put("HOME", 268);
      keyMap.put("INSERT", 260);
      keyMap.put("DELETE", 261);
      keyMap.put("END", 269);
      keyMap.put("PAGEUP", 266);
      keyMap.put("PAGEDOWN", 267);
      keyMap.put("RIGHT", 262);
      keyMap.put("LEFT", 263);
      keyMap.put("DOWN", 264);
      keyMap.put("UP", 265);
      keyMap.put("RSHIFT", 344);
      keyMap.put("LSHIFT", 340);
      keyMap.put("RCTRL", 345);
      keyMap.put("LCTRL", 341);
      keyMap.put("RALT", 346);
      keyMap.put("LALT", 342);
      keyMap.put("RSUPER", 347);
      keyMap.put("LSUPER", 343);
      keyMap.put("MENU", 348);
      keyMap.put("CAPS_LOCK", 280);
      keyMap.put("NUM_LOCK", 282);
      keyMap.put("SCROLL_LOCK", 281);
      keyMap.put("PRINT_SCREEN", 283);
      keyMap.put("LEFT_BRACKET", 91);
      keyMap.put("RIGHT_BRACKET", 93);
      keyMap.put("APOSTROPHE", 39);
      keyMap.put("SLASH", 47);
      keyMap.put("MINUS", 45);
      keyMap.put("EQUAL", 61);
      keyMap.put("BACKSPACE", 259);
      keyMap.put("BACKSLASH", 92);
      keyMap.put("PERIOD", 46);
      keyMap.put("COMMA", 44);
      keyMap.put("PAUSE", 284);
      keyMap.put("GRAVE", 96);
   }

   public static void reverseMappings() {
      for (java.util.Map.Entry<String, Integer> entry : keyMap.entrySet()) {
         reverseKeyMap.put(entry.getValue(), entry.getKey());
      }
   }

   static {
      putMappings();
      reverseMappings();
   }
}
