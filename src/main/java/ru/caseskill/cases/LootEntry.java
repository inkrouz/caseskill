package ru.caseskill.cases;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Один элемент лута кейса.
 * Типы: ITEM (предмет), COMMAND (команда), PERMISSION (привилегия), MONEY (деньги).
 */
public class LootEntry {

    public enum Type {
        ITEM, COMMAND, PERMISSION, MONEY
    }

    private Type type = Type.ITEM;
    private double chance = 10.0;

    // ITEM
    private Material material = Material.STONE;
    private String displayName;
    private List<String> lore = new ArrayList<>();
    private int amount = 1;
    private boolean enchanted = false;

    // COMMAND
    private String command = "";

    // PERMISSION
    private String permission = "";
    private String group = "";

    // MONEY
    private double money = 0.0;

    public LootEntry() {
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public double getChance() {
        return chance;
    }

    public void setChance(double chance) {
        this.chance = chance;
    }

    public Material getMaterial() {
        return material;
    }

    public void setMaterial(Material material) {
        this.material = material;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public List<String> getLore() {
        return lore;
    }

    public void setLore(List<String> lore) {
        this.lore = lore != null ? lore : new ArrayList<>();
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = Math.max(1, amount);
    }

    public boolean isEnchanted() {
        return enchanted;
    }

    public void setEnchanted(boolean enchanted) {
        this.enchanted = enchanted;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command != null ? command : "";
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission != null ? permission : "";
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group != null ? group : "";
    }

    public double getMoney() {
        return money;
    }

    public void setMoney(double money) {
        this.money = money;
    }

    /** Иконка для отображения в списке лута. */
    public ItemStack toItemStack() {
        ItemStack item;
        if (type == Type.ITEM) {
            item = new ItemStack(material, Math.max(1, amount));
        } else if (type == Type.MONEY) {
            item = new ItemStack(Material.GOLD_INGOT, 1);
        } else if (type == Type.COMMAND) {
            item = new ItemStack(Material.COMMAND_BLOCK, 1);
        } else {
            item = new ItemStack(Material.NAME_TAG, 1);
        }

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String name = displayName;
            if (name == null || name.isEmpty()) {
                switch (type) {
                    case MONEY: name = "&eДеньги"; break;
                    case COMMAND: name = "&dКоманда"; break;
                    case PERMISSION: name = "&bПривилегия"; break;
                    default: name = "&fПредмет"; break;
                }
            }
            meta.setDisplayName(color(name));

            List<String> lines = new ArrayList<>();
            if (lore != null) {
                for (String line : lore) {
                    lines.add(color(line));
                }
            }
            switch (type) {
                case MONEY:
                    lines.add("&7Сумма: &e" + money);
                    break;
                case COMMAND:
                    lines.add("&7Команда: &f" + command);
                    break;
                case PERMISSION:
                    if (!permission.isEmpty()) lines.add("&7Право: &f" + permission);
                    if (!group.isEmpty()) lines.add("&7Группа: &f" + group);
                    break;
                default:
                    break;
            }
            lines.add("&7Шанс: &a" + chance + "%");
            meta.setLore(lines);

            if (enchanted) {
                try {
                    meta.addEnchant(Enchantment.getByName("UNBREAKING"), 1, true);
                } catch (Exception ignored) {
                    // fallback for older versions
                    meta.addEnchant(Enchantment.DURABILITY, 1, true);
                }
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public void save(ConfigurationSection sec) {
        sec.set("type", type.name());
        sec.set("chance", chance);
        if (type == Type.ITEM) {
            sec.set("material", material.name());
            if (displayName != null && !displayName.isEmpty()) sec.set("name", displayName);
            if (lore != null && !lore.isEmpty()) sec.set("lore", lore);
            sec.set("amount", amount);
            sec.set("enchanted", enchanted);
        } else if (type == Type.MONEY) {
            sec.set("money", money);
        } else if (type == Type.COMMAND) {
            sec.set("command", command);
        } else if (type == Type.PERMISSION) {
            if (!permission.isEmpty()) sec.set("permission", permission);
            if (!group.isEmpty()) sec.set("group", group);
        }
    }

    public static LootEntry load(ConfigurationSection sec) {
        LootEntry e = new LootEntry();
        String typeStr = sec.getString("type", "ITEM");
        try {
            e.type = Type.valueOf(typeStr.toUpperCase());
        } catch (IllegalArgumentException ex) {
            e.type = Type.ITEM;
        }
        e.chance = sec.getDouble("chance", 10.0);

        if (e.type == Type.ITEM) {
            String mat = sec.getString("material", "STONE");
            Material m = Material.matchMaterial(mat);
            e.material = m != null ? m : Material.STONE;
            e.displayName = sec.getString("name");
            e.lore = sec.getStringList("lore");
            e.amount = sec.getInt("amount", 1);
            e.enchanted = sec.getBoolean("enchanted", false);
        } else if (e.type == Type.MONEY) {
            e.money = sec.getDouble("money", 0.0);
        } else if (e.type == Type.COMMAND) {
            e.command = sec.getString("command", "");
        } else if (e.type == Type.PERMISSION) {
            e.permission = sec.getString("permission", "");
            e.group = sec.getString("group", "");
        }
        return e;
    }

    public static String color(String s) {
        if (s == null) return "";
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}
