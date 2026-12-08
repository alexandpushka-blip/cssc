package tech.templar.ui;
import tech.templar.util.script.LuaSafe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

public class JsonComponentCursor {
   public final JsonObject component;

   public JsonComponentCursor(JsonObject obj) {
      this.component = obj;
   }

   @LuaSafe
   public JsonComponentCursor next(String key) {
      JsonElement el = this.component.get(key);
      return el != null && el.isJsonObject() ? new JsonComponentCursor(el.getAsJsonObject()) : null;
   }

   @LuaSafe
   public Object get(String key) {
      JsonElement el = this.component.get(key);
      if (el != null && !el.isJsonNull()) {
         if (el.isJsonPrimitive()) {
            JsonPrimitive prim = el.getAsJsonPrimitive();
            if (prim.isBoolean()) {
               return prim.getAsBoolean();
            }

            if (prim.isNumber()) {
               Number num = prim.getAsNumber();
               double d = num.doubleValue();
               if (d == (int)d) {
                  return (int)d;
               }

               if (d == (long)d) {
                  return (long)d;
               }

               return d;
            }

            if (prim.isString()) {
               return prim.getAsString();
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
