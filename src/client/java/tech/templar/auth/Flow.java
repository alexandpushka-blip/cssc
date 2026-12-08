package tech.templar.auth;
import tech.templar.util.text.ClientText;
import tech.templar.util.auth.Code;
import tech.templar.util.auth.Token;
import tech.templar.util.io.HttpTransport;
import tech.templar.util.io.Transport;
import tech.templar.util.system.Sleeper;
import tech.templar.world.Path;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class Flow {
   public static final String VERIFY_URL = "https://www.microsoft.com/link";
   public static final String AUTH = "https://login.microsoftonline.com/consumers/oauth2/v2.0/";
   public static final String MC = "https://api.minecraftservices.com/";
   public static final String SCOPE = "XboxLive.signin offline_access";
   public final Transport transport;
   public final Sleeper sleeper;

   public Flow() {
      this(new HttpTransport(), Thread::sleep);
   }

   public Flow(Transport transport, Sleeper sleeper) {
      this.transport = transport;
      this.sleeper = sleeper;
   }

   public Account login(String text, Consumer<Code> codeConsumer, Consumer<String> action, BooleanSupplier condition) throws Exception {
      Flow flow = this;
      String localText = text;
      Consumer localAction = codeConsumer;
      Consumer action2 = action;
      BooleanSupplier localCondition = condition;
      validateClientId(localText);
      check(localCondition);
      String text2 = "devicecode";
      int value = -1686231487;
      String text3 = "devicecode";
      text2 = "client_id";
      value = 1893483757;
      String text4 = "client_id";
      text2 = "scope";
      value = 1336560844;
      String text5 = "scope";
      text2 = "XboxLive.signin offline_access";
      value = 64997378;
      String text6 = "XboxLive.signin offline_access";
      Map map = Map.of(text4, localText, text5, text6);
      JsonObject json = flow.form(text3, map);
      Flow localFlow = flow;
      text3 = localText;
      Consumer action3 = action2;
      BooleanSupplier condition2 = localCondition;
      JsonObject localJson = json;
      Consumer action4 = localAction;
      String text7 = ClientText.label("Microsoft не выдал код входа. Проверь регистрацию приложения.");
      int localValue = -1016981075;
      String text8 = ClientText.label("Microsoft не выдал код входа. Проверь регистрацию приложения.");
      requireSuccess(localJson, text8);
      long time = System.currentTimeMillis();
      short value2 = 1800;
      int value3 = 1;
      text7 = "expires_in";
      int value4 = 1189869052;
      text8 = "expires_in";
      int value5 = 900;
      int value6 = integer(localJson, text8, value5);
      value5 = Math.max(value3, value6);
      long localTime = Math.min(value2, value5);
      long time2 = 1000L;
      long time3 = localTime * time2;
      long time4 = time + time3;
      Flow flow2 = localFlow;
      text2 = text3;
      Consumer action5 = action4;
      Consumer action6 = action3;
      BooleanSupplier condition3 = condition2;
      JsonObject json2 = localJson;
      long time5 = time4;
      String text9 = "user_code";
      value = 85010122;
      text7 = "user_code";
      String text10 = required(json2, text7);
      text7 = "device_code";
      value = 293657632;
      text8 = "device_code";
      text7 = required(json2, text8);
      Consumer action7 = action6;
      BooleanSupplier condition4 = condition3;
      JsonObject json3 = json2;
      Flow flow3 = flow2;
      long time6 = time5;
      String text11 = text10;
      String text12 = text2;
      String text13 = text7;
      Consumer action8 = action5;
      check(condition4);
      Code code = new Code(text11, time6);
      action8.accept(code);
      int value7 = 5;
      int value8 = 60;
      text7 = "interval";
      value3 = -1861219550;
      text11 = "interval";
      int value9 = 5;
      value5 = integer(json3, text11, value9);
      value9 = Math.min(value8, value5);
      long time7 = Math.max(value7, value9);
      long time8 = 1000L;
      long time9 = time7 * time8;
      Flow flow4 = flow3;
      String text14 = text12;
      Consumer action9 = action7;
      BooleanSupplier condition5 = condition4;
      text4 = text13;
      long time10 = time9;

      while (true) {
         if (System.currentTimeMillis() < time6) {
            Flow flow5 = flow4;
            text11 = text14;
            Consumer action10 = action9;
            BooleanSupplier condition6 = condition5;
            long time11 = time6;
            String text15 = text4;
            long time12 = time10;
            flow5.sleeper.sleep(time12);
            check(condition6);
            String text16 = "token";
            value5 = 1518429552;
            String text17 = "token";
            String text18 = "client_id";
            value5 = 1506787205;
            text2 = "client_id";
            String text19 = "device_code";
            value5 = -812070107;
            text3 = "device_code";
            String text20 = "grant_type";
            value5 = 843527016;
            text4 = "grant_type";
            String text21 = "urn:ietf:params:oauth:grant-type:device_code";
            value5 = -328508690;
            text5 = "urn:ietf:params:oauth:grant-type:device_code";
            Map localMap = Map.of(text2, text11, text3, text15, text4, text5);
            JsonObject json4 = flow5.form(text17, localMap);
            Flow flow6 = flow5;
            text4 = text11;
            Consumer action11 = action10;
            BooleanSupplier condition7 = condition6;
            String text22 = text15;
            JsonObject json5 = json4;
            text8 = "error";
            value5 = -7452615;
            String text23 = "error";
            text8 = optional(json5, text23);
            String text24 = "authorization_pending";
            value5 = 1406448095;
            String text25 = "authorization_pending";
            if (text8.equals(text25)) {
               Flow flow7 = flow6;
               String text26 = text4;
               Consumer action12 = action11;
               BooleanSupplier condition8 = condition7;
               time5 = time11;
               String text27 = text22;
               long time13 = time12;
               flow4 = flow7;
               text14 = text26;
               action9 = action12;
               condition5 = condition8;
               time6 = time5;
               text4 = text27;
               time10 = time13;
               continue;
            }

            long time14 = time12;
            long time15 = time11;
            String text28 = "slow_down";
            value6 = -272020481;
            String text29 = "slow_down";
            if (text8.equals(text29)) {
               Flow flow8 = flow6;
               text2 = text4;
               Consumer action13 = action11;
               BooleanSupplier condition9 = condition7;
               text5 = text22;
               long time16 = time14;
               long time17 = time15;
               time5 = 60000L;
               long time18 = 5000L;
               time6 = time16 + time18;
               long time19 = Math.min(time5, time6);
               flow4 = flow8;
               text14 = text2;
               action9 = action13;
               condition5 = condition9;
               time6 = time17;
               text4 = text5;
               time10 = time19;
               continue;
            }

            Flow flow9 = flow6;
            String text30 = text4;
            Consumer action14 = action11;
            BooleanSupplier condition10 = condition7;
            JsonObject json6 = json5;
            text5 = text8;
            text6 = "authorization_declined";
            int value10 = 1205552512;
            String text31 = "authorization_declined";
            if (text5.equals(text31)) {
               break;
            }

            Flow flow10 = flow9;
            String text32 = text30;
            Consumer action15 = action14;
            BooleanSupplier condition11 = condition10;
            JsonObject json7 = json6;
            String text33 = text5;
            text2 = "access_denied";
            int value11 = 670129378;
            text3 = "access_denied";
            if (text33.equals(text3)) {
               break;
            }

            JsonObject json8 = json7;
            action2 = action15;
            Flow flow11 = flow10;
            text3 = text33;
            localCondition = condition11;
            String text34 = text32;
            text4 = "expired_token";
            value9 = 1546252155;
            text5 = "expired_token";
            if (!text3.equals(text5)) {
               Flow flow12 = flow11;
               String text35 = text34;
               Consumer action16 = action2;
               BooleanSupplier condition12 = localCondition;
               JsonObject json9 = json8;
               String text36 = ClientText.label("Microsoft отклонил вход. Проверь Client ID и разрешения приложения.");
               value7 = 1949796965;
               text11 = ClientText.label("Microsoft отклонил вход. Проверь Client ID и разрешения приложения.");
               requireSuccess(json9, text11);
               Flow flow13 = flow12;
               text2 = text35;
               Consumer action17 = action16;
               BooleanSupplier condition13 = condition12;
               JsonObject json10 = json9;
               return flow13.exchange(text2, json10, action17, condition13);
            }
         }

         text3 = ClientText.label("Код входа истёк. Нажми «Получить новый код».");
         int value12 = -1913807092;
         text4 = ClientText.label("Код входа истёк. Нажми «Получить новый код».");
         AuthException authException = new AuthException(text4);
         throw authException;
      }

      String text37 = ClientText.label("Вход отменён в Microsoft.");
      value8 = 2006324370;
      localText = ClientText.label("Вход отменён в Microsoft.");
      AuthException localAuthException = new AuthException(localText);
      throw localAuthException;
   }

   public Account refresh(String text, String localText, Consumer<String> action, BooleanSupplier condition) throws Exception {
      Flow flow = this;
      String text2 = text;
      String text3 = localText;
      Consumer localAction = action;
      BooleanSupplier localCondition = condition;
      validateClientId(text2);
      check(localCondition);
      String text4 = "token";
      int value = 460775182;
      String text5 = "token";
      text4 = "client_id";
      value = -1256960860;
      String text6 = "client_id";
      text4 = "refresh_token";
      value = -332570534;
      String text7 = "refresh_token";
      text4 = "grant_type";
      value = -1949336249;
      String text8 = "grant_type";
      text4 = "refresh_token";
      value = 1220433622;
      String text9 = "refresh_token";
      text4 = "scope";
      value = 240622310;
      String text10 = "scope";
      text4 = "XboxLive.signin offline_access";
      value = 1479947136;
      String text11 = "XboxLive.signin offline_access";
      Map map = Map.of(text6, text2, text7, text3, text8, text9, text10, text11);
      JsonObject json = flow.form(text5, map);
      Flow localFlow = flow;
      text10 = text2;
      text11 = text3;
      Consumer action2 = localAction;
      BooleanSupplier condition2 = localCondition;
      JsonObject localJson = json;
      String text12 = ClientText.label("Сессия Microsoft истекла. Войди заново.");
      value = 1284333533;
      text2 = ClientText.label("Сессия Microsoft истекла. Войди заново.");
      requireSuccess(localJson, text2);
      String text13 = "refresh_token";
      value = -1445567715;
      text2 = "refresh_token";
      Flow flow2;
      if (!localJson.has(text2)) {
         JsonObject json2 = localJson;
         BooleanSupplier condition3 = condition2;
         Consumer action3 = action2;
         String text14 = text11;
         text11 = text10;
         flow2 = localFlow;
         text2 = "refresh_token";
         value = 1653073621;
         text3 = "refresh_token";
         json2.addProperty(text3, text14);
         action2 = action3;
         condition2 = condition3;
         localJson = json2;
      } else {
         text11 = text10;
         flow2 = localFlow;
      }

      return flow2.exchange(text11, localJson, action2, condition2);
   }

   public Account loginCookies(String text, java.nio.file.Path path, Consumer<String> action, BooleanSupplier condition) throws Exception {
      Flow flow = this;
      String localText = text;
      java.nio.file.Path localPath = path;
      Consumer localAction = action;
      BooleanSupplier localCondition = condition;
      String text2 = ClientText.label("Проверка выбранного файла cookies…");
      int value = 90522034;
      String text3 = ClientText.label("Проверка выбранного файла cookies…");
      localAction.accept(text3);
      AuthGrant authGrant = AuthorizeUtil.authorize(localText, localPath, localCondition);
      check(localCondition);
      String text4 = "token";
      value = -1490866926;
      text3 = "token";
      String text5 = "client_id";
      value = 1609400952;
      String text6 = "client_id";
      String text7 = "grant_type";
      value = 2088363896;
      String text8 = "grant_type";
      String text9 = "authorization_code";
      value = -764229133;
      String text10 = "authorization_code";
      String text11 = "code";
      value = -850047684;
      String text12 = "code";
      String text13 = authGrant.code;
      String text14 = "code_verifier";
      value = -286735007;
      String text15 = "code_verifier";
      text14 = authGrant.verifier;
      text2 = "redirect_uri";
      value = 1439753187;
      String text16 = "redirect_uri";
      text2 = "http://localhost";
      value = 2001369507;
      String text17 = "http://localhost";
      Map map = Map.of(text6, localText, text8, text10, text12, text13, text15, text14, text16, text17);
      JsonObject json = flow.form(text3, map);
      Consumer action2 = localAction;
      BooleanSupplier condition2 = localCondition;
      JsonObject localJson = json;
      Consumer action3 = action2;
      text2 = ClientText.label("Microsoft отклонил вход по cookies. Проверь Client ID и redirect URI http://localhost.");
      value = 24547678;
      text3 = ClientText.label("Microsoft отклонил вход по cookies. Проверь Client ID и redirect URI http://localhost.");
      requireSuccess(localJson, text3);
      return flow.exchange(localText, localJson, action3, condition2);
   }

   public Account exchange(String text, JsonObject localJson, Consumer<String> action, BooleanSupplier condition) throws Exception {
      Flow flow = this;
      String localText = text;
      JsonObject json2 = localJson;
      Consumer localAction = action;
      BooleanSupplier localCondition = condition;
      check(localCondition);
      String text2 = ClientText.label("Проверка Xbox Live…");
      int value = -2095728443;
      String text3 = ClientText.label("Проверка Xbox Live…");
      localAction.accept(text3);
      JsonObject json3 = new JsonObject();
      text3 = "AuthMethod";
      value = -1763053374;
      String text4 = "AuthMethod";
      text3 = "RPS";
      value = -1744053207;
      String text5 = "RPS";
      json3.addProperty(text4, text5);
      Flow localFlow = flow;
      String text6 = localText;
      JsonObject json4 = json2;
      Consumer action2 = localAction;
      BooleanSupplier condition2 = localCondition;
      JsonObject json5 = json3;
      text2 = "SiteName";
      value = 13575118;
      text3 = "SiteName";
      text2 = "user.auth.xboxlive.com";
      value = 785556453;
      text4 = "user.auth.xboxlive.com";
      json5.addProperty(text3, text4);
      Flow flow2 = localFlow;
      text3 = text6;
      JsonObject json6 = json4;
      Consumer action3 = action2;
      BooleanSupplier condition3 = condition2;
      JsonObject json7 = json5;
      String text7 = "RpsTicket";
      int localValue = 1658204368;
      String text8 = "RpsTicket";
      text7 = "access_token";
      localValue = 1918994064;
      String text9 = "access_token";
      text9 = "d=" + required(json6, text9);
      json7.addProperty(text8, text9);
      JsonObject json8 = json7;
      BooleanSupplier condition4 = condition3;
      Consumer action4 = action3;
      JsonObject json9 = json6;
      text4 = text3;
      Flow flow3 = flow2;
      JsonObject json10 = new JsonObject();
      text9 = "Properties";
      localValue = -1684677016;
      String text10 = "Properties";
      json10.add(text10, json8);
      text7 = "RelyingParty";
      localValue = 825510829;
      text9 = "RelyingParty";
      text7 = "http://auth.xboxlive.com";
      localValue = 141442696;
      text10 = "http://auth.xboxlive.com";
      json10.addProperty(text9, text10);
      text7 = text4;
      Consumer action5 = action4;
      BooleanSupplier condition5 = condition4;
      Flow flow4 = flow3;
      JsonObject json11 = json10;
      JsonObject json12 = json9;
      String text11 = "TokenType";
      int value2 = -1850374679;
      localText = "TokenType";
      String text12 = "JWT";
      value2 = -188115525;
      String text13 = "JWT";
      json11.addProperty(localText, text13);
      JsonObject json13 = json11;
      BooleanSupplier condition6 = condition5;
      Consumer action6 = action5;
      JsonObject json14 = json12;
      text8 = text7;
      Flow flow5 = flow4;
      localText = "https://user.auth.xboxlive.com/user/authenticate";
      int value3 = 2017740387;
      String text14 = "https://user.auth.xboxlive.com/user/authenticate";
      JsonObject json15 = flow5.json(text14, json13);
      String text15 = ClientText.label("Xbox Live отклонил вход. Проверь, что создан профиль Xbox.");
      value3 = 1910659458;
      String text16 = ClientText.label("Xbox Live отклонил вход. Проверь, что создан профиль Xbox.");
      requireSuccess(json15, text16);
      Flow flow6 = flow5;
      String text17 = text8;
      JsonObject json16 = json14;
      Consumer action7 = action6;
      BooleanSupplier condition7 = condition6;
      JsonObject json17 = json15;
      text5 = "Token";
      value3 = -541063666;
      String text18 = "Token";
      text5 = required(json17, text18);
      String text19 = hash(json17);
      check(condition7);
      text4 = ClientText.label("Проверка разрешений Xbox…");
      value3 = -1577538548;
      String text20 = ClientText.label("Проверка разрешений Xbox…");
      action7.accept(text20);
      Flow flow7 = flow6;
      text10 = text17;
      JsonObject json18 = json16;
      Consumer action8 = action7;
      BooleanSupplier condition8 = condition7;
      String text21 = text5;
      String text22 = text19;
      JsonObject json19 = new JsonObject();
      text2 = "SandboxId";
      value = -519424436;
      text3 = "SandboxId";
      text2 = "RETAIL";
      value = -1398865953;
      text4 = "RETAIL";
      json19.addProperty(text3, text4);
      Flow flow8 = flow7;
      String text23 = text10;
      JsonObject json20 = json18;
      Consumer action9 = action8;
      BooleanSupplier condition9 = condition8;
      text10 = text21;
      String text24 = text22;
      JsonObject json21 = json19;
      JsonArray array = new JsonArray();
      array.add(text10);
      text10 = "UserTokens";
      value = -1657280121;
      String text25 = "UserTokens";
      json21.add(text25, array);
      JsonObject json22 = new JsonObject();
      localText = "Properties";
      value = -692267547;
      String text26 = "Properties";
      json22.add(text26, json21);
      Consumer action10 = action9;
      BooleanSupplier condition10 = condition9;
      Flow flow9 = flow8;
      String text27 = text24;
      JsonObject json23 = json20;
      JsonObject json24 = json22;
      text10 = text23;
      String text28 = "RelyingParty";
      value = 1428308690;
      text2 = "RelyingParty";
      String text29 = "rp://api.minecraftservices.com/";
      value = -62578192;
      text3 = "rp://api.minecraftservices.com/";
      json24.addProperty(text2, text3);
      Flow flow10 = flow9;
      text7 = text10;
      JsonObject json25 = json23;
      Consumer action11 = action10;
      BooleanSupplier condition11 = condition10;
      String text30 = text27;
      JsonObject json26 = json24;
      localText = "TokenType";
      localValue = 1145615040;
      String text31 = "TokenType";
      localText = "JWT";
      localValue = -183467993;
      String text32 = "JWT";
      json26.addProperty(text31, text32);
      localText = text7;
      json2 = json25;
      localAction = action11;
      localCondition = condition11;
      text2 = text30;
      JsonObject json27 = json26;
      flow = flow10;
      text4 = "https://xsts.auth.xboxlive.com/xsts/authorize";
      value2 = -1837846122;
      text5 = "https://xsts.auth.xboxlive.com/xsts/authorize";
      JsonObject json28 = flow.json(text5, json27);
      text3 = ClientText.label("Xbox не разрешил вход. Проверь профиль, регион и семейные настройки.");
      value2 = -294259588;
      text5 = ClientText.label("Xbox не разрешил вход. Проверь профиль, регион и семейные настройки.");
      requireSuccess(json28, text5);
      BooleanSupplier condition12 = localCondition;
      JsonObject json29 = json2;
      Flow flow11 = flow;
      JsonObject json30 = json28;
      text4 = text2;
      Consumer action12 = localAction;
      String text33 = localText;
      String text34 = hash(json30);
      if (!text4.equals(text34)) {
         text9 = ClientText.label("Xbox вернул несовпадающие учётные записи. Повтори вход.");
         localValue = 1260296648;
         text10 = ClientText.label("Xbox вернул несовпадающие учётные записи. Повтори вход.");
         AuthException authException = new AuthException(text10);
         throw authException;
      }

      JsonObject json31 = json29;
      json7 = json30;
      Consumer action13 = action12;
      Flow flow12 = flow11;
      text7 = text34;
      condition3 = condition12;
      text3 = text33;
      check(condition3);
      text8 = ClientText.label("Проверка лицензии Minecraft…");
      value2 = -121932007;
      text9 = ClientText.label("Проверка лицензии Minecraft…");
      action13.accept(text9);
      Flow flow13 = flow12;
      JsonObject json32 = json7;
      json7 = json31;
      text9 = text7;
      BooleanSupplier condition13 = condition3;
      String text35 = text3;
      JsonObject json33 = new JsonObject();
      String text36 = "identityToken";
      value2 = 738049300;
      String text37 = "identityToken";
      String text38 = "Token";
      value2 = 1410603976;
      localText = "Token";
      String text39 = required(json32, localText);
      text8 = "XBL3.0 x=" + text9 + ";" + text39;
      json33.addProperty(text37, text8);
      Flow flow14 = flow13;
      String text40 = text35;
      JsonObject json34 = json7;
      BooleanSupplier condition14 = condition13;
      JsonObject json35 = json33;
      text5 = "https://api.minecraftservices.com/authentication/login_with_xbox";
      value = 1012668858;
      String text41 = "https://api.minecraftservices.com/authentication/login_with_xbox";
      JsonObject json36 = flow14.json(text41, json35);
      text4 = ClientText.label("Minecraft отклонил приложение. Проверь разрешение App ID для Minecraft API.");
      value = -1200877624;
      String text42 = ClientText.label("Minecraft отклонил приложение. Проверь разрешение App ID для Minecraft API.");
      requireSuccess(json36, text42);
      String text43 = text40;
      json7 = json34;
      BooleanSupplier condition15 = condition14;
      JsonObject json37 = json36;
      Flow flow15 = flow14;
      text9 = "access_token";
      value3 = -1089728993;
      text10 = "access_token";
      text9 = required(json37, text10);
      long time = System.currentTimeMillis();
      int value4 = 1;
      text10 = "expires_in";
      value = 1045008929;
      String text44 = "expires_in";
      int value5 = 0;
      value2 = integer(json37, text44, value5);
      long localTime = Math.max(value4, value2);
      long time2 = 1000L;
      long time3 = localTime * time2;
      long time4 = time + time3;
      text8 = text9;
      long time5 = time4;
      check(condition15);
      text9 = "https://api.minecraftservices.com/entitlements/mcstore";
      value2 = 1085358847;
      text10 = "https://api.minecraftservices.com/entitlements/mcstore";
      JsonObject json38 = flow15.get(text10, text8);
      text10 = ClientText.label("Не удалось проверить лицензию Minecraft.");
      value2 = -1545950330;
      String text45 = ClientText.label("Не удалось проверить лицензию Minecraft.");
      requireSuccess(json38, text45);
      Flow flow16 = flow15;
      text2 = text43;
      JsonObject json39 = json7;
      BooleanSupplier condition16 = condition15;
      text5 = text8;
      long time6 = time5;
      JsonObject json40 = json38;
      String text46 = "items";
      value3 = -2053750570;
      text7 = "items";
      if (json40.has(text7)) {
         flow = flow16;
         localText = text2;
         json2 = json39;
         BooleanSupplier condition17 = condition16;
         String text47 = text5;
         long time7 = time6;
         JsonObject json41 = json40;
         text3 = "items";
         value2 = -116273346;
         text4 = "items";
         if (json41.get(text4).isJsonArray()) {
            JsonObject json42 = json2;
            BooleanSupplier condition18 = condition17;
            text5 = text47;
            Flow flow17 = flow;
            JsonObject json43 = json41;
            text2 = localText;
            String text48 = "items";
            value2 = 1533546738;
            text7 = "items";
            if (!json43.getAsJsonArray(text7).isEmpty()) {
               Flow flow18 = flow17;
               text10 = text2;
               JsonObject json44 = json42;
               BooleanSupplier condition19 = condition18;
               localText = text5;
               long time8 = time7;
               String text49 = "https://api.minecraftservices.com/minecraft/profile";
               value5 = 405158685;
               String text50 = "https://api.minecraftservices.com/minecraft/profile";
               json2 = flow18.get(text50, localText);
               text9 = ClientText.label("Профиль Java Edition не найден. Создай его в официальном лаунчере.");
               value5 = -1143545432;
               String text51 = ClientText.label("Профиль Java Edition не найден. Создай его в официальном лаунчере.");
               requireSuccess(json2, text51);
               String text52 = text10;
               JsonObject json45 = json44;
               BooleanSupplier condition20 = condition19;
               text3 = localText;
               long time9 = time8;
               JsonObject json46 = json2;
               text5 = "name";
               value3 = -695927626;
               String text53 = "name";
               text5 = required(json46, text53);
               String text54 = "id";
               value3 = -161075360;
               String text55 = "id";
               String text56 = required(json46, text55);
               long time10 = time9;
               text4 = text5;
               text5 = text56;
               String text57 = "[A-Za-z0-9_]{3,16}";
               value4 = 1535223883;
               String text58 = "[A-Za-z0-9_]{3,16}";
               if (text4.matches(text58)) {
                  text7 = text52;
                  JsonObject json47 = json45;
                  BooleanSupplier condition21 = condition20;
                  text10 = text3;
                  long time11 = time10;
                  String text59 = text4;
                  String text60 = text5;
                  localText = "[a-fA-F0-9]{32}";
                  value5 = 2081115545;
                  String text61 = "[a-fA-F0-9]{32}";
                  if (text60.matches(text61)) {
                     BooleanSupplier condition22 = condition21;
                     String text62 = text10;
                     String text63 = text59;
                     String text64 = text7;
                     String text65 = text60;
                     JsonObject json48 = json47;
                     byte data = 0;
                     int value6 = 8;
                     text2 = text65.substring(data, value6);
                     data = 8;
                     value6 = (byte)12;
                     text3 = text65.substring(data, value6);
                     data = 12;
                     value6 = (byte)16;
                     text4 = text65.substring(data, value6);
                     data = 16;
                     value6 = (byte)20;
                     text5 = text65.substring(data, value6);
                     data = 20;
                     String text66 = text65.substring(data);
                     UUID uUID = UUID.fromString(text2 + "-" + text3 + "-" + text4 + "-" + text5 + "-" + text66);
                     text10 = text64;
                     JsonObject json49 = json48;
                     BooleanSupplier condition23 = condition22;
                     localText = text62;
                     long time12 = time11;
                     String text67 = text63;
                     UUID localUUID = uUID;
                     check(condition23);
                     String text68 = "refresh_token";
                     value6 = -839628714;
                     text2 = "refresh_token";
                     String text69 = required(json49, text2);
                     return new Account(text67, localUUID, localText, text69, text10, time12);
                  }
               }

               localText = ClientText.label("Minecraft вернул некорректный профиль.");
               value3 = -1440997178;
               String text70 = ClientText.label("Minecraft вернул некорректный профиль.");
               AuthException localAuthException = new AuthException(text70);
               throw localAuthException;
            }
         }
      }

      text10 = ClientText.label("На аккаунте нет доступной лицензии Minecraft: Java Edition.");
      value3 = 835207194;
      String text71 = ClientText.label("На аккаунте нет доступной лицензии Minecraft: Java Edition.");
      AuthException authException2 = new AuthException(text71);
      throw authException2;
   }

   public JsonObject form(String path, Map<String, String> fields) throws Exception {
      String data = fields.entrySet().stream().map(e -> encode(e.getKey()) + "=" + encode(e.getValue())).collect(Collectors.joining("&"));
      return this.transport.request("https://login.microsoftonline.com/consumers/oauth2/v2.0/" + path, "application/x-www-form-urlencoded", data, null);
   }

   public JsonObject json(String url, JsonObject body) throws Exception {
      return this.transport.request(url, "application/json", body.toString(), null);
   }

   public JsonObject get(String url, String token) throws Exception {
      return this.transport.request(url, null, null, token);
   }

   public static String encode(String value) {
      return URLEncoder.encode(value, StandardCharsets.UTF_8);
   }

   public static String hash(JsonObject value) throws AuthException {
      try {
         return required(value.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject(), "uhs");
      } catch (RuntimeException runtimeException) {
         throw new AuthException(ClientText.label("Xbox вернул неполный профиль."));
      }
   }

   public static void validateClientId(String id) throws AuthException {
      if (id == null || !id.matches("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}")) {
         throw new AuthException(ClientText.label("Вставь Application (client) ID своего приложения Microsoft."));
      }
   }

   public static void check(BooleanSupplier cancelled) {
      if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) {
         throw new CancellationException();
      }
   }

   public static String optional(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
   }

   public static String required(JsonObject o, String key) throws AuthException {
      String value = optional(o, key);
      if (value.isBlank()) {
         throw new AuthException(ClientText.label("Служба входа вернула неполный ответ. Повтори вход."));
      } else {
         return value;
      }
   }

   public static int integer(JsonObject o, String key, int fallback) {
      try {
         return o.get(key).getAsInt();
      } catch (RuntimeException runtimeException) {
         return fallback;
      }
   }

   public static void requireSuccess(JsonObject value, String message) throws AuthException {
      if (value.has("_http_error") || value.has("error") || value.has("XErr")) {
         throw new AuthException(message);
      }
   }

}
