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

package com.tomkeuper.bedwars.support.version.v26_1.despawnable;

import com.tomkeuper.bedwars.api.arena.team.ITeam;
import com.tomkeuper.bedwars.api.language.Language;
import com.tomkeuper.bedwars.api.language.Messages;
import com.tomkeuper.bedwars.api.server.VersionSupport;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Objects;

public class TeamCreeper extends DespawnableProvider<Creeper> {

    private static final double BED_SEEK_RANGE_SQ = 10.0 * 10.0;
    private static final double BED_EXPLODE_RANGE_SQ = 5.0 * 5.0;
    private static final double OPPONENT_EXPLODE_START_SQ = 3.0 * 3.0;
    private static final double OPPONENT_EXPLODE_KEEP_SQ = 7.0 * 7.0;

    @Override
    public DespawnableType getType() {
        return DespawnableType.CREEPER;
    }

    @Override
    String getDisplayName(@NotNull DespawnableAttributes attr, @NotNull ITeam team) {
        Language lang = Language.getDefaultLanguage();
        return lang.m(Messages.SHOP_UTILITY_NPC_CREEPER_NAME)
                .replace("%bw_despawn_time%", String.valueOf(attr.despawnSeconds()))
                .replace("%bw_health%", StringUtils.repeat(lang.m(Messages.FORMATTING_DESPAWNABLE_UTILITY_NPC_HEALTH) + " ", 10))
                .replace("%bw_team_color%", team.getColor().chat().toString());
    }

    @Override
    public @NotNull Creeper spawn(@NotNull DespawnableAttributes attr, @NotNull Location location, @NotNull ITeam team, VersionSupport api, int pathFindingTicks) {
        var bukkitEntity = (Creeper) Objects.requireNonNull(location.getWorld()).spawnEntity(location, EntityType.CREEPER);
        applyDefaultSettings(bukkitEntity, attr, team);
        // Match TNT explosion radius/power (4)
        bukkitEntity.setExplosionRadius(4);

        var entity = (net.minecraft.world.entity.monster.Creeper) ((CraftEntity) bukkitEntity).getHandle();
        clearSelectors(entity);

        var goalSelector = getGoalSelector(entity);
        var targetSelector = getTargetSelector(entity);

        goalSelector.addGoal(1, new FloatGoal(entity));
        goalSelector.addGoal(2, new CreeperAttackAndBedGoal(entity, team));
        goalSelector.addGoal(3, new RandomStrollGoal(entity, 1.0D));
        goalSelector.addGoal(4, new RandomLookAroundGoal(entity));
        targetSelector.addGoal(1, new HurtByTargetGoal(entity));
        targetSelector.addGoal(2, getTargetGoal(entity, team, api, pathFindingTicks));

        return bukkitEntity;
    }

    private static class CreeperAttackAndBedGoal extends Goal {

        private final net.minecraft.world.entity.monster.Creeper creeper;
        private final ITeam ownerTeam;
        private int repathTicks = 0;

        private CreeperAttackAndBedGoal(net.minecraft.world.entity.monster.Creeper creeper, ITeam ownerTeam) {
            this.creeper = creeper;
            this.ownerTeam = ownerTeam;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private LivingEntity getValidTarget() {
            LivingEntity target = creeper.getTarget();
            if (target == null || !target.isAlive()) return null;
            return target;
        }

        private Location findNearestEnemyBed() {
            if (ownerTeam == null || ownerTeam.getArena() == null) return null;
            Location current = creeper.getBukkitEntity().getLocation();
            Location nearest = null;
            double bestDistSq = BED_SEEK_RANGE_SQ;
            for (ITeam other : ownerTeam.getArena().getTeams()) {
                if (other == ownerTeam || other.isBedDestroyed()) continue;
                Location bed = other.getBed();
                if (bed == null || bed.getWorld() == null || !bed.getWorld().equals(current.getWorld())) continue;
                double dx = (bed.getX() + 0.5) - current.getX();
                double dy = bed.getY() - current.getY();
                double dz = (bed.getZ() + 0.5) - current.getZ();
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq <= bestDistSq) {
                    bestDistSq = distSq;
                    nearest = bed;
                }
            }
            return nearest;
        }

        @Override
        public boolean canUse() {
            return creeper.getSwellDir() > 0 || getValidTarget() != null || findNearestEnemyBed() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            creeper.setSwellDir(-1);
            creeper.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getValidTarget();
            Location bed = findNearestEnemyBed();

            double targetDistSq = target != null ? creeper.distanceToSqr(target) : Double.MAX_VALUE;
            double bedDistSq = Double.MAX_VALUE;
            if (bed != null) {
                double dx = (bed.getX() + 0.5) - creeper.getX();
                double dy = bed.getY() - creeper.getY();
                double dz = (bed.getZ() + 0.5) - creeper.getZ();
                bedDistSq = dx * dx + dy * dy + dz * dz;
            }

            boolean swellForOpponent = target != null
                    && creeper.getSensing().hasLineOfSight(target)
                    && (targetDistSq <= OPPONENT_EXPLODE_START_SQ
                    || (creeper.getSwellDir() > 0 && targetDistSq <= OPPONENT_EXPLODE_KEEP_SQ));
            boolean swellForBed = bed != null && bedDistSq <= BED_EXPLODE_RANGE_SQ;

            if (swellForOpponent || swellForBed) {
                creeper.setSwellDir(1);
            } else {
                creeper.setSwellDir(-1);
            }

            if (bed != null && (target == null || bedDistSq <= targetDistSq)) {
                double bx = bed.getX() + 0.5;
                double by = bed.getY();
                double bz = bed.getZ() + 0.5;
                creeper.getLookControl().setLookAt(bx, by, bz, 30.0F, 30.0F);
                if (bedDistSq <= 2.25) {
                    creeper.getNavigation().stop();
                } else if (--repathTicks <= 0) {
                    repathTicks = 5;
                    creeper.getNavigation().moveTo(bx, by, bz, 1.25D);
                }
            } else if (target != null) {
                creeper.getLookControl().setLookAt(target, 30.0F, 30.0F);
                if (targetDistSq <= 2.25) {
                    creeper.getNavigation().stop();
                } else if (--repathTicks <= 0) {
                    repathTicks = 5;
                    creeper.getNavigation().moveTo(target, 1.25D);
                }
            } else {
                creeper.getNavigation().stop();
            }
        }
    }
}
