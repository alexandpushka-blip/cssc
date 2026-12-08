package tech.templar.util.text;
import tech.templar.util.world.Style;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents.LiteralContents;

public class RankSymbols {
   public static final Symbol[] STRING_SYMBOL_REPLACEMENTS = new Symbol[]{
      new Symbol("ꔓ", ChatFormatting.BLUE + "ML.MODER"),
      new Symbol("ꔷ", ChatFormatting.RED + "ADMIN"),
      new Symbol("ꔁ", ChatFormatting.YELLOW + "MEDIA"),
      new Symbol("ꕁ", ChatFormatting.GOLD + "GOD"),
      new Symbol("ꔗ", ChatFormatting.BLUE + "MODER"),
      new Symbol("ꔥ", ChatFormatting.BLUE + "ST.MODER"),
      new Symbol("ꔡ", ChatFormatting.LIGHT_PURPLE + "MODER+"),
      new Symbol("ꔀ", ChatFormatting.GRAY + "PLAYER"),
      new Symbol("ꔉ", ChatFormatting.YELLOW + "HELPER"),
      new Symbol("◆", "@"),
      new Symbol("┃", "|"),
      new Symbol("ꔳ", ChatFormatting.AQUA + "ML.ADMIN"),
      new Symbol("ꔅ", ChatFormatting.RED + "Y" + ChatFormatting.WHITE + "T"),
      new Symbol("ꔂ", ChatFormatting.BLUE + "D.MODER"),
      new Symbol("ꕠ", ChatFormatting.YELLOW + "D.HELPER"),
      new Symbol("ꕄ", ChatFormatting.RED + "DRACULA"),
      new Symbol("ꔖ", ChatFormatting.AQUA + "OVERLORD"),
      new Symbol("ꕈ", ChatFormatting.GREEN + "COBRA"),
      new Symbol("ꔨ", ChatFormatting.LIGHT_PURPLE + "DRAGON"),
      new Symbol("ꔤ", ChatFormatting.RED + "IMPERATOR"),
      new Symbol("ꔠ", ChatFormatting.GOLD + "MAGISTER"),
      new Symbol("ꔄ", ChatFormatting.BLUE + "HERO"),
      new Symbol("ꔒ", ChatFormatting.GREEN + "AVENGER"),
      new Symbol("ꕒ", ChatFormatting.WHITE + "RABBIT"),
      new Symbol("ꔈ", ChatFormatting.YELLOW + "TITAN"),
      new Symbol("ꕀ", ChatFormatting.DARK_GREEN + "HYDRA"),
      new Symbol("ꕉ", ChatFormatting.GOLD + "PEGAS"),
      new Symbol("ꔶ", ChatFormatting.GOLD + "TIGER"),
      new Symbol("ꔲ", ChatFormatting.DARK_PURPLE + "BULL"),
      new Symbol("ꕖ", ChatFormatting.BLACK + "BUNNY"),
      new Symbol("ꕗꕘ", ChatFormatting.YELLOW + "SPONSOR"),
      new Symbol("\ud83d\udd25", "@"),
      new Symbol("ᴀ", "A"),
      new Symbol("ʙ", "B"),
      new Symbol("ᴄ", "C"),
      new Symbol("ᴅ", "D"),
      new Symbol("ᴇ", "E"),
      new Symbol("ғ", "F"),
      new Symbol("ɢ", "G"),
      new Symbol("ʜ", "H"),
      new Symbol("ɪ", "I"),
      new Symbol("ᴊ", "J"),
      new Symbol("ᴋ", "K"),
      new Symbol("ʟ", "L"),
      new Symbol("ᴍ", "M"),
      new Symbol("ɴ", "N"),
      new Symbol("ꜱ", "S"),
      new Symbol("ᴏ", "O"),
      new Symbol("ᴘ", "P"),
      new Symbol("ǫ", "Q"),
      new Symbol("ʀ", "R"),
      new Symbol("ᴛ", "T"),
      new Symbol("ᴜ", "U"),
      new Symbol("ᴠ", "V"),
      new Symbol("ᴡ", "W"),
      new Symbol("ꜰ", "F"),
      new Symbol("ʏ", "Y"),
      new Symbol("ᴢ", "Z")
   };
   public static final Symbol[] COMPONENT_SYMBOL_REPLACEMENTS = new Symbol[]{
      STRING_SYMBOL_REPLACEMENTS[4],
      STRING_SYMBOL_REPLACEMENTS[5],
      STRING_SYMBOL_REPLACEMENTS[6],
      STRING_SYMBOL_REPLACEMENTS[7],
      STRING_SYMBOL_REPLACEMENTS[8],
      STRING_SYMBOL_REPLACEMENTS[9],
      STRING_SYMBOL_REPLACEMENTS[10],
      STRING_SYMBOL_REPLACEMENTS[11],
      STRING_SYMBOL_REPLACEMENTS[12],
      STRING_SYMBOL_REPLACEMENTS[13],
      STRING_SYMBOL_REPLACEMENTS[14],
      STRING_SYMBOL_REPLACEMENTS[15],
      STRING_SYMBOL_REPLACEMENTS[16],
      STRING_SYMBOL_REPLACEMENTS[17],
      STRING_SYMBOL_REPLACEMENTS[18],
      STRING_SYMBOL_REPLACEMENTS[19],
      STRING_SYMBOL_REPLACEMENTS[20],
      STRING_SYMBOL_REPLACEMENTS[21],
      STRING_SYMBOL_REPLACEMENTS[22],
      STRING_SYMBOL_REPLACEMENTS[23],
      STRING_SYMBOL_REPLACEMENTS[24],
      STRING_SYMBOL_REPLACEMENTS[25],
      STRING_SYMBOL_REPLACEMENTS[26],
      STRING_SYMBOL_REPLACEMENTS[27],
      STRING_SYMBOL_REPLACEMENTS[28],
      STRING_SYMBOL_REPLACEMENTS[29],
      STRING_SYMBOL_REPLACEMENTS[30],
      STRING_SYMBOL_REPLACEMENTS[0],
      STRING_SYMBOL_REPLACEMENTS[1],
      STRING_SYMBOL_REPLACEMENTS[2],
      STRING_SYMBOL_REPLACEMENTS[3],
      STRING_SYMBOL_REPLACEMENTS[31],
      STRING_SYMBOL_REPLACEMENTS[32],
      STRING_SYMBOL_REPLACEMENTS[33],
      STRING_SYMBOL_REPLACEMENTS[34],
      STRING_SYMBOL_REPLACEMENTS[35],
      STRING_SYMBOL_REPLACEMENTS[36],
      STRING_SYMBOL_REPLACEMENTS[37],
      STRING_SYMBOL_REPLACEMENTS[38],
      STRING_SYMBOL_REPLACEMENTS[39],
      STRING_SYMBOL_REPLACEMENTS[40],
      STRING_SYMBOL_REPLACEMENTS[41],
      STRING_SYMBOL_REPLACEMENTS[42],
      STRING_SYMBOL_REPLACEMENTS[43],
      STRING_SYMBOL_REPLACEMENTS[44],
      STRING_SYMBOL_REPLACEMENTS[45],
      STRING_SYMBOL_REPLACEMENTS[46],
      STRING_SYMBOL_REPLACEMENTS[47],
      STRING_SYMBOL_REPLACEMENTS[48],
      STRING_SYMBOL_REPLACEMENTS[49],
      STRING_SYMBOL_REPLACEMENTS[50],
      STRING_SYMBOL_REPLACEMENTS[51],
      STRING_SYMBOL_REPLACEMENTS[52],
      STRING_SYMBOL_REPLACEMENTS[53],
      STRING_SYMBOL_REPLACEMENTS[54],
      STRING_SYMBOL_REPLACEMENTS[55],
      STRING_SYMBOL_REPLACEMENTS[56],
      STRING_SYMBOL_REPLACEMENTS[57]
   };

