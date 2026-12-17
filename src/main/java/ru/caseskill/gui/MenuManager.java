package ru.caseskill.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import ru.caseskill.CasesKillPlugin;
import ru.caseskill.cases.Case;
import ru.caseskill.cases.LootEntry;
import ru.caseskill.economy.EconomyBridge;
import ru.caseskill.perm.PermsBridge;
import ru.caseskill.util.Chat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MenuManager implements Listener {

    public enum MenuType {
        MAIN, BUY, SPIN
    }

    public static class MenuSession {
        public MenuType type;
        public Case caze;
        public List<LootEntry> choices = new ArrayList<>();
        public Map<Integer, String> slotMap = new HashMap<>();
        public int buySlot = -1;
        public int clockSlot = -1;
        public long deadline;
        public boolean claimed = false;
    }

    private final CasesKillPlugin plugin;
    private final Map<UUID, MenuSession> sessions = new HashMap<>();
    private final Map<UUID, Integer> spinTimers = new HashMap<>();

    public MenuManager(CasesKillPlugin plugin) {
        this.plugin = plugin;
    }

    private String title() {
        return Chat.color(plugin.getConfig().getString("settings.title", "&l&4Skill&fBest"));
    }

    private int spinTime() {
        return Math.max(1, plugin.getConfig().getInt("settings.spin-time-seconds", 15));
    }

    private String msg(String s) {
        return Chat.color(plugin.getConfig().getString("settings.prefix", "&8[&4Skill&fBest&8] &7") + s);
    }

    public void cleanup(Player p) {
        cancelTimer(p);
        sessions.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------ открытие меню

    public void openMain(Player p) {
        cleanup(p);
        Inventory inv = Bukkit.createInventory(null, 54, title());
        fillBorder(inv);

        MenuSession s = new MenuSession();
        s.type = MenuType.MAIN;

        List<Case> cases = plugin.getCaseManager().getCases();
        int slot = 18;
        for (Case c : cases) {
            if (slot > 44) break;
            int owned = plugin.getPlayerDataManager().getCount(p.getUniqueId(), c.getId());
            inv.setItem(slot, c.toItemStack(owned));
            s.slotMap.put(slot, c.getId());
            slot++;
        }
        if (cases.isEmpty()) {
            inv.setItem(22, GuiUtil.item(Material.BARRIER, "&cКейсов пока нет",
                    "&7Создайте кейс командой /case create"));
        }

        ItemStack buy = GuiUtil.item(Material.EMERALD, "&aПокупка кейсов",
                "&7Нажми, чтобы открыть меню покупки");
        inv.setItem(49, buy);
        s.buySlot = 49;

        sessions.put(p.getUniqueId(), s);
        p.openInventory(inv);
    }

    public void openBuy(Player p) {
        cleanup(p);
        Inventory inv = Bukkit.createInventory(null, 54, title() + " &8— Покупка");
        fillBorder(inv);

        MenuSession s = new MenuSession();
        s.type = MenuType.BUY;

        List<Case> cases = plugin.getCaseManager().getCases();
        int slot = 18;
        for (Case c : cases) {
            if (slot > 44) break;
            List<String> lore = new ArrayList<>(c.getDescription());
            lore.add("");
            lore.add("&7Цена: &e" + c.getPrice());
            lore.add("&7Баланс: &e" + EconomyBridge.getBalance(p));
            lore.add("");
            lore.add("&7Нажми, чтобы купить");
            inv.setItem(slot, GuiUtil.item(c.getIcon(), c.getDisplayName(), lore));
            s.slotMap.put(slot, c.getId());
            slot++;
        }
        if (cases.isEmpty()) {
            inv.setItem(22, GuiUtil.item(Material.BARRIER, "&cКейсов пока нет"));
        }

        ItemStack back = GuiUtil.item(Material.ARROW, "&cНазад", "&7Вернуться в главное меню");
        inv.setItem(49, back);
        s.buySlot = 49;

        sessions.put(p.getUniqueId(), s);
        p.openInventory(inv);
    }

    public void openSpin(Player p, Case c) {
        if (!plugin.getPlayerDataManager().remove(p.getUniqueId(), c.getId(), 1)) {
            p.sendMessage(msg("&cУ вас нет этого кейса."));
            return;
        }
        List<LootEntry> choices = c.getLoot();
        if (choices.isEmpty()) {
            plugin.getPlayerDataManager().add(p.getUniqueId(), c.getId(), 1);
            p.sendMessage(msg("&cВ кейсе нет лута, кейс возвращён."));
            return;
        }

        cleanup(p);
        Inventory inv = Bukkit.createInventory(null, 54, title() + " &8— Круг");
        fillBorder(inv);

        MenuSession s = new MenuSession();
        s.type = MenuType.SPIN;
        s.caze = c;
        s.choices = choices;
        s.deadline = System.currentTimeMillis() + spinTime() * 1000L;

        int n = Math.min(choices.size(), 9);
        int start = 36 + (9 - n) / 2;
        for (int i = 0; i < n; i++) {
            inv.setItem(start + i, choices.get(i).toItemStack());
            s.slotMap.put(start + i, String.valueOf(i));
        }

        ItemStack clock = GuiUtil.item(Material.CLOCK, "&eВремя",
                "&7Осталось: &a" + spinTime() + "с");
        inv.setItem(4, clock);
        s.clockSlot = 4;

        sessions.put(p.getUniqueId(), s);
        p.openInventory(inv);

        startTimer(p, s);
    }

    private void startTimer(Player p, MenuSession s) {
        int taskId = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            MenuSession cur = sessions.get(p.getUniqueId());
            if (cur == null || cur != s || cur.claimed) {
                return;
            }
            long left = (cur.deadline - System.currentTimeMillis()) / 1000L;
            if (left <= 0) {
                Bukkit.getScheduler().runTask(plugin, () -> autoRoll(p, cur));
                return;
            }
            Inventory top = p.getOpenInventory().getTopInventory();
            if (top != null && cur.clockSlot >= 0) {
                ItemStack clock = GuiUtil.item(Material.CLOCK, "&eВремя",
                        "&7Осталось: &a" + left + "с");
                top.setItem(cur.clockSlot, clock);
            }
        }, 0L, 20L).getTaskId();
        spinTimers.put(p.getUniqueId(), taskId);
    }

    // ------------------------------------------------------------------ обработка кликов

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        MenuSession s = sessions.get(p.getUniqueId());
        if (s == null) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null) return;
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;

        int slot = e.getRawSlot();
        switch (s.type) {
            case MAIN:
                handleMainClick(p, s, slot);
                break;
            case BUY:
                handleBuyClick(p, s, slot);
                break;
            case SPIN:
                handleSpinClick(p, s, slot);
                break;
        }
    }

    private void handleMainClick(Player p, MenuSession s, int slot) {
        if (slot == s.buySlot) {
            openBuy(p);
            return;
        }
        String caseId = s.slotMap.get(slot);
        if (caseId == null) return;
        Case c = plugin.getCaseManager().getCase(caseId);
        if (c == null) return;

        if (!c.getRequiredPermission().isEmpty() && !p.hasPermission(c.getRequiredPermission())) {
            p.sendMessage(msg("&cУ вас нет права для этого кейса: &f" + c.getRequiredPermission()));
            return;
        }
        if (!plugin.getPlayerDataManager().has(p.getUniqueId(), c.getId())) {
            p.sendMessage(msg("&cУ вас нет этого кейса. Купите его в меню покупки."));
            return;
        }
        openSpin(p, c);
    }

    private void handleBuyClick(Player p, MenuSession s, int slot) {
        if (slot == s.buySlot) {
            openMain(p);
            return;
        }
        String caseId = s.slotMap.get(slot);
        if (caseId == null) return;
        Case c = plugin.getCaseManager().getCase(caseId);
        if (c == null) return;

        if (c.getPrice() <= 0) {
            p.sendMessage(msg("&cЭтот кейс нельзя купить."));
            return;
        }
        if (!EconomyBridge.isEnabled()) {
            p.sendMessage(msg("&cЭкономика недоступна."));
            return;
        }
        if (!EconomyBridge.has(p, c.getPrice())) {
            p.sendMessage(msg("&cНедостаточно средств. Нужно: &e" + c.getPrice()));
            return;
        }
        if (EconomyBridge.take(p, c.getPrice())) {
            plugin.getPlayerDataManager().add(p.getUniqueId(), c.getId(), 1);
            p.sendMessage(msg("&aВы купили кейс: &f" + c.getDisplayName()));
            openBuy(p);
        } else {
            p.sendMessage(msg("&cНе удалось списать средства."));
        }
    }

    private void handleSpinClick(Player p, MenuSession s, int slot) {
        String idx = s.slotMap.get(slot);
        if (idx == null) return;
        int i;
        try {
            i = Integer.parseInt(idx);
        } catch (NumberFormatException ex) {
            return;
        }
        if (i < 0 || i >= s.choices.size()) return;
        claimSpin(p, s, s.choices.get(i));
    }

    // ------------------------------------------------------------------ завершение круга

    private void autoRoll(Player p, MenuSession s) {
        if (s.claimed) return;
        LootEntry e = s.caze.roll();
        if (e == null) {
            p.sendMessage(msg("&cВ кейсе нет лута."));
            sessions.remove(p.getUniqueId());
            cancelTimer(p);
            p.closeInventory();
            return;
        }
        claimSpin(p, s, e);
    }

    private void claimSpin(Player p, MenuSession s, LootEntry entry) {
        if (s.claimed) return;
        s.claimed = true;
        cancelTimer(p);
        sessions.remove(p.getUniqueId());
        p.closeInventory();
        grantReward(p, entry);
        p.sendMessage(msg("&aВы получили: &f" + rewardName(entry)));
    }

    private void grantReward(Player p, LootEntry e) {
        switch (e.getType()) {
            case ITEM: {
                ItemStack it = e.toItemStack();
                Map<Integer, ItemStack> leftover = p.getInventory().addItem(it);
                for (ItemStack li : leftover.values()) {
                    p.getWorld().dropItemNaturally(p.getLocation(), li);
                }
                break;
            }
            case MONEY:
                EconomyBridge.add(p, e.getMoney());
                break;
            case COMMAND: {
                String cmd = e.getCommand().replace("%player%", p.getName());
                if (!cmd.isEmpty()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                }
                break;
            }
            case PERMISSION:
                if (!e.getGroup().isEmpty()) {
                    PermsBridge.grantGroup(p, e.getGroup());
                }
                if (!e.getPermission().isEmpty()) {
                    PermsBridge.grantPermission(p, e.getPermission());
                }
                break;
        }
    }

    private String rewardName(LootEntry e) {
        if (e.getDisplayName() != null && !e.getDisplayName().isEmpty()) {
            return Chat.color(e.getDisplayName());
        }
        switch (e.getType()) {
            case MONEY:
                return "&e" + e.getMoney() + " монет";
            case COMMAND:
                return "&dКоманда";
            case PERMISSION:
                return "&bПривилегия";
            default:
                return "&fПредмет";
        }
    }

    // ------------------------------------------------------------------ закрытие / выход

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        MenuSession s = sessions.get(p.getUniqueId());
        if (s == null) return;
        if (s.type == MenuType.SPIN && !s.claimed) {
            autoRoll(p, s);
        } else {
            sessions.remove(p.getUniqueId());
            cancelTimer(p);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        MenuSession s = sessions.get(p.getUniqueId());
        if (s != null && s.type == MenuType.SPIN && !s.claimed) {
            autoRoll(p, s);
        } else {
            sessions.remove(p.getUniqueId());
            cancelTimer(p);
        }
    }

    // ------------------------------------------------------------------ прочее

    private void fillBorder(Inventory inv) {
        // 54 slots = 6 rows (0-5). Border: first two and last two rows
        int[] rows = {0, 1, 4, 5};
        boolean red = false;
        for (int row : rows) {
            for (int col = 0; col < 9; col++) {
                inv.setItem(row * 9 + col, GuiUtil.panel(red));
                red = !red;
            }
        }
    }

    private void cancelTimer(Player p) {
        Integer id = spinTimers.remove(p.getUniqueId());
        if (id != null) {
            Bukkit.getScheduler().cancelTask(id);
        }
    }

    public void shutdown() {
        for (Integer id : spinTimers.values()) {
            Bukkit.getScheduler().cancelTask(id);
        }
        spinTimers.clear();
        sessions.clear();
    }
}
