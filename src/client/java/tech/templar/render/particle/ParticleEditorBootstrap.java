package tech.templar.render.particle;
import java.util.List;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.RenderOverlayEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.render.BlurAware;
import tech.templar.ui.Screen;
import tech.templar.util.world.Style;
import tech.templar.world.Path;

public final class ParticleEditorBootstrap implements Listener, BlurAware {
   public static final ParticleEditorBootstrap INSTANCE = new ParticleEditorBootstrap();
   public Screen screen;

   public ParticleEditorBootstrap() {
      EventBus.register(this);
   }

   public static void bootstrap() {
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof TickEvent) {
         if (Particle.pollWatcher()) {
            this.refreshModules();
         }
      } else {
         if (event instanceof RenderOverlayEvent && this.screen != null && mc.gui.screen() == this.screen) {
            this.screen.renderScreen();
         }
      }
   }

   public void openScreen() {
      if (!(mc.gui.screen() instanceof Screen)) {
         this.screen = new Screen(this);
         mc.gui.setScreen(this.screen);
      }
   }

   public void screenClosed() {
      this.screen = null;
   }

   public int importFiles(List<java.nio.file.Path> paths) {
      int imported = Particle.importCustomFiles(paths);
      Particle.uploadPendingStyles();
      this.refreshModules();
      return imported;
   }

   public void deleteStyle(Style style) {
      Particle.deleteCustomStyle(style);
      this.refreshModules();
   }

   public void refreshModules() {
   }
}
