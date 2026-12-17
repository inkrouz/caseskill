package ru.caseskill.cases;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Кейс: имя, внешний вид, цена, требования и таблица лута.
 */
public class Case {

    private String id;
    private String displayName;
    private Material icon = Material.CHEST;
    private List<String> description = new ArrayList<>();
    private double price = 0.0;
    private String requiredPermission = "";
    private Material blockMaterial = Material.ENDER_CHEST;
    private List<LootEntry> loot = new ArrayList<>();

    public Case(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName != null && !displayName.isEmpty() ? displayName : id;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Material getIcon() {
        return icon;
    }

    public void setIcon(Material icon) {
        this.icon = icon;
    }

    public List<String> getDescription() {
        return description;
    }

    public void setDescription(List<String> description) {
        this.description = description != null ? description : new ArrayList<>();
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getRequiredPermission() {
        return requiredPermission;
    }

    public void setRequiredPermission(String requiredPermission) {
        this.requiredPermission = requiredPermission != null ? requiredPermission : "";
    }

    public Material getBlockMaterial() {
        return blockMaterial;
    }

    public void setBlockMaterial(Material blockMaterial) {
        this.blockMaterial = blockMaterial;
    }

    public List<LootEntry> getLoot() {
        return loot;
    }

    public void setLoot(List<LootEntry> loot) {
        this.loot = loot != null ? loot : new ArrayList<>();
    }

    public double getTotalChance() {
        double total = 0.0;
        for (LootEntry e : loot) {
            total += Math.max(0.0, e.getChance());
        }
        return total;
    }

    /** Выбрать случайный элемент лута с учётом весов. */
    public LootEntry roll() {
        double total = getTotalChance();
        if (total <= 0.0 || loot.isEmpty()) {
            return loot.isEmpty() ? null : loot.get(0);
        }
        double r = Math.random() * total;
        double acc = 0.0;
        for (LootEntry e : loot) {
            acc += Math.max(0.0, e.getChance());
            if (r < acc) {
                return e;
            }
        }
        return loot.get(loot.size() - 1);
    }

    /** Иконка кейса для меню. */
    public ItemStack toItemStack(int owned) {
        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(LootEntry.color(getDisplayName()));
            List<String> lines = new ArrayList<>();
            for (String line : description) {
                lines.add(LootEntry.color(line));
            }
            lines.add("");
            lines.add("&7Цена: &e" + price);
            if (requiredPermission != null && !requiredPermission.isEmpty()) {
                lines.add("&7Требуется право: &f" + requiredPermission);
            }
            lines.add("&7В наличии: &a" + owned);
            lines.add("");
            lines.add("&7Нажми, чтобы открыть");
            meta.setLore(lines);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void save(ConfigurationSection sec) {
        sec.set("display-name", displayName);
        sec.set("icon", icon.name());
        if (!description.isEmpty()) sec.set("description", description);
        sec.set("price", price);
        if (!requiredPermission.isEmpty()) sec.set("required-permission", requiredPermission);
        sec.set("block-material", blockMaterial.name());

        ConfigurationSection lootSec = sec.createSection("loot");
        int i = 0;
        for (LootEntry e : loot) {
            ConfigurationSection es = lootSec.createSection(String.valueOf(i));
            e.save(es);
            i++;
        }
    }

    public static Case load(String id, ConfigurationSection sec) {
        Case c = new Case(id);
        c.displayName = sec.getString("display-name", id);
        String icon = sec.getString("icon", "CHEST");
        Material im = Material.matchMaterial(icon);
        c.icon = im != null ? im : Material.CHEST;
        c.description = sec.getStringList("description");
        c.price = sec.getDouble("price", 0.0);
        c.requiredPermission = sec.getString("required-permission", "");
        String bm = sec.getString("block-material", "ENDER_CHEST");
        Material b = Material.matchMaterial(bm);
        c.blockMaterial = b != null ? b : Material.ENDER_CHEST;

        ConfigurationSection lootSec = sec.getConfigurationSection("loot");
        if (lootSec != null) {
            for (String key : lootSec.getKeys(false)) {
                ConfigurationSection es = lootSec.getConfigurationSection(key);
                if (es != null) {
                    c.loot.add(LootEntry.load(es));
                }
            }
        }
        return c;
    }

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}
