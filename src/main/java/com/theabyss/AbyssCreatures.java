package com.theabyss;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Squid;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Server-side sea-creature spawning and simple depth-aware behavior. */
public final class AbyssCreatures {
    private final TheAbyssPlugin plugin;

    public AbyssCreatures(TheAbyssPlugin plugin) {
        this.plugin = plugin;
    }

    public void spawnFor(Player player) {
        World world = plugin.getAbyssWorld();
        if (world == null || player.getWorld() != world || player.getLocation().getY() > 55) return;

        List<Entity> nearby = world.getNearbyEntities(player.getLocation(), 56, 42, 56,
            entity -> plugin.creatureKind(entity) != null).stream().toList();
        if (nearby.size() >= 9) return;

        int y = player.getLocation().getBlockY();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 12; attempt++) {
            int range = y <= -240 ? 30 : 22;
            int x = player.getLocation().getBlockX() + random.nextInt(-range, range + 1);
            int z = player.getLocation().getBlockZ() + random.nextInt(-range, range + 1);
            int spawnY = Math.max(world.getMinHeight() + 8, Math.min(56, y + random.nextInt(-8, 9)));
            Location location = new Location(world, x + 0.5, spawnY + 0.2, z + 0.5);
            if (!world.getBlockAt(x, spawnY, z).isLiquid() || !world.getBlockAt(x, spawnY + 1, z).isLiquid()) {
                continue;
            }

            if (y > -80) {
                spawn(location, EntityType.SQUID, "drifter");
            } else if (y > -160) {
                if (random.nextBoolean()) spawn(location, EntityType.SQUID, "drifter");
                else spawn(location, EntityType.GLOW_SQUID, "lantern_ray");
            } else if (y > -240) {
                if (random.nextInt(4) == 0) spawn(location, EntityType.GLOW_SQUID, "lantern_ray");
                else spawn(location, EntityType.GUARDIAN, "trench_stalker");
            } else {
                boolean leviathanNearby = nearby.stream().anyMatch(entity -> "leviathan".equals(plugin.creatureKind(entity)));
                if (!leviathanNearby && random.nextInt(4) == 0) {
                    spawn(location, EntityType.ELDER_GUARDIAN, "leviathan");
                } else if (random.nextBoolean()) {
                    spawn(location, EntityType.GUARDIAN, "trench_stalker");
                } else {
                    spawn(location, EntityType.GLOW_SQUID, "lantern_ray");
                }
            }
            return;
        }
    }

    private void spawn(Location location, EntityType entityType, String kind) {
        Entity entity = location.getWorld().spawnEntity(location, entityType);
        if (!(entity instanceof Mob mob)) {
            entity.remove();
            return;
        }

        mob.getPersistentDataContainer().set(plugin.getCreatureKey(), PersistentDataType.STRING, kind);
        mob.setPersistent(true);
        mob.setAware(true);
        mob.setRemoveWhenFarAway(false);
        mob.setCustomName(switch (kind) {
            case "drifter" -> "Abyss Drifter";
            case "lantern_ray" -> "Lantern Ray";
            case "trench_stalker" -> "Trench Stalker";
            default -> "THE LEVIATHAN";
        });
        mob.setCustomNameVisible(true);
        mob.setTarget(null);

        switch (kind) {
            case "trench_stalker" -> {
                setAttribute(mob, Attribute.MAX_HEALTH, 90.0);
                mob.setHealth(Math.min(90.0, mob.getHealth()));
                setAttribute(mob, Attribute.SCALE, 1.65);
            }
            case "leviathan" -> {
                setAttribute(mob, Attribute.MAX_HEALTH, 360.0);
                mob.setHealth(360.0);
                setAttribute(mob, Attribute.SCALE, 3.8);
                setAttribute(mob, Attribute.FOLLOW_RANGE, 48.0);
                setAttribute(mob, Attribute.ATTACK_DAMAGE, 24.0);
                mob.setSilent(false);
            }
            default -> { }
        }
    }

    private void setAttribute(Mob mob, Attribute attribute, double value) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    /** Called every second. Non-Leviathan creatures observe players but never attack them. */
    public void tickCreatures() {
        World world = plugin.getAbyssWorld();
        if (world == null) return;

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof Mob mob)) continue;
            String kind = plugin.creatureKind(mob);
            if (kind == null) continue;

            Player nearest = world.getPlayers().stream()
                .filter(player -> player.getLocation().distanceSquared(mob.getLocation()) <= 50.0 * 50.0)
                .min(Comparator.comparingDouble(player -> player.getLocation().distanceSquared(mob.getLocation())))
                .orElse(null);

            if ("leviathan".equals(kind)) {
                if (mob.getLocation().getY() <= -240 && nearest != null
                    && nearest.getLocation().getY() <= -240
                    && nearest.getLocation().distanceSquared(mob.getLocation()) <= 13.0 * 13.0) {
                    mob.setTarget(nearest);
                    try {
                        mob.getPathfinder().moveTo(nearest.getLocation(), 1.15);
                    } catch (RuntimeException ignored) {
                        // Elder Guardian beam targeting still works if a path cannot be found.
                    }
                } else {
                    mob.setTarget(null);
                }
                continue;
            }

            mob.setTarget(null);
            if (nearest != null && nearest.getLocation().distanceSquared(mob.getLocation()) < 30.0 * 30.0) {
                face(mob, nearest.getEyeLocation());
                if ("trench_stalker".equals(kind)
                    && nearest.getLocation().distanceSquared(mob.getLocation()) > 8.0 * 8.0
                    && mob.getTicksLived() % 80 < 20) {
                    try {
                        mob.getPathfinder().moveTo(nearest.getLocation(), 0.55);
                    } catch (RuntimeException ignored) {
                        // The Stalker can still watch from its current ridge.
                    }
                }
            } else if (mob.getTicksLived() % 100 < 20) {
                wander(mob);
            }
        }
    }

    private void face(Mob mob, Location target) {
        Vector direction = target.toVector().subtract(mob.getLocation().toVector());
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.getX(), direction.getZ()));
        mob.setRotation(yaw, 0.0f);
    }

    private void wander(Mob mob) {
        World world = mob.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int x = mob.getLocation().getBlockX() + random.nextInt(-14, 15);
        int z = mob.getLocation().getBlockZ() + random.nextInt(-14, 15);
        int y = mob.getLocation().getBlockY() + random.nextInt(-5, 6);
        y = Math.max(world.getMinHeight() + 2, Math.min(58, y));
        if (!world.getBlockAt(x, y, z).isLiquid()) return;
        try {
            mob.getPathfinder().moveTo(new Location(world, x + 0.5, y + 0.5, z + 0.5), 0.65);
        } catch (RuntimeException ignored) {
            // Passive wandering is intentionally best-effort.
        }
    }
}
