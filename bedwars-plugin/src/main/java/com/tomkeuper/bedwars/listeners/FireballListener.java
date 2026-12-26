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

package com.tomkeuper.bedwars.listeners;

import com.google.common.base.Functions;
import com.google.common.collect.ImmutableMap;
import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.arena.GameState;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.arena.team.ITeam;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.entity.Despawnable;
import com.tomkeuper.bedwars.api.language.Language;
import com.tomkeuper.bedwars.api.language.Messages;
import com.tomkeuper.bedwars.arena.Arena;
import com.tomkeuper.bedwars.arena.LastHit;
import com.tomkeuper.bedwars.arena.team.BedWarsTeam;
import com.tomkeuper.bedwars.listeners.chat.ChatFormatting;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.stream.Collectors;

import static com.tomkeuper.bedwars.BedWars.config;

public class FireballListener implements Listener {


    private final List<String> explosionProofMaterials;
    private final double fireballExplosionSize, fireballHorizontalSelf, fireballHorizontalOthers, fireballVerticalSelf, fireballVerticalOthers;
    private final double damageSelf, damageEnemy, damageTeammates;
    private final double fireballSpeedMultiplier, fireballCooldown;
    private final boolean fireballMakeFire;

    public FireballListener() {
        YamlConfiguration config = BedWars.config.getYml();
        explosionProofMaterials = config.getList(ConfigPath.GENERAL_FIREBALL_EXPLOSION_PROOF_BLOCKS).stream().map(Object::toString).collect(Collectors.toList());
        fireballExplosionSize = config.getDouble(ConfigPath.GENERAL_FIREBALL_EXPLOSION_SIZE);
        fireballMakeFire = config.getBoolean(ConfigPath.GENERAL_FIREBALL_MAKE_FIRE);
        fireballHorizontalSelf = config.getDouble(ConfigPath.GENERAL_FIREBALL_KNOCKBACK_HORIZONTAL_SELF) * -1;
        fireballHorizontalOthers = config.getDouble(ConfigPath.GENERAL_FIREBALL_KNOCKBACK_HORIZONTAL_OTHERS) * -1;
        fireballVerticalSelf = config.getDouble(ConfigPath.GENERAL_FIREBALL_KNOCKBACK_VERTICAL_SELF);
        fireballVerticalOthers = config.getDouble(ConfigPath.GENERAL_FIREBALL_KNOCKBACK_VERTICAL_OTHERS);
        damageSelf = config.getDouble(ConfigPath.GENERAL_FIREBALL_DAMAGE_SELF);
        damageEnemy = config.getDouble(ConfigPath.GENERAL_FIREBALL_DAMAGE_ENEMY);
        damageTeammates = config.getDouble(ConfigPath.GENERAL_FIREBALL_DAMAGE_TEAMMATES);
        fireballSpeedMultiplier = config.getDouble(ConfigPath.GENERAL_FIREBALL_SPEED_MULTIPLIER);
        fireballCooldown = config.getDouble(ConfigPath.GENERAL_FIREBALL_COOLDOWN);
    }

    @EventHandler
    public void onFireballInteract(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        ItemStack handItem = e.getItem();
        Action action = e.getAction();

        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR || handItem == null) return;

        IArena arena = Arena.getArenaByPlayer(player);
        if (arena == null || arena.getStatus() != GameState.playing || handItem.getType() != BedWars.nms.materialFireball()) return;

        e.setCancelled(true);

        long cooldown = (long) (fireballCooldown * 1000);
        long timeDifference = System.currentTimeMillis() - arena.getFireballCooldowns().getOrDefault(player.getUniqueId(), 0L);
        if (timeDifference <= cooldown) {
            if (fireballCooldown >= 1.0) {
                String msg = Language.getMsg(player, Messages.ARENA_FIREBALL_COOLDOWN)
                        .replace("%bw_cooldown%", String.valueOf((cooldown - timeDifference)/1000));
                BedWars.plugin.adventure().player(player).sendMessage(ChatFormatting.parseLegacyMini(msg));
            }
            return;
        }

