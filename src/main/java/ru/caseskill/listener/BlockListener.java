package ru.caseskill.listener;

import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import ru.caseskill.CasesKillPlugin;
import ru.caseskill.util.Chat;

public class BlockListener implements Listener {

    private final CasesKillPlugin plugin;

    public BlockListener(CasesKillPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!plugin.getConfig().getBoolean("settings.enable-block-open", true)) return;

        Block b = e.getClickedBlock();
        if (b == null) return;

        String caseId = plugin.getCaseManager().getCaseAt(b.getLocation());
        if (caseId == null) return;

        e.setCancelled(true);
        plugin.getMenuManager().openMain(e.getPlayer());
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        String caseId = plugin.getCaseManager().getCaseAt(e.getBlock().getLocation());
        if (caseId == null) return;

        if (!e.getPlayer().hasPermission("caseskill.admin")) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(Chat.color(plugin.getConfig()
                    .getString("settings.prefix", "&8[&4Skill&fBest&8] &7")
                    + "&cЭтот блок привязан к кейсу. Сломать может только администратор."));
            return;
        }

        plugin.getCaseManager().unbindBlock(e.getBlock().getLocation());
        e.getPlayer().sendMessage(Chat.color(plugin.getConfig()
                .getString("settings.prefix", "&8[&4Skill&fBest&8] &7")
                + "&aПривязка блока к кейсу &f" + caseId + " &aудалена."));
    }
}
