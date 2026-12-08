package tech.templar.cosmetics;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Client-side weapon appearances (netherite sword, mace, bow); configs restore the stable catalog ID.
 * One instance per item type; selections are stored independently so switching a sword never resets a bow.
 */
public final class ItemSkinCatalog {
    public static final ItemSkinCatalog SWORDS = new ItemSkinCatalog("sword", "swords", "minecraft:netherite_sword");
    public static final ItemSkinCatalog MACES = new ItemSkinCatalog("mace", "maces", "minecraft:mace");
    public static final ItemSkinCatalog BOWS = new ItemSkinCatalog("bow", "bows", "minecraft:bow");

    private static final LocalDate BUNDLED_ADDED_DATE = LocalDate.of(2026, 12, 3);
    private static final System.Logger LOGGER = System.getLogger("Templar/ItemSkins");

    private final String type;
    private final String plural;
    private final String vanillaModel;
    private final List<Entry> entries;
    private final Map<Integer, ItemStack> previews = new HashMap<>();
    private volatile Entry selected;
    private volatile boolean initialized;
    private Path selectionFile;

    private ItemSkinCatalog(String type, String plural, String vanillaModel) {
        this.type = type;
        this.plural = plural;
        this.vanillaModel = vanillaModel;
        this.entries = loadEntries();
        this.selected = this.entries.getFirst();
    }

    public static ItemSkinCatalog of(String type) {
        return switch (type) {
            case "sword" -> SWORDS;
            case "mace" -> MACES;
            case "bow" -> BOWS;
            default -> null;
        };
    }

    public String type() { return this.type; }
    public String plural() { return this.plural; }

    public synchronized void init() {
        if (!this.initialized) {
            init(FabricLoader.getInstance().getConfigDir().resolve("templar/" + this.plural + ".properties"));
        }
    }

    public synchronized void init(Path file) {
        this.selectionFile = file.toAbsolutePath();
        this.selected = this.entries.getFirst();
        if (Files.isRegularFile(this.selectionFile)) {
            Properties properties = new Properties();
            try (InputStream input = Files.newInputStream(this.selectionFile)) {
                properties.load(input);
                String id = properties.getProperty(this.type, "vanilla");
                this.selected = this.entries.stream().filter(entry -> entry.id().equals(id)).findFirst()
                    .orElse(this.entries.getFirst());
            } catch (IOException | IllegalArgumentException error) {
                LOGGER.log(System.Logger.Level.WARNING, "Cannot load " + this.type + " selection " + this.selectionFile, error);
            }
        }
        this.initialized = true;
    }

    public List<Entry> entries() { return this.entries; }

    public String name(int index) { return this.entries.get(index).name(); }

    public synchronized ItemStack preview(int index) {
        Entry entry = this.entries.get(index);
        // Configs load before Minecraft binds item components; create stacks only for the open menu.
        // A stick keeps the item-model mixin from replacing the preview with the equipped skin.
        return this.previews.computeIfAbsent(index, ignored -> {
            ItemStack stack = new ItemStack(Items.STICK);
            stack.set(DataComponents.ITEM_MODEL, entry.model() == null
                ? Identifier.parse(this.vanillaModel) : entry.model());
            return stack;
        });
    }

    public String selectedId() {
        init();
        return this.selected.id();
    }

    public synchronized void clear() {
        restoreSelection(null);
    }

    public synchronized void restoreSelection(String id) {
        init();
        select(this.entries.stream().filter(entry -> entry.id().equals(id)).findFirst().orElse(this.entries.getFirst()));
    }

    public Identifier selectedModel() {
        if (!this.initialized) init();
        return this.selected.model();
    }

    public boolean isSelected(int index) {
        if (!this.initialized) init();
        return this.selected == this.entries.get(index);
    }

    public synchronized void toggle(int index) {
        init();
        Entry entry = this.entries.get(index);
        select(this.selected == entry ? this.entries.getFirst() : entry);
    }

    public synchronized void equip(int index) {
        init();
        select(this.entries.get(index));
    }

    private void select(Entry entry) {
        if (this.selected == entry) return;
        this.selected = entry;
        saveSelection();
    }

    private List<Entry> loadEntries() {
        List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(0, "vanilla", "Стандартный", null, BUNDLED_ADDED_DATE, 100));
        HashSet<String> ids = new HashSet<>();
        ids.add("vanilla");
        String path = "/assets/templar/" + this.plural + "/catalog.json";
        try (InputStream input = ItemSkinCatalog.class.getResourceAsStream(path)) {
            if (input == null) throw new IOException("Missing bundled " + this.type + " catalog: " + path);
            var catalog = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonArray();
            for (var value : catalog) {
                var json = value.getAsJsonObject();
                String id = json.get("model").getAsString();
                String name = json.get("name").getAsString();
                if (!id.matches("[a-z0-9_/-]+") || !ids.add(id) || name.isBlank()) {
                    throw new IOException("Invalid bundled " + this.type + " entry: " + id);
                }
                LocalDate addedDate = json.has("addedDate") ? LocalDate.parse(json.get("addedDate").getAsString()) : BUNDLED_ADDED_DATE;
                int popularity = json.has("popularity") ? json.get("popularity").getAsInt() : 25;
                if (popularity < 0) throw new IOException("Negative " + this.type + " popularity: " + id);
                entries.add(new Entry(entries.size(), id, name,
                    Identifier.fromNamespaceAndPath("templar", this.plural + "/" + id), addedDate, popularity));
            }
        } catch (IOException | RuntimeException error) {
            throw new IllegalStateException("Cannot load " + this.type + " catalog", error);
        }
        return List.copyOf(entries);
    }

    private void saveSelection() {
        tech.templar.config.ConfigManager.markDirty();
        Properties properties = new Properties();
        properties.setProperty(this.type, this.selected.id());
        Path temporary = this.selectionFile.resolveSibling(this.selectionFile.getFileName() + ".tmp");
        try {
            Files.createDirectories(this.selectionFile.getParent());
            try (var output = Files.newOutputStream(temporary)) {
                properties.store(output, "Templar local " + this.type + " appearance; stable model ID");
            }
            try {
                Files.move(temporary, this.selectionFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, this.selectionFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot save " + this.type + " selection " + this.selectionFile, error);
        }
    }

    public record Entry(int index, String id, String name, Identifier model, LocalDate addedDate, int popularity) { }
}
