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

package com.tomkeuper.bedwars.arena.team;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.arena.GameState;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.arena.team.ITeam;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.events.gameplay.GameStateChangeEvent;
import com.tomkeuper.bedwars.api.events.player.PlayerLeaveArenaEvent;
import com.tomkeuper.bedwars.api.language.Language;
import com.tomkeuper.bedwars.api.language.Messages;
import com.tomkeuper.bedwars.configuration.Sounds;
import com.tomkeuper.bedwars.listeners.chat.ChatFormatting;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TeamSelectorGUI implements Listener {

    public static final String PERMISSION = "bw.team.select";
    private static final String GUI_TITLE = ChatColor.DARK_GRAY + "Select a Team";

    private static TeamSelectorGUI instance;

    private static final Map<IArena, Map<UUID, ITeam>> selections = new ConcurrentHashMap<>();
    private static final Map<UUID, TeamSelectorHolder> openMenus = new ConcurrentHashMap<>();

    private TeamSelectorGUI() {
        Language.saveIfNotExists(Messages.GENERAL_CONFIGURATION_WAITING_ITEMS_NAME.replace("%path%", "team-selector"), "&aTeam Selector &7(Right Click)");
        Language.saveIfNotExists(Messages.GENERAL_CONFIGURATION_WAITING_ITEMS_LORE.replace("%path%", "team-selector"), Collections.singletonList("&7Right-click to choose your team!"));
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
    }

    public static void init() {
        if (instance == null) {
            instance = new TeamSelectorGUI();
        }
    }

    @Nullable
    public static ITeam getSelectedTeam(@NotNull IArena arena, @NotNull Player player) {
        Map<UUID, ITeam> arenaSelections = selections.get(arena);
        if (arenaSelections == null) return null;
        return arenaSelections.get(player.getUniqueId());
    }

    public static void clearArena(@NotNull IArena arena) {
        selections.remove(arena);
        List<UUID> toClose = new ArrayList<>();
        for (Map.Entry<UUID, TeamSelectorHolder> entry : openMenus.entrySet()) {
            if (entry.getValue().arena.equals(arena)) {
                toClose.add(entry.getKey());
            }
        }
        for (UUID uuid : toClose) {
            openMenus.remove(uuid);
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()
                    && p.getOpenInventory() != null
                    && p.getOpenInventory().getTopInventory() != null
                    && p.getOpenInventory().getTopInventory().getHolder() instanceof TeamSelectorHolder) {
                p.closeInventory();
            }
        }
    }

    public static void removePlayer(@NotNull IArena arena, @NotNull Player player) {
        Map<UUID, ITeam> arenaSelections = selections.get(arena);
        if (arenaSelections != null && arenaSelections.remove(player.getUniqueId()) != null) {
            refreshArena(arena);
        }
        openMenus.remove(player.getUniqueId());
    }

    public static void open(@NotNull Player player, @NotNull IArena arena) {
        if (!player.hasPermission(PERMISSION)) return;
        if (arena.getStatus() != GameState.waiting && arena.getStatus() != GameState.starting) return;

        int teamCount = arena.getTeams().size();
        int size = teamCount <= 7 ? 27 : (teamCount <= 14 ? 36 : 45);
        TeamSelectorHolder holder = new TeamSelectorHolder(arena);
        Inventory inv = Bukkit.createInventory(holder, size, GUI_TITLE);
        holder.setInventory(inv);

        populate(player, holder);
        openMenus.put(player.getUniqueId(), holder);
        player.openInventory(inv);
    }

    private static void refreshArena(@NotNull IArena arena) {
        for (Map.Entry<UUID, TeamSelectorHolder> entry : new ArrayList<>(openMenus.entrySet())) {
            TeamSelectorHolder holder = entry.getValue();
            if (!holder.arena.equals(arena)) continue;
            Player viewer = Bukkit.getPlayer(entry.getKey());
            if (viewer == null || !viewer.isOnline()) {
                openMenus.remove(entry.getKey());
                continue;
            }
            populate(viewer, holder);
            viewer.updateInventory();
        }
    }

    private static void populate(@NotNull Player viewer, @NotNull TeamSelectorHolder holder) {
        Inventory inv = holder.getInventory();
        inv.clear();
        holder.slotTeams.clear();

        IArena arena = holder.arena;
        List<ITeam> teams = arena.getTeams();
        int[] slots = computeTeamSlots(teams.size());
        Map<UUID, ITeam> arenaSelections = selections.getOrDefault(arena, Collections.emptyMap());
        ITeam viewerSelected = arenaSelections.get(viewer.getUniqueId());

        Material baseWool = Material.valueOf(BedWars.getForCurrentVersion("WOOL", "WOOL", "WHITE_WOOL"));
        Language lang = Language.getPlayerLanguage(viewer);

        for (int i = 0; i < teams.size() && i < slots.length; i++) {
            ITeam team = teams.get(i);
            int slot = slots[i];
            holder.slotTeams.put(slot, team);

            List<String> memberNames = new ArrayList<>();
            for (Map.Entry<UUID, ITeam> entry : arenaSelections.entrySet()) {
                if (entry.getValue().equals(team)) {
                    Player member = Bukkit.getPlayer(entry.getKey());
                    if (member != null && member.isOnline() && arena.isPlayer(member)) {
                        memberNames.add(member.getName());
                    }
                }
            }

            boolean isSelected = team.equals(viewerSelected);
            boolean isFull = memberNames.size() >= arena.getMaxInTeam();

            ItemStack item = BedWars.nms.colourItem(new ItemStack(baseWool, Math.max(1, memberNames.size())), team);
            if (isSelected) {
                item = BedWars.shop.enchantItem(item);
            }
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                String teamName = team.getDisplayName(lang);
                meta.setDisplayName(team.getColor().chat() + teamName + ChatColor.GRAY + " (" + memberNames.size() + "/" + arena.getMaxInTeam() + ")");
                List<String> lore = new ArrayList<>();
                if (memberNames.isEmpty()) {
                    lore.add(ChatColor.GRAY + "Empty");
                } else {
                    for (String name : memberNames) {
                        lore.add(ChatColor.GRAY + "- " + team.getColor().chat() + name);
                    }
                }
                lore.add("");
                if (isSelected) {
                    lore.add(ChatColor.GREEN + "Selected! " + ChatColor.GRAY + "(Click to leave)");
                } else if (isFull) {
                    lore.add(ChatColor.RED + "Team is full!");
                } else {
                    lore.add(ChatColor.YELLOW + "Click to join!");
                }
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(slot, item);
        }

        // Bottom-center button to clear team selection (assign random team)
        int randomSlot = inv.getSize() - 5;
        holder.randomSlot = randomSlot;
        ItemStack randomItem = new ItemStack(Material.NETHER_STAR);
        if (viewerSelected == null) {
            randomItem = BedWars.shop.enchantItem(randomItem);
        }
        ItemMeta randomMeta = randomItem.getItemMeta();
        if (randomMeta != null) {
            randomMeta.setDisplayName(ChatColor.AQUA + "Random Team");
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Let the game assign you");
            lore.add(ChatColor.GRAY + "to a team automatically.");
            lore.add("");
            lore.add(viewerSelected == null ? ChatColor.GREEN + "Selected!" : ChatColor.YELLOW + "Click to select!");
            randomMeta.setLore(lore);
            randomItem.setItemMeta(randomMeta);
        }
        inv.setItem(randomSlot, randomItem);
    }

    private static int[] computeTeamSlots(int count) {
        if (count <= 0) return new int[0];
        if (count == 2) return new int[]{12, 14};
        if (count == 3) return new int[]{11, 13, 15};
        if (count == 4) return new int[]{10, 12, 14, 16};
        if (count <= 7) {
            int start = 10 + (7 - count) / 2;
            int[] res = new int[count];
            for (int i = 0; i < count; i++) res[i] = start + i;
            return res;
        }
        if (count == 8) return new int[]{11, 12, 14, 15, 20, 21, 23, 24};
        int[] grid = new int[]{
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34
        };
        return Arrays.copyOf(grid, Math.min(count, grid.length));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Inventory top = e.getView().getTopInventory();
        if (top == null || !(top.getHolder() instanceof TeamSelectorHolder)) return;

        e.setCancelled(true);
        if (e.getClickedInventory() == null || !e.getClickedInventory().equals(top)) return;

        Player player = (Player) e.getWhoClicked();
        TeamSelectorHolder holder = (TeamSelectorHolder) top.getHolder();
        IArena arena = holder.arena;

        if (!player.hasPermission(PERMISSION)
                || !arena.isPlayer(player)
                || (arena.getStatus() != GameState.waiting && arena.getStatus() != GameState.starting)) {
            player.closeInventory();
            return;
        }

        int slot = e.getSlot();
        Map<UUID, ITeam> arenaSelections = selections.computeIfAbsent(arena, a -> new ConcurrentHashMap<>());

        if (slot == holder.randomSlot) {
            if (arenaSelections.remove(player.getUniqueId()) != null) {
                BedWars.plugin.adventure().player(player).sendMessage(
                        ChatFormatting.parseLegacyMini("&eYou will now be assigned to a random team.")
                );
                Sounds.playSound(ConfigPath.SOUNDS_BOUGHT, player);
                refreshArena(arena);
            }
            return;
        }

        ITeam clickedTeam = holder.slotTeams.get(slot);
        if (clickedTeam == null) return;

        ITeam current = arenaSelections.get(player.getUniqueId());
        Language lang = Language.getPlayerLanguage(player);

        if (clickedTeam.equals(current)) {
            arenaSelections.remove(player.getUniqueId());
            BedWars.plugin.adventure().player(player).sendMessage(
                    ChatFormatting.parseLegacyMini("&eYou left " + clickedTeam.getColor().chat() + clickedTeam.getDisplayName(lang) + " &eteam selection.")
            );
            Sounds.playSound(ConfigPath.SOUNDS_BOUGHT, player);
            refreshArena(arena);
            return;
        }

        int count = 0;
        for (Map.Entry<UUID, ITeam> entry : arenaSelections.entrySet()) {
            if (entry.getValue().equals(clickedTeam)) {
                Player member = Bukkit.getPlayer(entry.getKey());
                if (member != null && member.isOnline() && arena.isPlayer(member)) {
                    count++;
                }
            }
        }

        if (count >= arena.getMaxInTeam()) {
            BedWars.plugin.adventure().player(player).sendMessage(
                    ChatFormatting.parseLegacyMini("&cThat team is full!")
            );
            Sounds.playSound(ConfigPath.SOUNDS_INSUFF_MONEY, player);
            return;
        }

        arenaSelections.put(player.getUniqueId(), clickedTeam);
        BedWars.plugin.adventure().player(player).sendMessage(
                ChatFormatting.parseLegacyMini("&aYou selected " + clickedTeam.getColor().chat() + clickedTeam.getDisplayName(lang) + " &ateam!")
        );
        Sounds.playSound(ConfigPath.SOUNDS_BOUGHT, player);
        refreshArena(arena);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (top != null && top.getHolder() instanceof TeamSelectorHolder) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent e) {
        if (e.getInventory() != null && e.getInventory().getHolder() instanceof TeamSelectorHolder) {
            openMenus.remove(e.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onArenaLeave(PlayerLeaveArenaEvent e) {
        if (e.getArena() != null && e.getPlayer() != null) {
            removePlayer(e.getArena(), e.getPlayer());
        }
    }

    @EventHandler
    public void onGameStateChange(GameStateChangeEvent e) {
        if (e.getArena() == null) return;
        if (e.getNewState() == GameState.playing || e.getNewState() == GameState.restarting) {
            clearArena(e.getArena());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID uuid = e.getPlayer().getUniqueId();
        openMenus.remove(uuid);
        for (Map.Entry<IArena, Map<UUID, ITeam>> entry : selections.entrySet()) {
            if (entry.getValue().remove(uuid) != null) {
                refreshArena(entry.getKey());
            }
        }
    }

    private static final class TeamSelectorHolder implements InventoryHolder {
        private final IArena arena;
        private Inventory inventory;
        private final Map<Integer, ITeam> slotTeams = new HashMap<>();
        private int randomSlot = -1;

        private TeamSelectorHolder(IArena arena) {
            this.arena = arena;
        }

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
