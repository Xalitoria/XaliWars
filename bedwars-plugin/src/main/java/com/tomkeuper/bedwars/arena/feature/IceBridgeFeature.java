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
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.events.gameplay.GameStateChangeEvent;
import com.tomkeuper.bedwars.api.events.player.PlayerLeaveArenaEvent;
import com.tomkeuper.bedwars.arena.Arena;
import com.tomkeuper.bedwars.listeners.chat.ChatFormatting;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Ice Bridge utility item:
 * Right-click on the ground to extend a 30-block-long, 3-block-wide Blue Ice bridge.
 * Melts after 30 seconds if unused, or 3 seconds after being stepped on.
 */
public class IceBridgeFeature implements Listener {

    public static final String ITEM_TAG = "ICE_BRIDGE";

    private static final int LENGTH = 30;
    private static final int WIDTH = 3;
    private static final int COOLDOWN_SECONDS = 10;
    private static final int LIFETIME_SECONDS = 30;
    private static final int MELT_DELAY_TICKS = 60; // 3 seconds

    private static final double[][] FOOTPRINT_CORNERS = {
            {0.3, 0.3},
            {0.3, -0.3},
            {-0.3, 0.3},
            {-0.3, -0.3}
    };

    private static IceBridgeFeature instance;

    private final Map<Block, BridgeBlock> bridge = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Material bridgeMaterial;
    private long tick;

    private IceBridgeFeature() {
        Material blueIce = Material.matchMaterial("BLUE_ICE");
        this.bridgeMaterial = blueIce != null ? blueIce : Material.PACKED_ICE;
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
        Bukkit.getScheduler().runTaskTimer(BedWars.plugin, this::update, 1L, 1L);
    }

    public static void init() {
        if (instance == null) {
            instance = new IceBridgeFeature();
        }
    }

    public static void cleanupAll() {
        if (instance == null) return;
        for (Map.Entry<Block, BridgeBlock> entry : instance.bridge.entrySet()) {
            instance.clearBlock(entry.getKey(), entry.getValue().arena);
        }
        instance.bridge.clear();
        instance.cooldowns.clear();
    }

