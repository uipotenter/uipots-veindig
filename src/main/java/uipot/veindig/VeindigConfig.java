package uipot.veindig;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class VeindigConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("uipots-veindig.json");

    public static VeindigConfig INSTANCE = new VeindigConfig();

    public int maxBlocks = 64;
    public double durabilityMultiplier = 1.0;
    public double hungerMultiplier = 1.0;
    public boolean preventToolBreak = true;
    public boolean allowEmptyHand = false;
    public boolean enableRightClick = true;
    public int highlightRed = 255;
    public int highlightGreen = 255;
    public int highlightBlue = 255;
    public List<String> blacklist = new ArrayList<>(List.of(
            "minecraft:bedrock",
            "minecraft:spawner"
    ));
    public List<String> whitelist = new ArrayList<>();

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                VeindigConfig loaded = GSON.fromJson(json, VeindigConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                }
            } catch (Exception e) {
                UipotSVeindig.LOGGER.error("Error loading uipots-veindig.json", e);
            }
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(INSTANCE));
        } catch (IOException e) {
            UipotSVeindig.LOGGER.error("Error saving uipots-veindig.json", e);
        }
    }

    public boolean isBlockAllowed(Block block) {
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);
        String idString = blockId.toString();

        if (whitelist != null && !whitelist.isEmpty()) {
            return whitelist.contains(idString);
        }
        if (blacklist != null && blacklist.contains(idString)) {
            return false;
        }
        return true;
    }
}