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

package com.tomkeuper.bedwars.cosmetics;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.arena.GameState;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.language.Language;
import com.tomkeuper.bedwars.api.language.Messages;
import com.tomkeuper.bedwars.arena.Arena;
import com.tomkeuper.bedwars.configuration.Sounds;
import com.tomkeuper.bedwars.listeners.BreakPlace;
import com.tomkeuper.bedwars.listeners.chat.ChatFormatting;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Lobby Wood Cosmetic Shop:
 * Allows players to buy & equip Planks (500), Stripped Wood (750), Logs (1,000),
 * Stripped Logs (1,500), and Full Wood blocks (2,000) using BedWars coins.
 * Oak Planks is free and equipped by default.
 */
public final class WoodCosmeticManager implements Listener {

    public static final String DEFAULT_SKIN_ID = "OAK_PLANKS";

    private static WoodCosmeticManager instance;
    private static final Object FILE_LOCK = new Object();
    private static File dataFile;

    private static final Map<UUID, Set<String>> ownedSkins = new ConcurrentHashMap<>();
    private static final Map<UUID, String> equippedSkins = new ConcurrentHashMap<>();
    private static final Map<Category, List<WoodSkin>> catalog = new EnumMap<>(Category.class);
    private static final Map<String, WoodSkin> byMaterialName = new LinkedHashMap<>();

