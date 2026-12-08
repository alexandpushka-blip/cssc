package tech.templar.features.module.misc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;
import tech.templar.Templar;
import tech.templar.util.cache.BrandCache;
import tech.templar.util.cache.BrandTokensCache;
import tech.templar.base.module.Category;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.event.Event;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.util.text.RankSymbols;
import tech.templar.base.setting.Targets;

@ModuleInfo(name = "NameProtect", category = Category.Misc)
public class NameProtect extends Module {
   public static final Map<String, String> RANK_SYMBOLS = new LinkedHashMap<>();
   public static final String[] DONATE_SYMBOLS = new String[]{
      "ꔂꔃ",
      "ꔀ",
      "ꔁ",
      "ꔄ",
      "ꔅ",
      "ꔈ",
      "ꔒ",
      "ꕠ",
      "ꔉ",
      "ꔓ",
      "ꔖ",
      "ꔗ",
      "ꔠ",
      "ꔡ",
      "ꔤ",
      "ꔥ",
      "ꔨ",
      "ꔩ",
      "ꔳ",
      "ꔶ",
      "ꔷ",
      "ꕀ",
      "ꕄ",
      "ꕅ",
      "ꕉ",
      "ꕈ",
      "ꕒ",
      "ꕖ",
      "ꕁ",
      "ꔸ",
      "ꔲ",
      "ꔦ",
      "ꔐ",
      "ꔔ",
      "ꔆ",
      "ꕓ",
      "ꔘ",
      "ꔢ",
      "ꕡ",
      "ꔰ",
      "ꕗ",
      "ꕂ",
      "ꕆ"
   };
   public static final Pattern CLAN_TAG = Pattern.compile("\\[[A-Za-zА-Яа-я0-9_]{1,10}]\\s?");
   public static final Pattern GRIEF_ANARCHY = Pattern.compile("(?i)Анархия-?\\s?\\d+");
   public static final Pattern GRIEF_NUM = Pattern.compile("(?i)ГРИФ\\s?#?\\s?\\d+");
   public static final Pattern CLAN_VALUE = Pattern.compile("(?<=Клан: ).+");
   public static final long REEL_CYCLE_MS = 1500L;
   public static final long REEL_SPIN_MS = 1000L;
   public static final long REEL_STAGGER_MS = 160L;
   public static final int REEL_FLIPS = 14;
   public static final double REEL_TICK_MS = 750.0;
   public static final double REEL_ROLL_FRACTION = 0.22;
   public static final long BRAND_ROTATE_MS = 3000L;
   public static final String BRAND_STYLE = "§c§l";
   public static final String[] BRANDS = new String[]{"vorkis.lox", "analgrief", "jabalin", "analgrief"};
   public static final String[] REAL_BRANDS = new String[]{
      "reallyworld.ru",
      "funtime.su",
      "holyworld.ru",
      "mineblaze.net",
      "www.lonygrief.me",
      "masedworld.ru",
      "dexland.ru",
      "holyfake.su",
      "cheatmine.ru",
      "ReallyWorld",
      "FunTime",
      "HolyWorld",
      "MineBlaze",
      "LonyGrief"
   };
   public static final String[] SERVER_PREFIXES = new String[]{"mc.", "play.", "go.", "vk.com/", "www.", "mine.", "join."};
   public static final ThreadLocal<Random> SEEDED_RANDOM = ThreadLocal.withInitial(Random::new);
   public static final String COORDS = "Скрыть координаты";
   public static final String BRAND = "Менять бренд";
   public final ColorMode nick = new ColorMode("Ник").values("vorkis.lox", "protected", "***", "you", "player").defaultValue("vorkis.lox");
   public final Glow hideGrief = new Glow("Скрыть гриф").defaultValue(true);
   public final Glow hideClan = new Glow("Скрыть клан").defaultValue(true);
   public final ColorMode donate = new ColorMode("Донат").values(donateValues()).defaultValue("Выкл");
   public final Targets streamerMode = new Targets("Стример режим")
      .values(new Glow("Скрыть координаты").defaultValue(true), new Glow("Менять бренд").defaultValue(true));
   public final ColorMode tabPosition = new ColorMode("Место в табе").values("Выкл", "Верх", "Низ").defaultValue("Выкл");
   public boolean resolvingRank;
   public volatile BrandCache brandCache;
   public volatile BrandTokensCache brandTokensCache;

