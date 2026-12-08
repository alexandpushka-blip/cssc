package tech.templar.features.module.cosmetics;

import tech.templar.base.event.Event;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.Templar;

@ModuleInfo(
   name = "Cosmetics Menu",
   desc = "Открывает меню косметики",
   category = Category.Cosmetics
)
public final class CosmeticsMenu extends Module {
   public CosmeticsMenu() {
      this.hidden = true;
   }

   @Override
   public void onEvent(Event event) {
   }

   @Override
   public void onEnable() {
      super.onEnable();
      var gui = Templar.getInstance().getClickGui();
      if (gui == null || !gui.openCosmeticsFromMenu()) {
         this.setEnabled(false);
      }
   }
}
