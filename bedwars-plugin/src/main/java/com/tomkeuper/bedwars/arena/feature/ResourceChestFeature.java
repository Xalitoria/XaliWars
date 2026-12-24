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
import com.tomkeuper.bedwars.api.arena.GameState;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.arena.team.ITeam;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.events.player.PlayerItemDepositEvent;
import com.tomkeuper.bedwars.api.language.Language;
import com.tomkeuper.bedwars.api.language.Messages;
import com.tomkeuper.bedwars.arena.Arena;
import com.tomkeuper.bedwars.arena.team.BedWarsTeam;
import com.tomkeuper.bedwars.listeners.chat.ChatFormatting;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class ResourceChestFeature implements Listener {

    private static ResourceChestFeature instance;

    private ResourceChestFeature() {
        Language.saveIfNotExists(Messages.INTERACT_CHEST_DEPOSIT, "&aDeposited %bw_color%%bw_amount% %bw_currency% &ainto the %bw_chest%! &7(Total: %bw_color%%bw_total%&7)");
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
    }

    public static void init() {
        if (instance == null) {
            instance = new ResourceChestFeature();
        }
    }

    private static boolean isDepositResource(Material type) {
        return type == Material.IRON_INGOT
                || type == Material.GOLD_INGOT
                || type == Material.DIAMOND
                || type == Material.EMERALD;
    }

    private static int countMaterial(Inventory inventory, Material type) {
        int total = 0;
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == type) {
                total += item.getAmount();
            }
        }
        return total;
    }

    private static String getCurrencyColor(Material type) {
        if (type == Material.IRON_INGOT) return "&f";
        if (type == Material.GOLD_INGOT) return "&6";
        if (type == Material.DIAMOND) return "&b";
        if (type == Material.EMERALD) return "&2";
        return "&f";
    }

    private static String getCurrencyName(Material type, int amount) {
        if (type == Material.IRON_INGOT) return "Iron";
        if (type == Material.GOLD_INGOT) return "Gold";
        if (type == Material.DIAMOND) return amount == 1 ? "Diamond" : "Diamonds";
        if (type == Material.EMERALD) return amount == 1 ? "Emerald" : "Emeralds";
        return type.name();
    }

    @EventHandler(ignoreCancelled = true)
    public void onLeftClickChest(PlayerInteractEvent e) {
        IArena arena = Arena.getArenaByPlayer(e.getPlayer());
        if (arena == null) return;
        if (arena.getStatus() != GameState.playing) return;
        if (e.getAction() != Action.LEFT_CLICK_BLOCK) return;

        // get the clicked block and verify it's a chest or ender chest
        Block block = e.getClickedBlock();
        if (block == null) return;

        boolean isChest = block.getType() == Material.CHEST;
        boolean isEnderChest = block.getType() == Material.ENDER_CHEST;
        if (!isChest && !isEnderChest) return;

        Player player = e.getPlayer();
        if (arena.isSpectator(player) || arena.isReSpawning(player)) return;
        ITeam team = arena.getTeam(player);
        if (team == null) return;

        // only deposit iron, gold, diamond, or emerald in hand
        ItemStack hand = e.getItem();
        if (hand == null || !isDepositResource(hand.getType())) return;

        // determine which inventory to deposit into
        Inventory inventory;
        if (isChest) {
            ITeam owner = null;
            for (ITeam t : arena.getTeams()) {
                if (t.getTeamChests().getChests().contains(block)) {
                    owner = t;
                    break;
                }
            }
            if (owner == null) {
                int isRad = arena.getConfig().getInt(ConfigPath.ARENA_ISLAND_RADIUS);
                for (ITeam t : arena.getTeams()) {
                    if (t.getSpawn().distance(block.getLocation()) <= isRad) {
                        owner = t;
                        break;
                    }
                }
            }
            if (owner != null && !owner.isMember(player) && !(owner.getMembers().isEmpty() && owner.isBedDestroyed())) {
                return;
            }
            inventory = (owner instanceof BedWarsTeam)
                    ? ((BedWarsTeam) owner).getTeamChestInventory()
                    : ((Chest) block.getState()).getBlockInventory();
        } else {
            inventory = player.getEnderChest();
        }

        e.setCancelled(true);

        PlayerItemDepositEvent event = new PlayerItemDepositEvent(player, arena, hand, inventory, block.getType());
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        Material depositedType = event.getItem().getType();
        int inserted = safeDeposit(event.getPlayer(), event.getItem(), event.getTargetInventory());

        if (inserted > 0) {
            int total = countMaterial(event.getTargetInventory(), depositedType);
            String color = getCurrencyColor(depositedType);
            String currencyName = getCurrencyName(depositedType, inserted);
            String chestName = isEnderChest ? "Ender Chest" : "Team Chest";
            String msg = Language.getMsg(player, Messages.INTERACT_CHEST_DEPOSIT)
                    .replace("%bw_color%", color)
                    .replace("%bw_amount%", String.valueOf(inserted))
                    .replace("%bw_currency%", currencyName)
                    .replace("%bw_chest%", chestName)
                    .replace("%bw_total%", String.valueOf(total));
            BedWars.plugin.adventure().player(player).sendMessage(ChatFormatting.parseLegacyMini(msg));
        }
    }

    private int safeDeposit(Player player, ItemStack hand, Inventory inventory) {
        ItemStack toStore = hand.clone();

        Map<Integer, ItemStack> leftovers = inventory.addItem(toStore);

        int attempted = hand.getAmount();
        int notInserted = leftovers.values().stream()
                .mapToInt(ItemStack::getAmount)
                .sum();
        int inserted = attempted - notInserted;

        if (inserted <= 0) {
            BedWars.plugin.adventure().player(player).sendMessage(ChatFormatting.parseLegacyMini(Language.getMsg(player, Messages.INTERACT_FULL_CHEST)));
            return 0;
        }

        int newAmount = hand.getAmount() - inserted;
        if (newAmount > 0) {
            hand.setAmount(newAmount);
            player.getInventory().setItem(player.getInventory().getHeldItemSlot(), hand);
        } else {
            player.getInventory().setItem(player.getInventory().getHeldItemSlot(), null);
        }
        return inserted;
    }
}