   public static String[] donateValues() {
      String[] out = new String[RANK_SYMBOLS.size() + 1];
      out[0] = "Выкл";
      int i = 1;

      for (String rank : RANK_SYMBOLS.keySet()) {
         out[i++] = rank;
      }

      return out;
   }

   @Override
   public void onEvent(Event event) {
   }

   public static NameProtect get() {
      return Templar.getInstance().getModuleManager().find(NameProtect.class);
   }

   public boolean active() {
      return this.isEnabled() && mc != null && mc.player != null;
   }

   public String getNick() {
      return this.nick.getValue();
   }

   public boolean isStreamerCoords() {
      return this.isEnabled() && this.streamerMode.isEnabled("Скрыть координаты");
   }

   public boolean isStreamerBrand() {
      return this.isEnabled() && this.streamerMode.isEnabled("Менять бренд");
   }

   public boolean isTabTop() {
      return this.isEnabled() && this.tabPosition.is("Верх");
   }

   public boolean isTabBottom() {
      return this.isEnabled() && this.tabPosition.is("Низ");
   }

   public static boolean isReallyWorld() {
      ClientPacketListener connection = mc.getConnection();
      return connection != null && connection.serverBrand() != null && connection.serverBrand().toLowerCase().contains("reallyworld");
   }

   public String realBrand() {
      ClientPacketListener connection = mc.getConnection();
      return connection != null ? connection.serverBrand() : null;
   }

   public String getBrand() {
      long bucket = System.currentTimeMillis() / 3000L;
      BrandCache cached = this.brandCache;
      if (cached == null || cached.bucket() != bucket) {
         cached = new BrandCache(bucket, "§c§l" + BRANDS[randomIndex(bucket * 7L + 13L, BRANDS.length)]);
         this.brandCache = cached;
      }

      return cached.value();
   }

   public List<String> brandTokens() {
      String brand = this.realBrand();
      ServerData server = mc.getCurrentServer();
      String serverIp = server != null ? server.ip : null;
      BrandTokensCache cached = this.brandTokensCache;
      if (cached != null && Objects.equals(cached.realBrand(), brand) && Objects.equals(cached.serverIp(), serverIp)) {
         return cached.tokens();
      }

      LinkedHashSet<String> tokens = new LinkedHashSet<>();

      for (String real : REAL_BRANDS) {
         tokens.add(real);
      }

      if (brand != null && brand.length() >= 4) {
         tokens.add(brand);
      }

      if (serverIp != null && !serverIp.isEmpty()) {
         String host = serverIp.toLowerCase(Locale.ROOT);
         int port = host.indexOf(58);
         if (port > 0) {
            host = host.substring(0, port);
         }

         if (host.length() >= 4) {
            tokens.add(host);
         }

         String base = host;

         for (String prefix : SERVER_PREFIXES) {
            if (base.startsWith(prefix)) {
               base = base.substring(prefix.length());
               break;
            }
         }

         if (base.length() >= 4) {
            tokens.add(base);
         }

         int dot = base.indexOf(46);
         String label = dot > 0 ? base.substring(0, dot) : base;
         if (label.length() >= 4) {
            tokens.add(label);
         }
      }

      List<String> out = new ArrayList<>(tokens);
      out.sort((a, b) -> Integer.compare(b.length(), a.length()));
      List<String> immutable = List.copyOf(out);
      this.brandTokensCache = new BrandTokensCache(brand, serverIp, immutable);
      return immutable;
   }

   public String hideBrand(String text) {
      if (text != null && !text.isEmpty() && this.isStreamerBrand()) {
         String fake = this.getBrand();
         String result = text;

         for (String real : this.brandTokens()) {
            result = this.replaceIgnoreCase(result, real, fake);
         }

         return result;
      } else {
         return text;
      }
   }

