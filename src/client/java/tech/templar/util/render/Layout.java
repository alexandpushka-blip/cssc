package tech.templar.util.render;
import tech.templar.util.io.PackingField;
import tech.templar.util.misc.Member;
import tech.templar.util.ui.Entry;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.joml.Matrix4fc;
import org.joml.Vector2fc;
import org.joml.Vector2ic;
import org.joml.Vector3fc;
import org.joml.Vector3ic;
import org.joml.Vector4fc;
import org.joml.Vector4ic;

public final class Layout {
   public static final String BLOCK_NAME = "CrmParameters";
   public static final Pattern UNIFORM = Pattern.compile("\\buniform\\s+(\\w+)\\s+(\\w+)\\s*(?:\\[([^]]+)])?\\s*;");
   public static final Pattern BLOCK = Pattern.compile("\\buniform\\s+(\\w+)\\s*\\{");
   public static final Pattern DEFINE = Pattern.compile("(?m)^\\s*#define\\s+(\\w+)\\s+([0-9]+)\\s*$");
   public static final Pattern COMMENTS = Pattern.compile("/\\*.*?\\*/|//[^\\r\\n]*", 32);
   public final List<Member> members;
   public final List<String> samplers;
   public final List<String> blocks;
   public final String vertexSource;
   public final String fragmentSource;
   public final int byteSize;
   public final PackingField[] packingFields;

   public Layout(String vertex, String fragment) {
      String[] source = new String[]{COMMENTS.matcher(vertex).replaceAll(""), COMMENTS.matcher(fragment).replaceAll("")};
      LinkedHashMap<String, String[]> declarations = new LinkedHashMap<>();
      LinkedHashSet<String> textureNames = new LinkedHashSet<>();
      LinkedHashSet<String> blockNames = new LinkedHashSet<>();
      HashMap<String, Integer> defines = new HashMap<>();

      for (String stage : source) {
         Matcher matcher = DEFINE.matcher(stage);

         while (matcher.find()) {
            defines.put(matcher.group(1), Integer.parseInt(matcher.group(2)));
         }
      }

      for (String stage : source) {
         Matcher matcher = UNIFORM.matcher(stage);

         while (matcher.find()) {
            String type = matcher.group(1);
            String name = matcher.group(2);
            String count = matcher.group(3);
            if (type.startsWith("sampler")) {
               if (!type.equals("sampler2D") || count != null) {
                  throw new IllegalArgumentException("Unsupported CRM sampler: " + matcher.group());
               }

               textureNames.add(name);
            } else {
               String[] declaration = new String[]{type, count};
               String[] old = declarations.putIfAbsent(name, declaration);
               if (old != null && !Arrays.equals(old, declaration)) {
                  throw new IllegalArgumentException("Inconsistent uniform across stages: " + name);
               }
            }
         }

         matcher = BLOCK.matcher(stage);

         while (matcher.find()) {
            blockNames.add(matcher.group(1));
         }
      }

      if (blockNames.contains("CrmParameters")) {
         throw new IllegalArgumentException("Reserved block CrmParameters");
      }

      ArrayList<Member> packed = new ArrayList<>();
      StringBuilder declaration = new StringBuilder("layout(std140) uniform CrmParameters {\n");
      int offset = 0;

      for (java.util.Map.Entry<String, String[]> entry : declarations.entrySet()) {
         String type = entry.getValue()[0];
         String expression = entry.getValue()[1];
         int count = expression == null ? 1 : arrayLength(expression, defines);
         int components = components(type);
         boolean matrix = type.equals("mat4");
         boolean array = expression != null;
         int alignment = !matrix && !array && components < 3 ? components * 4 : 16;
         int size = matrix ? 64 : components * 4;
         int stride = array ? align(size, 16) : size;
         offset = align(offset, alignment);
         packed.add(new Member(type, entry.getKey(), count, array, offset, stride));
         offset = Math.addExact(offset, Math.multiplyExact(count, stride));
         declaration.append("    ").append(type).append(' ').append(entry.getKey());
         if (array) {
            declaration.append('[').append(count).append(']');
         }

         declaration.append(";\n");
      }

      declaration.append("};\n");
      this.members = List.copyOf(packed);
      this.packingFields = new PackingField[this.members.size()];

      for (int i = 0; i < this.packingFields.length; i++) {
         Member member = this.members.get(i);
         String type = member.type();
         this.packingFields[i] = new PackingField(
            member, components(type), type.equals("mat4"), type.startsWith("i") || type.startsWith("u") || type.equals("bool")
         );
      }

      this.samplers = List.copyOf(textureNames);
      this.blocks = List.copyOf(blockNames);
      this.byteSize = align(offset, 16);
      String block = this.members.isEmpty() ? "" : declaration.toString();
      this.vertexSource = rewrite(source[0], block);
      this.fragmentSource = rewrite(source[1], block);
   }

   public static int align(int value, int alignment) {
      return (value + alignment - 1) / alignment * alignment;
   }

