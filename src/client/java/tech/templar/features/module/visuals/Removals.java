package tech.templar.features.module.visuals;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tech.templar.Templar;
import tech.templar.base.event.Event;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Targets;

/**
 * Убирает выбранные визуальные эффекты, не меняя игровые механики.
 * Настройки проверяются в момент отрисовки/расчёта камеры, поэтому
 * переключение пунктов действует сразу.
 */
@ModuleInfo(
   name = "Removals",
   desc = "Убирает огонь, воду, блоки, камераклип, тряску и поп тотема",
   category = Category.Visuals
)
public class Removals extends Module {
    private static final Logger LOGGER = LoggerFactory.getLogger("Templar/Removals");
    private static final Set<String> TOTEM_PROBES = ConcurrentHashMap.newKeySet();
   public static final String FIRE = "Огонь";
   public static final String WATER = "Размытие в воде";
   public static final String BLOCK_VISION = "Зрение в блоках";
   public static final String CAMERA_CLIP = "Камераклип";
   public static final String HURT_CAMERA = "Тряска камеры";
   public static final String TOTEM_POP = "Поп тотема";

   public final Targets remove = new Targets("Убрать элементы").values(
      new Glow(FIRE).defaultValue(true),
      new Glow(WATER).defaultValue(true),
       new Glow(BLOCK_VISION).defaultValue(true),
       new Glow(CAMERA_CLIP).defaultValue(true),
       new Glow(HURT_CAMERA).defaultValue(true),
       new Glow(TOTEM_POP).defaultValue(true)
    );

   @Override
   public void onEvent(Event event) {
   }

    public static boolean active(String option) {
      Templar templar = Templar.getInstance();
      if (templar == null || templar.getModuleManager() == null) {
         return false;
      }

      Removals module = templar.getModuleManager().find(Removals.class);
       return module != null && module.isEnabled() && module.remove.isEnabled(option);
    }

    /** Records each relevant producer path and setting state once for verification without log spam. */
    public static boolean shouldRemoveTotemPop(String source) {
       boolean remove = active(TOTEM_POP);
       String probe = source + ':' + remove;
       if (TOTEM_PROBES.add(probe)) {
          LOGGER.info("Totem pop removal source={} active={}", source, remove);
       }
       return remove;
    }
}
