package ru.caseskill.command;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.caseskill.CasesKillPlugin;
import ru.caseskill.cases.Case;
import ru.caseskill.util.Chat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CaseCommand implements CommandExecutor, TabCompleter {

    private final CasesKillPlugin plugin;

    public CaseCommand(CasesKillPlugin plugin) {
        this.plugin = plugin;
    }

    private String msg(String s) {
        return Chat.color(plugin.getConfig().getString("settings.prefix", "&8[&4Skill&fBest&8] &7") + s);
    }

    private boolean noPerm(Player p) {
        p.sendMessage(msg("&cНедостаточно прав."));
        return true;
    }

    private String usage() {
        return Chat.color("&8/&fcase &7[list|give|take|create|delete|setblock|edit]");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Команда доступна только игрокам.");
            return true;
        }

        if (args.length == 0) {
            if (!p.hasPermission("caseskill.admin")) return noPerm(p);
            plugin.getMenuManager().openMain(p);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "list":
                return cmdList(p, args);
            case "give":
                return cmdGive(p, args);
            case "take":
                return cmdTake(p, args);
            case "create":
                return cmdCreate(p, args);
            case "delete":
                return cmdDelete(p, args);
            case "setblock":
                return cmdSetblock(p, args);
            case "edit":
                return cmdEdit(p, args);
            default:
                p.sendMessage(usage());
                return true;
        }
    }

    private boolean requireAdmin(Player p) {
        return p.hasPermission("caseskill.admin") || noPerm(p);
    }

    private boolean cmdList(Player p, String[] args) {
        if (!requireAdmin(p)) return true;
        if (args.length == 1) {
            List<Case> cases = plugin.getCaseManager().getCases();
            if (cases.isEmpty()) {
                p.sendMessage(msg("&cКейсов пока нет."));
                return true;
            }
            p.sendMessage(Chat.color("&8— &4Skill&fBest &8— &7Кейсы:"));
            for (Case c : cases) {
                p.sendMessage(Chat.color(" &7• &f" + c.getId() + " &8(" + c.getDisplayName() + "&8) &7— &e" + c.getPrice()));
            }
            return true;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            p.sendMessage(msg("&cИгрок не в сети: &f" + args[1]));
            return true;
        }
        UUID uuid = target.getUniqueId();
        List<Case> cases = plugin.getCaseManager().getCases();
        p.sendMessage(Chat.color("&8— &4Skill&fBest &8— &7Кейсы игрока &f" + target.getName() + ":"));
        boolean any = false;
        for (Case c : cases) {
            int count = plugin.getPlayerDataManager().getCount(uuid, c.getId());
            if (count > 0) {
                any = true;
                p.sendMessage(Chat.color(" &7• &f" + c.getId() + " &7— &a" + count + " шт."));
            }
        }
        if (!any) {
            p.sendMessage(msg("&7У игрока нет кейсов."));
        }
        return true;
    }

    private boolean cmdGive(Player p, String[] args) {
        if (!requireAdmin(p)) return true;
        if (args.length < 3) {
            p.sendMessage(Chat.color("&8Использование: &f/case give <ник> <кейс> [кол-во]"));
            return true;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            p.sendMessage(msg("&cИгрок не в сети: &f" + args[1]));
            return true;
        }
        int amount = 1;
        String caseId;
        if (args.length >= 4 && isInt(args[args.length - 1])) {
            amount = Integer.parseInt(args[args.length - 1]);
            caseId = join(args, 2, args.length - 1);
        } else {
            caseId = join(args, 2, args.length);
        }
        Case c = plugin.getCaseManager().getCase(caseId);
        if (c == null) {
            p.sendMessage(msg("&cКейс не найден: &f" + caseId));
            return true;
        }
        plugin.getPlayerDataManager().add(target.getUniqueId(), c.getId(), amount);
        p.sendMessage(msg("&aВыдали &f" + amount + " &aшт. кейса &f" + c.getId() + " &aигроку &f" + target.getName() + "."));
        target.sendMessage(msg("&aВы получили &f" + amount + " &aшт. кейса &f" + c.getId() + "."));
        return true;
    }

    private boolean cmdTake(Player p, String[] args) {
        if (!requireAdmin(p)) return true;
        if (args.length < 3) {
            p.sendMessage(Chat.color("&8Использование: &f/case take <ник> <кейс> [кол-во]"));
            return true;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            p.sendMessage(msg("&cИгрок не в сети: &f" + args[1]));
            return true;
        }
        int amount = 1;
        String caseId;
        if (args.length >= 4 && isInt(args[args.length - 1])) {
            amount = Integer.parseInt(args[args.length - 1]);
            caseId = join(args, 2, args.length - 1);
        } else {
            caseId = join(args, 2, args.length);
        }
        Case c = plugin.getCaseManager().getCase(caseId);
        if (c == null) {
            p.sendMessage(msg("&cКейс не найден: &f" + caseId));
            return true;
        }
        if (!plugin.getPlayerDataManager().remove(target.getUniqueId(), c.getId(), amount)) {
            p.sendMessage(msg("&cУ игрока недостаточно кейсов."));
            return true;
        }
        p.sendMessage(msg("&aЗабрали &f" + amount + " &aшт. кейса &f" + c.getId() + " &aу игрока &f" + target.getName() + "."));
        return true;
    }

    private boolean cmdCreate(Player p, String[] args) {
        if (!requireAdmin(p)) return true;
        if (args.length < 2) {
            p.sendMessage(Chat.color("&8Использование: &f/case create <название>"));
            return true;
        }
        String id = join(args, 1, args.length);
        if (id.isEmpty()) {
            p.sendMessage(msg("&cНазвание не может быть пустым."));
            return true;
        }
        if (plugin.getCaseManager().exists(id)) {
            p.sendMessage(msg("&cКейс с таким названием уже существует."));
            return true;
        }
        Case c = plugin.getCaseManager().createCase(id);
        p.sendMessage(msg("&aКейс создан: &f" + c.getId() + " &8(" + c.getDisplayName() + "&8)"));
        p.sendMessage(msg("&7Настройте его через &f/case edit &7или привяжите блок: &f/case setblock " + c.getId()));
        return true;
    }

    private boolean cmdDelete(Player p, String[] args) {
        if (!requireAdmin(p)) return true;
        if (args.length < 2) {
            p.sendMessage(Chat.color("&8Использование: &f/case delete <название>"));
            return true;
        }
        String id = join(args, 1, args.length);
        if (plugin.getCaseManager().deleteCase(id)) {
            p.sendMessage(msg("&aКейс удалён: &f" + id));
        } else {
            p.sendMessage(msg("&cКейс не найден: &f" + id));
        }
        return true;
    }

    private boolean cmdSetblock(Player p, String[] args) {
        if (!requireAdmin(p)) return true;
        if (args.length < 2) {
            p.sendMessage(Chat.color("&8Использование: &f/case setblock <название>"));
            return true;
        }
        String id = join(args, 1, args.length);
        Case c = plugin.getCaseManager().getCase(id);
        if (c == null) {
            p.sendMessage(msg("&cКейс не найден: &f" + id));
            return true;
        }
        Block target = p.getTargetBlockExact(5);
        if (target == null || target.getType() == Material.AIR) {
            p.sendMessage(msg("&cСмотрите на блок, который хотите привязать."));
            return true;
        }
        plugin.getCaseManager().bindBlock(target.getLocation(), c.getId());
        p.sendMessage(msg("&aБлок &f" + target.getType().name() + " &aпривязан к кейсу &f" + c.getId() + "."));
        return true;
    }

    private boolean cmdEdit(Player p, String[] args) {
        if (!requireAdmin(p)) return true;
        plugin.getEditManager().openList(p);
        return true;
    }

    // ------------------------------------------------------------------ утилиты

    private static boolean isInt(String s) {
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String join(String[] args, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (i > from) sb.append(' ');
            sb.append(args[i]);
        }
        return sb.toString().trim();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : new String[]{"list", "give", "take", "create", "delete", "setblock", "edit"}) {
                if (s.startsWith(args[0].toLowerCase())) out.add(s);
            }
            return out;
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("take")) {
                for (Player pl : Bukkit.getOnlinePlayers()) {
                    if (pl.getName().toLowerCase().startsWith(args[1].toLowerCase())) out.add(pl.getName());
                }
                return out;
            }
            for (Case c : plugin.getCaseManager().getCases()) {
                if (c.getId().toLowerCase().startsWith(args[1].toLowerCase())) out.add(c.getId());
            }
            return out;
        }
        if ((args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("take")) && args.length == 3) {
            for (Case c : plugin.getCaseManager().getCases()) {
                if (c.getId().toLowerCase().startsWith(args[2].toLowerCase())) out.add(c.getId());
            }
            return out;
        }
        return out;
    }
}
