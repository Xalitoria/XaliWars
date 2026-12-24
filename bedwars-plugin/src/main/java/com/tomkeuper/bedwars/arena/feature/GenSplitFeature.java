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

package com.tomkeuper.bedwars.arena.feature;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.arena.team.ITeam;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.events.player.PlayerGeneratorCollectEvent;
import com.tomkeuper.bedwars.arena.Arena;
import com.tomkeuper.bedwars.configuration.Sounds;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class GenSplitFeature implements Listener {
    private static GenSplitFeature instance;

    public GenSplitFeature() {
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
    }

    public static void init() {
        if (BedWars.config.getBoolean(ConfigPath.GENERAL_CONFIGURATION_PERFORMANCE_GENERATOR_SPLIT))
            if (instance == null) instance = new GenSplitFeature();
    }


    @EventHandler
    public void onIslandGenPickup(PlayerGeneratorCollectEvent e) {
        if (e.isCancelled() || e.getAmount() <= 0) return;
        Material type = e.getItemStack().getType();
        if (type != Material.IRON_INGOT && type != Material.GOLD_INGOT) return;

        Player p = e.getPlayer();
        IArena arena = e.getArena() != null ? e.getArena() : Arena.getArenaByPlayer(p);
        if (arena == null) return;

        ITeam team = arena.getTeam(p);
        if (team == null) return;

        double splitRange = arena.getConfig().getDouble(ConfigPath.ARENA_GENERATOR_SPLIT_RANGE);
        Location center = (e.getItem() != null && e.getItem().getLocation() != null)
                ? e.getItem().getLocation()
                : p.getLocation();

        for (Player teammate : team.getMembers()) {
            if (teammate == null || teammate.getUniqueId().equals(p.getUniqueId())) continue;
            if (!teammate.isOnline() || teammate.isDead()) continue;
            if (!arena.isPlayer(teammate) || arena.isSpectator(teammate) || arena.isReSpawning(teammate)) continue;
            if (BedWars.getAPI().getAFKUtil().isPlayerAFK(teammate)) continue;

            Location tl = teammate.getLocation();
            if (tl.getWorld() == null || !tl.getWorld().equals(center.getWorld())) continue;
            if (Math.abs(tl.getX() - center.getX()) > splitRange
                    || Math.abs(tl.getY() - center.getY()) > splitRange
                    || Math.abs(tl.getZ() - center.getZ()) > splitRange) {
                continue;
            }

            ItemStack item = new ItemStack(type, e.getAmount());
            Map<Integer, ItemStack> leftover = teammate.getInventory().addItem(item);
            int notAdded = leftover.values().stream().mapToInt(ItemStack::getAmount).sum();
            if (notAdded < e.getAmount()) {
                Sounds.playSound("gen-split-pickup", teammate);
            }
        }
    }
}
