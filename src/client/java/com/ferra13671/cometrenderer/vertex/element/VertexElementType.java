package com.ferra13671.cometrenderer.vertex.element;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.exceptions.impl.vertex.IllegalVertexElementStructureException;
import java.awt.Color;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import org.joml.Vector2f;
import org.joml.Vector2i;
import org.joml.Vector3f;
import org.joml.Vector3i;
import org.joml.Vector4f;
import org.joml.Vector4i;
import org.lwjgl.system.MemoryUtil;

@API(status = Status.MAINTAINED, since = "1.4")
public record VertexElementType<T>(String name, int size, int offset, int glId, Class<T> clazz, BiConsumer<Long, T[]> uploadConsumer) {
   public static final VertexElementType<Float> FLOAT = builder(Float.class).name("Float").offset(4).glId(5126).uploadConsumer((pointer, data) -> {
      for (int i = 0; i < data.length; i++) {
         MemoryUtil.memPutFloat(pointer + 4L * i, data[i]);
      }
   }).build();
   public static final VertexElementType<Integer> INT = builder(Integer.class).name("Int").offset(4).glId(5124).uploadConsumer((pointer, data) -> {
      for (int i = 0; i < data.length; i++) {
         MemoryUtil.memPutInt(pointer + 4L * i, data[i]);
      }
   }).build();
   public static final VertexElementType<Short> SHORT = builder(Short.class).name("Short").offset(2).glId(5122).uploadConsumer((pointer, data) -> {
      for (int i = 0; i < data.length; i++) {
         MemoryUtil.memPutShort(pointer + 2L * i, data[i]);
      }
   }).build();
   public static final VertexElementType<Byte> BYTE = builder(Byte.class).name("Byte").offset(1).glId(5120).uploadConsumer((pointer, data) -> {
      for (int i = 0; i < data.length; i++) {
         MemoryUtil.memPutByte(pointer + i, data[i]);
      }
   }).build();
   public static final VertexElementType<Integer> UNSIGNED_INT = builder(Integer.class)
      .name("Unsigned int")
      .offset(4)
      .glId(5125)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i]);
         }
      })
      .build();
   public static final VertexElementType<Short> UNSIGNED_SHORT = builder(Short.class)
      .name("Unsigned short")
      .offset(2)
      .glId(5123)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutShort(pointer + 2L * i, data[i]);
         }
      })
      .build();
   public static final VertexElementType<Byte> UNSIGNED_BYTE = builder(Byte.class)
      .name("Unsigned byte")
      .offset(1)
      .glId(5121)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutByte(pointer + i, data[i]);
         }
      })
      .build();
   public static final VertexElementType<Vector2i> VECTOR_2_INT = builder(Vector2i.class)
      .name("Vector2i")
      .size(8)
      .offset(4)
      .glId(5124)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutInt(pointer + 4L * i + 4L, data[i].y);
         }
      })
      .build();
   public static final VertexElementType<Vector2i> UNSIGNED_VECTOR_2_INT = builder(Vector2i.class)
      .name("Unsigned Vector2i")
      .size(8)
      .offset(4)
      .glId(5125)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutInt(pointer + 4L * i + 4L, data[i].y);
         }
      })
      .build();
   public static final VertexElementType<Vector2f> VECTOR_2_FLOAT = builder(Vector2f.class)
      .name("Vector2f")
      .size(8)
      .offset(4)
      .glId(5126)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutFloat(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutFloat(pointer + 4L * i + 4L, data[i].y);
         }
      })
      .build();
   public static final VertexElementType<Vector3i> VECTOR_3_INT = builder(Vector3i.class)
      .name("Vector3i")
      .size(12)
      .offset(4)
      .glId(5124)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutInt(pointer + 4L * i + 4L, data[i].y);
            MemoryUtil.memPutInt(pointer + 4L * i + 8L, data[i].z);
         }
      })
      .build();
   public static final VertexElementType<Vector3i> UNSIGNED_VECTOR_3_INT = builder(Vector3i.class)
      .name("Unsigned Vector3i")
      .size(12)
      .offset(4)
      .glId(5125)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutInt(pointer + 4L * i + 4L, data[i].y);
            MemoryUtil.memPutInt(pointer + 4L * i + 8L, data[i].z);
         }
      })
      .build();
   public static final VertexElementType<Vector3f> VECTOR_3_FLOAT = builder(Vector3f.class)
      .name("Vector3f")
      .size(12)
      .offset(4)
      .glId(5126)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutFloat(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutFloat(pointer + 4L * i + 4L, data[i].y);
            MemoryUtil.memPutFloat(pointer + 4L * i + 8L, data[i].z);
         }
      })
      .build();
   public static final VertexElementType<Vector4i> VECTOR_4_INT = builder(Vector4i.class)
      .name("Vector4i")
      .size(16)
      .offset(4)
      .glId(5124)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutInt(pointer + 4L * i + 4L, data[i].y);
            MemoryUtil.memPutInt(pointer + 4L * i + 8L, data[i].z);
            MemoryUtil.memPutInt(pointer + 4L * i + 12L, data[i].w);
         }
      })
      .build();
   public static final VertexElementType<Vector4i> UNSIGNED_VECTOR_4_INT = builder(Vector4i.class)
      .name("Unsigned Vector4i")
      .size(16)
      .offset(4)
      .glId(5125)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutInt(pointer + 4L * i + 4L, data[i].y);
            MemoryUtil.memPutInt(pointer + 4L * i + 8L, data[i].z);
            MemoryUtil.memPutInt(pointer + 4L * i + 12L, data[i].w);
         }
      })
      .build();
   public static final VertexElementType<Vector4f> VECTOR_4_FLOAT = builder(Vector4f.class)
      .name("Vector4f")
      .size(16)
      .offset(4)
      .glId(5126)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutFloat(pointer + 4L * i, data[i].x);
            MemoryUtil.memPutFloat(pointer + 4L * i + 4L, data[i].y);
            MemoryUtil.memPutFloat(pointer + 4L * i + 8L, data[i].z);
            MemoryUtil.memPutFloat(pointer + 4L * i + 12L, data[i].w);
         }
      })
      .build();
   public static final VertexElementType<Color> COLOR_FLOAT = builder(Color.class)
      .name("Color float")
      .size(16)
      .offset(4)
      .glId(5126)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutFloat(pointer + 4L * i, data[i].getRed() / 255.0F);
            MemoryUtil.memPutFloat(pointer + 4L * i + 4L, data[i].getGreen() / 255.0F);
            MemoryUtil.memPutFloat(pointer + 4L * i + 8L, data[i].getBlue() / 255.0F);
            MemoryUtil.memPutFloat(pointer + 4L * i + 12L, data[i].getAlpha() / 255.0F);
         }
      })
      .build();
   public static final VertexElementType<Color> COLOR_INT = builder(Color.class)
      .name("Color int")
      .size(16)
      .offset(4)
      .glId(5124)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            MemoryUtil.memPutInt(pointer + 4L * i, data[i].getRed());
            MemoryUtil.memPutInt(pointer + 4L * i + 4L, data[i].getGreen());
            MemoryUtil.memPutInt(pointer + 4L * i + 8L, data[i].getBlue());
            MemoryUtil.memPutInt(pointer + 4L * i + 12L, data[i].getAlpha());
         }
      })
      .build();

   public void verify() {
      for (VertexElementType.ElementTypeVerifier verifier : VertexElementType.ElementTypeVerifier.verifiers) {
         if (!verifier.verifyFunction.apply(this)) {
            CometRenderer.getExceptionManager()
               .manageException(new IllegalVertexElementStructureException(this, verifier.messageFunction.apply(this.size, this.offset)));
         }
      }
   }

   public static <T> VertexElementTypeBuilder<T> builder(Class<T> clazz) {
      return new VertexElementTypeBuilder<T>().clazz(clazz);
   }

   private record ElementTypeVerifier(Function<VertexElementType<?>, Boolean> verifyFunction, BiFunction<Integer, Integer, String> messageFunction) {
      static final List<VertexElementType.ElementTypeVerifier> verifiers = List.of(
         new VertexElementType.ElementTypeVerifier(type -> type.size > 0, (size, offset) -> String.format("size(%s) must be > 0", size)),
         new VertexElementType.ElementTypeVerifier(type -> type.offset > 0, (size, offset) -> String.format("offset(%s) must be > 0", offset)),
         new VertexElementType.ElementTypeVerifier(
            type -> type.size % type.offset == 0, (size, offset) -> String.format("size(%s) must be a multiple of offset(%s)", size, offset)
         ),
         new VertexElementType.ElementTypeVerifier(
            type -> type.offset <= type.size, (size, offset) -> String.format("offset(%s) must be <= size(%s)", offset, size)
         )
      );
   }
}
