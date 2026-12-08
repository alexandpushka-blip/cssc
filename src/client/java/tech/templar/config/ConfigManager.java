package tech.templar.config;
import tech.templar.base.setting.ActionType;
import tech.templar.base.setting.Bind;
import tech.templar.base.setting.ColorMode;
import tech.templar.config.Config;
import tech.templar.cosmetics.CosmeticCatalog;
import tech.templar.cosmetics.ItemSkinCatalog;
import tech.templar.features.module.movement.AutoSprint;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Multipoints;
import tech.templar.base.module.Module;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.base.setting.Value;
import tech.templar.auth.AltManager;
import tech.templar.auth.Alts;
import tech.templar.render.particle.Burst;
import tech.templar.render.BlurAware;
import tech.templar.render.CustomColor;
import tech.templar.ui.NotificationService;
import tech.templar.ui.HudManager;
import tech.templar.ui.ThemeManager;
import tech.templar.util.combat.Arrow;
import tech.templar.util.render.Dissolve;
import tech.templar.util.player.Friend;
import tech.templar.util.script.Macro;
import tech.templar.util.ui.Message;
import tech.templar.util.player.Staff;
import tech.templar.util.player.SwapKey;
import tech.templar.util.player.SwitchToOfflineUtil;
import tech.templar.world.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import tech.templar.Templar;

public class ConfigManager implements BlurAware {
   public final java.nio.file.Path rootDir = Paths.get("Templar");
   public final java.nio.file.Path configsDir = this.rootDir.resolve("config");
   public final java.nio.file.Path macros_file;
   public final java.nio.file.Path friends_file;
   public final java.nio.file.Path staff_file;
   public final java.nio.file.Path alts_file;
   public final java.nio.file.Path login_passwords_file;
   public final Gson GSON;
   public final ScheduledExecutorService autosaveExecutor;
   private static volatile boolean dirty;
   private long autosaveTicks;
   private final JsonObject defaults = new JsonObject();

   public static void markDirty() {
      dirty = true;
   }

