package ru.caseskill.gui;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.caseskill.util.Chat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class GuiUtil {

    private GuiUtil() {
    }

    public static ItemStack item(Material material, String name, String... lore) {
        return item(material, name, Arrays.asList(lore));
    }

    public static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.setDisplayName(Chat.color(name));
            }
            if (lore != null && !lore.isEmpty()) {
                List<String> colored = new ArrayList<>();
                for (String line : lore) {
                    colored.add(Chat.color(line));
                }
                meta.setLore(colored);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    /** Чёрно-красная панель фона. */
    public static ItemStack panel(boolean red) {
        return item(red ? Material.RED_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE, " ");
    }

    public static ItemStack placeholder() {
        return item(Material.GRAY_STAINED_GLASS_PANE, " ");
    }
}
