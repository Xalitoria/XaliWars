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

package com.tomkeuper.bedwars.stats;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.events.player.PlayerStatChangeEvent;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * Rolling 24-hour timestamped stat history persisted to disk so players with
 * {@code bw.resetstats} can accurately revert stats earned in the last 1h, 12h, or 24h.
 */
public final class StatsHistory {

    private static final long MAX_RETENTION_MS = TimeUnit.HOURS.toMillis(24);
    private static final Map<UUID, List<StatEntry>> history = new ConcurrentHashMap<>();
    private static final Map<UUID, List<XpEntry>> xpHistory = new ConcurrentHashMap<>();
    private static final Map<UUID, List<XpEntry>> coinsHistory = new ConcurrentHashMap<>();
    private static final Map<UUID, List<CosmeticEntry>> cosmeticHistory = new ConcurrentHashMap<>();
    private static final AtomicBoolean saveScheduled = new AtomicBoolean(false);
    private static final Object FILE_LOCK = new Object();
    private static File historyFile;

    private StatsHistory() {
    }

    public static void init() {
        File cacheDir = new File(BedWars.plugin.getDataFolder(), "Cache");
        if (!cacheDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            cacheDir.mkdirs();
        }
        historyFile = new File(cacheDir, "stats-history.yml");
        loadFromDisk();
    }

