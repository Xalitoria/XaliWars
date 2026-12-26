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

package com.tomkeuper.bedwars.combat;

import com.tomkeuper.bedwars.BedWars;
import com.tomkeuper.bedwars.api.arena.GameState;
import com.tomkeuper.bedwars.api.arena.IArena;
import com.tomkeuper.bedwars.api.configuration.ConfigPath;
import com.tomkeuper.bedwars.api.events.gameplay.GameStateChangeEvent;
import com.tomkeuper.bedwars.api.events.player.PlayerJoinArenaEvent;
import com.tomkeuper.bedwars.api.events.player.PlayerLeaveArenaEvent;
import com.tomkeuper.bedwars.api.events.player.PlayerReSpawnEvent;
import com.tomkeuper.bedwars.api.events.shop.ShopBuyEvent;
import com.tomkeuper.bedwars.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Embedded OldCombatMechanics engine and runtime API controlled directly via BedWars' config.yml
 * under {@code old-combat-mechanics.*}.
 */
public final class OldCombatManager implements Listener {

    private static final double DEFAULT_MODERN_ATTACK_SPEED = 4.0;
    private static final String TEMP_SHIELD_TAG = "OCM_TEMP_SHIELD";
    private static OldCombatManager instance;

    private boolean enabled;
    private boolean onlyInArena;

    private boolean disableAttackCooldown;
    private double attackSpeed;
    private boolean disableSwordSweep;
    private boolean oldCriticalHits;
    private boolean oldFishingKnockback;
    private double fishingDamage;
    private boolean oldToolDamage;
    private boolean oldSharpness;
    private boolean oldPlayerKnockback;
    private double kbHorizontal;
    private double kbVertical;
    private double kbVerticalLimit;
    private double kbExtraHorizontal;
    private double kbExtraVertical;
    private double kbFriction;
    private boolean swordBlocking;
    private double swordBlockReduction;
    private int swordBlockRestoreTicks;
    private boolean oldGoldenApples;
    private boolean oldPlayerRegen;
    private long regenIntervalMs;
    private double regenAmount;
    private float regenExhaustion;
    private boolean disableEnderPearlCooldown;
    private boolean disableOffhand;
    private boolean disableCollisions;
    private boolean disableElytra;
    private boolean disableShieldCrafting;

    private final Map<UUID, Long> lastRegenTime = new ConcurrentHashMap<>();
    private final Map<UUID, ItemStack> savedOffhands = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> swordBlockTasks = new ConcurrentHashMap<>();

    private OldCombatManager() {
        loadConfig();
        Bukkit.getPluginManager().registerEvents(this, BedWars.plugin);
        BedWars.nms.registerOldCombatModernListeners(
                p -> isModuleActiveFor(p, disableOffhand) || savedOffhands.containsKey(p.getUniqueId()),
                p -> isModuleActiveFor(p, disableElytra)
        );
        applyToAllOnline();
    }

    public static void init() {
        if (instance == null) {
            instance = new OldCombatManager();
        }
    }