    public static boolean isBridgeItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        return "true".equals(BedWars.nms.getTag(item, ITEM_TAG));
    }

    private static boolean isAir(Material type) {
        if (type == null || type == Material.AIR) return true;
        String name = type.name();
        return name.equals("CAVE_AIR") || name.equals("VOID_AIR");
    }

    private static boolean isStandingOnGround(Player player) {
        if (player.isOnGround()) return true;
        Block below = player.getLocation().clone().subtract(0, 0.1, 0).getBlock();
        Material type = below.getType();
        return !isAir(type) && type.isSolid();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack hand = event.getItem() != null ? event.getItem() : BedWars.nms.getItemInHand(player);
        if (!isBridgeItem(hand)) return;

        IArena arena = Arena.getArenaByPlayer(player);
        if (arena == null) return;

        event.setCancelled(true);
        if (arena.getStatus() != GameState.playing) return;
        if (arena.isSpectator(player) || arena.isReSpawning(player) || player.getGameMode() == GameMode.SPECTATOR) return;

        if (!isStandingOnGround(player)) {
            BedWars.plugin.adventure().player(player).sendActionBar(
                    ChatFormatting.parseLegacyMini("&cYou must be standing on the ground.")
            );
            return;
        }

        long ready = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (tick < ready) {
            long secs = (ready - tick + 19L) / 20L;
            BedWars.plugin.adventure().player(player).sendActionBar(
                    ChatFormatting.parseLegacyMini("&cWait " + secs + "s")
            );
            return;
        }

        cooldowns.put(player.getUniqueId(), tick + COOLDOWN_SECONDS * 20L);
        if (player.getGameMode() != GameMode.CREATIVE) {
            BedWars.nms.minusAmount(player, hand, 1);
            player.updateInventory();
        }
        build(arena, player.getLocation());
    }

    private void build(IArena arena, Location start) {
        double yaw = Math.toRadians(start.getYaw());
        Vector forward = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = start.clone().subtract(0, 0.5, 0);
        int minY = arena.getConfig().getInt(ConfigPath.ARENA_CONFIGURATION_MIN_BUILD_Y);
        int maxY = arena.getConfig().getInt(ConfigPath.ARENA_CONFIGURATION_MAX_BUILD_Y);
        long expires = tick + LIFETIME_SECONDS * 20L;

        new BukkitRunnable() {
            double distance = 0;

            @Override
            public void run() {
                if (arena.getStatus() != GameState.playing) {
                    cancel();
                    return;
                }
                // Half-block steps avoid gaps on diagonals; ~2 blocks per tick
                for (int step = 0; step < 4; step++, distance += 0.5) {
                    if (distance > LENGTH) {
                        cancel();
                        return;
                    }
                    for (double w = -(WIDTH - 1) / 2.0; w <= (WIDTH - 1) / 2.0; w += 0.5) {
                        Block block = origin.clone()
                                .add(forward.clone().multiply(distance))
                                .add(side.clone().multiply(w))
                                .getBlock();
                        int by = block.getY();
                        if (by <= minY || by >= maxY) continue;
                        if (!isAir(block.getType())) continue;
                        if (arena.isProtected(block.getLocation()) || arena.isTeamBed(block.getLocation())) continue;

                        block.setType(bridgeMaterial, false);
                        arena.addPlacedBlock(block);
                        bridge.put(block, new BridgeBlock(arena, expires));
                    }
                }
            }
        }.runTaskTimer(BedWars.plugin, 0L, 1L);
    }

    private void update() {
        tick++;
        if (bridge.isEmpty()) return;

        long meltAt = tick + MELT_DELAY_TICKS;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) continue;
            IArena arena = Arena.getArenaByPlayer(player);
            if (arena == null || arena.getStatus() != GameState.playing) continue;
            if (arena.isSpectator(player) || arena.isReSpawning(player)) continue;

            Location loc = player.getLocation();
            World world = loc.getWorld();
            if (world == null) continue;
            double checkY = loc.getY() - 0.1;

            for (double[] offset : FOOTPRINT_CORNERS) {
                Block under = world.getBlockAt(
                        (int) Math.floor(loc.getX() + offset[0]),
                        (int) Math.floor(checkY),
                        (int) Math.floor(loc.getZ() + offset[1])
                );
                BridgeBlock entry = bridge.get(under);
                if (entry != null && meltAt < entry.removeAtTick) {
                    entry.removeAtTick = meltAt;
                }
            }
        }

        Iterator<Map.Entry<Block, BridgeBlock>> it = bridge.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Block, BridgeBlock> entry = it.next();
            if (tick >= entry.getValue().removeAtTick) {
                clearBlock(entry.getKey(), entry.getValue().arena);
                it.remove();
            }
        }
    }

    private void clearBlock(Block block, IArena arena) {
        if (block == null) return;
        if (block.getType() == bridgeMaterial) {
            block.setType(Material.AIR, false);
        }
        if (arena != null) {
            arena.removePlacedBlock(block);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        BridgeBlock removed = bridge.remove(event.getBlock());
        if (removed != null) {
            event.setCancelled(true);
            clearBlock(event.getBlock(), removed.arena);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        for (Block b : event.blockList()) {
            bridge.remove(b);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        for (Block b : event.blockList()) {
            bridge.remove(b);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExtend(BlockPistonExtendEvent event) {
        for (Block b : event.getBlocks()) {
            if (bridge.containsKey(b)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onRetract(BlockPistonRetractEvent event) {
        for (Block b : event.getBlocks()) {
            if (bridge.containsKey(b)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onGameStateChange(GameStateChangeEvent event) {
        if (event.getNewState() == GameState.playing) return;
        IArena arena = event.getArena();
        Iterator<Map.Entry<Block, BridgeBlock>> it = bridge.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Block, BridgeBlock> entry = it.next();
            if (entry.getValue().arena == arena) {
                clearBlock(entry.getKey(), arena);
                it.remove();
            }
        }
        for (Player p : arena.getPlayers()) {
            cooldowns.remove(p.getUniqueId());
        }
    }

    @EventHandler
    public void onLeaveArena(PlayerLeaveArenaEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    private static final class BridgeBlock {
        private final IArena arena;
        private long removeAtTick;

        private BridgeBlock(IArena arena, long removeAtTick) {
            this.arena = arena;
            this.removeAtTick = removeAtTick;
        }
    }
}
