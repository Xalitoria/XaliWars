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

package com.tomkeuper.bedwars.commands.bedwars.subcmds.regular;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.command.ParentCommand;
import com.tomkeuper.bedwars.api.command.SubCommand;
import com.tomkeuper.bedwars.api.events.player.PlayerStatChangeEvent;
import com.tomkeuper.bedwars.api.stats.IPlayerStats;
import com.tomkeuper.bedwars.arena.SetupSession;
import com.tomkeuper.bedwars.commands.bedwars.MainCommand;
import com.tomkeuper.bedwars.cosmetics.WoodCosmeticManager;
import com.tomkeuper.bedwars.levels.internal.PlayerLevel;
import com.tomkeuper.bedwars.listeners.chat.ChatFormatting;
import com.tomkeuper.bedwars.stats.StatsHistory;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.*;

public class CmdResetStats extends SubCommand {

    public static final String PERMISSION = "bw.resetstats";

    public CmdResetStats(ParentCommand parent, String name) {
        super(parent, name);
        setPriority(17);
        setPermission(PERMISSION);
        showInList(true);
        setDisplayInfo(MainCommand.createTC(
                "§6 ▪ §7/" + MainCommand.getInstance().getName() + " " + getSubCommandName() + " <1h|12h|24h|all>",
                "/" + getParent().getName() + " " + getSubCommandName() + " ",
                "§fClear your BedWars stats for the last 1h, 12h, 24h, or all time."
        ));
    }

