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
import com.tomkeuper.bedwars.api.events.player.PlayerLeaveArenaEvent;
import com.tomkeuper.bedwars.arena.Arena;
import com.tomkeuper.bedwars.listeners.dropshandler.PlayerDrops;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AntiDropFeature implements Listener {

    private static final double[][] FOOTPRINT_OFFSETS = {
            {0.0, 0.0},
            {0.3, 0.3},
            {0.3, -0.3},
            {-0.3, 0.3},
            {-0.3, -0.3}
    };

    private static AntiDropFeature instance;
    private final Map<UUID, Double> lastDeltaY = new ConcurrentHashMap<>();

    public AntiDropFeature() {
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
        if (BedWars.nms != null) {
            BedWars.nms.registerAntiDropSwapListener(this::shouldBlockMovement);
        }
    }

    public static void init() {
        if (instance == null) {
            instance = new AntiDropFeature();
        }
    }

    private static boolean isAir(Material type) {
        if (type == null || type == Material.AIR) return true;
        String name = type.name();
        return name.equals("CAVE_AIR") || name.equals("VOID_AIR");
    }

    private static boolean isResource(ItemStack item) {
        return item != null && item.getType() != Material.AIR && PlayerDrops.isResource(item.getType());
    }

    private static IArena getActivePlayingArena(Player player) {
        if (player == null) return null;
        IArena arena = Arena.getArenaByPlayer(player);
        if (arena == null) return null;
        if (arena.getStatus() != GameState.playing) return null;
        if (arena.isSpectator(player) || arena.isReSpawning(player)) return null;
        return arena;
    }

    private boolean isOverVoid(Player player, IArena arena) {
        Location loc = player.getLocation();
        World world = loc.getWorld();
        if (world == null) return false;

        int startY = Math.min(loc.getBlockY(), world.getMaxHeight() - 1);
        int minY = Math.min(0, arena.getYKillHeight() - 2);
        if (startY < minY) return true;

        for (double[] offset : FOOTPRINT_OFFSETS) {
            int bx = (int) Math.floor(loc.getX() + offset[0]);
            int bz = (int) Math.floor(loc.getZ() + offset[1]);
            for (int y = startY; y >= minY; y--) {
                if (!isAir(world.getBlockAt(bx, y, bz).getType())) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isFallingOrOverVoid(Player player, IArena arena) {
        if (arena == null || player == null) return false;
        if (player.isOnGround()) return false;
        if (isOverVoid(player, arena)) return true;
        if (player.getFallDistance() > 0.5f) return true;
        if (lastDeltaY.getOrDefault(player.getUniqueId(), 0.0) < -0.08) return true;
        return player.getVelocity().getY() < -0.15;
    }

    private boolean shouldBlockMovement(Player player) {
        IArena arena = getActivePlayingArena(player);
        return arena != null && isFallingOrOverVoid(player, arena);
    }

    private static void returnCursorAndCraftingToInventory(Player player) {
        if (player == null) return;
        ItemStack cursor = player.getItemOnCursor();
        if (cursor != null && cursor.getType() != Material.AIR) {
            player.setItemOnCursor(null);
            player.getInventory().addItem(cursor);
        }
        if (player.getOpenInventory() != null) {
            Inventory top = player.getOpenInventory().getTopInventory();
            if (top != null && top.getType() == InventoryType.CRAFTING) {
                for (int slot = 1; slot < top.getSize(); slot++) {
                    ItemStack craftItem = top.getItem(slot);
                    if (craftItem != null && craftItem.getType() != Material.AIR && isResource(craftItem)) {
                        top.setItem(slot, null);
                        player.getInventory().addItem(craftItem);
                    }
                }
            }
        }
        player.updateInventory();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Player player = e.getPlayer();
        IArena arena = getActivePlayingArena(player);
        if (arena == null) return;

        if (player.isOnGround()) {
            lastDeltaY.put(player.getUniqueId(), 0.0);
            return;
        }
        if (e.getTo() != null) {
            lastDeltaY.put(player.getUniqueId(), e.getTo().getY() - e.getFrom().getY());
        }

        // If player is holding an item on cursor while starting to fall / over void, pull it back into inventory
        ItemStack cursor = player.getItemOnCursor();
        if (cursor != null && cursor.getType() != Material.AIR && isFallingOrOverVoid(player, arena)) {
            returnCursorAndCraftingToInventory(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onItemDrop(PlayerDropItemEvent e) {
        Player player = e.getPlayer();
        IArena arena = getActivePlayingArena(player);
        if (arena == null) return;
        if (isFallingOrOverVoid(player, arena)) {
            e.setCancelled(true);
            player.updateInventory();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player player = (Player) e.getWhoClicked();
        IArena arena = getActivePlayingArena(player);
        if (arena == null) return;

        // While falling or over the void: block ALL inventory movement, crafting, dropping, hotbar swaps, etc.
        if (isFallingOrOverVoid(player, arena)) {
            e.setCancelled(true);
            returnCursorAndCraftingToInventory(player);
            return;
        }

        // At all times during an active game: block putting iron/gold/diamond/emeralds into the 2x2 inventory crafting grid
        Inventory top = e.getView() != null ? e.getView().getTopInventory() : null;
        boolean clickedCrafting = e.getSlotType() == InventoryType.SlotType.CRAFTING
                || (top != null && top.getType() == InventoryType.CRAFTING && e.getRawSlot() >= 0 && e.getRawSlot() < top.getSize());
        if (clickedCrafting) {
            boolean involvesResource = isResource(e.getCursor()) || isResource(e.getCurrentItem());
            if (!involvesResource && e.getClick() == ClickType.NUMBER_KEY && e.getHotbarButton() >= 0) {
                involvesResource = isResource(player.getInventory().getItem(e.getHotbarButton()));
            }
            if (!involvesResource && "SWAP_OFFHAND".equals(e.getClick().name())) {
                involvesResource = isResource(BedWars.nms.getOffHandItem(player));
            }
            if (involvesResource) {
                e.setCancelled(true);
                player.updateInventory();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player player = (Player) e.getWhoClicked();
        IArena arena = getActivePlayingArena(player);
        if (arena == null) return;

        // While falling or over the void: block ALL inventory drags
        if (isFallingOrOverVoid(player, arena)) {
            e.setCancelled(true);
            returnCursorAndCraftingToInventory(player);
            return;
        }

        // At all times during an active game: block dragging resources into the 2x2 inventory crafting grid
        Inventory top = e.getView() != null ? e.getView().getTopInventory() : null;
        if (top != null && top.getType() == InventoryType.CRAFTING && isResource(e.getOldCursor())) {
            int topSize = top.getSize();
            for (int rawSlot : e.getRawSlots()) {
                if (rawSlot >= 0 && rawSlot < topSize) {
                    e.setCancelled(true);
                    player.updateInventory();
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player)) return;
        Player player = (Player) e.getPlayer();
        IArena arena = getActivePlayingArena(player);
        if (arena == null) return;

        if (isFallingOrOverVoid(player, arena)) {
            returnCursorAndCraftingToInventory(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        lastDeltaY.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onLeaveArena(PlayerLeaveArenaEvent e) {
        lastDeltaY.remove(e.getPlayer().getUniqueId());
    }
}
