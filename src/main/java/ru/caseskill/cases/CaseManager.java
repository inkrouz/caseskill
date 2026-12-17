package ru.caseskill.cases;

import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.caseskill.CasesKillPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Управление кейсами и привязанными к ним блоками.
 */
public class CaseManager {

    private final CasesKillPlugin plugin;
    private final File file;
    private FileConfiguration config;

    private final Map<String, Case> cases = new LinkedHashMap<>();
    private final Map<String, String> blocks = new LinkedHashMap<>(); // locKey -> caseId

    public CaseManager(CasesKillPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "cases.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            plugin.saveResource("cases.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);
        cases.clear();
        blocks.clear();

        org.bukkit.configuration.ConfigurationSection casesSec = config.getConfigurationSection("cases");
        if (casesSec != null) {
            for (String id : casesSec.getKeys(false)) {
                org.bukkit.configuration.ConfigurationSection sec = casesSec.getConfigurationSection(id);
                if (sec != null) {
                    cases.put(id.toLowerCase(), Case.load(id, sec));
                }
            }
        }

        org.bukkit.configuration.ConfigurationSection blocksSec = config.getConfigurationSection("blocks");
        if (blocksSec != null) {
            for (String loc : blocksSec.getKeys(false)) {
                blocks.put(loc, blocksSec.getString(loc));
            }
        }
    }

    public void saveAll() {
        config.set("cases", null);
        config.set("blocks", null);

        org.bukkit.configuration.ConfigurationSection casesSec = config.createSection("cases");
        for (Case c : cases.values()) {
            org.bukkit.configuration.ConfigurationSection sec = casesSec.createSection(c.getId());
            c.save(sec);
        }

        org.bukkit.configuration.ConfigurationSection blocksSec = config.createSection("blocks");
        for (Map.Entry<String, String> e : blocks.entrySet()) {
            blocksSec.set(e.getKey(), e.getValue());
        }

        try {
            config.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Не удалось сохранить cases.yml: " + ex.getMessage());
        }
    }

    public List<Case> getCases() {
        return new ArrayList<>(cases.values());
    }

    public Case getCase(String id) {
        return id == null ? null : cases.get(id.toLowerCase());
    }

    public boolean exists(String id) {
        return id != null && cases.containsKey(id.toLowerCase());
    }

    public Case createCase(String id) {
        String key = id.toLowerCase();
        if (cases.containsKey(key)) {
            return cases.get(key);
        }
        Case c = new Case(id);
        cases.put(key, c);
        saveAll();
        return c;
    }

    public boolean deleteCase(String id) {
        String key = id.toLowerCase();
        Case removed = cases.remove(key);
        if (removed != null) {
            blocks.values().removeIf(v -> v.equalsIgnoreCase(key));
            saveAll();
            return true;
        }
        return false;
    }

    public String blockKey(Location loc) {
        return loc.getWorld().getName() + ";" + loc.getBlockX() + ";" + loc.getBlockY() + ";" + loc.getBlockZ();
    }

    public void bindBlock(Location loc, String caseId) {
        blocks.put(blockKey(loc), caseId.toLowerCase());
        saveAll();
    }

    public void unbindBlock(Location loc) {
        blocks.remove(blockKey(loc));
        saveAll();
    }

    public String getCaseAt(Location loc) {
        return blocks.get(blockKey(loc));
    }

    public Map<String, String> getBlocks() {
        return Collections.unmodifiableMap(blocks);
    }
}
