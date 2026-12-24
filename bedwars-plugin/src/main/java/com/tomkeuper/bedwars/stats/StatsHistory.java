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

    public static void clearAll(@NotNull UUID uuid) {
        if (history.remove(uuid) != null) {
            saveAsync();
        }
    }

    private static void pruneOld(List<StatEntry> entries, long now) {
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
                for (String item : raw) {
                    int sep = item.indexOf(':');
                    if (sep <= 0 || sep >= item.length() - 1) continue;
                    long ts = Long.parseLong(item.substring(0, sep));
                    if (ts < oldestAllowed) continue;
                    PlayerStatChangeEvent.StatType type = PlayerStatChangeEvent.StatType.valueOf(item.substring(sep + 1));
                    loaded.add(new StatEntry(ts, type));
                }
                if (!loaded.isEmpty()) {
                    history.put(uuid, loaded);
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

        for (Map.Entry<UUID, List<StatEntry>> entry : history.entrySet()) {
            List<StatEntry> list = entry.getValue();
            List<String> serialized = new ArrayList<>();
            synchronized (list) {
                list.removeIf(e -> e.timestamp < oldestAllowed);
                for (StatEntry se : list) {
                    serialized.add(se.timestamp + ":" + se.type.name());
                }
            }
            if (!serialized.isEmpty()) {
                yml.set(entry.getKey().toString(), serialized);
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
}