   public ConfigManager() {
      java.nio.file.Path path = this.rootDir;
      this.macros_file = path.resolve("macros.json");
      this.friends_file = this.rootDir.resolve("friends.json");
      this.staff_file = this.rootDir.resolve("staff.json");
      this.alts_file = this.rootDir.resolve("alts.json");
      this.login_passwords_file = this.rootDir.resolve("login_passwords.json");
      this.GSON = new GsonBuilder().setPrettyPrinting().create();
      this.autosaveExecutor = Executors.newSingleThreadScheduledExecutor();
      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         this.defaults.add(module.getInfo().name(), this.serializeModule(module));
      }
      this.saveThemeState(this.defaults);
      this.saveSwapManagerState(this.defaults);
      this.cleanPredictionConfigs();
      this.load("autocfg", false);
      this.startAutoSave();
   }

   private JsonObject readModuleConfig(java.nio.file.Path file) throws IOException {
      JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
      if (MigrateUtil.removePredictionState(root)) {
         Files.writeString(file, this.GSON.toJson(root), StandardOpenOption.TRUNCATE_EXISTING);
      }
      return root;
   }

   private void cleanPredictionConfigs() {
      if (!Files.isDirectory(this.configsDir)) {
         return;
      }
      try (Stream<java.nio.file.Path> paths = Files.list(this.configsDir)) {
         for (java.nio.file.Path file : paths.filter(Files::isRegularFile)
            .filter(path -> path.getFileName().toString().endsWith(".json")).toList()) {
            try {
               this.readModuleConfig(file);
            } catch (Exception exception) {
               exception.printStackTrace();
            }
         }
      } catch (IOException exception) {
         exception.printStackTrace();
      }
   }

   public synchronized void reset() {
      var client = Templar.getInstance();
      var moduleManager = client.getModuleManager();
      NotificationService.setSuppressed(true);
      try {
         moduleManager.heldModes.clear();
         moduleManager.heldSliders.clear();
         for (Module module : moduleManager.getModules()) {
            module.setEnabled(false);
         }

         for (Module module : moduleManager.getModules()) {
            JsonObject state = this.defaults.getAsJsonObject(module.getInfo().name());
            JsonObject settings = state.getAsJsonObject("settings");
            for (Setting<?> setting : module.getSettings().stream()
               .filter(value -> !value.isCloned())
               .sorted(Comparator.comparingInt(value -> value instanceof Arrow ? 1 : 0))
               .toList()) {
               JsonElement value = settings.get(setting.getName());
               if (setting instanceof Arrow arrow) {
                  this.loadStackSetting(arrow, value);
               } else if (value != null) {
                  this.loadSettingValue(setting, value);
               }
            }

            this.clearBind(module.getBind());
            for (Setting<?> setting : List.copyOf(module.getSettings())) {
               this.clearSettingBind(setting);
            }
            module.setHidden(state.has("hidden") && state.get("hidden").getAsBoolean());
            module.setFavorite(state.has("favorite") && state.get("favorite").getAsBoolean());
         }

         this.loadThemeState(this.defaults.getAsJsonObject("themeManager"));
         this.loadSwapManagerState(this.defaults.getAsJsonObject("swapManager"));
         for (Value value : swapManager.getSwapMode().getValues()) {
            this.clearBind(value.getBind());
         }
         for (Macro macro : client.getMacroManager().getMacros()) {
            macro.setKey(-1);
         }
         CosmeticCatalog.clear();
         ItemSkinCatalog.SWORDS.clear();
         ItemSkinCatalog.MACES.clear();
         ItemSkinCatalog.BOWS.clear();

         for (Module module : moduleManager.getModules()) {
            JsonObject state = this.defaults.getAsJsonObject(module.getInfo().name());
            if (module instanceof AutoSprint autoSprint) {
               autoSprint.getKeepSprint().setValue(false);
               module.setEnabled(true);
            } else {
               module.setEnabled(state.get("enabled").getAsBoolean());
            }
         }
         markDirty();
         this.save("autocfg");
      } finally {
         NotificationService.setSuppressed(false);
      }
   }

   public void startAutoSave() {
      this.autosaveExecutor.scheduleAtFixedRate(() -> {
         try {
            this.autosaveTicks++;
            if (dirty || this.autosaveTicks % 36L == 0L) {
               dirty = false;
               this.save("autocfg");
            }
         } catch (Exception e) {
            e.printStackTrace();
         }
      }, 5L, 5L, TimeUnit.SECONDS);
   }

   public void shutdown() {
      this.autosaveExecutor.shutdown();
      this.save("autocfg");
   }

   public void save(String text) {
      try {
         this.ensureConfigDirectory();
         java.nio.file.Path path = this.configsDir.resolve(text + ".json");
         this.saveModules(path);
         this.saveMacros();
         this.saveFriends();
         this.saveStaff();
         this.saveAlts();
      } catch (Exception exception) {
         exception.printStackTrace();
      }
   }

   public void saveAccounts() {
      this.saveAlts();
   }

   public void saveExcluded(String text, Module module) {
      try {
         this.ensureConfigDirectory();
         java.nio.file.Path path = this.configsDir.resolve(text + ".json");
         this.saveExcluded(path, module);
      } catch (Exception exception) {
         exception.printStackTrace();
      }
   }

   public void saveIncluded(String text, Module module) {
      try {
         this.ensureConfigDirectory();
         java.nio.file.Path path = this.configsDir.resolve(text + ".json");
         this.saveIncluded(path, module);
      } catch (Exception exception) {
         exception.printStackTrace();
      }
   }

   public void loadSettingsByContains(String text, String... includedNames) {
      java.nio.file.Path path = this.configsDir.resolve(text + ".json");
      if (Files.exists(path)) {
         try {
            JsonObject json = this.readModuleConfig(path);
            MigrateUtil.migrate(json);
            if (!json.has("BlockGhoster") && json.has("BlockExploit")) {
               json.add("BlockGhoster", json.remove("BlockExploit"));
            }

            for (Module module : Templar.getInstance().getModuleManager().getModules()) {
               String localText = module.getInfo().name();
               if (json.has(localText) && json.get(localText).isJsonObject()) {
                  JsonObject localJson = json.getAsJsonObject(localText);
                  if (localJson.has("settings") && localJson.get("settings").isJsonObject()) {
                     JsonObject json2 = localJson.getAsJsonObject("settings");
                     migrateNoRenderHiddenElements(localText, json2);

                     for (Setting localSetting : module.getSettings()
                        .stream()
                        .filter(setting -> !setting.isCloned())
                        .sorted(Comparator.comparingInt(setting -> setting instanceof Arrow ? 1 : 0))
                        .toList()) {
                        String text2 = localSetting.getName();
                        if (!this.containsAny(text2, includedNames) || !json2.has(text2)) {
                           continue;
                        }

                        try {
                           // Reuse the full-load logic so every setting type (CustomColor, Size, ColorMode,
                           // Message, Multipoints, SwapKey, Targets, Arrow, ...) stays in sync with loadModules.
                           this.loadModuleSettingValue(localSetting, json2.get(text2));
                        } catch (Exception exception) {
                           // A damaged value must not discard the rest of the selective load.
                           exception.printStackTrace();
                        }

                        if (localJson.has("settingBinds") && localJson.get("settingBinds").isJsonObject()) {
                           JsonObject json5 = localJson.getAsJsonObject("settingBinds");
                           if (json5.has(text2)) {
                              try {
                                 this.loadSettingBind(localSetting, json5.get(text2));
                              } catch (Exception exception) {
                                 exception.printStackTrace();
                              }
                           }
                        }
                     }
                  }
               }
            }
         } catch (Exception exception) {
            exception.printStackTrace();
         }
      }
   }

   public boolean containsAny(String text, String... parts) {
      if (parts != null && parts.length != 0) {
         String lowerText = text.toLowerCase(Locale.ROOT);

         for (String part : parts) {
            if (part != null && !part.isEmpty() && lowerText.contains(part.toLowerCase(Locale.ROOT))) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public synchronized void saveModules(java.nio.file.Path file) {
      try {
         JsonObject root = new JsonObject();

         for (Module module : Templar.getInstance().getModuleManager().getModules()) {
            root.add(module.getInfo().name(), this.serializeModule(module));
         }

         this.saveThemeState(root);
         this.saveSwapManagerState(root);
         this.saveCosmeticsState(root);
         root.add("hudElements", HudManager.saveState());
         root.add("clickGui", this.serializeBind(Templar.getInstance().getClickGui().getBind()));
         Files.writeString(file, this.GSON.toJson(root), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   public synchronized void saveExcluded(java.nio.file.Path path, Module module) {
      try {
         JsonObject json = null;
         if (Files.exists(path)) {
            try {
               json = this.readModuleConfig(path);
            } catch (Exception exception) {
            }
         }

         JsonObject localJson = new JsonObject();
         String text = module.getInfo().name();

         for (Module localModule : Templar.getInstance().getModuleManager().getModules()) {
            if (localModule == module) {
               if (json != null && json.has(text) && json.get(text).isJsonObject()) {
                  localJson.add(text, json.getAsJsonObject(text));
               } else {
                  localJson.add(text, this.serializeModule(localModule));
               }
            } else {
               localJson.add(localModule.getInfo().name(), this.serializeModule(localModule));
            }
         }

         this.saveThemeState(localJson);
         this.saveSwapManagerState(localJson);
         this.saveCosmeticsState(localJson);
         localJson.add("clickGui", this.serializeBind(Templar.getInstance().getClickGui().getBind()));
         Files.writeString(path, this.GSON.toJson(localJson), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (Exception localException) {
         localException.printStackTrace();
      }
   }

   public synchronized void saveIncluded(java.nio.file.Path path, Module module) {
      try {
         JsonObject json = new JsonObject();
         json.add(module.getInfo().name(), this.serializeModule(module));
         this.saveThemeState(json);
         this.saveSwapManagerState(json);
         this.saveCosmeticsState(json);
         json.add("clickGui", this.serializeBind(Templar.getInstance().getClickGui().getBind()));
         Files.writeString(path, this.GSON.toJson(json), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (Exception exception) {
         exception.printStackTrace();
      }
   }

   public JsonObject serializeModule(Module module) {
      JsonObject obj = new JsonObject();
      obj.addProperty("enabled", module.isEnabled());
      if (module.isHidden()) {
         obj.addProperty("hidden", true);
      }

      if (module.isFavorite()) {
         obj.addProperty("favorite", true);
      }

      JsonObject bindObj = new JsonObject();
      bindObj.addProperty("key", module.getBind().getKey());
      bindObj.addProperty("action", module.getBind().getActionType().name());
      obj.add("bind", bindObj);
      JsonObject settingsObj = new JsonObject();

      for (Setting<?> setting : List.copyOf(module.getSettings())) {
         if (!setting.isCloned()) {
            if (setting instanceof Targets mms) {
               JsonObject modes = new JsonObject();

               for (Glow value : mms.getValues()) {
                  modes.add(value.getName(), this.serializeBooleanSetting(value));
               }

               settingsObj.add(mms.getName(), modes);
            } else if (setting instanceof Arrow stacks) {
               settingsObj.add(stacks.getName(), this.serializeStackSetting(stacks));
            } else if (setting.getValue() != null) {
               switch (setting) {
                  case Glow bs:
                     settingsObj.add(bs.getName(), this.serializeBooleanSetting(bs));
                     break;
                  case CustomColor cs:
                     settingsObj.addProperty(cs.getName(), cs.getValue());
                     break;
                  case Size ss:
                     settingsObj.addProperty(ss.getName(), ss.getValue());
                     break;
                  case ColorMode ms:
                     settingsObj.addProperty(ms.getName(), ms.getValue());
                     break;
                   case Message ss:
                      settingsObj.addProperty(ss.getName(), ss.getValue());
                      break;
                   case Multipoints points:
                      settingsObj.add(points.getName(), points.toJson());
                      break;
                  case SwapKey bs:
                     JsonObject bind = new JsonObject();
                     bind.addProperty("key", bs.getValue().getKey());
                     bind.addProperty("action", bs.getValue().getActionType().name());
                     settingsObj.add(bs.getName(), bind);
                     break;
                  default:
               }
            }
         }
      }

      obj.add("settings", settingsObj);
      JsonObject settingBinds = this.serializeSettingBinds(module);
      if (!settingBinds.isEmpty()) {
         obj.add("settingBinds", settingBinds);
      }

      return obj;
   }

   public JsonObject serializeSettingBinds(Module module) {
      JsonObject result = new JsonObject();

      for (Setting<?> setting : List.copyOf(module.getSettings())) {
         if (!setting.isCloned()) {
            if (setting instanceof Glow checkbox) {
               this.addBind(result, setting.getName(), checkbox.getBind());
            } else if (setting instanceof Size slider) {
               if (slider.getBind().getKey() != -1) {
                  JsonObject bind = this.serializeBind(slider.getBind());
                  bind.addProperty("value", slider.getBindValue());
                  result.add(setting.getName(), bind);
               }
            } else if (setting instanceof ColorMode mode) {
               JsonObject values = new JsonObject();

               for (Value value : mode.getValues()) {
                  this.addBind(values, value.getValue(), value.getBind());
               }

               if (!values.isEmpty()) {
                  result.add(setting.getName(), values);
               }
            } else if (setting instanceof Targets multiMode) {
               JsonObject values = new JsonObject();

               for (Glow value : multiMode.getValues()) {
                  this.addBind(values, value.getName(), value.getBind());
               }

               if (!values.isEmpty()) {
                  result.add(setting.getName(), values);
               }
            }
         }
      }

      return result;
   }

   public void addBind(JsonObject owner, String name, Bind bind) {
      if (bind.getKey() != -1) {
         owner.add(name, this.serializeBind(bind));
      }
   }

   public JsonObject serializeBind(Bind bind) {
      JsonObject object = new JsonObject();
      object.addProperty("key", bind.getKey());
      object.addProperty("action", bind.getActionType().name());
      return object;
   }

   public void clearSettingBinds(Module module) {
      for (Setting<?> setting : List.copyOf(module.getSettings())) {
         if (!setting.isCloned() && !(setting instanceof SwapKey)) {
            this.clearSettingBind(setting);
         }
      }
   }

   private void clearSettingBind(Setting<?> setting) {
      if (setting instanceof Glow checkbox) {
         this.clearBind(checkbox.getBind());
      } else if (setting instanceof Size slider) {
         this.clearBind(slider.getBind());
         slider.setBindValue(slider.getValue());
         slider.bindRestoreKey = -1;
         slider.middleRestoreValue = null;
         slider.lastMiddleClickTime = 0L;
      } else if (setting instanceof ColorMode mode) {
         for (Value value : mode.getValues()) {
            this.clearBind(value.getBind());
         }
      } else if (setting instanceof Targets multiMode) {
         for (Glow value : multiMode.getValues()) {
            this.clearSettingBind(value);
         }
      } else if (setting instanceof SwapKey key) {
         this.clearBind(key.getValue());
      }
   }

   public void clearBind(Bind bind) {
      bind.setKey(-1);
      bind.setActionType(ActionType.TOGGLE);
   }

   public void loadSettingBinds(Module module, JsonObject values) {
      for (Setting<?> setting : List.copyOf(module.getSettings())) {
         if (!setting.isCloned() && values.has(setting.getName())) {
            this.loadSettingBind(setting, values.get(setting.getName()));
         }
      }
   }

   public void loadSettingBind(Setting<?> setting, JsonElement element) {
      if (element != null && element.isJsonObject()) {
         JsonObject object = element.getAsJsonObject();
         if (setting instanceof Glow checkbox) {
            this.loadBind(checkbox.getBind(), object);
         } else if (setting instanceof Size slider) {
            this.loadBind(slider.getBind(), object);
            if (object.has("value")) {
               slider.setBindValue(object.get("value").getAsFloat());
            }
         } else if (setting instanceof ColorMode mode) {
            for (Value value : mode.getValues()) {
               if (object.has(value.getValue()) && object.get(value.getValue()).isJsonObject()) {
                  this.loadBind(value.getBind(), object.getAsJsonObject(value.getValue()));
               }
            }
         } else if (setting instanceof Targets multiMode) {
            for (Glow value : multiMode.getValues()) {
               if (object.has(value.getName()) && object.get(value.getName()).isJsonObject()) {
                  this.loadBind(value.getBind(), object.getAsJsonObject(value.getName()));
               }
            }
         }
      }
   }

   public void loadBind(Bind bind, JsonObject object) {
      if (object.has("key")) {
         bind.setKey(object.get("key").getAsInt());
      }

      if (object.has("action")) {
         bind.setActionType(ActionType.valueOf(object.get("action").getAsString()));
      }
   }

   public void saveMacros() {
      try {
         if (!Files.exists(this.rootDir)) {
            Files.createDirectories(this.rootDir);
         }

         JsonArray macrosArray = new JsonArray();

         for (Macro macro : Templar.getInstance().getMacroManager().getMacros()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", macro.getName());
            obj.addProperty("message", macro.getMessage());
            obj.addProperty("key", macro.getKey());
            obj.addProperty("guiOnly", macro.isGuiOnly());
            macrosArray.add(obj);
         }

         Files.writeString(this.macros_file, this.GSON.toJson(macrosArray), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (IOException e) {
         e.printStackTrace();
      }
   }

   public void saveFriends() {
      try {
         if (!Files.exists(this.rootDir)) {
            Files.createDirectories(this.rootDir);
         }

         JsonArray friendsArray = new JsonArray();

         for (Friend friend : Templar.getInstance().getFriendManager().getFriends()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", friend.getName());
            friendsArray.add(obj);
         }

         Files.writeString(this.friends_file, this.GSON.toJson(friendsArray), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (IOException e) {
         e.printStackTrace();
      }
   }

   public void saveStaff() {
      try {
         if (!Files.exists(this.rootDir)) {
            Files.createDirectories(this.rootDir);
         }

         JsonArray staffArray = new JsonArray();

         for (Staff staff : Templar.getInstance().getStaffManager().getStaffList()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", staff.name());
            staffArray.add(obj);
         }

         Files.writeString(this.staff_file, this.GSON.toJson(staffArray), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (IOException e) {
         e.printStackTrace();
      }
   }

   public void saveAlts() {
      try {
         if (!Files.exists(this.rootDir)) {
            Files.createDirectories(this.rootDir);
         }

         AltManager altManager = Templar.getInstance().getAltManager();
         JsonObject root = new JsonObject();
         root.addProperty("active", altManager.getActiveName());
         JsonArray altsArray = new JsonArray();

         for (Alts alt : altManager.getAlts()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", alt.getName());
            obj.addProperty("date", alt.getDate());
            obj.addProperty("pinned", alt.isPinned());
            obj.addProperty("lastServer", alt.getLastServer());
            obj.addProperty("microsoft", alt.isMicrosoft());
            if (alt.isMicrosoft()) {
               obj.addProperty("microsoftId", alt.getMicrosoftId());
            }

            altsArray.add(obj);
         }

         root.add("accounts", altsArray);
         Files.writeString(this.alts_file, this.GSON.toJson(root), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
      } catch (IOException e) {
         e.printStackTrace();
      }
   }

   public void load(String text) {
      this.load(text, true);
   }

   private void load(String text, boolean sound) {
      java.nio.file.Path path = this.configsDir.resolve(text + ".json");
      boolean exists = Files.exists(path);
      boolean loaded = false;
      boolean wasSuppressed = NotificationService.suppressed;
      NotificationService.setSuppressed(true);
      try {
         if (exists) {
            if (sound) {
               ConfigLoadSound.play();
            }
            loaded = this.loadModulesChecked(path);
         }
      } finally {
         try {
            // These stores are independent of the requested module config, including at startup.
            this.loadMacros();
            this.loadFriends();
            this.loadStaff();
            this.loadAlts();
         } finally {
            NotificationService.setSuppressed(wasSuppressed);
         }
      }

      if (exists && mc.player != null && !wasSuppressed) {
         if (loaded) {
            NotificationService.configLoaded(text);
         } else {
            NotificationService.info("Config", text + ": could not load all entries; see log");
         }
      }
   }

   public void saveLoginAndPassword(String text) {
      try {
         if (!Files.exists(this.rootDir)) {
            Files.createDirectories(this.rootDir);
         }

         JsonArray array;
         if (Files.exists(this.login_passwords_file)) {
            String localText = Files.readString(this.login_passwords_file);
            array = localText.isEmpty() ? new JsonArray() : (JsonArray)this.GSON.fromJson(localText, JsonArray.class);
         } else {
            array = new JsonArray();
         }

         JsonObject json = new JsonObject();
         json.addProperty("name", mc.getUser().getName());
         json.addProperty("password", text);
         array.add(json);
         Files.writeString(this.login_passwords_file, this.GSON.toJson(array), StandardOpenOption.CREATE);
      } catch (IOException iOException) {
         iOException.printStackTrace();
      }
   }

   public List<Config> getConfigs() {
      try {
         this.ensureConfigDirectory();

         try (Stream<java.nio.file.Path> stream = Files.list(this.configsDir)) {
            return stream.filter(x$0 -> Files.isRegularFile(x$0)).filter(path -> path.getFileName().toString().endsWith(".json")).map(path -> {
               String fileName = path.getFileName().toString();
               String name = fileName.substring(0, fileName.length() - 5);
               long modifiedAt = 0L;

               try {
                  modifiedAt = Files.getLastModifiedTime(path).toMillis();
               } catch (IOException ioException) {
               }

               return new Config(name, modifiedAt);
            }).sorted(Comparator.comparingLong(Config::modifiedAt).reversed().thenComparing(Config::name, String.CASE_INSENSITIVE_ORDER)).toList();
         }
      } catch (IOException e) {
         e.printStackTrace();
         return List.of();
      }
   }

   public boolean delete(String name) {
      try {
         this.ensureConfigDirectory();
         return Files.deleteIfExists(this.configsDir.resolve(name + ".json"));
      } catch (IOException e) {
         e.printStackTrace();
         return false;
      }
   }

   public static void migrateNoRenderHiddenElements(String moduleName, JsonObject settings) {
      if ("NoRender".equals(moduleName)) {
         String group = "Что скрывать";
         if (!settings.has(group) || settings.get(group).isJsonObject()) {
            JsonObject modes = settings.has(group) ? settings.getAsJsonObject(group) : new JsonObject();

            for (String legacy : new String[]{"Босс-бар", "Иконки эффектов", "Скорборд"}) {
               if (!modes.has(legacy) && settings.has(legacy)) {
                  modes.add(legacy, settings.get(legacy).deepCopy());
               }
            }

            if (!modes.isEmpty()) {
               settings.add(group, modes);
            }
         }
      }
   }

   public synchronized void loadModules(java.nio.file.Path file) {
      this.loadModulesChecked(file);
   }

   /**
    * Applies a stored module config and reports whether every stored entry was applied.
    * A damaged module or setting is logged and skipped, so one broken value no longer discards the rest of the config.
    */
   public synchronized boolean loadModulesChecked(java.nio.file.Path file) {
      if (!Files.isRegularFile(file)) {
         return false;
      }

      JsonObject root;
      try {
         root = this.readModuleConfig(file);
         MigrateUtil.migrate(root);
      } catch (Exception exception) {
         exception.printStackTrace();
         return false;
      }

      boolean complete = true;

      try {
         this.loadThemeState(root.has("themeManager") && root.get("themeManager").isJsonObject()
            ? root.getAsJsonObject("themeManager") : new JsonObject());
      } catch (Exception exception) {
         exception.printStackTrace();
         complete = false;
      }

      try {
         this.loadCosmeticsState(root);
      } catch (Exception exception) {
         exception.printStackTrace();
         complete = false;
      }

      try {
         if (root.has("hudElements") && root.get("hudElements").isJsonObject()) {
            HudManager.loadState(root.getAsJsonObject("hudElements"));
         }
      } catch (Exception exception) {
         exception.printStackTrace();
         complete = false;
      }

      try {
         var moduleManager = Templar.getInstance().getModuleManager();
         moduleManager.heldModes.clear();
         moduleManager.heldSliders.clear();
         if (root.has("clickGui") && root.get("clickGui").isJsonObject()) {
            this.loadBind(Templar.getInstance().getClickGui().getBind(), root.getAsJsonObject("clickGui"));
         }
      } catch (Exception exception) {
         exception.printStackTrace();
         complete = false;
      }

      if (!root.has("BlockGhoster") && root.has("BlockExploit")) {
         root.add("BlockGhoster", root.remove("BlockExploit"));
      }

      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         try {
            if (!this.loadModuleState(module, root)) {
               complete = false;
            }
         } catch (Exception exception) {
            exception.printStackTrace();
            complete = false;
         }
      }

      try {
         if (root.has("swapManager") && root.get("swapManager").isJsonObject()) {
            this.loadSwapManagerState(root.getAsJsonObject("swapManager"));
         }
      } catch (Exception exception) {
         exception.printStackTrace();
         complete = false;
      }

      return complete;
   }

   /** Applies one stored module entry; damaged values are skipped instead of aborting the whole config. */
   private boolean loadModuleState(Module module, JsonObject root) {
      String name = module.getInfo().name();
      String storedName = root.has(name) ? name : ("ClickAction".equals(name) && root.has("ClickPearl") ? "ClickPearl" : null);
      if (storedName == null) {
         return true;
      }

      JsonElement stored = root.get(storedName);
      if (!stored.isJsonObject()) {
         System.err.println("Templar: skipping damaged config entry for module " + name);
         return false;
      }

       JsonObject obj = stored.getAsJsonObject();
       boolean complete = true;
      boolean enabled = module.isEnabled();

      JsonElement enabledElement = obj.get("enabled");
      if (enabledElement != null && enabledElement.isJsonPrimitive()) {
         try {
            enabled = enabledElement.getAsBoolean();
         } catch (RuntimeException exception) {
            exception.printStackTrace();
            complete = false;
         }
      } else {
         System.err.println("Templar: missing enabled flag for module " + name);
         complete = false;
      }

      try {
         JsonElement bindElement = obj.get("bind");
         int bind = -1;
         ActionType bindAction = ActionType.TOGGLE;
         if (bindElement != null) {
            if (bindElement.isJsonObject()) {
               JsonObject bindObj = bindElement.getAsJsonObject();
               if (bindObj.has("key")) {
                  bind = bindObj.get("key").getAsInt();
               }

               if (bindObj.has("action")) {
                  bindAction = ActionType.valueOf(bindObj.get("action").getAsString());
               }
            } else if (bindElement.isJsonPrimitive()) {
               bind = bindElement.getAsInt();
            }
         }

         module.getBind().setKey(bind);
         module.getBind().setActionType(bindAction);
      } catch (RuntimeException exception) {
         exception.printStackTrace();
         complete = false;
      }

      try {
         module.setHidden(obj.has("hidden") && obj.get("hidden").getAsBoolean());
         module.setFavorite(obj.has("favorite") && obj.get("favorite").getAsBoolean());
      } catch (RuntimeException exception) {
         exception.printStackTrace();
         complete = false;
      }

      try {
         this.clearSettingBinds(module);
         if (obj.has("settingBinds") && obj.get("settingBinds").isJsonObject()) {
            this.loadSettingBinds(module, obj.getAsJsonObject("settingBinds"));
         }
      } catch (RuntimeException exception) {
         exception.printStackTrace();
         complete = false;
      }

      JsonElement settingsElement = obj.get("settings");
      if (settingsElement != null && settingsElement.isJsonObject()) {
         JsonObject settingsObj = settingsElement.getAsJsonObject();
         try {
            migrateNoRenderHiddenElements(name, settingsObj);
         } catch (RuntimeException exception) {
            exception.printStackTrace();
            complete = false;
         }

         for (Setting<?> setting : module.getSettings()
            .stream()
            .filter(settingx -> !settingx.isCloned())
            .sorted(Comparator.comparingInt(settingx -> settingx instanceof Arrow ? 1 : 0))
            .toList()) {
            if (!settingsObj.has(setting.getName())) {
               continue;
            }

            try {
               this.loadModuleSettingValue(setting, settingsObj.get(setting.getName()));
            } catch (RuntimeException exception) {
               System.err.println("Templar: skipping damaged setting " + name + "/" + setting.getName());
               exception.printStackTrace();
               complete = false;
            }
         }
      }

      try {
         if (enabled != module.isEnabled()) {
            module.setEnabled(enabled);
         }
      } catch (RuntimeException exception) {
         exception.printStackTrace();
         complete = false;
      }

      return complete;
   }

   private void loadModuleSettingValue(Setting<?> setting, JsonElement element) {
      switch (setting) {
         case Glow bs:
            this.loadBooleanSetting(bs, element);
            break;
         case CustomColor cs:
            cs.setValue(element.getAsInt());
            break;
         case Size ss:
            ss.setValue(element.getAsFloat());
            break;
          case ColorMode ms:
             ms.setValue(ms == ThemeManager.themeSetting() || ms == ThemeManager.backgroundSetting()
                ? themeString(element) : element.getAsString());
            break;
         case Message ss:
            ss.setValue(element.getAsString());
            break;
         case Multipoints points:
            points.fromJson(element);
            break;
         case Arrow ss:
            this.loadStackSetting(ss, element);
            break;
         case SwapKey bs:
            JsonObject bindObj = element.getAsJsonObject();
            bs.getValue().setKey(bindObj.get("key").getAsInt());
            bs.getValue().setActionType(ActionType.valueOf(bindObj.get("action").getAsString()));
            break;
         case Targets targets:
            JsonObject modes = element.getAsJsonObject();

            for (Glow value : targets.getValues()) {
               if (modes.has(value.getName())) {
                  this.loadBooleanSetting(value, modes.get(value.getName()));
               }
            }
            break;
         default:
      }
   }

   public JsonObject serializeStackSetting(Arrow setting) {
      JsonObject object = new JsonObject();
      JsonArray stacks = new JsonArray();

      for (ItemStack stack : setting.getStacks()) {
         JsonObject stackObject = this.serializeItemStack(stack);
         if (stackObject != null) {
            JsonObject profileSettings = this.serializeClonedSettings(setting, stack);
            if (!profileSettings.entrySet().isEmpty()) {
               stackObject.add("settings", profileSettings);
            }

            stacks.add(stackObject);
         }
      }

      object.add("stacks", stacks);
      JsonObject value = this.serializeItemStack(setting.getValue());
      if (value != null) {
         object.add("value", value);
      }

      return object;
   }

   public JsonObject serializeClonedSettings(Arrow owner, ItemStack stack) {
      JsonObject object = new JsonObject();

      for (Setting<?> setting : owner.getClonedSettings(stack)) {
         JsonElement value = this.serializeSettingValue(setting);
         if (value != null) {
            object.add(setting.getName(), value);
         }
      }

      return object;
   }

   public JsonElement serializeSettingValue(Setting<?> setting) {
      if (!(setting instanceof Targets multiMode)) {
         if (setting.getValue() == null) {
            return null;
         }

         return (JsonElement)(switch (setting) {
            case Glow value -> this.serializeBooleanSetting(value);
            case CustomColor value -> new JsonPrimitive(value.getValue());
            case Size value -> new JsonPrimitive(value.getValue());
            case ColorMode value -> new JsonPrimitive(value.getValue());
             case Message value -> new JsonPrimitive(value.getValue());
             case Multipoints value -> value.toJson();
            case SwapKey value -> {
               JsonObject bind = new JsonObject();
               bind.addProperty("key", value.getValue().getKey());
               bind.addProperty("action", value.getValue().getActionType().name());
               yield bind;
            }
            default -> null;
         });
      } else {
         JsonObject modes = new JsonObject();

         for (Glow value : multiMode.getValues()) {
            modes.add(value.getName(), this.serializeBooleanSetting(value));
         }

         return modes;
      }
   }

   public JsonElement serializeBooleanSetting(Glow setting) {
      JsonObject object = new JsonObject();
      object.addProperty("enabled", setting.getValue());
      JsonObject bind = new JsonObject();
      bind.addProperty("key", setting.getBind().getKey());
      bind.addProperty("action", setting.getBind().getActionType().name());
      object.add("bind", bind);
      return object;
   }

   public void loadBooleanSetting(Glow setting, JsonElement element) {
      if (element != null && !element.isJsonNull()) {
         if (element.isJsonPrimitive()) {
            setting.setValue(element.getAsBoolean());
         } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("enabled")) {
               setting.setValue(object.get("enabled").getAsBoolean());
            } else if (object.has("value")) {
               setting.setValue(object.get("value").getAsBoolean());
            }

            if (object.has("bind") && object.get("bind").isJsonObject()) {
               JsonObject bind = object.getAsJsonObject("bind");
               if (bind.has("key")) {
                  setting.getBind().setKey(bind.get("key").getAsInt());
               }

               if (bind.has("action")) {
                  try {
                     setting.getBind().setActionType(ActionType.valueOf(bind.get("action").getAsString()));
                  } catch (IllegalArgumentException illegalArgumentException) {
                     setting.getBind().setActionType(ActionType.TOGGLE);
                  }
               }
            }
         }
      }
   }

   public JsonObject serializeItemStack(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
         if (id == null) {
            return null;
         }

         JsonObject object = new JsonObject();
         object.addProperty("id", id.toString());
         object.addProperty("count", Math.max(1, stack.getCount()));

         try {
            ItemStack.CODEC.encodeStart(JsonOps.INSTANCE, stack).result().ifPresent(encoded -> object.add("data", encoded));
         } catch (Exception exception) {
         }

         return object;
      } else {
         return null;
      }
   }

   public void loadStackSetting(Arrow setting, JsonElement element) {
      setting.clearStacks();
      if (element != null && !element.isJsonNull()) {
         if (element.isJsonPrimitive()) {
            ItemStack stack = this.deserializeItemStack(element);
            if (!stack.isEmpty()) {
               setting.addStack(stack);
               ItemStack stored = setting.findByItemNameAndAttributes(stack);
               setting.ensureClonedSettings(stored);
               setting.setValue(stored);
            }
         } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            JsonElement stacksElement = object.get("stacks");
            if (stacksElement != null && stacksElement.isJsonArray()) {
               for (JsonElement stackElement : stacksElement.getAsJsonArray()) {
                  ItemStack stack = this.deserializeItemStack(stackElement);
                  if (!stack.isEmpty()) {
                     setting.addStack(stack);
                     ItemStack stored = setting.findByItemNameAndAttributes(stack);
                     setting.ensureClonedSettings(stored);
                     if (stackElement.isJsonObject()) {
                        JsonElement profileSettings = stackElement.getAsJsonObject().get("settings");
                        if (profileSettings != null && profileSettings.isJsonObject()) {
                           this.loadClonedSettings(setting, stored, profileSettings.getAsJsonObject());
                        }
                     }
                  }
               }
            }

            JsonElement valueElement = object.has("value") ? object.get("value") : object.get("selected");
            ItemStack value = this.deserializeItemStack(valueElement);
            if (!value.isEmpty()) {
               ItemStack stored = setting.findByItemNameAndAttributes(value);
               if (stored == null) {
                  setting.addStack(value);
                  stored = setting.findByItemNameAndAttributes(value);
               }

               setting.ensureClonedSettings(stored);
               setting.setValue(stored != null ? stored : value);
            }
         }
      }
   }

   public void loadClonedSettings(Arrow owner, ItemStack stack, JsonObject values) {
      for (Setting<?> setting : owner.ensureClonedSettings(stack)) {
         if (values.has(setting.getName())) {
            this.loadSettingValue(setting, values.get(setting.getName()));
         }
      }
   }

   public void loadSettingValue(Setting<?> setting, JsonElement element) {
      switch (setting) {
         case Glow value:
            this.loadBooleanSetting(value, element);
            break;
         case CustomColor value:
            value.setValue(element.getAsInt());
            break;
         case Size value:
            value.setValue(element.getAsFloat());
            break;
         case ColorMode value:
            value.setValue(element.getAsString());
            break;
         case Message value:
            value.setValue(element.getAsString());
            break;
         case Multipoints value:
            value.fromJson(element);
            break;
         case SwapKey value:
            JsonObject bind = element.getAsJsonObject();
            value.getValue().setKey(bind.get("key").getAsInt());
            value.getValue().setActionType(ActionType.valueOf(bind.get("action").getAsString()));
            break;
         case Targets value:
            label22: {
               JsonObject modes = element.getAsJsonObject();

               for (Glow mode : value.getValues()) {
                  if (modes.has(mode.getName())) {
                     this.loadBooleanSetting(mode, modes.get(mode.getName()));
                  }
               }
               break label22;
            }
         default:
      }
   }

   public ItemStack deserializeItemStack(JsonElement element) {
      if (element == null || element.isJsonNull()) {
         return ItemStack.EMPTY;
      }

      if (element.isJsonPrimitive()) {
         return this.deserializeItemStack(element.getAsString(), 1);
      }

      if (!element.isJsonObject()) {
         return ItemStack.EMPTY;
      }

      JsonObject object = element.getAsJsonObject();
      if (object.has("data")) {
         try {
            ItemStack stack = ItemStack.CODEC.parse(JsonOps.INSTANCE, object.get("data")).result().orElse(ItemStack.EMPTY);
            if (!stack.isEmpty()) {
               return stack;
            }
         } catch (Exception exception) {
         }
      }

      if (!object.has("id")) {
         return ItemStack.EMPTY;
      }

      int count = 1;
      if (object.has("count")) {
         try {
            count = Math.max(1, object.get("count").getAsInt());
         } catch (Exception localException) {
         }
      }

      return this.deserializeItemStack(object.get("id").getAsString(), count);
   }

   public ItemStack deserializeItemStack(String id, int count) {
      Identifier identifier = Identifier.tryParse(id);
      if (identifier == null) {
         return ItemStack.EMPTY;
      }

      Item item = (Item)BuiltInRegistries.ITEM.getOptional(identifier).orElse(null);
      return item == null ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, count));
   }

   public void saveCosmeticsState(JsonObject root) {
      JsonArray cosmetics = new JsonArray();
      for (int index : CosmeticCatalog.selectedIndices()) {
         cosmetics.add(index);
      }
      root.add("cosmetics", cosmetics);
      root.addProperty("sword", ItemSkinCatalog.SWORDS.selectedId());
      root.addProperty("mace", ItemSkinCatalog.MACES.selectedId());
      root.addProperty("bow", ItemSkinCatalog.BOWS.selectedId());
   }

   public void loadCosmeticsState(JsonObject root) {
      List<Integer> indices = new ArrayList<>();
      JsonElement cosmetics = root.get("cosmetics");
      if (cosmetics != null && cosmetics.isJsonArray()) {
         for (JsonElement element : cosmetics.getAsJsonArray()) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
               try {
                  indices.add(Integer.parseInt(element.getAsString()));
               } catch (NumberFormatException ignored) {
               }
            }
         }
      }
      CosmeticCatalog.replaceSelection(indices);
      for (ItemSkinCatalog catalog : List.of(ItemSkinCatalog.SWORDS, ItemSkinCatalog.MACES, ItemSkinCatalog.BOWS)) {
         JsonElement stored = root.get(catalog.type());
         catalog.restoreSelection(stored != null && stored.isJsonPrimitive() && stored.getAsJsonPrimitive().isString()
            ? stored.getAsString() : null);
      }
   }

   public void saveThemeState(JsonObject root) {
       JsonObject themeState = new JsonObject();
       themeState.addProperty("preset", ThemeManager.current().name());
       themeState.addProperty("background", ThemeManager.background());
       root.add("themeManager", themeState);
   }

   public void loadThemeState(JsonObject themeState) {
       ThemeManager.restoreByName(themeString(themeState.get("preset")));
       ThemeManager.setBackground(themeString(themeState.get("background")));
   }

   private static String themeString(JsonElement value) {
      return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : null;
   }

   public void saveSwapManagerState(JsonObject root) {
      JsonObject swapState = new JsonObject();
      swapState.addProperty("mode", swapManager.getSwapMode().getValue());
      root.add("swapManager", swapState);
   }

   public void loadSwapManagerState(JsonObject swapState) {
      if (swapState.has("mode")) {
         String storedMode = swapState.get("mode").getAsString();

         for (Value mode : swapManager.getSwapMode().getValues()) {
            if (mode.getValue().equalsIgnoreCase(storedMode)) {
               swapManager.getSwapMode().setValue(mode.getValue());
               return;
            }
         }
      }
   }

   public void loadMacros() {
      if (Files.exists(this.macros_file)) {
         try {
            String json = Files.readString(this.macros_file);
            JsonArray macrosArray = JsonParser.parseString(json).getAsJsonArray();
            var macroManager = Templar.getInstance().getMacroManager();
            List<tech.templar.util.script.Macro> loaded = new ArrayList<>();

            for (JsonElement element : macrosArray) {
               try {
                  if (!element.isJsonObject()) {
                     continue;
                  }

                  JsonObject obj = element.getAsJsonObject();
                  String name = obj.has("name") ? obj.get("name").getAsString() : "";
                  String message = obj.has("message") ? obj.get("message").getAsString() : "";
                  int key = obj.has("key") ? obj.get("key").getAsInt() : -1;
                  boolean guiOnly = obj.has("guiOnly") && obj.get("guiOnly").getAsBoolean();
                  if (!name.isEmpty() && !message.isEmpty()) {
                     tech.templar.util.script.Macro macro = new tech.templar.util.script.Macro(name, message, key);
                     macro.setGuiOnly(guiOnly);
                     loaded.add(macro);
                  }
               } catch (Exception e) {
                  // A damaged macro entry must not discard the rest or wipe the stored list.
                  e.printStackTrace();
               }
            }

            // Apply atomically so a malformed file never leaves a partially cleared list.
            macroManager.clearMacros();
            macroManager.getMacros().addAll(loaded);
         } catch (Exception e) {
            e.printStackTrace();
         }
      }
   }

   public void loadFriends() {
      if (Files.exists(this.friends_file)) {
         try {
            String json = Files.readString(this.friends_file);
            JsonArray friendsArray = JsonParser.parseString(json).getAsJsonArray();
            var friendManager = Templar.getInstance().getFriendManager();
            List<String> loaded = new ArrayList<>();

            for (JsonElement element : friendsArray) {
               try {
                  if (!element.isJsonObject()) {
                     continue;
                  }

                  JsonObject obj = element.getAsJsonObject();
                  String name = obj.has("name") ? obj.get("name").getAsString() : "";
                  if (!name.isEmpty()) {
                     loaded.add(name);
                  }
               } catch (Exception e) {
                  // A damaged friend entry must not discard the rest or wipe the stored list.
                  e.printStackTrace();
               }
            }

            friendManager.clearFriends();
            for (String name : loaded) {
               friendManager.addFriend(name);
            }
         } catch (Exception e) {
            e.printStackTrace();
         }
      }
   }

   public void loadStaff() {
      if (Files.exists(this.staff_file)) {
         try {
            String json = Files.readString(this.staff_file);
            JsonArray staffArray = JsonParser.parseString(json).getAsJsonArray();
            var staffManager = Templar.getInstance().getStaffManager();
            List<String> loaded = new ArrayList<>();

            for (JsonElement element : staffArray) {
               try {
                  if (!element.isJsonObject()) {
                     continue;
                  }

                  JsonObject obj = element.getAsJsonObject();
                  String name = obj.has("name") ? obj.get("name").getAsString() : "";
                  if (!name.isEmpty()) {
                     loaded.add(name);
                  }
               } catch (Exception e) {
                  // A damaged staff entry must not discard the rest or wipe the stored list.
                  e.printStackTrace();
               }
            }

            staffManager.clearStaff();
            for (String name : loaded) {
               staffManager.addStaff(name);
            }
         } catch (Exception e) {
            e.printStackTrace();
         }
      }
   }

   public void loadAlts() {
      if (Files.exists(this.alts_file)) {
         try {
            String json = Files.readString(this.alts_file);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            AltManager altManager = Templar.getInstance().getAltManager();
            String activeName = root.has("active") ? root.get("active").getAsString() : "";
            altManager.clearAlts();
            if (root.has("accounts") && root.get("accounts").isJsonArray()) {
               for (JsonElement element : root.getAsJsonArray("accounts")) {
                  JsonObject obj = element.getAsJsonObject();
                  String name = obj.has("name") ? obj.get("name").getAsString() : "";
                  if (!name.isEmpty()) {
                     String date = obj.has("date") ? obj.get("date").getAsString() : "";
                     boolean pinned = obj.has("pinned") && obj.get("pinned").getAsBoolean();
                     Alts alt = new Alts(name, date, pinned);
                     alt.setMicrosoft(obj.has("microsoft") && obj.get("microsoft").getAsBoolean());
                     if (obj.has("microsoftId") && obj.get("microsoftId").isJsonPrimitive()) {
                        try {
                           alt.setMicrosoftId(UUID.fromString(obj.get("microsoftId").getAsString()).toString());
                        } catch (IllegalArgumentException illegalArgumentException) {
                        }
                     }

                     if (obj.has("lastServer") && obj.get("lastServer").isJsonPrimitive()) {
                        String address = obj.get("lastServer").getAsString();
                        if (address.equalsIgnoreCase("mc.reallyworld.ru")) {
                           address = "mc.reallyworld.me";
                        }

                        if (address.length() <= 255 && !address.chars().anyMatch(Character::isWhitespace)) {
                           alt.setLastServer(address);
                        }
                     }

                     altManager.addAlt(alt);
                  }
               }
            }

            this.restoreActiveAltSession(altManager, activeName);
         } catch (Exception e) {
            e.printStackTrace();
         }
      }
   }

   public void restoreActiveAltSession(AltManager altManager, String activeName) {
      String clean = activeName == null ? "" : activeName.trim();
      if (clean.isEmpty()) {
         altManager.setActiveName("");
      } else {
         for (Alts alt : altManager.getAlts()) {
            if (alt.getName().equalsIgnoreCase(clean)) {
               altManager.setActiveName(alt.getName());
               if (!alt.isMicrosoft()) {
                  SwitchToOfflineUtil.switchToOffline(alt.getName());
               }

               return;
            }
         }

         altManager.setActiveName("");
      }
   }

   public void ensureConfigDirectory() throws IOException {
      if (!Files.exists(this.configsDir)) {
         Files.createDirectories(this.configsDir);
      }
   }
}
