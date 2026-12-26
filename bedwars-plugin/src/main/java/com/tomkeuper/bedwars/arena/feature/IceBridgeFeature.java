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
import org.bukkit.Sound;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ice Bridge utility item:
 * Right-click on the ground to extend a 30-block-long, 3-block-wide Blue Ice bridge
 * (30s cooldown, plays Blue Ice break sound every 3x3 section).
 * Melts in a quick smoke-emitting wave starting from the first stepped-on area 3 seconds
 * after being stepped on, or after 10 seconds if nobody uses it.
 */
public class IceBridgeFeature implements Listener {

    public static final String ITEM_TAG = "ICE_BRIDGE";

    private static final int LENGTH = 30;
    private static final int WIDTH = 3;
    private static final int COOLDOWN_SECONDS = 30;
    private static final int LIFETIME_SECONDS = 10;
    private static final int MELT_DELAY_TICKS = 60; // 3 seconds after first step
    private static final long MELT_WAVE_TICKS_PER_SLICE = 2L; // semi-quick cascade (~10 blocks/s each direction)

    private static final double[][] FOOTPRINT_CORNERS = {
            {0.3, 0.3},
            {0.3, -0.3},
            {-0.3, 0.3},
            {-0.3, -0.3}
    };

    private static IceBridgeFeature instance;

    private final List<BridgeInstance> activeBridges = new ArrayList<>();
    private final Map<Block, BlockRef> blockIndex = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Material bridgeMaterial;
    private final Sound iceBreakSound;
    private long tick;

    private IceBridgeFeature() {
        Material blueIce = Material.matchMaterial("BLUE_ICE");
        this.bridgeMaterial = blueIce != null ? blueIce : Material.PACKED_ICE;
        this.iceBreakSound = resolveIceBreakSound();
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
        Bukkit.getScheduler().runTaskTimer(BedWars.plugin, this::update, 1L, 1L);
    }