        arena.getFireballCooldowns().put(player.getUniqueId(), System.currentTimeMillis());
        Fireball fireball = player.launchProjectile(Fireball.class);
        Vector direction = player.getEyeLocation().getDirection();
        fireball = BedWars.nms.setFireballDirection(fireball, direction);
        fireball.setVelocity(fireball.getDirection().multiply(fireballSpeedMultiplier));
        fireball.setYield((float) fireballExplosionSize);
        fireball.setMetadata("bw2023", new FixedMetadataValue(BedWars.plugin, "ceva"));
        BedWars.nms.minusAmount(player, handItem, 1);
    }

    @EventHandler
    public void fireballHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof Fireball)) return;

        Location location = e.getEntity().getLocation();
        ProjectileSource projectileSource = e.getEntity().getShooter();
        if (projectileSource instanceof Ghast && BedWars.nms.isDespawnable((Entity) projectileSource)) {
            Despawnable despawnable = BedWars.nms.getDespawnablesList().get(((Entity) projectileSource).getUniqueId());
            if (despawnable == null || despawnable.getTeam() == null || despawnable.getTeam().getArena() == null) return;
            IArena arena = despawnable.getTeam().getArena();
            if (arena.getStatus() != GameState.playing) return;
            World world = location.getWorld();
            if (world == null) return;
            for (Entity entity : world.getNearbyEntities(location, fireballExplosionSize, fireballExplosionSize, fireballExplosionSize)) {
                if (!(entity instanceof Player)) continue;
                Player player = (Player) entity;
                if (!Arena.isInArena(player) || arena.isSpectator(player) || arena.isReSpawning(player)) continue;
                if (arena.getTeam(player) == despawnable.getTeam()) continue;
                LastHit lh = LastHit.getLastHit(player);
                if (lh != null) {
                    lh.setDamager((Entity) projectileSource);
                    lh.setTime(System.currentTimeMillis());
                } else {
                    new LastHit(player, (Entity) projectileSource, System.currentTimeMillis());
                }
            }
            return;
        }
        if (!(projectileSource instanceof Player))  return;

        Player source = (Player) projectileSource;
        IArena arena = Arena.getArenaByPlayer(source);

        if (arena == null || arena.getStatus() != GameState.playing)  return;

        Vector vector = location.toVector();
        World world = location.getWorld();
        if (world == null)  return;

        Collection<Entity> nearbyEntities = world.getNearbyEntities(location, fireballExplosionSize, fireballExplosionSize, fireballExplosionSize);

        for (Entity entity : nearbyEntities) {
            if (!(entity instanceof Player)) continue;
            Player player = (Player) entity;

            if (!Arena.isInArena(player) || arena.isSpectator(player) || arena.isReSpawning(player)) continue;

            UUID playerUUID = player.getUniqueId();
            long respawnInvulnerability = BedWarsTeam.reSpawnInvulnerability.getOrDefault(playerUUID, 0L);

            if (respawnInvulnerability > System.currentTimeMillis()) continue;
            BedWarsTeam.reSpawnInvulnerability.remove(playerUUID);

            Vector playerVector = player.getLocation().toVector();
            Vector normalizedVector = playerVector.subtract(vector).normalize();
            Vector horizontalVector;
            double y;

            if (entity.getUniqueId() == source.getUniqueId()) {
                horizontalVector = normalizedVector.multiply(Math.abs(fireballHorizontalSelf));
                y = normalizedVector.getY();

                // FIXED: Check horizontal distance instead of just Y tolerance
                double horizontalDistance = Math.sqrt(normalizedVector.getX() * normalizedVector.getX() +
                        normalizedVector.getZ() * normalizedVector.getZ());

                if (horizontalDistance <= config.getDouble(ConfigPath.GENERAL_FIREBALL_JUMP_TOLERANCE)) {
                    // Mostly vertical explosion (including straight down)
                    y = fireballVerticalSelf * 1.5;
                } else {
                    // Has horizontal component
                    y = Math.abs(y) * fireballVerticalSelf * 1.5;
                }
            } else {
                horizontalVector = normalizedVector.multiply(Math.abs(fireballHorizontalOthers));
                y = normalizedVector.getY();

                // FIXED: Check horizontal distance instead of just Y tolerance
                double horizontalDistance = Math.sqrt(normalizedVector.getX() * normalizedVector.getX() +
                        normalizedVector.getZ() * normalizedVector.getZ());

                if (horizontalDistance <= config.getDouble(ConfigPath.GENERAL_FIREBALL_JUMP_TOLERANCE)) {
                    // Mostly vertical explosion (including straight down)
                    y = fireballVerticalOthers * 1.5;
                } else {
                    // Has horizontal component
                    y = Math.abs(y) * fireballVerticalOthers * 1.5;
                }
            }

            // FIXED: Delay velocity application for newer versions to avoid being overridden
            final Vector finalVelocity = horizontalVector.setY(y);
            final Player finalPlayer = player;
            Bukkit.getScheduler().runTask(BedWars.plugin, () -> {
                try {
                    finalPlayer.setVelocity(finalVelocity);
                } catch (IllegalArgumentException ignored) {}
            });

            LastHit lh = LastHit.getLastHit(player);
            if (lh != null) {
                lh.setDamager(source);
                lh.setTime(System.currentTimeMillis());
            } else  new LastHit(player, source, System.currentTimeMillis());

            if (player.equals(source)) {
                if (damageSelf > 0) player.damage(damageSelf);
            } else {
                ITeam playerTeam = arena.getTeam(player);
                ITeam sourceTeam = arena.getTeam(source);

                if (playerTeam != null && playerTeam.equals(sourceTeam)) damagePlayer(player, damageTeammates);
                else damagePlayer(player, damageEnemy);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFireballExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof Fireball)) return;

        Location explosionLocation = event.getLocation();
        World world = explosionLocation.getWorld();
        if (world == null) return;

        IArena arena = null;
        ProjectileSource projectileSource = ((Fireball) event.getEntity()).getShooter();
        if (projectileSource instanceof Ghast && BedWars.nms.isDespawnable((Entity) projectileSource)) {
            Despawnable despawnable = BedWars.nms.getDespawnablesList().get(((Entity) projectileSource).getUniqueId());
            if (despawnable != null && despawnable.getTeam() != null) {
                arena = despawnable.getTeam().getArena();
            }
        } else if (projectileSource instanceof Player) {
            arena = Arena.getArenaByPlayer((Player) projectileSource);
        }
        if (arena == null) {
            arena = Arena.getArenaByIdentifier(world.getName());
        }
        if (arena == null || arena.getStatus() != GameState.playing) return;

        // First strip any blocks that should never be broken by fireballs
        IArena finalArena = arena;
        event.blockList().removeIf(b -> !isFireballBreakable(b, finalArena));

        // Ensure nearby breakable player-placed blocks still explode even when the fireball
        // directly impacts an unbreakable map block, end stone, obsidian, or glass
        Set<Block> existing = new HashSet<>(event.blockList());
        double radius = Math.max(1.5, fireballExplosionSize);
        double radiusSq = radius * radius;
        int rCeil = (int) Math.ceil(radius);
        int cx = explosionLocation.getBlockX();
        int cy = explosionLocation.getBlockY();
        int cz = explosionLocation.getBlockZ();

        for (int dx = -rCeil; dx <= rCeil; dx++) {
            for (int dy = -rCeil; dy <= rCeil; dy++) {
                for (int dz = -rCeil; dz <= rCeil; dz++) {
                    Block b = world.getBlockAt(cx + dx, cy + dy, cz + dz);
                    if (existing.contains(b)) continue;
                    double distSq = b.getLocation().add(0.5, 0.5, 0.5).distanceSquared(explosionLocation);
                    if (distSq > radiusSq) continue;
                    if (!isFireballBreakable(b, finalArena)) continue;
                    if (isShieldedByBlastProofGlass(b, explosionLocation)) continue;
                    event.blockList().add(b);
                    existing.add(b);
                }
            }
        }
    }

    private boolean isFireballBreakable(Block b, IArena arena) {
        if (b == null) return false;
        Material type = b.getType();
        if (type == Material.AIR || b.isLiquid()) return false;
        String typeName = type.toString();
        if (typeName.equals("CAVE_AIR") || typeName.equals("VOID_AIR")) return false;
        if (arena.isProtected(b.getLocation())) return false;
        if (arena.isTeamBed(b.getLocation()) || BedWars.nms.isBed(type)) return false;
        if (!arena.isBlockPlaced(b) && !arena.isAllowMapBreak()) return false;
        if (explosionProofMaterials.contains(typeName)) return false;
        if (type == Material.SANDSTONE || typeName.contains("GLASS")) return false;
        return BedWars.nms.getBlastResistance(b) < 20.0F;
    }

    private boolean isShieldedByBlastProofGlass(Block targetBlock, Location explosionLoc) {
        World world = explosionLoc.getWorld();
        if (world == null) return false;
        Vector start = explosionLoc.toVector();
        Vector targetCenter = targetBlock.getLocation().toVector().add(new Vector(0.5, 0.5, 0.5));
        Vector delta = targetCenter.clone().subtract(start);
        double distance = delta.length();
        if (distance <= 0.25) return false;
        Vector stepVec = delta.normalize().multiply(0.2);
        Vector current = start.clone();
        for (double d = 0.2; d < distance - 0.1; d += 0.2) {
            current.add(stepVec);
            Block rayBlock = world.getBlockAt(current.getBlockX(), current.getBlockY(), current.getBlockZ());
            if (rayBlock.getLocation().equals(targetBlock.getLocation())) continue;
            Material rayType = rayBlock.getType();
            if (rayType == Material.SANDSTONE || rayType.toString().contains("GLASS")) {
                return true;
            }
        }
        return false;
    }

    private void damagePlayer(Player player, double damageTeammates) {
        if (damageTeammates > 0) {
            EntityDamageEvent damageEvent = new EntityDamageEvent(
                    player,
                    EntityDamageEvent.DamageCause.ENTITY_EXPLOSION,
                    new EnumMap<>(ImmutableMap.of(EntityDamageEvent.DamageModifier.BASE, damageTeammates)),
                    new EnumMap<>(ImmutableMap.of(EntityDamageEvent.DamageModifier.BASE, Functions.constant(damageTeammates)))
            );
            player.setLastDamageCause(damageEvent);
            player.damage(damageTeammates); // damage teammates
        }
    }

    @EventHandler
    public void fireballDirectHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Fireball) || !(e.getEntity() instanceof Player)) return;

        Player player = (Player) e.getEntity();
        if (!Arena.isInArena(player))  return;
        ProjectileSource shooter = ((Fireball) e.getDamager()).getShooter();
        if (shooter instanceof Ghast && BedWars.nms.isDespawnable((Entity) shooter)) {
            Despawnable despawnable = BedWars.nms.getDespawnablesList().get(((Entity) shooter).getUniqueId());
            IArena arena = Arena.getArenaByPlayer(player);
            if (despawnable != null && arena != null && arena.getTeam(player) == despawnable.getTeam()) {
                e.setCancelled(true);
            }
            return;
        }
        e.setCancelled(true);
    }

    @EventHandler
    public void fireballPrime(ExplosionPrimeEvent e) {
        if (!(e.getEntity() instanceof Fireball)) return;

        Fireball fireball = (Fireball) e.getEntity();
        ProjectileSource shooter = fireball.getShooter();

        if (shooter instanceof Ghast && BedWars.nms.isDespawnable((Entity) shooter)) {
            e.setFire(fireballMakeFire);
            return;
        }
        if (!(shooter instanceof Player) || !Arena.isInArena((Player) shooter))  return;

        e.setFire(fireballMakeFire);
    }
}