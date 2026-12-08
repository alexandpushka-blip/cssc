package tech.templar.base.setting;
import tech.templar.base.module.Module;

public final class BindingTarget {
   public final Module module;
   public final Setting<?> setting;
   public final Object option;

   public BindingTarget(Module module, Setting<?> setting, Object option) {
      this.module = module;
      this.setting = setting;
      this.option = option;
   }

   public static BindingTarget module(Module module) {
      return new BindingTarget(module, null, null);
   }

   public static BindingTarget setting(Module module, Setting<?> setting) {
      return new BindingTarget(module, setting, null);
   }

   public static BindingTarget option(Module module, Setting<?> setting, Object option) {
      return new BindingTarget(module, setting, option);
   }

   public Bind bind() {
      if (this.setting == null) {
         return this.module.getBind();
      } else if (this.setting instanceof Size slider) {
         return slider.getBind();
      } else if (this.setting instanceof Glow checkbox) {
         return checkbox.getBind();
      } else if (this.option instanceof Value mode) {
         return mode.getBind();
      } else if (this.option instanceof Glow checkbox) {
         return checkbox.getBind();
      } else {
         throw new IllegalStateException("Unsupported bind target");
      }
   }

   public Size slider() {
      return this.setting instanceof Size slider ? slider : null;
   }

   public boolean isModule() {
      return this.setting == null;
   }

   public String label() {
      if (this.setting == null) {
         return this.module.getInfo().displayName();
      }

      String text;
      if (this.option == null) {
         text = "";
      } else {
         switch (this.option) {
            case Value mode:
               text = ": " + mode.getDisplayName();
               break;
            case Glow checkbox:
               text = ": " + checkbox.getDisplayName();
               break;
            default:
               text = "";
         }
      }

      String suffix = text;
      String moduleName = this.module == null ? "Setting" : this.module.getInfo().displayName();
      return moduleName + " · " + this.setting.getDisplayName() + suffix;
   }
}
