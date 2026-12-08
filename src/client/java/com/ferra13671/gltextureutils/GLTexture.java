package com.ferra13671.gltextureutils;

import com.ferra13671.gltextureutils.builder.GLTextureInfo;
import com.ferra13671.gltextureutils.controller.GLController;
import java.nio.ByteBuffer;
import java.util.Random;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import tech.templar.util.render.CrmRuntime;

@API(status = Status.MAINTAINED, since = "1.0")
public class GLTexture implements GlTex {
   protected int texId;
   protected final String name;
   protected int width;
   protected int height;
   protected TextureFiltering filtering = null;
   protected TextureWrapping wrapping = null;
   protected ColorMode colorMode;

   protected GLTexture(String name, ColorMode colorMode) {
      this.name = name;
      this.colorMode = colorMode;
      GLTextureSystem.addTexture(this);
   }

   private GLTexture create(GLTextureInfo glTextureInfo) {
      GLController controller = GLTextureSystem.getGlController();
      controller.run(
         () -> {
            this.texId = controller.genTexId();
            controller.bindTexture(this.texId);
            prepareDefaultTextureParameters(controller);
            this.width = glTextureInfo.width();
            this.height = glTextureInfo.height();
            controller.texImage2D(
               3553, 0, this.colorMode.internalFormatId(), this.width, this.height, 0, this.colorMode.externalFormatId(), this.colorMode.dataType(), null
            );
            if (glTextureInfo.pixels() != null) {
               long bufferAddress = MemoryUtil.memAddress(glTextureInfo.pixels());
               prepareDefaultPixelStore(controller);
               controller.texSubImage2D(3553, 0, 0, 0, this.width, this.height, this.colorMode.externalFormatId(), this.colorMode.dataType(), bufferAddress);
               if (glTextureInfo.usingStb()) {
                  STBImage.nstbi_image_free(bufferAddress);
               } else {
                  MemoryUtil.memFree(glTextureInfo.pixels());
               }
            }

            controller.bindTexture(0);
         }
      );
      return this;
   }

   public GLTexture cutTexture(float u1, float v1, float u2, float v2) {
      GLController controller = GLTextureSystem.getGlController();
      GLTexture texture = new GLTexture(this.name.concat(String.format("_sub_%s", new Random().nextInt())), this.colorMode);
      controller.run(
         () -> {
            texture.texId = controller.genTexId();
            texture.width = (int)((u2 - u1) * this.width);
            texture.height = (int)((v2 - v1) * this.height);
            texture.setFiltering(this.filtering);
            texture.setWrapping(this.wrapping);
            controller.texImage2D(
               3553, 0, texture.colorMode.internalFormatId(), texture.width, texture.height, 0, texture.colorMode.externalFormatId(), texture.colorMode.dataType(), null
            );
            RenderSystem.getDevice()
               .createCommandEncoder()
               .copyTextureToTexture(
                  CrmRuntime.resources().texture(this.texId).texture(),
                  CrmRuntime.resources().texture(texture.texId).texture(),
                  0,
                  0,
                  0,
                  (int)(u1 * this.width),
                  (int)(v1 * this.height),
                  texture.width,
                  texture.height
               );
         }
      );
      return texture;
   }

   public GLTexture drawImage(GLTexture texture, int x, int y) {
      GLController controller = GLTextureSystem.getGlController();
      controller.run(
         () -> RenderSystem.getDevice()
            .createCommandEncoder()
            .copyTextureToTexture(
               CrmRuntime.resources().texture(texture.texId).texture(),
               CrmRuntime.resources().texture(this.texId).texture(),
               0,
               x,
               y,
               0,
               0,
               texture.width,
               texture.height
            )
      );
      return this;
   }

   private static void prepareDefaultTextureParameters(GLController controller) {
      controller.texParameter(3553, 33085, 0);
      controller.texParameter(3553, 33082, 0);
      controller.texParameter(3553, 33083, 0);
      controller.texParameter(3553, 34049, 0.0F);
   }

   private static void prepareDefaultPixelStore(GLController controller) {
      controller.pixelStore(3314, 0);
      controller.pixelStore(3316, 0);
      controller.pixelStore(3315, 0);
      controller.pixelStore(3317, 4);
   }

   @Override
   public void delete() {
      GLTextureSystem.getGlController().deleteTexture(this.texId);
      GLTextureSystem.removeTexture(this);
   }

   @Override
   public void bind() {
      GLTextureSystem.getGlController().bindTexture(this.getTexId());
   }

   @Override
   public void unbind() {
      GLTextureSystem.getGlController().bindTexture(0);
   }

   @Override
   public void setFiltering(TextureFiltering filtering) {
      GLController controller = GLTextureSystem.getGlController();
      if (filtering != null) {
         this.bind();
         controller.texParameter(3553, 10240, filtering.id);
         controller.texParameter(3553, 10241, filtering.id);
      } else if (this.filtering != null) {
         this.bind();
         controller.texParameter(3553, 10240, TextureFiltering.DEFAULT.id);
         controller.texParameter(3553, 10241, TextureFiltering.DEFAULT.id);
      }

      this.filtering = filtering;
   }

   @Override
   public void setWrapping(TextureWrapping wrapping) {
      GLController controller = GLTextureSystem.getGlController();
      if (wrapping != null) {
         this.bind();
         controller.texParameter(3553, 10242, wrapping.id);
         controller.texParameter(3553, 10243, wrapping.id);
      } else if (this.wrapping != null) {
         this.bind();
         controller.texParameter(3553, 10242, TextureWrapping.DEFAULT.id);
         controller.texParameter(3553, 10243, TextureWrapping.DEFAULT.id);
      }

      this.wrapping = wrapping;
   }

   public static GLTexture of(String name, ColorMode colorMode, GLTextureInfo glTextureInfo) {
      return new GLTexture(name, colorMode).create(glTextureInfo);
   }

   @Generated
   @Override
   public int getTexId() {
      return this.texId;
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   @Override
   public int getWidth() {
      return this.width;
   }

   @Generated
   @Override
   public int getHeight() {
      return this.height;
   }

   @Generated
   @Override
   public TextureFiltering getFiltering() {
      return this.filtering;
   }

   @Generated
   @Override
   public TextureWrapping getWrapping() {
      return this.wrapping;
   }

   @Generated
   @Override
   public ColorMode getColorMode() {
      return this.colorMode;
   }
}
