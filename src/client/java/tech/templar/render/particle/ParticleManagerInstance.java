package tech.templar.render.particle;
import tech.templar.util.render.Ticker;
import tech.templar.util.script.LuaSafe;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.LuaValue;

public class ParticleManagerInstance {
   @LuaSafe
   public void addParticle(
      ArrayList<Ticker> particles,
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha,
      LuaValue func
   ) {
      particleRenderType = particleRenderType.intern();
      lifecycleType = lifecycleType.intern();
      space = space.intern();
      Consumer<Ticker> ticker = null;
      if (func.isfunction()) {
         ticker = new LuaParticleCallback((LuaFunction)func);
      }

      particles.add(
         new Ticker(
            gravity,
            x,
            y,
            z,
            dx,
            dy,
            dz,
            rx,
            ry,
            rz,
            drx,
            dry,
            drz,
            maxScale,
            texture,
            space,
            hand,
            lifecycleType,
            particleRenderType,
            particleLifetime,
            alpha,
            ticker
         )
      );
   }

   @LuaSafe
   public void addParticle(
      ArrayList<Ticker> particles,
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha
   ) {
      particleRenderType = particleRenderType.intern();
      lifecycleType = lifecycleType.intern();
      space = space.intern();
      particles.add(
         new Ticker(
            gravity, x, y, z, dx, dy, dz, rx, ry, rz, drx, dry, drz, maxScale, texture, space, hand, lifecycleType, particleRenderType, particleLifetime, alpha
         )
      );
   }

   @LuaSafe
   public void addParticle(
      ArrayList<Ticker> particles,
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      List<Identifier> keyframes,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha,
      LuaValue func
   ) {
      particleRenderType = particleRenderType.intern();
      lifecycleType = lifecycleType.intern();
      space = space.intern();
      Consumer<Ticker> ticker = null;
      if (func.isfunction()) {
         ticker = new LuaParticleCallback((LuaFunction)func);
      }

      if (particles.stream().noneMatch(particle -> particle.lifecycleType == "KEYFRAME" && particle.hand == hand)) {
         particles.add(
            new Ticker(
               gravity,
               x,
               y,
               z,
               dx,
               dy,
               dz,
               rx,
               ry,
               rz,
               drx,
               dry,
               drz,
               maxScale,
               texture,
               keyframes,
               space,
               hand,
               lifecycleType,
               particleRenderType,
               particleLifetime,
               alpha,
               ticker
            )
         );
      }
   }

   @LuaSafe
   public void addParticle(
      ArrayList<Ticker> particles,
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha,
      LuaValue func,
      PoseStack p_matrices
   ) {
      particleRenderType = particleRenderType.intern();
      lifecycleType = lifecycleType.intern();
      space = space.intern();
      Consumer<Ticker> ticker = null;
      if (func.isfunction()) {
         ticker = new LuaParticleCallback((LuaFunction)func);
      }

      particles.add(
         new Ticker(
            gravity,
            x,
            y,
            z,
            dx,
            dy,
            dz,
            rx,
            ry,
            rz,
            drx,
            dry,
            drz,
            maxScale,
            texture,
            space,
            hand,
            lifecycleType,
            particleRenderType,
            particleLifetime,
            alpha,
            ticker,
            p_matrices
         )
      );
   }
}
