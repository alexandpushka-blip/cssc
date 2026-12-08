import tech.templar.util.player.WindowsMediaSessionReader;
import tech.templar.util.player.WindowsMediaSessionReader.Snapshot;

public final class MusicBarVerification {
   public static void main(String[] args) throws Exception {
      WindowsMediaSessionReader reader = WindowsMediaSessionReader.INSTANCE;
      String stalledTimeline = state("fixture-track", true, 0.0, 180.0);

      reader.readState(stalledTimeline);
      Thread.sleep(125L);
      reader.readState(stalledTimeline);
      double extrapolated = reader.snapshot().positionSeconds();
      require(extrapolated >= 0.1, "Playback time did not advance while the Windows timeline stayed at zero");

      reader.readState(state("fixture-track", true, 45.0, 180.0));
      require(Math.abs(reader.snapshot().positionSeconds() - 45.0) < 0.1,
         "A real playback-position update or seek was not applied");

      reader.readState(state("fixture-track", false, 45.0, 180.0));
      double pausedPosition = reader.snapshot().positionSeconds();
      Thread.sleep(100L);
      reader.readState(state("fixture-track", false, 45.0, 180.0));
      require(Math.abs(reader.snapshot().positionSeconds() - pausedPosition) < 0.02,
         "A paused track continued to advance");

      reader.readState(state("next-track", true, 0.0, 30.0));
      require(reader.snapshot().positionSeconds() < 0.1, "A new track inherited the previous track's position");

      Thread.sleep(120L);
      reader.readState(state("finishing-track", true, 9.95, 10.0));
      Thread.sleep(120L);
      reader.readState(state("finishing-track", true, 9.95, 10.0));
      require(reader.snapshot().positionSeconds() == 10.0, "Playback time was not clamped at the end of the track");

      reader.readState(state("stopped-track", true, 22.0, 90.0));
      var stoppedTrackField = WindowsMediaSessionReader.class.getDeclaredField("preserveStoppedTrack");
      stoppedTrackField.setAccessible(true);
      stoppedTrackField.setBoolean(reader, true);
      reader.readState("{\"active\":false}");
      require(reader.snapshot().active() && !reader.snapshot().playing()
            && reader.snapshot().title().equals("Track") && reader.trackStoppedByUser(),
         "The stopped track disappeared when Windows ended the media session");
      stoppedTrackField.setBoolean(reader, false);
      reader.readState("{\"active\":false}");
      require(!reader.snapshot().active(), "An ordinary inactive media session stayed visible");

      System.out.println("PASS: music progress advances through stale zero positions, seeks, pauses, track changes and duration clamping");
   }

   private static String state(String trackKey, boolean playing, double position, double duration) {
      return "{\"active\":true,\"playing\":" + playing
         + ",\"source\":\"Fixture\",\"title\":\"Track\",\"artist\":\"Artist\",\"trackKey\":\"" + trackKey
         + "\",\"position\":" + position + ",\"duration\":" + duration + ",\"artChanged\":false}";
   }

   private static void require(boolean condition, String message) {
      if (!condition) {
         throw new AssertionError(message);
      }
   }
}
