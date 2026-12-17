package ru.caseskill.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import ru.caseskill.CasesKillPlugin;
import ru.caseskill.cases.Case;
import ru.caseskill.cases.LootEntry;
import ru.caseskill.util.Chat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EditManager implements Listener {

    public enum Pending {
        NONE, SET_NAME, SET_PRICE, SET_ICON, SET_BLOCK, SET_PERM,
        ADD_LOOT_TYPE, ADD_LOOT_VALUE, ADD_LOOT_CHANCE
    }

    public static class EditSession {
        public String caseId;
        public Map<Integer, String> slotMap = new HashMap<>();
        public Pending pending = Pending.NONE;
        public LootEntry.Type addType;
        public String addValue;
    }

    private final CasesKillPlugin plugin;
    private final Map<UUID, EditSession> sessions = new HashMap<>();

    public EditManager(CasesKillPlugin plugin) {
        this.plugin = plugin;
    }

    private String msg(String s) {
        return Chat.color(plugin.getConfig().getString("settings.prefix", "&8[&4Skill&fBest&8] &7") + s);
    }

    private void fillBorder(Inventory inv) {
        int[] rows = {0, 1, 7, 8};
        boolean red = false;
        for (int row : rows) {
            for (int col = 0; col < 9; col++) {
                inv.setItem(row * 9 + col, GuiUtil.panel(red));
                red = !red;
            }
        }
    }

    public void clear(Player p) {
        sessions.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------ список кейсов

    public void openList(Player p) {
        plugin.getMenuManager().cleanup(p);
        Inventory inv = Bukkit.createInventory(null, 54, "&8— Редактор кейсов");
        fillBorder(inv);

        EditSession s = new EditSession();
        s.pending = Pending.NONE;

        List<Case> cases = plugin.getCaseManager().getCases();
        int slot = 18;
        for (Case c : cases) {
            if (slot > 44) break;
            List<String> lore = new ArrayList<>();
            lore.add("&7Лут: &f" + c.getLoot().size() + " шт.");
            lore.add("&7Цена: &e" + c.getPrice());
            lore.add("");
            lore.add("&7Нажми, чтобы редактировать");
            inv.setItem(slot, GuiUtil.item(c.getIcon(), c.getDisplayName(), lore));
            s.slotMap.put(slot, c.getId());
            slot++;
        }
        if (cases.isEmpty()) {
            inv.setItem(22, GuiUtil.item(Material.BARRIER, "&cКейсов пока нет",
                    "&7Создайте: /case create <название>"));
        }

        sessions.put(p.getUniqueId(), s);
        p.openInventory(inv);
    }

    // ------------------------------------------------------------------ редактор кейса

    private void openEditor(Player p, String caseId) {
        Case c = plugin.getCaseManager().getCase(caseId);
        if (c == null) {
            p.sendMessage(msg("&cКейс не найден."));
            openList(p);
            return;
        }

        Inventory inv = Bukkit.createInventory(null, 54, "&8— Редактор: " + Chat.strip(c.getDisplayName()));
        fillBorder(inv);

        EditSession s = new EditSession();
        s.caseId = c.getId();
        s.pending = Pending.NONE;

        List<String> info = new ArrayList<>();
        info.add("&7Название: &f" + c.getDisplayName());
        info.add("&7Цена: &e" + c.getPrice());
        info.add("&7Иконка: &f" + c.getIcon().name());
        info.add("&7Блок: &f" + c.getBlockMaterial().name());
        info.add("&7Право: &f" + (c.getRequiredPermission().isEmpty() ? "нет" : c.getRequiredPermission()));
        info.add("&7Лут: &f" + c.getLoot().size() + " шт.");
        inv.setItem(4, GuiUtil.item(c.getIcon(), c.getDisplayName(), info));

        setButton(inv, s, 19, Material.NAME_TAG, "&aНазвание", "&7Нажми и введи новое название в чат");
        setButton(inv, s, 20, Material.GOLD_INGOT, "&aЦена", "&7Нажми и введи новую цену");
        setButton(inv, s, 21, Material.ITEM_FRAME, "&aИконка", "&7Нажми и введи материал иконки");
        setButton(inv, s, 22, Material.CRAFTING_TABLE, "&aБлок", "&7Нажми и введи материал блока");
        setButton(inv, s, 23, Material.SHIELD, "&aПраво", "&7Нажми и введи право (или 'нет')");
        setButton(inv, s, 24, Material.EMERALD, "&aДобавить лут", "&7Добавить новый элемент лута");
        setButton(inv, s, 25, Material.CHEST, "&aСписок лута", "&7Посмотреть и удалить лут");

        setButton(inv, s, 31, Material.BARRIER, "&cУдалить кейс", "&7Нажми, чтобы удалить кейс");
        setButton(inv, s, 49, Material.ARROW, "&cНазад", "&7К списку кейсов");

        sessions.put(p.getUniqueId(), s);
        p.openInventory(inv);
    }

    private void setButton(Inventory inv, EditSession s, int slot, Material mat, String name, String... lore) {
        inv.setItem(slot, GuiUtil.item(mat, name, lore));
        s.slotMap.put(slot, name);
    }

    // ------------------------------------------------------------------ список лута

    private void openLootList(Player p, String caseId) {
        Case c = plugin.getCaseManager().getCase(caseId);
        if (c == null) return;

        Inventory inv = Bukkit.createInventory(null, 54, "&8— Лут: " + Chat.strip(c.getDisplayName()));
        fillBorder(inv);

        EditSession s = new EditSession();
        s.caseId = c.getId();
        s.pending = Pending.NONE;

        List<LootEntry> loot = c.getLoot();
        int slot = 18;
        for (int i = 0; i < loot.size(); i++) {
            if (slot > 44) break;
            LootEntry e = loot.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("&7Тип: &f" + e.getType().name());
            lore.add("&7Шанс: &a" + e.getChance());
            lore.add("");
            lore.add("&cНажми, чтобы удалить");
            ItemStack icon = e.toItemStack();
            org.bukkit.inventory.meta.ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                List<String> ml = meta.getLore() != null ? meta.getLore() : new ArrayList<>();
                ml.addAll(lore);
                meta.setLore(ml);
                icon.setItemMeta(meta);
            }
            inv.setItem(slot, icon);
            s.slotMap.put(slot, String.valueOf(i));
            slot++;
        }
        if (loot.isEmpty()) {
            inv.setItem(22, GuiUtil.item(Material.BARRIER, "&cЛута пока нет",
                    "&7Добавьте через кнопку «Добавить лут»"));
        }

        setButton(inv, s, 49, Material.ARROW, "&cНазад", "&7К редактору кейса");

        sessions.put(p.getUniqueId(), s);
        p.openInventory(inv);
    }

    // ------------------------------------------------------------------ клики

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        EditSession s = sessions.get(p.getUniqueId());
        if (s == null) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null) return;
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;

        int slot = e.getRawSlot();
        String action = s.slotMap.get(slot);
        if (action == null) return;

        if (s.caseId == null) {
            // список кейсов: action = caseId
            openEditor(p, action);
            return;
        }

        // если мы в списке лута (slotMap содержит индексы)
        if (isIndex(action)) {
            // удаление лута
            int idx = Integer.parseInt(action);
            Case c = plugin.getCaseManager().getCase(s.caseId);
            if (c != null && idx >= 0 && idx < c.getLoot().size()) {
                c.getLoot().remove(idx);
                plugin.getCaseManager().saveAll();
                p.sendMessage(msg("&aЭлемент лута удалён."));
                openLootList(p, s.caseId);
            }
            return;
        }

        switch (action) {
            case "&cНазад":
                if (s.caseId != null && hasLootList(p)) {
                    openEditor(p, s.caseId);
                } else {
                    openList(p);
                }
                break;
            case "&aНазвание":
                prompt(p, s, Pending.SET_NAME, "Введите новое название кейса (поддерживаются &-цвета):");
                break;
            case "&aЦена":
                prompt(p, s, Pending.SET_PRICE, "Введите новую цену (число):");
                break;
            case "&aИконка":
                prompt(p, s, Pending.SET_ICON, "Введите материал иконки (например DIAMOND):");
                break;
            case "&aБлок":
                prompt(p, s, Pending.SET_BLOCK, "Введите материал блока (например ENDER_CHEST):");
                break;
            case "&aПраво":
                prompt(p, s, Pending.SET_PERM, "Введите право (или 'нет'):");
                break;
            case "&aДобавить лут":
                prompt(p, s, Pending.ADD_LOOT_TYPE, "Введите тип лута: ITEM / COMMAND / PERMISSION / MONEY");
                break;
            case "&aСписок лута":
                openLootList(p, s.caseId);
                break;
            case "&cУдалить кейс":
                plugin.getCaseManager().deleteCase(s.caseId);
                p.sendMessage(msg("&aКейс удалён."));
                sessions.remove(p.getUniqueId());
                p.closeInventory();
                openList(p);
                break;
            default:
                break;
        }
    }

    private boolean hasLootList(Player p) {
        EditSession s = sessions.get(p.getUniqueId());
        return s != null && s.caseId != null && s.slotMap.containsValue("&aСписок лута");
    }

    private boolean isIndex(String s) {
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void prompt(Player p, EditSession s, Pending pending, String text) {
        s.pending = pending;
        p.closeInventory();
        p.sendMessage(msg("&e" + text + " &7(напишите &fcancel &7для отмены)"));
    }

    // ------------------------------------------------------------------ чат-ввод

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        EditSession s = sessions.get(p.getUniqueId());
        if (s == null || s.pending == Pending.NONE) return;
        e.setCancelled(true);
        String input = e.getMessage().trim();
        if (input.equalsIgnoreCase("cancel")) {
            s.pending = Pending.NONE;
            Bukkit.getScheduler().runTask(plugin, () -> openEditor(p, s.caseId));
            return;
        }
        String finalInput = input;
        Bukkit.getScheduler().runTask(plugin, () -> handleInput(p, s, finalInput));
    }

    private void handleInput(Player p, EditSession s, String input) {
        Case c = plugin.getCaseManager().getCase(s.caseId);
        if (c == null) {
            sessions.remove(p.getUniqueId());
            return;
        }

        switch (s.pending) {
            case SET_NAME:
                c.setDisplayName(input);
                plugin.getCaseManager().saveAll();
                p.sendMessage(msg("&aНазвание обновлено."));
                s.pending = Pending.NONE;
                openEditor(p, c.getId());
                break;

            case SET_PRICE:
                try {
                    double price = Double.parseDouble(input.replace(',', '.'));
                    c.setPrice(price);
                    plugin.getCaseManager().saveAll();
                    p.sendMessage(msg("&aЦена обновлена: &e" + price));
                } catch (NumberFormatException ex) {
                    p.sendMessage(msg("&cНекорректное число."));
                }
                s.pending = Pending.NONE;
                openEditor(p, c.getId());
                break;

            case SET_ICON:
                Material icon = Material.matchMaterial(input);
                if (icon == null) {
                    p.sendMessage(msg("&cНеверный материал."));
                } else {
                    c.setIcon(icon);
                    plugin.getCaseManager().saveAll();
                    p.sendMessage(msg("&aИконка обновлена."));
                }
                s.pending = Pending.NONE;
                openEditor(p, c.getId());
                break;

            case SET_BLOCK:
                Material block = Material.matchMaterial(input);
                if (block == null || !block.isBlock()) {
                    p.sendMessage(msg("&cНеверный материал блока."));
                } else {
                    c.setBlockMaterial(block);
                    plugin.getCaseManager().saveAll();
                    p.sendMessage(msg("&aБлок обновлён."));
                }
                s.pending = Pending.NONE;
                openEditor(p, c.getId());
                break;

            case SET_PERM:
                if (input.equalsIgnoreCase("нет") || input.equalsIgnoreCase("none") || input.equalsIgnoreCase("-")) {
                    c.setRequiredPermission("");
                } else {
                    c.setRequiredPermission(input);
                }
                plugin.getCaseManager().saveAll();
                p.sendMessage(msg("&aПраво обновлено."));
                s.pending = Pending.NONE;
                openEditor(p, c.getId());
                break;

            case ADD_LOOT_TYPE:
                try {
                    s.addType = LootEntry.Type.valueOf(input.toUpperCase());
                    s.pending = Pending.ADD_LOOT_VALUE;
                    if (s.addType == LootEntry.Type.ITEM) {
                        p.sendMessage(msg("&eВведите материал предмета (например DIAMOND):"));
                    } else if (s.addType == LootEntry.Type.COMMAND) {
                        p.sendMessage(msg("&eВведите команду (например give %player% diamond 1):"));
                    } else if (s.addType == LootEntry.Type.PERMISSION) {
                        p.sendMessage(msg("&eВведите право или группу (формат: право или право|группа):"));
                    } else {
                        p.sendMessage(msg("&eВведите сумму денег (число):"));
                    }
                } catch (IllegalArgumentException ex) {
                    p.sendMessage(msg("&cНеверный тип. Допустимо: ITEM, COMMAND, PERMISSION, MONEY"));
                    s.pending = Pending.NONE;
                    openEditor(p, c.getId());
                }
                break;

            case ADD_LOOT_VALUE:
                s.addValue = input;
                s.pending = Pending.ADD_LOOT_CHANCE;
                p.sendMessage(msg("&eВведите шанс выпадения (число, вес):"));
                break;

            case ADD_LOOT_CHANCE:
                try {
                    double chance = Double.parseDouble(input.replace(',', '.'));
                    LootEntry entry = buildEntry(s.addType, s.addValue, chance);
                    if (entry == null) {
                        p.sendMessage(msg("&cНе удалось создать элемент лута. Проверьте данные."));
                    } else {
                        c.getLoot().add(entry);
                        plugin.getCaseManager().saveAll();
                        p.sendMessage(msg("&aЭлемент лута добавлен."));
                    }
                } catch (NumberFormatException ex) {
                    p.sendMessage(msg("&cНекорректное число."));
                }
                s.pending = Pending.NONE;
                openEditor(p, c.getId());
                break;

            default:
                break;
        }
    }

    private LootEntry buildEntry(LootEntry.Type type, String value, double chance) {
        LootEntry entry = new LootEntry();
        entry.setType(type);
        entry.setChance(Math.max(0, chance));
        if (type == LootEntry.Type.ITEM) {
            Material m = Material.matchMaterial(value);
            if (m == null) return null;
            entry.setMaterial(m);
            entry.setAmount(1);
        } else if (type == LootEntry.Type.COMMAND) {
            entry.setCommand(value);
        } else if (type == LootEntry.Type.PERMISSION) {
            if (value.contains("|")) {
                String[] parts = value.split("\\|", 2);
                entry.setPermission(parts[0].trim());
                entry.setGroup(parts[1].trim());
            } else {
                entry.setPermission(value.trim());
            }
        } else if (type == LootEntry.Type.MONEY) {
            try {
                entry.setMoney(Double.parseDouble(value.replace(',', '.')));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return entry;
    }
}
