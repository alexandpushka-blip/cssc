package tech.templar.util.ui;
import tech.templar.util.world.Options;
import tech.templar.ui.Screen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.FontOptionsScreen;
import net.minecraft.client.gui.screens.options.MouseSettingsScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundSource;
import tech.templar.base.mixins.SettingsOptionAccessor;

public final class SearchIndex {
   public final Map<String, String> english = new HashMap<>();
   public final Map<String, String> russian = new HashMap<>();
   public final List<Entry> results = new ArrayList<>();
   public static String revealKey;

   public SearchIndex(net.minecraft.client.gui.screens.Screen root, boolean global) {
      this.loadLanguage("en_us", this.english);
      this.loadLanguage("ru_ru", this.russian);
      if (global) {
         Minecraft mc = Minecraft.getInstance();
         net.minecraft.client.Options options = mc.options;
         Set<OptionInstance<?>> seen = Collections.newSetFromMap(new IdentityHashMap<>());
         this.add(options.fov(), parent -> new OptionsScreen(parent, options, mc.level != null), root, seen);
         this.collect(VideoSettingsScreen.class, parent -> new VideoSettingsScreen(parent, mc, options), root, seen);
         this.collect(ChatOptionsScreen.class, parent -> new ChatOptionsScreen(parent, options), root, seen);
         this.collect(MouseSettingsScreen.class, parent -> new MouseSettingsScreen(parent, options), root, seen);
         this.collect(ControlsScreen.class, parent -> new ControlsScreen(parent, options), root, seen);
         this.collect(FontOptionsScreen.class, parent -> new FontOptionsScreen(parent, options), root, seen);

         for (SoundSource source : SoundSource.values()) {
            this.add(options.getSoundSourceOptionInstance(source), parent -> new SoundOptionsScreen(parent, options), root, seen);
         }

         for (String accessor : List.of("soundDevice", "showSubtitles", "directionalAudio", "musicFrequency", "musicToast")) {
            try {
               this.add(
                  (OptionInstance<?>)net.minecraft.client.Options.class.getMethod(accessor).invoke(options),
                  parent -> new SoundOptionsScreen(parent, options),
                  root,
                  seen
               );
            } catch (ReflectiveOperationException reflectiveOperationException) {
            }
         }

         this.add(options.mainHand(), parent -> new SkinCustomizationScreen(parent, options), root, seen);
         this.collect(AccessibilityOptionsScreen.class, parent -> new AccessibilityOptionsScreen(parent, options), root, seen);

         for (String accessor : List.of("inGameNotification", "sharePresence", "allowServerListing", "realmsNotifications")) {
            try {
               this.add(
                  (OptionInstance<?>)net.minecraft.client.Options.class.getMethod(accessor).invoke(options),
                  parent -> new OnlineOptionsScreen(parent, options),
                  root,
                  seen
               );
            } catch (ReflectiveOperationException localReflectiveOperationException) {
            }
         }
      }
   }

   public void loadLanguage(String language, Map<String, String> target) {
      try {
         ResourceManager resources = Minecraft.getInstance().getResourceManager();

         for (String namespace : resources.getNamespaces()) {
            for (Resource resource : resources.getResourceStack(Identifier.fromNamespaceAndPath(namespace, "lang/" + language + ".json"))) {
               try (InputStreamReader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                  JsonObject object = JsonParser.parseReader(reader).getAsJsonObject();
                  object.entrySet().forEach(entry -> target.put((String)entry.getKey(), ((JsonElement)entry.getValue()).getAsString()));
               }
            }
         }
      } catch (Exception exception) {
      }
   }

   public void annotate(Entry entry) {
      entry.english = entry.english + " " + this.english.getOrDefault(entry.key(), "") + " " + this.russian.getOrDefault(entry.key(), "");
   }

   public void collect(
      Class<?> type,
      Function<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen> factory,
      net.minecraft.client.gui.screens.Screen root,
      Set<OptionInstance<?>> seen
   ) {
      for (Method method : type.getDeclaredMethods()) {
         if (Modifier.isStatic(method.getModifiers())
            && method.getReturnType() == OptionInstance[].class
            && Arrays.equals(method.getParameterTypes(), new Class[]{net.minecraft.client.Options.class})) {
            try {
               method.setAccessible(true);

               for (OptionInstance<?> option : (OptionInstance[])method.invoke(null, Minecraft.getInstance().options)) {
                  this.add(option, factory, root, seen);
               }
            } catch (ReflectiveOperationException reflectiveOperationException) {
            }
         }
      }
   }

   public void add(
      OptionInstance<?> option,
      Function<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen> factory,
      net.minecraft.client.gui.screens.Screen root,
      Set<OptionInstance<?>> seen
   ) {
      if (seen.add(option)) {
         Component caption = ((SettingsOptionAccessor)(Object)option).templar$caption();
         net.minecraft.client.gui.components.Button action = net.minecraft.client.gui.components.Button.builder(caption, button -> {
            Entry entryx = Entry.from(button, option, "");
            revealKey = entryx.key();
            Minecraft.getInstance().gui.setScreen(factory.apply(root));
         }).build();
         Entry entry = new Entry(caption, action, null, "");
         this.annotate(entry);
         this.results.add(entry);
      }
   }

   public List<Entry> find(String query) {
      return this.results.stream().filter(entry -> entry.matches(query)).toList();
   }
}
