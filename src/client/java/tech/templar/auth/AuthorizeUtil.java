package tech.templar.auth;
import tech.templar.util.text.ClientText;
import tech.templar.util.player.User;
import tech.templar.world.Path;

import java.io.InputStream;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

public final class AuthorizeUtil {
   public static final String REDIRECT = "http://localhost";

   public static AuthGrant authorize(String text, java.nio.file.Path path, BooleanSupplier condition) throws Exception {
      Flow.validateClientId(text);
      if (Files.isRegularFile(path) && Files.size(path) != 0L && Files.size(path) <= 262144L) {
         CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER);

         byte[] data;
         try (InputStream inputStream = Files.newInputStream(path)) {
            data = inputStream.readNBytes(262145);
         }

         if (data.length > 262144) {
            throw new AuthException(ClientText.label("Файл cookies превышает 256 КБ."));
         }

         int value;
         try {
            value = importCookies(new String(data, StandardCharsets.UTF_8).lines().toList(), cookieManager, System.currentTimeMillis() / 1000L);
         } finally {
            Arrays.fill(data, (byte)0);
         }

         if (value == 0) {
            throw new AuthException(ClientText.label("В файле нет действующих cookies входа Microsoft в формате Netscape."));
         }

         HttpClient httpClient = HttpClient.newBuilder().cookieHandler(cookieManager).connectTimeout(Duration.ofSeconds(10L)).followRedirects(Redirect.NEVER).build();
         String localText = random();
         String text2 = random();
         String text3 = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(MessageDigest.getInstance("SHA-256").digest(localText.getBytes(StandardCharsets.US_ASCII)));
         URI uRI = URI.create(
            "https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize?client_id="
               + encode(text)
               + "&response_type=code&response_mode=query&redirect_uri="
               + encode("http://localhost")
               + "&scope="
               + encode("XboxLive.signin offline_access")
               + "&prompt=none&state="
               + text2
               + "&code_challenge_method=S256&code_challenge="
               + text3
         );

         try {
            for (int localValue = 0; localValue < 12; localValue++) {
               if (condition.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                  throw new CancellationException();
               }

               if (isCallback(uRI)) {
                  return parseGrant(uRI, text2, localText);
               }

               if (!trusted(uRI)) {
                  throw new AuthException(ClientText.label("Microsoft вернул неподдерживаемое перенаправление. Используй вход в браузере."));
               }

               HttpRequest httpRequest = HttpRequest.newBuilder(uRI)
                  .timeout(Duration.ofSeconds(20L))
                  .header("User-Agent", "Templar/26.2")
                  .header("Accept", "text/html")
                  .GET()
                  .build();
               HttpResponse httpResponse = httpClient.send(httpRequest, BodyHandlers.ofInputStream());

               try (InputStream localInputStream = (InputStream)httpResponse.body()) {
                  int value2 = httpResponse.statusCode();
                  if (value2 < 300 || value2 >= 400 || !httpResponse.headers().firstValue("Location").isPresent()) {
                     throw new AuthException(ClientText.label("Cookies не дали тихий вход: истекли или нужно подтверждение Microsoft. Войди через браузер."));
                  }

                  uRI = uRI.resolve(httpResponse.headers().firstValue("Location").orElseThrow());
               }
            }

            throw new AuthException(ClientText.label("Слишком много перенаправлений Microsoft. Используй вход в браузере."));
         } finally {
            cookieManager.getCookieStore().removeAll();
            httpClient.close();
         }
      } else {
         throw new AuthException(ClientText.label("Выбери файл cookies Netscape размером до 256 КБ."));
      }
   }

   public static int importCookies(List<String> lines, CookieManager jar, long now) {
      int imported = 0;

      for (String raw : lines) {
         String line = raw.startsWith("#HttpOnly_") ? raw.substring(10) : raw;
         if (!line.startsWith("#") && !line.isBlank()) {
            String[] fields = line.split("\t", 7);
            if (fields.length == 7) {
               String domain = fields[0].toLowerCase(Locale.ROOT);
               String host = domain.startsWith(".") ? domain.substring(1) : domain;
               if (List.of("login.live.com", "live.com", "login.microsoftonline.com", "microsoftonline.com").contains(host)) {
                  long expires;
                  try {
                     expires = Long.parseLong(fields[4]);
                  } catch (NumberFormatException e) {
                     continue;
                  }

                  if ((expires == 0L || expires > now)
                     && fields[2].startsWith("/")
                     && !fields[5].isBlank()
                     && !fields[6].chars().anyMatch(c -> c < 32 || c == 127)) {
                     try {
                        HttpCookie cookie = new HttpCookie(fields[5], fields[6]);
                        cookie.setVersion(0);
                        cookie.setDomain(domain);
                        cookie.setPath(fields[2]);
                        cookie.setSecure(true);
                        cookie.setHttpOnly(raw.startsWith("#HttpOnly_"));
                        if (expires > 0L) {
                           cookie.setMaxAge(expires - now);
                        }

                        jar.getCookieStore().add(URI.create("https://" + host), cookie);
                        imported++;
                     } catch (IllegalArgumentException illegalArgumentException) {
                     }

                     if (imported >= 128) {
                        break;
                     }
                  }
               }
            }
         }
      }

      return imported;
   }

   public static boolean trusted(URI uri) {
      return "https".equalsIgnoreCase(uri.getScheme())
         && uri.getUserInfo() == null
         && uri.getFragment() == null
         && (uri.getPort() == -1 || uri.getPort() == 443)
         && List.of("login.microsoftonline.com", "login.live.com", "account.live.com", "consent.live.com").contains(uri.getHost());
   }

   public static boolean isCallback(URI uri) {
      return "http://localhost".equals(uri.getScheme() + "://" + uri.getAuthority())
         && (uri.getPath().isEmpty() || uri.getPath().equals("/"))
         && uri.getFragment() == null;
   }

   public static AuthGrant parseGrant(URI uri, String expectedState, String verifier) throws Exception {
      if (!isCallback(uri)) {
         throw new AuthException(ClientText.label("Неверный адрес возврата Microsoft."));
      }

      Map<String, String> query = new HashMap<>();
      if (uri.getRawQuery() != null) {
         for (String item : uri.getRawQuery().split("&")) {
            String[] pair = item.split("=", 2);
            String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
            if (query.put(key, pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "") != null) {
               throw new AuthException(ClientText.label("Неоднозначный ответ Microsoft. Повтори вход."));
            }
         }
      }

      if (!MessageDigest.isEqual(expectedState.getBytes(StandardCharsets.UTF_8), query.getOrDefault("state", "").getBytes(StandardCharsets.UTF_8))) {
         throw new AuthException(ClientText.label("Проверка безопасности входа не пройдена. Повтори вход."));
      } else if (!query.containsKey("error") && !query.getOrDefault("code", "").isBlank()) {
         return new AuthGrant(query.get("code"), verifier);
      } else {
         throw new AuthException(ClientText.label("Microsoft требует подтверждение или повторный вход. Используй браузерный вход."));
      }
   }

   public static String encode(String value) {
      return URLEncoder.encode(value, StandardCharsets.UTF_8);
   }

   public static String random() {
      byte[] bytes = new byte[32];
      new SecureRandom().nextBytes(bytes);
      return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
   }
}