   public static Component replace(Component input, String target, String replacement) {
      if (input != null && target != null && !target.isEmpty() && replacement != null) {
         String full = input.getString();
         if (indexOfIgnoreCase(full, target, 0) < 0) {
            return input;
         }

         char[] visible = full.toCharArray();
         net.minecraft.network.chat.Style[] styles = new net.minecraft.network.chat.Style[visible.length];
         Arrays.fill(styles, net.minecraft.network.chat.Style.EMPTY);
         int[] styleOffset = new int[]{0};
         input.visit((stylex, text) -> {
            int start = styleOffset[0];
            if (start < styles.length) {
               int end = Math.min(styles.length, start + text.length());
               Arrays.fill(styles, start, end, stylex);
            }

            styleOffset[0] = Math.min(styles.length, start + text.length());
            return Optional.empty();
         }, net.minecraft.network.chat.Style.EMPTY);
         MutableComponent out = Component.empty();
         StringBuilder run = new StringBuilder(visible.length);
         net.minecraft.network.chat.Style runStyle = net.minecraft.network.chat.Style.EMPTY;
         int i = 0;
         int n = visible.length;

         while (i < n) {
            if (regionMatchesIgnoreCase(visible, i, target)) {
               flushRun(out, run, runStyle);
               out.append(Component.literal(replacement).setStyle(styles[i]));
               i += target.length();
            } else {
               net.minecraft.network.chat.Style style = styles[i];
               if (run.length() > 0 && !runStyle.equals(style)) {
                  flushRun(out, run, runStyle);
               }

               runStyle = style;
               run.append(visible[i]);
               i++;
            }
         }

         flushRun(out, run, runStyle);
         return out;
      } else {
         return input;
      }
   }

