/*
 * BedWars2023 - A bed wars mini-game.
 * Copyright (C) 2024 Tomas Keuper
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 * Contact e-mail: contact@fyreblox.com
 */

package com.tomkeuper.bedwars.support.vault;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.economy.IEconomy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.entity.Player;

public class WithEconomy implements IEconomy {

    private static net.milkbowl.vault.economy.Economy economy;

    @Override
    public boolean isEconomy() {
        return economy != null;
    }

    @Override
    public double getMoney(Player p) {
        if (economy == null || p == null) return 0;
        double bal = economy.getBalance(p);
        if (bal <= 0 && p.getWorld() != null) {
            double worldBal = economy.getBalance(p, p.getWorld().getName());
            if (worldBal > bal) bal = worldBal;
        }
        return bal;
    }

    @Override
    public void giveMoney(Player p, double money) {
        if (economy == null || p == null || money <= 0) return;
        EconomyResponse res = economy.depositPlayer(p, money);
        if (res == null || !res.transactionSuccess()) {
            res = economy.depositPlayer(p, p.getWorld().getName(), money);
        }
        if (res == null || !res.transactionSuccess()) {
            economy.depositPlayer(p.getName(), money);
        }
    }

    @Override
    public void buyAction(Player p, double cost) {
        withdraw(p, cost);
    }

    @SuppressWarnings("deprecation")
    public static boolean withdraw(Player p, double cost) {
        if (economy == null || p == null || cost <= 0) return false;
        EconomyResponse res = economy.withdrawPlayer(p, cost);
        if (res != null && res.transactionSuccess()) return true;

        if (p.getWorld() != null) {
            res = economy.withdrawPlayer(p, p.getWorld().getName(), cost);
            if (res != null && res.transactionSuccess()) return true;
        }

        res = economy.withdrawPlayer(p.getName(), cost);
        if (res != null && res.transactionSuccess()) return true;

        if (p.getWorld() != null) {
            res = economy.withdrawPlayer(p.getName(), p.getWorld().getName(), cost);
            if (res != null && res.transactionSuccess()) return true;
        }

        double floored = Math.floor(cost * 100.0) / 100.0;
        if (floored > 0 && floored < cost) {
            res = economy.withdrawPlayer(p, floored);
            if (res != null && res.transactionSuccess()) return true;
        }

        BedWars.plugin.getLogger().warning("Vault withdraw failed for " + p.getName() + " (amount=" + cost + "): "
                + (res != null ? res.errorMessage : "null response"));
        return false;
    }

    public static void setEconomy(net.milkbowl.vault.economy.Economy economy) {
        WithEconomy.economy = economy;
    }
}
