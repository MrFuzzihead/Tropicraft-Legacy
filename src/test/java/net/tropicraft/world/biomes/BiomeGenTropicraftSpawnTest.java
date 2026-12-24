package net.tropicraft.world.biomes;

import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.biome.BiomeGenBase;
import net.tropicraft.config.ConfigBiomes;
import net.tropicraft.entity.hostile.EntityAshenHunter;
import net.tropicraft.entity.hostile.EntityEIH;
import net.tropicraft.entity.hostile.EntityTreeFrogBlue;
import net.tropicraft.entity.hostile.EntityTreeFrogRed;
import net.tropicraft.entity.hostile.EntityTreeFrogYellow;
import net.tropicraft.entity.hostile.EntityTropiCreeper;
import net.tropicraft.entity.hostile.EntityTropiSkeleton;
import net.tropicraft.entity.hostile.SpiderAdult;
import net.tropicraft.entity.passive.EntityIguana;
import net.tropicraft.entity.passive.EntityTreeFrogGreen;
import net.tropicraft.entity.passive.Failgull;
import net.tropicraft.entity.passive.VMonkey;
import net.tropicraft.entity.underdasea.EntityTropicalFish;

import org.junit.Assert;
import org.junit.Test;

/**
 * Pins the spawn lists built by {@link BiomeGenTropicraft} (issue #63).
 * <p>
 * The original table put every land mob in the monster list. Vanilla attempts monster spawns every tick and its
 * cap only counts {@code IMob} entities, so frogs, iguanas, and failgulls spawned without any cap or throttle.
 * Passive and ambient mobs now belong in the creature list; only the genuinely hostile mobs stay in the monster
 * list. Weights and group sizes are also asserted exactly, since the toned-down numbers are the fix and a silent
 * edit back to the old values would reintroduce the report.
 */
public class BiomeGenTropicraftSpawnTest {

    private static BiomeGenBase.SpawnListEntry entryFor(
        final List<BiomeGenBase.SpawnListEntry> list, final Class<? extends EntityLiving> entityClass) {
        for (final BiomeGenBase.SpawnListEntry entry : list) {
            if (entry.entityClass == entityClass) {
                return entry;
            }
        }
        return null;
    }

    private static void assertEntry(
        final List<BiomeGenBase.SpawnListEntry> list,
        final Class<? extends EntityLiving> entityClass,
        final int weight,
        final int minGroup,
        final int maxGroup) {
        final BiomeGenBase.SpawnListEntry entry = entryFor(list, entityClass);
        Assert.assertNotNull("Expected " + entityClass.getSimpleName() + " in " + list, entry);
        Assert.assertEquals(entityClass.getSimpleName() + " weight", weight, entry.itemWeight);
        Assert.assertEquals(entityClass.getSimpleName() + " min group", minGroup, entry.minGroupCount);
        Assert.assertEquals(entityClass.getSimpleName() + " max group", maxGroup, entry.maxGroupCount);
    }

    private static void assertAbsent(
        final List<BiomeGenBase.SpawnListEntry> list, final Class<? extends EntityLiving> entityClass) {
        Assert.assertNull(
            entityClass.getSimpleName() + " must not be in " + list,
            entryFor(list, entityClass));
    }

    private static int totalWeight(final List<BiomeGenBase.SpawnListEntry> list) {
        int total = 0;
        for (final BiomeGenBase.SpawnListEntry entry : list) {
            total += entry.itemWeight;
        }
        return total;
    }

    @Test
    public void passiveMobsAreInTheCreatureListInANonRainforestBiome() {
        final BiomeGenBase biome = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        final List<BiomeGenBase.SpawnListEntry> creatures = biome.getSpawnableList(EnumCreatureType.creature);
        final List<BiomeGenBase.SpawnListEntry> monsters = biome.getSpawnableList(EnumCreatureType.monster);

        assertEntry(creatures, VMonkey.class, 10, 1, 2);
        assertEntry(creatures, EntityIguana.class, 10, 1, 1);
        assertEntry(creatures, Failgull.class, 10, 2, 4);

        assertAbsent(monsters, VMonkey.class);
        assertAbsent(monsters, EntityIguana.class);
        assertAbsent(monsters, Failgull.class);
        Assert.assertEquals(30, totalWeight(creatures));
    }

