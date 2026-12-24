package com.tomkeuper.bedwars.utils;

import com.tomkeuper.bedwars.api.arena.GameState;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.events.player.PlayerGeneratorCollectEvent;
import com.tomkeuper.bedwars.api.server.ServerType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.stream.Collectors;

import static com.tomkeuper.bedwars.support.version.common.VersionCommon.api;

public class MainUtils {
    public static List<Item> getSimilarItemsAround(Item item) {
        // We get all generated items around the item that are of the same type.
        List<Item> items = item.getNearbyEntities(0.5, 0.5, 0.5).stream()
                .filter(entity -> entity instanceof Item && !entity.equals(item))
                .map(entity -> (Item) entity)
                .filter(other -> other.getItemStack().getType() == item.getItemStack().getType())
                .filter(other -> other.getItemStack().hasItemMeta()
                        && other.getItemStack().getItemMeta().hasDisplayName()
                        && other.getItemStack().getItemMeta().getDisplayName().contains("custom"))
                .filter(other -> other.getLocation().distance(item.getLocation()) < 0.1)
                .collect(Collectors.toList());
        items.add(item);
        return items;
    }

    public static int getTotalItemAmount(List<Item> items) {
        int total = 0;
        for (Item i : items) {
            if (i != null && i.getItemStack() != null) {
                total += i.getItemStack().getAmount();
            }
        }
        return total;
    }

    public static void manageGeneratorPickUp(Player player, Item item, List<Item> items) {
        int extraAmount = 0;
        for (Item other : items) {
            if (other == null || other.equals(item)) continue;
            if (other.getItemStack() != null) {
                extraAmount += other.getItemStack().getAmount();
            }
            other.remove();
        }
        if (extraAmount <= 0) return;
        // Give the merged extra stacks (the primary item entity itself is picked up normally by Minecraft)
        player.getInventory().addItem(new ItemStack(item.getItemStack().getType(), extraAmount));
    }

    /**
     * @return true if event should be cancelled
     */
    public static boolean managePickup(Item item, LivingEntity player, int amount) {
        if (!(player instanceof Player)) return false;

        if (api.getServerType() == ServerType.MULTIARENA) {
            //noinspection ConstantConditions
            if (player.getLocation().getWorld().getName().equalsIgnoreCase(api.getLobbyWorld())) {
                return true;
            }
        }
        Player p = (Player) player;
        IArena a = api.getArenaUtil().getArenaByPlayer(p);
        ItemStack iStack = item.getItemStack();

        if (a == null) return false;
        if (!a.isPlayer(p)) return true;
        if (a.getStatus() != GameState.playing) return true;
        if (a.getRespawnSessions().containsKey(p)) return true;

        if (iStack.getType() == Material.ARROW) {
            item.setItemStack(api.getVersionSupport().createItemStack(iStack.getType().toString(), iStack.getAmount(), (short) 0));
            return false;
        }

        if (iStack.getType().toString().equals("BED")) {
            item.remove();
            return true;
        } else if (iStack.hasItemMeta()) {
            //noinspection ConstantConditions
            if (iStack.getItemMeta().hasDisplayName()) {
                if (iStack.getItemMeta().getDisplayName().contains("custom")) {
                    Material material = item.getItemStack().getType();
                    ItemMeta itemMeta = new ItemStack(material).getItemMeta();

                    // Call ore pick up event
                    if (!api.getAFKUtil().isPlayerAFK(p)) {
                        PlayerGeneratorCollectEvent event = new PlayerGeneratorCollectEvent(p, item, a, amount);
                        Bukkit.getPluginManager().callEvent(event);
                        if (event.isCancelled()) {
                            return true;
                        } else {
                            iStack.setItemMeta(itemMeta);
                            manageGeneratorPickUp(p, item, getSimilarItemsAround(item));
                        }
                    } else return true; // Cancel event if player is afk
                }
            }
        }
        return false;
    }

    /**
     * @return true to cancel the event.
     */
    public static boolean manageDrop(Entity player, Item item) {
        if (!(player instanceof Player)) return false;
        if (api.getServerType() == ServerType.MULTIARENA) {
            //noinspection ConstantConditions
            if (player.getLocation().getWorld().getName().equalsIgnoreCase(api.getLobbyWorld())) {
                return true;
            }
        }
        IArena a = api.getArenaUtil().getArenaByPlayer((Player) player);
        if (a == null) return false;

        if (!a.isPlayer((Player) player)) {
            return true;
        }

        if (a.getStatus() != GameState.playing) {
            return true;
        } else {
            ItemStack i = item.getItemStack();
            if (i.getType() == Material.COMPASS) {
                return true;
            }
        }

        return a.getRespawnSessions().containsKey(player);
    }
}
