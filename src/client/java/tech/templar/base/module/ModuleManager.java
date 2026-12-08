package tech.templar.base.module;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Move;
import tech.templar.base.setting.ActionType;
import tech.templar.base.setting.Bind;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.base.setting.Value;
import tech.templar.base.event.GetBindEvent;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.PreMotionEvent;
import tech.templar.base.event.RenderOverlayEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.render.BlurAware;
import tech.templar.ui.ClickGui;
import tech.templar.util.world.Flight;
import tech.templar.util.system.TaskScheduler;
import tech.templar.util.render.Timer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import lombok.Generated;
import tech.templar.Templar;
import tech.templar.features.module.combat.AntiBot;
import tech.templar.features.module.combat.AutoTotem;
import tech.templar.features.module.combat.AutoSwap;
import tech.templar.features.module.combat.AutoWeb;
import tech.templar.features.module.combat.CrystalAura;
import tech.templar.features.module.combat.TriggerBot;
import tech.templar.features.module.combat.KillAura;
import tech.templar.features.module.misc.ItemScroller;
import tech.templar.features.module.misc.AutoTpaccept;
import tech.templar.features.module.misc.NameProtect;
import tech.templar.features.module.misc.RPSpoofer;
import tech.templar.features.module.movement.AirStuck;
import tech.templar.features.module.movement.AutoSprint;
import tech.templar.features.module.movement.GuiMove;
import tech.templar.features.module.movement.NoSlow;
import tech.templar.features.module.movement.NoWeb;
import tech.templar.features.module.movement.NoJumpDelay;
import tech.templar.features.module.movement.ElytraMotion;
import tech.templar.features.module.movement.ElytraTarget;
import tech.templar.features.module.visuals.Ambience;
import tech.templar.features.module.visuals.Fullbright;
import tech.templar.features.module.visuals.JumpCircles;
import tech.templar.features.module.visuals.ClientSounds;
import tech.templar.features.module.visuals.Interface;
import tech.templar.features.module.visuals.Lines;
import tech.templar.features.module.visuals.Particles;
import tech.templar.features.module.visuals.Trails;
import tech.templar.features.module.visuals.HitEffect;
import tech.templar.features.module.visuals.Removals;
import tech.templar.features.module.visuals.Hands;
import tech.templar.features.module.visuals.TargetESP;
import tech.templar.features.module.visuals.NameTags;
import tech.templar.features.module.visuals.SwingAnimations;
import tech.templar.features.module.visuals.ViewModel;
import tech.templar.features.module.cosmetics.CosmeticsMenu;
import tech.templar.features.module.player.ElytraSwap;
import tech.templar.features.module.player.ClickAction;
import tech.templar.features.module.player.NoPush;
import tech.templar.features.module.player.AutoTool;
public class ModuleManager implements Listener, BlurAware {
   public final List<Module> modules = new ArrayList<>();
   public final Map<Class<? extends Module>, Module> modulesByClass = new HashMap<>();
   public final Map<String, Module> modulesByName = new HashMap<>();
   public final Map<Value, String> heldModes = new IdentityHashMap<>();
   public final Map<Size, Float> heldSliders = new IdentityHashMap<>();
   public boolean checkboxAnimationsVisible;

   public ModuleManager() {
      Module[] localModule = new Module[]{
          new CrystalAura(),
           new TriggerBot(),
           new KillAura(),
          new AutoSwap(),
          new AutoWeb(),
          new AutoTotem(),
          new AntiBot(),
         new AutoSprint(),
          new GuiMove(),
          new NoSlow(),
          new NoWeb(),
          new NoJumpDelay(),
          new ElytraMotion(),
          new ElytraTarget(),
          new AirStuck(),
           new Interface(),
           new ClientSounds(),
           new Fullbright(),
            new TargetESP(),
          new Lines(),
          new Particles(),
          new HitEffect(),
          new Trails(),
          new Ambience(),
           new JumpCircles(),
         new NameTags(),
         new Removals(),
         new Hands(),
         new SwingAnimations(),
         new ViewModel(),
          new ItemScroller(),
          new ElytraSwap(),
          new ClickAction(),
          new NoPush(),
          new AutoTool(),
           new AutoTpaccept(),
           new NameProtect(),
           new RPSpoofer(),
           new CosmeticsMenu()
      };
      this.registerModules(localModule);
      EventBus.register(this);
   }

   public <T extends Module> T find(Class<T> clazz) {
      Module exactMatch = this.modulesByClass.get(clazz);
      if (exactMatch != null) {
         return clazz.cast(exactMatch);
      }

      for (Module candidate : this.modules) {
         if (clazz.isAssignableFrom(candidate.getClass())) {
            return clazz.cast(candidate);
         }
      }

      return null;
   }

   public <T extends Module> T find(String name) {
      return (T)(name != null && !name.isBlank() ? this.modulesByName.get(name) : null);
   }

   public void registerModules(Module... moduleArray) {
      for (Module module : moduleArray) {
         this.modules.add(module);
         this.modulesByClass.putIfAbsent(module.getClass().asSubclass(Module.class), module);
         this.modulesByName.putIfAbsent(module.getInfo().name(), module);
      }
   }

