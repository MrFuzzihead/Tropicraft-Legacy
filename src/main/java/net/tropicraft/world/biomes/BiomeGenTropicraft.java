package net.tropicraft.world.biomes;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.feature.WorldGenTallGrass;
import net.tropicraft.config.ConfigBiomes;
import net.tropicraft.config.ConfigGenRates;
import net.tropicraft.config.ConfigSpawns;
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
import net.tropicraft.entity.underdasea.EntityEagleRay;
import net.tropicraft.entity.underdasea.EntityManOWar;
import net.tropicraft.entity.underdasea.EntityMarlin;
import net.tropicraft.entity.underdasea.EntitySeaTurtle;
import net.tropicraft.entity.underdasea.EntitySeaUrchin;
import net.tropicraft.entity.underdasea.EntitySeahorse;
import net.tropicraft.entity.underdasea.EntityStarfish;
import net.tropicraft.entity.underdasea.EntityTropicalFish;
import net.tropicraft.registry.TCBlockRegistry;
import net.tropicraft.world.worldgen.WorldGenBamboo;
import net.tropicraft.world.worldgen.WorldGenEIH;
import net.tropicraft.world.worldgen.WorldGenSunkenShip;
import net.tropicraft.world.worldgen.WorldGenTallFlower;
import net.tropicraft.world.worldgen.WorldGenTropicraftCurvedPalm;
import net.tropicraft.world.worldgen.WorldGenTropicraftFlowers;
import net.tropicraft.world.worldgen.WorldGenTropicraftLargePalmTrees;
import net.tropicraft.world.worldgen.WorldGenTropicraftNormalPalms;
import net.tropicraft.world.worldgen.WorldGenWaterfall;

public class BiomeGenTropicraft extends BiomeGenBase {

    public static final int[] DEFAULT_FLOWER_META;
    public static BiomeGenBase tropicsOcean;
    public static BiomeGenBase tropics;
    public static BiomeGenBase rainforestPlains;
    public static BiomeGenBase rainforestHills;
    public static BiomeGenBase rainforestMountains;
    public static BiomeGenBase islandMountains;
    public static BiomeGenBase tropicsRiver;
    public static BiomeGenBase tropicsBeach;
    public static BiomeGenBase tropicsLake;
    public Block sandBlock;
    public short sandMetadata;
    public static boolean DISABLEDECORATION;

    public BiomeGenTropicraft(final int biomeID) {
        super(biomeID);
        this.sandBlock = Blocks.sand;
        this.sandMetadata = 0;
        this.refreshSpawnLists();
    }

