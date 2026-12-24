package net.tropicraft.world;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.WeightedRandom;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.ForgeEventFactory;
import net.tropicraft.config.ConfigSpawns;
import net.tropicraft.entity.hostile.EntityTreeFrogBlue;
import net.tropicraft.entity.hostile.EntityTreeFrogRed;
import net.tropicraft.entity.hostile.EntityTreeFrogYellow;
import net.tropicraft.entity.passive.EntityIguana;
import net.tropicraft.entity.passive.EntityTreeFrogGreen;
import net.tropicraft.entity.passive.Failgull;
import net.tropicraft.entity.passive.VMonkey;
import net.tropicraft.world.biomes.BiomeGenTropicraft;

import cpw.mods.fml.common.eventhandler.Event.Result;

/**
 * Spawns the passive and ambient Tropics mobs that live in the biome creature lists.
 * <p>
 * Vanilla's {@code SpawnerAnimals} cannot do this job for them (issue #63): animal spawns are only attempted every
 * 400 ticks, the candidate Y is picked uniformly through the whole chunk height and is never re-rolled (only X and Z
 * are jittered), and the candidate must sit exactly one block above a solid-top block. Ground mobs therefore almost
 * never land on a valid spot, and flyers such as {@link Failgull} - which are supposed to spawn in the air - can
 * only spawn when the random Y happens to land on the ground. This spawner instead picks the surface height with
 * {@link World#getTopSolidOrLiquidBlock}, places ground mobs on it, places flyers a few blocks above it, and then
 * still requires {@link EntityLiving#getCanSpawnHere()} to pass, so every mob keeps its own spawn rules.
 * <p>
 * It reads the same biome creature lists and the same {@link ConfigSpawns} values as vanilla, so a weight of 0
 * disables a mob here too. Vanilla's creature pass still runs on its own schedule; it is simply no longer the only
 * (and effectively broken) path.
 */
public class PassiveCreatureSpawner {

    /** Every passive class that can appear in a Tropicraft creature list; used for the global cap. */
    static final Class<? extends EntityLiving>[] PASSIVE_CLASSES = new Class[] { EntityTreeFrogBlue.class,
        EntityTreeFrogGreen.class, EntityTreeFrogRed.class, EntityTreeFrogYellow.class, VMonkey.class,
        EntityIguana.class, Failgull.class };

    /** How far from a player a spawn is attempted at minimum, matching vanilla's 24-block spawn protection. */
    static final double MIN_SPAWN_DISTANCE = 24.0D;

    /** How far from a player a spawn is attempted at most. Inside vanilla's 8-chunk radius, close enough to see. */
    static final double MAX_SPAWN_DISTANCE = 48.0D;

    /** Flyers spawn this many blocks above the surface air block, plus a random 0-2 more. */
    static final int FLYER_MIN_ALTITUDE = 3;

    /** Jitter applied to group members, in blocks, around the chosen spot. */
    static final int GROUP_JITTER = 2;

    /** One attempt per player, per interval, in {@link #tickWorld(WorldServer)}. */
    public void tickWorld(final WorldServer world) {
        if (world == null || world.isRemote) {
            return;
        }
        if (!world.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning")) {
            return;
        }
        if (world.playerEntities.isEmpty()) {
            return;
        }
        if (!shouldAttempt(
            world.getWorldInfo()
                .getWorldTotalTime(),
            ConfigSpawns.creatureSpawnIntervalTicks)) {
            return;
        }
        final EntityPlayer player = world.playerEntities.get(world.rand.nextInt(world.playerEntities.size()));
        trySpawnNearPlayer(world, world.rand, player);
    }

    /**
     * Attempts one spawn in a ring around {@code player} and returns how many mobs were spawned.
     */
    public int trySpawnNearPlayer(final World world, final Random rand, final EntityPlayer player) {
        final double angle = rand.nextDouble() * Math.PI * 2.0D;
        final double distance = MIN_SPAWN_DISTANCE + rand.nextInt((int) (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE) + 1);
        final int x = MathHelper.floor_double(player.posX + Math.cos(angle) * distance);
        final int z = MathHelper.floor_double(player.posZ + Math.sin(angle) * distance);
        return trySpawnAt(world, rand, x, z);
    }

