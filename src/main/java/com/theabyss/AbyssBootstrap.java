package com.theabyss;

import io.papermc.paper.datapack.Datapack;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;

import java.net.URI;
import java.util.Objects;

/** Registers the custom dimension datapack before worlds are loaded. */
public final class AbyssBootstrap implements PluginBootstrap {
    @Override
    public void bootstrap(BootstrapContext context) {
        context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY, event -> {
            try {
                URI packUri = Objects.requireNonNull(
                    AbyssBootstrap.class.getResource("/pack"),
                    "The embedded The Abyss datapack is missing from the plugin JAR"
                ).toURI();

                event.registrar().discoverPack(packUri, "deep_ocean", configurer -> configurer
                    .title(Component.text("The Abyss - Deep Ocean"))
                    .autoEnableOnServerStart(true)
                    .position(true, Datapack.Position.TOP));
            } catch (Exception exception) {
                throw new IllegalStateException("Could not register The Abyss dimension datapack", exception);
            }
        });
    }
}
