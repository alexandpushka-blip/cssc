package tech.templar.ui;

import java.util.Locale;
import tech.templar.base.setting.ColorMode;
import tech.templar.config.ConfigManager;
import tech.templar.util.render.Animation;
import tech.templar.util.render.UiAnimation;

public final class ThemeManager {
   public static final int STYLE_WAVES = 0;
   public static final int STYLE_ORBS = 1;
   public static final int STYLE_BEAMS = 2;
   private static final int DEFAULT_THEME_INDEX = 8;
   private static final String DEFAULT_BACKGROUND = "Блюр";
   public static final Theme[] THEMES = new Theme[]{
      new Theme("Красная", 0xFFEE6975, 0xFFC6445D, STYLE_WAVES),
      new Theme("Оранжевая", 0xFFF2A565, 0xFFDD7549, STYLE_WAVES),
      new Theme("Янтарная", 0xFFE8BB62, 0xFFD99342, STYLE_WAVES),
      new Theme("Жёлтая", 0xFFE8D872, 0xFFC5AE4D, STYLE_WAVES),
      new Theme("Лаймовая", 0xFFBAD977, 0xFF8CB750, STYLE_WAVES),
      new Theme("Зелёная", 0xFF79D59B, 0xFF48AC7D, STYLE_WAVES),
      new Theme("Мятная", 0xFF83DEBB, 0xFF50BCA0, STYLE_WAVES),
      new Theme("Бирюзовая", 0xFF71D5D2, 0xFF46AEBB, STYLE_WAVES),
      new Theme("Голубая", 0xFF72C8EA, 0xFF538FDC, STYLE_WAVES),
      new Theme("Синяя", 0xFF7DABF0, 0xFF566ED0, STYLE_WAVES),
      new Theme("Фиолетовая", 0xFFB28BEA, 0xFF815BC6, STYLE_WAVES),
      new Theme("Лавандовая", 0xFFBCABF0, 0xFF9583CF, STYLE_WAVES),
      new Theme("Розовая", 0xFFECA1C9, 0xFFD678AE, STYLE_WAVES),
      new Theme("Малиновая", 0xFFE67EA9, 0xFFB9528B, STYLE_WAVES),
      new Theme("Коралловая", 0xFFEF9688, 0xFFD36A75, STYLE_WAVES)
   };
   public static int selected = DEFAULT_THEME_INDEX;
   public static final Animation colorTransition = UiAnimation.create(220L);
   public static int transitionPrimaryFrom = THEMES[DEFAULT_THEME_INDEX].primary();
   public static int transitionSecondaryFrom = THEMES[DEFAULT_THEME_INDEX].secondary();
   public static int transitionPrimaryTo = THEMES[DEFAULT_THEME_INDEX].primary();
   public static int transitionSecondaryTo = THEMES[DEFAULT_THEME_INDEX].secondary();
   private static final ColorMode THEME_SETTING = new ColorMode("Цветовая тема") {
      @Override
      public void setValue(String value) {
         int index = indexByName(value);
         Theme next = THEMES[index];
         if (selected == index && next.name().equals(getValue())) {
            return;
         }

         int fromPrimary = primary();
         int fromSecondary = secondary();
         super.setValue(next.name());
         transitionPrimaryFrom = fromPrimary;
         transitionSecondaryFrom = fromSecondary;
         transitionPrimaryTo = next.primary();
         transitionSecondaryTo = next.secondary();
         selected = index;
         colorTransition.setValue(0.0);
         colorTransition.animate(1.0);
      }
   }.values(themeNames()).defaultValue(THEMES[DEFAULT_THEME_INDEX].name());
   private static final ColorMode BACKGROUND_SETTING = new ColorMode("Фон") {
      @Override
      public void setValue(String value) {
         super.setValue(normalizeBackground(value));
      }
   }.values("Чёрный", "Белый", "Блюр").defaultValue(DEFAULT_BACKGROUND);

   private ThemeManager() {
   }

   public static ColorMode themeSetting() {
      return THEME_SETTING;
   }

   public static ColorMode backgroundSetting() {
      return BACKGROUND_SETTING;
   }

   private static String[] themeNames() {
      String[] names = new String[THEMES.length];
      for (int i = 0; i < THEMES.length; i++) {
         names[i] = THEMES[i].name();
      }
      return names;
   }

   public static Theme current() {
      return THEMES[selectedIndex()];
   }

   public static int selectedIndex() {
      return selected >= 0 && selected < THEMES.length ? selected : DEFAULT_THEME_INDEX;
   }

   public static int primary() {
      return mixDuringTransition(transitionPrimaryFrom, transitionPrimaryTo);
   }

   public static int secondary() {
      return mixDuringTransition(transitionSecondaryFrom, transitionSecondaryTo);
   }

   private static int mixDuringTransition(int from, int to) {
      colorTransition.update();
      return mix(from, to, (float)colorTransition.getValue());
   }

   public static void select(int index) {
      int resolved = index >= 0 && index < THEMES.length ? index : DEFAULT_THEME_INDEX;
      THEME_SETTING.setValue(THEMES[resolved].name());
   }

   public static void restoreByName(String name) {
      THEME_SETTING.setValue(name);
   }

   public static String background() {
      return BACKGROUND_SETTING.getValue();
   }

   public static void setBackground(String background) {
      BACKGROUND_SETTING.setValue(background);
   }

   public static boolean isLightBackground() {
      return "Белый".equals(background());
   }

   public static boolean isBlurBackground() {
      return "Блюр".equals(background());
   }

   public static void persist() {
      ConfigManager.markDirty();
   }

   private static int indexByName(String name) {
      String normalized = normalize(name);
      for (int i = 0; i < THEMES.length; i++) {
         if (normalize(THEMES[i].name()).equals(normalized)) {
            return i;
         }
      }
      return switch (normalized) {
         case "red" -> 0;
         case "orange" -> 1;
         case "amber" -> 2;
         case "yellow" -> 3;
         case "lime" -> 4;
         case "green" -> 5;
         case "mint" -> 6;
         case "turquoise", "teal" -> 7;
         case "blue" -> 9;
         case "purple", "violet" -> 10;
         case "lavender" -> 11;
         case "pink" -> 12;
         case "raspberry", "magenta" -> 13;
         case "coral" -> 14;
         case "templar", "cyan", "light blue" -> DEFAULT_THEME_INDEX;
         default -> DEFAULT_THEME_INDEX;
      };
   }

   private static String normalizeBackground(String name) {
      return switch (normalize(name)) {
         case "черный", "black", "dark" -> "Чёрный";
         case "белый", "white", "light" -> "Белый";
         default -> DEFAULT_BACKGROUND;
      };
   }

   private static String normalize(String value) {
      return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');
   }

   public static int mix(int from, int to, float amount) {
      amount = Math.clamp(amount, 0.0F, 1.0F);
      int r = (int)((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * amount);
      int g = (int)((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * amount);
      int b = (int)((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * amount);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   static {
      colorTransition.setValue(1.0);
   }
}
