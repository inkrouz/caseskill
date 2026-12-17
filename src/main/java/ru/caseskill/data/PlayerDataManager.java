package ru.caseskill.data;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.caseskill.CasesKillPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Хранение кейсов игроков (сколько каких кейсов есть у игрока).
 */
public class PlayerDataManager {

    private final CasesKillPlugin plugin;
    private final File file;
    private FileConfiguration config;

    private final Map<UUID, Map<String, Integer>> data = new HashMap<>();

    public PlayerDataManager(CasesKillPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "playerdata.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException ignored) {
            }
        }
        config = YamlConfiguration.loadConfiguration(file);
        data.clear();
        for (String uuidStr : config.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                Map<String, Integer> owned = new HashMap<>();
                org.bukkit.configuration.ConfigurationSection sec = config.getConfigurationSection(uuidStr);
                if (sec != null) {
                    for (String caseId : sec.getKeys(false)) {
                        owned.put(caseId.toLowerCase(), sec.getInt(caseId, 0));
                    }
                }
                data.put(uuid, owned);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void saveAll() {
        for (Map.Entry<UUID, Map<String, Integer>> e : data.entrySet()) {
            config.set(e.getKey().toString(), null);
            org.bukkit.configuration.ConfigurationSection sec = config.createSection(e.getKey().toString());
            for (Map.Entry<String, Integer> c : e.getValue().entrySet()) {
                sec.set(c.getKey(), c.getValue());
            }
        }
        try {
            config.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Не удалось сохранить playerdata.yml: " + ex.getMessage());
        }
    }

    private Map<String, Integer> owned(UUID uuid) {
        return data.computeIfAbsent(uuid, k -> new HashMap<>());
    }

    public int getCount(UUID uuid, String caseId) {
        return owned(uuid).getOrDefault(caseId.toLowerCase(), 0);
    }

    public boolean has(UUID uuid, String caseId) {
        return getCount(uuid, caseId) > 0;
    }

    public void add(UUID uuid, String caseId, int amount) {
        Map<String, Integer> m = owned(uuid);
        String key = caseId.toLowerCase();
        int current = m.getOrDefault(key, 0);
        m.put(key, Math.max(0, current + amount));
    }

    public boolean remove(UUID uuid, String caseId, int amount) {
        Map<String, Integer> m = owned(uuid);
        String key = caseId.toLowerCase();
        int current = m.getOrDefault(key, 0);
        if (current < amount) {
            return false;
        }
        int left = current - amount;
        if (left <= 0) {
            m.remove(key);
        } else {
            m.put(key, left);
        }
        return true;
    }
}