   public static int components(String type) {
      String text = type;
      byte data = -1;
      switch (text.hashCode()) {
         case 104431:
            if (text.equals("int")) {
               boolean flag = true;
               return 1;
            }
            break;
         case 3029738:
            if (text.equals("bool")) {
               data = 3;
               return 1;
            }
            break;
         case 3344084:
            if (text.equals("mat4")) {
               data = 13;
            }
            break;
         case 3589978:
            if (text.equals("uint")) {
               data = 2;
               return 1;
            }
            break;
         case 3615518:
            if (text.equals("vec2")) {
               data = 4;
               return 2;
            }
            break;
         case 3615519:
            if (text.equals("vec3")) {
               data = 7;
               return 3;
            }
            break;
         case 3615520:
            if (text.equals("vec4")) {
               data = 10;
               return 4;
            }
            break;
         case 97526364:
            if (text.equals("float")) {
               boolean localFlag = false;
               return 1;
            }
            break;
         case 100585223:
            if (text.equals("ivec2")) {
               data = 5;
               return 2;
            }
            break;
         case 100585224:
            if (text.equals("ivec3")) {
               data = 8;
               return 3;
            }
            break;
         case 100585225:
            if (text.equals("ivec4")) {
               data = 11;
               return 4;
            }
            break;
         case 111667475:
            if (text.equals("uvec2")) {
               data = 6;
               return 2;
            }
            break;
         case 111667476:
            if (text.equals("uvec3")) {
               data = 9;
               return 3;
            }
            break;
         case 111667477:
            if (text.equals("uvec4")) {
               data = 12;
               return 4;
            }
      }

      switch (data) {
         case 0:
         case 1:
         case 2:
         case 3:
            return 1;
         case 4:
         case 5:
         case 6:
            return 2;
         case 7:
         case 8:
         case 9:
            return 3;
         case 10:
         case 11:
         case 12:
            return 4;
         case 13:
            return 16;
         default:
            throw new IllegalArgumentException("Unsupported CRM uniform type " + type);
      }
   }

   public static int arrayLength(String expression, Map<String, Integer> defines) {
      int length = 0;

      for (String token : expression.replace("(", "").replace(")", "").split("\\+")) {
         token = token.trim();
         Integer constant = defines.get(token);
         length = Math.addExact(length, constant != null ? constant : Integer.parseInt(token));
      }

      if (length >= 1 && length <= 4096) {
         return length;
      } else {
         throw new IllegalArgumentException("CRM uniform array size " + length);
      }
   }

   public static String rewrite(String source, String block) {
      Matcher matcher = UNIFORM.matcher(source);
      StringBuilder result = new StringBuilder();

      while (matcher.find()) {
         matcher.appendReplacement(result, matcher.group(1).startsWith("sampler") ? Matcher.quoteReplacement(matcher.group()) : "");
      }

      matcher.appendTail(result);
      String clean = result.toString().stripLeading();
      Matcher version = Pattern.compile("(?m)^\\s*#version[^\\r\\n]*[\\r\\n]+").matcher(clean);
      int insertion = version.find() ? version.end() : 0;
      return clean.substring(0, insertion) + block + clean.substring(insertion);
   }

   public void pack(ByteBuffer destination, Map<String, ?> values) {
      if (destination.remaining() < this.byteSize) {
         throw new IllegalArgumentException("CRM uniform buffer too small");
      }

      int base = destination.position();
      ByteOrder order = destination.order();
      destination.order(ByteOrder.nativeOrder());

      try {
         for (int i = 0; i < this.byteSize; i += 8) {
            destination.putLong(base + i, 0L);
         }

         for (PackingField field : this.packingFields) {
            Member member = field.member();
            Object value = values.get(member.name());
            if (value != null) {
               for (int element = 0; element < member.count(); element++) {
                  int start = base + member.offset() + element * member.stride();
                  if (field.matrix()) {
                     if (member.array()) {
                        throw new IllegalArgumentException("Matrix arrays require an explicit uploader");
                     }

                     ((Matrix4fc)value).get(start, destination);
                  } else {
                     for (int component = 0; component < field.components(); component++) {
                        int index = element * field.components() + component;
                        if (field.integer()) {
                           destination.putInt(start + component * 4, intComponent(value, index));
                        } else {
                           destination.putFloat(start + component * 4, floatComponent(value, index));
                        }
                     }
                  }
               }
            }
         }

         destination.position(base + this.byteSize);
      } finally {
         destination.order(order);
      }
   }

   public static float floatComponent(Object value, int index) {
      return switch (value) {
         case Number number -> number.floatValue();
         case float[] array -> index < array.length ? array[index] : 0.0F;
         case Vector2fc vector -> vector.get(index);
         case Vector3fc vector -> vector.get(index);
         case Vector4fc vector -> vector.get(index);
         default -> throw new IllegalArgumentException("Unsupported CRM float value " + value.getClass());
      };
   }

   public static int intComponent(Object value, int index) {
      return switch (value) {
         case Number number -> number.intValue();
         case Boolean bool -> bool ? 1 : 0;
         case int[] array -> index < array.length ? array[index] : 0;
         case Vector2ic vector -> vector.get(index);
         case Vector3ic vector -> vector.get(index);
         case Vector4ic vector -> vector.get(index);
         default -> throw new IllegalArgumentException("Unsupported CRM integer value " + value.getClass());
      };
   }

   public List<Member> members() {
      return this.members;
   }

   public List<String> samplers() {
      return this.samplers;
   }

   public List<String> blocks() {
      return this.blocks;
   }

   public int byteSize() {
      return this.byteSize;
   }

   public String vertexSource() {
      return this.vertexSource;
   }

   public String fragmentSource() {
      return this.fragmentSource;
   }
}
