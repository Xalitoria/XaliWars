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

package com.tomkeuper.bedwars.utils;

import com.saicone.rtag.util.SkullTexture;
import com.tomkeuper.bedwars.BedWars;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Persistent + in-memory cache of player skin textures so player heads
 * (such as the hotbar Stats head) render immediately after server reboots
 * without showing rtag's placeholder download icon.
 */
public final class PlayerHeadCache implements Listener {

    private static PlayerHeadCache instance;
    private static final Map<UUID, String> textureCache = new ConcurrentHashMap<>();
    private static final Set<UUID> pendingFetches = ConcurrentHashMap.newKeySet();
    private static final Object FILE_LOCK = new Object();
    private static File cacheFile;

    private PlayerHeadCache() {
        File cacheDir = new File(BedWars.plugin.getDataFolder(), "Cache");
        if (!cacheDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            cacheDir.mkdirs();
        }
        cacheFile = new File(cacheDir, "player-heads.yml");
        loadFromDisk();
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
    }

    public static void init() {
        if (instance == null) {
            instance = new PlayerHeadCache();
        }
    }

    private static void loadFromDisk() {
        if (cacheFile == null || !cacheFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(cacheFile);
        for (String key : yml.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                String texture = yml.getString(key);
                if (texture != null && !texture.isEmpty()) {
                    textureCache.put(uuid, texture);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static void saveToDiskAsync() {
        if (cacheFile == null) return;
        Map<UUID, String> snapshot = Map.copyOf(textureCache);
        Bukkit.getScheduler().runTaskAsynchronously(BedWars.plugin, () -> {
            synchronized (FILE_LOCK) {
                YamlConfiguration yml = new YamlConfiguration();
                for (Map.Entry<UUID, String> entry : snapshot.entrySet()) {
                    yml.set(entry.getKey().toString(), entry.getValue());
                }
                try {
                    yml.save(cacheFile);
                } catch (IOException e) {
                    BedWars.plugin.getLogger().log(Level.WARNING, "Failed to save player head cache", e);
                }
            }
        });
    }

    public static void cacheTexture(@NotNull UUID uuid, @Nullable String base64) {
        if (base64 == null || base64.isEmpty()) return;
        String previous = textureCache.put(uuid, base64);
        if (!base64.equals(previous)) {
            saveToDiskAsync();
        }
    }

    @Nullable
    public static String getCachedTexture(@NotNull UUID uuid) {
        return textureCache.get(uuid);
    }

    @NotNull
    public static ItemStack getHead(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        String liveTexture = BedWars.nms.getPlayerSkinTexture(player);
        if (liveTexture != null && !liveTexture.isEmpty()) {
            cacheTexture(uuid, liveTexture);
            return BedWars.nms.createPlayerHead(player, liveTexture);
        }

        String cached = textureCache.get(uuid);
        if (cached != null && !cached.isEmpty()) {
            return BedWars.nms.createPlayerHead(player, cached);
        }

        // Neither live profile nor disk cache has a texture yet (e.g. first join on an offline-mode server):
        // return a clean player head now and fetch/cache the texture asynchronously, refreshing hotbar heads on completion.
        fetchAsyncAndRefresh(player);
        return BedWars.nms.createPlayerHead(player, null);
    }

    private static void fetchAsyncAndRefresh(@NotNull Player player) {
        UUID uuid = player.getUniqueId();
        if (!pendingFetches.add(uuid)) return;
        String lookupKey = player.getName();
        Bukkit.getScheduler().runTaskAsynchronously(BedWars.plugin, () -> {
            try {
                SkullTexture.getTextureValue(lookupKey, value -> {
                    if (value == null || value.isEmpty()) return;
                    cacheTexture(uuid, value);
                    Bukkit.getScheduler().runTask(BedWars.plugin, () -> {
                        Player online = Bukkit.getPlayer(uuid);
                        if (online == null || !online.isOnline()) return;
                        refreshHotbarHeads(online, value);
                    });
                });
            } catch (Throwable ignored) {
            } finally {
                pendingFetches.remove(uuid);
            }
        });
    }

    private static void refreshHotbarHeads(@NotNull Player player, @NotNull String base64) {
        ItemStack[] contents = player.getInventory().getContents();
        boolean updated = false;
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack current = contents[slot];
            if (current == null) continue;
            if (!BedWars.nms.isPlayerHead(current.getType().name(), current.getDurability())) continue;
            String action = BedWars.nms.getTag(current, "ACTION");
            if (action == null || action.isEmpty()) continue;

            ItemStack refreshed = BedWars.nms.createPlayerHead(player, base64);
            ItemMeta oldMeta = current.getItemMeta();
            if (oldMeta != null && refreshed.getItemMeta() instanceof SkullMeta newMeta) {
                if (oldMeta.hasDisplayName()) newMeta.setDisplayName(oldMeta.getDisplayName());
                if (oldMeta.hasLore()) newMeta.setLore(oldMeta.getLore());
                for (ItemFlag flag : oldMeta.getItemFlags()) {
                    newMeta.addItemFlags(flag);
                }
                for (var entry : oldMeta.getEnchants().entrySet()) {
                    newMeta.addEnchant(entry.getKey(), entry.getValue(), true);
                }
                refreshed.setItemMeta(newMeta);
            }
            refreshed = BedWars.nms.addCustomData(refreshed, action);
            refreshed = BedWars.nms.setTag(refreshed, "ACTION", action);
            player.getInventory().setItem(slot, refreshed);
            updated = true;
        }
        if (updated) {
            player.updateInventory();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        String liveTexture = BedWars.nms.getPlayerSkinTexture(p);
        if (liveTexture != null && !liveTexture.isEmpty()) {
            cacheTexture(p.getUniqueId(), liveTexture);
        } else if (!textureCache.containsKey(p.getUniqueId())) {
            fetchAsyncAndRefresh(p);
        }
    }
}
