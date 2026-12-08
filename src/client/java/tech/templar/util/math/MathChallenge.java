package tech.templar.util.math;
import tech.templar.util.auth.Token;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MathChallenge {
   public static final Pattern INLINE = Pattern.compile("([+-]?\\d+)\\s*([+-])\\s*([+-]?\\d+)\\s*=?");
   public static final Pattern TOKEN = Pattern.compile("[+-]?\\d+|[+-]");
   public static final Pattern FORMATTING = Pattern.compile("§[0-9a-fk-or]", 2);
   public final List<String> rows = new ArrayList<>(3);
   public long lastRowAt;

   public Integer accept(String message, long now) {
      if (now - this.lastRowAt > 5000L) {
         this.reset();
      }

      String plain = FORMATTING.matcher(message).replaceAll("").replace(' ', ' ').replace('−', '-').replace('–', '-');

      for (String line : plain.split("\\R")) {
         String text = line.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
         if (text.contains("введите ответ на пример") && text.contains("числом")) {
            Integer answer = this.solve();
            this.reset();
            if (answer != null) {
               return answer;
            }
         } else if (!line.isBlank()) {
            if (line.length() <= 128 && line.matches("[\\s0-9+\\-=]+")) {
               if (this.rows.size() == 3) {
                  this.reset();
               }

               this.rows.add(line);
               this.lastRowAt = now;
            } else {
               this.reset();
            }
         }
      }

      return null;
   }

   public void reset() {
      this.rows.clear();
      this.lastRowAt = 0L;
   }

   public Integer solve() {
      if (this.rows.size() == 1) {
         Matcher inline = INLINE.matcher(this.rows.getFirst().strip());
         if (inline.matches()) {
            return calculate(inline.group(1), inline.group(2), inline.group(3));
         }
      }

      List<Token> tokens = new ArrayList<>(3);

      for (String row : this.rows) {
         Matcher matcher = TOKEN.matcher(row);

         while (matcher.find()) {
            tokens.add(new Token(matcher.start(), matcher.group()));
         }
      }

      if (tokens.size() != 3) {
         return null;
      }

      tokens.sort(Comparator.comparingInt(Token::column));
      return tokens.get(0).column() < tokens.get(1).column() && tokens.get(1).column() < tokens.get(2).column()
         ? calculate(tokens.get(0).text(), tokens.get(1).text(), tokens.get(2).text())
         : null;
   }

   public static Integer calculate(String first, String operator, String second) {
      if (!operator.equals("+") && !operator.equals("-")) {
         return null;
      }

      try {
         int left = Integer.parseInt(first);
         int right = Integer.parseInt(second);
         return left >= -10 && left <= 10 && right >= -10 && right <= 10 ? operator.equals("+") ? left + right : left - right : null;
      } catch (NumberFormatException ignored) {
         return null;
      }
   }
}
