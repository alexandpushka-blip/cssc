package tech.templar.render;

public interface Camera {
   void hmi$applyRotation();

   void hmi$setRotationValues(float value, float localValue, float value2);

   void hmi$setPosValues(float value3, float value4, float value5);
}