    /**
     * Rebuilds the creature, monster, and water spawn lists from {@link ConfigSpawns}. Called from the
     * constructor, and again whenever the spawn config changes (see {@link ConfigSpawns#hookUpdatedValues()}),
     * so edits take effect without a restart. SpawnerAnimals reads these lists live, per spawn attempt.
     */
    public void refreshSpawnLists() {
        this.spawnableCreatureList.clear();
        this.spawnableMonsterList.clear();
        this.spawnableCaveCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        // Passive and ambient mobs live in the creature list, not the monster list: vanilla attempts creature
        // spawns only every 400 ticks and caps them at 10 per 256 chunks, whereas monster spawns are attempted
        // every tick against a cap of 70 - and that cap only counts IMob entities, which frogs, iguanas, and
        // failgulls are not, so in the monster list they spawned without any cap at all (issue #63). The
        // genuinely hostile mobs (creeper, EIH, skeleton, ashen hunter, spider) stay in the monster list.
        final boolean rainforest = this.biomeID == ConfigBiomes.rainforestMountainsID
            || this.biomeID == ConfigBiomes.rainforestHillsID || this.biomeID == ConfigBiomes.rainforestPlainsID;
        if (rainforest) {
            addSpawnEntry(
                this.spawnableCreatureList,
                EntityTreeFrogBlue.class,
                ConfigSpawns.treeFrogBlueWeight,
                ConfigSpawns.treeFrogBlueMinGroup,
                ConfigSpawns.treeFrogBlueMaxGroup);
            addSpawnEntry(
                this.spawnableCreatureList,
                EntityTreeFrogGreen.class,
                ConfigSpawns.treeFrogGreenWeight,
                ConfigSpawns.treeFrogGreenMinGroup,
                ConfigSpawns.treeFrogGreenMaxGroup);
            addSpawnEntry(
                this.spawnableCreatureList,
                EntityTreeFrogRed.class,
                ConfigSpawns.treeFrogRedWeight,
                ConfigSpawns.treeFrogRedMinGroup,
                ConfigSpawns.treeFrogRedMaxGroup);
            addSpawnEntry(
                this.spawnableCreatureList,
                EntityTreeFrogYellow.class,
                ConfigSpawns.treeFrogYellowWeight,
                ConfigSpawns.treeFrogYellowMinGroup,
                ConfigSpawns.treeFrogYellowMaxGroup);
        }
        addSpawnEntry(
            this.spawnableCreatureList,
            VMonkey.class,
            ConfigSpawns.vMonkeyWeight,
            ConfigSpawns.vMonkeyMinGroup,
            ConfigSpawns.vMonkeyMaxGroup);
        addSpawnEntry(
            this.spawnableCreatureList,
            EntityIguana.class,
            ConfigSpawns.iguanaWeight,
            ConfigSpawns.iguanaMinGroup,
            ConfigSpawns.iguanaMaxGroup);
        addSpawnEntry(
            this.spawnableCreatureList,
            Failgull.class,
            ConfigSpawns.failgullWeight,
            ConfigSpawns.failgullMinGroup,
            ConfigSpawns.failgullMaxGroup);
        addSpawnEntry(
            this.spawnableMonsterList,
            EntityTropiCreeper.class,
            ConfigSpawns.tropiCreeperWeight,
            ConfigSpawns.tropiCreeperMinGroup,
            ConfigSpawns.tropiCreeperMaxGroup);
        addSpawnEntry(
            this.spawnableMonsterList, EntityEIH.class, ConfigSpawns.eihWeight, ConfigSpawns.eihMinGroup, ConfigSpawns.eihMaxGroup);
        addSpawnEntry(
            this.spawnableMonsterList,
            EntityTropiSkeleton.class,
            ConfigSpawns.tropiSkeletonWeight,
            ConfigSpawns.tropiSkeletonMinGroup,
            ConfigSpawns.tropiSkeletonMaxGroup);
        addSpawnEntry(
            this.spawnableMonsterList,
            EntityAshenHunter.class,
            ConfigSpawns.ashenHunterWeight,
            ConfigSpawns.ashenHunterMinGroup,
            ConfigSpawns.ashenHunterMaxGroup);
        addSpawnEntry(
            this.spawnableMonsterList,
            SpiderAdult.class,
            ConfigSpawns.spiderAdultWeight,
            ConfigSpawns.spiderAdultMinGroup,
            ConfigSpawns.spiderAdultMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntityTropicalFish.class,
            ConfigSpawns.tropicalFishWeight,
            ConfigSpawns.tropicalFishMinGroup,
            ConfigSpawns.tropicalFishMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntityEagleRay.class,
            ConfigSpawns.eagleRayWeight,
            ConfigSpawns.eagleRayMinGroup,
            ConfigSpawns.eagleRayMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntitySeaTurtle.class,
            ConfigSpawns.seaTurtleWeight,
            ConfigSpawns.seaTurtleMinGroup,
            ConfigSpawns.seaTurtleMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntitySeahorse.class,
            ConfigSpawns.seahorseWeight,
            ConfigSpawns.seahorseMinGroup,
            ConfigSpawns.seahorseMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntityMarlin.class,
            ConfigSpawns.marlinWeight,
            ConfigSpawns.marlinMinGroup,
            ConfigSpawns.marlinMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntityManOWar.class,
            ConfigSpawns.manOWarWeight,
            ConfigSpawns.manOWarMinGroup,
            ConfigSpawns.manOWarMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntityStarfish.class,
            ConfigSpawns.starfishWeight,
            ConfigSpawns.starfishMinGroup,
            ConfigSpawns.starfishMaxGroup);
        addSpawnEntry(
            this.spawnableWaterCreatureList,
            EntitySeaUrchin.class,
            ConfigSpawns.seaUrchinWeight,
            ConfigSpawns.seaUrchinMinGroup,
            ConfigSpawns.seaUrchinMaxGroup);
    }

