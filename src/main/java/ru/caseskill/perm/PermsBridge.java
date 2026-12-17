package ru.caseskill.perm;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.caseskill.CasesKillPlugin;

/**
 * Мост к LuckPerms (soft-depend). Выдача прав/групп выполняется
 * консольными командами — это работает с любой версией LuckPerms
 * и не требует компиляции против его API.
 */
public final class PermsBridge {

    private static boolean lpAvailable = false;

    private PermsBridge() {
    }

    public static void init(CasesKillPlugin plugin) {
        lpAvailable = plugin.getServer().getPluginManager().getPlugin("LuckPerms") != null;
        if (!lpAvailable) {
            plugin.getLogger().warning("LuckPerms не найден — выдача привилегий из лута отключена.");
        }
    }

    public static boolean isEnabled() {
        return lpAvailable;
    }

    public static void grantPermission(Player p, String node) {
        if (node == null || node.isEmpty()) return;
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                "lp user " + p.getName() + " permission set " + node + " true");
    }

    public static void grantGroup(Player p, String group) {
        if (group == null || group.isEmpty()) return;
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                "lp user " + p.getName() + " parent add " + group);
    }
}