   public Component hideBrand(Component text) {
      if (text != null && this.isStreamerBrand()) {
         String fake = this.getBrand();
         Component result = text;

         for (String real : this.brandTokens()) {
            if (result.getString().toLowerCase(Locale.ROOT).contains(real.toLowerCase(Locale.ROOT))) {
               result = RankSymbols.replace(result, real, fake);
            }
         }

         return result;
      } else {
         return text;
      }
   }

   public String rollingDigits(String input, int salt) {
      if (input != null && !input.isEmpty()) {
         long now = System.currentTimeMillis();
         char[] chars = input.toCharArray();
         int pos = 0;

         for (int i = 0; i < chars.length; i++) {
            if (Character.isDigit(chars[i])) {
               chars[i] = this.reelDigit(now, salt, pos++);
            }
         }

         return new String(chars);
      } else {
         return input;
      }
   }

   public char reelDigit(long now, int salt, int pos) {
      long phase = pos * 160L + salt * 530L;
      long shifted = now + phase;
      long local = Math.floorMod(shifted, 1500L);
      long cycleId = Math.floorDiv(shifted, 1500L);
      long settleSeed = cycleId * 92821L + salt * 31L + pos * 17L;
      int finalDigit = randomIndex(settleSeed, 10);
      if (local >= 1000L) {
         return (char)(48 + finalDigit);
      }

      float progress = (float)local / 1000.0F;
      float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
      int flips = (int)(eased * 14.0F);
      if (flips >= 14) {
         return (char)(48 + finalDigit);
      }

      int spinDigit = randomIndex(settleSeed + flips * 6151L, 10);
      return (char)(48 + spinDigit);
   }

   public static int randomIndex(long seed, int bound) {
      Random random = SEEDED_RANDOM.get();
      random.setSeed(seed);
      return random.nextInt(bound);
   }

   public double reelValue(int salt, int pos) {
      double phase = pos * 220.0 + salt * 640.0;
      double t = System.currentTimeMillis() + phase;
      double base = Math.floor(t / 750.0);
      double local = t / 750.0 - base;
      double hold = 0.78;
      if (local < hold) {
         return base;
      }

      double p = (local - hold) / 0.22;
      double slide = p * p * (3.0 - 2.0 * p);
      return base + slide;
   }

   public String patch(String text) {
      if (text != null && !text.isEmpty() && this.active()) {
         String fake = this.getNick();
         String result = text;
         String username = mc.getUser() != null ? mc.getUser().getName() : "";
         if (!username.isEmpty()) {
            result = this.replaceIgnoreCase(result, username, fake);
         }

         result = this.replaceIgnoreCase(result, mc.player.getScoreboardName(), fake);

         for (String name : this.friendNames()) {
            result = this.replaceIgnoreCase(result, name, "Друг");
         }

         if (this.hideGrief.getValue()) {
            String brand = Matcher.quoteReplacement(this.getBrand());
            result = GRIEF_ANARCHY.matcher(result).replaceAll(brand);
            result = GRIEF_NUM.matcher(result).replaceAll(brand);
         }

         if (this.hideClan.getValue()) {
            result = CLAN_TAG.matcher(result).replaceAll("");
            result = CLAN_VALUE.matcher(result).replaceAll(Matcher.quoteReplacement(this.getBrand()));
         }

         return this.hideBrand(result);
      } else {
         return text;
      }
   }

   public String patchOwn(String text) {
      return this.replaceRankSymbol(this.patch(text));
   }

   public Component patchText(Component text) {
      if (text != null && this.active()) {
         String fake = this.getNick();
         Component result = text;
         String username = mc.getUser() != null ? mc.getUser().getName() : "";
         if (!username.isEmpty()) {
            result = RankSymbols.replace(result, username, fake);
         }

         result = RankSymbols.replace(result, mc.player.getScoreboardName(), fake);

         for (String name : this.friendNames()) {
            result = RankSymbols.replace(result, name, "Друг");
         }

         if (this.hideGrief.getValue()) {
            result = this.replacePattern(result, GRIEF_ANARCHY, this.getBrand());
            result = this.replacePattern(result, GRIEF_NUM, this.getBrand());
         }

         if (this.hideClan.getValue()) {
            result = this.replacePattern(result, CLAN_TAG, "");
            result = this.replacePattern(result, CLAN_VALUE, this.getBrand());
         }

         return this.hideBrand(result);
      } else {
         return text;
      }
   }