    /**
     * Adds one entry to a spawn list, guarding against nonsense config values: a weight of 0 or less disables
     * the mob entirely (a zero-weight entry in the list would also break weighted selection if every weight
     * were 0), a minimum group below 1 is clamped to 1, and a maximum below the minimum is raised to the
     * minimum.
     */
    static void addSpawnEntry(
        final List<BiomeGenBase.SpawnListEntry> list,
        final Class<? extends EntityLiving> entityClass,
        final int weight,
        final int minGroup,
        final int maxGroup) {
        if (weight <= 0) {
            return;
        }
        final int min = Math.max(1, minGroup);
        final int max = Math.max(min, maxGroup);
        list.add(new BiomeGenBase.SpawnListEntry(entityClass, weight, min, max));
    }

    /** Rebuilds the spawn lists of every Tropics biome instance that has been created so far. */
    public static void refreshAllSpawnLists() {
        for (final BiomeGenBase biome : new BiomeGenBase[] {
            BiomeGenTropicraft.tropicsOcean,
            BiomeGenTropicraft.tropics,
            BiomeGenTropicraft.rainforestPlains,
            BiomeGenTropicraft.rainforestHills,
            BiomeGenTropicraft.rainforestMountains,
            BiomeGenTropicraft.islandMountains,
            BiomeGenTropicraft.tropicsRiver,
            BiomeGenTropicraft.tropicsBeach,
            BiomeGenTropicraft.tropicsLake }) {
            if (biome instanceof BiomeGenTropicraft) {
                ((BiomeGenTropicraft) biome).refreshSpawnLists();
            }
        }
    }

    public void decorate(final World world, final Random rand, final int x, final int z) {
        final BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        int i;
        int k;

        // No coral roll here: BiomeGenTropicsOcean does its own, and this check fired for the same ocean chunks on top
        // of that one, so every ocean chunk rolled for a reef twice.

        i = this.randCoord(rand, x, 16);
        k = this.randCoord(rand, z, 16);

        if (rand.nextInt(2) == 0) {
            new WorldGenBamboo(world, rand).generate(i, this.getTerrainHeightAt(world, i, k), k);
        }

        if (ConfigGenRates.eihChanceInTropics > 0 && rand.nextInt(ConfigGenRates.eihChanceInTropics) == 0) {
            new WorldGenEIH(world, rand).generate(i, this.getTerrainHeightAt(world, i, k), k);
        }

        if (rand.nextInt(3) == 0) {
            int terrainHeight = this.getTerrainHeightAt(world, i, k);
            if (terrainHeight > 0 && world.isAirBlock(i, terrainHeight, k)) {
                new WorldGenTallFlower(world, rand, TCBlockRegistry.tallFlowers, 0, 1).generate(i, terrainHeight, k);
            }
        }

        if (rand.nextInt(3) == 0) {
            int terrainHeight = this.getTerrainHeightAt(world, i, k);
            if (terrainHeight > 0 && world.isAirBlock(i, terrainHeight, k)) {
                new WorldGenTallFlower(world, rand, TCBlockRegistry.pineapple, 7, 8).generate(i, terrainHeight, k);
            }
        }

        int terrainHeight = this.getTerrainHeightAt(world, i, k);
        if (terrainHeight > 0 && world.isAirBlock(i, terrainHeight, k)) {
            new WorldGenTropicraftFlowers(world, rand, TCBlockRegistry.flowers, BiomeGenTropicraft.DEFAULT_FLOWER_META)
                .generate(i, terrainHeight, k);
        }
        if (rand.nextInt(300) == 0) {
            new WorldGenSunkenShip(world, rand).generate(i, this.getTerrainHeightAt(world, i, k), k);
        }

        if (rand.nextInt(3) == 0) {
            new WorldGenTropicraftCurvedPalm(world, rand).generate(i, this.getTerrainHeightAt(world, i, k), k);
        }

        if (rand.nextInt(3) == 0) {
            new WorldGenTropicraftLargePalmTrees(false)
                .generate(world, rand, i, this.getTerrainHeightAt(world, i, k), k);
        }

        if (rand.nextInt(3) == 0) {
            new WorldGenTropicraftNormalPalms(false).generate(world, rand, i, this.getTerrainHeightAt(world, i, k), k);
        }

        if (rand.nextInt(4) == 0) {
            new WorldGenTallGrass(Blocks.tallgrass, 1)
                .generate(world, rand, i, this.getTerrainHeightAt(world, i, k), k);
        }

        for (int a = 0; a < 25; ++a) {
            new WorldGenWaterfall(world, rand)
                .generate(this.randCoord(rand, x, 16), 63 + rand.nextInt(193), this.randCoord(rand, z, 16));
        }
    }

