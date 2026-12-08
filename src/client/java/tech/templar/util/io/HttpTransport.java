package tech.templar.util.io;
import tech.templar.util.text.ClientText;
import tech.templar.util.player.User;
import tech.templar.auth.AuthException;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class HttpTransport implements Transport {
   public final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).followRedirects(Redirect.NEVER).build();

   @Override
   public JsonObject request(String url, String type, String body, String bearer) throws Exception {
      Builder builder = HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(25L))
         .header("Accept", "application/json")
         .header("User-Agent", "Templar/26.2");
      if (bearer != null) {
         builder.header("Authorization", "Bearer " + bearer);
      }

      if (body != null) {
         builder.header("Content-Type", type).POST(BodyPublishers.ofString(body));
      } else {
         builder.GET();
      }

      HttpResponse<InputStream> response = this.client.send(builder.build(), BodyHandlers.ofInputStream());

      try (InputStream stream = response.body()) {
         byte[] bytes = stream.readNBytes(1048577);
         if (bytes.length > 1048576) {
            throw new AuthException(ClientText.label("Слишком большой ответ службы входа."));
         }

         JsonObject result;
         try {
            result = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
         } catch (RuntimeException e) {
            throw new AuthException(ClientText.label("Служба входа временно недоступна."));
         }

         if (response.statusCode() < 200 || response.statusCode() >= 300) {
            result.addProperty("_http_error", response.statusCode());
         }

         return result;
      }
   }
}