    @Test
    public void hostileMobsStayInTheMonsterListWithTonedDownRates() {
        final BiomeGenBase biome = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        final List<BiomeGenBase.SpawnListEntry> monsters = biome.getSpawnableList(EnumCreatureType.monster);

        assertEntry(monsters, EntityTropiCreeper.class, 2, 1, 2);
        assertEntry(monsters, EntityEIH.class, 10, 1, 1);
        assertEntry(monsters, EntityTropiSkeleton.class, 15, 1, 4);
        assertEntry(monsters, EntityAshenHunter.class, 2, 3, 12);
        assertEntry(monsters, SpiderAdult.class, 25, 1, 2);
        Assert.assertEquals(54, totalWeight(monsters));
    }

    @Test
    public void frogsAreCreaturesInRainforestBiomesOnly() {
        final BiomeGenBase rainforest = new BiomeGenTropicraft(ConfigBiomes.rainforestPlainsID);
        final List<BiomeGenBase.SpawnListEntry> creatures = rainforest.getSpawnableList(EnumCreatureType.creature);
        final List<BiomeGenBase.SpawnListEntry> monsters = rainforest.getSpawnableList(EnumCreatureType.monster);

        assertEntry(creatures, EntityTreeFrogBlue.class, 10, 1, 2);
        assertEntry(creatures, EntityTreeFrogGreen.class, 10, 1, 2);
        assertEntry(creatures, EntityTreeFrogRed.class, 10, 1, 2);
        assertEntry(creatures, EntityTreeFrogYellow.class, 10, 1, 2);
        assertAbsent(monsters, EntityTreeFrogBlue.class);
        assertAbsent(monsters, EntityTreeFrogGreen.class);
        assertAbsent(monsters, EntityTreeFrogRed.class);
        assertAbsent(monsters, EntityTreeFrogYellow.class);
        Assert.assertEquals(70, totalWeight(creatures));
        Assert.assertEquals(54, totalWeight(monsters));

        final BiomeGenBase tropics = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        assertAbsent(tropics.getSpawnableList(EnumCreatureType.creature), EntityTreeFrogBlue.class);
        assertAbsent(tropics.getSpawnableList(EnumCreatureType.creature), EntityTreeFrogGreen.class);
        assertAbsent(tropics.getSpawnableList(EnumCreatureType.creature), EntityTreeFrogRed.class);
        assertAbsent(tropics.getSpawnableList(EnumCreatureType.creature), EntityTreeFrogYellow.class);
    }

    @Test
    public void everyRainforestBiomeGetsFrogs() {
        for (final int biomeID : new int[] {
            ConfigBiomes.rainforestPlainsID, ConfigBiomes.rainforestHillsID, ConfigBiomes.rainforestMountainsID }) {
            final List<BiomeGenBase.SpawnListEntry> creatures =
                new BiomeGenTropicraft(biomeID).getSpawnableList(EnumCreatureType.creature);
            Assert.assertNotNull("Frogs expected in biome " + biomeID, entryFor(creatures, EntityTreeFrogGreen.class));
        }
        // islandMountains is a BiomeGenRainforest subclass but was never a frog biome.
        final List<BiomeGenBase.SpawnListEntry> islandCreatures =
            new BiomeGenTropicraft(ConfigBiomes.islandMountainsID).getSpawnableList(EnumCreatureType.creature);
        assertAbsent(islandCreatures, EntityTreeFrogGreen.class);
    }

    @Test
    public void waterAndCaveListsAreUntouched() {
        final BiomeGenBase biome = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        assertEntry(
            biome.getSpawnableList(EnumCreatureType.waterCreature), EntityTropicalFish.class, 10, 1, 12);
        Assert.assertTrue(biome.getSpawnableList(EnumCreatureType.ambient).isEmpty());
    }

    @Test
    public void everyEntryHasSaneWeightAndGroupRange() {
        for (final int biomeID : new int[] { ConfigBiomes.tropicsID, ConfigBiomes.rainforestPlainsID }) {
            final BiomeGenBase biome = new BiomeGenTropicraft(biomeID);
            for (final EnumCreatureType type : EnumCreatureType.values()) {
                final List<BiomeGenBase.SpawnListEntry> list = biome.getSpawnableList(type);
                if (list == null) {
                    continue;
                }
                for (final BiomeGenBase.SpawnListEntry entry : list) {
                    Assert.assertTrue(
                        entry.entityClass.getSimpleName() + " weight must be positive",
                        entry.itemWeight > 0);
                    Assert.assertTrue(
                        entry.entityClass.getSimpleName() + " min group must be positive",
                        entry.minGroupCount > 0);
                    Assert.assertTrue(
                        entry.entityClass.getSimpleName() + " min group must not exceed max group",
                        entry.minGroupCount <= entry.maxGroupCount);
                }
            }
        }
    }
}
