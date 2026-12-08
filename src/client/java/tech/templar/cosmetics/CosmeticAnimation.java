package tech.templar.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import tech.templar.cosmetics.geo.GeoBone;
import tech.templar.cosmetics.geo.GeoModel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/** Bedrock animation channels used by the bundled assets, including pre/post and Catmull-Rom keys. */
final class CosmeticAnimation {
    private final List<Clip> clips = new ArrayList<>();
    private final Map<String, float[]> rest = new LinkedHashMap<>();
    private final Map<String, GeoBone> bones = new LinkedHashMap<>();
    private Clip active;
    private long started;

    CosmeticAnimation(GeoModel model, JsonObject json) {
        for (GeoBone bone : model.topLevelBones) remember(bone);
        if (json == null || !json.has("animations")) return;
        for (var entry : json.getAsJsonObject("animations").entrySet()) {
            JsonObject value = entry.getValue().getAsJsonObject();
            Map<String, Channels> channels = new LinkedHashMap<>();
            if (value.has("bones")) {
                for (var bone : value.getAsJsonObject("bones").entrySet()) {
                    JsonObject data = bone.getValue().getAsJsonObject();
                    channels.put(bone.getKey(), new Channels(
                        Channel.parse(data.get("rotation")), Channel.parse(data.get("position")), Channel.parse(data.get("scale"))));
                }
            }
            float length = value.has("animation_length") ? value.get("animation_length").getAsFloat() : 0;
            if (length <= 0) for (Channels channel : channels.values()) length = Math.max(length, channel.length());
            boolean loop = value.has("loop") && "true".equals(value.get("loop").getAsString());
            clips.add(new Clip(entry.getKey().toLowerCase(Locale.ROOT), loop, length, channels));
        }
    }

    boolean hasAnimations() { return !this.clips.isEmpty(); }

    Sample sample(Context context) {
        Clip clip = choose(context);
        long now = System.nanoTime();
        if (clip != active) {
            active = clip;
            started = now;
        }
        float seconds = (now - started) / 1_000_000_000F;
        if (clip != null && clip.length > 0) seconds = clip.loop ? seconds % clip.length : Math.min(seconds, clip.length);
        return new Sample(clip, seconds);
    }

    void apply(Sample sample) {
        for (var entry : bones.entrySet()) {
            GeoBone bone = entry.getValue();
            float[] base = rest.get(entry.getKey());
            bone.setRotationX(base[0]); bone.setRotationY(base[1]); bone.setRotationZ(base[2]);
            bone.setPositionX(base[3]); bone.setPositionY(base[4]); bone.setPositionZ(base[5]);
            bone.setScaleX(base[6]); bone.setScaleY(base[7]); bone.setScaleZ(base[8]);
        }
        if (sample.clip == null) return;
        for (var entry : sample.clip.channels.entrySet()) {
            GeoBone bone = bones.get(entry.getKey());
            if (bone == null) continue;
            float[] base = rest.get(entry.getKey());
            Channels channels = entry.getValue();
            if (channels.rotation != null) {
                float[] v = channels.rotation.at(sample.time);
                bone.setRotationX(base[0] - radians(v[0]));
                bone.setRotationY(base[1] - radians(v[1]));
                bone.setRotationZ(base[2] + radians(v[2]));
            }
            if (channels.position != null) {
                float[] v = channels.position.at(sample.time);
                bone.setPositionX(base[3] + v[0]); bone.setPositionY(base[4] + v[1]); bone.setPositionZ(base[5] + v[2]);
            }
            if (channels.scale != null) {
                float[] v = channels.scale.at(sample.time);
                bone.setScaleX(base[6] * v[0]); bone.setScaleY(base[7] * v[1]); bone.setScaleZ(base[8] * v[2]);
            }
        }
    }

    /** Conservative preview envelope across the worn animations, including full wing strokes. */
    List<Sample> previewSamples() {
        List<Sample> samples = new ArrayList<>();
        samples.add(new Sample(null, 0));
        for (Clip clip : clips) {
            if (clip.name.equals("gui") || clip.name.endsWith(".gui")) continue;
            TreeSet<Float> times = new TreeSet<>();
            int steps = clip.length > 0 ? 64 : 1;
            for (int step = 0; step <= steps; step++) {
                times.add(clip.length * step / steps);
            }
            // Short wing strokes and pre/post jumps can fall between uniform samples.
            for (Channels channels : clip.channels.values()) {
                if (channels.rotation != null) channels.rotation.previewTimes(times);
                if (channels.position != null) channels.position.previewTimes(times);
                if (channels.scale != null) channels.scale.previewTimes(times);
            }
            for (float time : times) samples.add(new Sample(clip, time));
        }
        return samples;
    }

    private Clip choose(Context context) {
        if (clips.isEmpty()) return null;
        List<String> states = new ArrayList<>();
        if (context.gui) states.add("gui");
        if (context.swimming) { states.add("swimming"); states.add("swimmings"); }
        if (context.elytra) states.add("elytra");
        if (context.flying) states.add("flying");
        if (context.water) {
            states.add(context.underwater ? "water_deep" : "water_surface");
            states.add("water");
        }
        if (context.sneaking) states.add("sneak");
        if (context.moving) { states.add("walking"); states.add("moving"); states.add("walk"); states.add("run"); }
        states.add("idle"); states.add("main"); states.add("afk");
        for (String state : states) {
            if (context.water) {
                Clip clip = find(state + ".water");
                if (clip != null) return clip;
            }
            if (context.sneaking) {
                Clip clip = find(state + ".sneak");
                if (clip != null) return clip;
            }
            Clip clip = find(state);
            if (clip != null) return clip;
        }
        Clip fallback = null;
        for (Clip clip : clips) {
            if (context.gui || (!clip.name.equals("gui") && !clip.name.endsWith(".gui"))) {
                fallback = clip;
                break;
            }
        }
        if (fallback == null) return null;
        if (context.water) {
            Clip variant = find(fallback.name + ".water");
            if (variant != null) return variant;
        }
        if (context.sneaking) {
            Clip variant = find(fallback.name + ".sneak");
            if (variant != null) return variant;
        }
        return fallback;
    }

