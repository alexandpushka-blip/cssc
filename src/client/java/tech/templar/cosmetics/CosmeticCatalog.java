package tech.templar.cosmetics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import tech.templar.cosmetics.model.CosmeticModel;
import tech.templar.cosmetics.model.ModelPosition;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.time.LocalDate;
import java.util.Map;
import java.util.Properties;

/** Bundled local cosmetics. Indices are stable resource IDs, independent of UI filters. */
public final class CosmeticCatalog {
    private static final System.Logger LOGGER = System.getLogger("Templar/Cosmetics");
    private static final Map<Integer, JsonObject> JSON = new HashMap<>();
    private static final Map<Integer, CosmeticModel> MODELS = new HashMap<>();
    private static final Map<Integer, PreviewSize> PREVIEW_SIZES = new HashMap<>();
    private static final List<Entry> ENTRIES = loadEntries();
    private static final LinkedHashMap<String, Integer> EQUIPPED = new LinkedHashMap<>();
    private static final long ANIMATION_EPOCH = System.nanoTime();
    private static Path selectionFile;

    private CosmeticCatalog() { }

    public static synchronized void init() {
        if (selectionFile == null) init(FabricLoader.getInstance().getConfigDir().resolve("templar/cosmetics.properties"));
    }

    /** Explicit storage location for migration, tools and persistence verification. */
    public static synchronized void init(Path file) {
        selectionFile = file.toAbsolutePath();
        EQUIPPED.clear();
        if (!Files.isRegularFile(selectionFile)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(selectionFile)) {
            properties.load(input);
            for (String type : properties.stringPropertyNames()) {
                try {
                    int index = Integer.parseInt(properties.getProperty(type));
                    if (index >= 0 && index < size() && (type.equals(entry(index).slot()) || type.equals(type(index)))) {
                        EQUIPPED.put(entry(index).slot(), index);
                    }
                } catch (NumberFormatException ignored) {
                    // An invalid slot does not discard the rest of the outfit.
                }
            }
        } catch (IOException | IllegalArgumentException error) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot load cosmetics selection " + selectionFile, error);
        }
    }

    public static List<Entry> entries() { return ENTRIES; }
    public static int size() { return ENTRIES.size(); }
    public static String name(int index) { return entry(index).name(); }
    public static String type(int index) { return entry(index).type(); }
    public static String typeTitle(int index) {
        return typeTitle(type(index));
    }

    public static String typeTitle(String type) {
        return switch (type) {
            case "cape" -> "Плащи";
            case "wings" -> "Крылья";
            case "bodywear" -> "Рюкзаки";
            case "bag" -> "Сумки";
            case "pet" -> "Питомцы";
            case "animal" -> "Животные";
            case "hat" -> "Шапки";
            case "cap" -> "Кепки";
            case "mask" -> "Маски";
            case "glasses" -> "Очки";
            case "belt" -> "Пояса";
            case "clothes" -> "Одежда";
            case "footwear" -> "Обувь";
            case "jewelry" -> "Украшения";
            case "sword" -> "Мечи";
            case "mace" -> "Булавы";
            case "bow" -> "Луки";
            default -> type;
        };
    }

    public static List<String> types() {
        return ENTRIES.stream().map(Entry::type).distinct().toList();
    }

    public static Identifier preview(int index) {
        return asset("textures/cosmetics/item_" + entry(index).resourceIndex() + ".png");
    }

    public static float previewAspectRatio(int index) {
        PreviewSize size = PREVIEW_SIZES.get(entry(index).resourceIndex());
        return size == null ? 58.0F / 42.0F : size.width() / (float)size.height();
    }

    public static boolean previewNeedsSmoothFiltering(int index) {
        PreviewSize size = PREVIEW_SIZES.get(entry(index).resourceIndex());
        return size != null && (size.width() > 96 || size.height() > 96);
    }

    public static synchronized boolean isSelected(int index) {
        entry(index);
        init();
        return EQUIPPED.containsValue(index);
    }

    public static synchronized List<Integer> selectedIndices() {
        init();
        return List.copyOf(EQUIPPED.values());
    }

    public static synchronized void toggle(int index) {
        Entry entry = entry(index);
        init();
        if (Integer.valueOf(index).equals(EQUIPPED.get(entry.slot()))) EQUIPPED.remove(entry.slot());
        else EQUIPPED.put(entry.slot(), index);
        saveSelection();
    }

    public static synchronized void equip(int index) {
        Entry entry = entry(index);
        init();
        EQUIPPED.put(entry.slot(), index);
        saveSelection();
    }

    public static synchronized void unequip(String type) {
        init();
        String slot = ENTRIES.stream().filter(entry -> entry.type().equals(type)).map(Entry::slot).findFirst().orElse(type);
        if (EQUIPPED.remove(slot) != null) saveSelection();
    }

    public static synchronized void clear() {
        replaceSelection(List.of());
    }

    public static synchronized void replaceSelection(List<Integer> indices) {
        init();
        EQUIPPED.clear();
        for (Integer index : indices) {
            if (index != null && index >= 0 && index < size()) EQUIPPED.put(entry(index).slot(), index);
        }
        saveSelection();
    }

    /** Full texture path, including textures/ and .png; may change with an animated cape frame. */
    public static synchronized Identifier selectedCapeTexture() {
        init();
        Integer index = EQUIPPED.get("cape");
        return index == null ? null : texture(index);
    }

    public static Identifier texture(int index) {
        JsonObject json = JSON.get(entry(index).resourceIndex());
        int count = integer(json, "frames", 1);
        String path = "textures/cosmetics/model_" + index;
        if (count > 1) {
            long ticks = (System.nanoTime() - ANIMATION_EPOCH) / 50_000_000L;
            path += "_frame_" + (ticks / Math.max(1, integer(json, "frameTime", 1)) % count);
        }
        return asset(path + ".png");
    }

    public static synchronized CosmeticModel modelFor(int index) {
        Entry entry = entry(index);
        if ("cape".equals(entry.type())) return null;
        return MODELS.computeIfAbsent(index, key -> {
            JsonObject json = JSON.get(key);
            CosmeticModel model = new CosmeticModel(entry.name(), key, integer(json, "category", 1));
            model.setRawModelJson(json.getAsJsonObject("model").toString());
            model.setTextureId(asset("textures/cosmetics/model_" + key + ".png"));
            model.setPosition(ModelPosition.getById(integer(json, "pos", 1)));
            model.setScale(number(json, "scale", 1));
            model.setX(number(json, "x", 0));
            model.setY(key >= 58 && key <= 62 ? 0.056F : number(json, "y", 0));
            model.setZ(number(json, "z", 0));
            model.setYaw(number(json, "yaw", 0));
            model.setPitch(number(json, "pitch", 0));
            model.setRoll(number(json, "roll", 0));
            model.setHeight(number(json, "height", 0));
            model.setPreviewScale(number(json, "previewScale", 1));
            model.setPreviewY(number(json, "previewY", 0));
            if (json.has("animation")) model.setAnimationJson(json.getAsJsonObject("animation"));
            return model;
        });
    }

    private static List<Entry> loadEntries() {
        List<Entry> entries = new ArrayList<>(64);
        String catalogPath = "/assets/templar/cosmetics/catalog.json";
        try (InputStream catalog = CosmeticCatalog.class.getResourceAsStream(catalogPath)) {
            if (catalog == null) throw new IOException("Missing cosmetic registry: " + catalogPath);
            var metadata = JsonParser.parseReader(new InputStreamReader(catalog, StandardCharsets.UTF_8)).getAsJsonArray();
            for (var element : metadata) {
                JsonObject entry = element.getAsJsonObject();
                int index = entry.get("resourceIndex").getAsInt();
                if (index != entries.size()) throw new IOException("Cosmetic IDs must remain contiguous and stable: " + index);
                String path = "/assets/templar/cosmetics/models/cosmetic_" + index + ".json";
                try (InputStream input = CosmeticCatalog.class.getResourceAsStream(path)) {
                    if (input == null) throw new IOException("Missing bundled cosmetic: " + path);
                    JsonObject json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (index == 22) prepareAngelWings(json);
                    JSON.put(index, json);
                    loadPreviewSize(index);
                    entries.add(new Entry(index, entry.get("name").getAsString(), entry.get("type").getAsString(),
                        entry.get("slot").getAsString(), LocalDate.parse(entry.get("addedDate").getAsString()),
                        entry.get("popularity").getAsInt()));
                } catch (IOException | RuntimeException error) {
                    throw new IllegalStateException("Cannot load cosmetic " + index, error);
                }
            }
        } catch (IOException | RuntimeException error) {
            throw new IllegalStateException("Cannot load cosmetic registry", error);
        }
        return List.copyOf(entries);
    }

    private static void loadPreviewSize(int index) {
        String path = "/assets/templar/textures/cosmetics/item_" + index + ".png";
        try (InputStream input = CosmeticCatalog.class.getResourceAsStream(path)) {
            if (input == null) return;
            BufferedImage image = ImageIO.read(input);
            if (image != null && image.getWidth() > 0 && image.getHeight() > 0) {
                PREVIEW_SIZES.put(index, new PreviewSize(image.getWidth(), image.getHeight()));
            }
        } catch (IOException | RuntimeException error) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot read cosmetic preview dimensions " + path, error);
        }
    }

    private static Entry entry(int index) { return ENTRIES.get(index); }

    /** The feather atlas has empty front-face cells and generous transparent margins. */
    private static void prepareAngelWings(JsonObject json) throws IOException {
        try (InputStream input = CosmeticCatalog.class.getResourceAsStream("/assets/templar/textures/cosmetics/model_22.png")) {
            if (input == null) throw new IOException("Missing Angel Wings texture");
            BufferedImage image = ImageIO.read(input);
            JsonObject geometry = json.getAsJsonObject("model").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            JsonObject description = geometry.getAsJsonObject("description");
            float sx = image.getWidth() / description.get("texture_width").getAsFloat();
            float sy = image.getHeight() / description.get("texture_height").getAsFloat();
            for (var element : geometry.getAsJsonArray("bones")) {
                JsonObject bone = element.getAsJsonObject();
                if (!bone.has("cubes")) continue;
                for (var cubeElement : bone.getAsJsonArray("cubes")) {
                    JsonObject cube = cubeElement.getAsJsonObject();
                    JsonObject uv = cube.getAsJsonObject("uv");
                    if (uv == null || !uv.has("south") || cube.getAsJsonArray("size").get(2).getAsFloat() != 0) continue;
                    JsonObject face = uv.getAsJsonObject("south");
                    float u = face.getAsJsonArray("uv").get(0).getAsFloat();
                    float v = face.getAsJsonArray("uv").get(1).getAsFloat();
                    float du = face.getAsJsonArray("uv_size").get(0).getAsFloat();
                    float dv = face.getAsJsonArray("uv_size").get(1).getAsFloat();
                    int minX = image.getWidth(), minY = image.getHeight(), maxX = -1, maxY = -1;
                    for (int py = Math.max(0, (int)Math.floor(v * sy)); py < Math.min(image.getHeight(), Math.ceil((v + dv) * sy)); py++) {
                        for (int px = Math.max(0, (int)Math.floor(Math.min(u, u + du) * sx)); px < Math.min(image.getWidth(), Math.ceil(Math.max(u, u + du) * sx)); px++) {
                            if ((image.getRGB(px, py) >>> 24) <= 8) continue;
                            minX = Math.min(minX, px); maxX = Math.max(maxX, px);
                            minY = Math.min(minY, py); maxY = Math.max(maxY, py);
                        }
                    }
                    if (maxX < minX) continue;
                    float t0 = Math.clamp(Math.min((minX / sx - u) / du, ((maxX + 1) / sx - u) / du), 0, 1);
                    float t1 = Math.clamp(Math.max((minX / sx - u) / du, ((maxX + 1) / sx - u) / du), 0, 1);
                    float q0 = Math.clamp((minY / sy - v) / dv, 0, 1);
                    float q1 = Math.clamp(((maxY + 1) / sy - v) / dv, 0, 1);
                    var origin = cube.getAsJsonArray("origin");
                    var size = cube.getAsJsonArray("size");
                    origin.set(0, new com.google.gson.JsonPrimitive(origin.get(0).getAsFloat() + size.get(0).getAsFloat() * (1 - t1)));
                    origin.set(1, new com.google.gson.JsonPrimitive(origin.get(1).getAsFloat() + size.get(1).getAsFloat() * (1 - q1)));
                    size.set(0, new com.google.gson.JsonPrimitive(size.get(0).getAsFloat() * (t1 - t0)));
                    size.set(1, new com.google.gson.JsonPrimitive(size.get(1).getAsFloat() * (q1 - q0)));
                    float newU = u + du * t0, newV = v + dv * q0;
                    float newDu = du * (t1 - t0), newDv = dv * (q1 - q0);
                    face.add("uv", pair(newU, newV)); face.add("uv_size", pair(newDu, newDv));
                    JsonObject front = face.deepCopy();
                    front.add("uv", pair(newU + newDu, newV)); front.add("uv_size", pair(-newDu, newDv));
                    uv.add("north", front);
                }
            }
        }
    }

    private static com.google.gson.JsonArray pair(float x, float y) {
        var pair = new com.google.gson.JsonArray(); pair.add(x); pair.add(y); return pair;
    }
    private static int integer(JsonObject json, String key, int fallback) { return json.has(key) ? json.get(key).getAsInt() : fallback; }
    private static float number(JsonObject json, String key, float fallback) { return json.has(key) ? json.get(key).getAsFloat() : fallback; }
    private static Identifier asset(String path) { return Identifier.fromNamespaceAndPath("templar", path); }

    private record PreviewSize(int width, int height) { }

    private static void saveSelection() {
        tech.templar.config.ConfigManager.markDirty();
        Properties properties = new Properties();
        EQUIPPED.forEach((slot, index) -> properties.setProperty(slot, Integer.toString(index)));
        Path temporary = selectionFile.resolveSibling(selectionFile.getFileName() + ".tmp");
        try {
            Files.createDirectories(selectionFile.getParent());
            try (var output = Files.newOutputStream(temporary)) {
                properties.store(output, "Templar local cosmetics; stable resource IDs");
            }
            try {
                Files.move(temporary, selectionFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, selectionFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot save cosmetics selection " + selectionFile, error);
        }
    }

    public record Entry(int resourceIndex, String name, String type, String slot, LocalDate addedDate, int popularity) {
        public Entry {
            if (name.isBlank() || type.isBlank() || slot.isBlank() || popularity < 0) {
                throw new IllegalArgumentException("Invalid cosmetic metadata for " + resourceIndex);
            }
        }
        public Entry(int resourceIndex, String name, String type) {
            this(resourceIndex, name, type, type, LocalDate.of(2026, 12, 3), 0);
        }
    }
}
