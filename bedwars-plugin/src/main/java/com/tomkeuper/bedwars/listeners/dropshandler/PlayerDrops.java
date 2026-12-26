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
import com.tomkeuper.bedwars.listeners.chat.ChatFormatting;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.EnumMap;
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
     * Collects all resource counts carried by the victim from event drops (falling back to live
     * player inventory if event drops were empty/cleared), plus cursor and 2x2 inventory crafting grid,
     * and clears those resource items from the victim so nothing can be hidden or duplicated.
     */
    private static Map<Material, Integer> collectAllVictimResources(Player victim, List<ItemStack> inventory) {
        Map<Material, Integer> resources = new EnumMap<>(Material.class);
        boolean foundResourcesInDrops = false;
        if (inventory != null) {
            for (ItemStack item : inventory) {
                if (item != null && item.getType() != Material.AIR && isResource(item.getType())) {
                    resources.merge(item.getType(), item.getAmount(), Integer::sum);
                    foundResourcesInDrops = true;
                }
            }
        }
        if (victim != null) {
            // Fallback: if e.getDrops() was empty or stripped (e.g. keepInventory or another plugin),
            // read directly from the victim's live inventory
            if (!foundResourcesInDrops) {
                ItemStack[] contents = victim.getInventory().getContents();
                for (int slot = 0; slot < contents.length; slot++) {
                    ItemStack item = contents[slot];
                    if (item != null && item.getType() != Material.AIR && isResource(item.getType())) {
                        resources.merge(item.getType(), item.getAmount(), Integer::sum);
                        victim.getInventory().setItem(slot, null);
                    }
                }
            } else {
                // Ensure transferred resources are also cleared from victim's inventory
                ItemStack[] contents = victim.getInventory().getContents();
                for (int slot = 0; slot < contents.length; slot++) {
                    ItemStack item = contents[slot];
                    if (item != null && item.getType() != Material.AIR && isResource(item.getType())) {
                        victim.getInventory().setItem(slot, null);
                    }
                }
            }

            // Always include cursor item (never part of getContents())
            ItemStack cursor = victim.getItemOnCursor();
            if (cursor != null && cursor.getType() != Material.AIR) {
                if (isResource(cursor.getType())) {
                    resources.merge(cursor.getType(), cursor.getAmount(), Integer::sum);
                }
                victim.setItemOnCursor(null);
            }

            // Always include 2x2 inventory crafting grid slots (never part of getContents())
            if (victim.getOpenInventory() != null) {
                Inventory top = victim.getOpenInventory().getTopInventory();
                if (top != null && top.getType() == InventoryType.CRAFTING) {
                    // Slot 0 is the crafting result; slots 1..4 are the 2x2 input slots
                    for (int slot = 1; slot < top.getSize(); slot++) {
                        ItemStack craftItem = top.getItem(slot);
                        if (craftItem != null && craftItem.getType() != Material.AIR) {
                            if (isResource(craftItem.getType())) {
                                resources.merge(craftItem.getType(), craftItem.getAmount(), Integer::sum);
                            }
                            top.setItem(slot, null);
                        }
                    }
                }
            }
        }
        return resources;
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

        Map<Material, Integer> materialDrops = collectAllVictimResources(victim, inventory);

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
            BedWars.debug("PlayerDrops - Transferring victim's resources to killer: " + killer.getName() + " -> " + materialDrops);
            for (Map.Entry<Material, Integer> entry : materialDrops.entrySet()) {
                int remaining = entry.getValue();
                while (remaining > 0) {
                    int stackSize = Math.min(64, remaining);
                    Map<Integer, ItemStack> leftovers = killer.getInventory().addItem(new ItemStack(entry.getKey(), stackSize));
                    for (ItemStack overflow : leftovers.values()) {
                        if (overflow != null && overflow.getType() != Material.AIR) {
                            killer.getWorld().dropItemNaturally(killer.getLocation(), overflow);
                        }
                    }
                    remaining -= stackSize;
                }
            }
            if (!materialDrops.isEmpty()) {
                killer.updateInventory();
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
                if (msg != null && !msg.isEmpty() && !"MISSING_LANG".equals(msg.trim())) {
                    BedWars.plugin.adventure().player(killer).sendMessage(
                            ChatFormatting.parseLegacyMini(msg.replace("%bw_amount%", String.valueOf(amount)))
                    );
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
            BedWars.debug("PlayerDrops - Dropping victim's resources on the ground at death location: " + materialDrops);
            dropResources(victim, materialDrops);
        }
        return true;
    }

    private static void dropResources(Player player, Map<Material, Integer> resources) {
        if (player == null || player.getWorld() == null || resources.isEmpty()) return;
        for (Map.Entry<Material, Integer> entry : resources.entrySet()) {
            int remaining = entry.getValue();
            while (remaining > 0) {
                int stackSize = Math.min(64, remaining);
                player.getWorld().dropItemNaturally(player.getLocation(), new ItemStack(entry.getKey(), stackSize));
                remaining -= stackSize;
            }
        }
    }
}
