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

package com.tomkeuper.bedwars.support.version.v26_1.dragon;

import com.tomkeuper.bedwars.api.arena.GameState;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.arena.team.ITeam;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonChargePlayerPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftEnderDragon;
import org.bukkit.entity.DragonFireball;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.EnderDragonPart;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EnderDragonChangePhaseEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hypixel-style Sudden Death Ender Dragon AI:
 * - Never fires Dragon's Breath fireballs or lands on a portal.
 * - Continuously aggros and dive-charges enemy players across the arena,
 *   pulling up briefly between swoops to bank around for the next attack.
 */
public class SuddenDeathDragonController implements Listener {

    private static final double MAX_WAYPOINT_DISTANCE = 120.0;
    private static final int TICK_PERIOD = 2;
    private static final int MAX_SWOOP_TICKS = 160;
    private static final int MAX_REGROUP_TICKS = 50;

    private final Plugin plugin;
    private final Map<UUID, DragonState> dragons = new ConcurrentHashMap<>();

    public SuddenDeathDragonController(Plugin plugin) {
        this.plugin = plugin;
    }

    public void attach(EnderDragon dragon, ITeam team, Location origin) {
        net.minecraft.world.entity.boss.enderdragon.EnderDragon nmsDragon = ((CraftEnderDragon) dragon).getHandle();
        nmsDragon.setFightOrigin(new BlockPos(origin.getBlockX(), origin.getBlockY(), origin.getBlockZ()));

        IArena arena = team != null ? team.getArena() : null;
        DragonState state = new DragonState(dragon, nmsDragon, team, arena, origin.clone());
        dragons.put(dragon.getUniqueId(), state);

        state.startSwoop();

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!dragon.isValid() || dragon.isDead()
                        || (state.arena != null && state.arena.getStatus() != GameState.playing)) {
                    dragons.remove(dragon.getUniqueId());
                    cancel();
                    return;
                }
                state.tick();
            }
        }.runTaskTimer(plugin, TICK_PERIOD, TICK_PERIOD);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPhaseChange(EnderDragonChangePhaseEvent e) {
        if (!dragons.containsKey(e.getEntity().getUniqueId())) return;
        EnderDragon.Phase next = e.getNewPhase();
        // Allow only charging, dying, and brief circling (vanilla's recovery transition after a charge pass).
        // Block STRAFING (DragonFireball), BREATH_ATTACK, portal landing/hovering phases.
        if (next != EnderDragon.Phase.CHARGE_PLAYER
                && next != EnderDragon.Phase.CIRCLING
                && next != EnderDragon.Phase.DYING) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDragonFireballLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity() instanceof DragonFireball fireball)) return;
        if (fireball.getShooter() instanceof Entity shooter && dragons.containsKey(shooter.getUniqueId())) {
            e.setCancelled(true);
            return;
        }
        // Safety net: cancel any dragon fireball spawned in a world with managed dragons
        for (DragonState state : dragons.values()) {
            if (state.dragon.isValid() && state.dragon.getWorld().equals(fireball.getWorld())) {
                e.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDragonDamageTeammate(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        EnderDragon dragon = null;
        if (e.getDamager() instanceof EnderDragon ed) {
            dragon = ed;
        } else if (e.getDamager() instanceof EnderDragonPart part && part.getParent() instanceof EnderDragon ed) {
            dragon = ed;
        }
        if (dragon == null) return;
        DragonState state = dragons.get(dragon.getUniqueId());
        if (state != null && state.team != null && state.team.isMember(victim)) {
            e.setCancelled(true);
        }
    }

    private enum Mode {
        SWOOP,
        REGROUP
    }

    private static final class DragonState {
        private final EnderDragon dragon;
        private final net.minecraft.world.entity.boss.enderdragon.EnderDragon nmsDragon;
        private final ITeam team;
        private final IArena arena;
        private final Location origin;
        private final Random random = new Random();

        private Mode mode = Mode.SWOOP;
        private UUID targetPlayerId;
        private Vec3 regroupPoint;
        private Vec3 lastTargetPos;
        private int ticksInMode;
        private int swoopGraceTicks;

        private DragonState(EnderDragon dragon,
                            net.minecraft.world.entity.boss.enderdragon.EnderDragon nmsDragon,
                            ITeam team,
                            IArena arena,
                            Location origin) {
            this.dragon = dragon;
            this.nmsDragon = nmsDragon;
            this.team = team;
            this.arena = arena;
            this.origin = origin;
            this.lastTargetPos = new Vec3(origin.getX(), origin.getY(), origin.getZ());
        }

        private void tick() {
            if (nmsDragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING) {
                return;
            }
            ticksInMode += TICK_PERIOD;

            if (mode == Mode.SWOOP) {
                tickSwoop();
            } else {
                tickRegroup();
            }
        }

        private void startSwoop() {
            mode = Mode.SWOOP;
            ticksInMode = 0;
            swoopGraceTicks = 0;

            Player target = pickEnemyTarget();
            if (target == null) {
                targetPlayerId = null;
                startRegroup();
                return;
            }

            targetPlayerId = target.getUniqueId();
            Location loc = target.getLocation();
            lastTargetPos = new Vec3(loc.getX(), loc.getY() + 1.0, loc.getZ());
            applyChargeTarget(lastTargetPos, true);
        }

        private void tickSwoop() {
            Player target = resolveValidTarget();
            if (target == null) {
                target = pickEnemyTarget();
                if (target == null) {
                    startRegroup();
                    return;
                }
                targetPlayerId = target.getUniqueId();
            }

            Location loc = target.getLocation();
            Vec3 targetPos = new Vec3(loc.getX(), loc.getY() + 1.0, loc.getZ());
            lastTargetPos = targetPos;

            boolean inChargePhase = nmsDragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.CHARGING_PLAYER;

            // Vanilla DragonChargePlayerPhase transitions out to HOLDING_PATTERN after passing through the target
            if (!inChargePhase && ticksInMode > 10) {
                startRegroup();
                return;
            }

            if (ticksInMode >= MAX_SWOOP_TICKS) {
                startRegroup();
                return;
            }

            double distSqr = nmsDragon.position().distanceToSqr(targetPos);
            if (distSqr <= 100.0) {
                // Close to the player: let the dragon carry momentum through the target for a brief moment
                swoopGraceTicks += TICK_PERIOD;
                if (swoopGraceTicks >= 14) {
                    startRegroup();
                    return;
                }
            } else if (distSqr > 144.0 || !inChargePhase) {
                // Actively track the moving player while approaching
                applyChargeTarget(targetPos, !inChargePhase);
            }
        }

        private void startRegroup() {
            mode = Mode.REGROUP;
            ticksInMode = 0;
            swoopGraceTicks = 0;

            Vec3 pos = nmsDragon.position();
            Vec3 vel = nmsDragon.getDeltaMovement();
            double dx = vel.x;
            double dz = vel.z;
            double horizLen = Math.hypot(dx, dz);

            if (horizLen < 0.05) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                dx = Math.cos(angle);
                dz = Math.sin(angle);
            } else {
                dx /= horizLen;
                dz /= horizLen;
            }

            // Slight random bank so twin dragons fan out instead of stacking
            double turnAngle = (random.nextDouble() - 0.5) * Math.toRadians(70.0);
            double cos = Math.cos(turnAngle);
            double sin = Math.sin(turnAngle);
            double rdx = dx * cos - dz * sin;
            double rdz = dx * sin + dz * cos;

            double distance = 26.0 + random.nextDouble() * 12.0;
            double gx = pos.x + rdx * distance;
            double gz = pos.z + rdz * distance;

            // Pull waypoint back toward arena center if the dragon drifts far out
            double distFromOrigin = Math.hypot(gx - origin.getX(), gz - origin.getZ());
            double pull = distFromOrigin > 55.0 ? 0.75 : 0.35;
            gx = gx + (origin.getX() - gx) * pull;
            gz = gz + (origin.getZ() - gz) * pull;

            double baseY = Math.max(lastTargetPos.y + 12.0, origin.getY() + 6.0);
            double gy = baseY + random.nextDouble() * 8.0;

            regroupPoint = new Vec3(gx, gy, gz);
            applyChargeTarget(regroupPoint, true);
        }

        private void tickRegroup() {
            if (regroupPoint == null) {
                startSwoop();
                return;
            }

            boolean inChargePhase = nmsDragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.CHARGING_PLAYER;
            double distSqr = nmsDragon.position().distanceToSqr(regroupPoint);

            if ((!inChargePhase && ticksInMode > 6) || distSqr < 169.0 || ticksInMode >= MAX_REGROUP_TICKS) {
                startSwoop();
                return;
            }

            if (!inChargePhase) {
                applyChargeTarget(regroupPoint, true);
            }
        }

        private void applyChargeTarget(Vec3 destination, boolean resetPhase) {
            Vec3 pos = nmsDragon.position();
            Vec3 delta = destination.subtract(pos);
            double dist = delta.length();
            Vec3 clamped = destination;
            if (dist > MAX_WAYPOINT_DISTANCE) {
                clamped = pos.add(delta.scale(MAX_WAYPOINT_DISTANCE / dist));
            }

            if (resetPhase && nmsDragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.CHARGING_PLAYER) {
                // Cycle through HOLDING_PATTERN so DragonChargePlayerPhase#begin() resets timeSinceCharge to 0
                nmsDragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            }
            if (nmsDragon.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.CHARGING_PLAYER) {
                nmsDragon.getPhaseManager().setPhase(EnderDragonPhase.CHARGING_PLAYER);
            }
            DragonChargePlayerPhase chargePhase = nmsDragon.getPhaseManager().getPhase(EnderDragonPhase.CHARGING_PLAYER);
            chargePhase.setTarget(clamped);
        }

        private Player resolveValidTarget() {
            if (targetPlayerId == null) return null;
            Player p = Bukkit.getPlayer(targetPlayerId);
            return isValidEnemy(p) ? p : null;
        }

        private Player pickEnemyTarget() {
            List<Player> candidates = new ArrayList<>();
            if (arena != null) {
                for (Player p : arena.getPlayers()) {
                    if (isValidEnemy(p)) {
                        candidates.add(p);
                    }
                }
            } else {
                for (Player p : dragon.getWorld().getPlayers()) {
                    if (isValidEnemy(p)) {
                        candidates.add(p);
                    }
                }
            }
            if (candidates.isEmpty()) return null;

            Location dragonLoc = dragon.getLocation();
            candidates.sort(Comparator.comparingDouble(p -> p.getLocation().distanceSquared(dragonLoc)));

            // Bias toward the closest enemy, with a chance to pick another enemy so multiple dragons spread out
            if (candidates.size() == 1 || random.nextDouble() < 0.65) {
                return candidates.get(0);
            }
            return candidates.get(random.nextInt(candidates.size()));
        }

        private boolean isValidEnemy(Player p) {
            if (p == null || !p.isOnline() || p.isDead()) return false;
            if (!p.getWorld().equals(dragon.getWorld())) return false;
            if (arena != null) {
                if (!arena.isPlayer(p) || arena.isSpectator(p) || arena.isReSpawning(p)) {
                    return false;
                }
            }
            return team == null || !team.isMember(p);
        }
    }
}
