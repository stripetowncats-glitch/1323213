package com.theabyss;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.HeightMap;

import java.util.List;

/** Places five seabed research facilities and their readable written logs. */
public final class AbyssStructures {
    private record Log(String title, String author, List<String> pages) { }
    private record Site(String id, int x, int z, int radius, String name, Material wall, List<Log> logs) { }

    private final TheAbyssPlugin plugin;
    private final List<Site> sites;

    public AbyssStructures(TheAbyssPlugin plugin) {
        this.plugin = plugin;
        this.sites = List.of(
            new Site("survey_outpost_04", 790, 970, 7, "Survey Outpost 04", Material.PRISMARINE,
                List.of(new Log("Survey Log 04", "M. Kessler", List.of(
                    "Day 6. The upper water is full of harmless drifters. They circle the station windows and seem to study the people inside.",
                    "We have marked the seabed with blue lights. The rays follow them, but never approach the surface lamps.",
                    "A low vibration comes from the south trench. It is too slow to be a machine."
                )))),
            new Site("pelagic_station", 1180, 760, 9, "Pelagic Research Station", Material.PRISMARINE_BRICKS,
                List.of(
                    new Log("Pelagic Field Notes", "Dr. Elara Voss", List.of(
                        "The Lantern Rays are not predators. They hover at the edge of the light and turn as one when a diver moves.",
                        "Their glow is strongest near mineral vents. We think the lights are a form of communication, not a lure.",
                        "Do not mistake curiosity for aggression. The ocean can watch us without harming us."
                    )),
                    new Log("Pressure Suit Notes", "Chief Engineer Rami", List.of(
                        "Copper seals corrode less quickly when paired with treated leather. Keep spare gaskets by the airlock.",
                        "The helmet glass needs two layers. A single pane cracked during the descent test.",
                        "The complete suit maintains a breathing reserve and makes swimming in heavy water much easier."
                    ))
                )),
            new Site("trench_observatory", 1390, 1110, 10, "Trench Observation Laboratory", Material.DARK_PRISMARINE,
                List.of(
                    new Log("Trench Watch Report", "Observer N. Imani", List.of(
                        "The Stalkers patrol the deeper ridges. They approach the observation glass, turn toward us, and then drift away.",
                        "No attack has been recorded. They appear to defend a boundary, not hunt every creature that crosses it.",
                        "At the bottom of the trench the water becomes almost completely dark. Our lights reach only a short distance."
                    )),
                    new Log("Acoustic Record 17", "A. Chen", List.of(
                        "Three knocks. A pause. Then a sound like stone sliding across stone.",
                        "The sound returned from below us, though the floor map shows no cave beneath the station.",
                        "The signal stopped whenever we powered down the outer lights. Something is listening for the lamps."
                    ))
                )),
            new Site("thalassa_archive", 1010, 1470, 11, "Project THALASSA Archive", Material.PRISMARINE_BRICKS,
                List.of(
                    new Log("Project THALASSA", "Director S. Vale", List.of(
                        "Our mission was to catalogue the abyss, not to wake it. The first surveys found a migration route through the deepest basin.",
                        "The large shape recorded below the southern shelf is not a school of fish. It moves alone and changes direction when it hears engines.",
                        "All personnel must remain above the final pressure marker. No expedition is to approach the giant below."
                    )),
                    new Log("Last Transmission", "Dr. Elara Voss", List.of(
                        "The Leviathan ignored the lights. It ignored the drone. It ignored the flare we dropped into the trench.",
                        "It watched the airlock for almost an hour. Then the sonar went silent, and every Lantern Ray fled upward.",
                        "If you find this archive, do not follow the sound. Keep your suit sealed and leave the trench alone."
                    ))
                )),
            new Site("leviathan_annex", 1600, 1570, 9, "Leviathan Containment Annex", Material.POLISHED_DEEPSLATE,
                List.of(
                    new Log("Containment Protocol", "Abyss Research Authority", List.of(
                        "WARNING: This annex was abandoned after repeated pressure failures. The specimen was never contained; these walls were built only to observe it.",
                        "The Leviathan does not pursue divers in the upper ocean. Every confirmed strike occurred after a diver crossed the deepest pressure line and came too close.",
                        "Do not open the outer shutters. Do not use sonar. Do not mistake silence for an empty trench."
                    )),
                    new Log("Anatomy of a Giant", "Dr. Ilya Moroz", List.of(
                        "Its shadow spans the full observation window. The body is larger than any creature in the known ocean.",
                        "The eyes turn toward movement long before the body follows. The creature appears to remember divers that retreat.",
                        "The lower ocean is its territory. We are visitors, and the warning signs should have been enough."
                    ))
                ))
        );
    }

