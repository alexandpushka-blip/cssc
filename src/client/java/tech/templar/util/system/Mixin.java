package tech.templar.util.system;

public interface Mixin {
   float hmi$getMainHandSwingProgress(float value);

   float hmi$getOffHandSwingProgress(float localValue);

   boolean hmi$getMHandEvent();

   boolean hmi$getOHandEvent();

   boolean hmi$getMInteract();

   boolean hmi$getOInteract();

   boolean hmi$getBlockBreak();

   void hmi$resetOffHandSwing(boolean flag);

   void hmi$resetMainHandSwing(boolean localFlag);

   void hmi$prepareAttackSwing();

   int hmi$getSwingCount();
}
