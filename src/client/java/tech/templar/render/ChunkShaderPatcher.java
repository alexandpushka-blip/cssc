package tech.templar.render;

public final class ChunkShaderPatcher {
   public static String patch(String source, String mode, int height) {
      if (source != null && !source.contains("_templarChunkAnimation")) {
         String anchor = "gl_Position = u_ProjectionMatrix";
         int at = source.indexOf(anchor);
         if (at >= 0 && source.substring(0, at).contains("int chunkFade =") && source.substring(0, at).contains("fadeFactor =")) {
            String h = Math.clamp(height, 4, 200) + ".0";

            String body = switch (mode) {
               case "Пружина" -> "position.y += (_jT*_jT*_jT - sin(_jVis*3.14159)*(1.0-_jVis)*0.12) * " + h + ";";
               case "Сканлайн" -> "float _jb = floor(position.y / 16.0) * 16.0;position.y = mix(_jb, position.y, clamp(1.0 - _jT*_jT*_jT, 0.02, 1.0));";
               default -> "position.y += _jT*_jT*_jT * " + h + ";";
            };
            String inject = "\n#ifdef USE_FOG\n    { // _templarChunkAnimation\n        if (u_CurrentTime > 0 && chunkFade >= 0) {\n            float _jVis = clamp(fadeFactor, 0.0, 1.0);\n            float _jT = 1.0 - _jVis;\n            "
               + body
               + "\n        }\n    }\n#endif\n    ";
            return source.substring(0, at) + inject + source.substring(at);
         } else {
            return null;
         }
      } else {
         return null;
      }
   }
}