    private Clip find(String state) {
        for (Clip clip : clips) if (clip.name.equals(state) || clip.name.endsWith("." + state)) return clip;
        return null;
    }

    private void remember(GeoBone bone) {
        bones.put(bone.name, bone);
        rest.put(bone.name, new float[] { bone.getRotationX(), bone.getRotationY(), bone.getRotationZ(),
            bone.getPositionX(), bone.getPositionY(), bone.getPositionZ(), bone.getScaleX(), bone.getScaleY(), bone.getScaleZ() });
        for (GeoBone child : bone.childBones) remember(child);
    }

    private static float radians(float value) { return (float) Math.toRadians(value); }
    record Context(boolean moving, boolean sneaking, boolean elytra, boolean swimming, boolean water,
                   boolean underwater, boolean flying, boolean gui) { }
    record Sample(Clip clip, float time) { }
    private record Clip(String name, boolean loop, float length, Map<String, Channels> channels) { }
    private record Channels(Channel rotation, Channel position, Channel scale) {
        float length() { return Math.max(rotation == null ? 0 : rotation.length(),
            Math.max(position == null ? 0 : position.length(), scale == null ? 0 : scale.length())); }
    }

    private record Key(float time, float[] pre, float[] post, boolean catmull, String easing) { }

    private static final class Channel {
        private final List<Key> keys;
        private Channel(List<Key> keys) { this.keys = keys; }
        float length() { return keys.getLast().time; }

        void previewTimes(TreeSet<Float> times) {
            for (int index = 0; index < keys.size(); index++) {
                float end = keys.get(index).time;
                times.add(end);
                if (index == 0) continue;
                float start = keys.get(index - 1).time;
                times.add(Math.max(start, Math.nextDown(end)));
                for (int step = 1; step < 8; step++) times.add(start + (end - start) * step / 8);
            }
        }

        static Channel parse(JsonElement element) {
            if (element == null || element.isJsonNull()) return null;
            List<Key> keys = new ArrayList<>();
            if (element.isJsonArray() || element.isJsonPrimitive()) {
                float[] vector = vector(element);
                keys.add(new Key(0, vector, vector, false, ""));
            } else {
                JsonObject object = element.getAsJsonObject();
                if (object.has("vector")) {
                    float[] vector = vector(object.get("vector"));
                    keys.add(new Key(0, vector, vector, false, ""));
                } else for (var entry : object.entrySet()) {
                    float time = Float.parseFloat(entry.getKey());
                    JsonElement value = entry.getValue();
                    float[] pre;
                    float[] post;
                    boolean catmull = false;
                    String easing = "";
                    if (value.isJsonObject()) {
                        JsonObject data = value.getAsJsonObject();
                        JsonElement raw = data.has("post") ? data.get("post") : data.has("vector") ? data.get("vector") : data.get("pre");
                        post = vector(raw);
                        pre = data.has("pre") ? vector(data.get("pre")) : post;
                        catmull = data.has("lerp_mode") && "catmullrom".equals(data.get("lerp_mode").getAsString());
                        easing = data.has("easing") ? data.get("easing").getAsString() : "";
                    } else {
                        pre = post = vector(value);
                    }
                    keys.add(new Key(time, pre, post, catmull, easing));
                }
            }
            keys.sort(Comparator.comparingDouble(Key::time));
            return keys.isEmpty() ? null : new Channel(List.copyOf(keys));
        }

        float[] at(float time) {
            if (time < keys.getFirst().time) return keys.getFirst().pre;
            int index = 0;
            while (index + 1 < keys.size() && keys.get(index + 1).time <= time) index++;
            Key a = keys.get(index);
            if (index + 1 == keys.size()) return a.post;
            Key b = keys.get(index + 1);
            float t = (time - a.time) / (b.time - a.time);
            if ("easeInOutQuad".equals(b.easing)) t = t < 0.5F ? 2 * t * t : 1 - (float) Math.pow(-2 * t + 2, 2) / 2;
            float[] result = new float[3];
            for (int axis = 0; axis < 3; axis++) {
                if (a.catmull || b.catmull) {
                    float p0 = keys.get(Math.max(0, index - 1)).post[axis];
                    float p1 = a.post[axis];
                    float p2 = b.pre[axis];
                    float p3 = keys.get(Math.min(keys.size() - 1, index + 2)).pre[axis];
                    result[axis] = 0.5F * ((2 * p1) + (-p0 + p2) * t
                        + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t * t * t);
                } else result[axis] = a.post[axis] + t * (b.pre[axis] - a.post[axis]);
            }
            return result;
        }

        private static float[] vector(JsonElement element) {
            if (element == null) throw new IllegalArgumentException("Animation key has no vector");
            if (element.isJsonPrimitive()) {
                float value = element.getAsFloat();
                return new float[] { value, value, value };
            }
            JsonArray array = element.getAsJsonArray();
            return new float[] { array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat() };
        }
    }
}
