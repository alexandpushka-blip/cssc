package tech.templar.config;
import tech.templar.ui.Screen;
import tech.templar.util.ui.Entry;
import tech.templar.util.world.Options;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.CycleButton.Builder;
import net.minecraft.client.gui.components.CycleButton.ValueListSupplier;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;
import tech.templar.base.mixins.SettingsSliderAccessor;

public final class ConfigUtil {
   public static final Map<Class<?>, Map<String, Method>> METHODS = new ConcurrentHashMap<>();
   public static boolean warned;
   public static boolean openingNative;

   public static Object config() {
      Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer("sodium");
      if (!mod.isEmpty() && mod.get().getMetadata().getVersion().getFriendlyString().startsWith("0.9.")) {
         try {
            Object config = Class.forName("net.caffeinemc.mods.sodium.client.config.ConfigManager").getField("CONFIG").get(null);
            if (config != null) {
               method(config.getClass(), "getModOptions", 0);
               method(config.getClass(), "applyAllOptions", 0);
            }

            return config;
         } catch (ReflectiveOperationException | LinkageError exception) {
            if (!warned) {
               warned = true;
               LoggerFactory.getLogger("TemplarSettings").warn("Sodium config adapter unavailable", exception);
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static Method method(Class<?> type, String name, int count) throws NoSuchMethodException {
      Map<String, Method> methods = METHODS.computeIfAbsent(type, ignored -> {
         Map<String, Method> found = new HashMap<>();

         for (Method method : type.getMethods()) {
            if (Modifier.isPublic(method.getModifiers())) {
               found.putIfAbsent(method.getName() + "/" + method.getParameterCount(), method);
            }
         }

         return found;
      });
      Method result = methods.get(name + "/" + count);
      if (result == null) {
         throw new NoSuchMethodException(type.getName() + "." + name);
      } else {
         return result;
      }
   }

   public static int tabPriority(String id) {
      return switch (id.replace('_', '-')) {
         case "sodium" -> 0;
         case "sodium-extra" -> 1;
         default -> 2;
      };
   }

   public static net.minecraft.client.gui.screens.Screen modernDestination(net.minecraft.client.gui.screens.Screen requested) {
      if (requested != null
         && !openingNative
         && SettingsStyleStore.modern()
         && requested.getClass().getName().equals("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen")) {
         try {
            if (config() != null && !availableTabs().isEmpty()) {
               java.lang.reflect.Field focused = requested.getClass().getDeclaredField("initiallyFocusedPage");
               focused.setAccessible(true);
               if (focused.get(requested) != null) {
                  return requested;
               }

               java.lang.reflect.Field parentField = requested.getClass().getDeclaredField("prevScreen");
               parentField.setAccessible(true);
               net.minecraft.client.gui.screens.Screen parent = (net.minecraft.client.gui.screens.Screen)parentField.get(requested);
               Minecraft mc = Minecraft.getInstance();
               return new VideoSettingsScreen(parent, mc, mc.options);
            } else {
               return requested;
            }
         } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            LoggerFactory.getLogger("TemplarSettings").warn("Cannot adapt Sodium graphics navigation; retaining native screen", exception);
            return requested;
         }
      } else {
         return requested;
      }
   }

   public static Object call(Object object, String name, Object... args) {
      try {
         return method(object.getClass(), name, args.length).invoke(object, args);
      } catch (ReflectiveOperationException exception) {
         throw new IllegalStateException("Sodium API call failed: " + name, exception);
      }
   }

   public static String id(Object modOptions) {
      return String.valueOf(call(modOptions, "configId"));
   }

   public static List<String> availableTabs() {
      Object config = config();
      if (config == null) {
         return List.of();
      }

      List<String> result = new ArrayList<>();

      try {
         for (Object mod : (List)call(config, "getModOptions")) {
            String id = id(mod);
            if (!((List)call(mod, "pages")).isEmpty() && !result.contains(id)) {
               result.add(id);
            }
         }
      } catch (RuntimeException exception) {
         return List.of();
      }

      result.sort(Comparator.comparingInt(ConfigUtil::tabPriority));
      return result;
   }

   public static String tabName(String tab) {
      Object config = config();
      if (config != null) {
         for (Object mod : (List)call(config, "getModOptions")) {
            if (id(mod).equals(tab)) {
               return String.valueOf(call(mod, "name"));
            }
         }
      }

      return tab;
   }

   public static List<Entry> entries(String tab, net.minecraft.client.gui.screens.Screen screen) {
      Object config = config();
      if (config == null) {
         throw new IllegalStateException("Sodium 0.9 config API unavailable");
      }

      List<Entry> result = new ArrayList<>();

      for (Object mod : (List)call(config, "getModOptions")) {
         if (id(mod).equals(tab)) {
            for (Object page : (List)call(mod, "pages")) {
               Component pageName = (Component)call(page, "name");
               result.add(new Entry(pageName, null, null, ""));
               List<?> groups = (List<?>)call(page, "groups");
               if (groups.isEmpty() && page.getClass().getSimpleName().equals("ExternalPage")) {
                  Consumer<net.minecraft.client.gui.screens.Screen> action = (Consumer<net.minecraft.client.gui.screens.Screen>)call(
                     page, "currentScreenConsumer"
                  );
                  net.minecraft.client.gui.components.Button button = net.minecraft.client.gui.components.Button.builder(
                        pageName, ignored -> action.accept(screen)
                     )
                     .build();
                  result.add(new Entry(pageName, button, null, pageName.getString()));
               }

               for (Object group : groups) {
                  Component groupName = (Component)call(group, "name");
                  if (groupName != null && !groupName.getString().isEmpty()) {
                     result.add(new Entry(groupName, null, null, ""));
                  }

                  for (Object option : (List)call(group, "options")) {
                     Entry entry = option(option, screen);
                     if (entry != null) {
                        result.add(entry);
                     }
                  }
               }
            }
         }
      }

      return result;
   }

   public static Entry option(final Object option, net.minecraft.client.gui.screens.Screen screen) {
      final Component name = (Component)call(option, "getName");
      String type = option.getClass().getSimpleName();
      AbstractWidget widget;
      if (type.equals("BooleanOption")) {
         boolean initial = (Boolean)call(option, "getValidatedValue");
         widget = CycleButton.onOffBuilder(initial)
            .withTooltip(value -> Tooltip.create((Component)call(option, "getTooltip")))
            .create(name, (button, value) -> call(option, "modifyValue", value));
      } else if (type.equals("IntegerOption")) {
         widget = new AbstractSliderButton(0, 0, 56, 20, name, fraction(option)) {
            public void updateMessage() {
               Object value = ConfigUtil.call(option, "getValidatedValue");
               this.setMessage(ConfigUtil.OptionsValue(name, (Component)ConfigUtil.call(option, "formatValue", value)));
               this.setTooltip(Tooltip.create((Component)ConfigUtil.call(option, "getTooltip")));
            }

            public void applyValue() {
               Object validator = ConfigUtil.call(option, "getSteppedValidator");
               int min = (Integer)ConfigUtil.call(validator, "min");
               int max = (Integer)ConfigUtil.call(validator, "max");
               int step = Math.max(1, (Integer)ConfigUtil.call(validator, "step"));
               int value = Math.clamp(min + (int)Math.round(this.value * (max - min) / step) * step, min, max);
               ConfigUtil.call(option, "modifyValue", value);
               this.updateMessage();
            }
         };
         widget.setMessage(OptionsValue(name, (Component)call(option, "formatValue", call(option, "getValidatedValue"))));
      } else if (type.equals("EnumOption")) {
         final Class<?> enumClass = (Class<?>)call(option, "getEnumClass");
         Object initial = call(option, "getValidatedValue");
         ValueListSupplier<Object> values = new ValueListSupplier<Object>() {
            public List<Object> getSelectedList() {
               List<Object> allowed = new ArrayList<>();

               for (Object value : enumClass.getEnumConstants()) {
                  if ((Boolean)ConfigUtil.call(option, "isValueAllowed", value)) {
                     allowed.add(value);
                  }
               }

               return allowed.isEmpty() ? List.of(ConfigUtil.call(option, "getValidatedValue")) : allowed;
            }

            public List<Object> getDefaultList() {
               return this.getSelectedList();
            }
         };
         widget = new Builder(value -> (Component)call(option, "getElementName", value), () -> initial)
            .withValues(values)
            .withTooltip(value -> Tooltip.create((Component)call(option, "getTooltip")))
            .create(name, (button, value) -> call(option, "modifyValue", value));
      } else if (type.equals("ExternalButtonOption")) {
         Consumer<net.minecraft.client.gui.screens.Screen> action = (Consumer<net.minecraft.client.gui.screens.Screen>)call(option, "getCurrentScreenConsumer");
         widget = net.minecraft.client.gui.components.Button.builder(name, button -> action.accept(screen)).build();
      } else {
         widget = net.minecraft.client.gui.components.Button.builder(name, button -> openNative(screen)).build();
      }

      widget.setTooltip(Tooltip.create((Component)call(option, "getTooltip")));
      Entry entry = new Entry(name, widget, null, "");
      if (type.equals("IntegerOption")) {
         entry.numericValue = () -> ((Number)call(option, "getValidatedValue")).doubleValue();
         entry.numericSetter = number -> {
            Object validator = call(option, "getSteppedValidator");
            int min = (Integer)call(validator, "min");
            int max = (Integer)call(validator, "max");
            int step = Math.max(1, (Integer)call(validator, "step"));
            int value = Math.clamp(min + (int)Math.round((Math.clamp(number, min, max) - min) / step) * step, min, max);
            call(option, "modifyValue", value);
            ((SettingsSliderAccessor)widget).templar$setFraction(fraction(option));
         };
      }

      entry.enabled = () -> {
         boolean enabled = (Boolean)call(option, "isEnabled");
         widget.active = enabled;
         if (widget instanceof CycleButton cycle && !type.equals("ExternalButtonOption")) {
            cycle.setValue(call(option, "getValidatedValue"));
         }

         return enabled;
      };
      return entry;
   }

   public static Component OptionsValue(Component caption, Component value) {
      return net.minecraft.client.Options.genericValueLabel(caption, value);
   }

   public static double fraction(Object option) {
      Object validator = call(option, "getSteppedValidator");
      int min = (Integer)call(validator, "min");
      int max = (Integer)call(validator, "max");
      return Math.clamp(((Number)call(option, "getValidatedValue")).doubleValue() - min, 0.0, Math.max(0, max - min)) / Math.max(1, max - min);
   }

   public static boolean changed() {
      Object config = config();
      return config != null && (Boolean)call(config, "anyOptionChanged");
   }

   public static void apply() {
      Object config = config();
      if (config != null) {
         call(config, "applyAllOptions");
      }
   }

   public static void undo() {
      Object config = config();
      if (config != null) {
         call(config, "resetAllOptionsFromBindings");
      }
   }

   public static void openNative(net.minecraft.client.gui.screens.Screen parent) {
      boolean previous = openingNative;
      openingNative = true;

      try {
         net.minecraft.client.gui.screens.Screen screen = (net.minecraft.client.gui.screens.Screen)Class.forName(
               "net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen"
            )
            .getMethod("createScreen", net.minecraft.client.gui.screens.Screen.class)
            .invoke(null, parent);
         Minecraft.getInstance().gui.setScreen(screen);
      } catch (ReflectiveOperationException | LinkageError exception) {
         LoggerFactory.getLogger("TemplarSettings").error("Cannot open native Sodium settings", exception);
      } finally {
         openingNative = previous;
      }
   }

   public static Method shaderFactory() {
      if (!FabricLoader.getInstance().isModLoaded("iris")) {
         return null;
      }

      try {
         Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");

         for (Method method : api.getMethods()) {
            if (method.getName().startsWith("openMainIrisScreen")
               && method.getParameterCount() == 1
               && method.getParameterTypes()[0].isAssignableFrom(net.minecraft.client.gui.screens.Screen.class)) {
               return method;
            }
         }
      } catch (ClassNotFoundException | LinkageError linkageError) {
      }

      return null;
   }

   public static boolean shadersAvailable() {
      return shaderFactory() != null;
   }

   public static void openShaders(net.minecraft.client.gui.screens.Screen parent) {
      Method method = shaderFactory();
      if (method != null) {
         try {
            Object api = method.getDeclaringClass().getMethod("getInstance").invoke(null);
            if (method.invoke(api, parent) instanceof net.minecraft.client.gui.screens.Screen settings) {
               Minecraft.getInstance().gui.setScreen(settings);
            }
         } catch (ReflectiveOperationException | LinkageError exception) {
            LoggerFactory.getLogger("TemplarSettings").warn("Iris settings API unavailable", exception);
         }
      }
   }
}
