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

package com.tomkeuper.bedwars.shop;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.configuration.ConfigManager;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.language.Language;
import com.tomkeuper.bedwars.api.language.Messages;
import com.tomkeuper.bedwars.api.shop.IShopManager;
import com.tomkeuper.bedwars.shop.listeners.*;
import com.tomkeuper.bedwars.shop.main.QuickBuyButton;
import com.tomkeuper.bedwars.shop.main.ShopCategory;
import com.tomkeuper.bedwars.shop.main.ShopIndex;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.PluginManager;

@SuppressWarnings("WeakerAccess")
public class ShopManager extends ConfigManager implements IShopManager {

    public static ShopIndex shop;

    public ShopManager() {
        super(BedWars.plugin, "default-shop", BedWars.plugin.getDataFolder().getPath() + "/Shops");
        saveDefaults();
        registerListeners();
    }

    private void saveDefaults() {
        getYml().options().header("Shop with quick buy and tiers");

        //quick buy
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_MATERIAL, BedWars.getForCurrentVersion("NETHER_STAR", "NETHER_STAR", "NETHER_STAR"));
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_AMOUNT, 1);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_DATA, 0);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_ENCHANTED, false);

        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_EMPTY_MATERIAL, BedWars.getForCurrentVersion("STAINED_GLASS_PANE", "STAINED_GLASS_PANE", "RED_STAINED_GLASS_PANE"));
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_EMPTY_AMOUNT, 1);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_EMPTY_DATA, 4);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_QUICK_BUY_EMPTY_ENCHANTED, false);

        //separator
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_MATERIAL, BedWars.getForCurrentVersion("STAINED_GLASS_PANE", "STAINED_GLASS_PANE", "GRAY_STAINED_GLASS_PANE"));
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_AMOUNT, 1);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_DATA, 7);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_ENCHANTED, false);

        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_MATERIAL, BedWars.getForCurrentVersion("STAINED_GLASS_PANE", "STAINED_GLASS_PANE", "GREEN_STAINED_GLASS_PANE"));
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_AMOUNT, 1);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_DATA, 13);
        getYml().addDefault(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_ENCHANTED, false);

        //specials
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_ENABLE, true);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_REMOVES_INVISIBILITY, false);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_MATERIAL, "SILVERFISH_SPAWN_EGG");
        if (!isFirstTime()) {
            String sfMat = getYml().getString(ConfigPath.SHOP_SPECIAL_SILVERFISH_MATERIAL);
            if ("SNOWBALL".equalsIgnoreCase(sfMat) || "SNOW_BALL".equalsIgnoreCase(sfMat)) {
                getYml().set(ConfigPath.SHOP_SPECIAL_SILVERFISH_MATERIAL, "SILVERFISH_SPAWN_EGG");
            }
        }
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_DATA, 0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_HEALTH, 8.0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_DAMAGE, 4.0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_SPEED, 0.25);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_DESPAWN, 15);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_SILVERFISH_PATH_FINDING_TICKS, 20);

        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_ENABLE, true);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_REMOVES_INVISIBILITY, false);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_MATERIAL, BedWars.getForCurrentVersion("MONSTER_EGG", "MONSTER_EGG", "HORSE_SPAWN_EGG"));
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_DATA, 0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_HEALTH, 100.0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_DESPAWN, 240);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_SPEED, 0.25);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_PATH_FINDING_TICKS, 20);

        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_ENABLE, true);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_REMOVES_INVISIBILITY, false);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_MATERIAL, "GHAST_SPAWN_EGG");
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_DATA, 0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_HEALTH, 40.0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_DESPAWN, 45);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_SPEED, 0.25);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_GHAST_PATH_FINDING_TICKS, 20);
        if (!isFirstTime() && getYml().getInt(ConfigPath.SHOP_SPECIAL_GHAST_DESPAWN) == 240) {
            getYml().set(ConfigPath.SHOP_SPECIAL_GHAST_DESPAWN, 45);
        }

        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_ENABLE, true);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_REMOVES_INVISIBILITY, false);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_MATERIAL, "CREEPER_SPAWN_EGG");
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_DATA, 0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_HEALTH, 20.0);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_DESPAWN, 30);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_SPEED, 0.25);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_CREEPER_PATH_FINDING_TICKS, 20);

        getYml().addDefault(ConfigPath.SHOP_SPECIAL_TOWER_ENABLE, true);
        getYml().addDefault(ConfigPath.SHOP_SPECIAL_TOWER_MATERIAL, BedWars.getForCurrentVersion("CHEST", "CHEST", "CHEST"));

        if (isFirstTime()) {
            //quick buy defaults
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element1.path", "blocks-category.category-content.wool");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element1.slot", 19);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element2.path", "melee-category.category-content.stone-sword");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element2.slot", 20);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element3.path", "armor-category.category-content.chainmail");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element3.slot", 21);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element4.path", "ranged-category.category-content.bow1");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element4.slot", 23);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element5.path", "potions-category.category-content.speed-potion");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element5.slot", 24);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element6.path", "utility-category.category-content.tnt");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element6.slot", 25);

            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element7.path", "blocks-category.category-content.wood");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element7.slot", 28);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element8.path", "melee-category.category-content.iron-sword");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element8.slot", 29);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element9.path", "armor-category.category-content.iron-armor");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element9.slot", 30);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element10.path", "tools-category.category-content.shears");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element10.slot", 31);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element11.path", "ranged-category.category-content.arrow");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element11.slot", 32);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element12.path", "potions-category.category-content.jump-potion");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element12.slot", 33);
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element13.path", "utility-category.category-content.water-bucket");
            getYml().addDefault(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element13.slot", 34);
        }

        //save default shop categories if the file was just generated
        //so the user can remove categories or add new ones
        if (isFirstTime()) {
            //BLOCKS CATEGORY
            addDefaultShopCategory(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, 1, BedWars.getForCurrentVersion("STAINED_CLAY", "STAINED_CLAY", "ORANGE_TERRACOTTA"), 1, 1, false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "wool", 19, "tier1",
                    BedWars.getForCurrentVersion("WOOL", "WOOL", "WHITE_WOOL"), 0, 16, false, 4, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "wool", "tier1", "wool", BedWars.getForCurrentVersion("WOOL", "WOOL", "WHITE_WOOL"),
                    0, 16, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "hay-bale", 20, "tier1",
                    "HAY_BLOCK", 0, 16, false, 8, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "hay-bale", "tier1", "hay-bale",
                    "HAY_BLOCK", 0, 16, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "clay", 21, "tier1",
                    BedWars.getForCurrentVersion("STAINED_CLAY", "STAINED_CLAY", "ORANGE_TERRACOTTA"), 1, 16, false, 12, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "clay", "tier1", "clay", BedWars.getForCurrentVersion("STAINED_CLAY", "STAINED_CLAY", "ORANGE_TERRACOTTA"),
                    1, 16, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "glass", 22, "tier1",
                    BedWars.getForCurrentVersion("GLASS", "GLASS", "GLASS"), 0, 4, false, 12, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "glass", "tier1", "glass", BedWars.getForCurrentVersion("GLASS", "GLASS", "GLASS"),
                    0, 4, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "sandstone", 23, "tier1",
                    "SANDSTONE", 0, 12, false, 8, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "sandstone", "tier1", "sandstone",
                    "SANDSTONE", 0, 12, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "stone", 24, "tier1",
                    BedWars.getForCurrentVersion("ENDER_STONE", "ENDER_STONE", "END_STONE"), 0, 16, false, 24, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "stone", "tier1", "stone", BedWars.getForCurrentVersion("ENDER_STONE", "ENDER_STONE", "END_STONE"),
                    0, 16, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "ladder", 25, "tier1",
                    BedWars.getForCurrentVersion("LADDER", "LADDER", "LADDER"), 0, 16, false, 4, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "ladder", "tier1", "ladder", BedWars.getForCurrentVersion("LADDER", "LADDER", "LADDER"),
                    0, 16, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "wood", 28, "tier1",
                    BedWars.getForCurrentVersion("WOOD", "WOOD", "OAK_PLANKS"), 0, 16, false, 4, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "wood", "tier1", "wood", BedWars.getForCurrentVersion("WOOD", "WOOD", "OAK_PLANKS"),
                    0, 16, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "obsidian", 29, "tier1",
                    BedWars.getForCurrentVersion("OBSIDIAN", "OBSIDIAN", "OBSIDIAN"), 0, 4, false, 4, "emerald", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "obsidian", "tier1", "obsidian", BedWars.getForCurrentVersion("OBSIDIAN", "OBSIDIAN", "OBSIDIAN"),
                    0, 4, "", "", "", false);
            //

            //MELEE CATEGORY
            addDefaultShopCategory(ConfigPath.SHOP_PATH_CATEGORY_MELEE, 2, BedWars.getForCurrentVersion("GOLD_SWORD", "GOLD_SWORD", "GOLDEN_SWORD"), 0, 1, false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stone-sword", 19, "tier1",
                    BedWars.getForCurrentVersion("STONE_SWORD", "STONE_SWORD", "STONE_SWORD"), 0, 1, false, 10, "iron", false, false, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stone-sword", "tier1", "stone-sword", BedWars.getForCurrentVersion("STONE_SWORD", "STONE_SWORD", "STONE_SWORD"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "iron-sword", 20, "tier1",
                    BedWars.getForCurrentVersion("IRON_SWORD", "IRON_SWORD", "IRON_SWORD"), 0, 1, false, 7, "gold", false, false, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "iron-sword", "tier1", "iron-sword", BedWars.getForCurrentVersion("IRON_SWORD", "IRON_SWORD", "IRON_SWORD"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "diamond-sword", 21, "tier1",
                    BedWars.getForCurrentVersion("DIAMOND_SWORD", "DIAMOND_SWORD", "DIAMOND_SWORD"), 0, 1, false, 4, "emerald", false, false, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "diamond-sword", "tier1", "diamond-sword", BedWars.getForCurrentVersion("DIAMOND_SWORD", "DIAMOND_SWORD", "DIAMOND_SWORD"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "netherite-sword", 22, "tier1",
                    "NETHERITE_SWORD", 0, 1, false, 6, "emerald", false, false, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "netherite-sword", "tier1", "netherite-sword",
                    "NETHERITE_SWORD", 0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "mace", 23, "tier1",
                    "MACE", 0, 1, false, 8, "emerald", false, false, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "mace", "tier1", "mace",
                    "MACE", 0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stick", 24, "tier1",
                    BedWars.getForCurrentVersion("STICK", "STICK", "STICK"), 0, 1, true, 5, "gold", false, false, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stick", "tier1", "stick", BedWars.getForCurrentVersion("STICK", "STICK", "STICK"),
                    0, 1, "KNOCKBACK 1", "", "", false);

            //ARMOR CATEGORY
            addDefaultShopCategory(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, 3, BedWars.getForCurrentVersion("CHAINMAIL_BOOTS", "CHAINMAIL_BOOTS", "CHAINMAIL_BOOTS"), 0, 1, false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "chainmail", 19, "tier1",
                    BedWars.getForCurrentVersion("CHAINMAIL_BOOTS", "CHAINMAIL_BOOTS", "CHAINMAIL_BOOTS"), 0, 1, false, 40, "iron", true, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "chainmail", "tier1", "boots", BedWars.getForCurrentVersion("CHAINMAIL_BOOTS", "CHAINMAIL_BOOTS", "CHAINMAIL_BOOTS"),
                    0, 1, "", "", "", true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "chainmail", "tier1", "leggings", BedWars.getForCurrentVersion("CHAINMAIL_LEGGINGS", "CHAINMAIL_LEGGINGS", "CHAINMAIL_LEGGINGS"),
                    0, 1, "", "", "", true);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "iron-armor", 20, "tier1",
                    BedWars.getForCurrentVersion("IRON_BOOTS", "IRON_BOOTS", "IRON_BOOTS"), 0, 1, false, 12, "gold", true, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "iron-armor", "tier1", "boots", BedWars.getForCurrentVersion("IRON_BOOTS", "IRON_BOOTS", "IRON_BOOTS"),
                    0, 1, "", "", "", true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "iron-armor", "tier1", "leggings", BedWars.getForCurrentVersion("IRON_LEGGINGS", "IRON_LEGGINGS", "IRON_LEGGINGS"),
                    0, 1, "", "", "", true);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "diamond-armor", 21, "tier1",
                    BedWars.getForCurrentVersion("DIAMOND_BOOTS", "DIAMOND_BOOTS", "DIAMOND_BOOTS"), 0, 1, false, 6, "emerald", true, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "diamond-armor", "tier1", "boots", BedWars.getForCurrentVersion("DIAMOND_BOOTS", "DIAMOND_BOOTS", "DIAMOND_BOOTS"),
                    0, 1, "", "", "", true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "diamond-armor", "tier1", "leggings", BedWars.getForCurrentVersion("DIAMOND_LEGGINGS", "DIAMOND_LEGGINGS", "DIAMOND_LEGGINGS"),
                    0, 1, "", "", "", true);

            //TOOLS CATEGORY
            addDefaultShopCategory(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, 4, BedWars.getForCurrentVersion("STONE_PICKAXE", "STONE_PICKAXE", "STONE_PICKAXE"), 0, 1, false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "shears", 19, "tier1",
                    BedWars.getForCurrentVersion("SHEARS", "SHEARS", "SHEARS"), 0, 1, false, 20, "iron", true, true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "shears", "tier1", "shears", BedWars.getForCurrentVersion("SHEARS", "SHEARS", "SHEARS"),
                    0, 1, "", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "shears", 19, "tier2",
                    BedWars.getForCurrentVersion("SHEARS", "SHEARS", "SHEARS"), 0, 1, true, 40, "iron", true, true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "shears", "tier2", "shears", BedWars.getForCurrentVersion("SHEARS", "SHEARS", "SHEARS"),
                    0, 1, "DIG_SPEED 2", "", "", false);

            //pickaxe
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", 20, "tier1",
                    BedWars.getForCurrentVersion("WOOD_PICKAXE", "WOOD_PICKAXE", "WOODEN_PICKAXE"), 0, 1, false, 10, "iron", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", "tier1", "wooden-pickaxe", BedWars.getForCurrentVersion("WOOD_PICKAXE", "WOOD_PICKAXE", "WOODEN_PICKAXE"),
                    0, 1, "", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", 20, "tier2",
                    BedWars.getForCurrentVersion("IRON_PICKAXE", "IRON_PICKAXE", "IRON_PICKAXE"), 0, 1, true, 10, "iron", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", "tier2", "iron-pickaxe", BedWars.getForCurrentVersion("IRON_PICKAXE", "IRON_PICKAXE", "IRON_PICKAXE"),
                    0, 1, "DIG_SPEED 2", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", 20, "tier3",
                    BedWars.getForCurrentVersion("GOLD_PICKAXE", "GOLD_PICKAXE", "GOLDEN_PICKAXE"), 0, 1, true, 3, "gold", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", "tier3", "gold-pickaxe", BedWars.getForCurrentVersion("GOLD_PICKAXE", "GOLD_PICKAXE", "GOLDEN_PICKAXE"),
                    0, 1, "DIG_SPEED 3,DAMAGE_ALL 2", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", 20, "tier4",
                    BedWars.getForCurrentVersion("DIAMOND_PICKAXE", "DIAMOND_PICKAXE", "DIAMOND_PICKAXE"), 0, 1, true, 6, "gold", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", "tier4", "diamond-pickaxe", BedWars.getForCurrentVersion("DIAMOND_PICKAXE", "DIAMOND_PICKAXE", "DIAMOND_PICKAXE"),
                    0, 1, "DIG_SPEED 3", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", 20, "tier5",
                    "NETHERITE_PICKAXE", 0, 1, true, 9, "gold", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", "tier5", "netherite-pickaxe",
                    "NETHERITE_PICKAXE", 0, 1, "DIG_SPEED 1", "", "", false);

            //axe
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", 21, "tier1",
                    BedWars.getForCurrentVersion("WOOD_AXE", "WOOD_AXE", "WOODEN_AXE"), 0, 1, false, 10, "iron", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", "tier1", "wooden-axe", BedWars.getForCurrentVersion("WOOD_AXE", "WOOD_AXE", "WOODEN_AXE"),
                    0, 1, "DIG_SPEED 1", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", 21, "tier2",
                    BedWars.getForCurrentVersion("IRON_AXE", "IRON_AXE", "IRON_AXE"), 0, 1, true, 10, "iron", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", "tier2", "iron-axe", BedWars.getForCurrentVersion("IRON_AXE", "IRON_AXE", "IRON_AXE"),
                    0, 1, "DIG_SPEED 1", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", 21, "tier3",
                    BedWars.getForCurrentVersion("GOLD_AXE", "GOLD_AXE", "GOLDEN_AXE"), 0, 1, true, 3, "gold", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", "tier3", "gold-axe", BedWars.getForCurrentVersion("GOLD_AXE", "GOLD_AXE", "GOLDEN_AXE"),
                    0, 1, "DIG_SPEED 2", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", 21, "tier4",
                    BedWars.getForCurrentVersion("DIAMOND_AXE", "DIAMOND_AXE", "DIAMOND_AXE"), 0, 1, true, 6, "gold", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", "tier4", "diamond-axe", BedWars.getForCurrentVersion("DIAMOND_AXE", "DIAMOND_AXE", "DIAMOND_AXE"),
                    0, 1, "DIG_SPEED 3", "", "", false);
            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", 21, "tier5",
                    "NETHERITE_AXE", 0, 1, true, 9, "gold", true, true);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", "tier5", "netherite-axe",
                    "NETHERITE_AXE", 0, 1, "DIG_SPEED 1", "", "", false);

            //RANGED CATEGORY
            addDefaultShopCategory(ConfigPath.SHOP_PATH_CATEGORY_RANGED, 5, BedWars.getForCurrentVersion("BOW", "BOW", "BOW"), 0, 1, false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "arrow", 19, "tier1",
                    BedWars.getForCurrentVersion("ARROW", "ARROW", "ARROW"), 0, 8, false, 2, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "arrow", "tier1", "arrows", BedWars.getForCurrentVersion("ARROW", "ARROW", "ARROW"),
                    0, 8, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "bow1", 20, "tier1",
                    BedWars.getForCurrentVersion("BOW", "BOW", "BOW"), 0, 1, false, 12, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "bow1", "tier1", "bow", BedWars.getForCurrentVersion("BOW", "BOW", "BOW"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "bow2", 21, "tier1",
                    BedWars.getForCurrentVersion("BOW", "BOW", "BOW"), 0, 1, true, 24, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "bow2", "tier1", "bow", BedWars.getForCurrentVersion("BOW", "BOW", "BOW"),
                    0, 1, "ARROW_DAMAGE 1", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "bow3", 22, "tier1",
                    BedWars.getForCurrentVersion("BOW", "BOW", "BOW"), 0, 1, true, 6, "emerald", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "bow3", "tier1", "bow", BedWars.getForCurrentVersion("BOW", "BOW", "BOW"),
                    0, 1, "ARROW_DAMAGE 1,ARROW_KNOCKBACK 1", "", "", false);

            //POTIONS CATEGORY
            addDefaultShopCategory(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, 6, BedWars.getForCurrentVersion("BREWING_STAND_ITEM", "BREWING_STAND_ITEM", "BREWING_STAND"), 0, 1, false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "jump-potion", 20, "tier1",
                    BedWars.getForCurrentVersion("POTION", "POTION", "POTION"), 11, 1, false, 1, "emerald", false, false);
            addBuyPotion(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "jump-potion", "tier1", "jump", BedWars.getForCurrentVersion("POTION", "POTION", "POTION"),
                    11, 1, "", "JUMP 45 5", "Jump Potion");

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "speed-potion", 19, "tier1",
                    BedWars.getForCurrentVersion("POTION", "POTION", "POTION"), 3, 1, false, 1, "emerald", false, false);
            addBuyPotion(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "speed-potion", "tier1", "speed", BedWars.getForCurrentVersion("POTION", "POTION", "POTION"),
                    3, 1, "", "SPEED 45 2", "Speed Potion");

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "invisibility", 21, "tier1",
                    BedWars.getForCurrentVersion("POTION", "POTION", "POTION"), 14, 1, false, 2, "emerald", false, false);
            addBuyPotion(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "invisibility", "tier1", "invisibility", BedWars.getForCurrentVersion("POTION", "POTION", "POTION"),
                    14, 1, "", "INVISIBILITY 30 1", "Invisibility Potion");

            //UTILITY CATEGORY
            addDefaultShopCategory(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, 7, BedWars.getForCurrentVersion("TNT", "TNT", "TNT"), 0, 1, false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "golden-apple", 19, "tier1",
                    BedWars.getForCurrentVersion("GOLDEN_APPLE", "GOLDEN_APPLE", "GOLDEN_APPLE"), 0, 1, false, 2, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "golden-apple", "tier1", "apple", BedWars.getForCurrentVersion("GOLDEN_APPLE", "GOLDEN_APPLE", "GOLDEN_APPLE"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "bedbug", 20, "tier1",
                    "SILVERFISH_SPAWN_EGG", 0, 1, false, 40, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "bedbug", "tier1", "bedbug", "SILVERFISH_SPAWN_EGG",
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "dream-defender", 21, "tier1",
                    BedWars.getForCurrentVersion("MONSTER_EGG", "MONSTER_EGG", "HORSE_SPAWN_EGG"), 0, 1, false, 120, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "dream-defender", "tier1", "defender", BedWars.getForCurrentVersion("MONSTER_EGG", "MONSTER_EGG", "HORSE_SPAWN_EGG"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "fireball", 22, "tier1",
                    BedWars.getForCurrentVersion("FIREBALL", "FIREBALL", "FIRE_CHARGE"), 0, 1, false, 50, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "fireball", "tier1", "fireball", BedWars.getForCurrentVersion("FIREBALL", "FIREBALL", "FIRE_CHARGE"),
                    0, 1, "", "", "Fireball", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "tnt", 23, "tier1",
                    BedWars.getForCurrentVersion("TNT", "TNT", "TNT"), 0, 1, false, 4, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "tnt", "tier1", "tnt", BedWars.getForCurrentVersion("TNT", "TNT", "TNT"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ender-pearl", 24, "tier1",
                    BedWars.getForCurrentVersion("ENDER_PEARL", "ENDER_PEARL", "ENDER_PEARL"), 0, 1, false, 4, "emerald", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ender-pearl", "tier1", "ender-pearl", BedWars.getForCurrentVersion("ENDER_PEARL", "ENDER_PEARL", "ENDER_PEARL"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "water-bucket", 25, "tier1",
                    BedWars.getForCurrentVersion("WATER_BUCKET", "WATER_BUCKET", "WATER_BUCKET"), 0, 1, false, 4, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "water-bucket", "tier1", "water-bucket", BedWars.getForCurrentVersion("WATER_BUCKET", "WATER_BUCKET", "WATER_BUCKET"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "bridge-egg", 28, "tier1",
                    BedWars.getForCurrentVersion("EGG", "EGG", "EGG"), 0, 1, false, 1, "emerald", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "bridge-egg", "tier1", "egg", BedWars.getForCurrentVersion("EGG", "EGG", "EGG"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "magic-milk", 29, "tier1",
                    BedWars.getForCurrentVersion("MILK_BUCKET", "MILK_BUCKET", "MILK_BUCKET"), 0, 1, false, 4, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "magic-milk", "tier1", "milk", BedWars.getForCurrentVersion("MILK_BUCKET", "MILK_BUCKET", "MILK_BUCKET"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "sponge", 30, "tier1",
                    BedWars.getForCurrentVersion("SPONGE", "SPONGE", "SPONGE"), 0, 1, false, 3, "gold", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "sponge", "tier1", "sponge", BedWars.getForCurrentVersion("SPONGE", "SPONGE", "SPONGE"),
                    0, 1, "", "", "", false);

            addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "tower", 31, "tier1",
                    BedWars.getForCurrentVersion("CHEST", "CHEST", "CHEST"), 0, 1, false, 24, "iron", false, false);
            addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "tower", "tier1", "tower", BedWars.getForCurrentVersion("CHEST", "CHEST", "CHEST"),
                    0, 1, "", "", "", false);

        }

        // Add new default items and upgrades for both fresh and existing shops
        if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS)) {
            if (!isFirstTime()) {
                String woodDisplayMat = ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".wood."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_ITEM_MATERIAL;
                String woodBuyMat = ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".wood."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1." + ConfigPath.SHOP_CONTENT_BUY_ITEMS_PATH + ".wood.material";
                if ("OAK_WOOD".equalsIgnoreCase(getYml().getString(woodDisplayMat))) {
                    getYml().set(woodDisplayMat, "OAK_PLANKS");
                }
                if ("OAK_WOOD".equalsIgnoreCase(getYml().getString(woodBuyMat))) {
                    getYml().set(woodBuyMat, "OAK_PLANKS");
                }
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".hay-bale")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "hay-bale", 20, "tier1",
                        "HAY_BLOCK", 0, 16, false, 8, "iron", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "hay-bale", "tier1", "hay-bale",
                        "HAY_BLOCK", 0, 16, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".hay-bale." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 20);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".clay")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".clay." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 21);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".glass")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".glass." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 22);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".sandstone")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "sandstone", 23, "tier1",
                        "SANDSTONE", 0, 12, false, 8, "gold", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "sandstone", "tier1", "sandstone",
                        "SANDSTONE", 0, 12, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".sandstone." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 23);
                String sandstoneCostPath = ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".sandstone."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
                String sandstoneCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".sandstone."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
                if (getYml().getInt(sandstoneCostPath) == 16 && "iron".equalsIgnoreCase(getYml().getString(sandstoneCurrencyPath))) {
                    getYml().set(sandstoneCostPath, 8);
                    getYml().set(sandstoneCurrencyPath, "gold");
                }
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stone")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stone." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 24);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".ladder")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".ladder." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 25);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".wood")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".wood." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 28);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".obsidian")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".obsidian." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 29);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pointed-dripstone")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "pointed-dripstone", 30, "tier1",
                        "POINTED_DRIPSTONE", 0, 4, false, 24, "iron", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "pointed-dripstone", "tier1", "pointed-dripstone",
                        "POINTED_DRIPSTONE", 0, 4, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pointed-dripstone." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 30);
                String dripstoneCostPath = ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pointed-dripstone."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
                String dripstoneCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pointed-dripstone."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
                if (getYml().getInt(dripstoneCostPath) == 16 && "iron".equalsIgnoreCase(getYml().getString(dripstoneCurrencyPath))) {
                    getYml().set(dripstoneCostPath, 24);
                }
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".oak-button")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".oak-button", null);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".packed-ice")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "packed-ice", 31, "tier1",
                        "PACKED_ICE", 0, 8, false, 8, "iron", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "packed-ice", "tier1", "packed-ice",
                        "PACKED_ICE", 0, 8, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".packed-ice." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 31);
            }
        }

        if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE)) {
            if (!isFirstTime()) {
                if ("melee-category.category-content.sword".equals(getYml().getString(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element2.path"))) {
                    getYml().set(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element2.path", "melee-category.category-content.stone-sword");
                }
                if ("melee-category.category-content.stick".equals(getYml().getString(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element8.path"))) {
                    getYml().set(ConfigPath.SHOP_QUICK_DEFAULTS_PATH + ".element8.path", "melee-category.category-content.iron-sword");
                }
                if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".sword")) {
                    getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".sword", null);
                }
                if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stick2")) {
                    getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stick2", null);
                }
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stone-sword")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stone-sword", 19, "tier1",
                        BedWars.getForCurrentVersion("STONE_SWORD", "STONE_SWORD", "STONE_SWORD"), 0, 1, false, 10, "iron", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stone-sword", "tier1", "stone-sword",
                        BedWars.getForCurrentVersion("STONE_SWORD", "STONE_SWORD", "STONE_SWORD"), 0, 1, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stone-sword." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 19);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".iron-sword")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "iron-sword", 20, "tier1",
                        BedWars.getForCurrentVersion("IRON_SWORD", "IRON_SWORD", "IRON_SWORD"), 0, 1, false, 7, "gold", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "iron-sword", "tier1", "iron-sword",
                        BedWars.getForCurrentVersion("IRON_SWORD", "IRON_SWORD", "IRON_SWORD"), 0, 1, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".iron-sword." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 20);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".diamond-sword")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "diamond-sword", 21, "tier1",
                        BedWars.getForCurrentVersion("DIAMOND_SWORD", "DIAMOND_SWORD", "DIAMOND_SWORD"), 0, 1, false, 4, "emerald", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "diamond-sword", "tier1", "diamond-sword",
                        BedWars.getForCurrentVersion("DIAMOND_SWORD", "DIAMOND_SWORD", "DIAMOND_SWORD"), 0, 1, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".diamond-sword." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 21);
                String dsCostPath = ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".diamond-sword."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
                String dsCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".diamond-sword."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
                if (getYml().getInt(dsCostPath) == 3 && "emerald".equalsIgnoreCase(getYml().getString(dsCurrencyPath))) {
                    getYml().set(dsCostPath, 4);
                }
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".netherite-sword")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "netherite-sword", 22, "tier1",
                        "NETHERITE_SWORD", 0, 1, false, 6, "emerald", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "netherite-sword", "tier1", "netherite-sword",
                        "NETHERITE_SWORD", 0, 1, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".netherite-sword." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 22);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".mace")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "mace", 23, "tier1",
                        "MACE", 0, 1, false, 8, "emerald", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "mace", "tier1", "mace",
                        "MACE", 0, 1, "", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".mace." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 23);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stick")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stick", 24, "tier1",
                        BedWars.getForCurrentVersion("STICK", "STICK", "STICK"), 0, 1, true, 5, "gold", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "stick", "tier1", "stick",
                        BedWars.getForCurrentVersion("STICK", "STICK", "STICK"), 0, 1, "KNOCKBACK 1", "", "", false);
            } else {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stick." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 24);
                String stickCostPath = ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stick."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
                String stickCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_MELEE + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".stick."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
                if (getYml().getInt(stickCostPath) == 10 && "gold".equalsIgnoreCase(getYml().getString(stickCurrencyPath))) {
                    getYml().set(stickCostPath, 5);
                }
            }
        }

        if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_ARMOR)) {
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_ARMOR + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".netherite-armor")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "netherite-armor", 22, "tier1",
                        "NETHERITE_BOOTS", 0, 1, false, 9, "emerald", true, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "netherite-armor", "tier1", "boots",
                        "NETHERITE_BOOTS", 0, 1, "", "", "", true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "netherite-armor", "tier1", "leggings",
                        "NETHERITE_LEGGINGS", 0, 1, "", "", "", true);
            }
        }

        if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS)) {
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".efficiency-shears")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".efficiency-shears", null);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".shears")) {
                String shearsBase = ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".shears.";
                getYml().set(shearsBase + ConfigPath.SHOP_CATEGORY_CONTENT_IS_PERMANENT, true);
                getYml().set(shearsBase + ConfigPath.SHOP_CATEGORY_CONTENT_IS_DOWNGRADABLE, true);
                getYml().set(shearsBase + ConfigPath.SHOP_CATEGORY_CONTENT_IS_UNBREAKABLE, true);
                if (!getYml().contains(shearsBase + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier2")) {
                    addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "shears", 19, "tier2",
                            BedWars.getForCurrentVersion("SHEARS", "SHEARS", "SHEARS"), 0, 1, true, 40, "iron", true, true, true);
                    addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "shears", "tier2", "shears",
                            BedWars.getForCurrentVersion("SHEARS", "SHEARS", "SHEARS"), 0, 1, "DIG_SPEED 2", "", "", false);
                }
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pickaxe")
                    && !getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pickaxe." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier5")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", 20, "tier5",
                        "NETHERITE_PICKAXE", 0, 1, true, 9, "gold", true, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "pickaxe", "tier5", "netherite-pickaxe",
                        "NETHERITE_PICKAXE", 0, 1, "DIG_SPEED 1", "", "", false);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".axe")
                    && !getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".axe." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier5")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", 21, "tier5",
                        "NETHERITE_AXE", 0, 1, true, 9, "gold", true, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_TOOLS, "axe", "tier5", "netherite-axe",
                        "NETHERITE_AXE", 0, 1, "DIG_SPEED 1", "", "", false);
            }
            if (!isFirstTime()) {
                if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".shears")) {
                    getYml().set(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".shears." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 19);
                }
                if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pickaxe")) {
                    getYml().set(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".pickaxe." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 20);
                }
                if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".axe")) {
                    getYml().set(ConfigPath.SHOP_PATH_CATEGORY_TOOLS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".axe." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, 21);
                }
            }
        }

        if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_RANGED)) {
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_RANGED + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".trident1")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident1", 23, "tier1",
                        "TRIDENT", 0, 1, false, 2, "emerald", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident1", "tier1", "trident",
                        "TRIDENT", 0, 1, "", "", "", false);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_RANGED + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".trident2")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident2", 24, "tier1",
                        "TRIDENT", 0, 1, true, 4, "emerald", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident2", "tier1", "trident",
                        "TRIDENT", 0, 1, "LOYALTY 1", "", "", false);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_RANGED + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".trident3")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident3", 25, "tier1",
                        "TRIDENT", 0, 1, true, 6, "emerald", false, false, true);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident3", "tier1", "trident",
                        "TRIDENT", 0, 1, "LOYALTY 2,RIPTIDE 1", "", "", false);
            }
        }

        if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_POTIONS)) {
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_POTIONS + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".invisibility-splash")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "invisibility-splash", 22, "tier1",
                        "SPLASH_POTION", 14, 1, false, 5, "emerald", false, false);
                addBuyPotion(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "invisibility-splash", "tier1", "invisibility-splash",
                        "SPLASH_POTION", 14, 1, "", "INVISIBILITY 25 1", "Invisibility Splash Potion");
            }
        }

        if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY)) {
            String gappleCostPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".golden-apple."
                    + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
            String gappleCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".golden-apple."
                    + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
            if (!isFirstTime()) {
                int gappleCost = getYml().getInt(gappleCostPath);
                String gappleCurrency = getYml().getString(gappleCurrencyPath);
                if ((gappleCost == 3 && "gold".equalsIgnoreCase(gappleCurrency))
                        || (gappleCost == 2 && "emerald".equalsIgnoreCase(gappleCurrency))) {
                    getYml().set(gappleCostPath, 2);
                    getYml().set(gappleCurrencyPath, "gold");
                }
            }
            String bridgeEggCostPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".bridge-egg."
                    + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
            String bridgeEggCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".bridge-egg."
                    + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
            if (!isFirstTime() && "emerald".equalsIgnoreCase(getYml().getString(bridgeEggCurrencyPath))
                    && (getYml().getInt(bridgeEggCostPath) == 3 || getYml().getInt(bridgeEggCostPath) == 2)) {
                getYml().set(bridgeEggCostPath, 1);
            }
            String fireballCostPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".fireball."
                    + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
            String fireballCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".fireball."
                    + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
            if (!isFirstTime() && getYml().getInt(fireballCostPath) == 40 && "iron".equalsIgnoreCase(getYml().getString(fireballCurrencyPath))) {
                getYml().set(fireballCostPath, 50);
            }
            if (getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".lava-bucket")) {
                getYml().set(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".lava-bucket", null);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".empty-bucket")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "empty-bucket", 32, "tier1",
                        "BUCKET", 0, 1, false, 1, "emerald", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "empty-bucket", "tier1", "empty-bucket",
                        "BUCKET", 0, 1, "", "", "&bReusable Bucket", false);
            } else {
                String bucketCostPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".empty-bucket."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
                String bucketCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".empty-bucket."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
                if (getYml().getInt(bucketCostPath) == 24 && "iron".equalsIgnoreCase(getYml().getString(bucketCurrencyPath))) {
                    getYml().set(bucketCostPath, 1);
                    getYml().set(bucketCurrencyPath, "emerald");
                }
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".wind-charge")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "wind-charge", 33, "tier1",
                        "WIND_CHARGE", 0, 4, false, 64, "iron", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "wind-charge", "tier1", "wind-charge",
                        "WIND_CHARGE", 0, 4, "", "", "", false);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".portable-team-chest")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "portable-team-chest", 34, "tier1",
                        "ENDER_CHEST", 0, 1, false, 16, "iron", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "portable-team-chest", "tier1", "portable-team-chest",
                        "ENDER_CHEST", 0, 1, "", "", "&aPortable Team Chest", false);
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".ghast")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ghast", 37, "tier1",
                        "GHAST_SPAWN_EGG", 0, 1, false, 20, "gold", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ghast", "tier1", "ghast",
                        "GHAST_SPAWN_EGG", 0, 1, "", "", "", false);
            }
            if (!isFirstTime()) {
                String bedbugDisplayMatPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".bedbug."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_ITEM_MATERIAL;
                String bedbugBuyMatPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".bedbug."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1." + ConfigPath.SHOP_CONTENT_BUY_ITEMS_PATH + ".bedbug.material";
                if ("SNOWBALL".equalsIgnoreCase(getYml().getString(bedbugDisplayMatPath)) || "SNOW_BALL".equalsIgnoreCase(getYml().getString(bedbugDisplayMatPath))) {
                    getYml().set(bedbugDisplayMatPath, "SILVERFISH_SPAWN_EGG");
                }
                if ("SNOWBALL".equalsIgnoreCase(getYml().getString(bedbugBuyMatPath)) || "SNOW_BALL".equalsIgnoreCase(getYml().getString(bedbugBuyMatPath))) {
                    getYml().set(bedbugBuyMatPath, "SILVERFISH_SPAWN_EGG");
                }
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".creeper-egg")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "creeper-egg", 38, "tier1",
                        "CREEPER_SPAWN_EGG", 0, 1, false, 16, "gold", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "creeper-egg", "tier1", "creeper-egg",
                        "CREEPER_SPAWN_EGG", 0, 1, "", "", "", false);
            } else {
                String creeperCostPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".creeper-egg."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
                String creeperCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".creeper-egg."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
                int existingCreeperCost = getYml().getInt(creeperCostPath);
                if ((existingCreeperCost == 8 || existingCreeperCost == 12) && "gold".equalsIgnoreCase(getYml().getString(creeperCurrencyPath))) {
                    getYml().set(creeperCostPath, 16);
                }
            }
            if (!getYml().contains(ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".ice-bridge")) {
                addCategoryContentTier(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ice-bridge", 39, "tier1",
                        "BLUE_ICE", 0, 1, false, 15, "gold", false, false);
                addBuyItem(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ice-bridge", "tier1", "ice-bridge",
                        "BLUE_ICE", 0, 1, "", "", "&bIce Bridge", false);
            } else {
                String iceBridgeCostPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".ice-bridge."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST;
                String iceBridgeCurrencyPath = ConfigPath.SHOP_PATH_CATEGORY_UTILITY + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".ice-bridge."
                        + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + ".tier1" + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY;
                if (getYml().getInt(iceBridgeCostPath) == 10 && "gold".equalsIgnoreCase(getYml().getString(iceBridgeCurrencyPath))) {
                    getYml().set(iceBridgeCostPath, 15);
                }
            }
        }

        if (getYml().get(ConfigPath.SHOP_PATH_CATEGORY_ARMOR + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".netherite-armor") != null) {
            getYml().addDefault(ConfigPath.SHOP_PATH_CATEGORY_ARMOR + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".netherite-armor" + "." + ConfigPath.SHOP_CATEGORY_CONTENT_WEIGHT, 3);
        }
        if (getYml().get(ConfigPath.SHOP_PATH_CATEGORY_ARMOR + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".diamond-armor") != null) {
            getYml().addDefault(ConfigPath.SHOP_PATH_CATEGORY_ARMOR + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".diamond-armor" + "." + ConfigPath.SHOP_CATEGORY_CONTENT_WEIGHT, 2);
        }
        if (getYml().get(ConfigPath.SHOP_PATH_CATEGORY_ARMOR + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".iron-armor") != null) {
            getYml().addDefault(ConfigPath.SHOP_PATH_CATEGORY_ARMOR + ConfigPath.SHOP_CATEGORY_CONTENT_PATH + ".iron-armor" + "." + ConfigPath.SHOP_CATEGORY_CONTENT_WEIGHT, 1);
        }

        //try materials
        try {
            String material = getYml().getString(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_MATERIAL);
            BedWars.debug(ConfigPath.SHOP_SPECIAL_IRON_GOLEM_MATERIAL + " is set to: " + material);
            Material.valueOf(material);
        } catch (Exception ex) {
            BedWars.plugin.getLogger().severe("Invalid material at " + ConfigPath.SHOP_SPECIAL_IRON_GOLEM_MATERIAL);
        }
        try {
            String material = getYml().getString(ConfigPath.SHOP_SPECIAL_SILVERFISH_MATERIAL);
            BedWars.debug(ConfigPath.SHOP_SPECIAL_SILVERFISH_MATERIAL + " is set to: " + material);
            Material.valueOf(material);
        } catch (Exception ex) {
            BedWars.plugin.getLogger().severe("Invalid material at " + ConfigPath.SHOP_SPECIAL_SILVERFISH_MATERIAL);
        }
        try {
            String material = getYml().getString(ConfigPath.SHOP_SPECIAL_GHAST_MATERIAL);
            BedWars.debug(ConfigPath.SHOP_SPECIAL_GHAST_MATERIAL + " is set to: " + material);
            Material.valueOf(material);
        } catch (Exception ex) {
            BedWars.plugin.getLogger().severe("Invalid material at " + ConfigPath.SHOP_SPECIAL_GHAST_MATERIAL);
        }
        try {
            String material = getYml().getString(ConfigPath.SHOP_SPECIAL_CREEPER_MATERIAL);
            BedWars.debug(ConfigPath.SHOP_SPECIAL_CREEPER_MATERIAL + " is set to: " + material);
            Material.valueOf(material);
        } catch (Exception ex) {
            BedWars.plugin.getLogger().severe("Invalid material at " + ConfigPath.SHOP_SPECIAL_CREEPER_MATERIAL);
        }

        getYml().options().copyDefaults(true);
        save();
    }

    public void loadShop() {
        ensureDefaultShopMessages();

        //Quick Buy Button
        ItemStack button = BedWars.nms.createItemStack(getYml().getString(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_MATERIAL),
                getYml().getInt(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_AMOUNT), (short) getYml().getInt(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_DATA));
        if (getYml().getBoolean(ConfigPath.SHOP_SETTINGS_QUICK_BUY_BUTTON_ENCHANTED)) button = enchantItem(button);
        QuickBuyButton qbb = new QuickBuyButton(0, button, Messages.SHOP_QUICK_BUY_NAME, Messages.SHOP_QUICK_BUY_LORE);

        //Separator
        ItemStack separatorStandard = BedWars.nms.createItemStack(getYml().getString(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_MATERIAL),
                getYml().getInt(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_AMOUNT), (short) getYml().getInt(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_DATA));
        if (getYml().getBoolean(ConfigPath.SHOP_SETTINGS_SEPARATOR_REGULAR_ENCHANTED))
            separatorStandard = enchantItem(separatorStandard);
        ItemStack separatorSelected = BedWars.nms.createItemStack(getYml().getString(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_MATERIAL),
                getYml().getInt(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_AMOUNT), (short) getYml().getInt(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_DATA));
        if (getYml().getBoolean(ConfigPath.SHOP_SETTINGS_SEPARATOR_SELECTED_ENCHANTED))
            separatorSelected = enchantItem(separatorSelected);

        shop = new ShopIndex(Messages.SHOP_INDEX_NAME, qbb, Messages.SHOP_SEPARATOR_NAME, Messages.SHOP_SEPARATOR_LORE, separatorSelected, separatorStandard);

        for (String s : getYml().getConfigurationSection("").getKeys(false)) {
            if (s.equalsIgnoreCase(ConfigPath.SHOP_SETTINGS_PATH)) continue;
            if (s.equals(ConfigPath.SHOP_QUICK_DEFAULTS_PATH)) continue;
            if (s.equalsIgnoreCase(ConfigPath.SHOP_SPECIALS_PATH)) continue;
            ShopCategory sc = new ShopCategory(s, getYml(), "default-" + s); // Identify shop with default name + shop name
            if (sc.isLoaded()) shop.addShopCategory(sc);
        }

        // Clear any previous caches and pre-resolve for already enabled arenas (if any)
        try {
            shop.clearAllCaches();
        } catch (Throwable ignored) {}
        try {
            for (com.tomkeuper.bedwars.api.arena.IArena a : com.tomkeuper.bedwars.arena.Arena.getArenas()) {
                shop.preResolveForArena(a);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Load override shop files (arena/group specific) directly, without OverrideShop helper.
     */
    public void loadOverrides() {
        java.io.File dir = new java.io.File(BedWars.plugin.getDataFolder(), "/Shops");
        if (!dir.exists()) return;
        java.io.File[] files = dir.listFiles();
        if (files == null) return;
        for (java.io.File file : files) {
            if (!file.isFile()) continue;
            if (!file.getName().endsWith(".yml")) continue;
            if (file.getName().equalsIgnoreCase("default-shop.yml")) continue;
            String name = file.getName().replace(".yml", "");
            org.bukkit.configuration.file.YamlConfiguration yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
            for (String s : yml.getConfigurationSection("").getKeys(false)) {
                BedWars.debug("adding shop category: " + s);
                if (s.equalsIgnoreCase(ConfigPath.SHOP_SETTINGS_PATH)) continue;
                if (s.equals(ConfigPath.SHOP_QUICK_DEFAULTS_PATH)) continue;
                if (s.equalsIgnoreCase(ConfigPath.SHOP_SPECIALS_PATH)) continue;
                ShopCategory sc = new ShopCategory(s, yml, name + "-" + s);
                if (sc.isLoaded()) shop.addShopCategory(sc);
            }
        }
        // After loading overrides, clear caches and pre-resolve for enabled arenas
        try {
            shop.clearAllCaches();
        } catch (Throwable ignored) {}
        try {
            for (com.tomkeuper.bedwars.api.arena.IArena a : com.tomkeuper.bedwars.arena.Arena.getArenas()) {
                shop.preResolveForArena(a);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Hide the item details like enchants, attributes etc.
     */
    @Override
    public ItemMeta hideItemDetails(ItemMeta im) {
        if (im != null) {
            im.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_POTION_EFFECTS, ItemFlag.HIDE_DESTROYS, ItemFlag.HIDE_PLACED_ON);
        }
        return im;
    }

    /**
     * Enchant item stack and hide details
     */
    @Override
    public ItemStack enchantItem(ItemStack itemStack) {
        ItemStack i = new ItemStack(itemStack);
        ItemMeta im = i.getItemMeta();
        if (im != null) {
            im.addEnchant(Enchantment.ARROW_DAMAGE, 1, true);
            i.setItemMeta(BedWars.shop.hideItemDetails(im));
        }
        return i;
    }

    /**
     * Initialize a shop category to config
     */
    @SuppressWarnings("SameParameterValue")
    private void addDefaultShopCategory(String path, int slot, String material, int data, int amount, boolean enchant) {
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_SLOT, slot);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_ITEM_MATERIAL, material);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_ITEM_DATA, data);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_ITEM_AMOUNT, amount);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_ITEM_ENCHANTED, enchant);
    }

    /**
     * Create a tier for a shop content
     */
    @Override
    public void addCategoryContentTier(String path, String contentName, int contentSlot, String tierName, String tierMaterial, int tierData, int amount, boolean enchant, int tierCost, String tierCurrency, boolean permanent,
                                       boolean downgradable) {
        path += ConfigPath.SHOP_CATEGORY_CONTENT_PATH + "." + contentName + ".";
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, contentSlot);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_CONTENT_IS_PERMANENT, permanent);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_CONTENT_IS_DOWNGRADABLE, downgradable);
        path += ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + "." + tierName;
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_MATERIAL, tierMaterial);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_DATA, tierData);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_AMOUNT, amount);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_ENCHANTED, enchant);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST, tierCost);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY, tierCurrency);
    }

    /**
     * Create a tier for a shop content (unbreakable)
     * Comment: Reason I made a new function; not all items can be unbreakable, thus shouldn't have the option.
     */
    @Override
    public void addCategoryContentTier(String path, String contentName, int contentSlot, String tierName, String tierMaterial, int tierData, int amount, boolean enchant, int tierCost, String tierCurrency, boolean permanent,
                                       boolean downgradable, boolean unbreakable) {
        path += ConfigPath.SHOP_CATEGORY_CONTENT_PATH + "." + contentName + ".";
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_SLOT, contentSlot);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_CONTENT_IS_PERMANENT, permanent);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_CONTENT_IS_DOWNGRADABLE, downgradable);
        getYml().addDefault(path + ConfigPath.SHOP_CATEGORY_CONTENT_IS_UNBREAKABLE, unbreakable);
        path += ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + "." + tierName;
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_MATERIAL, tierMaterial);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_DATA, tierData);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_AMOUNT, amount);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_ITEM_ENCHANTED, enchant);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_COST, tierCost);
        getYml().addDefault(path + ConfigPath.SHOP_CONTENT_TIER_SETTINGS_CURRENCY, tierCurrency);
    }

    /**
     * Add buy items to a content tier
     */
    @Override
    public void addBuyItem(String path, String contentName, String tierName, String item, String material, int data, int amount, String enchant, String potion, String itemName, boolean autoEquip) {
        path += ConfigPath.SHOP_CATEGORY_CONTENT_PATH + "." + contentName + "." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + "." + tierName + "." + ConfigPath.SHOP_CONTENT_BUY_ITEMS_PATH + "." + item + ".";
        getYml().addDefault(path + "material", material);
        getYml().addDefault(path + "data", data);
        getYml().addDefault(path + "amount", amount);
        if (!enchant.isEmpty()) {
            getYml().addDefault(path + "enchants", enchant);
        }
        if (!potion.isEmpty()) {
            getYml().addDefault(path + "potion", potion);
        }
        if (autoEquip) {
            getYml().addDefault(path + "auto-equip", true);
        }
        if (!itemName.isEmpty()) {
            getYml().addDefault(path + "name", itemName);
        }
    }

    /**
     * Add buy potions to a content tier
     */
    @Override
    public void addBuyPotion(String path, String contentName, String tierName, String item, String material, int data, int amount, String enchant, String potion, String itemName) {
        path += ConfigPath.SHOP_CATEGORY_CONTENT_PATH + "." + contentName + "." + ConfigPath.SHOP_CATEGORY_CONTENT_CONTENT_TIERS + "." + tierName + "." + ConfigPath.SHOP_CONTENT_BUY_ITEMS_PATH + "." + item + ".";
        getYml().addDefault(path + "material", material);
        getYml().addDefault(path + "data", data);
        getYml().addDefault(path + "amount", amount);
        if (!enchant.isEmpty()) {
            getYml().addDefault(path + "enchants", enchant);
        }
        if (!potion.isEmpty()) {
            getYml().addDefault(path + "potion", potion);
        }
        getYml().addDefault(path + "potion-color", "");
        if (!itemName.isEmpty()) {
            getYml().addDefault(path + "name", itemName);
        }
    }

    private void ensureDefaultShopMessages() {
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "pointed-dripstone", "%bw_color%Pointed Dripstone",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Sharp stalactites to trap or", "&7damage falling enemies.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "packed-ice", "%bw_color%Packed Ice",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Slippery ice that never melts.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "hay-bale", "%bw_color%Hay Bale",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Great for fall damage reduction", "&7when landing from heights!", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_BLOCKS, "sandstone", "%bw_color%Blast-Proof Sandstone",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Immune to TNT, Creeper, and", "&7Fireball explosions.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        String sandstoneNamePath = Messages.SHOP_CONTENT_TIER_ITEM_NAME.replace("%category%", ConfigPath.SHOP_PATH_CATEGORY_BLOCKS).replace("%content%", "sandstone");
        String sandstoneLorePath = Messages.SHOP_CONTENT_TIER_ITEM_LORE.replace("%category%", ConfigPath.SHOP_PATH_CATEGORY_BLOCKS).replace("%content%", "sandstone");
        String glassLorePath = Messages.SHOP_CONTENT_TIER_ITEM_LORE.replace("%category%", ConfigPath.SHOP_PATH_CATEGORY_BLOCKS).replace("%content%", "glass");
        for (Language lang : Language.getLanguages()) {
            if ("%bw_color%Sandstone".equals(lang.getYml().getString(sandstoneNamePath))) {
                lang.set(sandstoneNamePath, "%bw_color%Blast-Proof Sandstone");
            }
            java.util.List<String> existingSandstoneLore = lang.getYml().getStringList(sandstoneLorePath);
            if (existingSandstoneLore != null && (existingSandstoneLore.contains("&7Solid block to defend your bed.")
                    || existingSandstoneLore.contains("&7Immune to TNT and Creeper"))) {
                lang.set(sandstoneLorePath, java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Immune to TNT, Creeper, and", "&7Fireball explosions.", "", "%bw_quick_buy%", "%bw_buy_status%"));
            }
            java.util.List<String> existingGlassLore = lang.getYml().getStringList(glassLorePath);
            if (existingGlassLore != null && existingGlassLore.contains("&7Immune to explosions.")) {
                lang.set(glassLorePath, java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Immune to TNT and Fireball", "&7explosions (vulnerable to Creepers).", "", "%bw_quick_buy%", "%bw_buy_status%"));
            }
        }
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "netherite-sword", "%bw_color%Netherite Sword",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_MELEE, "mace", "%bw_color%Mace",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Deal devastating smash damage", "&7when falling onto enemies.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        String shearsNamePath = Messages.SHOP_CONTENT_TIER_ITEM_NAME.replace("%category%", ConfigPath.SHOP_PATH_CATEGORY_TOOLS).replace("%content%", "shears");
        String shearsLorePath = Messages.SHOP_CONTENT_TIER_ITEM_LORE.replace("%category%", ConfigPath.SHOP_PATH_CATEGORY_TOOLS).replace("%content%", "shears");
        for (Language lang : Language.getLanguages()) {
            if ("%bw_color%Permanent Shears".equals(lang.getYml().getString(shearsNamePath))) {
                lang.set(shearsNamePath, "%bw_color%Shears %bw_tier%");
                lang.set(shearsLorePath, java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "&7Tier: &e%bw_tier%",
                        "", "&7This is an upgradable item.", "&7It will lose 1 tier upon", "&7death!",
                        "", "&7You will permanently", "&7respawn with at least the", "&7lowest tier.",
                        "", "%bw_quick_buy%", "%bw_buy_status%"));
            }
        }
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_ARMOR, "netherite-armor", "%bw_color%Permanent Netherite Armor",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Netherite leggings and boots", "&7which you will always spawn with.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident1", "%bw_color%Trident",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident2", "%bw_color%Trident (Loyalty I)",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_RANGED, "trident3", "%bw_color%Trident (Loyalty II, Riptide I)",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_POTIONS, "invisibility-splash", "%bw_color%Splash Invisibility Potion (25 seconds)",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Throw to grant 25 seconds of", "&7invisibility on impact.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "wind-charge", "%bw_color%Wind Charge",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Launch a burst of wind to", "&7knock back enemies or boost", "&7your jumps.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "portable-team-chest", "%bw_color%Portable Team Chest",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Right-click anywhere to access", "&7your team's shared base chest.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "empty-bucket", "%bw_color%Empty Bucket",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Reusable bucket to pick up and", "&7place existing water.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ghast", "%bw_color%Ghast",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Ghast to help defend your", "&7base. Lasts 45 seconds.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        String ghastLorePath = Messages.SHOP_CONTENT_TIER_ITEM_LORE.replace("%category%", ConfigPath.SHOP_PATH_CATEGORY_UTILITY).replace("%content%", "ghast");
        for (Language lang : Language.getLanguages()) {
            java.util.List<String> currentLore = lang.getYml().getStringList(ghastLorePath);
            if (currentLore.contains("&7base. Lasts 4 minutes.")) {
                java.util.List<String> updatedLore = new java.util.ArrayList<>(currentLore.size());
                for (String line : currentLore) {
                    updatedLore.add(line.replace("Lasts 4 minutes.", "Lasts 45 seconds."));
                }
                lang.set(ghastLorePath, updatedLore);
            }
        }
        Language.saveIfNotExists(Messages.SHOP_UTILITY_NPC_GHAST_NAME, "%bw_team_color%%bw_despawn_time%s &8[ %bw_team_color%%bw_health%&8]");
        Language.saveIfNotExists(Messages.PLAYER_DIE_GHAST_REGULAR, "%bw_player_color%%bw_player% &7was killed by %bw_killer_color%%bw_killer_team_name%'s &7Ghast!");
        Language.saveIfNotExists(Messages.PLAYER_DIE_GHAST_FINAL_KILL, "%bw_player_color%%bw_player% &7was killed by %bw_killer_color%%bw_killer_team_name%'s &7Ghast! &b&lFINAL KILL!");
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "creeper-egg", "%bw_color%Creeper Egg",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Throw like a snowball to spawn", "&7a TNT-power Creeper that hunts", "&7enemies or nearby enemy beds.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        Language.saveIfNotExists(Messages.SHOP_UTILITY_NPC_CREEPER_NAME, "%bw_team_color%%bw_despawn_time%s &8[ %bw_team_color%%bw_health%&8]");
        Language.saveIfNotExists(Messages.PLAYER_DIE_CREEPER_REGULAR, "%bw_player_color%%bw_player% &7was blown up by %bw_killer_color%%bw_killer_team_name%'s &7Creeper!");
        Language.saveIfNotExists(Messages.PLAYER_DIE_CREEPER_FINAL_KILL, "%bw_player_color%%bw_player% &7was blown up by %bw_killer_color%%bw_killer_team_name%'s &7Creeper! &b&lFINAL KILL!");
        saveShopItemMessages(ConfigPath.SHOP_PATH_CATEGORY_UTILITY, "ice-bridge", "%bw_color%Ice Bridge",
                java.util.Arrays.asList("&7Cost: %bw_cost% %bw_currency%", "", "&7Right-click on the ground to", "&7extend a Blue Ice bridge!", "&7Melts 3s after being stepped on", "&7or after 10s if unused.", "", "%bw_quick_buy%", "%bw_buy_status%"));
        String iceBridgeLorePath = Messages.SHOP_CONTENT_TIER_ITEM_LORE.replace("%category%", ConfigPath.SHOP_PATH_CATEGORY_UTILITY).replace("%content%", "ice-bridge");
        for (Language lang : Language.getLanguages()) {
            java.util.List<String> currentLore = lang.getYml().getStringList(iceBridgeLorePath);
            if (currentLore.contains("&7or after 30s if unused.")) {
                java.util.List<String> updatedLore = new java.util.ArrayList<>(currentLore.size());
                for (String line : currentLore) {
                    updatedLore.add(line.replace("30s if unused.", "10s if unused."));
                }
                lang.set(iceBridgeLorePath, updatedLore);
            }
        }
    }

    private void saveShopItemMessages(String category, String content, String name, java.util.List<String> lore) {
        Language.saveIfNotExists(Messages.SHOP_CONTENT_TIER_ITEM_NAME.replace("%category%", category).replace("%content%", content), name);
        Language.saveIfNotExists(Messages.SHOP_CONTENT_TIER_ITEM_LORE.replace("%category%", category).replace("%content%", content), lore);
    }

    public ShopIndex getShop() {
        return shop;
    }

    /**
     * Register shop related listeners
     */
    private void registerListeners() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new InventoryListener(), BedWars.plugin);
        pm.registerEvents(new ShopCacheListener(), BedWars.plugin);
        pm.registerEvents(new QuickBuyListener(), BedWars.plugin);
        pm.registerEvents(new ShopOpenListener(), BedWars.plugin);
        pm.registerEvents(new PlayerDropListener(), BedWars.plugin);
        pm.registerEvents(new SpecialsListener(), BedWars.plugin);
    }
}
