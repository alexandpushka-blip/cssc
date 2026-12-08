package tech.templar.render;
import tech.templar.features.command.Command;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class HudDraws {
   public final GpuDevice device;
   public final List<Command> commands = new ArrayList<>();
   public int count;
   public boolean collecting;
   public long generation;
   public GpuTextureView target;

   public HudDraws(GpuDevice device) {
      this.device = Objects.requireNonNull(device);
   }

   public boolean collecting() {
      return this.collecting;
   }

   public long generation() {
      return this.generation;
   }

   public void begin() {
      if (this.collecting) {
         throw new IllegalStateException("Nested HUD draw sequence");
      }

      this.collecting = true;
      this.generation++;
   }

   public Command prepare(GpuTextureView output, boolean deferred) {
      if (!deferred || this.count > 0 && this.target != output) {
         this.flush();
      }

      this.target = output;
      if (this.count == this.commands.size()) {
         this.commands.add(new Command());
      }

      return this.commands.get(this.count);
   }

   public void submit(Command draw, boolean deferred) {
      UiProfiler.draw();
      if (deferred) {
         this.count++;
      } else {
         try {
            RenderPass pass = this.device.createCommandEncoder().createRenderPass(() -> "CRM", this.target, Optional.empty());

            try {
               draw.render(pass);
            } catch (Throwable throwable) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable localThrowable) {
                     throwable.addSuppressed(localThrowable);
                  }
               }

               throw throwable;
            }

            if (pass != null) {
               pass.close();
            }
         } finally {
            draw.clear();
         }
      }
   }

   public void finish() {
      try {
         this.flush();
      } finally {
         this.collecting = false;
      }
   }

   public void flush() {
      if (this.count != 0) {
         try {
            RenderPass pass = this.device.createCommandEncoder().createRenderPass(() -> "Templar HUD", this.target, Optional.empty());

            try {
               for (int i = 0; i < this.count; i++) {
                  this.commands.get(i).render(pass);
               }
            } catch (Throwable throwable) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable localThrowable) {
                     throwable.addSuppressed(localThrowable);
                  }
               }

               throw throwable;
            }

            if (pass != null) {
               pass.close();
            }
         } finally {
            for (int i = 0; i < this.count; i++) {
               this.commands.get(i).clear();
            }

            this.count = 0;
            this.target = null;
            if (this.commands.size() > 256) {
               this.commands.subList(256, this.commands.size()).clear();
            }
         }
      }
   }
}
