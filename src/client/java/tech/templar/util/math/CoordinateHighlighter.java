package tech.templar.util.math;
import tech.templar.util.text.ClientText;
import tech.templar.util.misc.Match;
import tech.templar.util.world.Style;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;

public final class CoordinateHighlighter {
   public static final double WORLD_LIMIT = 3.0E7;
   public static final String NUMBER = "[+-]?(?:\\d{1,8}(?:\\.\\d+)?|\\.\\d+)";
   public static final Pattern LABELED = Pattern.compile(
      "(?i)(?<![\\p{L}\\p{N}_])x\\s*[:=]?\\s*([+-]?(?:\\d{1,8}(?:\\.\\d+)?|\\.\\d+))\\s*(?:[,;/]\\s*)?(?:y\\s*[:=]?\\s*([+-]?(?:\\d{1,8}(?:\\.\\d+)?|\\.\\d+))\\s*(?:[,;/]\\s*)?)?z\\s*[:=]?\\s*([+-]?(?:\\d{1,8}(?:\\.\\d+)?|\\.\\d+))(?![\\p{L}\\p{N}_])"
   );
   public static final Pattern PLAIN = Pattern.compile(
      "(?<![\\p{L}\\p{N}_.])([+-]?(?:\\d{1,8}(?:\\.\\d+)?|\\.\\d+))(?:\\s*[,;]\\s*|\\s+)([+-]?(?:\\d{1,8}(?:\\.\\d+)?|\\.\\d+))(?:(?:\\s*[,;]\\s*|\\s+)([+-]?(?:\\d{1,8}(?:\\.\\d+)?|\\.\\d+)))?(?![\\p{L}\\p{N}_])"
   );

   public static Component apply(Component input) {
      if (input == null) {
         return null;
      }

      String visible = input.getString();
      if (visible.isBlank()) {
         return input;
      }

      List<Match> matches = new ArrayList<>();
      collectLabeled(visible, matches);
      collectPlain(visible, matches);
      if (matches.isEmpty()) {
         return input;
      }

      matches.sort(Comparator.comparingInt(Match::start));
      net.minecraft.network.chat.Style[] styles = flattenStyles(input, visible.length());
      Match[] owners = new Match[visible.length()];
      boolean added = false;

      for (Match match : matches) {
         if (!overlaps(owners, match) && !hasExistingClick(styles, match)) {
            Arrays.fill(owners, match.start(), match.end(), match);
            added = true;
         }
      }

      if (!added) {
         return input;
      }

      MutableComponent out = Component.empty();
      StringBuilder run = new StringBuilder(visible.length());
      net.minecraft.network.chat.Style runStyle = null;

      for (int i = 0; i < visible.length(); i++) {
         net.minecraft.network.chat.Style style = clickableStyle(styles[i], owners[i]);
         if (run.length() > 0 && !style.equals(runStyle)) {
            flush(out, run, runStyle);
         }

         runStyle = style;
         run.append(visible.charAt(i));
      }

      flush(out, run, runStyle == null ? net.minecraft.network.chat.Style.EMPTY : runStyle);
      return out;
   }

   public static void collectLabeled(String text, List<Match> matches) {
      Matcher matcher = LABELED.matcher(text);

      while (matcher.find()) {
         addIfValid(matches, matcher.start(), matcher.end(), matcher.group(1), matcher.group(3));
      }
   }

   public static void collectPlain(String text, List<Match> matches) {
      Matcher matcher = PLAIN.matcher(text);

      while (matcher.find()) {
         String z = matcher.group(3) == null ? matcher.group(2) : matcher.group(3);
         addIfValid(matches, matcher.start(), matcher.end(), matcher.group(1), z);
      }
   }

   public static void addIfValid(List<Match> matches, int start, int end, String rawX, String rawZ) {
      try {
         double x = Double.parseDouble(rawX);
         double z = Double.parseDouble(rawZ);
         if (!Double.isFinite(x) || !Double.isFinite(z) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7) {
            return;
         }

         matches.add(new Match(start, end, commandNumber(x), commandNumber(z)));
      } catch (NumberFormatException numberFormatException) {
      }
   }

   public static String commandNumber(double value) {
      return value == 0.0 ? "0" : BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
   }

   public static net.minecraft.network.chat.Style[] flattenStyles(Component input, int length) {
      net.minecraft.network.chat.Style[] styles = new net.minecraft.network.chat.Style[length];
      Arrays.fill(styles, net.minecraft.network.chat.Style.EMPTY);
      int[] offset = new int[]{0};
      input.visit((style, text) -> {
         int start = offset[0];
         int end = Math.min(length, start + text.length());
         if (start < end) {
            Arrays.fill(styles, start, end, style);
         }

         offset[0] = end;
         return Optional.empty();
      }, net.minecraft.network.chat.Style.EMPTY);
      return styles;
   }

   public static boolean overlaps(Match[] owners, Match match) {
      for (int i = match.start(); i < match.end(); i++) {
         if (owners[i] != null) {
            return true;
         }
      }

      return false;
   }

   public static boolean hasExistingClick(net.minecraft.network.chat.Style[] styles, Match match) {
      for (int i = match.start(); i < match.end(); i++) {
         if (styles[i].getClickEvent() != null) {
            return true;
         }
      }

      return false;
   }

   public static net.minecraft.network.chat.Style clickableStyle(net.minecraft.network.chat.Style original, Match match) {
      if (match == null) {
         return original;
      }

      net.minecraft.network.chat.Style result = original.withClickEvent(new RunCommand(match.command()));
      if (original.getHoverEvent() == null) {
         result = result.withHoverEvent(new ShowText(Component.literal(ClientText.label("Поставить GPS: X ") + match.x() + " Z " + match.z())));
      }

      return result;
   }

   public static void flush(MutableComponent out, StringBuilder run, net.minecraft.network.chat.Style style) {
      if (run.length() != 0) {
         out.append(Component.literal(run.toString()).setStyle(style));
         run.setLength(0);
      }
   }
}
