package tech.templar.config;
import tech.templar.util.ui.Entry;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class MigrateUtil {
   public static void migrate(JsonObject root) {
      removePredictionState(root);
      if (root.has("CustomWorld") && root.get("CustomWorld").isJsonObject()) {
         JsonObject world = root.getAsJsonObject("CustomWorld");

         for (String section : new String[]{"settings", "settingBinds"}) {
            if (world.has(section) && world.get(section).isJsonObject()) {
               JsonObject values = world.getAsJsonObject(section);
               if (!values.has("Конец пурги") && values.has("Дальность пурги")) {
                  values.add("Конец пурги", values.get("Дальность пурги").deepCopy());
               }
            }
         }
      }

      if (root.has("FogAtmosphere") && root.get("FogAtmosphere").isJsonObject()) {
         JsonObject legacy = root.getAsJsonObject("FogAtmosphere");
         if (legacy.has("settings") && legacy.get("settings").isJsonObject()) {
            if (!root.has("CustomWorld") || root.get("CustomWorld").isJsonObject()) {
               JsonObject world = root.has("CustomWorld") ? root.getAsJsonObject("CustomWorld") : new JsonObject();
               if (!world.has("enabled")) {
                  world.addProperty("enabled", false);
               }

               if (!world.has("bind")) {
                  world.addProperty("bind", -1);
               }

               if (!world.has("settings") || world.get("settings").isJsonObject()) {
                  JsonObject settings = world.has("settings") ? world.getAsJsonObject("settings") : new JsonObject();
                  if (!settings.has("Вариант тумана")) {
                     JsonObject oldSettings = legacy.getAsJsonObject("settings");
                     boolean enabled = storedBoolean(legacy.get("enabled"));
                     boolean classic = storedBoolean(settings.get("Свой туман"));
                     JsonElement oldMode = oldSettings.get("Режим рендера");
                     String mode = oldMode != null && oldMode.isJsonPrimitive() && "Powerful".equals(oldMode.getAsString()) ? "Powerful" : "Optimized";

                     for (java.util.Map.Entry<String, JsonElement> entry : oldSettings.entrySet()) {
                        if (!entry.getKey().equals("Режим рендера") && !settings.has(entry.getKey())) {
                           settings.add(entry.getKey(), entry.getValue().deepCopy());
                        }
                     }

                     settings.addProperty("Вариант тумана", classic && !enabled ? "Классический" : mode);
                     if (enabled) {
                        JsonElement toggle = settings.get("Свой туман");
                        if (toggle != null && toggle.isJsonObject()) {
                           toggle.getAsJsonObject().addProperty("enabled", true);
                        } else {
                           settings.addProperty("Свой туман", true);
                        }
                     }

                     world.add("settings", settings);
                     if (legacy.has("settingBinds") && legacy.get("settingBinds").isJsonObject()) {
                        JsonObject binds = world.has("settingBinds") && world.get("settingBinds").isJsonObject()
                           ? world.getAsJsonObject("settingBinds")
                           : new JsonObject();

                        for (java.util.Map.Entry<String, JsonElement> entry : legacy.getAsJsonObject("settingBinds").entrySet()) {
                           String key = entry.getKey().equals("Режим рендера") ? "Вариант тумана" : entry.getKey();
                           if (!binds.has(key)) {
                              binds.add(key, entry.getValue().deepCopy());
                           }
                        }

                        world.add("settingBinds", binds);
                     }

                     root.add("CustomWorld", world);
                  }
               }
            }
         }
      }
   }

   public static boolean removePredictionState(JsonObject root) {
      boolean changed = root.remove("Prediction") != null;
      changed |= root.remove("Predictions") != null;
      JsonElement aura = root.get("AttackAura");
      if (aura != null && aura.isJsonObject()) {
         for (String section : new String[]{"settings", "settingBinds"}) {
            JsonElement values = aura.getAsJsonObject().get(section);
            if (values != null && values.isJsonObject()) {
               JsonObject settings = values.getAsJsonObject();
               changed |= removePredictionModel(settings);
               for (String group : new String[]{"Опции", "Options"}) {
                  JsonElement options = settings.get(group);
                  if (options != null && options.isJsonObject()) {
                     changed |= removePredictionModel(options.getAsJsonObject());
                  }
               }
            }
         }
      }
      return changed;
   }

   private static boolean removePredictionModel(JsonObject values) {
      boolean changed = values.remove("Модель предикта") != null;
      changed |= values.remove("Prediction model") != null;
      return changed;
   }

   public static boolean storedBoolean(JsonElement value) {
      if (value != null && value.isJsonObject()) {
         JsonObject object = value.getAsJsonObject();
         value = object.has("enabled") ? object.get("enabled") : object.get("value");
      }

      return value != null && value.isJsonPrimitive() && value.getAsBoolean();
   }
}