    private static final int[] ITEM_SLOTS = new int[]{
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    public enum Category {
        PLANKS("Planks", "OAK_PLANKS", 500, 2),
        STRIPPED_WOOD("Stripped Wood", "STRIPPED_OAK_WOOD", 750, 3),
        LOGS("Logs", "OAK_LOG", 1000, 4),
        STRIPPED_LOGS("Stripped Logs", "STRIPPED_OAK_LOG", 1500, 5),
        FULL_WOOD("Full Wood", "OAK_WOOD", 2000, 6);

        private final String displayName;
        private final String iconMaterial;
        private final int defaultPrice;
        private final int tabSlot;

        Category(String displayName, String iconMaterial, int defaultPrice, int tabSlot) {
            this.displayName = displayName;
            this.iconMaterial = iconMaterial;
            this.defaultPrice = defaultPrice;
            this.tabSlot = tabSlot;
        }
    }

    public static final class WoodSkin {
        private final String materialName;
        private final String displayName;
        private final Category category;
        private final int price;

        private WoodSkin(String materialName, String displayName, Category category, int price) {
            this.materialName = materialName;
            this.displayName = displayName;
            this.category = category;
            this.price = price;
        }

        public String getMaterialName() {
            return materialName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Category getCategory() {
            return category;
        }

        public int getPrice() {
            return price;
        }

        @Nullable
        public Material resolveMaterial() {
            return Material.matchMaterial(materialName);
        }
    }

    private WoodCosmeticManager() {
        Language.saveIfNotExists(Messages.GENERAL_CONFIGURATION_LOBBY_ITEMS_NAME.replace("%path%", "cosmetic-shop"), "&bShop &7(Right Click)");
        Language.saveIfNotExists(Messages.GENERAL_CONFIGURATION_LOBBY_ITEMS_LORE.replace("%path%", "cosmetic-shop"),
                Arrays.asList("&7Right-click to buy & equip", "&7BedWars wood cosmetics!"));

        buildCatalog();

        File cacheDir = new File(BedWars.plugin.getDataFolder(), "Cache");
        if (!cacheDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            cacheDir.mkdirs();
        }
        dataFile = new File(cacheDir, "wood-cosmetics.yml");
        loadFromDisk();

        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
        BedWars.nms.registerWoodPickupListener(WoodCosmeticManager::handleWoodPickup);
    }

    public static void init() {
        if (instance == null) {
            instance = new WoodCosmeticManager();
        }
    }

    private static void buildCatalog() {
        for (Category c : Category.values()) {
            catalog.put(c, new ArrayList<>());
        }

        // Planks (500 coins; Oak Planks is default & free)
        addSkin("OAK_PLANKS", "Oak Planks", Category.PLANKS, 0);
        addSkin("SPRUCE_PLANKS", "Spruce Planks", Category.PLANKS, 500);
        addSkin("BIRCH_PLANKS", "Birch Planks", Category.PLANKS, 500);
        addSkin("JUNGLE_PLANKS", "Jungle Planks", Category.PLANKS, 500);
        addSkin("ACACIA_PLANKS", "Acacia Planks", Category.PLANKS, 500);
        addSkin("DARK_OAK_PLANKS", "Dark Oak Planks", Category.PLANKS, 500);
        addSkin("MANGROVE_PLANKS", "Mangrove Planks", Category.PLANKS, 500);
        addSkin("CHERRY_PLANKS", "Cherry Planks", Category.PLANKS, 500);
        addSkin("PALE_OAK_PLANKS", "Pale Oak Planks", Category.PLANKS, 500);
        addSkin("BAMBOO_PLANKS", "Bamboo Planks", Category.PLANKS, 500);
        addSkin("BAMBOO_MOSAIC", "Bamboo Mosaic", Category.PLANKS, 500);
        addSkin("CRIMSON_PLANKS", "Crimson Planks", Category.PLANKS, 500);
        addSkin("WARPED_PLANKS", "Warped Planks", Category.PLANKS, 500);

        // Stripped Wood (6-sided stripped blocks, 750 coins)
        addSkin("STRIPPED_OAK_WOOD", "Stripped Oak Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_SPRUCE_WOOD", "Stripped Spruce Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_BIRCH_WOOD", "Stripped Birch Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_JUNGLE_WOOD", "Stripped Jungle Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_ACACIA_WOOD", "Stripped Acacia Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_DARK_OAK_WOOD", "Stripped Dark Oak Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_MANGROVE_WOOD", "Stripped Mangrove Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_CHERRY_WOOD", "Stripped Cherry Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_PALE_OAK_WOOD", "Stripped Pale Oak Wood", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_CRIMSON_HYPHAE", "Stripped Crimson Hyphae", Category.STRIPPED_WOOD, 750);
        addSkin("STRIPPED_WARPED_HYPHAE", "Stripped Warped Hyphae", Category.STRIPPED_WOOD, 750);

        // Logs (1,000 coins)
        addSkin("OAK_LOG", "Oak Log", Category.LOGS, 1000);
        addSkin("SPRUCE_LOG", "Spruce Log", Category.LOGS, 1000);
        addSkin("BIRCH_LOG", "Birch Log", Category.LOGS, 1000);
        addSkin("JUNGLE_LOG", "Jungle Log", Category.LOGS, 1000);
        addSkin("ACACIA_LOG", "Acacia Log", Category.LOGS, 1000);
        addSkin("DARK_OAK_LOG", "Dark Oak Log", Category.LOGS, 1000);
        addSkin("MANGROVE_LOG", "Mangrove Log", Category.LOGS, 1000);
        addSkin("CHERRY_LOG", "Cherry Log", Category.LOGS, 1000);
        addSkin("PALE_OAK_LOG", "Pale Oak Log", Category.LOGS, 1000);
        addSkin("BAMBOO_BLOCK", "Block of Bamboo", Category.LOGS, 1000);
        addSkin("CRIMSON_STEM", "Crimson Stem", Category.LOGS, 1000);
        addSkin("WARPED_STEM", "Warped Stem", Category.LOGS, 1000);

        // Stripped Logs (1,500 coins)
        addSkin("STRIPPED_OAK_LOG", "Stripped Oak Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_SPRUCE_LOG", "Stripped Spruce Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_BIRCH_LOG", "Stripped Birch Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_JUNGLE_LOG", "Stripped Jungle Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_ACACIA_LOG", "Stripped Acacia Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_DARK_OAK_LOG", "Stripped Dark Oak Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_MANGROVE_LOG", "Stripped Mangrove Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_CHERRY_LOG", "Stripped Cherry Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_PALE_OAK_LOG", "Stripped Pale Oak Log", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_BAMBOO_BLOCK", "Block of Stripped Bamboo", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_CRIMSON_STEM", "Stripped Crimson Stem", Category.STRIPPED_LOGS, 1500);
        addSkin("STRIPPED_WARPED_STEM", "Stripped Warped Stem", Category.STRIPPED_LOGS, 1500);

        // Full Wood blocks (6-sided bark, 2,000 coins)
        addSkin("OAK_WOOD", "Oak Wood", Category.FULL_WOOD, 2000);
        addSkin("SPRUCE_WOOD", "Spruce Wood", Category.FULL_WOOD, 2000);
        addSkin("BIRCH_WOOD", "Birch Wood", Category.FULL_WOOD, 2000);
        addSkin("JUNGLE_WOOD", "Jungle Wood", Category.FULL_WOOD, 2000);
        addSkin("ACACIA_WOOD", "Acacia Wood", Category.FULL_WOOD, 2000);
        addSkin("DARK_OAK_WOOD", "Dark Oak Wood", Category.FULL_WOOD, 2000);
        addSkin("MANGROVE_WOOD", "Mangrove Wood", Category.FULL_WOOD, 2000);
        addSkin("CHERRY_WOOD", "Cherry Wood", Category.FULL_WOOD, 2000);
        addSkin("PALE_OAK_WOOD", "Pale Oak Wood", Category.FULL_WOOD, 2000);
        addSkin("CRIMSON_HYPHAE", "Crimson Hyphae", Category.FULL_WOOD, 2000);
        addSkin("WARPED_HYPHAE", "Warped Hyphae", Category.FULL_WOOD, 2000);
    }

    private static void addSkin(String materialName, String displayName, Category category, int price) {
        if (Material.matchMaterial(materialName) == null) return;
        WoodSkin skin = new WoodSkin(materialName, displayName, category, price);
        catalog.get(category).add(skin);
        byMaterialName.put(materialName, skin);
    }

    public static boolean ownsSkin(@NotNull UUID uuid, @NotNull String materialName) {
        if (DEFAULT_SKIN_ID.equalsIgnoreCase(materialName)) return true;
        Set<String> set = ownedSkins.get(uuid);
        return set != null && set.contains(materialName.toUpperCase(Locale.ROOT));
    }

    @NotNull
    public static String getEquippedSkinId(@NotNull UUID uuid) {
        String id = equippedSkins.get(uuid);
        if (id == null || !byMaterialName.containsKey(id)) {
            return DEFAULT_SKIN_ID;
        }
        return id;
    }

    @Nullable
    public static Material getEquippedMaterial(@NotNull UUID uuid) {
        String id = getEquippedSkinId(uuid);
        Material mat = Material.matchMaterial(id);
        if (mat == null) {
            mat = Material.matchMaterial(DEFAULT_SKIN_ID);
        }
        return mat;
    }

    public static boolean isWoodCosmeticMaterial(@Nullable Material material) {
        if (material == null) return false;
        String name = material.name();
        if (byMaterialName.containsKey(name)) return true;
        return name.endsWith("_PLANKS")
                || name.endsWith("_LOG")
                || name.endsWith("_WOOD")
                || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE")
                || name.equals("BAMBOO_BLOCK")
                || name.equals("STRIPPED_BAMBOO_BLOCK")
                || name.equals("BAMBOO_MOSAIC")
                || name.equals("WOOD");
    }

    public static boolean isStrippableWood(@Nullable Material material) {
        if (material == null) return false;
        String name = material.name();
        if (name.startsWith("STRIPPED_")) return false;
        return name.endsWith("_LOG")
                || name.endsWith("_WOOD")
                || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE")
                || name.equals("BAMBOO_BLOCK");
    }

    private static void handleWoodPickup(@NotNull Player player, @NotNull Item itemEntity) {
        IArena arena = Arena.getArenaByPlayer(player);
        if (arena == null || arena.getStatus() != GameState.playing || !arena.isPlayer(player)) return;
        ItemStack stack = itemEntity.getItemStack();
        if (stack == null || !isWoodCosmeticMaterial(stack.getType())) return;
        Material equipped = getEquippedMaterial(player.getUniqueId());
        if (equipped != null && stack.getType() != equipped) {
            itemEntity.setItemStack(new ItemStack(equipped, stack.getAmount()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAxeStripLog(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = e.getClickedBlock();
        if (block == null || !isStrippableWood(block.getType())) return;
        ItemStack hand = e.getItem();
        if (hand == null || (!BedWars.nms.isAxe(hand) && !hand.getType().name().endsWith("_AXE"))) return;

        Player p = e.getPlayer();
        boolean inArena = Arena.getArenaByPlayer(p) != null
                || Arena.getArenaByIdentifier(block.getWorld().getName()) != null;
        boolean inLobby = BedWars.getLobbyWorld().equalsIgnoreCase(block.getWorld().getName())
                && !BreakPlace.isBuildSession(p);
        if (inArena || inLobby) {
            e.setCancelled(true);
        }
    }

    public static void unlockAndEquip(@NotNull UUID uuid, @NotNull String materialName) {
        String upper = materialName.toUpperCase(Locale.ROOT);
        boolean newlyUnlocked = ownedSkins.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet()).add(upper);
        equippedSkins.put(uuid, upper);
        if (newlyUnlocked && !DEFAULT_SKIN_ID.equalsIgnoreCase(upper)) {
            com.tomkeuper.bedwars.stats.StatsHistory.recordCosmeticUnlock(uuid, upper);
        }
        saveAsync();
    }

    /**
     * Revoke all unlocked wood shop cosmetics for a player and reset equipped skin to default Oak Planks.
     *
     * @return number of non-default unlocked skins removed.
     */
    public static int resetAll(@NotNull UUID uuid) {
        Set<String> removed = ownedSkins.remove(uuid);
        String prevEquipped = equippedSkins.remove(uuid);
        int count = 0;
        if (removed != null) {
            for (String skin : removed) {
                if (!DEFAULT_SKIN_ID.equalsIgnoreCase(skin)) {
                    count++;
                }
            }
        }
        if (count > 0 || (prevEquipped != null && !DEFAULT_SKIN_ID.equalsIgnoreCase(prevEquipped))) {
            saveAsync();
        }
        return count;
    }

    /**
     * Revoke specific wood shop cosmetics for a player (used by timed stat resets).
     * Resets equipped skin to Oak Planks if the currently equipped skin was revoked.
     *
     * @return number of owned skins actually removed.
     */
    public static int revokeSkins(@NotNull UUID uuid, @NotNull Collection<String> skinIds) {
        if (skinIds.isEmpty()) return 0;
        Set<String> owned = ownedSkins.get(uuid);
        if (owned == null || owned.isEmpty()) return 0;

        int removedCount = 0;
        for (String id : skinIds) {
            if (id == null) continue;
            String upper = id.toUpperCase(Locale.ROOT);
            if (DEFAULT_SKIN_ID.equalsIgnoreCase(upper)) continue;
            if (owned.remove(upper)) {
                removedCount++;
            }
        }
        if (owned.isEmpty()) {
            ownedSkins.remove(uuid);
        }
        String equipped = equippedSkins.get(uuid);
        if (equipped != null && !ownsSkin(uuid, equipped)) {
            equippedSkins.remove(uuid);
        }
        if (removedCount > 0) {
            saveAsync();
        }
        return removedCount;
    }

    public static void equip(@NotNull UUID uuid, @NotNull String materialName) {
        String upper = materialName.toUpperCase(Locale.ROOT);
        equippedSkins.put(uuid, upper);
        saveAsync();
    }

    public static void openGUI(@NotNull Player player) {
        openGUI(player, Category.PLANKS);
    }

    public static void openGUI(@NotNull Player player, @NotNull Category category) {
        WoodShopHolder holder = new WoodShopHolder(category);
        Inventory inv = Bukkit.createInventory(holder, 54, ChatColor.DARK_GRAY + "Wood Shop - " + category.displayName);
        holder.setInventory(inv);
        populate(player, holder);
        player.openInventory(inv);
    }

    private static void populate(@NotNull Player player, @NotNull WoodShopHolder holder) {
        Inventory inv = holder.getInventory();
        inv.clear();
        holder.slotSkins.clear();

        UUID uuid = player.getUniqueId();
        String equipped = getEquippedSkinId(uuid);
        double balance = BedWars.getEconomy().isEconomy() ? BedWars.getEconomy().getMoney(player) : 0.0;
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);

        // Top row category tabs (slots 2..6)
        Material grayPane = Material.matchMaterial("GRAY_STAINED_GLASS_PANE");
        Material greenPane = Material.matchMaterial("GREEN_STAINED_GLASS_PANE");
        if (grayPane == null) grayPane = Material.matchMaterial("STAINED_GLASS_PANE");
        if (greenPane == null) greenPane = grayPane;

        for (Category cat : Category.values()) {
            Material tabMat = Material.matchMaterial(cat.iconMaterial);
            if (tabMat == null) tabMat = Material.matchMaterial("OAK_PLANKS");
            if (tabMat == null) tabMat = Material.WOOD;

            ItemStack tab = new ItemStack(tabMat);
            if (cat == holder.category) {
                tab = BedWars.shop.enchantItem(tab);
            }
            ItemMeta meta = tab.getItemMeta();
            if (meta != null) {
                meta.setDisplayName((cat == holder.category ? ChatColor.GREEN : ChatColor.YELLOW) + cat.displayName);
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Price: " + ChatColor.GOLD + nf.format(cat.defaultPrice) + " Coins each");
                if (cat == Category.PLANKS) {
                    lore.add(ChatColor.GRAY + "(Oak Planks is free by default)");
                }
                lore.add("");
                lore.add(cat == holder.category ? ChatColor.GREEN + "Currently viewing!" : ChatColor.YELLOW + "Click to view!");
                meta.setLore(lore);
                tab.setItemMeta(meta);
            }
            inv.setItem(cat.tabSlot, tab);
        }

        // Separator row (slots 9..17)
        if (grayPane != null) {
            ItemStack sep = new ItemStack(grayPane);
            ItemMeta sepMeta = sep.getItemMeta();
            if (sepMeta != null) {
                sepMeta.setDisplayName(ChatColor.DARK_GRAY + "⇧ Categories / ⇩ Wood Skins");
                sep.setItemMeta(sepMeta);
            }
            for (int s = 9; s <= 17; s++) {
                inv.setItem(s, sep);
            }
            if (greenPane != null) {
                ItemStack sel = new ItemStack(greenPane);
                ItemMeta selMeta = sel.getItemMeta();
                if (selMeta != null) {
                    selMeta.setDisplayName(ChatColor.GREEN + holder.category.displayName);
                    sel.setItemMeta(selMeta);
                }
                inv.setItem(holder.category.tabSlot + 9, sel);
            }
        }

        // Populate wood skins for selected category
        List<WoodSkin> skins = catalog.getOrDefault(holder.category, Collections.emptyList());
        for (int i = 0; i < skins.size() && i < ITEM_SLOTS.length; i++) {
            WoodSkin skin = skins.get(i);
            Material mat = skin.resolveMaterial();
            if (mat == null) continue;

            int slot = ITEM_SLOTS[i];
            holder.slotSkins.put(slot, skin);

            boolean owned = ownsSkin(uuid, skin.materialName);
            boolean isEquipped = equipped.equalsIgnoreCase(skin.materialName);
            boolean canAfford = balance >= skin.price;

            ItemStack item = new ItemStack(mat);
            if (isEquipped) {
                item = BedWars.shop.enchantItem(item);
            }
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                ChatColor nameColor = isEquipped ? ChatColor.GREEN : (owned ? ChatColor.AQUA : (canAfford ? ChatColor.YELLOW : ChatColor.RED));
                meta.setDisplayName(nameColor + skin.displayName);

                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Replaces your in-game Wood");
                lore.add(ChatColor.GRAY + "block in the BedWars shop.");
                lore.add("");
                if (isEquipped) {
                    lore.add(ChatColor.GREEN + "EQUIPPED!");
                } else if (owned) {
                    lore.add(ChatColor.GREEN + "Owned");
                    lore.add(ChatColor.YELLOW + "Click to equip!");
                } else {
                    lore.add(ChatColor.GRAY + "Cost: " + ChatColor.GOLD + nf.format(skin.price) + " Coins");
                    lore.add("");
                    lore.add(canAfford ? ChatColor.YELLOW + "Click to purchase!" : ChatColor.RED + "You don't have enough coins!");
                }
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(slot, item);
        }

        // Bottom info bar: player coins (slot 49) & currently equipped preview (slot 45)
        ItemStack coinItem = new ItemStack(Material.GOLD_INGOT);
        ItemMeta coinMeta = coinItem.getItemMeta();
        if (coinMeta != null) {
            coinMeta.setDisplayName(ChatColor.GOLD + "Your Coins: " + ChatColor.YELLOW + nf.format((long) balance));
            coinItem.setItemMeta(coinMeta);
        }
        inv.setItem(49, coinItem);

        WoodSkin equippedSkin = byMaterialName.get(equipped);
        Material equippedMat = getEquippedMaterial(uuid);
        if (equippedMat != null) {
            ItemStack eqItem = BedWars.shop.enchantItem(new ItemStack(equippedMat));
            ItemMeta eqMeta = eqItem.getItemMeta();
            if (eqMeta != null) {
                String eqName = equippedSkin != null ? equippedSkin.displayName : "Oak Planks";
                eqMeta.setDisplayName(ChatColor.GREEN + "Equipped: " + ChatColor.WHITE + eqName);
                eqItem.setItemMeta(eqMeta);
            }
            inv.setItem(45, eqItem);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Inventory top = e.getView().getTopInventory();
        if (top == null || !(top.getHolder() instanceof WoodShopHolder)) return;

        e.setCancelled(true);
        if (e.getClickedInventory() == null || !e.getClickedInventory().equals(top)) return;

        Player player = (Player) e.getWhoClicked();
        WoodShopHolder holder = (WoodShopHolder) top.getHolder();
        int slot = e.getSlot();

        // Check category tab click
        for (Category cat : Category.values()) {
            if (slot == cat.tabSlot) {
                if (cat != holder.category) {
                    openGUI(player, cat);
                }
                return;
            }
        }

        // Check skin item click
        WoodSkin skin = holder.slotSkins.get(slot);
        if (skin == null) return;

        UUID uuid = player.getUniqueId();
        String equipped = getEquippedSkinId(uuid);
        if (equipped.equalsIgnoreCase(skin.materialName)) {
            BedWars.plugin.adventure().player(player).sendMessage(
                    ChatFormatting.parseLegacyMini("&e" + skin.displayName + " &eis already equipped!")
            );
            return;
        }

        if (ownsSkin(uuid, skin.materialName)) {
            equip(uuid, skin.materialName);
            Sounds.playSound(ConfigPath.SOUNDS_BOUGHT, player);
            BedWars.plugin.adventure().player(player).sendMessage(
                    ChatFormatting.parseLegacyMini("&aEquipped &6" + skin.displayName + "&a!")
            );
            populate(player, holder);
            player.updateInventory();
            return;
        }

        if (!BedWars.getEconomy().isEconomy()) {
            BedWars.plugin.adventure().player(player).sendMessage(
                    ChatFormatting.parseLegacyMini("&cEconomy is not enabled on this server!")
            );
            Sounds.playSound(ConfigPath.SOUNDS_INSUFF_MONEY, player);
            return;
        }

        double balance = BedWars.getEconomy().getMoney(player);
        if (balance < skin.price) {
            long missing = (long) Math.ceil(skin.price - balance);
            BedWars.plugin.adventure().player(player).sendMessage(
                    ChatFormatting.parseLegacyMini("&cYou don't have enough coins! You need &e"
                            + NumberFormat.getIntegerInstance(Locale.US).format(missing) + " &cmore coins.")
            );
            Sounds.playSound(ConfigPath.SOUNDS_INSUFF_MONEY, player);
            return;
        }

        BedWars.getEconomy().buyAction(player, skin.price);
        unlockAndEquip(uuid, skin.materialName);
        Sounds.playSound(ConfigPath.SOUNDS_BOUGHT, player);
        BedWars.plugin.adventure().player(player).sendMessage(
                ChatFormatting.parseLegacyMini("&aPurchased and equipped &6" + skin.displayName + " &afor &e"
                        + NumberFormat.getIntegerInstance(Locale.US).format(skin.price) + " Coins&a!")
        );
        populate(player, holder);
        player.updateInventory();
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (top != null && top.getHolder() instanceof WoodShopHolder) {
            e.setCancelled(true);
        }
    }

    private static void loadFromDisk() {
        if (dataFile == null || !dataFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(dataFile);
        for (String key : yml.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                ConfigurationSection sec = yml.getConfigurationSection(key);
                if (sec == null) continue;
                String eq = sec.getString("equipped");
                if (eq != null && !eq.isEmpty()) {
                    equippedSkins.put(uuid, eq.toUpperCase(Locale.ROOT));
                }
                List<String> owned = sec.getStringList("owned");
                if (!owned.isEmpty()) {
                    Set<String> set = ConcurrentHashMap.newKeySet();
                    for (String s : owned) {
                        set.add(s.toUpperCase(Locale.ROOT));
                    }
                    ownedSkins.put(uuid, set);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static void saveAsync() {
        if (dataFile == null || BedWars.isShuttingDown()) return;
        Bukkit.getScheduler().runTaskAsynchronously(BedWars.plugin, WoodCosmeticManager::writeToDisk);
    }

    public static void saveSync() {
        if (dataFile == null) return;
        writeToDisk();
    }

    private static void writeToDisk() {
        YamlConfiguration yml = new YamlConfiguration();
        Set<UUID> all = new HashSet<>(ownedSkins.keySet());
        all.addAll(equippedSkins.keySet());
        for (UUID uuid : all) {
            String path = uuid.toString();
            String eq = equippedSkins.get(uuid);
            if (eq != null) {
                yml.set(path + ".equipped", eq);
            }
            Set<String> owned = ownedSkins.get(uuid);
            if (owned != null && !owned.isEmpty()) {
                yml.set(path + ".owned", new ArrayList<>(owned));
            }
        }
        synchronized (FILE_LOCK) {
            try {
                yml.save(dataFile);
            } catch (IOException e) {
                BedWars.plugin.getLogger().log(Level.WARNING, "Failed to save wood cosmetics cache", e);
            }
        }
    }

    private static final class WoodShopHolder implements InventoryHolder {
        private final Category category;
        private Inventory inventory;
        private final Map<Integer, WoodSkin> slotSkins = new HashMap<>();

        private WoodShopHolder(Category category) {
            this.category = category;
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
