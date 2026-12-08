import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.joml.Matrix4f;

/** Compile the exact game GLSL on a real GL 3.3 device and render all near/far snow passes. */
public final class WinterGpuVerification {
   private static final Path ROOT = Path.of("src/client/resources/assets/templar/shaders/core");
   private static ZipFile minecraft;
   private static final List<Integer> programs = new ArrayList<>();
   private static int assertions;

   public static void main(String[] args) throws Exception {
      Path jar;
      try (var paths = Files.walk(Path.of(".gradle/loom-cache/minecraftMaven"))) {
         jar = paths.filter(p -> p.toString().endsWith(".jar") && !p.toString().contains("sources")).findFirst().orElseThrow();
      }
      minecraft = new ZipFile(jar.toFile());
      if (!glfwInit()) throw new AssertionError("GLFW initialization");
      glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
      glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
      glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
      glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
      Class<?> commandLine = null;
      if (System.getProperty("os.name").startsWith("Windows")) {
         commandLine = Class.forName("net.caffeinemc.mods.sodium.client.platform.windows.WindowsCommandLine");
         commandLine.getMethod("setCommandLine", String.class).invoke(null, "net.caffeinemc.sodium / net.minecraft.client.main.Main /");
      }
      long window;
      try { window = glfwCreateWindow(768, 576, "Winter GPU verification", 0, 0); }
      finally { if (commandLine != null) commandLine.getMethod("resetCommandLine").invoke(null); }
      if (window == 0) throw new AssertionError("GL 3.3 context");
      glfwMakeContextCurrent(window);
      GL.createCapabilities();
      try {
         System.out.println("GPU: " + glGetString(GL_RENDERER));
         int snowfall = program("snowfall"), snow = program("snow_cover");
         int vao = glGenVertexArrays(); glBindVertexArray(vao);
         float[] transforms = new float[40];
         identity(transforms, 0); transforms[16] = transforms[17] = transforms[18] = transforms[19] = 1;
         identity(transforms, 24);
         uniform(snowfall, "DynamicTransforms", 0, transforms);
         Matrix4f projection = new Matrix4f().perspective((float)Math.toRadians(70), 1.0f, .05f, 1024f);
         float[] projectionData = new float[16]; projection.get(projectionData);
         uniform(snowfall, "Projection", 1, projectionData);
         uniform(snowfall, "Fog", 2, new float[]{.48f,.56f,.66f,1f, 150f,200f,180f,210f,200f,200f,0,0});
         int roofs = glGenTextures();
         glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, roofs);
         int[] roofData = new int[256*256]; java.util.Arrays.fill(roofData, 0xFFFF0000);
         glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, 256, 256, 0, GL_RGBA, GL_UNSIGNED_BYTE, roofData);
         glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
         glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
         glUseProgram(snowfall);
         glUniform1i(glGetUniformLocation(snowfall, "HeightSampler"), 0);
         int fieldBuffer = glGenBuffers();
         int block = glGetUniformBlockIndex(snowfall, "Snowfall"); glUniformBlockBinding(snowfall, block, 3);
         glBindBufferBase(GL_UNIFORM_BUFFER, 3, fieldBuffer);
         glViewport(0,0,256,256);
         glDisable(GL_CULL_FACE); glDisable(GL_DEPTH_TEST);
         for (int mode = 0; mode < 4; mode++) {
            int cell = 8 << mode;
            float[] parameters = new float[]{-4,-4,-8,cell, -4*cell,-4*cell,-8*cell,0, 8,8,8,mode,
               12.3f,mode == 0 ? 128 : 1024,0,0, -128,-128,-64,256, 0,0,0,0};
            glBindBuffer(GL_UNIFORM_BUFFER, fieldBuffer); glBufferData(GL_UNIFORM_BUFFER, parameters, GL_DYNAMIC_DRAW);
            glClearColor(0,0,0,0); glClear(GL_COLOR_BUFFER_BIT);
            glDrawArraysInstanced(GL_TRIANGLES,0,mode == 0 ? 144 : 6, 8*8*8*2);
            require(glGetError() == GL_NO_ERROR,"Snowfall GL errors mode " + mode);
            var pixels = BufferUtils.createByteBuffer(256*256*4); glReadPixels(0,0,256,256,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            int lit = 0;
            for (int i=0;i<256*256;i++) if ((pixels.get(i*4)&255)>10) lit++;
            require(lit > 0, "Snow pass is visible, mode " + mode);
            System.out.println((mode == 0 ? "3D crystals" : "Snowfall LOD " + mode) + ": " + lit + " lit pixels");
         }
         // Opaque snow must cover the ground and keep its thickness in a perspective view.
         glUseProgram(snow);
         uniform(snow, "DynamicTransforms",0,transforms);
         uniform(snow, "Projection",1,projectionData);
         uniform(snow, "Fog",2,new float[]{.48f,.56f,.66f,1f,150f,200f,180f,210f,200f,200f,0,0});
         int light = glGenTextures(); glBindTexture(GL_TEXTURE_2D,light);
         glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,1,1,0,GL_RGBA,GL_UNSIGNED_BYTE,new int[]{-1});
         glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST); glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
         glUniform1i(glGetUniformLocation(snow,"Sampler2"),0);
         var vertices = BufferUtils.createByteBuffer(6*28);
         for (float[] p : new float[][]{{-1,-.5f,-2},{1,-.5f,-2},{1,-.5f,-4},{-1,-.5f,-2},{1,-.5f,-4},{-1,-.5f,-4}}) {
            vertices.putFloat(p[0]).putFloat(p[1]).putFloat(p[2]).putFloat(p[0]).putFloat(p[2]);
            vertices.put((byte)128).put((byte)255).put((byte)128).put((byte)255).putShort((short)240).putShort((short)240);
         }
         vertices.flip(); int vbo=glGenBuffers(); glBindBuffer(GL_ARRAY_BUFFER,vbo); glBufferData(GL_ARRAY_BUFFER,vertices,GL_STATIC_DRAW);
         attribute(snow,"Position",3,GL_FLOAT,false,0);
         attribute(snow,"UV0",2,GL_FLOAT,false,12);
         attribute(snow,"Color",4,GL_UNSIGNED_BYTE,true,20);
         int uv=glGetAttribLocation(snow,"UV2"); glEnableVertexAttribArray(uv); glVertexAttribIPointer(uv,2,GL_SHORT,28,24);
         glClear(GL_COLOR_BUFFER_BIT); glDrawArrays(GL_TRIANGLES,0,6);
         require(glGetError()==GL_NO_ERROR,"Snow cover GL errors");
         var pixels=BufferUtils.createByteBuffer(256*256*4); glReadPixels(0,0,256,256,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
         int covered=0; for(int i=0;i<256*256;i++) if((pixels.get(i*4)&255)>100) covered++;
         require(covered>100,"Lit opaque cover is visible");
         System.out.println("Snow cover: " + covered + " lit opaque pixels");
         roundedPreview(snow, vbo);
         System.out.println("Winter GPU: " + assertions + " checks passed, GL error 0.");
      } finally {
         for (int p : programs) glDeleteProgram(p);
         minecraft.close(); glfwDestroyWindow(window); glfwTerminate();
      }
   }

   private static void roundedPreview(int snow, int vbo) throws Exception {
      var data = BufferUtils.createByteBuffer(4*1024*1024);
      tech.templar.render.ambience.SnowDriftMesh.LitVertex emit = (x,y,z,nx,ny,nz) -> {
         data.putFloat((float)x).putFloat((float)y).putFloat((float)z).putFloat((float)x).putFloat((float)z);
         data.put((byte)Math.round((nx*.5+.5)*255)).put((byte)Math.round((ny*.5+.5)*255))
            .put((byte)Math.round((nz*.5+.5)*255)).put((byte)255).putShort((short)240).putShort((short)240);
      };
      var unit = new tech.templar.render.ambience.SnowGeometry.Rect(0,0,1,1);
      for(int z=0;z<5;z++)for(int x=0;x<5;x++) {
         final int wx=x,wz=z;
         int hidden=(z>0?1:0)|(x<4?2:0)|(z<4?4:0)|(x>0?8:0);
         tech.templar.render.ambience.SnowDriftMesh.emitRounded(unit.polygon(),unit,0,x,z,0,1,true,hidden,
            (px,py,pz,nx,ny,nz)->emit.put(wx+px,py,wz+pz,nx,ny,nz));
      }
      // These are the same isolated caps and shoulders used on actual slabs/stairs.
      for(int step=0;step<3;step++) {
         final int s=step;
         var rect=new tech.templar.render.ambience.SnowGeometry.Rect(0,0,1,.5);
         tech.templar.render.ambience.SnowDriftMesh.emitRounded(rect.polygon(),rect,.35+step*.22,1,1+step,0,1,true,0,
            (px,py,pz,nx,ny,nz)->emit.put(1+px,py,1+s*.5+pz,nx,ny,nz));
      }
      data.flip(); glBindBuffer(GL_ARRAY_BUFFER,vbo); glBufferData(GL_ARRAY_BUFFER,data,GL_STATIC_DRAW);
      float[] transforms=new float[40];
      new Matrix4f().lookAt(5.3f,2.5f,6.2f,1.8f,.1f,1.8f,0,1,0).get(transforms);
      transforms[16]=transforms[17]=transforms[18]=transforms[19]=1;identity(transforms,24);
      uniform(snow,"DynamicTransforms",0,transforms);
      float[] projection=new float[16];new Matrix4f().perspective((float)Math.toRadians(44),768f/576f,.05f,100f).get(projection);
      uniform(snow,"Projection",1,projection);
      glViewport(0,0,768,576);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LESS);
      glClearColor(.19f,.24f,.32f,1);glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
      glDrawArrays(GL_TRIANGLES,0,data.remaining()/28);
      require(glGetError()==GL_NO_ERROR,"Rounded snow actual mesh GL errors");
      var pixels=BufferUtils.createByteBuffer(768*576*4);glReadPixels(0,0,768,576,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
      BufferedImage image=new BufferedImage(768,576,BufferedImage.TYPE_INT_ARGB);
      for(int y=0;y<576;y++)for(int x=0;x<768;x++) {
         int p=(y*768+x)*4;
         image.setRGB(x,575-y,0xFF000000|(pixels.get(p)&255)<<16|(pixels.get(p+1)&255)<<8|(pixels.get(p+2)&255));
      }
      Path output=Path.of("build/visual-verification/winter-rounded-gpu.png");
      Files.createDirectories(output.getParent());ImageIO.write(image,"png",output.toFile());
      System.out.println("Actual snow mesh GPU preview: "+output);
   }

   private static void attribute(int program,String name,int size,int type,boolean normalized,int offset) {
      int location=glGetAttribLocation(program,name); glEnableVertexAttribArray(location);
      glVertexAttribPointer(location,size,type,normalized,28,offset);
   }
   private static void identity(float[] data,int offset) { for(int i=0;i<4;i++) data[offset+i*5]=1; }
   private static void uniform(int program,String name,int binding,float[] data) {
      int block=glGetUniformBlockIndex(program,name);
      require(block!=GL_INVALID_INDEX,"Uniform exists: "+name);
      int buffer=glGenBuffers(); glBindBuffer(GL_UNIFORM_BUFFER,buffer); glBufferData(GL_UNIFORM_BUFFER,data,GL_STATIC_DRAW);
      glUniformBlockBinding(program,block,binding); glBindBufferBase(GL_UNIFORM_BUFFER,binding,buffer);
   }
   private static int program(String name) throws Exception {
      int program=glCreateProgram();
      for(int type:new int[]{GL_VERTEX_SHADER,GL_FRAGMENT_SHADER}) {
         int shader=glCreateShader(type);
         String source=Files.readString(ROOT.resolve(name+(type==GL_VERTEX_SHADER?".vsh":".fsh")));
         var matcher=Pattern.compile("#moj_import <minecraft:([^>]+)>").matcher(source);
         StringBuilder result=new StringBuilder();
         while(matcher.find()) {
            String include=new String(minecraft.getInputStream(minecraft.getEntry("assets/minecraft/shaders/include/"+matcher.group(1))).readAllBytes());
            matcher.appendReplacement(result,java.util.regex.Matcher.quoteReplacement(include.replaceAll("(?m)^#version[^\\n]*","")));
         }
         matcher.appendTail(result); glShaderSource(shader,result.toString()); glCompileShader(shader);
         if(glGetShaderi(shader,GL_COMPILE_STATUS)==GL_FALSE) throw new AssertionError(name+": "+glGetShaderInfoLog(shader));
         glAttachShader(program,shader); glDeleteShader(shader);
      }
      glLinkProgram(program);
      if(glGetProgrami(program,GL_LINK_STATUS)==GL_FALSE) throw new AssertionError(name+": "+glGetProgramInfoLog(program));
      programs.add(program); return program;
   }
   private static void require(boolean pass,String message) { assertions++; if(!pass)throw new AssertionError(message); }
}
