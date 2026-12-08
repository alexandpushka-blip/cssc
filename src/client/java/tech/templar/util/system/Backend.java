package tech.templar.util.system;

public interface Backend {
   long currentMask();

   long allowedMask();

   void setMask(long time);
}