    public void generateNear(org.bukkit.entity.Player player) {
        World world = plugin.getAbyssWorld();
        if (world == null || player.getWorld() != world) return;

        for (Site site : sites) {
            if (plugin.isStructureGenerated(site.id())) continue;
            double dx = player.getLocation().getX() - site.x();
            double dz = player.getLocation().getZ() - site.z();
            if (dx * dx + dz * dz > 90.0 * 90.0) continue;

            int minChunkX = (site.x() - site.radius() - 2) >> 4;
            int maxChunkX = (site.x() + site.radius() + 2) >> 4;
            int minChunkZ = (site.z() - site.radius() - 2) >> 4;
            int maxChunkZ = (site.z() + site.radius() + 2) >> 4;
            boolean loaded = true;
            for (int cx = minChunkX; cx <= maxChunkX; cx++) {
                for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                    if (!world.isChunkLoaded(cx, cz)) loaded = false;
                }
            }
            if (!loaded) continue;

            int floorY = world.getHighestBlockYAt(site.x(), site.z(), HeightMap.OCEAN_FLOOR);
            if (floorY > -155 || floorY < world.getMinHeight() + 18) continue;

            buildSite(world, site, floorY);
            plugin.markStructureGenerated(site.id());
            plugin.getLogger().info("Generated " + site.name() + " at " + site.x() + ", " + floorY + ", " + site.z());
        }
    }

    private void buildSite(World world, Site site, int floorY) {
        int radius = site.radius();
        int height = site.radius() >= 10 ? 7 : 6;
        Material floor = site.id().equals("leviathan_annex") ? Material.POLISHED_DEEPSLATE : Material.PRISMARINE_BRICKS;
        Material window = Material.TINTED_GLASS;
        int x0 = site.x();
        int z0 = site.z();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                world.getBlockAt(x0 + dx, floorY, z0 + dz).setType(floor, false);
                boolean edge = Math.abs(dx) == radius || Math.abs(dz) == radius;
                for (int dy = 1; dy <= height; dy++) {
                    Block block = world.getBlockAt(x0 + dx, floorY + dy, z0 + dz);
                    if (!edge) {
                        block.setType(Material.AIR, false);
                        continue;
                    }
                    boolean windowBand = dy == 2 || dy == 3;
                    boolean onWall = (Math.abs(dx) == radius && Math.abs(dz) < radius - 2)
                        || (Math.abs(dz) == radius && Math.abs(dx) < radius - 2);
                    block.setType(windowBand && onWall ? window : site.wall(), false);
                }
            }
        }

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean edge = Math.abs(dx) == radius || Math.abs(dz) == radius;
                Material roof = edge ? site.wall()
                    : (Math.abs(dx) % 4 == 0 && Math.abs(dz) % 4 == 0 ? Material.SEA_LANTERN : floor);
                world.getBlockAt(x0 + dx, floorY + height + 1, z0 + dz).setType(roof, false);
            }
        }

        // A two-block iron airlock door on the south wall.
        int doorZ = z0 + radius;
        Door lower = (Door) Bukkit.createBlockData(Material.IRON_DOOR);
        lower.setHalf(Bisected.Half.BOTTOM);
        lower.setFacing(BlockFace.SOUTH);
        Door upper = (Door) lower.clone();
        upper.setHalf(Bisected.Half.TOP);
        world.getBlockAt(x0, floorY + 1, doorZ).setBlockData(lower, false);
        world.getBlockAt(x0, floorY + 2, doorZ).setBlockData(upper, false);

        // Lab props and a pair of written-log barrels.
        world.getBlockAt(x0, floorY + 1, z0).setType(Material.CRAFTING_TABLE, false);
        world.getBlockAt(x0 - 1, floorY + 1, z0).setType(Material.SEA_LANTERN, false);
        world.getBlockAt(x0 + 1, floorY + 1, z0).setType(Material.SEA_LANTERN, false);
        world.getBlockAt(x0 - 3, floorY + 1, z0 - 3).setType(Material.BARREL, false);
        world.getBlockAt(x0 + 3, floorY + 1, z0 - 3).setType(Material.BARREL, false);

        if (!site.logs().isEmpty()) putLogs(world, x0 - 3, floorY + 1, z0 - 3, site.logs().get(0));
        if (site.logs().size() > 1) putLogs(world, x0 + 3, floorY + 1, z0 - 3, site.logs().get(1));

        world.getBlockAt(x0, floorY + 3, z0 - radius + 1).setType(Material.REDSTONE_LAMP, false);
        world.getBlockAt(x0, floorY + 2, z0 - radius + 1).setType(Material.LEVER, false);
    }

    private void putLogs(World world, int x, int y, int z, Log log) {
        Block block = world.getBlockAt(x, y, z);
        BlockState state = block.getState();
        if (!(state instanceof Barrel barrel)) return;
        barrel.getInventory().addItem(createBook(log));
        barrel.update(true, false);
    }

    private ItemStack createBook(Log log) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        ItemMeta rawMeta = book.getItemMeta();
        if (rawMeta instanceof BookMeta meta) {
            meta.title(Component.text(log.title(), NamedTextColor.DARK_AQUA));
            meta.author(Component.text(log.author(), NamedTextColor.GRAY));
            meta.addPages(log.pages().stream().map(Component::text).toArray(Component[]::new));
            book.setItemMeta(meta);
        }
        return book;
    }
}
