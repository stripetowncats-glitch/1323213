package com.theabyss;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

/** Main server plugin entry point. */
public final class TheAbyssPlugin extends JavaPlugin implements Listener {
    public static final NamespacedKey DIMENSION_KEY = new NamespacedKey("theabyss", "deep_ocean");
    private static final double CENTER_X = 1000.5;
    private static final double CENTER_Z = 1000.5;
    private static final int OCEAN_DIAMETER = 5000;

    private NamespacedKey creatureKey;
    private World overworld;
    private World abyssWorld;
    private AbyssItems abyssItems;
    private AbyssStructures structures;
    private AbyssCreatures creatures;

    @Override
    public void onEnable() {
        creatureKey = new NamespacedKey(this, "abyss_creature");
        abyssItems = new AbyssItems(this);
        structures = new AbyssStructures(this);
        creatures = new AbyssCreatures(this);
        overworld = Bukkit.getWorlds().stream()
            .filter(world -> world.getEnvironment() == World.Environment.NORMAL)
            .findFirst().orElse(Bukkit.getWorlds().get(0));

        getServer().getPluginManager().registerEvents(this, this);
        abyssItems.registerRecipes();
        registerCommands();

        Bukkit.getScheduler().runTask(this, this::loadAbyssWorld);
        Bukkit.getScheduler().runTaskTimer(this, this::tickPlayers, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, () -> creatures.tickCreatures(), 40L, 20L);
        getLogger().info("The Abyss Paper plugin enabled. The custom dimension datapack is embedded in this plugin.");
    }