   public static void flushRun(MutableComponent out, StringBuilder run, net.minecraft.network.chat.Style style) {
      if (run.length() != 0) {
         out.append(Component.literal(run.toString()).setStyle(style));
         run.setLength(0);
      }
   }

   public static boolean regionMatchesIgnoreCase(char[] text, int from, String target) {
      if (from + target.length() > text.length) {
         return false;
      }

      for (int i = 0; i < target.length(); i++) {
         char a = text[from + i];
         char b = target.charAt(i);
         if (Character.toLowerCase(a) != Character.toLowerCase(b)) {
            return false;
         }
      }

      return true;
   }

   public static int indexOfIgnoreCase(String text, String target, int from) {
      int max = text.length() - target.length();

      for (int i = Math.max(0, from); i <= max; i++) {
         if (text.regionMatches(true, i, target, 0, target.length())) {
            return i;
         }
      }

      return -1;
   }

   public static Component replaceLiteral(Component input, String target, String replacement) {
      if (input == null) {
         return null;
      }

      String full = input.getString();
      if (!full.toLowerCase().contains(target.toLowerCase())) {
         return input;
      }

      full = full.replaceAll("(?i)" + Pattern.quote(target), replacement);
      MutableComponent out = Component.empty();
      List<StyledChar> styledChars = flatten(input);
      int index = 0;
      net.minecraft.network.chat.Style lastStyle = net.minecraft.network.chat.Style.EMPTY;

      for (int i = 0; i < full.length(); i++) {
         if (index < styledChars.size()) {
            lastStyle = styledChars.get(index).style();
         }

         out.append(Component.literal(String.valueOf(full.charAt(i))).setStyle(lastStyle));
         index++;
      }

      return out;
   }

   public static List<StyledChar> flatten(Component text) {
      List<StyledChar> list = new ArrayList<>();
      collect(text, list);
      return list;
   }

   public static void collect(Component text, List<StyledChar> list) {
      net.minecraft.network.chat.Style style = text.getStyle();
      if (text.getContents() instanceof LiteralContents literal) {
         String s = literal.text();

         for (int i = 0; i < s.length(); i++) {
            list.add(new StyledChar(s.charAt(i), style));
         }
      }

      for (Component sibling : text.getSiblings()) {
         collect(sibling, list);
      }
   }

   public static String replaceSymbols(String string) {
      String result = string;

      for (Symbol symbol : STRING_SYMBOL_REPLACEMENTS) {
         result = result.replace(symbol.target(), symbol.replacement());
      }

      return result;
   }

   public static Component replaceSymbols(Component text) {
      String visible = text.getString();

      for (Symbol symbol : COMPONENT_SYMBOL_REPLACEMENTS) {
         if (visible.contains(symbol.target())) {
            text = replace(text, symbol.target(), symbol.replacement());
         }
      }

      return text;
   }

   public static String toQwerty(String text) {
      return text.replace("й", "q")
         .replace("ц", "w")
         .replace("у", "e")
         .replace("к", "r")
         .replace("е", "t")
         .replace("н", "y")
         .replace("г", "u")
         .replace("ш", "i")
         .replace("щ", "o")
         .replace("з", "p")
         .replace("х", "[")
         .replace("ъ", "]")
         .replace("ф", "a")
         .replace("ы", "s")
         .replace("в", "d")
         .replace("а", "f")
         .replace("п", "g")
         .replace("р", "h")
         .replace("о", "j")
         .replace("л", "k")
         .replace("д", "l")
         .replace("ж", ";")
         .replace("э", "'")
         .replace("я", "z")
         .replace("ч", "x")
         .replace("с", "c")
         .replace("м", "v")
         .replace("и", "b")
         .replace("т", "n")
         .replace("ь", "m")
         .replace("б", ",")
         .replace("ю", ".")
         .replace("ё", "`")
         .replace("Й", "Q")
         .replace("Ц", "W")
         .replace("У", "E")
         .replace("К", "R")
         .replace("Е", "T")
         .replace("Н", "Y")
         .replace("Г", "U")
         .replace("Ш", "I")
         .replace("Щ", "O")
         .replace("З", "P")
         .replace("Х", "{")
         .replace("Ъ", "}")
         .replace("Ф", "A")
         .replace("Ы", "S")
         .replace("В", "D")
         .replace("А", "F")
         .replace("П", "G")
         .replace("Р", "H")
         .replace("О", "J")
         .replace("Л", "K")
         .replace("Д", "L")
         .replace("Ж", ":")
         .replace("Э", "\"")
         .replace("Я", "Z")
         .replace("Ч", "X")
         .replace("С", "C")
         .replace("М", "V")
         .replace("И", "B")
         .replace("Т", "N")
         .replace("Ь", "M")
         .replace("Б", "<")
         .replace("Ю", ">")
         .replace("Ё", "~");
   }
}