   public Component replacePattern(Component text, Pattern pattern, String replacement) {
      Matcher matcher = pattern.matcher(text.getString());
      LinkedHashSet<String> found = new LinkedHashSet<>();

      while (matcher.find()) {
         if (!matcher.group().isEmpty()) {
            found.add(matcher.group());
         }
      }

      Component result = text;

      for (String s : found) {
         result = RankSymbols.replace(result, s, replacement);
      }

      return result;
   }

   public Component patchOwnText(Component text) {
      return this.replaceRankSymbol(this.patchText(text));
   }

   public boolean fakeRankOn() {
      return this.active() && !this.donate.is("Выкл");
   }

   public String getFakeRankSymbol() {
      return RANK_SYMBOLS.get(this.donate.getValue());
   }

   public String myRankSymbol() {
      if (mc.player == null) {
         return null;
      }

      PlayerTeam team = mc.player.getTeam();
      if (team == null) {
         return null;
      }

      String found = this.findDonateSymbol(team.getPlayerPrefix().getString());
      return found != null ? found : this.findDonateSymbol(team.getPlayerSuffix().getString());
   }

   public String findDonateSymbol(String text) {
      if (text != null && !text.isEmpty()) {
         for (String symbol : DONATE_SYMBOLS) {
            if (text.contains(symbol)) {
               return symbol;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public String replaceRankSymbol(String text) {
      if (text != null && !text.isEmpty() && this.fakeRankOn() && !this.resolvingRank) {
         this.resolvingRank = true;

         try {
            String mine = this.myRankSymbol();
            String target = this.getFakeRankSymbol();
            return mine != null && target != null && !target.equals(mine) && text.contains(mine) ? text.replace(mine, target) : text;
         } finally {
            this.resolvingRank = false;
         }
      } else {
         return text;
      }
   }

   public Component replaceRankSymbol(Component text) {
      if (text != null && this.fakeRankOn() && !this.resolvingRank) {
         this.resolvingRank = true;

         try {
            String mine = this.myRankSymbol();
            String target = this.getFakeRankSymbol();
            return mine != null && target != null && !target.equals(mine) ? RankSymbols.replace(text, mine, target) : text;
         } finally {
            this.resolvingRank = false;
         }
      } else {
         return text;
      }
   }

   public List<String> friendNames() {
      return Templar.getInstance()
         .getFriendManager()
         .getFriends()
         .stream()
         .map(friend -> friend.getName())
         .filter(name -> name != null && !name.isEmpty())
         .sorted(Comparator.comparingInt(String::length).reversed())
         .toList();
   }

   public String replaceIgnoreCase(String text, String target, String replacement) {
      if (text != null && target != null && !target.isEmpty()) {
         int first = this.indexOfIgnoreCase(text, target, 0);
         if (first < 0) {
            return text;
         }

         StringBuilder out = new StringBuilder(text.length() + replacement.length());
         int from = 0;

         for (int index = first; index >= 0; index = this.indexOfIgnoreCase(text, target, from)) {
            out.append(text, from, index).append(replacement);
            from = index + target.length();
         }

         out.append(text, from, text.length());
         return out.toString();
      } else {
         return text;
      }
   }

   public int indexOfIgnoreCase(String text, String target, int from) {
      int max = text.length() - target.length();

      for (int i = Math.max(0, from); i <= max; i++) {
         if (text.regionMatches(true, i, target, 0, target.length())) {
            return i;
         }
      }

      return -1;
   }

   static {
      RANK_SYMBOLS.put("PLAYER", "ꔀ");
      RANK_SYMBOLS.put("HERO", "ꔄ");
      RANK_SYMBOLS.put("TITAN", "ꔈ");
      RANK_SYMBOLS.put("AVENGER", "ꔒ");
      RANK_SYMBOLS.put("GOD", "ꕁ");
      RANK_SYMBOLS.put("IMPERATOR", "ꔤ");
      RANK_SYMBOLS.put("DRAGON", "ꔨ");
      RANK_SYMBOLS.put("OVERLORD", "ꔖ");
      RANK_SYMBOLS.put("ADMIN", "ꔷ");
   }
}
