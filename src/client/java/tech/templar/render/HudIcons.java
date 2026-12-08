package tech.templar.render;

import tech.templar.base.module.Category;
import tech.templar.render.core.Color;
import tech.templar.util.text.InkBound;

/**
 * HUD icon glyphs ported from the Wonderful client icon fonts.
 * <p>
 * Three source fonts are used: {@code wicon.ttf} (icon), {@code wicon1.ttf} (icon1)
 * and {@code wicon2.ttf} (iconnew). Every pictogram is mapped onto a plain ASCII letter,
 * so an icon is drawn as text. All icons are placed by their ink bounds, which keeps
 * them optically centred inside HUD tiles and rows.
 */
public final class HudIcons {
   public enum Style {
      LINE,
      LINE1,
       FILL,
       MSDF
   }

   public record Glyph(Style style, String code) {
      public Font font(int size) {
         return HudIcons.font(this.style, size);
      }

      public float width(int size) {
         return this.style == Style.MSDF ? size : this.font(size).getTextWidth(this.code);
      }

      public void draw(int size, float centerX, float centerY, Color color) {
         HudIcons.draw(this, size, centerX, centerY, color);
      }
   }

   // HUD headers / rows
   public static final Glyph BINDS = new Glyph(Style.LINE1, "f");      // keyboard
   public static final Glyph COOLDOWNS = new Glyph(Style.LINE1, "w");  // circular arrow
   public static final Glyph EFFECTS = new Glyph(Style.LINE, "d");     // sparkles
   public static final Glyph STAFF = new Glyph(Style.MSDF, "PERSON");  // person
   public static final Glyph ARMOR = new Glyph(Style.FILL, "o");       // shield
   public static final Glyph PLAYER = new Glyph(Style.MSDF, "PERSON"); // person
   public static final Glyph CLOSE = new Glyph(Style.FILL, "l");       // X

   // Module categories
   public static final Glyph COMBAT = new Glyph(Style.MSDF, "SWORD"); // sword
   public static final Glyph MOVEMENT = new Glyph(Style.MSDF, "RUN"); // running
   public static final Glyph VISUALS = new Glyph(Style.MSDF, "EYE_OUTLINE"); // eye
   public static final Glyph MISC = new Glyph(Style.LINE, "h");        // gear
   public static final Glyph MACROS = new Glyph(Style.LINE, "G");      // stacked layers
   public static final Glyph ACCOUNTS = new Glyph(Style.LINE, "y");    // accounts
   public static final Glyph COSMETICS = new Glyph(Style.LINE, "d");   // sparkles
   public static final Glyph THEMES = new Glyph(Style.LINE, "d");     // sparkles
   public static final Glyph HAT = new Glyph(Style.LINE, "h");

   // Notifications
   public static final Glyph NOTIFICATION = new Glyph(Style.FILL, "q"); // bell
   public static final Glyph CONFIG = new Glyph(Style.LINE, "h");       // gear
   public static final Glyph SPECTATE = new Glyph(Style.MSDF, "EYE"); // eye
   public static final Glyph GPS = new Glyph(Style.LINE, "H");          // map pin
   public static final Glyph SEARCH = new Glyph(Style.LINE, "g");       // magnifier

   private HudIcons() {
   }

   public static Font font(Style style, int size) {
      return switch (style) {
         case LINE -> FontRegistry.wicon(size);
         case LINE1 -> FontRegistry.wicon1(size);
         case FILL, MSDF -> FontRegistry.wicon2(size);
      };
   }

   public static void draw(Glyph glyph, int size, float centerX, float centerY, Color color) {
      if (glyph.style() == Style.MSDF) {
         if (MsdfIconRenderer.submitIcon(MsdfIconRenderer.Icon.valueOf(glyph.code()), centerX, centerY,
            size * 1.2F, color)) return;
         glyph = new Glyph(Style.FILL, switch (glyph.code()) {
            case "PERSON" -> "e";
            case "RUN" -> "c";
            case "SWORD" -> "b";
            default -> "d";
         });
      }
      Font font = glyph.font(size);
      InkBound nominal = font.getGlyphInkBounds(glyph.code().charAt(0));
      float max = Math.max(nominal.width(), nominal.height());
      if (max > 0.5F) {
         // Equalise optical size: the larger ink dimension always matches the requested size.
         int drawSize = Math.max(6, Math.min(size * 2, Math.round(size * size / max)));
         if (drawSize != size) {
            font = glyph.font(drawSize);
         }
      }

      InkBound ink = font.getGlyphInkBounds(glyph.code().charAt(0));
      UiTextBatch.text(font, glyph.code(), ink.centeredX(centerX), ink.centeredY(centerY), color);
   }

   public static Glyph category(Category category) {
      if (category == Category.Combat) {
         return COMBAT;
      } else if (category == Category.Movement) {
         return MOVEMENT;
      } else if (category == Category.Visuals) {
         return VISUALS;
      } else if (category == Category.Player) {
         return PLAYER;
      } else if (category == Category.Macros) {
         return MACROS;
      } else if (category == Category.Accounts) {
         return ACCOUNTS;
       } else if (category == Category.Cosmetics) {
          return COSMETICS;
       } else if (category == Category.Themes) {
          return THEMES;
      } else {
         return MISC;
      }
   }
}