    public int getTerrainHeightAt(final World world, final int x, final int z) {
        int height = world.getHeightValue(x, z);
        for (int y = height + 1; y > 0; --y) {
            Block id = world.getBlock(x, y, z);
            if (id == Blocks.grass || id == Blocks.dirt || id == Blocks.sand) {
                return y + 1;
            }
            if (id.getMaterial()
                .isSolid()) {
                break;
            }
        }
        return height;
    }

    public final int randCoord(final Random rand, final int base, final int variance) {
        return base + rand.nextInt(variance);
    }

    static {
        DEFAULT_FLOWER_META = new int[] { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14 };
        BiomeGenTropicraft.tropicsOcean = new BiomeGenTropicraft(ConfigBiomes.tropicsOceanID)
            .setHeight(new BiomeGenBase.Height(-1.0f, 0.4f))
            .setTemperatureRainfall(1.5f, 1.25f)
            .setBiomeName("Tropical Ocean");
        BiomeGenTropicraft.tropics = new BiomeGenTropics(ConfigBiomes.tropicsID)
            .setHeight(new BiomeGenBase.Height(0.15f, 0.15f))
            .setTemperatureRainfall(2.0f, 1.5f)
            .setBiomeName("Tropics");
        BiomeGenTropicraft.rainforestPlains = new BiomeGenRainforest(ConfigBiomes.rainforestPlainsID)
            .setHeight(new BiomeGenBase.Height(0.25f, 0.1f))
            .setColor(1148975)
            .setTemperatureRainfall(1.5f, 2.0f)
            .setBiomeName("Rainforest Plains");
        BiomeGenTropicraft.rainforestHills = new BiomeGenRainforest(ConfigBiomes.rainforestHillsID)
            .setHeight(new BiomeGenBase.Height(0.45f, 0.425f))
            .setColor(1148975)
            .setTemperatureRainfall(1.5f, 2.0f)
            .setBiomeName("Rainforest Hills");
        BiomeGenTropicraft.rainforestMountains = new BiomeGenRainforest(ConfigBiomes.rainforestMountainsID)
            .setHeight(new BiomeGenBase.Height(1.0f, 1.2f))
            .setTemperatureRainfall(1.5f, 2.0f)
            .setBiomeName("Rainforest Mountains");
        BiomeGenTropicraft.islandMountains = new BiomeGenRainforest(ConfigBiomes.islandMountainsID)
            .setHeight(new BiomeGenBase.Height(0.1f, 2.5f))
            .setTemperatureRainfall(1.5f, 2.0f)
            .setBiomeName("Extreme Rainforest Mountains");
        BiomeGenTropicraft.tropicsRiver = new BiomeGenTropicsRiver(ConfigBiomes.tropicsRiverID)
            .setHeight(new BiomeGenBase.Height(-0.7f, 0.05f))
            .setTemperatureRainfall(1.5f, 1.25f)
            .setBiomeName("Tropical River");
        BiomeGenTropicraft.tropicsBeach = new BiomeGenTropicsBeach(ConfigBiomes.tropicsBeachID)
            .setHeight(new BiomeGenBase.Height(-0.1f, 0.1f))
            .setTemperatureRainfall(1.5f, 1.25f)
            .setBiomeName("Tropical Beach");
        BiomeGenTropicraft.tropicsLake = new BiomeGenTropicsOcean(ConfigBiomes.tropicsLakeID)
            .setHeight(new BiomeGenBase.Height(-0.6f, 0.1f))
            .setTemperatureRainfall(1.5f, 1.5f)
            .setBiomeName("Tropical Lake");
        BiomeGenTropicraft.DISABLEDECORATION = false;
    }
}
