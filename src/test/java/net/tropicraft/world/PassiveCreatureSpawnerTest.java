package net.tropicraft.world;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockGrass;
import net.minecraft.block.BlockStone;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.tropicraft.config.ConfigBiomes;
import net.tropicraft.config.ConfigSpawns;
import net.tropicraft.entity.passive.EntityIguana;
import net.tropicraft.entity.passive.EntityTreeFrogGreen;
import net.tropicraft.entity.passive.Failgull;
import net.tropicraft.world.biomes.BiomeGenTropicraft;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * Covers {@link PassiveCreatureSpawner} (issue #63 follow-up): the placement math that vanilla's random-Y creature
 * pass cannot do, and end-to-end {@code trySpawnAt} attempts against a mocked world. The mobs whose constructors
 * need Forge registries (the v-monkey) are covered by the in-game harness instead.
 */
public class PassiveCreatureSpawnerTest {

    private static final int SURFACE_Y = 65;

    private int[] savedWeights;
    private int savedMaxPassives;
    private int savedInterval;

    @Before
    public void rememberConfig() {
        this.savedWeights = new int[] { ConfigSpawns.treeFrogBlueWeight, ConfigSpawns.treeFrogGreenWeight,
            ConfigSpawns.treeFrogRedWeight, ConfigSpawns.treeFrogYellowWeight, ConfigSpawns.vMonkeyWeight,
            ConfigSpawns.iguanaWeight, ConfigSpawns.failgullWeight };
        this.savedMaxPassives = ConfigSpawns.creatureSpawnMaxPassives;
        this.savedInterval = ConfigSpawns.creatureSpawnIntervalTicks;
    }

    @After
    public void restoreConfig() {
        ConfigSpawns.treeFrogBlueWeight = this.savedWeights[0];
        ConfigSpawns.treeFrogGreenWeight = this.savedWeights[1];
        ConfigSpawns.treeFrogRedWeight = this.savedWeights[2];
        ConfigSpawns.treeFrogYellowWeight = this.savedWeights[3];
        ConfigSpawns.vMonkeyWeight = this.savedWeights[4];
        ConfigSpawns.iguanaWeight = this.savedWeights[5];
        ConfigSpawns.failgullWeight = this.savedWeights[6];
        ConfigSpawns.creatureSpawnMaxPassives = this.savedMaxPassives;
        ConfigSpawns.creatureSpawnIntervalTicks = this.savedInterval;
        new ConfigSpawns().hookUpdatedValues();
    }

    /** Leaves only the given creature weights non-zero, so a spawn attempt has exactly one possible outcome. */
    private static void onlyCreature(final int... enabled) {
        ConfigSpawns.treeFrogBlueWeight = 0;
        ConfigSpawns.treeFrogGreenWeight = 0;
        ConfigSpawns.treeFrogRedWeight = 0;
        ConfigSpawns.treeFrogYellowWeight = 0;
        ConfigSpawns.vMonkeyWeight = 0;
        ConfigSpawns.iguanaWeight = 0;
        ConfigSpawns.failgullWeight = 0;
        if (enabled.length > 0) {
            switch (enabled[0]) {
                case 1:
                    ConfigSpawns.treeFrogBlueWeight = 10;
                    break;
                case 2:
                    ConfigSpawns.treeFrogGreenWeight = 10;
                    break;
                case 3:
                    ConfigSpawns.treeFrogRedWeight = 10;
                    break;
                case 4:
                    ConfigSpawns.treeFrogYellowWeight = 10;
                    break;
                case 5:
                    ConfigSpawns.vMonkeyWeight = 10;
                    break;
                case 6:
                    ConfigSpawns.iguanaWeight = 10;
                    break;
                case 7:
                    ConfigSpawns.failgullWeight = 10;
                    break;
                default:
                    break;
            }
        }
    }

    private static Random randomReturning(final int value) {
        return new Random() {

            @Override
            public int nextInt(final int bound) {
                return value;
            }
        };
    }

    // --------------------------------------------------------------------------------------------- pure helpers

    @Test
    public void intervalGatingDisablesAndFiresOnTheRightTicks() {
        Assert.assertFalse("interval 0 disables the spawner", PassiveCreatureSpawner.shouldAttempt(100L, 0));
        Assert.assertFalse("negative interval disables the spawner", PassiveCreatureSpawner.shouldAttempt(100L, -5));
        Assert.assertTrue(PassiveCreatureSpawner.shouldAttempt(0L, 100));
        Assert.assertTrue(PassiveCreatureSpawner.shouldAttempt(100L, 100));
        Assert.assertTrue(PassiveCreatureSpawner.shouldAttempt(200L, 100));
        Assert.assertFalse(PassiveCreatureSpawner.shouldAttempt(1L, 100));
        Assert.assertFalse(PassiveCreatureSpawner.shouldAttempt(99L, 100));
        Assert.assertTrue("interval 1 fires every tick", PassiveCreatureSpawner.shouldAttempt(7L, 1));
    }

    @Test
    public void pickEntryRespectsWeightsAndHandlesEmptyLists() {
        Assert.assertNull(PassiveCreatureSpawner.pickEntry(null, new Random(1L)));
        Assert
            .assertNull(PassiveCreatureSpawner.pickEntry(new ArrayList<BiomeGenBase.SpawnListEntry>(), new Random(1L)));

        final List<BiomeGenBase.SpawnListEntry> list = new ArrayList<BiomeGenBase.SpawnListEntry>();
        list.add(new BiomeGenBase.SpawnListEntry(EntityIguana.class, 10, 1, 1));
        list.add(new BiomeGenBase.SpawnListEntry(Failgull.class, 10, 2, 4));
        // WeightedRandom walks the list subtracting weights: roll 0 and 9 land on the first entry,
        // roll 10 (the exact boundary) and 19 land on the second.
        Assert.assertSame(list.get(0), PassiveCreatureSpawner.pickEntry(list, randomReturning(0)));
        Assert.assertSame(list.get(0), PassiveCreatureSpawner.pickEntry(list, randomReturning(9)));
        Assert.assertSame(list.get(1), PassiveCreatureSpawner.pickEntry(list, randomReturning(10)));
        Assert.assertSame(list.get(1), PassiveCreatureSpawner.pickEntry(list, randomReturning(19)));

        final List<BiomeGenBase.SpawnListEntry> zeroWeight = new ArrayList<BiomeGenBase.SpawnListEntry>();
        zeroWeight.add(new BiomeGenBase.SpawnListEntry(EntityIguana.class, 0, 1, 1));
        Assert.assertNull(PassiveCreatureSpawner.pickEntry(zeroWeight, new Random(1L)));
    }

    @Test
    public void groupSizeStaysInsideTheEntryRange() {
        final BiomeGenBase.SpawnListEntry entry = new BiomeGenBase.SpawnListEntry(EntityIguana.class, 10, 2, 4);
        Assert.assertEquals(2, PassiveCreatureSpawner.groupSize(entry, randomReturning(0)));
        Assert.assertEquals(4, PassiveCreatureSpawner.groupSize(entry, randomReturning(2)));
        // Nonsensical ranges are clamped the same way BiomeGenTropicraft clamps them.
        Assert.assertEquals(
            1,
            PassiveCreatureSpawner
                .groupSize(new BiomeGenBase.SpawnListEntry(EntityIguana.class, 10, 0, -3), randomReturning(0)));
        Assert.assertEquals(
            5,
            PassiveCreatureSpawner
                .groupSize(new BiomeGenBase.SpawnListEntry(EntityIguana.class, 10, 5, 2), randomReturning(0)));
    }

    @Test
    public void flyersSpawnInTheAirNeverOnTheGround() {
        final Random rand = new Random(42L);
        for (int i = 0; i < 1000; ++i) {
            final int y = PassiveCreatureSpawner.flyerSpawnY(SURFACE_Y, rand);
            Assert.assertTrue("flyer Y must be at least 3 above the surface air block", y >= SURFACE_Y + 3);
            Assert.assertTrue("flyer Y must be at most 5 above the surface air block", y <= SURFACE_Y + 5);
        }
    }

    private static Block airBlock() {
        final Block block = Mockito.mock(Block.class);
        Mockito.when(block.isNormalCube())
            .thenReturn(false);
        Mockito.when(block.getMaterial())
            .thenReturn(Material.air);
        return block;
    }

    private static Block solidBelow(final boolean solidTop) {
        final Block block = Mockito.mock(BlockStone.class);
        Mockito.when(block.isNormalCube())
            .thenReturn(true);
        Mockito.when(block.getMaterial())
            .thenReturn(Material.rock);
        Mockito
            .when(block.isSideSolid(Mockito.any(), Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt(), Mockito.any()))
            .thenReturn(solidTop);
        return block;
    }

    @Test
    public void placementRequiresClearSpaceAndGroundNeedsASolidTop() {
        final World world = Mockito.mock(World.class);
        Mockito.when(world.getActualHeight())
            .thenReturn(256);
        // Stub blocks are built before the when(...) calls: stubbing inside an argument is unfinished stubbing.
        final Block airAtY = airBlock();
        final Block airAbove = airBlock();
        final Block solid = solidBelow(true);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.eq(SURFACE_Y), Mockito.anyInt()))
            .thenReturn(airAtY);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.eq(SURFACE_Y + 1), Mockito.anyInt()))
            .thenReturn(airAbove);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.eq(SURFACE_Y - 1), Mockito.anyInt()))
            .thenReturn(solid);

        Assert.assertTrue(
            "ground placement on a solid top",
            PassiveCreatureSpawner.canPlaceHere(world, false, 8, SURFACE_Y, 8));
        Assert.assertTrue(
            "flyer placement needs only clear space, air below is expected",
            PassiveCreatureSpawner.canPlaceHere(world, true, 8, SURFACE_Y, 8));

        // Air below: flyers still fine, ground mobs are not.
        final Block notSolid = solidBelow(false);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.eq(SURFACE_Y - 1), Mockito.anyInt()))
            .thenReturn(notSolid);
        Assert.assertFalse(
            "ground placement needs a solid top below",
            PassiveCreatureSpawner.canPlaceHere(world, false, 8, SURFACE_Y, 8));
        Assert.assertTrue(
            "flyer placement ignores what is below",
            PassiveCreatureSpawner.canPlaceHere(world, true, 8, SURFACE_Y, 8));

        // A solid block at the spawn height itself blocks both.
        final Block solidAtY = solidBelow(true);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.eq(SURFACE_Y), Mockito.anyInt()))
            .thenReturn(solidAtY);
        Assert.assertFalse(PassiveCreatureSpawner.canPlaceHere(world, false, 8, SURFACE_Y, 8));
        Assert.assertFalse(PassiveCreatureSpawner.canPlaceHere(world, true, 8, SURFACE_Y, 8));

        // Liquid at the spawn height blocks both.
        final Block liquid = Mockito.mock(Block.class);
        Mockito.when(liquid.isNormalCube())
            .thenReturn(false);
        Mockito.when(liquid.getMaterial())
            .thenReturn(Material.water);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.eq(SURFACE_Y), Mockito.anyInt()))
            .thenReturn(liquid);
        Assert.assertFalse(PassiveCreatureSpawner.canPlaceHere(world, true, 8, SURFACE_Y, 8));

        Assert
            .assertFalse("Y at the world floor is rejected", PassiveCreatureSpawner.canPlaceHere(world, true, 8, 0, 8));
        Assert
            .assertFalse("Y with no headroom is rejected", PassiveCreatureSpawner.canPlaceHere(world, true, 8, 255, 8));
    }

    @Test
    public void capCountingRecognisesOnlyPassiveClasses() {
        final World world = Mockito.mock(World.class);
        final List<Entity> loaded = new ArrayList<Entity>();
        loaded.add(Mockito.mock(EntityIguana.class));
        loaded.add(Mockito.mock(Failgull.class));
        loaded.add(Mockito.mock(Entity.class));
        world.loadedEntityList = loaded;
        Assert.assertEquals(2, PassiveCreatureSpawner.countPassives(world));
        Assert.assertTrue(PassiveCreatureSpawner.isPassive(loaded.get(0)));
        Assert.assertFalse(PassiveCreatureSpawner.isPassive(loaded.get(2)));
    }

    // --------------------------------------------------------------------------------------------- trySpawnAt

    private static World mockWorld() throws Exception {
        final World world = Mockito.mock(World.class);
        world.difficultySetting = EnumDifficulty.NORMAL;
        world.rand = new Random(42L);
        world.loadedEntityList = new ArrayList<Entity>();
        final WorldProvider provider = Mockito.mock(WorldProvider.class);
        provider.dimensionId = -127;
        final Field providerField = World.class.getField("provider");
        providerField.setAccessible(true);
        providerField.set(world, provider);
        return world;
    }

    private static void stubClearWorld(final World world, final Block below) {
        Mockito.when(world.getActualHeight())
            .thenReturn(256);
        Mockito.when(world.getTopSolidOrLiquidBlock(Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(SURFACE_Y);
        final Block defaultAir = airBlock();
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(defaultAir);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.eq(SURFACE_Y - 1), Mockito.anyInt()))
            .thenReturn(below);
        Mockito.when(world.getFullBlockLightValue(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(15);
        Mockito.when(world.checkNoEntityCollision(Mockito.any()))
            .thenReturn(true);
        Mockito.when(world.getCollidingBoundingBoxes(Mockito.any(), Mockito.any()))
            .thenReturn(new ArrayList<AxisAlignedBB>());
        Mockito.when(world.isAnyLiquid(Mockito.any()))
            .thenReturn(false);
        Mockito.when(
            world.getClosestPlayer(Mockito.anyDouble(), Mockito.anyDouble(), Mockito.anyDouble(), Mockito.anyDouble()))
            .thenReturn(null);
    }

    private static List<EntityLiving> captureSpawns(final World world) {
        final List<EntityLiving> spawned = new ArrayList<EntityLiving>();
        Mockito.doAnswer(invocation -> {
            spawned.add((EntityLiving) invocation.getArguments()[0]);
            return true;
        })
            .when(world)
            .spawnEntityInWorld(Mockito.any(Entity.class));
        return spawned;
    }

    /** {@code Blocks.grass} is empty headless; install a real block so the identity check is exercised. */
    private static BlockGrass installGrassBlock() throws Exception {
        final BlockGrass grass = Mockito.mock(BlockGrass.class);
        Mockito
            .when(grass.isSideSolid(Mockito.any(), Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt(), Mockito.any()))
            .thenReturn(true);
        final Field field = Blocks.class.getField("grass");
        field.setAccessible(true);
        final Field modifiers = Field.class.getDeclaredField("modifiers");
        modifiers.setAccessible(true);
        modifiers.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        field.set(null, grass);
        return grass;
    }

    @Test
    public void iguanaSpawnsOnGrassAtTheSurface() throws Exception {
        final BlockGrass grass = installGrassBlock();
        onlyCreature(6); // iguanas only, group 1..1
        ConfigSpawns.creatureSpawnMaxPassives = 24;
        final World world = mockWorld();
        stubClearWorld(world, grass);
        Mockito.when(world.getBiomeGenForCoords(Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(new BiomeGenTropicraft(ConfigBiomes.tropicsID));
        final List<EntityLiving> spawned = captureSpawns(world);

        final int spawnedCount = new PassiveCreatureSpawner().trySpawnAt(world, new Random(42L), 8, 8);

        Assert.assertEquals(1, spawnedCount);
        Assert.assertEquals(1, spawned.size());
        Assert.assertTrue("spawned entity is an iguana", spawned.get(0) instanceof EntityIguana);
        Assert.assertEquals(
            "iguana spawns at the surface, not at a random Y",
            SURFACE_Y,
            (int) spawned.get(0).posY,
            0.001D);
    }

    @Test
    public void failgullSpawnsInTheAirAboveTheSurface() throws Exception {
        onlyCreature(7); // failgulls only, group 2..4
        ConfigSpawns.creatureSpawnMaxPassives = 24;
        final World world = mockWorld();
        stubClearWorld(world, solidBelow(true));
        Mockito.when(world.getBiomeGenForCoords(Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(new BiomeGenTropicraft(ConfigBiomes.tropicsID));
        final List<EntityLiving> spawned = captureSpawns(world);

        final int spawnedCount = new PassiveCreatureSpawner().trySpawnAt(world, new Random(42L), 8, 8);

        Assert.assertTrue("failgull group spawned: " + spawnedCount, spawnedCount >= 2);
        for (final EntityLiving gull : spawned) {
            Assert.assertTrue(gull instanceof Failgull);
            Assert.assertTrue(
                "failgull spawns in the air, 3-5 blocks above the surface air block",
                gull.posY >= SURFACE_Y + 3 && gull.posY <= SURFACE_Y + 5);
        }
    }

    @Test
    public void treeFrogSpawnsOnGrassInARainforestBiome() throws Exception {
        installGrassBlock();
        onlyCreature(2); // green tree frogs only, group 1..2
        ConfigSpawns.creatureSpawnMaxPassives = 24;
        final BlockGrass grass = installGrassBlock();
        final World world = mockWorld();
        stubClearWorld(world, grass);
        Mockito.when(world.getBiomeGenForCoords(Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(new BiomeGenTropicraft(ConfigBiomes.rainforestPlainsID));
        final List<EntityLiving> spawned = captureSpawns(world);

        final int spawnedCount = new PassiveCreatureSpawner().trySpawnAt(world, new Random(42L), 8, 8);

        Assert.assertTrue("frog group spawned: " + spawnedCount, spawnedCount >= 1);
        for (final EntityLiving frog : spawned) {
            Assert.assertTrue(frog instanceof EntityTreeFrogGreen);
            Assert.assertEquals(SURFACE_Y, (int) frog.posY, 0.001D);
        }
    }

    @Test
    public void noSpawnWhenTheBiomeIsNotTropicraftOrTheListIsEmpty() throws Exception {
        ConfigSpawns.creatureSpawnMaxPassives = 24;
        final World world = mockWorld();
        stubClearWorld(world, solidBelow(true));
        Mockito.when(world.getBiomeGenForCoords(Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(Mockito.mock(BiomeGenBase.class));
        Assert.assertEquals(0, new PassiveCreatureSpawner().trySpawnAt(world, new Random(1L), 8, 8));

        onlyCreature(); // every weight 0: the biome still builds, but with an empty creature list
        Mockito.when(world.getBiomeGenForCoords(Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(new BiomeGenTropicraft(ConfigBiomes.tropicsID));
        Assert.assertEquals(0, new PassiveCreatureSpawner().trySpawnAt(world, new Random(1L), 8, 8));
    }

    @Test
    public void capStopsSpawning() throws Exception {
        onlyCreature(6);
        ConfigSpawns.creatureSpawnMaxPassives = 1;
        final World world = mockWorld();
        stubClearWorld(world, installGrassBlock());
        Mockito.when(world.getBiomeGenForCoords(Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(new BiomeGenTropicraft(ConfigBiomes.tropicsID));
        final List<Entity> loaded = new ArrayList<Entity>();
        loaded.add(Mockito.mock(EntityIguana.class));
        world.loadedEntityList = loaded;

        Assert.assertEquals(0, new PassiveCreatureSpawner().trySpawnAt(world, new Random(1L), 8, 8));
    }
}