    public static OldCombatManager getInstance() {
        if (instance == null) init();
        return instance;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isModuleEnabled(String moduleName) {
        if (!enabled || moduleName == null) return false;
        switch (moduleName.toLowerCase()) {
            case "disable-attack-cooldown": return disableAttackCooldown;
            case "disable-sword-sweep": return disableSwordSweep;
            case "old-critical-hits": return oldCriticalHits;
            case "old-fishing-knockback": return oldFishingKnockback;
            case "old-tool-damage": return oldToolDamage;
            case "old-sharpness": return oldSharpness;
            case "old-player-knockback": return oldPlayerKnockback;
            case "sword-blocking": return swordBlocking;
            case "old-golden-apples": return oldGoldenApples;
            case "old-player-regen": return oldPlayerRegen;
            case "disable-enderpearl-cooldown": return disableEnderPearlCooldown;
            case "disable-offhand": return disableOffhand;
            case "disable-player-collisions": return disableCollisions;
            case "disable-elytra": return disableElytra;
            case "disable-shield-crafting": return disableShieldCrafting;
            default: return false;
        }
    }

    public void setModuleEnabled(String moduleName, boolean value) {
        if (moduleName == null) return;
        String path = ConfigPath.OLD_COMBAT_MODULES_PREFIX + moduleName.toLowerCase() + ".enable";
        BedWars.config.set(path, value);
        loadConfig();
        applyToAllOnline();
    }

    public void reload() {
        restoreAllSwordBlocks();
        loadConfig();
        applyToAllOnline();
    }

    public void shutdown() {
        restoreAllSwordBlocks();
        lastRegenTime.clear();
    }

    private void loadConfig() {
        var yml = BedWars.config.getYml();
        this.enabled = yml.getBoolean(ConfigPath.OLD_COMBAT_ENABLED, true);
        this.onlyInArena = yml.getBoolean(ConfigPath.OLD_COMBAT_ONLY_IN_ARENA, false);

        this.disableAttackCooldown = yml.getBoolean(ConfigPath.OLD_COMBAT_ATTACK_COOLDOWN_ENABLED, true);
        this.attackSpeed = yml.getDouble(ConfigPath.OLD_COMBAT_ATTACK_COOLDOWN_SPEED, 24.0);
        this.disableSwordSweep = yml.getBoolean(ConfigPath.OLD_COMBAT_DISABLE_SWORD_SWEEP, true);
        this.oldCriticalHits = yml.getBoolean(ConfigPath.OLD_COMBAT_OLD_CRITICAL_HITS, true);
        this.oldFishingKnockback = yml.getBoolean(ConfigPath.OLD_COMBAT_OLD_FISHING_KNOCKBACK, true);
        this.fishingDamage = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_FISHING_DAMAGE, 0.01);
        this.oldToolDamage = yml.getBoolean(ConfigPath.OLD_COMBAT_OLD_TOOL_DAMAGE, true);
        this.oldSharpness = yml.getBoolean(ConfigPath.OLD_COMBAT_OLD_SHARPNESS, true);
        this.oldPlayerKnockback = yml.getBoolean(ConfigPath.OLD_COMBAT_OLD_KNOCKBACK_ENABLED, true);
        this.kbHorizontal = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_KNOCKBACK_HORIZONTAL, 0.4);
        this.kbVertical = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_KNOCKBACK_VERTICAL, 0.4);
        this.kbVerticalLimit = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_KNOCKBACK_VERTICAL_LIMIT, 0.4);
        this.kbExtraHorizontal = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_KNOCKBACK_EXTRA_HORIZONTAL, 0.5);
        this.kbExtraVertical = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_KNOCKBACK_EXTRA_VERTICAL, 0.1);
        this.kbFriction = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_KNOCKBACK_FRICTION, 2.0);
        this.swordBlocking = yml.getBoolean(ConfigPath.OLD_COMBAT_SWORD_BLOCKING_ENABLED, true);
        this.swordBlockReduction = Math.max(0.0, Math.min(100.0, yml.getDouble(ConfigPath.OLD_COMBAT_SWORD_BLOCKING_REDUCTION, 50.0)));
        this.swordBlockRestoreTicks = Math.max(4, yml.getInt(ConfigPath.OLD_COMBAT_SWORD_BLOCKING_RESTORE_TICKS, 10));
        this.oldGoldenApples = yml.getBoolean(ConfigPath.OLD_COMBAT_OLD_GOLDEN_APPLES, true);
        this.oldPlayerRegen = yml.getBoolean(ConfigPath.OLD_COMBAT_OLD_REGEN_ENABLED, true);
        this.regenIntervalMs = Math.max(500L, yml.getLong(ConfigPath.OLD_COMBAT_OLD_REGEN_INTERVAL_MS, 4000L));
        this.regenAmount = yml.getDouble(ConfigPath.OLD_COMBAT_OLD_REGEN_AMOUNT, 1.0);
        this.regenExhaustion = (float) yml.getDouble(ConfigPath.OLD_COMBAT_OLD_REGEN_EXHAUSTION, 3.0);
        this.disableEnderPearlCooldown = yml.getBoolean(ConfigPath.OLD_COMBAT_DISABLE_ENDERPEARL_COOLDOWN, true);
        this.disableOffhand = yml.getBoolean(ConfigPath.OLD_COMBAT_DISABLE_OFFHAND, true);
        this.disableCollisions = yml.getBoolean(ConfigPath.OLD_COMBAT_DISABLE_COLLISIONS, true);
        this.disableElytra = yml.getBoolean(ConfigPath.OLD_COMBAT_DISABLE_ELYTRA, true);
        this.disableShieldCrafting = yml.getBoolean(ConfigPath.OLD_COMBAT_DISABLE_SHIELD_CRAFTING, true);
    }

    private boolean isActiveFor(Player player) {
        if (!enabled || player == null) return false;
        if (!onlyInArena) return true;
        return Arena.getArenaByPlayer(player) != null;
    }

    private boolean isModuleActiveFor(Player player, boolean moduleFlag) {
        return moduleFlag && isActiveFor(player);
    }

    public void applyToAllOnline() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            applyToPlayer(p);
        }
    }

    public void applyToPlayer(Player p) {
        if (p == null || !p.isOnline()) return;
        double targetSpeed = isModuleActiveFor(p, disableAttackCooldown) ? attackSpeed : DEFAULT_MODERN_ATTACK_SPEED;
        BedWars.nms.setAttackSpeed(p, targetSpeed);
        BedWars.nms.setPlayerCollidable(p, !isModuleActiveFor(p, disableCollisions));
        syncNativeSwordBlocking(p);
    }

    private void syncNativeSwordBlocking(Player p) {
        if (p == null || !p.isOnline() || !BedWars.nms.supportsNativeSwordBlocking()) return;
        boolean enableBlocking = isModuleActiveFor(p, swordBlocking);
        ItemStack[] contents = p.getInventory().getContents();
        boolean changed = false;
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() == Material.AIR || !BedWars.nms.isSword(item)) continue;
            ItemStack updated = enableBlocking
                    ? BedWars.nms.applySwordBlocking(item, swordBlockReduction)
                    : BedWars.nms.removeSwordBlocking(item);
            if (updated != item) {
                p.getInventory().setItem(slot, updated);
                changed = true;
            }
        }
        if (changed) {
            p.updateInventory();
        }
    }

    private void syncNativeSwordBlockingSlot(Player p, int slot) {
        if (p == null || !p.isOnline() || !BedWars.nms.supportsNativeSwordBlocking()) return;
        if (slot < 0) return;
        ItemStack item = p.getInventory().getItem(slot);
        if (item == null || item.getType() == Material.AIR || !BedWars.nms.isSword(item)) return;
        boolean enableBlocking = isModuleActiveFor(p, swordBlocking);
        ItemStack updated = enableBlocking
                ? BedWars.nms.applySwordBlocking(item, swordBlockReduction)
                : BedWars.nms.removeSwordBlocking(item);
        if (updated != item) {
            p.getInventory().setItem(slot, updated);
            p.updateInventory();
        }
    }

    // ---- Player lifecycle hooks ----

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        applyToPlayer(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent e) {
        restoreSwordBlock(e.getPlayer());
        applyToPlayer(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        Bukkit.getScheduler().runTask(BedWars.plugin, () -> applyToPlayer(e.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArenaJoin(PlayerJoinArenaEvent e) {
        applyToPlayer(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBedWarsRespawn(PlayerReSpawnEvent e) {
        Bukkit.getScheduler().runTask(BedWars.plugin, () -> applyToPlayer(e.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGameStateChange(GameStateChangeEvent e) {
        if (e.getNewState() == GameState.playing) {
            Bukkit.getScheduler().runTask(BedWars.plugin, () -> {
                for (Player p : e.getArena().getPlayers()) {
                    applyToPlayer(p);
                }
            });
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShopBuy(ShopBuyEvent e) {
        if (!BedWars.nms.supportsNativeSwordBlocking()) return;
        Bukkit.getScheduler().runTask(BedWars.plugin, () -> syncNativeSwordBlocking(e.getBuyer()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemPickup(PlayerPickupItemEvent e) {
        if (!BedWars.nms.supportsNativeSwordBlocking()) return;
        if (e.getItem() != null && BedWars.nms.isSword(e.getItem().getItemStack())) {
            Bukkit.getScheduler().runTask(BedWars.plugin, () -> syncNativeSwordBlocking(e.getPlayer()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArenaLeave(PlayerLeaveArenaEvent e) {
        restoreSwordBlock(e.getPlayer());
        applyToPlayer(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        restoreSwordBlock(e.getPlayer());
        lastRegenTime.remove(e.getPlayer().getUniqueId());
    }

    // ---- Combat & damage modules ----

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent e) {
        // Disable 1.9+ sword sweep attack
        if (e.getCause().name().equals("ENTITY_SWEEP_ATTACK")) {
            if (e.getDamager() instanceof Player && isModuleActiveFor((Player) e.getDamager(), disableSwordSweep)) {
                e.setCancelled(true);
                return;
            }
        }

        // Legacy offhand-shield sword blocking damage reduction (only used when native 1.21.5+ blocks_attacks is unavailable)
        if (!BedWars.nms.supportsNativeSwordBlocking()
                && e.getEntity() instanceof Player && isModuleActiveFor((Player) e.getEntity(), swordBlocking)) {
            Player victim = (Player) e.getEntity();
            if (savedOffhands.containsKey(victim.getUniqueId()) && victim.isBlocking()) {
                if (e.isApplicable(EntityDamageEvent.DamageModifier.BLOCKING)) {
                    e.setDamage(EntityDamageEvent.DamageModifier.BLOCKING, 0.0);
                }
                double factor = 1.0 - (swordBlockReduction / 100.0);
                e.setDamage(Math.max(0.0, e.getDamage() * factor));
            }
        }

        if (!(e.getDamager() instanceof Player)) return;
        Player attacker = (Player) e.getDamager();
        if (!isActiveFor(attacker)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;

        ItemStack weapon = BedWars.nms.getItemInHand(attacker);
        double damage = e.getDamage();

        // Old 1.8 tool / weapon base damage
        if (oldToolDamage && weapon != null) {
            Double oldBase = getOldBaseDamage(weapon.getType());
            Double modernBase = getModernBaseDamage(weapon.getType());
            if (oldBase != null && modernBase != null) {
                damage = Math.max(0.5, damage - modernBase + oldBase);
            }
        }

        // Old 1.8 Sharpness scaling (+1.25/level instead of 0.5*level + 0.5)
        if (oldSharpness && weapon != null && weapon.containsEnchantment(Enchantment.DAMAGE_ALL)) {
            int lvl = weapon.getEnchantmentLevel(Enchantment.DAMAGE_ALL);
            double modernBonus = 0.5 * lvl + 0.5;
            double oldBonus = 1.25 * lvl;
            damage = Math.max(0.5, damage - modernBonus + oldBonus);
        }

        // Old 1.8 critical hit rules (allow crit while sprinting)
        if (oldCriticalHits && isOldCriticalHit(attacker)) {
            if (attacker.isSprinting()) {
                // Vanilla 1.9+ suppresses crits while sprinting; restore 1.5x crit multiplier
                damage *= 1.5;
            }
        }

        e.setDamage(damage);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageKnockback(EntityDamageByEntityEvent e) {
        if (!oldPlayerKnockback) return;
        if (!(e.getDamager() instanceof Player) || !(e.getEntity() instanceof Player)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        Player attacker = (Player) e.getDamager();
        if (!isActiveFor(attacker)) return;
        Player victim = (Player) e.getEntity();
        ItemStack weapon = BedWars.nms.getItemInHand(attacker);
        applyOldKnockback(attacker, victim, weapon);
    }

    private boolean isOldCriticalHit(Player attacker) {
        return attacker.getFallDistance() > 0.0f
                && !attacker.isOnGround()
                && !attacker.isInsideVehicle()
                && !attacker.hasPotionEffect(PotionEffectType.BLINDNESS)
                && attacker.getLocation().getBlock().getType() != Material.LADDER
                && attacker.getLocation().getBlock().getType() != Material.VINE
                && !attacker.getLocation().getBlock().isLiquid();
    }

    private void applyOldKnockback(Player attacker, Player victim, ItemStack weapon) {
        double dx = attacker.getLocation().getX() - victim.getLocation().getX();
        double dz = attacker.getLocation().getZ() - victim.getLocation().getZ();
        double dist = Math.hypot(dx, dz);
        if (dist < 0.0001) {
            Vector dir = attacker.getLocation().getDirection();
            dx = -dir.getX();
            dz = -dir.getZ();
            dist = Math.max(0.0001, Math.hypot(dx, dz));
        }

        double nx = dx / dist;
        double nz = dz / dist;

        int kbBonus = (attacker.isSprinting() ? 1 : 0);
        if (weapon != null && weapon.containsEnchantment(Enchantment.KNOCKBACK)) {
            kbBonus += weapon.getEnchantmentLevel(Enchantment.KNOCKBACK);
        }

        final double finalNx = nx;
        final double finalNz = nz;
        final int finalKbBonus = kbBonus;

        Bukkit.getScheduler().runTask(BedWars.plugin, () -> {
            if (!victim.isOnline() || victim.isDead()) return;
            Vector v = victim.getVelocity();
            double friction = Math.max(0.1, kbFriction);
            double vx = v.getX() / friction - finalNx * kbHorizontal;
            double vy = v.getY() / friction + kbVertical;
            double vz = v.getZ() / friction - finalNz * kbHorizontal;

            if (vy > kbVerticalLimit) {
                vy = kbVerticalLimit;
            }
            if (finalKbBonus > 0) {
                double yawRad = Math.toRadians(attacker.getLocation().getYaw());
                vx += -Math.sin(yawRad) * finalKbBonus * kbExtraHorizontal;
                vy += kbExtraVertical;
                vz += Math.cos(yawRad) * finalKbBonus * kbExtraHorizontal;
            }
            victim.setVelocity(new Vector(vx, vy, vz));
        });
    }

    private static Double getOldBaseDamage(Material type) {
        switch (type.name()) {
            case "WOOD_SWORD":
            case "WOODEN_SWORD":
            case "GOLD_SWORD":
            case "GOLDEN_SWORD":
                return 5.0;
            case "STONE_SWORD":
                return 6.0;
            case "IRON_SWORD":
                return 7.0;
            case "DIAMOND_SWORD":
                return 8.0;
            case "NETHERITE_SWORD":
                return 9.0;
            case "WOOD_AXE":
            case "WOODEN_AXE":
            case "GOLD_AXE":
            case "GOLDEN_AXE":
                return 4.0;
            case "STONE_AXE":
                return 5.0;
            case "IRON_AXE":
                return 6.0;
            case "DIAMOND_AXE":
                return 7.0;
            case "NETHERITE_AXE":
                return 8.0;
            default:
                return null;
        }
    }

    private static Double getModernBaseDamage(Material type) {
        switch (type.name()) {
            case "WOOD_SWORD":
            case "WOODEN_SWORD":
            case "GOLD_SWORD":
            case "GOLDEN_SWORD":
                return 4.0;
            case "STONE_SWORD":
                return 5.0;
            case "IRON_SWORD":
                return 6.0;
            case "DIAMOND_SWORD":
                return 7.0;
            case "NETHERITE_SWORD":
                return 8.0;
            case "WOOD_AXE":
            case "WOODEN_AXE":
            case "GOLD_AXE":
            case "GOLDEN_AXE":
                return 7.0;
            case "STONE_AXE":
            case "IRON_AXE":
            case "DIAMOND_AXE":
                return 9.0;
            case "NETHERITE_AXE":
                return 10.0;
            default:
                return null;
        }
    }

    // ---- Fishing rod 1.8 knockback ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFishingHookHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof FishHook)) return;
        FishHook hook = (FishHook) e.getEntity();
        if (!(hook.getShooter() instanceof Player)) return;
        Player shooter = (Player) hook.getShooter();
        if (!isModuleActiveFor(shooter, oldFishingKnockback)) return;

        // Find player hit within hook bounding area
        Player hitPlayer = null;
        for (Entity nearby : hook.getNearbyEntities(0.6, 0.6, 0.6)) {
            if (nearby instanceof Player && !nearby.equals(shooter)) {
                hitPlayer = (Player) nearby;
                break;
            }
        }
        if (hitPlayer == null) return;

        IArena arena = Arena.getArenaByPlayer(shooter);
        if (arena != null) {
            if (!arena.isPlayer(hitPlayer) || arena.isSpectator(hitPlayer) || arena.isReSpawning(hitPlayer)) return;
            if (arena.getTeam(shooter) != null && arena.getTeam(shooter).equals(arena.getTeam(hitPlayer))) return;
        }

        if (hitPlayer.getNoDamageTicks() > hitPlayer.getMaximumNoDamageTicks() / 2) return;
        if (fishingDamage > 0) {
            hitPlayer.damage(fishingDamage, shooter);
        }
        Vector kb = hitPlayer.getLocation().toVector().subtract(shooter.getLocation().toVector());
        kb.setY(0);
        if (kb.lengthSquared() > 0.0001) {
            kb.normalize().multiply(0.4);
        }
        kb.setY(0.36);
        hitPlayer.setVelocity(kb);
    }

    // ---- Sword blocking / automatic shield for block-hitting ----

    @EventHandler(priority = EventPriority.LOW)
    public void onSwordBlockInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && isInteractiveBlock(e.getClickedBlock())) return;
        activateSwordBlock(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onSwordBlockInteractEntity(PlayerInteractEntityEvent e) {
        Entity target = e.getRightClicked();
        if (target == null || target.hasMetadata("NPC")) return;
        // Activate shield when block-hitting combat targets (real players or hostile mobs), never shop NPCs
        if (!(target instanceof LivingEntity)) return;
        String typeName = target.getType().name();
        if (typeName.equals("VILLAGER") || typeName.equals("ARMOR_STAND") || typeName.equals("WANDERING_TRADER")) return;
        activateSwordBlock(e.getPlayer());
    }

    private void activateSwordBlock(Player p) {
        if (p == null || !isModuleActiveFor(p, swordBlocking)) return;

        ItemStack main = BedWars.nms.getItemInHand(p);
        if (main == null || !BedWars.nms.isSword(main)) return;

        // On 1.21.5+ / 26.1 / 26.3, swords block natively via DataComponents.BLOCKS_ATTACKS (no offhand shield)
        if (BedWars.nms.supportsNativeSwordBlocking()) {
            syncNativeSwordBlockingSlot(p, p.getInventory().getHeldItemSlot());
            return;
        }

        Material shieldMat;
        try {
            shieldMat = Material.valueOf("SHIELD");
        } catch (IllegalArgumentException ex) {
            return;
        }

        if (!savedOffhands.containsKey(p.getUniqueId())) {
            ItemStack offhand = BedWars.nms.getOffHandItem(p);
            ItemStack toSave = (offhand != null && offhand.getType() != Material.AIR && !isTempShield(offhand))
                    ? offhand.clone()
                    : new ItemStack(Material.AIR);
            savedOffhands.put(p.getUniqueId(), toSave);
            ItemStack tempShield = BedWars.nms.setTag(new ItemStack(shieldMat), TEMP_SHIELD_TAG, "true");
            BedWars.nms.setOffHandItem(p, tempShield);
            p.updateInventory();
        }

        BukkitTask existing = swordBlockTasks.remove(p.getUniqueId());
        if (existing != null) existing.cancel();

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(BedWars.plugin, () -> {
            if (!p.isOnline() || !savedOffhands.containsKey(p.getUniqueId())) {
                restoreSwordBlock(p);
                return;
            }
            ItemStack held = BedWars.nms.getItemInHand(p);
            if (held == null || !BedWars.nms.isSword(held)) {
                restoreSwordBlock(p);
                return;
            }
            if (!p.isBlocking()) {
                restoreSwordBlock(p);
            }
        }, swordBlockRestoreTicks, 2L);
        swordBlockTasks.put(p.getUniqueId(), task);
    }

    private static boolean isTempShield(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        if (!item.getType().name().equals("SHIELD")) return false;
        return "true".equals(BedWars.nms.getTag(item, TEMP_SHIELD_TAG));
    }

    private static boolean isInteractiveBlock(Block block) {
        if (block == null) return false;
        String name = block.getType().name();
        return name.contains("CHEST")
                || name.contains("DOOR")
                || name.contains("GATE")
                || name.contains("BUTTON")
                || name.contains("LEVER")
                || name.contains("SIGN")
                || name.contains("ANVIL")
                || name.contains("FURNACE")
                || name.contains("CRAFTING")
                || name.equals("WORKBENCH")
                || name.contains("ENCHANT")
                || name.contains("BREWING")
                || name.contains("HOPPER")
                || name.contains("DISPENSER")
                || name.contains("DROPPER")
                || name.contains("BARREL")
                || name.contains("SHULKER")
                || name.contains("BED");
    }

    @EventHandler
    public void onItemHeldChange(PlayerItemHeldEvent e) {
        restoreSwordBlock(e.getPlayer());
        if (BedWars.nms.supportsNativeSwordBlocking()) {
            syncNativeSwordBlockingSlot(e.getPlayer(), e.getNewSlot());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSwordBlockDeath(PlayerDeathEvent e) {
        restoreSwordBlock(e.getEntity());
        e.getDrops().removeIf(OldCombatManager::isTempShield);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwordBlockDrop(PlayerDropItemEvent e) {
        if (isTempShield(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
            restoreSwordBlock(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSwordBlockInventoryOpen(InventoryOpenEvent e) {
        if (e.getPlayer() instanceof Player) {
            restoreSwordBlock((Player) e.getPlayer());
        }
    }

    private void restoreSwordBlock(Player p) {
        if (p == null) return;
        BukkitTask task = swordBlockTasks.remove(p.getUniqueId());
        if (task != null) task.cancel();
        ItemStack saved = savedOffhands.remove(p.getUniqueId());
        if (saved != null && p.isOnline()) {
            BedWars.nms.setOffHandItem(p, saved);
            p.updateInventory();
        }
    }

    private void restoreAllSwordBlocks() {
        for (UUID uuid : savedOffhands.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                restoreSwordBlock(p);
            }
        }
        swordBlockTasks.values().forEach(BukkitTask::cancel);
        swordBlockTasks.clear();
        savedOffhands.clear();
    }

    // ---- Old Golden Apples ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onConsumeGoldenApple(PlayerItemConsumeEvent e) {
        Player p = e.getPlayer();
        if (!isModuleActiveFor(p, oldGoldenApples)) return;
        ItemStack item = e.getItem();
        if (item == null) return;

        String name = item.getType().name();
        if (name.equals("GOLDEN_APPLE") && item.getDurability() == 0) {
            Bukkit.getScheduler().runTask(BedWars.plugin, () -> {
                if (!p.isOnline()) return;
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1), true);
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 2400, 0), true);
            });
        } else if (name.equals("ENCHANTED_GOLDEN_APPLE") || (name.equals("GOLDEN_APPLE") && item.getDurability() == 1)) {
            Bukkit.getScheduler().runTask(BedWars.plugin, () -> {
                if (!p.isOnline()) return;
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 600, 4), true);
                p.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, 6000, 0), true);
                p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 6000, 0), true);
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 2400, 0), true);
            });
        }
    }

    // ---- Old 1.8 Health Regeneration ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerRegen(EntityRegainHealthEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        if (e.getRegainReason() != EntityRegainHealthEvent.RegainReason.SATIATED) return;
        Player p = (Player) e.getEntity();
        if (!isModuleActiveFor(p, oldPlayerRegen)) return;

        e.setCancelled(true);
        long now = System.currentTimeMillis();
        long last = lastRegenTime.getOrDefault(p.getUniqueId(), 0L);
        if (now - last < regenIntervalMs) return;

        lastRegenTime.put(p.getUniqueId(), now);
        double maxHealth = p.getMaxHealth();
        if (p.getHealth() < maxHealth) {
            p.setHealth(Math.min(maxHealth, p.getHealth() + regenAmount));
            p.setExhaustion(p.getExhaustion() + regenExhaustion);
        }
    }

    // ---- Disable Ender Pearl Cooldown ----

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnderPearlLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player)) return;
        if (!e.getEntity().getType().name().equals("ENDER_PEARL")) return;
        Player p = (Player) e.getEntity().getShooter();
        if (!isModuleActiveFor(p, disableEnderPearlCooldown)) return;
        Bukkit.getScheduler().runTask(BedWars.plugin, () -> BedWars.nms.clearEnderPearlCooldown(p));
    }

    // ---- Disable Offhand Inventory Slot ----

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOffhandInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();
        if (isTempShield(e.getCurrentItem()) || isTempShield(e.getCursor())) {
            e.setCancelled(true);
            restoreSwordBlock(p);
            return;
        }
        if (!isModuleActiveFor(p, disableOffhand)) {
            if (BedWars.nms.supportsNativeSwordBlocking()) {
                Bukkit.getScheduler().runTask(BedWars.plugin, () -> syncNativeSwordBlocking(p));
            }
            return;
        }
        if (e.getSlot() == 40) {
            e.setCancelled(true);
        } else if (BedWars.nms.supportsNativeSwordBlocking()) {
            Bukkit.getScheduler().runTask(BedWars.plugin, () -> syncNativeSwordBlocking(p));
        }
    }

    // ---- Disable Shield Crafting ----

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCraftShield(PrepareItemCraftEvent e) {
        if (!enabled || !disableShieldCrafting) return;
        ItemStack result = e.getInventory().getResult();
        if (result != null && result.getType().name().equals("SHIELD")) {
            e.getInventory().setResult(null);
        }
    }
}
