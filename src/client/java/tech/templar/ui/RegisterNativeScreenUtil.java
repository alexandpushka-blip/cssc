package tech.templar.ui;
import tech.templar.config.SettingsStyleStore;
import tech.templar.base.setting.SettingsTabScreen;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.Entrypoint;
import tech.templar.util.text.LanguageEntries;
import tech.templar.util.ui.Page;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.OptionInstance.OptionInstanceSliderButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.FriendsButton;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Button.Plain;
import net.minecraft.client.gui.components.CycleButton.DisplayState;
import net.minecraft.client.gui.components.OptionsList.OptionInstanceWidget;
import net.minecraft.client.gui.components.SpriteIconButton.CenteredIcon;
import net.minecraft.client.gui.components.SpriteIconButton.TextAndIcon;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;
import tech.templar.base.mixins.SettingsCycleAccessor;
import tech.templar.base.mixins.SettingsListEntryAccessor;
import tech.templar.base.mixins.SettingsSubScreenAccessor;

public final class RegisterNativeScreenUtil {
   public static final Map<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen> parents = new WeakHashMap<>();
   public static final Set<Class<? extends net.minecraft.client.gui.screens.Screen>> nativeScreens = new HashSet<>();
   public static final Map<Class<? extends net.minecraft.client.gui.screens.Screen>, Function<net.minecraft.client.gui.screens.Screen, List<Entry>>> layouts = new HashMap<>();
   public static boolean loaded;
   public static final Map<String, Page> pages = new LinkedHashMap<>();
   public static final ClassValue<Map<String, Class<?>>> renderers = new ClassValue<Map<String, Class<?>>>() {
      public Map<String, Class<?>> computeValue(Class<?> type) {
         Map<String, Class<?>> result = new HashMap<>();

         for (String name : List.of("extractContents", "extractWidgetRenderState")) {
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
               try {
                  current.getDeclaredMethod(name, GuiGraphicsExtractor.class, int.class, int.class, float.class);
                  result.put(name, current);
                  break;
               } catch (NoSuchMethodException noSuchMethodException) {
               }
            }
         }

         return result;
      }
   };

   public static void registerNativeScreen(Class<? extends net.minecraft.client.gui.screens.Screen> type) {
      nativeScreens.add(Objects.requireNonNull(type));
   }

   public static void registerPage(
      String id, Component label, Function<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen> factory
   ) {
      pages.put(id, new Page(id, label, factory));
   }

   public static List<Page> pages() {
      return List.copyOf(pages.values());
   }

   public static <S extends net.minecraft.client.gui.screens.Screen> void registerLayout(Class<S> type, Function<S, List<Entry>> entries) {
      Objects.requireNonNull(type);
      layouts.put(type, screen -> List.copyOf(entries.apply(type.cast(screen))));
   }

   public static void loadIntegrations() {
      if (!loaded) {
         loaded = true;
         registerLayout(LanguageSelectScreen.class, LanguageEntries::entries);

         for (EntrypointContainer<Entrypoint> entrypoint : FabricLoader.getInstance().getEntrypointContainers("templar-settings", Entrypoint.class)) {
            try {
               ((Entrypoint)entrypoint.getEntrypoint()).register();
            } catch (RuntimeException | LinkageError error) {
               LoggerFactory.getLogger("TemplarSettings").warn("Settings integration failed for {}", entrypoint.getProvider().getMetadata().getId(), error);
            }
         }
      }
   }

   public static void navigating(net.minecraft.client.gui.screens.Screen previous, net.minecraft.client.gui.screens.Screen requested) {
      if (requested != null && requested != previous && previous != null) {
         if (SettingsStyleStore.supports(previous) && eligibleDestination(requested)) {
            for (net.minecraft.client.gui.screens.Screen ancestor = previous; ancestor != null; ancestor = parents.get(ancestor)) {
               if (ancestor == requested) {
                  return;
               }
            }

            parents.putIfAbsent(requested, previous);
         }
      }
   }

   public static boolean eligibleDestination(net.minecraft.client.gui.screens.Screen screen) {
      if (!SettingsStyleStore.builtIn(screen) && !registered(screen)) {
         String name = screen.getClass().getName();
         return !name.startsWith("net.minecraft.") && !name.startsWith("tech.templar.") ? !(screen instanceof AbstractContainerScreen) : false;
      } else {
         return true;
      }
   }

   public static boolean supports(net.minecraft.client.gui.screens.Screen screen) {
      return parents.containsKey(screen) || registered(screen);
   }

   public static boolean registered(net.minecraft.client.gui.screens.Screen screen) {
      return nativeScreens.contains(screen.getClass()) || layouts.containsKey(screen.getClass());
   }

   public static List<Entry> entries(net.minecraft.client.gui.screens.Screen screen) {
      Function<net.minecraft.client.gui.screens.Screen, List<Entry>> adapter = layouts.get(screen.getClass());
      return adapter == null ? null : adapter.apply(screen);
   }

   public static boolean standardControl(AbstractWidget widget) {
      if (widget instanceof CycleButton<?> cycle) {
         SettingsCycleAccessor access = (SettingsCycleAccessor)cycle;
         return access.templar$displayState() != DisplayState.HIDE && access.templar$spriteSupplier().apply((CycleButton<Object>)(Object) cycle, (Object) cycle.getValue()) == null
            ? declaringClass(widget.getClass(), "extractContents") == CycleButton.class
            : false;
      } else {
         if (widget instanceof net.minecraft.client.gui.components.Button) {
            return declaringClass(widget.getClass(), "extractContents") == Plain.class;
         }

         if (!(widget instanceof AbstractSliderButton)) {
            return false;
         }

         Class<?> renderer = declaringClass(widget.getClass(), "extractWidgetRenderState");
         return renderer == AbstractSliderButton.class || renderer == OptionInstanceSliderButton.class;
      }
   }

   public static Class<?> declaringClass(Class<?> type, String name) {
      return renderers.get(type).get(name);
   }

   public static boolean decoratableBackground(AbstractWidget widget) {
      if (standardControl(widget)) {
         return true;
      }

      if (!(widget instanceof SpriteIconButton)) {
         return false;
      }

      Class<?> renderer = declaringClass(widget.getClass(), "extractContents");
      return renderer == CenteredIcon.class || renderer == TextAndIcon.class || renderer == FriendsButton.class;
   }

   public static boolean automaticLayout(net.minecraft.client.gui.screens.Screen screen, OptionsList options) {
      if (!(screen instanceof OptionsScreen) && options == null) {
         return false;
      }

      if (!screen.getClass().getName().startsWith("net.minecraft.client.gui.screens.options.")) {
         return false;
      }

      for (GuiEventListener child : screen.children()) {
         if (child != options && !(child instanceof StringWidget) && (!(child instanceof AbstractWidget widget) || !standardControl(widget))) {
            return false;
         }
      }

      if (options != null) {
         for (Object item : options.children()) {
            if (item instanceof SettingsListEntryAccessor entry) {
               for (OptionInstanceWidget option : entry.templar$options()) {
                  if (!standardControl(option.widget())) {
                     return false;
                  }
               }
            } else {
               if (!(item instanceof ContainerEventHandler container)) {
                  return false;
               }

               if (container.children().stream().anyMatch(child -> !(child instanceof StringWidget))) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   public static net.minecraft.client.gui.screens.Screen rootParent(net.minecraft.client.gui.screens.Screen current) {
      Set<net.minecraft.client.gui.screens.Screen> visited = Collections.newSetFromMap(new IdentityHashMap<>());
      net.minecraft.client.gui.screens.Screen screen = current;

      while (screen != null && visited.add(screen)) {
         if (screen instanceof OptionsScreen root) {
            return root.getLastScreen();
         }

         if (screen instanceof OptionsSubScreen sub) {
            screen = ((SettingsSubScreenAccessor)sub).templar$lastScreen();
         } else if (screen instanceof SettingsTabScreen mod) {
            screen = mod.vanilla();
         } else {
            screen = parents.get(screen);
         }
      }

      return null;
   }
}
