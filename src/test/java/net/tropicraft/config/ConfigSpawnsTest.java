package net.tropicraft.config;

import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.tropicraft.entity.passive.EntityIguana;
import net.tropicraft.entity.passive.Failgull;
import net.tropicraft.entity.underdasea.EntityTropicalFish;
import net.tropicraft.world.biomes.BiomeGenTropicraft;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Covers {@link ConfigSpawns}: changed values reach the biome spawn lists, a weight of 0 disables a mob, and
 * nonsensical group ranges are clamped instead of producing invalid {@code SpawnListEntry} values.
 * <p>
 * Every test that mutates a config field restores it in {@link #restoreConfig()}, which also re-runs the
 * hook so the shared static biome instances are left with the values the other tests expect.
 */
public class ConfigSpawnsTest {

    private int iguanaWeight;
    private int iguanaMinGroup;
    private int iguanaMaxGroup;
    private int failgullWeight;
    private int failgullMinGroup;
    private int failgullMaxGroup;
    private int tropicalFishWeight;
    private int tropicalFishMinGroup;
    private int tropicalFishMaxGroup;

    @Before
    public void rememberConfig() {
        this.iguanaWeight = ConfigSpawns.iguanaWeight;
        this.iguanaMinGroup = ConfigSpawns.iguanaMinGroup;
        this.iguanaMaxGroup = ConfigSpawns.iguanaMaxGroup;
        this.failgullWeight = ConfigSpawns.failgullWeight;
        this.failgullMinGroup = ConfigSpawns.failgullMinGroup;
        this.failgullMaxGroup = ConfigSpawns.failgullMaxGroup;
        this.tropicalFishWeight = ConfigSpawns.tropicalFishWeight;
        this.tropicalFishMinGroup = ConfigSpawns.tropicalFishMinGroup;
        this.tropicalFishMaxGroup = ConfigSpawns.tropicalFishMaxGroup;
    }

    @After
    public void restoreConfig() {
        ConfigSpawns.iguanaWeight = this.iguanaWeight;
        ConfigSpawns.iguanaMinGroup = this.iguanaMinGroup;
        ConfigSpawns.iguanaMaxGroup = this.iguanaMaxGroup;
        ConfigSpawns.failgullWeight = this.failgullWeight;
        ConfigSpawns.failgullMinGroup = this.failgullMinGroup;
        ConfigSpawns.failgullMaxGroup = this.failgullMaxGroup;
        ConfigSpawns.tropicalFishWeight = this.tropicalFishWeight;
        ConfigSpawns.tropicalFishMinGroup = this.tropicalFishMinGroup;
        ConfigSpawns.tropicalFishMaxGroup = this.tropicalFishMaxGroup;
        new ConfigSpawns().hookUpdatedValues();
    }

    private static BiomeGenBase.SpawnListEntry entryFor(final List<BiomeGenBase.SpawnListEntry> list,
        final Class<? extends EntityLiving> entityClass) {
        for (final BiomeGenBase.SpawnListEntry entry : list) {
            if (entry.entityClass == entityClass) {
                return entry;
            }
        }
        return null;
    }

    @Test
    public void defaultsMatchTheTonedDownRates() {
        Assert.assertEquals(10, ConfigSpawns.iguanaWeight);
        Assert.assertEquals(1, ConfigSpawns.iguanaMinGroup);
        Assert.assertEquals(1, ConfigSpawns.iguanaMaxGroup);
        Assert.assertEquals(10, ConfigSpawns.failgullWeight);
        Assert.assertEquals(2, ConfigSpawns.failgullMinGroup);
        Assert.assertEquals(4, ConfigSpawns.failgullMaxGroup);
        Assert.assertEquals(10, ConfigSpawns.tropicalFishWeight);
        Assert.assertEquals(1, ConfigSpawns.tropicalFishMinGroup);
        Assert.assertEquals(12, ConfigSpawns.tropicalFishMaxGroup);
    }

    @Test
    public void changedConfigReachesTheBiomeSpawnListsOnRefresh() {
        ConfigSpawns.iguanaWeight = 42;
        ConfigSpawns.iguanaMinGroup = 2;
        ConfigSpawns.iguanaMaxGroup = 5;
        ConfigSpawns.tropicalFishWeight = 7;

        final BiomeGenBase biome = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        final BiomeGenBase.SpawnListEntry iguana = entryFor(
            biome.getSpawnableList(EnumCreatureType.creature),
            EntityIguana.class);
        Assert.assertNotNull(iguana);
        Assert.assertEquals(42, iguana.itemWeight);
        Assert.assertEquals(2, iguana.minGroupCount);
        Assert.assertEquals(5, iguana.maxGroupCount);

        final BiomeGenBase.SpawnListEntry fish = entryFor(
            biome.getSpawnableList(EnumCreatureType.waterCreature),
            EntityTropicalFish.class);
        Assert.assertNotNull(fish);
        Assert.assertEquals(7, fish.itemWeight);
    }

    @Test
    public void aZeroWeightDisablesTheMob() {
        ConfigSpawns.failgullWeight = 0;

        final BiomeGenBase biome = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        Assert.assertNull(entryFor(biome.getSpawnableList(EnumCreatureType.creature), Failgull.class));
        // The other creature entries are unaffected.
        Assert.assertNotNull(entryFor(biome.getSpawnableList(EnumCreatureType.creature), EntityIguana.class));
    }

    @Test
    public void aNegativeWeightDisablesTheMob() {
        ConfigSpawns.failgullWeight = -3;

        final BiomeGenBase biome = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        Assert.assertNull(entryFor(biome.getSpawnableList(EnumCreatureType.creature), Failgull.class));
    }

    @Test
    public void groupRangesAreClampedToSaneValues() {
        ConfigSpawns.iguanaMinGroup = 0;
        ConfigSpawns.iguanaMaxGroup = -2;
        ConfigSpawns.failgullMinGroup = 5;
        ConfigSpawns.failgullMaxGroup = 2;

        final BiomeGenBase biome = new BiomeGenTropicraft(ConfigBiomes.tropicsID);
        final BiomeGenBase.SpawnListEntry iguana = entryFor(
            biome.getSpawnableList(EnumCreatureType.creature),
            EntityIguana.class);
        Assert.assertNotNull(iguana);
        Assert.assertEquals(1, iguana.minGroupCount);
        Assert.assertEquals(1, iguana.maxGroupCount);

        final BiomeGenBase.SpawnListEntry failgull = entryFor(
            biome.getSpawnableList(EnumCreatureType.creature),
            Failgull.class);
        Assert.assertNotNull(failgull);
        Assert.assertEquals(5, failgull.minGroupCount);
        Assert.assertEquals(5, failgull.maxGroupCount);
    }

    @Test
    public void hookUpdatedValuesRefreshesExistingBiomeInstances() {
        ConfigSpawns.iguanaWeight = 99;
        new ConfigSpawns().hookUpdatedValues();

        final BiomeGenBase.SpawnListEntry iguana = entryFor(
            BiomeGenTropicraft.tropics.getSpawnableList(EnumCreatureType.creature),
            EntityIguana.class);
        Assert.assertNotNull(iguana);
        Assert.assertEquals(99, iguana.itemWeight);
    }
}
