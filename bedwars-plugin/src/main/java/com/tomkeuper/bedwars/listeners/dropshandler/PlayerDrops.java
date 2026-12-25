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

package com.tomkeuper.bedwars.listeners.dropshandler;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.arena.team.ITeam;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.events.player.PlayerKillEvent;
import com.tomkeuper.bedwars.api.language.Messages;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.tomkeuper.bedwars.api.language.Language.getMsg;

public class PlayerDrops {

    private PlayerDrops() {
    }

    public static boolean isResource(Material type) {
        return type == Material.IRON_INGOT
                || type == Material.GOLD_INGOT
                || type == Material.DIAMOND
                || type == Material.EMERALD;
    }

    /**
     * Collects all items carried by the victim, including cursor and 2x2 inventory crafting grid items
     * so resources cannot be hidden there to avoid dropping on death.
     */
    private static List<ItemStack> collectAllVictimItems(Player victim, List<ItemStack> inventory) {
        List<ItemStack> all = new ArrayList<>();
        if (inventory != null) {
            for (ItemStack item : inventory) {
                if (item != null && item.getType() != Material.AIR) {
                    all.add(item);
                }
            }
        }
        if (victim != null) {
            ItemStack cursor = victim.getItemOnCursor();
            if (cursor != null && cursor.getType() != Material.AIR) {
                all.add(cursor.clone());
                victim.setItemOnCursor(null);
            }
            if (victim.getOpenInventory() != null) {
                Inventory top = victim.getOpenInventory().getTopInventory();
                if (top != null && top.getType() == InventoryType.CRAFTING) {
                    // Slot 0 is the crafting result; slots 1..4 are the 2x2 input slots
                    for (int slot = 1; slot < top.getSize(); slot++) {
                        ItemStack craftItem = top.getItem(slot);
                        if (craftItem != null && craftItem.getType() != Material.AIR) {
                            all.add(craftItem.clone());
                            top.setItem(slot, null);
                        }
                    }
                }
            }
        }
        return all;
    }

    /**
     * if bedWars should handle drops behavior.
     *
     * @return true if event drops must be cleared.
     */
    public static boolean handlePlayerDrops(IArena arena, Player victim, Player killer, ITeam victimsTeam, ITeam killersTeam, PlayerKillEvent.PlayerKillCause cause, List<ItemStack> inventory) {
        BedWars.debug("PlayerDrops - Handling player drops for victim: " + victim.getName() + ", killer: " + (killer != null ? killer.getName() : "null") + ", cause: " + cause);
        if (arena.getConfig().getBoolean(ConfigPath.ARENA_NORMAL_DEATH_DROPS)) {
            BedWars.debug("PlayerDrops - Normal death drops enabled, skipping custom drop handling.");
            return false;
        }

        List<ItemStack> allItems = collectAllVictimItems(victim, inventory);

        // On final kill (even without a player killer), drop ender chest contents at victim's team generator
        if ((cause != null && cause.isFinalKill()) || (victimsTeam != null && victimsTeam.isBedDestroyed())) {
            if (victimsTeam != null) {
                BedWars.debug("PlayerDrops - Final kill, dropping ender chest items at team generator.");
                Vector killDropsLocation = victimsTeam.getKillDropsLocation();
                Location dropsLocation = new Location(victim.getWorld(), killDropsLocation.getBlockX(), killDropsLocation.getY(), killDropsLocation.getZ());
                for (ItemStack item : victim.getEnderChest().getContents()) {
                    if (item != null && item.getType() != Material.AIR) {
                        victim.getWorld().dropItemNaturally(dropsLocation, item.clone());
                    }
                }
                victim.getEnderChest().clear();
            }
        }

        boolean hasEligibleKiller = killer != null
                && !killer.equals(victim)
                && (cause == null || !cause.isDespawnable())
                && (victimsTeam == null || !victimsTeam.equals(killersTeam))
                && arena.isPlayer(killer)
                && !arena.isReSpawning(killer);

        if (hasEligibleKiller) {
            // Hypixel style: transfer Iron, Gold, Diamonds, and Emeralds directly to the killer for BOTH regular and final kills
            BedWars.debug("PlayerDrops - Transferring victim's resources to killer: " + killer.getName());
            Map<Material, Integer> materialDrops = new HashMap<>();
            for (ItemStack i : allItems) {
                if (i == null || i.getType() == Material.AIR) continue;
                if (isResource(i.getType())) {
                    Map<Integer, ItemStack> leftovers = killer.getInventory().addItem(i.clone());
                    for (ItemStack overflow : leftovers.values()) {
                        if (overflow != null && overflow.getType() != Material.AIR) {
                            killer.getWorld().dropItemNaturally(killer.getLocation(), overflow);
                        }
                    }
                    materialDrops.merge(i.getType(), i.getAmount(), Integer::sum);
                }
            }

            // Send reward messages to killer
            for (Map.Entry<Material, Integer> entry : materialDrops.entrySet()) {
                String msg = "";
                int amount = entry.getValue();
                switch (entry.getKey()) {
                    case DIAMOND:
                        msg = getMsg(killer, Messages.PLAYER_DIE_REWARD_DIAMOND).replace("%bw_meaning%", amount == 1 ?
                                getMsg(killer, Messages.MEANING_DIAMOND_SINGULAR) : getMsg(killer, Messages.MEANING_DIAMOND_PLURAL));
                        break;
                    case EMERALD:
                        msg = getMsg(killer, Messages.PLAYER_DIE_REWARD_EMERALD).replace("%bw_meaning%", amount == 1 ?
                                getMsg(killer, Messages.MEANING_EMERALD_SINGULAR) : getMsg(killer, Messages.MEANING_EMERALD_PLURAL));
                        break;
                    case IRON_INGOT:
                        msg = getMsg(killer, Messages.PLAYER_DIE_REWARD_IRON).replace("%bw_meaning%", amount == 1 ?
                                getMsg(killer, Messages.MEANING_IRON_SINGULAR) : getMsg(killer, Messages.MEANING_IRON_PLURAL));
                        break;
                    case GOLD_INGOT:
                        msg = getMsg(killer, Messages.PLAYER_DIE_REWARD_GOLD).replace("%bw_meaning%", amount == 1 ?
                                getMsg(killer, Messages.MEANING_GOLD_SINGULAR) : getMsg(killer, Messages.MEANING_GOLD_PLURAL));
                        break;
                }
                if (!msg.isEmpty()) {
                    killer.sendMessage(msg.replace("%bw_amount%", String.valueOf(amount)));
                }
            }
            return true;
        }

        // No eligible player killer (mob/golem/silverfish/fall/explosion/pvp-logout/killer respawning):
        // drop Iron, Gold, Diamonds, and Emeralds naturally on the ground if victim died above the void
        boolean isVoidDeath = cause == PlayerKillEvent.PlayerKillCause.VOID
                || cause == PlayerKillEvent.PlayerKillCause.VOID_FINAL_KILL
                || victim.getLocation().getBlockY() <= arena.getYKillHeight();
        if (!isVoidDeath) {
            BedWars.debug("PlayerDrops - Dropping victim's resources on the ground at death location.");
            dropItems(victim, allItems);
        }
        return true;
    }

    private static void dropItems(Player player, List<ItemStack> inventory) {
        if (player == null || player.getWorld() == null) return;
        for (ItemStack i : inventory) {
            if (i == null || i.getType() == Material.AIR) continue;
            if (isResource(i.getType())) {
                player.getWorld().dropItemNaturally(player.getLocation(), i.clone());
            }
        }
    }
}
