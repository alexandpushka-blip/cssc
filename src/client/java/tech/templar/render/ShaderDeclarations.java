package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.util.math.Space;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ShaderDeclarations {
   public static final String UNIFORM = "CameraClipAnimation";
   public static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(?:void\\s*)?\\)");
   public static final Pattern OUTPUT = Pattern.compile("\\bout\\s+vec4\\s+(\\w+)\\s*;");
   public static final String TABLE = "layout(std140) uniform CameraClipAnimation { ivec4 TemplarClipData[1024]; };\n";

   public static String declarations(String source, String code) {
      int end = source.indexOf(10, source.indexOf("#version"));
      if (end < 0) {
         throw new IllegalArgumentException("CameraClip shader lacks #version");
      } else {
         return source.substring(0, end + 1) + code + source.substring(end + 1);
      }
   }

   public static String vertex(String source, Space space) {
      if (!MAIN.matcher(source).find()) {
         throw new IllegalArgumentException("CameraClip vertex main missing");
      }

      String prefix = "out vec3 templarClipPosition;\nflat out int templarClipTagged;\n";
      String position;
      String tag;
      if (space == Space.TERRAIN) {
         position = "Position + vec3(ChunkPosition - CameraBlockPos)";
         tag = "int(round(Color.a * 255.0)) == 1 ? 1 : 0";
      } else {
         prefix = prefix + "layout(std140) uniform CameraClipAnimation { ivec4 TemplarClipData[1024]; };\n";
         position = (space == Space.SODIUM ? "_vert_position + u_RegionOffset + _get_draw_translation(_draw_id)" : "Position")
            + " + intBitsToFloat(TemplarClipData[0].xyz)";
         tag = space == Space.SODIUM ? "int(round(_vert_color.a * 255.0)) == 1 ? 1 : 0" : "1";
      }

      String patched = MAIN.matcher(source).replaceFirst("void templarClipVertexMain()");
      return declarations(patched, prefix)
         + "\nvoid main() { templarClipVertexMain(); templarClipPosition = "
         + position
         + "; templarClipTagged = "
         + tag
         + "; }\n";
   }

   public static String fragment(String source, Space space) {
      if (space == Space.TERRAIN) {
         source = source.replace("* vertexColor", "* vec4(vertexColor.rgb, templarClipTagged != 0 ? 1.0 : vertexColor.a)");
      } else if (space == Space.SODIUM) {
         source = source.replace("color *= v_Color;", "color *= vec4(v_Color.rgb, templarClipTagged != 0 ? 1.0 : v_Color.a);");
      }

      Matcher output = OUTPUT.matcher(source);
      if (output.find() && MAIN.matcher(source).find()) {
         String patched = MAIN.matcher(source).replaceFirst("void templarClipFragmentMain()");
         String code = "in vec3 templarClipPosition;\nflat in int templarClipTagged;\nlayout(std140) uniform CameraClipAnimation { ivec4 TemplarClipData[1024]; };\n"
            + lookupSource(space);
         return declarations(patched, code)
            + "\nvoid main() { float clipOpacity = templarClipTagged != 0 ? templarClipOpacity(templarClipPosition) : 1.0; templarClipFragmentMain(); "
            + output.group(1)
            + ".a *= clipOpacity; }\n";
      } else {
         throw new IllegalArgumentException("CameraClip fragment output/main missing");
      }
   }

   public static String lookupSource(Space space) {
      String fallback = space == Space.MODEL
         ? "intBitsToFloat(TemplarClipData[1].w)"
         : "(TemplarClipData[0].w != 0 ? intBitsToFloat(TemplarClipData[1].w) : 1.0)";
      return "uint templarClipHash(uint k) {\n    k ^= k >> 16u; k *= 0x7feb352du; k ^= k >> 15u;\n    k *= 0x846ca68bu; k ^= k >> 16u; return k % 2044u;\n}\nfloat templarClipLookup(ivec3 p) {\n    if (any(lessThan(p, ivec3(-512))) || any(greaterThan(p, ivec3(511)))) return 1.0;\n    uvec3 v = uvec3(p + ivec3(512));\n    uint k = v.x | (v.y << 10u) | (v.z << 20u);\n    uint s = templarClipHash(k);\n    for (int i = 0; i < 2044; ++i) {\n        ivec4 row = TemplarClipData[2 + int(s >> 1u)];\n        ivec2 cell = ((s & 1u) == 0u) ? row.xy : row.zw;\n        if (cell.y == 0) return CLIP_FALLBACK;\n        if (uint(cell.x) == k) return intBitsToFloat(cell.y);\n        s = (s + 1u) % 2044u;\n    }\n    return CLIP_FALLBACK;\n}\nfloat templarClipOpacity(vec3 p) {\n    vec3 n = cross(dFdx(p), dFdy(p));\n    // Close faces can cover thousands of pixels: their derivative cross-product is\n    // tiny but still valid. Rescale before normalization instead of dropping the\n    // inward bias at an arbitrary absolute threshold and sampling the next voxel.\n    float scale = max(max(abs(n.x), abs(n.y)), abs(n.z));\n    if (scale > 0.0) {\n        n /= scale;\n        n *= inversesqrt(dot(n, n));\n        if (!gl_FrontFacing) n = -n;\n        p -= n * 0.002;\n    }\n    return templarClipLookup(ivec3(floor(p)));\n}\n"
         .replace("CLIP_FALLBACK", fallback);
   }
}