   public void updateAnimations(boolean guiVisible) {
      for (Module module : this.modules) {
         module.getAnimation().animate(module.isEnabled());
         module.getAnimation().update();
         if (guiVisible) {
            for (Setting<?> setting : module.getSettings()) {
               if (setting instanceof Glow checkbox) {
                  if (!this.checkboxAnimationsVisible) {
                     checkbox.getAnimation().setValue(checkbox.getValue() ? 1.0 : 0.0);
                  } else {
                     checkbox.getAnimation().animate(checkbox.getValue());
                     checkbox.getAnimation().update();
                  }
               }
            }
         }
      }

      this.checkboxAnimationsVisible = guiVisible;
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof RenderOverlayEvent) {
          ClickGui clickGui = Templar.getInstance().getClickGui();
          boolean guiVisible = mc.gui.screen() == clickGui || clickGui.animation.getValue() != 0.0;
          this.updateAnimations(guiVisible);
      }

      if (event instanceof GetBindEvent e) {
         this.handleBindings(e.getBind());
      }

      if (event instanceof Move e && (!TaskScheduler.checkTasks() || !TaskScheduler.checkTasksPostMotion() || !TaskScheduler.checkTasksPreMotion())) {
         TaskScheduler.updateTasks(e);
      }

      if (event instanceof TickEvent) {
         TaskScheduler.updateTasksTick();
         TaskScheduler.updateTimeTasksTick();
      }

      if (event instanceof PostMotionEvent) {
         TaskScheduler.updateTasksPostMotion();
         TaskScheduler.updateTimeTasksPostMotion();
      }

      if (event instanceof PreMotionEvent) {
         TaskScheduler.updateTasksPreMotion();
      }
   }

   public void handleBindings(Bind input) {
      if (input.getKey() != -1 && mc.gui.screen() == null) {
         for (Module module : this.modules) {
            if (module instanceof CosmeticsMenu) {
               continue;
            }

            this.applyModuleBind(module, input);

            for (Setting<?> setting : List.copyOf(module.getSettings())) {
               if (setting.isVisible()) {
                  if (setting instanceof Glow checkbox) {
                     this.applyBooleanBind(checkbox, input);
                  } else if (setting instanceof Size slider) {
                     this.applySliderBind(slider, input);
                  } else if (setting instanceof ColorMode mode) {
                     this.applyModeBind(mode, input);
                  } else if (setting instanceof Targets multiMode) {
                     for (Glow checkbox : multiMode.getValues()) {
                        if (checkbox.isVisible()) {
                           this.applyBooleanBind(checkbox, input);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void applyModuleBind(Module module, Bind input) {
      Bind configured = module.getBind();
      if (this.matches(configured, input)) {
         if (configured.getActionType() == ActionType.HOLD) {
            module.setEnabled(input.getActionType() == ActionType.TOGGLE);
         } else if (input.getActionType() == ActionType.TOGGLE) {
            module.setEnabled(!module.isEnabled());
         }
      }
   }

   public void applyBooleanBind(Glow checkbox, Bind input) {
      Bind configured = checkbox.getBind();
      if (this.matches(configured, input)) {
         if (configured.getActionType() == ActionType.HOLD) {
            checkbox.setValue(input.getActionType() == ActionType.TOGGLE);
         } else if (input.getActionType() == ActionType.TOGGLE) {
            checkbox.setValue(!checkbox.getValue());
         }
      }
   }

   public void applyModeBind(ColorMode mode, Bind input) {
      for (Value option : mode.getValues()) {
         Bind configured = option.getBind();
         if (this.matches(configured, input)) {
            if (configured.getActionType() == ActionType.HOLD) {
               if (input.getActionType() == ActionType.TOGGLE) {
                  this.heldModes.putIfAbsent(option, mode.getValue());
                  mode.setValue(option.getValue());
               } else {
                  String previous = this.heldModes.remove(option);
                  if (previous != null) {
                     mode.setValue(previous);
                  }
               }
            } else if (input.getActionType() == ActionType.TOGGLE) {
               mode.setValue(option.getValue());
            }
            break;
         }
      }
   }

   public void applySliderBind(Size slider, Bind input) {
      Bind configured = slider.getBind();
      if (this.matches(configured, input)) {
         if (configured.getActionType() == ActionType.HOLD) {
            if (input.getActionType() == ActionType.TOGGLE) {
               this.heldSliders.putIfAbsent(slider, slider.getValue());
               slider.setValue(slider.normalize(slider.getBindValue()));
            } else {
               Float previous = this.heldSliders.remove(slider);
               if (previous != null) {
                  slider.setValue(previous);
               }
            }
         } else if (input.getActionType() == ActionType.TOGGLE) {
            slider.toggleBindValue();
         }
      }
   }

   public boolean matches(Bind configured, Bind input) {
      return configured.getKey() != -1 && configured.getKey() == input.getKey();
   }

   @Generated
   public List<Module> getModules() {
      return this.modules;
   }

   @Generated
   public boolean isCheckboxAnimationsVisible() {
      return this.checkboxAnimationsVisible;
   }
}
