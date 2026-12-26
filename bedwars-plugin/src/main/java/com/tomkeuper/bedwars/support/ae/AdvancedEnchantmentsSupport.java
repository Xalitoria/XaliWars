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

package com.tomkeuper.bedwars.support.ae;

import com.tomkeuper.bedwars.BedWars;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

/**
 * Reflection bridge to AdvancedEnchantments (AEAPI) so BedWars upgrades can apply custom
 * enchantments (e.g., Gears I) without requiring AdvancedEnchantments at compile time.
 */
public final class AdvancedEnchantmentsSupport {

    private static volatile boolean initialized = false;
    private static volatile Class<?> aeApiClass = null;
    private static volatile Method applyMethod = null;
    private static volatile int applySignature = 0; // 1: (String, int, ItemStack), 2: (ItemStack, String, int), 3: (String, int, boolean, boolean, ItemStack), 4: (ItemStack, String, int, boolean, boolean)
    private static volatile Method getLevelMethod = null;
    private static volatile int getLevelSignature = 0; // 1: (String, ItemStack), 2: (ItemStack, String)
    private static volatile boolean loggedWarning = false;

    private AdvancedEnchantmentsSupport() {
    }

    public static boolean isAvailable() {
        if (!Bukkit.getPluginManager().isPluginEnabled("AdvancedEnchantments")) {
            return false;
        }
        init();
        return applyMethod != null;
    }

    private static synchronized void init() {
        if (initialized) return;
        initialized = true;

        String[] candidates = new String[]{
                "net.advancedplugins.ae.api.AEAPI",
                "n3kas.ae.api.AEAPI"
        };
        for (String name : candidates) {
            try {
                aeApiClass = Class.forName(name);
                break;
            } catch (ClassNotFoundException ignored) {
            }
        }
        if (aeApiClass == null) {
            return;
        }

        // Resolve applyEnchant overload
        for (Method m : aeApiClass.getMethods()) {
            if (!m.getName().equals("applyEnchant")) continue;
            Class<?>[] params = m.getParameterTypes();
            if (params.length == 3) {
                if (params[0] == String.class && (params[1] == int.class || params[1] == Integer.class) && params[2] == ItemStack.class) {
                    applyMethod = m;
                    applySignature = 1;
                    break;
                }
                if (params[0] == ItemStack.class && params[1] == String.class && (params[2] == int.class || params[2] == Integer.class)) {
                    applyMethod = m;
                    applySignature = 2;
                    break;
                }
            }
        }
        if (applyMethod == null) {
            for (Method m : aeApiClass.getMethods()) {
                if (!m.getName().equals("applyEnchant")) continue;
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 5) {
                    if (params[0] == String.class && (params[1] == int.class || params[1] == Integer.class)
                            && params[2] == boolean.class && params[3] == boolean.class && params[4] == ItemStack.class) {
                        applyMethod = m;
                        applySignature = 3;
                        break;
                    }
                    if (params[0] == ItemStack.class && params[1] == String.class
                            && (params[2] == int.class || params[2] == Integer.class) && params[3] == boolean.class && params[4] == boolean.class) {
                        applyMethod = m;
                        applySignature = 4;
                        break;
                    }
                }
            }
        }

        // Resolve getEnchantLevel overload (optional, prevents duplicate application)
        for (Method m : aeApiClass.getMethods()) {
            if (!m.getName().equals("getEnchantLevel")) continue;
            Class<?>[] params = m.getParameterTypes();
            if (params.length == 2) {
                if (params[0] == String.class && params[1] == ItemStack.class) {
                    getLevelMethod = m;
                    getLevelSignature = 1;
                    break;
                }
                if (params[0] == ItemStack.class && params[1] == String.class) {
                    getLevelMethod = m;
                    getLevelSignature = 2;
                    break;
                }
            }
        }
    }

    public static int getEnchantLevel(ItemStack item, String enchantName) {
        if (item == null || item.getType() == Material.AIR || enchantName == null || enchantName.isEmpty()) {
            return 0;
        }
        if (!isAvailable() || getLevelMethod == null) {
            return 0;
        }
        try {
            Object result = getLevelSignature == 1
                    ? getLevelMethod.invoke(null, enchantName, item)
                    : getLevelMethod.invoke(null, item, enchantName);
            if (result instanceof Number) {
                return ((Number) result).intValue();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public static ItemStack applyEnchant(ItemStack item, String enchantName, int level) {
        if (item == null || item.getType() == Material.AIR || enchantName == null || enchantName.isEmpty() || level <= 0) {
            return item;
        }
        if (!isAvailable()) {
            if (!loggedWarning) {
                loggedWarning = true;
                BedWars.plugin.getLogger().warning("AdvancedEnchantments is not installed/enabled; cannot apply custom enchantment '" + enchantName + "'.");
            }
            return item;
        }
        if (getEnchantLevel(item, enchantName) >= level) {
            return item;
        }
        try {
            Object result;
            switch (applySignature) {
                case 1:
                    result = applyMethod.invoke(null, enchantName, level, item);
                    break;
                case 2:
                    result = applyMethod.invoke(null, item, enchantName, level);
                    break;
                case 3:
                    result = applyMethod.invoke(null, enchantName, level, true, true, item);
                    break;
                case 4:
                    result = applyMethod.invoke(null, item, enchantName, level, true, true);
                    break;
                default:
                    return item;
            }
            if (result instanceof ItemStack) {
                return (ItemStack) result;
            }
        } catch (Throwable ex) {
            if (!loggedWarning) {
                loggedWarning = true;
                BedWars.plugin.getLogger().warning("Failed to apply AdvancedEnchantments enchantment '" + enchantName + " " + level + "': " + ex.getMessage());
            }
        }
        return item;
    }
}