    private static Sound resolveIceBreakSound() {
        for (String candidate : new String[]{"BLOCK_GLASS_BREAK", "GLASS"}) {
            try {
                return Sound.valueOf(candidate);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return null;
    }

    public static void init() {
        if (instance == null) {
            instance = new IceBridgeFeature();
        }
    }

    public static void cleanupAll() {
        if (instance == null) return;
        for (BridgeInstance b : instance.activeBridges) {
            for (Set<Block> slice : b.slices.values()) {
                for (Block block : slice) {
                    instance.clearBlock(block, b.arena, false);
                }
            }
            b.slices.clear();
        }
        instance.activeBridges.clear();
        instance.blockIndex.clear();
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
            String unit = secs == 1L ? "second" : "seconds";
            BedWars.plugin.adventure().player(player).sendMessage(
                    ChatFormatting.parseLegacyMini("&cYour Ice Bridge is on cooldown! Please wait &e" + secs + " " + unit + "&c.")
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
        World world = origin.getWorld();
        if (world == null) return;

        int minY = arena.getConfig().getInt(ConfigPath.ARENA_CONFIGURATION_MIN_BUILD_Y);
        int maxY = arena.getConfig().getInt(ConfigPath.ARENA_CONFIGURATION_MAX_BUILD_Y);
        BridgeInstance bridgeInstance = new BridgeInstance(arena, tick + LIFETIME_SECONDS * 20L);
        activeBridges.add(bridgeInstance);

        new BukkitRunnable() {
            double distance = 0;
            int lastSoundSection = -1;

            @Override
            public void run() {
                if (arena.getStatus() != GameState.playing) {
                    bridgeInstance.buildingFinished = true;
                    cancel();
                    return;
                }
                // Half-block steps avoid gaps on diagonals; ~2 blocks per tick
                for (int step = 0; step < 4; step++, distance += 0.5) {
                    if (distance > LENGTH) {
                        bridgeInstance.buildingFinished = true;
                        cancel();
                        return;
                    }
                    int sliceIndex = (int) Math.floor(distance);
                    int sectionIndex = sliceIndex / 3; // 3x3 sections (width 3 x length 3)
                    boolean placedInStep = false;
                    Location stepCenter = origin.clone().add(forward.clone().multiply(distance));

                    for (double w = -(WIDTH - 1) / 2.0; w <= (WIDTH - 1) / 2.0; w += 0.5) {
                        Block block = stepCenter.clone()
                                .add(side.clone().multiply(w))
                                .getBlock();
                        int by = block.getY();
                        if (by <= minY || by >= maxY) continue;
                        if (!isAir(block.getType())) continue;
                        if (arena.isProtected(block.getLocation()) || arena.isTeamBed(block.getLocation())) continue;

                        block.setType(bridgeMaterial, false);
                        arena.addPlacedBlock(block);
                        bridgeInstance.addBlock(sliceIndex, block);
                        blockIndex.put(block, new BlockRef(bridgeInstance, sliceIndex));
                        placedInStep = true;
                    }

                    if (placedInStep && sectionIndex != lastSoundSection) {
                        lastSoundSection = sectionIndex;
                        if (iceBreakSound != null) {
                            world.playSound(stepCenter, iceBreakSound, 0.85f, 1.0f);
                        }
                    }
                }
            }
        }.runTaskTimer(BedWars.plugin, 0L, 1L);
    }

    private void update() {
        tick++;
        if (activeBridges.isEmpty()) return;

        // Detect first step on any untriggered bridge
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
                BlockRef ref = blockIndex.get(under);
                if (ref != null && !ref.bridge.meltTriggered) {
                    ref.bridge.triggerMelt(ref.sliceIndex, tick + MELT_DELAY_TICKS);
                }
            }
        }

        // Process unused expiration and cascading evaporation waves
        Iterator<BridgeInstance> bridgeIt = activeBridges.iterator();
        while (bridgeIt.hasNext()) {
            BridgeInstance b = bridgeIt.next();

            if (!b.meltTriggered && tick >= b.unusedExpireTick) {
                b.triggerMelt(b.getFirstSlice(), tick);
            }

            if (b.meltTriggered && tick >= b.meltStartTick) {
                int waveRadius = (int) ((tick - b.meltStartTick) / MELT_WAVE_TICKS_PER_SLICE);
                Iterator<Map.Entry<Integer, Set<Block>>> sliceIt = b.slices.entrySet().iterator();
                while (sliceIt.hasNext()) {
                    Map.Entry<Integer, Set<Block>> entry = sliceIt.next();
                    if (Math.abs(entry.getKey() - b.originSlice) <= waveRadius) {
                        for (Block block : entry.getValue()) {
                            blockIndex.remove(block);
                            clearBlock(block, b.arena, true);
                        }
                        sliceIt.remove();
                    }
                }
            }

            if (b.buildingFinished && b.slices.isEmpty()) {
                bridgeIt.remove();
            }
        }
    }

    private void clearBlock(Block block, IArena arena, boolean smoke) {
        if (block == null) return;
        boolean wasIce = block.getType() == bridgeMaterial;
        if (wasIce) {
            block.setType(Material.AIR, false);
            if (smoke) {
                BedWars.nms.spawnSmokeParticle(block.getLocation().add(0.5, 0.5, 0.5));
            }
        }
        if (arena != null) {
            arena.removePlacedBlock(block);
        }
    }

    private void removeTrackedBlock(Block block) {
        BlockRef ref = blockIndex.remove(block);
        if (ref != null) {
            Set<Block> slice = ref.bridge.slices.get(ref.sliceIndex);
            if (slice != null) {
                slice.remove(block);
                if (slice.isEmpty()) {
                    ref.bridge.slices.remove(ref.sliceIndex);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        BlockRef ref = blockIndex.get(block);
        if (ref != null) {
            removeTrackedBlock(block);
            event.setCancelled(true);
            clearBlock(block, ref.bridge.arena, false);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        for (Block b : event.blockList()) {
            removeTrackedBlock(b);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        for (Block b : event.blockList()) {
            removeTrackedBlock(b);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExtend(BlockPistonExtendEvent event) {
        for (Block b : event.getBlocks()) {
            if (blockIndex.containsKey(b)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onRetract(BlockPistonRetractEvent event) {
        for (Block b : event.getBlocks()) {
            if (blockIndex.containsKey(b)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onGameStateChange(GameStateChangeEvent event) {
        if (event.getNewState() == GameState.playing) return;
        IArena arena = event.getArena();
        Iterator<BridgeInstance> it = activeBridges.iterator();
        while (it.hasNext()) {
            BridgeInstance b = it.next();
            if (b.arena == arena) {
                for (Set<Block> slice : b.slices.values()) {
                    for (Block block : slice) {
                        blockIndex.remove(block);
                        clearBlock(block, arena, false);
                    }
                }
                b.slices.clear();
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

    private static final class BridgeInstance {
        private final IArena arena;
        private final long unusedExpireTick;
        private final Map<Integer, Set<Block>> slices = new HashMap<>();
        private boolean buildingFinished = false;
        private boolean meltTriggered = false;
        private int originSlice = 0;
        private long meltStartTick = Long.MAX_VALUE;

        private BridgeInstance(IArena arena, long unusedExpireTick) {
            this.arena = arena;
            this.unusedExpireTick = unusedExpireTick;
        }

        private void addBlock(int sliceIndex, Block block) {
            slices.computeIfAbsent(sliceIndex, k -> new HashSet<>()).add(block);
        }

        private void triggerMelt(int sliceIndex, long startTick) {
            this.meltTriggered = true;
            this.originSlice = sliceIndex;
            this.meltStartTick = startTick;
        }

        private int getFirstSlice() {
            int min = Integer.MAX_VALUE;
            for (int key : slices.keySet()) {
                if (key < min) min = key;
            }
            return min == Integer.MAX_VALUE ? 0 : min;
        }
    }

    private static final class BlockRef {
        private final BridgeInstance bridge;
        private final int sliceIndex;

        private BlockRef(BridgeInstance bridge, int sliceIndex) {
            this.bridge = bridge;
            this.sliceIndex = sliceIndex;
        }
    }
}
