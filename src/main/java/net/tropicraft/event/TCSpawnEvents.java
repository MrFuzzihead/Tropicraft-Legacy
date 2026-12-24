package net.tropicraft.event;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.tropicraft.world.PassiveCreatureSpawner;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Drives {@link PassiveCreatureSpawner} once per server tick. Vanilla's own animal pass runs only every 400 ticks
 * and picks a random Y through the chunk, so it almost never places a Tropics passive (issue #63); this handler
 * gives the creature lists a reliable, surface-based spawn path instead.
 */
public class TCSpawnEvents {

    private final PassiveCreatureSpawner spawner = new PassiveCreatureSpawner();

    @SubscribeEvent
    public void tickServer(final TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        final MinecraftServer server = FMLCommonHandler.instance()
            .getMinecraftServerInstance();
        if (server == null || server.worldServers == null) {
            return;
        }
        for (final WorldServer world : server.worldServers) {
            if (world != null) {
                this.spawner.tickWorld(world);
            }
        }
    }
}
