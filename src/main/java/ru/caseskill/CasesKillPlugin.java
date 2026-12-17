package ru.caseskill;

import org.bukkit.plugin.java.JavaPlugin;
import ru.caseskill.cases.CaseManager;
import ru.caseskill.command.CaseCommand;
import ru.caseskill.data.PlayerDataManager;
import ru.caseskill.economy.EconomyBridge;
import ru.caseskill.gui.EditManager;
import ru.caseskill.gui.MenuManager;
import ru.caseskill.listener.BlockListener;
import ru.caseskill.perm.PermsBridge;

public final class CasesKillPlugin extends JavaPlugin {

    private static CasesKillPlugin instance;

    private CaseManager caseManager;
    private PlayerDataManager playerDataManager;
    private MenuManager menuManager;
    private EditManager editManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.caseManager = new CaseManager(this);
        this.playerDataManager = new PlayerDataManager(this);
        this.menuManager = new MenuManager(this);
        this.editManager = new EditManager(this);

        EconomyBridge.init(this);
        PermsBridge.init(this);

        CaseCommand command = new CaseCommand(this);
        getCommand("case").setExecutor(command);
        getCommand("case").setTabCompleter(command);

        getServer().getPluginManager().registerEvents(new BlockListener(this), this);
        getServer().getPluginManager().registerEvents(menuManager, this);
        getServer().getPluginManager().registerEvents(editManager, this);

        getLogger().info("CasesKill включён. Кейсов загружено: " + caseManager.getCases().size());
    }

    @Override
    public void onDisable() {
        if (menuManager != null) {
            menuManager.shutdown();
        }
        if (caseManager != null) {
            caseManager.saveAll();
        }
        if (playerDataManager != null) {
            playerDataManager.saveAll();
        }
    }

    public static CasesKillPlugin get() {
        return instance;
    }

    public CaseManager getCaseManager() {
        return caseManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public MenuManager getMenuManager() {
        return menuManager;
    }

    public EditManager getEditManager() {
        return editManager;
    }
}