    @Override
    public boolean execute(String[] args, CommandSender s) {
        if (s instanceof ConsoleCommandSender) {
            BedWars.plugin.adventure().sender(s).sendMessage(
                    ChatFormatting.parseLegacyMini("&cThis command can only be used by a player.")
            );
            return true;
        }

        Player p = (Player) s;
        if (args.length < 1) {
            sendUsage(p);
            return true;
        }

        String arg = args[0].toLowerCase(Locale.ROOT);
        long hours;
        String label;
        switch (arg) {
            case "1h":
            case "1hr":
            case "1hour":
            case "1hours":
                hours = 1;
                label = "1 hour";
                break;
            case "12h":
            case "12hr":
            case "12hrs":
            case "12hour":
            case "12hours":
                hours = 12;
                label = "12 hours";
                break;
            case "24h":
            case "24hr":
            case "24hrs":
            case "24hour":
            case "24hours":
                hours = 24;
                label = "24 hours";
                break;
            case "all":
            case "alltime":
            case "all-time":
            case "all_time":
                hours = -1;
                label = "all time";
                break;
            default:
                sendUsage(p);
                return true;
        }

        UUID uuid = p.getUniqueId();
        IPlayerStats stats = BedWars.getStatsManager().getUnsafe(uuid);
        if (stats == null) {
            stats = BedWars.getRemoteDatabase().fetchStats(uuid);
            stats.setName(p.getName());
            BedWars.getStatsManager().put(uuid, stats);
        }

        Instant now = Instant.now();
        if (hours == -1) {
            stats.setWins(0);
            stats.setKills(0);
            stats.setFinalKills(0);
            stats.setLosses(0);
            stats.setDeaths(0);
            stats.setFinalDeaths(0);
            stats.setBedsDestroyed(0);
            stats.setGamesPlayed(0);
            stats.setFirstPlay(now);
            stats.setLastPlay(now);
            StatsHistory.clearAll(uuid);
            PlayerLevel.getLevelByPlayer(uuid).reset();
            int skinsRemoved = WoodCosmeticManager.resetAll(uuid);
            boolean coinsCleared = false;
            double removedCoinsAmount = 0;
            if (BedWars.getEconomy().isEconomy()) {
                double balance = BedWars.getEconomy().getMoney(p);
                if (balance > 0) {
                    BedWars.getEconomy().buyAction(p, balance);
                    double after = BedWars.getEconomy().getMoney(p);
                    if (after > 0.009) {
                        BedWars.getEconomy().buyAction(p, after);
                        after = BedWars.getEconomy().getMoney(p);
                    }
                    removedCoinsAmount = Math.max(0, balance - after);
                    coinsCleared = after <= 0.009;
                } else {
                    coinsCleared = true;
                }
            }

            IPlayerStats toSave = stats;
            Bukkit.getScheduler().runTaskAsynchronously(BedWars.plugin, () -> BedWars.getRemoteDatabase().saveStats(toSave));

            List<String> details = new ArrayList<>();
            if (removedCoinsAmount > 0) details.add("Coins: -" + (long) Math.round(removedCoinsAmount));
            if (skinsRemoved > 0) details.add("Shop items: -" + skinsRemoved);
            String detailSuffix = details.isEmpty() ? "" : " &7(" + String.join(", ", details) + ")";

            if (!BedWars.getEconomy().isEconomy()) {
                BedWars.plugin.adventure().player(p).sendMessage(
                        ChatFormatting.parseLegacyMini("&aCleared all of your BedWars stats, level, XP, and shop unlocks (all time)!" + detailSuffix + " &7(No Vault economy hooked)")
                );
            } else if (!coinsCleared) {
                BedWars.plugin.adventure().player(p).sendMessage(
                        ChatFormatting.parseLegacyMini("&aCleared stats, level, XP, and shop unlocks (all time)," + detailSuffix + " &cbut your economy plugin refused to withdraw coins &7(check console).")
                );
            } else {
                BedWars.plugin.adventure().player(p).sendMessage(
                        ChatFormatting.parseLegacyMini("&aCleared all of your BedWars stats, level, XP, coins, and shop unlocks (all time)!" + detailSuffix)
                );
            }
            return true;
        }

        Map<PlayerStatChangeEvent.StatType, Integer> removed = StatsHistory.clearSince(uuid, hours);
        int xpRemoved = StatsHistory.clearXpSince(uuid, hours);
        int coinsRemoved = StatsHistory.clearCoinsSince(uuid, hours);
        Set<String> cosmeticsRemovedIds = StatsHistory.clearCosmeticsSince(uuid, hours);
        int skinsRemoved = WoodCosmeticManager.revokeSkins(uuid, cosmeticsRemovedIds);
        if (removed.isEmpty() && xpRemoved <= 0 && coinsRemoved <= 0 && skinsRemoved <= 0) {
            BedWars.plugin.adventure().player(p).sendMessage(
                    ChatFormatting.parseLegacyMini("&eNo stats, XP, coins, or shop unlocks were recorded in the last " + label + " to clear.")
            );
            return true;
        }

        List<String> summary = new ArrayList<>();
        int wins = removed.getOrDefault(PlayerStatChangeEvent.StatType.WINS, 0);
        if (wins > 0) {
            stats.setWins(Math.max(0, stats.getWins() - wins));
            summary.add("Wins: -" + wins);
        }
        int kills = removed.getOrDefault(PlayerStatChangeEvent.StatType.KILLS, 0);
        if (kills > 0) {
            stats.setKills(Math.max(0, stats.getKills() - kills));
            summary.add("Kills: -" + kills);
        }
        int finalKills = removed.getOrDefault(PlayerStatChangeEvent.StatType.FINAL_KILLS, 0);
        if (finalKills > 0) {
            stats.setFinalKills(Math.max(0, stats.getFinalKills() - finalKills));
            summary.add("Final Kills: -" + finalKills);
        }
        int losses = removed.getOrDefault(PlayerStatChangeEvent.StatType.LOSSES, 0);
        if (losses > 0) {
            stats.setLosses(Math.max(0, stats.getLosses() - losses));
            summary.add("Losses: -" + losses);
        }
        int deaths = removed.getOrDefault(PlayerStatChangeEvent.StatType.DEATHS, 0);
        if (deaths > 0) {
            stats.setDeaths(Math.max(0, stats.getDeaths() - deaths));
            summary.add("Deaths: -" + deaths);
        }
        int finalDeaths = removed.getOrDefault(PlayerStatChangeEvent.StatType.FINAL_DEATHS, 0);
        if (finalDeaths > 0) {
            stats.setFinalDeaths(Math.max(0, stats.getFinalDeaths() - finalDeaths));
            summary.add("Final Deaths: -" + finalDeaths);
        }
        int beds = removed.getOrDefault(PlayerStatChangeEvent.StatType.BEDS_DESTROYED, 0);
        if (beds > 0) {
            stats.setBedsDestroyed(Math.max(0, stats.getBedsDestroyed() - beds));
            summary.add("Beds: -" + beds);
        }
        int games = removed.getOrDefault(PlayerStatChangeEvent.StatType.GAMES_PLAYED, 0);
        if (games > 0) {
            stats.setGamesPlayed(Math.max(0, stats.getGamesPlayed() - games));
            summary.add("Games: -" + games);
        }
        if (xpRemoved > 0) {
            PlayerLevel.getLevelByPlayer(uuid).removeXp(xpRemoved);
            summary.add("XP: -" + xpRemoved);
        }
        if (coinsRemoved > 0 && BedWars.getEconomy().isEconomy()) {
            double currentBalance = BedWars.getEconomy().getMoney(p);
            double toTake = Math.min(currentBalance, coinsRemoved);
            if (toTake > 0) {
                BedWars.getEconomy().buyAction(p, toTake);
            }
            summary.add("Coins: -" + coinsRemoved);
        }
        if (skinsRemoved > 0) {
            summary.add("Shop items: -" + skinsRemoved);
        }

        if (stats.getFirstPlay() == null) stats.setFirstPlay(now);
        if (stats.getLastPlay() == null) stats.setLastPlay(now);

        IPlayerStats toSave = stats;
        Bukkit.getScheduler().runTaskAsynchronously(BedWars.plugin, () -> BedWars.getRemoteDatabase().saveStats(toSave));

        BedWars.plugin.adventure().player(p).sendMessage(
                ChatFormatting.parseLegacyMini("&aCleared your BedWars stats from the last " + label + "! &7(" + String.join(", ", summary) + ")")
        );
        return true;
    }

    private void sendUsage(Player p) {
        BedWars.plugin.adventure().player(p).sendMessage(
                ChatFormatting.parseLegacyMini("&cUsage: &e/" + getParent().getName() + " " + getSubCommandName() + " <1h|12h|24h|all>")
        );
    }

    @Override
    public List<String> getTabComplete() {
        return Arrays.asList("1h", "12h", "24h", "all");
    }

    @Override
    public boolean canSee(CommandSender s, com.tomkeuper.bedwars.api.BedWars api) {
        if (s instanceof ConsoleCommandSender) return false;
        Player p = (Player) s;
        if (SetupSession.isInSetupSession(p.getUniqueId())) return false;
        return hasPermission(s);
    }
}
