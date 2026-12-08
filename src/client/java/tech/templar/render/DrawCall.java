package tech.templar.render;
import tech.templar.render.core.Mesh;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;

public abstract class DrawCall implements Drawable {
   public Runnable preDrawRunnable = () -> {};
   public final MeshBuilder meshBuilder;
   public com.ferra13671.cometrenderer.vertex.mesh.Mesh mesh;
   public boolean built = false;
   public boolean closed = false;

   public DrawCall(MeshBuilder meshBuilder) {
      this.meshBuilder = meshBuilder;
   }

   @Override
   public Drawable tryDraw() {
      this.assertBuilt();
      this.assertNotClosed();

      try {
         if (this.mesh != null) {
            CometRenderer.getShaderColor().push();

            try {
               this.preDrawRunnable.run();
               this.draw();
            } finally {
               CometRenderer.getShaderColor().pop();
            }
         }

         return this;
      } catch (RuntimeException | Error failure) {
         this.closeAfterFailure(failure);
         throw failure;
      }
   }

   public abstract void draw();

   @Override
   public boolean isBuilt() {
      return this.built;
   }

   @Override
   public Drawable build() {
      this.assertNotBuilt();
      this.assertNotClosed();

      try {
         this.mesh = this.meshBuilder.buildNullable();
         this.built = true;
         return this;
      } catch (RuntimeException | Error failure) {
         this.closeAfterFailure(failure);
         throw failure;
      }
   }

   public void closeAfterFailure(Throwable failure) {
      try {
         this.close();
      } catch (RuntimeException | Error cleanupFailure) {
         failure.addSuppressed(cleanupFailure);
      }
   }

   public void assertBuilt() {
      if (!this.built) {
         throw new IllegalStateException("Drawer not built");
      }
   }

   public void assertNotBuilt() {
      if (this.built) {
         throw new IllegalStateException("Drawer already built");
      }
   }

   public void assertNotClosed() {
      if (this.closed) {
         throw new IllegalStateException("Drawer already closed");
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         if (!this.built) {
            this.meshBuilder.discard();
            this.built = true;
         }

         if (this.mesh != null) {
            this.mesh.close();
         }

         this.closed = true;
      }
   }
}