    /**
     * Attempts one group spawn at {@code (x, z)} using the creature list of the biome there. Returns how many mobs
     * were spawned (0 if the biome is not a Tropics biome, the list is empty, the cap is reached, or no candidate
     * position passes the gates).
     */
    public int trySpawnAt(final World world, final Random rand, final int x, final int z) {
        final BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (!(biome instanceof BiomeGenTropicraft)) {
            return 0;
        }
        final List<BiomeGenBase.SpawnListEntry> list = biome.getSpawnableList(EnumCreatureType.creature);
        if (list == null || list.isEmpty() || ConfigSpawns.creatureSpawnMaxPassives <= 0) {
            return 0;
        }
        if (countPassives(world) >= ConfigSpawns.creatureSpawnMaxPassives) {
            return 0;
        }
        final BiomeGenBase.SpawnListEntry entry = pickEntry(list, rand);
        if (entry == null) {
            return 0;
        }
        final boolean flying = EntityFlying.class.isAssignableFrom(entry.entityClass);
        final int surfaceY = world.getTopSolidOrLiquidBlock(x, z);
        if (surfaceY <= 0 || surfaceY >= world.getActualHeight() - 1) {
            return 0;
        }
        final int groupSize = groupSize(entry, rand);
        int spawned = 0;
        for (int i = 0; i < groupSize; ++i) {
            if (countPassives(world) >= ConfigSpawns.creatureSpawnMaxPassives) {
                break;
            }
            final int gx = x + rand.nextInt(2 * GROUP_JITTER + 1) - GROUP_JITTER;
            final int gz = z + rand.nextInt(2 * GROUP_JITTER + 1) - GROUP_JITTER;
            final int gy;
            if (flying) {
                // Flyers stay at the altitude chosen for the group; recomputing the surface per member would
                // put them on the ground on a slope, which is exactly what this spawner exists to avoid.
                gy = flyerSpawnY(surfaceY, rand);
            } else {
                gy = world.getTopSolidOrLiquidBlock(gx, gz);
                if (gy <= 0 || gy >= world.getActualHeight() - 1) {
                    continue;
                }
            }
            if (!canPlaceHere(world, flying, gx, gy, gz)) {
                continue;
            }
            if (world.getClosestPlayer((double) gx + 0.5D, (double) gy, (double) gz + 0.5D, MIN_SPAWN_DISTANCE)
                != null) {
                continue;
            }
            if (spawnOne(world, entry, (double) gx + 0.5D, (double) gy, (double) gz + 0.5D)) {
                ++spawned;
            }
        }
        return spawned;
    }

    /** Instantiates, gates, and spawns one entity at {@code (x, y, z)}; never throws. */
    static boolean spawnOne(final World world, final BiomeGenBase.SpawnListEntry entry, final double x, final double y,
        final double z) {
        try {
            final EntityLiving entity = entry.entityClass.getConstructor(World.class)
                .newInstance(world);
            entity.setLocationAndAngles(x, y, z, world.rand.nextFloat() * 360.0F, 0.0F);
            final Result canSpawn = ForgeEventFactory.canEntitySpawn(entity, world, (float) x, (float) y, (float) z);
            if (canSpawn != Result.ALLOW && !(canSpawn == Result.DEFAULT && entity.getCanSpawnHere())) {
                return false;
            }
            world.spawnEntityInWorld(entity);
            if (!ForgeEventFactory.doSpecialSpawn(entity, world, (float) x, (float) y, (float) z)) {
                entity.onSpawnWithEgg(null);
            }
            return true;
        } catch (final Exception e) {
            // A spawn attempt must never take the server tick down with it; vanilla logs and moves on too.
            e.printStackTrace();
            return false;
        }
    }

    /** Counts loaded passive Tropics mobs in {@code world}, for the global cap. */
    static int countPassives(final World world) {
        int count = 0;
        for (final Entity entity : world.loadedEntityList) {
            if (isPassive(entity)) {
                ++count;
            }
        }
        return count;
    }

    static boolean isPassive(final Entity entity) {
        for (final Class<? extends EntityLiving> passiveClass : PASSIVE_CLASSES) {
            if (passiveClass.isInstance(entity)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a spawn pass is due at {@code worldTotalTime}. An interval of 0 or less disables the custom spawner.
     */
    static boolean shouldAttempt(final long worldTotalTime, final int intervalTicks) {
        return intervalTicks > 0 && worldTotalTime % intervalTicks == 0L;
    }

    /** Weighted pick from a spawn list, or {@code null} when there is nothing to pick. */
    static BiomeGenBase.SpawnListEntry pickEntry(final List<BiomeGenBase.SpawnListEntry> list, final Random rand) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        final int totalWeight = WeightedRandom.getTotalWeight(list);
        if (totalWeight <= 0) {
            return null;
        }
        return WeightedRandom.getRandomItem(rand, list, totalWeight);
    }

    /** Group size for one spawn, clamped to at least 1 and never above the entry's maximum. */
    static int groupSize(final BiomeGenBase.SpawnListEntry entry, final Random rand) {
        final int min = Math.max(1, entry.minGroupCount);
        final int max = Math.max(min, entry.maxGroupCount);
        return min + rand.nextInt(max - min + 1);
    }

    /** Altitude for a flyer spawn: above the surface air block, never on the ground. */
    static int flyerSpawnY(final int surfaceY, final Random rand) {
        return surfaceY + FLYER_MIN_ALTITUDE + rand.nextInt(3);
    }

    /**
     * Whether an entity may be placed at {@code (x, y, z)}. Ground mobs need a solid top below and two clear blocks;
     * flyers only need the two clear blocks - the block below must be air, which is the whole point of spawning
     * them in the air instead of on the ground.
     */
    static boolean canPlaceHere(final World world, final boolean flying, final int x, final int y, final int z) {
        if (y <= 0 || y + 1 >= world.getActualHeight()) {
            return false;
        }
        final Block atY = world.getBlock(x, y, z);
        final Block above = world.getBlock(x, y + 1, z);
        if (atY.isNormalCube() || atY.getMaterial()
            .isLiquid()
            || above.isNormalCube()
            || above.getMaterial()
                .isLiquid()) {
            return false;
        }
        if (flying) {
            return true;
        }
        return World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);
    }
}