    public static void record(@NotNull UUID uuid, @NotNull PlayerStatChangeEvent.StatType type) {
        long now = System.currentTimeMillis();
        List<StatEntry> entries = history.computeIfAbsent(uuid, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (entries) {
            pruneOld(entries, now);
            entries.add(new StatEntry(now, type));
        }
        scheduleSave();
    }

    public static void recordXp(@NotNull UUID uuid, int amount) {
        if (amount <= 0) return;
        long now = System.currentTimeMillis();
        List<XpEntry> entries = xpHistory.computeIfAbsent(uuid, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (entries) {
            pruneOldXp(entries, now);
            entries.add(new XpEntry(now, amount));
        }
        scheduleSave();
    }

    public static int clearXpSince(@NotNull UUID uuid, long hours) {
        long now = System.currentTimeMillis();
        long cutoff = now - TimeUnit.HOURS.toMillis(hours);
        List<XpEntry> entries = xpHistory.get(uuid);
        if (entries == null) return 0;

        int totalRemoved = 0;
        synchronized (entries) {
            pruneOldXp(entries, now);
            Iterator<XpEntry> it = entries.iterator();
            while (it.hasNext()) {
                XpEntry entry = it.next();
                if (entry.timestamp >= cutoff) {
                    totalRemoved += entry.amount;
                    it.remove();
                }
            }
            if (entries.isEmpty()) {
                xpHistory.remove(uuid);
            }
        }

        if (totalRemoved > 0) {
            saveAsync();
        }
        return totalRemoved;
    }

    public static void recordCoins(@NotNull UUID uuid, int amount) {
        if (amount <= 0) return;
        long now = System.currentTimeMillis();
        List<XpEntry> entries = coinsHistory.computeIfAbsent(uuid, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (entries) {
            pruneOldXp(entries, now);
            entries.add(new XpEntry(now, amount));
        }
        scheduleSave();
    }

    public static int clearCoinsSince(@NotNull UUID uuid, long hours) {
        long now = System.currentTimeMillis();
        long cutoff = now - TimeUnit.HOURS.toMillis(hours);
        List<XpEntry> entries = coinsHistory.get(uuid);
        if (entries == null) return 0;

        int totalRemoved = 0;
        synchronized (entries) {
            pruneOldXp(entries, now);
            Iterator<XpEntry> it = entries.iterator();
            while (it.hasNext()) {
                XpEntry entry = it.next();
                if (entry.timestamp >= cutoff) {
                    totalRemoved += entry.amount;
                    it.remove();
                }
            }
            if (entries.isEmpty()) {
                coinsHistory.remove(uuid);
            }
        }

        if (totalRemoved > 0) {
            saveAsync();
        }
        return totalRemoved;
    }

    @NotNull
    public static Map<PlayerStatChangeEvent.StatType, Integer> clearSince(@NotNull UUID uuid, long hours) {
        long now = System.currentTimeMillis();
        long cutoff = now - TimeUnit.HOURS.toMillis(hours);
        Map<PlayerStatChangeEvent.StatType, Integer> removed = new EnumMap<>(PlayerStatChangeEvent.StatType.class);

        List<StatEntry> entries = history.get(uuid);
        if (entries == null) return removed;

        boolean changed = false;
        synchronized (entries) {
            pruneOld(entries, now);
            Iterator<StatEntry> it = entries.iterator();
            while (it.hasNext()) {
                StatEntry entry = it.next();
                if (entry.timestamp >= cutoff) {
                    removed.merge(entry.type, 1, Integer::sum);
                    it.remove();
                    changed = true;
                }
            }
            if (entries.isEmpty()) {
                history.remove(uuid);
            }
        }

        if (changed) {
            saveAsync();
        }
        return removed;
    }

    public static void recordCosmeticUnlock(@NotNull UUID uuid, @NotNull String skinId) {
        if (skinId.isEmpty()) return;
        long now = System.currentTimeMillis();
        String upper = skinId.toUpperCase(Locale.ROOT);
        List<CosmeticEntry> entries = cosmeticHistory.computeIfAbsent(uuid, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (entries) {
            pruneOldCosmetics(entries, now);
            entries.add(new CosmeticEntry(now, upper));
        }
        scheduleSave();
    }

    @NotNull
    public static Set<String> clearCosmeticsSince(@NotNull UUID uuid, long hours) {
        long now = System.currentTimeMillis();
        long cutoff = now - TimeUnit.HOURS.toMillis(hours);
        Set<String> removed = new LinkedHashSet<>();
        List<CosmeticEntry> entries = cosmeticHistory.get(uuid);
        if (entries == null) return removed;

        boolean changed = false;
        synchronized (entries) {
            pruneOldCosmetics(entries, now);
            Iterator<CosmeticEntry> it = entries.iterator();
            while (it.hasNext()) {
                CosmeticEntry entry = it.next();
                if (entry.timestamp >= cutoff) {
                    removed.add(entry.skinId);
                    it.remove();
                    changed = true;
                }
            }
            if (entries.isEmpty()) {
                cosmeticHistory.remove(uuid);
            }
        }

        if (changed) {
            saveAsync();
        }
        return removed;
    }

    public static void clearAll(@NotNull UUID uuid) {
        boolean removedStats = history.remove(uuid) != null;
        boolean removedXp = xpHistory.remove(uuid) != null;
        boolean removedCoins = coinsHistory.remove(uuid) != null;
        boolean removedCosmetics = cosmeticHistory.remove(uuid) != null;
        if (removedStats || removedXp || removedCoins || removedCosmetics) {
            saveAsync();
        }
    }

    private static void pruneOld(List<StatEntry> entries, long now) {
        long oldestAllowed = now - MAX_RETENTION_MS;
        entries.removeIf(e -> e.timestamp < oldestAllowed);
    }

    private static void pruneOldXp(List<XpEntry> entries, long now) {
        long oldestAllowed = now - MAX_RETENTION_MS;
        entries.removeIf(e -> e.timestamp < oldestAllowed);
    }

    private static void pruneOldCosmetics(List<CosmeticEntry> entries, long now) {
        long oldestAllowed = now - MAX_RETENTION_MS;
        entries.removeIf(e -> e.timestamp < oldestAllowed);
    }

    private static void loadFromDisk() {
        if (historyFile == null || !historyFile.exists()) return;
        long now = System.currentTimeMillis();
        long oldestAllowed = now - MAX_RETENTION_MS;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(historyFile);
        for (String key : yml.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                List<String> raw = yml.getStringList(key);
                List<StatEntry> loaded = Collections.synchronizedList(new ArrayList<>());
                List<XpEntry> loadedXp = Collections.synchronizedList(new ArrayList<>());
                List<XpEntry> loadedCoins = Collections.synchronizedList(new ArrayList<>());
                List<CosmeticEntry> loadedCosmetics = Collections.synchronizedList(new ArrayList<>());
                for (String item : raw) {
                    String[] parts = item.split(":");
                    if (parts.length < 2) continue;
                    long ts = Long.parseLong(parts[0]);
                    if (ts < oldestAllowed) continue;
                    if ("XP".equals(parts[1]) && parts.length >= 3) {
                        int amt = Integer.parseInt(parts[2]);
                        if (amt > 0) loadedXp.add(new XpEntry(ts, amt));
                    } else if ("COINS".equals(parts[1]) && parts.length >= 3) {
                        int amt = Integer.parseInt(parts[2]);
                        if (amt > 0) loadedCoins.add(new XpEntry(ts, amt));
                    } else if ("COSMETIC".equals(parts[1]) && parts.length >= 3) {
                        String skinId = parts[2].trim().toUpperCase(Locale.ROOT);
                        if (!skinId.isEmpty()) loadedCosmetics.add(new CosmeticEntry(ts, skinId));
                    } else {
                        PlayerStatChangeEvent.StatType type = PlayerStatChangeEvent.StatType.valueOf(parts[1]);
                        loaded.add(new StatEntry(ts, type));
                    }
                }
                if (!loaded.isEmpty()) {
                    history.put(uuid, loaded);
                }
                if (!loadedXp.isEmpty()) {
                    xpHistory.put(uuid, loadedXp);
                }
                if (!loadedCoins.isEmpty()) {
                    coinsHistory.put(uuid, loadedCoins);
                }
                if (!loadedCosmetics.isEmpty()) {
                    cosmeticHistory.put(uuid, loadedCosmetics);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static void scheduleSave() {
        if (historyFile == null || BedWars.isShuttingDown()) return;
        if (saveScheduled.compareAndSet(false, true)) {
            Bukkit.getScheduler().runTaskLaterAsynchronously(BedWars.plugin, () -> {
                saveScheduled.set(false);
                writeSnapshotToDisk();
            }, 40L);
        }
    }

    private static void saveAsync() {
        if (historyFile == null || BedWars.isShuttingDown()) return;
        Bukkit.getScheduler().runTaskAsynchronously(BedWars.plugin, StatsHistory::writeSnapshotToDisk);
    }

    public static void saveSync() {
        if (historyFile == null) return;
        writeSnapshotToDisk();
    }

    private static void writeSnapshotToDisk() {
        long now = System.currentTimeMillis();
        long oldestAllowed = now - MAX_RETENTION_MS;
        YamlConfiguration yml = new YamlConfiguration();

        Set<UUID> allUuids = new HashSet<>(history.keySet());
        allUuids.addAll(xpHistory.keySet());
        allUuids.addAll(coinsHistory.keySet());
        allUuids.addAll(cosmeticHistory.keySet());

        for (UUID uuid : allUuids) {
            List<String> serialized = new ArrayList<>();
            List<StatEntry> list = history.get(uuid);
            if (list != null) {
                synchronized (list) {
                    list.removeIf(e -> e.timestamp < oldestAllowed);
                    for (StatEntry se : list) {
                        serialized.add(se.timestamp + ":" + se.type.name());
                    }
                }
            }
            List<XpEntry> xpList = xpHistory.get(uuid);
            if (xpList != null) {
                synchronized (xpList) {
                    xpList.removeIf(e -> e.timestamp < oldestAllowed);
                    for (XpEntry xe : xpList) {
                        serialized.add(xe.timestamp + ":XP:" + xe.amount);
                    }
                }
            }
            List<XpEntry> coinsList = coinsHistory.get(uuid);
            if (coinsList != null) {
                synchronized (coinsList) {
                    coinsList.removeIf(e -> e.timestamp < oldestAllowed);
                    for (XpEntry ce : coinsList) {
                        serialized.add(ce.timestamp + ":COINS:" + ce.amount);
                    }
                }
            }
            List<CosmeticEntry> cosmeticList = cosmeticHistory.get(uuid);
            if (cosmeticList != null) {
                synchronized (cosmeticList) {
                    cosmeticList.removeIf(e -> e.timestamp < oldestAllowed);
                    for (CosmeticEntry ce : cosmeticList) {
                        serialized.add(ce.timestamp + ":COSMETIC:" + ce.skinId);
                    }
                }
            }
            if (!serialized.isEmpty()) {
                yml.set(uuid.toString(), serialized);
            }
        }

        synchronized (FILE_LOCK) {
            try {
                yml.save(historyFile);
            } catch (IOException e) {
                BedWars.plugin.getLogger().log(Level.WARNING, "Failed to save stats history cache", e);
            }
        }
    }

    private static final class StatEntry {
        private final long timestamp;
        private final PlayerStatChangeEvent.StatType type;

        private StatEntry(long timestamp, PlayerStatChangeEvent.StatType type) {
            this.timestamp = timestamp;
            this.type = type;
        }
    }

    private static final class XpEntry {
        private final long timestamp;
        private final int amount;

        private XpEntry(long timestamp, int amount) {
            this.timestamp = timestamp;
            this.amount = amount;
        }
    }

    private static final class CosmeticEntry {
        private final long timestamp;
        private final String skinId;

        private CosmeticEntry(long timestamp, String skinId) {
            this.timestamp = timestamp;
            this.skinId = skinId;
        }
    }
}
