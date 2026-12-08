package tech.templar.util.player;

public record FriendOptions(
   float spacing,
   int lifetime,
   int samples,
   float width,
   float shrink,
   float drift,
   float rise,
   float minSpeed,
   float opacity,
   boolean glow,
   boolean throughWalls,
   int head,
   int tail
) {
}
