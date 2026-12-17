package ru.caseskill.economy;

import org.bukkit.entity.Player;
import ru.caseskill.CasesKillPlugin;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Мост к Lumieconomy (soft-depend). Все обращения к API Lumieconomy
 * изолированы в этом классе и выполняются через отражение, поэтому
 * плагин корректно загружается и без Lumieconomy.
 */
public final class EconomyBridge {

    private static boolean available = false;
    private static Object api;
    private static Object currencyEnum;
    private static Object resultOK;

    private static Method mGetBalance;
    private static Method mHas;
    private static Method mTake;
    private static Method mAdd;
    private static Method mEnsure;

    private EconomyBridge() {
    }

    public static void init(CasesKillPlugin plugin) {
        available = plugin.getServer().getPluginManager().getPlugin("Lumieconomy") != null;
        if (!available) {
            plugin.getLogger().warning("Lumieconomy не найден — покупка кейсов за валюту отключена.");
            return;
        }

        String currencyName = "COINS";
        String cfgCurrency = plugin.getConfig().getString("settings.currency", "coins");
        if ("don".equalsIgnoreCase(cfgCurrency)) {
            currencyName = "DON";
        }

        try {
            Class<?> apiClass = Class.forName("ru.lumi.economy.EconomyAPI");
            Method getInstance = apiClass.getMethod("getInstance");
            api = getInstance.invoke(null);

            Class<?> currencyClass = Class.forName("ru.lumi.economy.Currency");
            currencyEnum = Enum.valueOf((Class<? extends Enum>) currencyClass, currencyName);

            Class<?> resultClass = Class.forName("ru.lumi.economy.Result");
            resultOK = Enum.valueOf((Class<? extends Enum>) resultClass, "OK");

            mGetBalance = apiClass.getMethod("getBalance", currencyClass, UUID.class);
            mHas = apiClass.getMethod("has", currencyClass, UUID.class, long.class);
            mTake = apiClass.getMethod("take", currencyClass, UUID.class, long.class, String.class);
            mAdd = apiClass.getMethod("add", currencyClass, UUID.class, long.class, String.class);
            mEnsure = apiClass.getMethod("ensureAccount", UUID.class, String.class, long.class, long.class);
        } catch (Exception e) {
            available = false;
            plugin.getLogger().severe("Ошибка подключения к Lumieconomy: " + e.getMessage());
        }
    }

    public static boolean isEnabled() {
        return available;
    }

    private static void ensure(Player p) {
        if (mEnsure == null || api == null) return;
        try {
            mEnsure.invoke(api, p.getUniqueId(), p.getName(), 0L, 0L);
        } catch (Exception ignored) {
        }
    }

    public static long getBalance(Player p) {
        if (!available || api == null) return 0L;
        ensure(p);
        try {
            return (Long) mGetBalance.invoke(api, currencyEnum, p.getUniqueId());
        } catch (Exception e) {
            return 0L;
        }
    }

    public static boolean has(Player p, double amount) {
        if (!available || api == null) return false;
        ensure(p);
        try {
            return (Boolean) mHas.invoke(api, currencyEnum, p.getUniqueId(), (long) amount);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean take(Player p, double amount) {
        if (!available || api == null) return false;
        ensure(p);
        try {
            Object r = mTake.invoke(api, currencyEnum, p.getUniqueId(), (long) amount, "CasesKill: покупка кейса");
            return r == resultOK;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean add(Player p, double amount) {
        if (!available || api == null) return false;
        ensure(p);
        try {
            Object r = mAdd.invoke(api, currencyEnum, p.getUniqueId(), (long) amount, "CasesKill: награда из кейса");
            return r == resultOK;
        } catch (Exception e) {
            return false;
        }
    }
}
