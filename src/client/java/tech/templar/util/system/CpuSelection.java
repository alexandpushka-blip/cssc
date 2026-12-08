package tech.templar.util.system;
import tech.templar.base.setting.Binding;

import java.util.function.Consumer;
import java.util.function.LongSupplier;

public final class CpuSelection {
   public final Backend backend;
   public final long preferred;
   public final Consumer<String> errors;
   public final LongSupplier clock;
   public final ThreadLocal<Binding> bindings = ThreadLocal.withInitial(Binding::new);

   public CpuSelection(Backend backend, long preferred, Consumer<String> errors, LongSupplier clock) {
      this.backend = backend;
      this.preferred = preferred;
      this.errors = errors;
      this.clock = clock;
   }

   public void update(boolean enabled) {
      if (this.preferred != 0L && this.backend != null) {
         Binding binding = this.bindings.get();
         if (!enabled) {
            binding.requested = false;
            if (!binding.pinned) {
               binding.warned = false;
            } else {
               long now = this.clock.getAsLong();
               if (binding.retryAt == 0L || now - binding.retryAt >= 0L) {
                  try {
                     if (this.backend.currentMask() == binding.applied) {
                        long restore = binding.original & this.backend.allowedMask();
                        if (restore == 0L) {
                           throw new IllegalStateException("No originally allowed CPUs remain");
                        }

                        this.backend.setMask(restore);
                     }

                     binding.pinned = false;
                     binding.original = 0L;
                     binding.applied = 0L;
                     binding.retryAt = 0L;
                     binding.warned = false;
                  } catch (RuntimeException | LinkageError failure) {
                     binding.retryAt = now + 1000000000L;
                     this.warn(binding, "Cannot restore CPU affinity; retrying: " + failure);
                  }
               }
            }
         } else if (!binding.requested && !binding.pinned) {
            binding.requested = true;

            try {
               long original = this.backend.currentMask();
               long target = original & this.preferred & this.backend.allowedMask();
               if (target == 0L || target == original) {
                  return;
               }

               this.backend.setMask(target);
               binding.original = original;
               binding.applied = target;
               binding.pinned = true;
               binding.warned = false;
            } catch (RuntimeException | LinkageError failure) {
               this.warn(binding, "Cannot select CPU cores: " + failure);
            }
         } else {
            binding.requested = true;
         }
      }
   }

   public void warn(Binding binding, String message) {
      if (!binding.warned) {
         binding.warned = true;
         this.errors.accept(message);
      }
   }
}
