package tech.templar.render;

public interface HmiTransformAccess {
   void hmi$setTransform(boolean flag);

   void hmi$setTransform(int value);

   int hmi$getTransform();

   void hmi$setSwingSpeed(int localValue);

   int hmi$getSwingSpeed();

   void hmi$setRenderAsBlock(boolean localFlag);

   int hmi$getRenderAsBlock();
}
