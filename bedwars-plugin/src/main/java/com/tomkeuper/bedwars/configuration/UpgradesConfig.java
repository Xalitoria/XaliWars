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

package com.tomkeuper.bedwars.configuration;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.configuration.ConfigManager;
import org.bukkit.configuration.file.YamlConfiguration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static com.tomkeuper.bedwars.BedWars.getForCurrentVersion;
import static com.tomkeuper.bedwars.BedWars.plugin;

public class UpgradesConfig extends ConfigManager {

    public UpgradesConfig(String name, String dir) {
        super(plugin, name, dir);
        YamlConfiguration yml = this.getYml();
        List<String> legacyElements = Arrays.asList("upgrade-swords,10", "upgrade-armor,11", "upgrade-miner,12", "upgrade-forge,13",
                "upgrade-heal-pool,14", "upgrade-dragon,15", "category-traps,16", "separator-glass,18,19,20,21,22,23,24,25,26",
                "trap-slot-first,30", "trap-slot-second,31", "trap-slot-third,32");
        List<String> elements = Arrays.asList("upgrade-swords,11", "upgrade-fire-aspect,12", "upgrade-armor,13",
                "upgrade-thorns,14", "upgrade-boots,15",
                "upgrade-miner,20", "upgrade-forge,21", "upgrade-heal-pool,22", "category-traps,24",
                "separator-glass,27,28,29,30,31,32,33,34,35",
                "trap-slot-first,39", "trap-slot-second,40", "trap-slot-third,41");
        yml.addDefault("default-upgrades-settings.menu-size", 54);
        yml.addDefault("default-upgrades-settings.menu-content", elements);
        yml.addDefault("default-upgrades-settings.trap-start-price", 1);
        yml.addDefault("default-upgrades-settings.trap-increment-price", 1);
        yml.addDefault("default-upgrades-settings.trap-currency", "diamond");
        yml.addDefault("default-upgrades-settings.trap-queue-limit", 3);

        if (!isFirstTime()
                && yml.getInt("default-upgrades-settings.menu-size") == 45
                && legacyElements.equals(yml.getStringList("default-upgrades-settings.menu-content"))) {
            yml.set("default-upgrades-settings.menu-size", 54);
            yml.set("default-upgrades-settings.menu-content", elements);
        }

        if (!isFirstTime()) {
            List<String> currentMenu = yml.getStringList("default-upgrades-settings.menu-content");
            if (currentMenu.removeIf(entry -> entry.startsWith("upgrade-dragon,"))) {
                yml.set("default-upgrades-settings.menu-content", currentMenu);
            }
            if (yml.isSet("upgrade-dragon")) {
                yml.set("upgrade-dragon", null);
            }
        }

        if (isFirstTime()) {
            yml.addDefault("upgrade-swords.tier-1.cost", 4);
            yml.addDefault("upgrade-swords.tier-1.currency", "diamond");
            addDefaultDisplayItem("upgrade-swords.tier-1", "IRON_SWORD", 0, 1, false);
            //noinspection ArraysAsListWithZeroOrOneArgument
            yml.addDefault("upgrade-swords.tier-1.receive", Arrays.asList("enchant-item: DAMAGE_ALL,1,sword"));

            yml.addDefault("upgrade-armor.tier-1.currency", "diamond");
            yml.addDefault("upgrade-armor.tier-1.cost", 2);
            addDefaultDisplayItem("upgrade-armor.tier-1", "IRON_CHESTPLATE", 0, 1, false);
            yml.addDefault("upgrade-armor.tier-1.receive", Collections.singletonList("enchant-item: PROTECTION_ENVIRONMENTAL,1,armor"));

            yml.addDefault("upgrade-armor.tier-2.currency", "diamond");
            yml.addDefault("upgrade-armor.tier-2.cost", 4);
            addDefaultDisplayItem("upgrade-armor.tier-2", "IRON_CHESTPLATE", 0, 2, false);
            yml.addDefault("upgrade-armor.tier-2.receive", Collections.singletonList("enchant-item: PROTECTION_ENVIRONMENTAL,2,armor"));

            yml.addDefault("upgrade-armor.tier-3.currency", "diamond");
            yml.addDefault("upgrade-armor.tier-3.cost", 8);
            addDefaultDisplayItem("upgrade-armor.tier-3", "IRON_CHESTPLATE", 0, 3, false);
            yml.addDefault("upgrade-armor.tier-3.receive", Collections.singletonList("enchant-item: PROTECTION_ENVIRONMENTAL,3,armor"));

            yml.addDefault("upgrade-armor.tier-4.currency", "diamond");
            yml.addDefault("upgrade-armor.tier-4.cost", 16);
            addDefaultDisplayItem("upgrade-armor.tier-4", "IRON_CHESTPLATE", 0, 4, false);
            yml.addDefault("upgrade-armor.tier-4.receive", Collections.singletonList("enchant-item: PROTECTION_ENVIRONMENTAL,4,armor"));

            yml.addDefault("upgrade-miner.tier-1.currency", "diamond");
            yml.addDefault("upgrade-miner.tier-1.cost", 2);
            addDefaultDisplayItem("upgrade-miner.tier-1", getForCurrentVersion("GOLD_PICKAXE", "GOLD_PICKAXE", "GOLDEN_PICKAXE"), 0, 1, false);
            yml.addDefault("upgrade-miner.tier-1.receive", Collections.singletonList("player-effect: FAST_DIGGING,0,0,team"));

            yml.addDefault("upgrade-miner.tier-2.currency", "diamond");
            yml.addDefault("upgrade-miner.tier-2.cost", 4);
            addDefaultDisplayItem("upgrade-miner.tier-2", getForCurrentVersion("GOLD_PICKAXE", "GOLD_PICKAXE", "GOLDEN_PICKAXE"), 0, 2, false);
            yml.addDefault("upgrade-miner.tier-2.receive", Collections.singletonList("player-effect: FAST_DIGGING,1,0,team"));

            yml.addDefault("upgrade-forge.tier-1.currency", "diamond");
            yml.addDefault("upgrade-forge.tier-1.cost", 2);
            addDefaultDisplayItem("upgrade-forge.tier-1", "FURNACE", 0, 1, false);
            yml.addDefault("upgrade-forge.tier-1.receive", Arrays.asList("generator-edit: iron,2.0,2,48", "generator-edit: gold,3.0,1,16"));

            yml.addDefault("upgrade-forge.tier-2.currency", "diamond");
            yml.addDefault("upgrade-forge.tier-2.cost", 4);
            addDefaultDisplayItem("upgrade-forge.tier-2", "FURNACE", 0, 2, false);
            yml.addDefault("upgrade-forge.tier-2.receive", Arrays.asList("generator-edit: iron,1.0,2,48", "generator-edit: gold,3.0,2,16"));

            yml.addDefault("upgrade-forge.tier-3.currency", "diamond");
            yml.addDefault("upgrade-forge.tier-3.cost", 6);
            addDefaultDisplayItem("upgrade-forge.tier-3", "FURNACE", 0, 3, false);
            yml.addDefault("upgrade-forge.tier-3.receive", Arrays.asList("generator-edit: iron,1.0,2,48", "generator-edit: gold,3.0,2,16",
                    "generator-edit: emerald,10.0,1,2"));

            yml.addDefault("upgrade-forge.tier-4.currency", "diamond");
            yml.addDefault("upgrade-forge.tier-4.cost", 8);
            addDefaultDisplayItem("upgrade-forge.tier-4", "FURNACE", 0, 4, false);
            yml.addDefault("upgrade-forge.tier-4.receive", Arrays.asList("generator-edit: iron,1.0,4,48", "generator-edit: gold,2.0,4,16",
                    "generator-edit: emerald,10.0,2,2"));

            yml.addDefault("upgrade-heal-pool.tier-1.currency", "diamond");
            yml.addDefault("upgrade-heal-pool.tier-1.cost", 1);
            addDefaultDisplayItem("upgrade-heal-pool.tier-1", "BEACON", 0, 1, false);
            yml.addDefault("upgrade-heal-pool.tier-1.receive", Collections.singletonList("player-effect: REGENERATION,1,0,base"));

            addDefaultDisplayItem("category-traps", "LEATHER", 0, 1, false);
            yml.addDefault("category-traps.category-content", Arrays.asList("base-trap-1,10", "base-trap-2,11",
                    "base-trap-3,12", "base-trap-4,13", "separator-back,31"));

            yml.addDefault("separator-glass.on-click", "");
            addDefaultDisplayItem("separator-glass", BedWars.getForCurrentVersion("STAINED_GLASS_PANE", "STAINED_GLASS_PANE",
                    "GRAY_STAINED_GLASS_PANE"), 7, 1, false);

            yml.addDefault("trap-slot-first.trap", 1);
            addDefaultDisplayItem("trap-slot-first", BedWars.getForCurrentVersion("STAINED_GLASS", "STAINED_GLASS",
                    "GRAY_STAINED_GLASS"), 8, 1, false);
            yml.addDefault("trap-slot-second.trap", 2);
            addDefaultDisplayItem("trap-slot-second", BedWars.getForCurrentVersion("STAINED_GLASS", "STAINED_GLASS",
                    "GRAY_STAINED_GLASS"), 8, 2, false);
            yml.addDefault("trap-slot-third.trap", 3);
            addDefaultDisplayItem("trap-slot-third", BedWars.getForCurrentVersion("STAINED_GLASS", "STAINED_GLASS",
                    "GRAY_STAINED_GLASS"), 8, 3, false);

            addDefaultDisplayItem("base-trap-1", "TRIPWIRE_HOOK", 0, 1, false);
            yml.addDefault("base-trap-1.receive", Arrays.asList("player-effect: BLINDNESS,1,5,enemy", "player-effect: SLOW,1,5,enemy"));

            addDefaultDisplayItem("base-trap-2", "FEATHER", 0, 1, false);
            yml.addDefault("base-trap-2.receive", Collections.singletonList("player-effect: SPEED,1,15,base"));

            addDefaultDisplayItem("base-trap-3", BedWars.getForCurrentVersion("REDSTONE_TORCH_ON", "REDSTONE_TORCH", "REDSTONE_TORCH"), 0, 1, false);
            yml.addDefault("base-trap-3.custom-announce", true);
            yml.addDefault("base-trap-3.receive", Collections.singletonList("remove-effect: INVISIBILITY,enemy"));

            addDefaultDisplayItem("base-trap-4", "IRON_PICKAXE", 0, 1, false);
            yml.addDefault("base-trap-4.receive", Collections.singletonList("player-effect: SLOW_DIGGING,1,15,enemy"));

            //noinspection ArraysAsListWithZeroOrOneArgument
            yml.addDefault("separator-back.on-click.player", Arrays.asList(""));
            //noinspection ArraysAsListWithZeroOrOneArgument
            yml.addDefault("separator-back.on-click.console", Arrays.asList(""));
            addDefaultDisplayItem("separator-back", "ARROW", 0, 1, false);
        }

        if (isFirstTime() || !yml.isSet("upgrade-swords.tier-1.group-costs")) {
            yml.addDefault("upgrade-swords.tier-1.cost", 4);
            yml.addDefault("upgrade-swords.tier-1.group-costs.solo", 4);
            yml.addDefault("upgrade-swords.tier-1.group-costs.doubles", 4);
            yml.addDefault("upgrade-swords.tier-1.group-costs.3v3v3v3", 8);
            yml.addDefault("upgrade-swords.tier-1.group-costs.4v4v4v4", 8);
        } else {
            yml.set("upgrade-swords.tier-1.cost", 4);
            yml.set("upgrade-swords.tier-1.group-costs.solo", 4);
            yml.set("upgrade-swords.tier-1.group-costs.doubles", 4);
            yml.set("upgrade-swords.tier-1.group-costs.3v3v3v3", 8);
            yml.set("upgrade-swords.tier-1.group-costs.4v4v4v4", 8);
        }

        if (isFirstTime() || !yml.isSet("upgrade-swords.tier-2")) {
            yml.addDefault("upgrade-swords.tier-2.cost", 8);
            yml.addDefault("upgrade-swords.tier-2.group-costs.solo", 8);
            yml.addDefault("upgrade-swords.tier-2.group-costs.doubles", 8);
            yml.addDefault("upgrade-swords.tier-2.group-costs.3v3v3v3", 32);
            yml.addDefault("upgrade-swords.tier-2.group-costs.4v4v4v4", 32);
            yml.addDefault("upgrade-swords.tier-2.currency", "diamond");
            addDefaultDisplayItem("upgrade-swords.tier-2", "IRON_SWORD", 0, 2, false);
            yml.addDefault("upgrade-swords.tier-2.receive", Collections.singletonList("enchant-item: DAMAGE_ALL,2,sword"));
        } else {
            yml.set("upgrade-swords.tier-2.cost", 8);
            yml.set("upgrade-swords.tier-2.group-costs.solo", 8);
            yml.set("upgrade-swords.tier-2.group-costs.doubles", 8);
            yml.set("upgrade-swords.tier-2.group-costs.3v3v3v3", 32);
            yml.set("upgrade-swords.tier-2.group-costs.4v4v4v4", 32);
        }

        if (isFirstTime() || !yml.isSet("upgrade-miner.tier-1.group-costs")) {
            yml.addDefault("upgrade-miner.tier-1.cost", 2);
            yml.addDefault("upgrade-miner.tier-1.group-costs.solo", 2);
            yml.addDefault("upgrade-miner.tier-1.group-costs.doubles", 2);
            yml.addDefault("upgrade-miner.tier-1.group-costs.3v3v3v3", 4);
            yml.addDefault("upgrade-miner.tier-1.group-costs.4v4v4v4", 4);
        } else {
            yml.set("upgrade-miner.tier-1.cost", 2);
            yml.set("upgrade-miner.tier-1.group-costs.solo", 2);
            yml.set("upgrade-miner.tier-1.group-costs.doubles", 2);
            yml.set("upgrade-miner.tier-1.group-costs.3v3v3v3", 4);
            yml.set("upgrade-miner.tier-1.group-costs.4v4v4v4", 4);
        }

        if (isFirstTime() || !yml.isSet("upgrade-miner.tier-2.group-costs")) {
            yml.addDefault("upgrade-miner.tier-2.cost", 4);
            yml.addDefault("upgrade-miner.tier-2.group-costs.solo", 4);
            yml.addDefault("upgrade-miner.tier-2.group-costs.doubles", 4);
            yml.addDefault("upgrade-miner.tier-2.group-costs.3v3v3v3", 6);
            yml.addDefault("upgrade-miner.tier-2.group-costs.4v4v4v4", 6);
        } else {
            yml.set("upgrade-miner.tier-2.cost", 4);
            yml.set("upgrade-miner.tier-2.group-costs.solo", 4);
            yml.set("upgrade-miner.tier-2.group-costs.doubles", 4);
            yml.set("upgrade-miner.tier-2.group-costs.3v3v3v3", 6);
            yml.set("upgrade-miner.tier-2.group-costs.4v4v4v4", 6);
        }

        if (isFirstTime() || !yml.isSet("upgrade-miner.tier-3")) {
            yml.addDefault("upgrade-miner.tier-3.currency", "diamond");
            yml.addDefault("upgrade-miner.tier-3.cost", 6);
            yml.addDefault("upgrade-miner.tier-3.group-costs.solo", 6);
            yml.addDefault("upgrade-miner.tier-3.group-costs.doubles", 6);
            yml.addDefault("upgrade-miner.tier-3.group-costs.3v3v3v3", 10);
            yml.addDefault("upgrade-miner.tier-3.group-costs.4v4v4v4", 10);
            addDefaultDisplayItem("upgrade-miner.tier-3", getForCurrentVersion("GOLD_PICKAXE", "GOLD_PICKAXE", "GOLDEN_PICKAXE"), 0, 3, false);
            yml.addDefault("upgrade-miner.tier-3.receive", Arrays.asList("player-effect: FAST_DIGGING,1,0,team", "enchant-item: WATER_WORKER,1,armor"));
        } else {
            yml.set("upgrade-miner.tier-3.cost", 6);
            yml.set("upgrade-miner.tier-3.group-costs.solo", 6);
            yml.set("upgrade-miner.tier-3.group-costs.doubles", 6);
            yml.set("upgrade-miner.tier-3.group-costs.3v3v3v3", 10);
            yml.set("upgrade-miner.tier-3.group-costs.4v4v4v4", 10);
        }

        if (isFirstTime() || !yml.isSet("upgrade-thorns")) {
            yml.addDefault("upgrade-thorns.tier-1.cost", 4);
            yml.addDefault("upgrade-thorns.tier-1.group-costs.solo", 4);
            yml.addDefault("upgrade-thorns.tier-1.group-costs.doubles", 4);
            yml.addDefault("upgrade-thorns.tier-1.group-costs.3v3v3v3", 8);
            yml.addDefault("upgrade-thorns.tier-1.group-costs.4v4v4v4", 8);
            yml.addDefault("upgrade-thorns.tier-1.currency", "diamond");
            addDefaultDisplayItem("upgrade-thorns.tier-1", "CACTUS", 0, 1, false);
            yml.addDefault("upgrade-thorns.tier-1.receive", Collections.singletonList("enchant-item: THORNS,1,armor"));
        }

        if (isFirstTime() || !yml.isSet("upgrade-fire-aspect")) {
            yml.addDefault("upgrade-fire-aspect.tier-1.cost", 6);
            yml.addDefault("upgrade-fire-aspect.tier-1.group-costs.solo", 6);
            yml.addDefault("upgrade-fire-aspect.tier-1.group-costs.doubles", 6);
            yml.addDefault("upgrade-fire-aspect.tier-1.group-costs.3v3v3v3", 12);
            yml.addDefault("upgrade-fire-aspect.tier-1.group-costs.4v4v4v4", 12);
            yml.addDefault("upgrade-fire-aspect.tier-1.currency", "diamond");
            addDefaultDisplayItem("upgrade-fire-aspect.tier-1", "BLAZE_POWDER", 0, 1, false);
            yml.addDefault("upgrade-fire-aspect.tier-1.receive", Collections.singletonList("enchant-item: FIRE_ASPECT,1,sword"));
        }

        if (isFirstTime() || !yml.isSet("upgrade-boots")) {
            yml.addDefault("upgrade-boots.tier-1.cost", 1);
            yml.addDefault("upgrade-boots.tier-1.group-costs.solo", 1);
            yml.addDefault("upgrade-boots.tier-1.group-costs.doubles", 1);
            yml.addDefault("upgrade-boots.tier-1.group-costs.3v3v3v3", 2);
            yml.addDefault("upgrade-boots.tier-1.group-costs.4v4v4v4", 2);
            yml.addDefault("upgrade-boots.tier-1.currency", "diamond");
            addDefaultDisplayItem("upgrade-boots.tier-1", "FEATHER", 0, 1, false);
            yml.addDefault("upgrade-boots.tier-1.receive", Collections.singletonList("enchant-item: PROTECTION_FALL,1,armor"));

            yml.addDefault("upgrade-boots.tier-2.cost", 2);
            yml.addDefault("upgrade-boots.tier-2.group-costs.solo", 2);
            yml.addDefault("upgrade-boots.tier-2.group-costs.doubles", 2);
            yml.addDefault("upgrade-boots.tier-2.group-costs.3v3v3v3", 4);
            yml.addDefault("upgrade-boots.tier-2.group-costs.4v4v4v4", 4);
            yml.addDefault("upgrade-boots.tier-2.currency", "diamond");
            addDefaultDisplayItem("upgrade-boots.tier-2", "FEATHER", 0, 2, false);
            yml.addDefault("upgrade-boots.tier-2.receive", Arrays.asList("enchant-item: PROTECTION_FALL,1,armor", "enchant-item: DEPTH_STRIDER,1,armor"));

            yml.addDefault("upgrade-boots.tier-3.cost", 5);
            yml.addDefault("upgrade-boots.tier-3.group-costs.solo", 5);
            yml.addDefault("upgrade-boots.tier-3.group-costs.doubles", 5);
            yml.addDefault("upgrade-boots.tier-3.group-costs.3v3v3v3", 8);
            yml.addDefault("upgrade-boots.tier-3.group-costs.4v4v4v4", 8);
            yml.addDefault("upgrade-boots.tier-3.currency", "diamond");
            addDefaultDisplayItem("upgrade-boots.tier-3", "FEATHER", 0, 3, false);
            yml.addDefault("upgrade-boots.tier-3.receive", Arrays.asList("enchant-item: PROTECTION_FALL,2,armor", "enchant-item: DEPTH_STRIDER,1,armor"));

            yml.addDefault("upgrade-boots.tier-4.cost", 8);
            yml.addDefault("upgrade-boots.tier-4.group-costs.solo", 8);
            yml.addDefault("upgrade-boots.tier-4.group-costs.doubles", 8);
            yml.addDefault("upgrade-boots.tier-4.group-costs.3v3v3v3", 12);
            yml.addDefault("upgrade-boots.tier-4.group-costs.4v4v4v4", 12);
            yml.addDefault("upgrade-boots.tier-4.currency", "diamond");
            addDefaultDisplayItem("upgrade-boots.tier-4", "FEATHER", 0, 4, false);
            yml.addDefault("upgrade-boots.tier-4.receive", Arrays.asList("enchant-item: PROTECTION_FALL,2,armor", "enchant-item: DEPTH_STRIDER,2,armor"));
        } else {
            yml.set("upgrade-boots.tier-1.cost", 1);
            yml.set("upgrade-boots.tier-1.group-costs.solo", 1);
            yml.set("upgrade-boots.tier-1.group-costs.doubles", 1);
            yml.set("upgrade-boots.tier-1.group-costs.3v3v3v3", 2);
            yml.set("upgrade-boots.tier-1.group-costs.4v4v4v4", 2);

            yml.set("upgrade-boots.tier-2.cost", 2);
            yml.set("upgrade-boots.tier-2.group-costs.solo", 2);
            yml.set("upgrade-boots.tier-2.group-costs.doubles", 2);
            yml.set("upgrade-boots.tier-2.group-costs.3v3v3v3", 4);
            yml.set("upgrade-boots.tier-2.group-costs.4v4v4v4", 4);

            yml.set("upgrade-boots.tier-3.cost", 5);
            yml.set("upgrade-boots.tier-3.group-costs.solo", 5);
            yml.set("upgrade-boots.tier-3.group-costs.doubles", 5);
            yml.set("upgrade-boots.tier-3.group-costs.3v3v3v3", 8);
            yml.set("upgrade-boots.tier-3.group-costs.4v4v4v4", 8);

            yml.set("upgrade-boots.tier-4.cost", 8);
            yml.set("upgrade-boots.tier-4.group-costs.solo", 8);
            yml.set("upgrade-boots.tier-4.group-costs.doubles", 8);
            yml.set("upgrade-boots.tier-4.group-costs.3v3v3v3", 12);
            yml.set("upgrade-boots.tier-4.group-costs.4v4v4v4", 12);
        }

        if (isFirstTime() || !yml.isSet("upgrade-boots.tier-5")) {
            yml.addDefault("upgrade-boots.tier-5.cost", 12);
            yml.addDefault("upgrade-boots.tier-5.group-costs.solo", 12);
            yml.addDefault("upgrade-boots.tier-5.group-costs.doubles", 12);
            yml.addDefault("upgrade-boots.tier-5.group-costs.3v3v3v3", 15);
            yml.addDefault("upgrade-boots.tier-5.group-costs.4v4v4v4", 15);
            yml.addDefault("upgrade-boots.tier-5.currency", "diamond");
            addDefaultDisplayItem("upgrade-boots.tier-5", "FEATHER", 0, 5, false);
            yml.addDefault("upgrade-boots.tier-5.receive", Arrays.asList(
                    "enchant-item: PROTECTION_FALL,2,armor",
                    "enchant-item: DEPTH_STRIDER,2,armor",
                    "ae-enchant: gears,1,boots"
            ));
        } else {
            yml.set("upgrade-boots.tier-5.cost", 12);
            yml.set("upgrade-boots.tier-5.group-costs.solo", 12);
            yml.set("upgrade-boots.tier-5.group-costs.doubles", 12);
            yml.set("upgrade-boots.tier-5.group-costs.3v3v3v3", 15);
            yml.set("upgrade-boots.tier-5.group-costs.4v4v4v4", 15);
        }

        if (!isFirstTime()) {
            migrateForgeReceive(yml, "upgrade-forge.tier-1.receive",
                    Arrays.asList("generator-edit: iron,2.0,2,41", "generator-edit: gold,3.0,1,14"),
                    Arrays.asList("generator-edit: iron,2.0,2,48", "generator-edit: gold,3.0,1,16"));
            migrateForgeReceive(yml, "upgrade-forge.tier-2.receive",
                    Arrays.asList("generator-edit: iron,1.0,2,48", "generator-edit: gold,3.0,2,21"),
                    Arrays.asList("generator-edit: iron,1.0,2,48", "generator-edit: gold,3.0,2,16"));
            migrateForgeReceive(yml, "upgrade-forge.tier-3.receive",
                    Arrays.asList("generator-edit: iron,1.0,2,64", "generator-edit: gold,3.0,2,29", "generator-edit: emerald,10.0,1,10"),
                    Arrays.asList("generator-edit: iron,1.0,2,48", "generator-edit: gold,3.0,2,16", "generator-edit: emerald,10.0,1,2"));
            migrateForgeReceive(yml, "upgrade-forge.tier-4.receive",
                    Arrays.asList("generator-edit: iron,1.0,4,120", "generator-edit: gold,2.0,4,80", "generator-edit: emerald,10.0,2,20"),
                    Arrays.asList("generator-edit: iron,1.0,4,48", "generator-edit: gold,2.0,4,16", "generator-edit: emerald,10.0,2,2"));
        }

        yml.options().copyDefaults(true);
        save();
    }

    private void migrateForgeReceive(YamlConfiguration yml, String path, List<String> oldDefault, List<String> newDefault) {
        if (oldDefault.equals(yml.getStringList(path))) {
            yml.set(path, newDefault);
        }
    }

    private void addDefaultDisplayItem(String path, String material, int data, int amount, boolean enchanted) {
        getYml().addDefault(path + ".display-item.material", material);
        getYml().addDefault(path + ".display-item.data", data);
        getYml().addDefault(path + ".display-item.amount", amount);
        getYml().addDefault(path + ".display-item.enchanted", enchanted);
    }

}
