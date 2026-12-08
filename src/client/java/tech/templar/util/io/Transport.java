package tech.templar.util.io;

import com.google.gson.JsonObject;

@FunctionalInterface
public interface Transport {
   JsonObject request(String text, String localText, String text2, String text3) throws Exception;
}
