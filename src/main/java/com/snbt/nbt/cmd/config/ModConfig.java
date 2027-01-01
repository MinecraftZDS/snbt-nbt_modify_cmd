package com.snbt.nbt.cmd.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class ModConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("snbt-nbt-manager");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "snbt-nbt-manager.json");

    // ==================== 限制 ====================
    public boolean restrictBees = true;
    public boolean restrictBucketEntityData = true;
    public boolean restrictBundleContents = true;
    public boolean restrictChargedProjectiles = true;
    public boolean restrictSpawnEgg = true;
    public boolean restrictFireworkStar = true;
    public boolean restrictFireworkRocket = true;
    public boolean restrictGoatHorn = true;
    public boolean restrictCompass = true;
    public boolean restrictPotionItem = true;
    public boolean restrictKnowledgeBook = true;
    public boolean restrictEnchantedBook = true;
    public boolean restrictSuspiciousStew = true;
    public boolean restrictWrittenBook = true;
    public boolean restrictWritableBook = true;
    public boolean requirePlayerHeadForProfile = true;
    public boolean enforceValidItem = true;

    // ==================== 获取 ====================
    public int getMaxChars = 250;
    public boolean getAutoWrapHtml = false;
    public int getIndentSpaces = 4;
    public String getOutputFormat = "json";

    // ==================== 单例 ====================
    private static ModConfig instance;

    public static ModConfig getInstance() {
        if (instance == null) instance = load();
        return instance;
    }

    private static ModConfig load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                ModConfig config = GSON.fromJson(reader, ModConfig.class);
                if (config != null) {
                    LOGGER.info("Loaded config");
                    return config;
                }
            } catch (IOException e) {
                LOGGER.error("Failed to load config, using defaults", e);
            }
        }
        ModConfig config = new ModConfig();
        config.save();
        return config;
    }

    public void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(this, writer);
            LOGGER.info("Saved config");
        } catch (IOException e) {
            LOGGER.error("Failed to save config", e);
        }
    }

    public static void reload() {
        instance = load();
    }
}