    private void registerCommands() {
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            LiteralArgumentBuilder<CommandSourceStack> root = LiteralArgumentBuilder.<CommandSourceStack>literal("abyss")
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("enter").executes(context -> {
                    if (!(context.getSource().getSender() instanceof Player player)) {
                        context.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
                        return 0;
                    }
                    enterAbyss(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("spawn").executes(context -> {
                    if (!(context.getSource().getSender() instanceof Player player)) {
                        context.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
                        return 0;
                    }
                    enterAbyss(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("return").executes(context -> {
                    if (!(context.getSource().getSender() instanceof Player player)) {
                        context.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
                        return 0;
                    }
                    returnToOverworld(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("setup").executes(context -> {
                    loadAbyssWorld();
                    context.getSource().getSender().sendMessage(Component.text(
                        abyssWorld == null ? "The deep-ocean dimension is not available. Check the console for datapack errors."
                            : "The Abyss dimension is loaded. Minimum Y: " + abyssWorld.getMinHeight(),
                        abyssWorld == null ? NamedTextColor.RED : NamedTextColor.GREEN));
                    return abyssWorld == null ? 0 : Command.SINGLE_SUCCESS;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("status").executes(context -> {
                    if (abyssWorld == null) {
                        context.getSource().getSender().sendMessage(Component.text(
                            "The Abyss world is NOT loaded. Run /abyss setup and check the server console.",
                            NamedTextColor.RED));
                        return 0;
                    }
                    String detail = "Loaded world " + abyssWorld.getName() + " (" + abyssWorld.getKey()
                        + "), height " + abyssWorld.getMinHeight() + " to " + abyssWorld.getMaxHeight()
                        + ", spawn water block=" + abyssWorld.getBlockAt(1000, 48, 1000).getType();
                    context.getSource().getSender().sendMessage(Component.text(detail, NamedTextColor.GREEN));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("info").executes(context -> {
                    context.getSource().getSender().sendMessage(Component.text(
                        "The Abyss is a separate dimension, not an ocean generated in the Overworld. Use /abyss spawn (or /abyss enter) to travel there. Return with /abyss return.",
                        NamedTextColor.AQUA));
                    return Command.SINGLE_SUCCESS;
                }));

            event.registrar().register(root.build(), "Enter and explore The Abyss", List.of("deepocean"));
        });
    }

    private void loadAbyssWorld() {
        try {
            World found = Bukkit.getWorld(DIMENSION_KEY);
            if (found == null) {
                found = Bukkit.createWorld(WorldCreator.ofNameAndKey("abyss", DIMENSION_KEY));
            }
            if (found == null) {
                getLogger().severe("Could not load dimension theabyss:deep_ocean. Check that the embedded datapack was accepted by Paper.");
                return;
            }
            if (found.getMinHeight() > -300 || found.getMaxHeight() < 64) {
                getLogger().severe("The Abyss dimension loaded with unexpected height " + found.getMinHeight()
                    + " to " + found.getMaxHeight() + ". The dimension datapack may not have loaded correctly.");
                return;
            }

            abyssWorld = found;
            abyssWorld.getWorldBorder().setCenter(1000.0, 1000.0);
            abyssWorld.getWorldBorder().setSize(OCEAN_DIAMETER);
            abyssWorld.getWorldBorder().setDamageAmount(0.0);
            // The dimension's sea level is Y=63. Spawn well below the surface, inside
            // generated water, while leaving plenty of vertical room above the seabed.
            abyssWorld.setSpawnLocation(1000, 48, 1000);
            // Generate the arrival chunk before the first player teleport.
            abyssWorld.getChunkAt(1000 >> 4, 1000 >> 4);
            getLogger().info("The Abyss is ready: key " + DIMENSION_KEY + ", border 5000x5000, height " + abyssWorld.getMinHeight()
                + " to " + abyssWorld.getMaxHeight() + ".");
        } catch (Exception exception) {
            getLogger().severe("Failed to load The Abyss dimension: " + exception.getMessage());
            exception.printStackTrace();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (abyssWorld == null || overworld == null) return;
        // Teleports are handled separately below so a command such as
        // /tp <player> 1000 100 1000 reliably triggers the ocean entrance.
        if (event instanceof PlayerTeleportEvent) return;
        Location to = event.getTo();
        if (to == null || to.getWorld() != overworld) return;
        if (isAtAbyssEntrance(to)) enterAbyss(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleportToEntrance(PlayerTeleportEvent event) {
        Location to = event.getTo();
        if (abyssWorld == null || overworld == null || to == null || to.getWorld() != overworld
            || !isAtAbyssEntrance(to)) return;

        // Run after the original teleport completes to avoid nesting teleports
        // while Paper is processing the command's PlayerTeleportEvent.
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline() && player.getWorld() == overworld
                && isAtAbyssEntrance(player.getLocation())) {
                enterAbyss(player);
            }
        });
    }

    private boolean isAtAbyssEntrance(Location location) {
        return Math.abs(location.getX() - CENTER_X) <= 2.5
            && Math.abs(location.getZ() - CENTER_Z) <= 2.5;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(this, () -> {
            if (abyssWorld != null && player.getWorld() == overworld
                && Math.abs(player.getLocation().getX() - CENTER_X) <= 2.5
                && Math.abs(player.getLocation().getZ() - CENTER_Z) <= 2.5) {
                enterAbyss(player);
            }
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomCreatureTarget(EntityTargetLivingEntityEvent event) {
        Entity entity = event.getEntity();
        String kind = creatureKind(entity);
        if (kind == null) return;

        if (!"leviathan".equals(kind)) {
            event.setCancelled(true);
            return;
        }

        if (!(event.getTarget() instanceof Player target)
            || entity.getLocation().getY() > -240
            || target.getLocation().getY() > -240
            || entity.getLocation().distanceSquared(target.getLocation()) > 13.0 * 13.0) {
            event.setCancelled(true);
        }
    }

    private void tickPlayers() {
        if (abyssWorld == null) return;
        for (Player player : new ArrayList<>(abyssWorld.getPlayers())) {
            if (player.isInWater()) {
                if (abyssItems.hasFullSet(player)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 60, 0, true, false, false));
                    player.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 60, 0, true, false, false));
                }

                int y = player.getLocation().getBlockY();
                if (y < -90) {
                    int duration = y < -210 ? 100 : 60;
                    player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, duration, 0, true, false, false));
                }
            }

            if (player.getTicksLived() % 100 == 0) structures.generateNear(player);
            if (player.getTicksLived() % 240 == 0) creatures.spawnFor(player);
        }
    }

    private void enterAbyss(Player player) {
        if (abyssWorld == null) {
            player.sendMessage(Component.text("The Abyss is still starting. Try /abyss setup in a moment.", NamedTextColor.RED));
            return;
        }
        // Ensure the spawn chunk is present and send the player to the ocean water column.
        abyssWorld.getChunkAt(1000 >> 4, 1000 >> 4);
        Location destination = new Location(abyssWorld, CENTER_X, 48.0, CENTER_Z, player.getYaw(), player.getPitch());
        boolean teleported = player.teleport(destination);
        if (!teleported) {
            player.sendMessage(Component.text("Teleport failed. Check the server console for The Abyss world errors.", NamedTextColor.RED));
            return;
        }
        player.sendMessage(Component.text("The sunlight fades above you. Welcome to The Abyss.", NamedTextColor.DARK_AQUA));
        player.sendMessage(Component.text("You are in the separate deep-ocean dimension. Use /abyss return to leave.", NamedTextColor.GRAY));
    }

    private void returnToOverworld(Player player) {
        if (overworld == null) return;
        int surfaceY = overworld.getHighestBlockYAt(1008, 1000, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
        player.teleport(new Location(overworld, 1008.5, surfaceY, 1000.5, player.getYaw(), player.getPitch()));
        player.sendMessage(Component.text("You return to the Overworld.", NamedTextColor.GREEN));
    }

    public World getAbyssWorld() {
        return abyssWorld;
    }

    public NamespacedKey getCreatureKey() {
        return creatureKey;
    }

    public String creatureKind(Entity entity) {
        return entity.getPersistentDataContainer().get(creatureKey, PersistentDataType.STRING);
    }

    public boolean isStructureGenerated(String id) {
        return getConfig().getStringList("generated-structures").contains(id);
    }

    public void markStructureGenerated(String id) {
        List<String> generated = new ArrayList<>(getConfig().getStringList("generated-structures"));
        if (!generated.contains(id)) generated.add(id);
        getConfig().set("generated-structures", generated);
        saveConfig();
    }
}
