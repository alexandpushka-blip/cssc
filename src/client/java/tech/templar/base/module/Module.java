package tech.templar.base.module;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.setting.ActionType;
import tech.templar.base.setting.Bind;
import tech.templar.base.setting.Setting;
import tech.templar.features.module.visuals.ClientSounds;
import tech.templar.render.BlurAware;
import tech.templar.ui.NotificationService;
import tech.templar.util.render.Animation;
import tech.templar.util.math.Easing;

import java.util.ArrayList;
import java.util.List;
import lombok.Generated;

public abstract class Module implements BlurAware, Listener {
   public final Info info;
   public final Bind bind = new Bind(-1, ActionType.TOGGLE);
   public final Animation animation = new Animation(250L, Easing.EASE_OUT_QUAD);
   public final Animation favoriteAnimation = new Animation(220L, Easing.EASE_OUT_QUAD);
   public boolean enabled;
   public List<Setting<?>> settingsCache;
   public boolean toggleIgnore;
   public boolean hidden;
   public boolean favorite;

   public Module() {
      ModuleInfo moduleInfo = this.getClass().getAnnotation(ModuleInfo.class);
      if (moduleInfo.enabled()) {
         this.setEnabled(true);
      }

      this.info = new Info(moduleInfo.name(), moduleInfo.desc(), moduleInfo.category());
      this.bind.setKey(moduleInfo.key());
   }

   public void setEnabled(boolean enabled) {
      if (!this.toggleIgnore) {
         if (this.enabled == enabled) {
            return;
         }

         this.enabled = enabled;
         tech.templar.config.ConfigManager.markDirty();
         if (enabled) {
            this.onEnable();
         } else {
            this.onDisable();
         }

         if (mc.player != null) {
            ClientSounds.playToggle(enabled);
         }

         if (mc.player != null && !this.hidden) {
            NotificationService.moduleToggled(this, enabled);
         }
      }
   }

   public void onEnable() {
      EventBus.register(this);
   }

   public void onDisable() {
      EventBus.unregister(this);
   }

   public List<Setting<?>> getSettings() {
      if (this.settingsCache != null) {
         return this.settingsCache;
      }

      java.lang.reflect.Field[] fields = this.getClass().getDeclaredFields();
      List<Setting<?>> discovered = new ArrayList<>(fields.length);

      for (java.lang.reflect.Field field : fields) {
         try {
            field.setAccessible(true);
            if (field.get(this) instanceof Setting<?> setting) {
               discovered.add(setting);
            }
         } catch (IllegalAccessException e) {
            e.printStackTrace();
         }
      }

      this.settingsCache = discovered;

      for (Setting<?> setting : this.settingsCache) {
         setting.setModule(this);
      }

      return this.settingsCache;
   }

   @Generated
   public Info getInfo() {
      return this.info;
   }

   @Generated
   public Bind getBind() {
      return this.bind;
   }

   @Generated
   public Animation getAnimation() {
      return this.animation;
   }

   @Generated
   public Animation getFavoriteAnimation() {
      return this.favoriteAnimation;
   }

   @Generated
   public boolean isEnabled() {
      return this.enabled;
   }

   @Generated
   public List<Setting<?>> getSettingsCache() {
      return this.settingsCache;
   }

   @Generated
   public boolean isToggleIgnore() {
      return this.toggleIgnore;
   }

   @Generated
   public boolean isHidden() {
      return this.hidden;
   }

   @Generated
   public boolean isFavorite() {
      return this.favorite;
   }

   @Generated
   public Module(Info info, boolean enabled, List<Setting<?>> settingsCache, boolean toggleIgnore, boolean hidden, boolean favorite) {
      this.info = info;
      this.enabled = enabled;
      this.settingsCache = settingsCache;
      this.toggleIgnore = toggleIgnore;
      this.hidden = hidden;
      this.favorite = favorite;
   }

   @Generated
   public void setToggleIgnore(boolean toggleIgnore) {
      this.toggleIgnore = toggleIgnore;
   }

   @Generated
   public void setHidden(boolean hidden) {
      this.hidden = hidden;
   }

   @Generated
   public void setFavorite(boolean favorite) {
      this.favorite = favorite;
   }
}
