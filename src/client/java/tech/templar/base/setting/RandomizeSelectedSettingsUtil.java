package tech.templar.base.setting;
import tech.templar.base.module.Category;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.base.setting.Value;
import tech.templar.render.CustomColor;
import tech.templar.util.combat.Arrow;
import tech.templar.util.render.Preset;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.item.ItemStack;
import tech.templar.Templar;

public final class RandomizeSelectedSettingsUtil {
   public static int randomizeSelectedSettings(Set<Category> randomizerCategories, boolean randomizerSensible) {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      Preset preset = randomizerSensible ? Preset.create(random) : null;
      int changed = 0;

      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         Category category = module.getInfo().category();
         if (randomizerCategories.contains(category)) {
            for (Setting<?> setting : List.copyOf(module.getSettings())) {
               changed += randomizeSetting(setting, category, random, preset, randomizerSensible);
            }
         }
      }

      if (changed > 0) {
         Templar.getInstance().getConfigManager().save("autocfg");
      }

      return changed;
   }

   public static int randomizeSetting(Setting<?> setting, Category category, ThreadLocalRandom random, Preset preset, boolean sensible) {
      boolean visuals = category == Category.Visuals;
      if (setting instanceof Glow booleanSetting) {
         booleanSetting.setValue(sensible ? sensibleBooleanValue(booleanSetting, visuals, random) : random.nextBoolean());
         return 1;
      } else if (setting instanceof Size sliderSetting) {
         float min = sliderSetting.getMin();
         float max = sliderSetting.getMax();
         if (Float.isFinite(min) && Float.isFinite(max) && !(max < min)) {
            float value = sensible ? sensibleSliderValue(sliderSetting, visuals, random) : (min == max ? min : (float)random.nextDouble(min, max));
            sliderSetting.setValue(sliderSetting.normalize(value));
            return 1;
         } else {
            return 0;
         }
      } else if (setting instanceof ColorMode modeSetting) {
         if (modeSetting.getValues().isEmpty()) {
            return 0;
         }

         String value = sensible
            ? sensibleModeValue(modeSetting, visuals, random)
            : modeSetting.getValues().get(random.nextInt(modeSetting.getValues().size())).getValue();
         modeSetting.setValue(value);
         return 1;
      } else if (setting instanceof Targets multiModeSetting) {
         int changed = 0;
         boolean anyEnabled = false;

         for (Glow option : multiModeSetting.getValues()) {
            boolean enabled = sensible ? sensibleBooleanValue(option, visuals, random) : random.nextBoolean();
            option.setValue(enabled);
            anyEnabled |= enabled;
            changed++;
         }

         if (sensible && visuals && !anyEnabled && !multiModeSetting.getValues().isEmpty()) {
            multiModeSetting.getValues().get(random.nextInt(multiModeSetting.getValues().size())).setValue(true);
         }

         return changed;
      } else if (!(setting instanceof CustomColor colorSetting)) {
         if (setting instanceof Arrow stackSetting) {
            List<ItemStack> stacks = List.copyOf(stackSetting.getStacks());
            if (stacks.isEmpty()) {
               return 0;
            }

            stackSetting.setValue(stacks.get(random.nextInt(stacks.size())));
            return 1;
         } else {
            return 0;
         }
      } else {
         colorSetting.setValue(sensible && preset != null ? sensibleColorValue(colorSetting, preset) : 0xFF000000 | random.nextInt(16777216));
         return 1;
      }
   }

   public static boolean sensibleBooleanValue(Glow setting, boolean visuals, ThreadLocalRandom random) {
      boolean current = Boolean.TRUE.equals(setting.getValue());
      if (!visuals) {
         return random.nextDouble() < 0.72 ? current : !current;
      } else {
         String name = setting.getName().toLowerCase(Locale.ROOT);
         if (containsAny(
            name, "сглаж", "мягк", "свеч", "glow", "smooth", "fade", "только игрок", "only player", "друз", "friend", "себя", "self", "уведом", "notification"
         )) {
            return random.nextDouble() < 0.88;
         } else if (containsAny(
            name,
            "превью",
            "preview",
            "всегда",
            "always",
            "другие игрок",
            "other player",
            "через стены",
            "through wall",
            "радуг",
            "rainbow",
            "debug",
            "искаж",
            "distortion"
         )) {
            return random.nextDouble() < 0.14;
         } else {
            return random.nextDouble() < 0.68 ? current : !current;
         }
      }
   }

   public static float sensibleSliderValue(Size setting, boolean visuals, ThreadLocalRandom random) {
      float min = setting.getMin();
      float max = setting.getMax();
      if (min == max) {
         return min;
      }

      String name = setting.getName().toLowerCase(Locale.ROOT);
      if (containsAny(name, "угол", "направ", "ветер", "angle", "direction", "hue", "тон")) {
         return (float)random.nextDouble(min, max);
      }

      Float factory = setting.getDefaultValue();
      float current = setting.getValue() == null ? (min + max) * 0.5F : setting.getValue();
      float anchor = factory != null && Float.isFinite(factory) ? factory : current;
      double centered = (random.nextDouble() + random.nextDouble() + random.nextDouble()) / 3.0 - 0.5;
      float spread = (max - min) * (visuals ? 0.32F : 0.42F);
      return Math.clamp(anchor + (float)centered * spread, min, max);
   }

   public static String sensibleModeValue(ColorMode setting, boolean visuals, ThreadLocalRandom random) {
      List<Value> values = setting.getValues();
      String settingName = setting.getName().toLowerCase(Locale.ROOT);
      if (visuals && containsAny(settingName, "цвет", "color")) {
         String custom = findMode(values, "custom", "свой", "кастом");
         if (custom != null) {
            return custom;
         }

         String themed = findMode(values, "theme", "тема", "палитра", "white", "бел");
         if (themed != null) {
            return themed;
         }
      }

      if (visuals && containsAny(settingName, "качество", "quality")) {
         String balanced = findMode(values, "баланс", "balanced", "medium", "средн");
         if (balanced != null) {
            return balanced;
         }
      }

      List<Value> candidates = new ArrayList<>();

      for (Value mode : values) {
         String value = mode.getValue().toLowerCase(Locale.ROOT);
         if (!containsAny(value, "none", "off", "disabled", "debug", "test", "спермо", "rainbow", "радуг", "random", "хаос")) {
            candidates.add(mode);
         }
      }

      if (candidates.isEmpty()) {
         candidates = values;
      }

      return candidates.get(random.nextInt(candidates.size())).getValue();
   }

   public static String findMode(List<Value> values, String... needles) {
      for (Value mode : values) {
         String value = mode.getValue().toLowerCase(Locale.ROOT);
         if (containsAny(value, needles)) {
            return mode.getValue();
         }
      }

      return null;
   }

   public static int sensibleColorValue(CustomColor setting, Preset preset) {
      String name = setting.getName().toLowerCase(Locale.ROOT);
      if (containsAny(name, "тень", "shadow", "фон", "background", "dark")) {
         return preset.shadow();
      } else {
         return (setting.getName().hashCode() & 1) == 0 ? preset.primary() : preset.secondary();
      }
   }

   public static boolean containsAny(String value, String... needles) {
      for (String needle : needles) {
         if (value.contains(needle)) {
            return true;
         }
      }

      return false;
   }
}
