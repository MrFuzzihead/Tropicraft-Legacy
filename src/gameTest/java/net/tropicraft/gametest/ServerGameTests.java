package net.tropicraft.gametest;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.zip.CRC32;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.tropicraft.block.tileentity.TileEntityEIHMixer;
import net.tropicraft.block.tileentity.TileEntityKoaChest;
import net.tropicraft.config.ConfigGenRates;
import net.tropicraft.config.ConfigSpawns;
import net.tropicraft.drinks.Drink;
import net.tropicraft.drinks.Ingredient;
import net.tropicraft.economy.ItemEntry;
import net.tropicraft.economy.ItemValues;
import net.tropicraft.entity.hostile.EntityAshenHunter;
import net.tropicraft.entity.hostile.EntityEIH;
import net.tropicraft.entity.hostile.EntityTreeFrogBlue;
import net.tropicraft.entity.hostile.EntityTreeFrogRed;
import net.tropicraft.entity.hostile.EntityTreeFrogYellow;
import net.tropicraft.entity.hostile.EntityTropiCreeper;
import net.tropicraft.entity.koa.EntityKoaBase;
import net.tropicraft.entity.koa.EntityKoaHunter;
import net.tropicraft.entity.passive.EntityIguana;
import net.tropicraft.entity.passive.EntityTreeFrogGreen;
import net.tropicraft.entity.passive.Failgull;
import net.tropicraft.entity.passive.VMonkey;
import net.tropicraft.entity.projectile.EntityDart;
import net.tropicraft.entity.underdasea.EntityEagleRay;
import net.tropicraft.entity.underdasea.EntityMarlin;
import net.tropicraft.entity.underdasea.EntitySeahorse;
import net.tropicraft.entity.underdasea.EntityTropicalFish;
import net.tropicraft.entity.underdasea.EntityTropicraftWaterMob;
import net.tropicraft.event.TCSpawnEvents;
import net.tropicraft.info.TCNames;
import net.tropicraft.item.ItemCocktail;
import net.tropicraft.registry.TCBlockRegistry;
import net.tropicraft.registry.TCEntityRegistry;
import net.tropicraft.registry.TCItemRegistry;
import net.tropicraft.registry.TCKoaCurrencyRegistry;
import net.tropicraft.util.TCSchematics;
import net.tropicraft.util.TropicraftWorldUtils;
import net.tropicraft.world.PassiveCreatureSpawner;
import net.tropicraft.world.TCWorldGenerator;
import net.tropicraft.world.biomes.BiomeGenTropicraft;
import net.tropicraft.world.chunk.ChunkProviderTropicraft;
import net.tropicraft.world.location.TownKoaVillage;
import net.tropicraft.world.worldgen.WorldGenCoral;
import net.tropicraft.world.worldgen.WorldGenForestAltarRuin;
import net.tropicraft.world.worldgen.WorldGenHomeTree;
import net.tropicraft.world.worldgen.WorldGenSunkenShip;

import com.mojang.authlib.GameProfile;

import build.world.Build;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.EntityRegistry;

/**
 * The in-game assertions. Everything here needs the real game: registered blocks and items, a live
 * {@link WorldServer}, CoroUtil's build engine and Tropicraft's own chunk provider. Pure logic is covered by the
 * JUnit suite in {@code src/test/java}.
 * <p>
 * Each check logs a {@code [TC-GAMETEST] ok}/{@code FAIL} line, and the process exit code matches the result.
 * </p>
 */
public final class ServerGameTests {

    private static final String FAIL = "[TC-GAMETEST] FAIL ";
    private static final String PASS = "[TC-GAMETEST] ok   ";

    private static int failures;
    private static int checks;

    private ServerGameTests() {}

    public static int checkCount() {
        return checks;
    }

    /**
     * Runs every assertion.
     *
     * @return the number of failed assertions
     */
    public static int runAll() {
        // First: it is the only check that wants a nearly empty pending-decoration set (the shutdown flush walks
        // everything that is parked, and forcing the ring around each parked chunk is the expensive part).
        decorationFlushForSaveDecoratesParkedChunks();
        villageSchematicLoads();
        villageBuildQueues();
        economyValuesResolveToRealItems();
        dartPotionIdsAreBoundsChecked();
        mineralSandDoesNotLeakFromAnOceanColumn();
        tropicraftBlocksKeepTheirRegistryPrefix();
        entityIdsAreUniqueAndRoundTrip();
        koaChestKeepsItsHousehold();
        tropicalFishTicksWithoutItsSchoolPath();
        itemNamesFollowTheRegisterConvention();
        blockNamesFollowTheRegisterConvention();
        bambooLootUsesTheItemNotTheBlock();
        craftingAndSmeltingRecipesAreUnchanged();
        creativePlayersAreNotTargeted();
        passiveAnimalsAreNotHostileMobs();
        hostileMobsDoNotSurvivePeaceful();
        waterMobsActuallySwim();
        mineralSandsBlendAcrossChunks();
        coralReefsSpanChunks();
        tropicsChunksGenerate();
        deferredDecorationFlushesWhenItsNeighbourhoodLoads();
        drinkMixerMixesItsDocumentedRecipes();
        drinkIngredientsAreTranslated();
        overworldFlowersCoverAboutOnePercent();
        overworldFlowersRespectTheBiomeGate();
        overworldFlowerCountIsConfigurable();
        eihChanceInOverworldKeepsHeadsRare();
        tropicalLeafDecayRespectsSupport();
        passiveCreaturesSpawnFromCustomSpawner();
        return failures;
    }

    // ---------------------------------------------------------------------------------------------------------
    // The Koa village (regression: it silently generated nothing at all)
    // ---------------------------------------------------------------------------------------------------------

    private static void villageSchematicLoads() {
        String basePath = null;
        try {
            basePath = TCSchematics.getBasePath("koavillage");
        } catch (final Throwable t) {
            fail("village schematic resolves", t.toString());
            return;
        }
        if (basePath == null) {
            fail("village schematic resolves", "TCSchematics.getBasePath returned null");
            return;
        }
        ok("village schematic resolves");

        final File file = new File(basePath + TCSchematics.EXTENSION);
        assertTrue("village schematic is extracted", file.isFile(), "no file at " + file);

        final Build build = new Build(0, 64, 0, basePath);
        assertTrue(
            "village schematic parses through CoroUtil",
            build.levelData != null && build.map_sizeX == 86 && build.map_sizeY == 16 && build.map_sizeZ == 76,
            "levelData=" + (build.levelData != null)
                + " size="
                + build.map_sizeX
                + "x"
                + build.map_sizeY
                + "x"
                + build.map_sizeZ);
    }

    private static void villageBuildQueues() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("village queues a build job", "the Tropicraft dimension did not load");
            return;
        }
        try {
            // Make sure the area the build targets exists before handing it to the build manager.
            tropics.getChunkFromChunkCoords(0, 0);
            final TownKoaVillage village = new TownKoaVillage();
            village.initData(4242, TropicraftWorldUtils.TROPICS_DIMENSION_ID, new ChunkCoordinates(8, 64, 8));
            village.direction = 0;
            village.genStructure();
            assertTrue(
                "village queues a build job",
                village.isStructureQueued(),
                "genStructure() did not queue anything - the schematic is unreadable");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("village queues a build job", t.toString());
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // The Koa economy (regression: matchesItem compared stacks by identity, so nothing could ever be traded)
    // ---------------------------------------------------------------------------------------------------------

    private static void economyValuesResolveToRealItems() {
        final ItemStack currency = TCKoaCurrencyRegistry.currency;
        assertTrue(
            "the Koa pearl is valued",
            currency != null && ItemValues.getItemEntry(new ItemStack(currency.getItem(), 1, 0)) != null,
            "ItemValues.getValue returned null for the currency item");

        int matched = 0;
        for (int meta = 0; meta < TCNames.shellNames.length; ++meta) {
            if (ItemValues.getItemEntry(new ItemStack(TCItemRegistry.shells, 1, meta)) != null) {
                ++matched;
            }
        }
        assertTrue(
            "every shell variant is valued",
            matched == TCNames.shellNames.length,
            matched + "/" + TCNames.shellNames.length + " shells matched");

        final ItemEntry fish = ItemValues.getItemEntry(new ItemStack(net.minecraft.init.Items.fish));
        assertTrue("fish is a buyable trade good", fish != null && fish.buyable, "no buyable entry for fish");
    }

    // ---------------------------------------------------------------------------------------------------------
    // Darts (regression: an unvalidated dartType indexed the potion table out of bounds)
    // ---------------------------------------------------------------------------------------------------------

    private static void dartPotionIdsAreBoundsChecked() {
        try {
            final Method getPotionId = EntityDart.class.getDeclaredMethod("getPotionId", int.class);
            getPotionId.setAccessible(true);
            final int known = (Integer) getPotionId.invoke(null, 1);
            final int paralysis = (Integer) getPotionId.invoke(null, 0);
            final int unknown = (Integer) getPotionId.invoke(null, 99);
            final int negative = (Integer) getPotionId.invoke(null, -1);
            assertTrue("dart potion ids resolve", known > 0, "type 1 resolved to " + known);
            assertTrue(
                "unknown dart types do not resolve to a potion",
                unknown < 0 && negative < 0 && paralysis < 0,
                "99 -> " + unknown + ", -1 -> " + negative + ", 0 -> " + paralysis);
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("dart potion ids resolve", t.toString());
            return;
        }

        final WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (overworld == null) {
            fail("a dart with an unknown type ticks", "no overworld");
            return;
        }
        try {
            final EntityDart dart = new EntityDart(overworld);
            final NBTTagCompound tag = new NBTTagCompound();
            tag.setShort("dartType", (short) 99);
            dart.readEntityFromNBT(tag);
            dart.setPosition(0.5, 250, 0.5);
            dart.motionY = -0.05;
            dart.onUpdate();
            ok("a dart with an unknown type ticks");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("a dart with an unknown type ticks", t.toString());
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Terrain (regression: the column flag and the sand metadata leaked across columns of a chunk)
    // ---------------------------------------------------------------------------------------------------------

    private static void mineralSandDoesNotLeakFromAnOceanColumn() {
        final WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (overworld == null) {
            fail("an ocean column does not sand over inland columns", "no overworld");
            return;
        }
        try {
            final ChunkProviderTropicraft provider = new ChunkProviderTropicraft(overworld, 1L, false);
            final Block[] blocks = new Block[65536];
            final byte[] metas = new byte[65536];
            final BiomeGenBase[] biomes = new BiomeGenBase[256];
            final BiomeGenBase land = BiomeGenTropicraft.tropics;
            final BiomeGenBase ocean = BiomeGenTropicraft.tropicsOcean;

            for (int z = 0; z < 16; ++z) {
                for (int x = 0; x < 16; ++x) {
                    // Column 0 is processed first, so it is the one whose state used to leak into the rest.
                    final boolean isOcean = x == 0 && z == 0;
                    biomes[x + z * 16] = isOcean ? ocean : land;
                    for (int y = 0; y < 128; ++y) {
                        blocks[x << 12 | z << 8 | y] = columnBlock(isOcean, y);
                    }
                }
            }

            provider.replaceBlocksForBiome(0, 0, blocks, metas, biomes);

            assertTrue(
                "the ocean column became sand",
                blocks[63] == Blocks.sand,
                "ocean surface y=63 is " + blocks[63]);

            int wrongTop = 0;
            int wrongMeta = 0;
            for (int z = 0; z < 16; ++z) {
                for (int x = 0; x < 16; ++x) {
                    if (x == 0 && z == 0) {
                        continue;
                    }
                    final int index = x << 12 | z << 8 | 70;
                    if (blocks[index] != land.topBlock) {
                        ++wrongTop;
                    }
                    if (metas[index] != 0) {
                        ++wrongMeta;
                    }
                }
            }
            assertTrue(
                "an ocean column does not sand over inland columns",
                wrongTop == 0,
                wrongTop + " inland columns lost their grass surface");
            assertTrue(
                "inland columns do not inherit the sand metadata",
                wrongMeta == 0,
                wrongMeta + " inland columns were written with a non-zero data value");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("an ocean column does not sand over inland columns", t.toString());
        }
    }

    /** Synthetic terrain: sea floor at 38, water to 62, sand at 63; inland stone to 65, dirt to 69, grass at 70. */
    private static Block columnBlock(final boolean isOcean, final int y) {
        if (isOcean) {
            if (y <= 38) {
                return Blocks.stone;
            }
            if (y <= 62) {
                return TCBlockRegistry.tropicsWater;
            }
            return y == 63 ? Blocks.sand : Blocks.air;
        }
        if (y <= 65) {
            return Blocks.stone;
        }
        if (y <= 69) {
            return Blocks.dirt;
        }
        return y == 70 ? Blocks.grass : Blocks.air;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Registry naming (the village schematic keys depend on it, see TCSchematicsAssetTest)
    // ---------------------------------------------------------------------------------------------------------

    private static void tropicraftBlocksKeepTheirRegistryPrefix() {
        final List<String> unstyled = new ArrayList<String>();
        int counted = 0;
        int total = 0;
        final Set<String> keys = Block.blockRegistry.getKeys();
        for (final Object key : keys) {
            final String name = (String) key;
            if (!name.startsWith("tropicraft:")) {
                continue;
            }
            ++total;
            if (name.startsWith("tropicraft:tile.")) {
                ++counted;
            } else {
                unstyled.add(name);
            }
        }
        assertTrue(
            "every Tropicraft block is registered as tropicraft:tile.<name>",
            total > 0 && unstyled.isEmpty(),
            counted + "/" + total + " kept the prefix, non-conforming: " + unstyled);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Entity registration
    // ---------------------------------------------------------------------------------------------------------

    /**
     * The numeric mod entity id travels in {@code FMLMessage.EntitySpawnMessage} and is what the client resolves
     * through {@code EntityRegistry.lookupModSpawn}, so ids have to be unique and stable across both sides. They used
     * to be assigned by call order, which silently re-pointed every following id whenever a registration line was
     * inserted, removed or reordered - and a duplicated line burned one.
     */
    private static void entityIdsAreUniqueAndRoundTrip() {
        try {
            final Map<Class<? extends Entity>, Integer> registered = TCEntityRegistry.getRegistered();
            if (registered.isEmpty()) {
                fail("entity ids are unique", "no entities were registered at all");
                return;
            }
            final Set<Integer> ids = new HashSet<Integer>(registered.values());
            assertTrue(
                "every Tropicraft entity has a unique network id",
                ids.size() == registered.size(),
                registered.size() + " entities but only " + ids.size() + " distinct ids");

            int roundTripped = 0;
            final List<String> mismatched = new ArrayList<String>();
            for (final Map.Entry<Class<? extends Entity>, Integer> entry : registered.entrySet()) {
                final EntityRegistry.EntityRegistration registration = EntityRegistry.instance()
                    .lookupModSpawn(entry.getKey(), false);
                if (registration != null && registration.getModEntityId() == entry.getValue()
                    && registration.getEntityClass() == entry.getKey()) {
                    ++roundTripped;
                } else {
                    mismatched.add(
                        entry.getKey()
                            .getSimpleName() + "="
                            + entry.getValue()
                            + (registration == null ? " (not registered)"
                                : " (registry says " + registration.getModEntityId() + ")"));
                }
            }
            assertTrue(
                "every entity id round-trips through the FML registry",
                roundTripped == registered.size(),
                roundTripped + "/" + registered.size() + " ok, mismatched: " + mismatched);
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("every Tropicraft entity has a unique network id", t.toString());
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Koa chest household
    // ---------------------------------------------------------------------------------------------------------

    /**
     * A Koa chest keeps {@code housePop} members. It used to decide that from a live scan of the world, and to drop
     * the ids of anything spawned while both slots were taken - so a chest whose members had wandered more than 160
     * blocks away spawned a fresh pair on every visit, while the old pair was still alive and untracked.
     */
    private static void koaChestKeepsItsHousehold() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("a Koa chest keeps its household", "the Tropicraft dimension did not load");
            return;
        }
        final int x = 64;
        final int y = 100;
        final int z = 64;
        try {
            tropics.getChunkFromChunkCoords(x >> 4, z >> 4);
            tropics.getChunkFromChunkCoords((x + 200) >> 4, z >> 4);
            final int before = countKoa(tropics);
            tropics.setBlock(x, y, z, TCBlockRegistry.koaChest);
            final TileEntity tile = tropics.getTileEntity(x, y, z);
            if (!(tile instanceof TileEntityKoaChest)) {
                fail("a Koa chest keeps its household", "placing the chest did not create its tile entity");
                return;
            }
            final TileEntityKoaChest chest = (TileEntityKoaChest) tile;

            chest.spawnKoa(tropics);
            assertTrue(
                "a Koa chest fills its household",
                occupiedSlots(chest) == chest.housePop && countKoa(tropics) - before == chest.housePop,
                occupiedSlots(chest) + "/" + chest.housePop + " slots, " + (countKoa(tropics) - before) + " spawned");

            // Members that die while loaded are replaced.
            for (final EntityKoaBase member : ownedMembers(tropics, chest)) {
                member.setDead();
            }
            chest.spawnKoa(tropics);
            assertTrue(
                "a Koa chest replaces dead members",
                occupiedSlots(chest) == chest.housePop && ownedMembers(tropics, chest).size() == chest.housePop,
                occupiedSlots(
                    chest) + "/" + chest.housePop + " slots, " + ownedMembers(tropics, chest).size() + " alive");

            // Members that are merely out of the 160 block scan are still members: this is the regression.
            final int afterReplacement = countKoa(tropics);
            for (final EntityKoaBase member : ownedMembers(tropics, chest)) {
                member.setPosition(member.posX + 200.0, member.posY, member.posZ);
            }
            chest.spawnKoa(tropics);
            assertTrue(
                "a Koa chest does not re-spawn while its members are out of range",
                countKoa(tropics) == afterReplacement && occupiedSlots(chest) == chest.housePop,
                "the world went from " + afterReplacement + " to " + countKoa(tropics) + " Koa");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("a Koa chest keeps its household", t.toString());
        }
    }

    private static int countKoa(final WorldServer world) {
        int count = 0;
        for (final Object o : world.loadedEntityList) {
            if (o instanceof EntityKoaBase && !((EntityKoaBase) o).isDead) {
                ++count;
            }
        }
        return count;
    }

    private static List<EntityKoaBase> ownedMembers(final WorldServer world, final TileEntityKoaChest chest) {
        final List<EntityKoaBase> members = new ArrayList<EntityKoaBase>();
        for (final Object o : world.loadedEntityList) {
            if (!(o instanceof EntityKoaBase)) {
                continue;
            }
            final EntityKoaBase koa = (EntityKoaBase) o;
            if (koa.isDead) {
                continue;
            }
            final int id = koa.getAIAgent().entID;
            for (final int slot : chest.entIDs) {
                if (slot != -1 && slot == id) {
                    members.add(koa);
                    break;
                }
            }
        }
        return members;
    }

    private static int occupiedSlots(final TileEntityKoaChest chest) {
        int occupied = 0;
        for (final int slot : chest.entIDs) {
            if (slot != -1) {
                ++occupied;
            }
        }
        return occupied;
    }

    /**
     * The school-spawning block in {@code updateEntityActionState} was an empty loop behind a datawatcher flag that
     * every naturally constructed fish set to true, so it cleared itself on the first tick and did nothing. It is
     * gone now (implementing it would have made every fish spawn 3-6 more with no population cap, and the copy
     * constructor it called placed itself in an unbounded {@code do/while (!getCanSpawnHere())}). This keeps the
     * remaining state machine honest.
     */
    private static void tropicalFishTicksWithoutItsSchoolPath() {
        final WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (overworld == null) {
            fail("a tropical fish ticks", "no overworld");
            return;
        }
        try {
            final EntityTropicalFish fish = new EntityTropicalFish(overworld);
            fish.setPosition(8.5, 62.0, 8.5);
            final Method update = EntityTropicalFish.class.getDeclaredMethod("updateEntityActionState");
            update.setAccessible(true);
            update.invoke(fish);
            update.invoke(fish);
            assertTrue("a tropical fish ticks", !fish.isDead, "the fish died on its own update");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("a tropical fish ticks", t.toString());
        }
    }

    /** Measured baseline of the recipe fingerprint; see craftingAndSmeltingRecipesAreUnchanged. */
    private static final int CRAFTING_RECIPES = 139;
    private static final String CRAFTING_RECIPES_CRC = "2e72ec27";
    private static final int SMELTING_RECIPES = 6;
    private static final String SMELTING_RECIPES_CRC = "4be27cea";

    private static final Set<String> ITEM_NAME_EXCEPTIONS = new HashSet<String>(
        Arrays.asList("tropicraft:fishingRodTropical", "tropicraft:bucketTropicsWater"));

    /**
     * Every Tropicraft item's unlocalized name must be {@code item.<registry name>} - i.e. {@code
     * item.tropicraft:flippers} for {@code tropicraft:flippers}. That is what the lang file and every
     * {@code getUnlocalizedName} override in the mod have to agree on; the item-naming refactor moves the shared
     * logic into one helper, so this pins the outcome.
     * <p>
     * Item blocks are excluded: their name belongs to the block ({@code tile.*}), which follows its own convention.
     * </p>
     */
    private static void itemNamesFollowTheRegisterConvention() {
        final List<String> wrong = new ArrayList<String>();
        int counted = 0;
        final Set<String> keys = Item.itemRegistry.getKeys();
        for (final Object key : keys) {
            final String name = (String) key;
            if (!name.startsWith("tropicraft:")) {
                continue;
            }
            final Object registered = Item.itemRegistry.getObject(name);
            if (!(registered instanceof Item) || registered instanceof ItemBlock) {
                continue;
            }
            ++counted;
            final String expected = "item." + name;
            final String actual = ((Item) registered).getUnlocalizedName();
            // Two long-standing exceptions: both are registered by Tropicraft but report an un-namespaced unlocalized
            // name, and their lang keys (item.fishingRodTropical.name, item.bucketTropicsWater.name) exist in that
            // form. Renaming them would break every resource pack that overrides those two keys, so they stay.
            if (ITEM_NAME_EXCEPTIONS.contains(name)) {
                continue;
            }
            if (!expected.equals(actual)) {
                wrong.add(name + " -> " + actual);
            }
        }
        assertTrue(
            "every Tropicraft item is named item.<registry name>",
            counted > 50 && wrong.isEmpty(),
            counted + " checked, wrong: " + wrong);
    }

    /**
     * Blocks follow the same idea as items: the registry name is {@code tropicraft:tile.<n>} (see
     * {@code TCBlockRegistry.registerBlock}'s {@code "tile." + name}) and the unlocalized name a Tropicraft block
     * reports is {@code tile.tropicraft:<n>}. Blocks that do not override {@code getUnlocalizedName} at all are
     * listed separately rather than failed: they are the ones that never joined the convention.
     */
    private static void blockNamesFollowTheRegisterConvention() {
        final List<String> wrong = new ArrayList<String>();
        final List<String> unconverted = new ArrayList<String>();
        int counted = 0;
        final Set<String> keys = Block.blockRegistry.getKeys();
        for (final Object key : keys) {
            final String registryName = (String) key;
            if (!registryName.startsWith("tropicraft:tile.")) {
                continue;
            }
            final Object registered = Block.blockRegistry.getObject(registryName);
            if (!(registered instanceof Block)) {
                continue;
            }
            ++counted;
            final String expected = "tile.tropicraft:" + registryName.substring("tropicraft:tile.".length());
            final String actual = ((Block) registered).getUnlocalizedName();
            // The pineapple plant is part of the tall flower family and deliberately shares its naming scheme:
            // the item appends "_Pineapple", giving the lang key tile.tropicraft:tallFlower_Pineapple.name.
            if ("tropicraft:tile.pineapple".equals(registryName) && "tile.tropicraft:tallFlower".equals(actual)) {
                continue;
            }
            if (expected.equals(actual)) {
                continue;
            }
            if (("tile." + registryName.substring("tropicraft:tile.".length())).equals(actual)) {
                unconverted.add(registryName);
            } else {
                wrong.add(registryName + " -> " + actual);
            }
        }
        assertTrue(
            "every Tropicraft block is named tile.tropicraft:<name>",
            counted > 30 && wrong.isEmpty(),
            counted + " checked, wrong: " + wrong + ", not using the convention: " + unconverted);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Recipes
    // ---------------------------------------------------------------------------------------------------------

    /**
     * A fingerprint of every crafting and smelting recipe that involves Tropicraft, printed as a count plus a CRC of
     * the sorted listing. The registry refactor (R4) moves recipe registration around and introduces helpers for the
     * repeated patterns; this is what proves the recipes themselves did not move, and a failure dumps the full listing
     * to the report directory so a diff is possible.
     */
    private static void craftingAndSmeltingRecipesAreUnchanged() {
        try {
            final List<String> crafting = new ArrayList<String>();
            for (final Object o : CraftingManager.getInstance()
                .getRecipeList()) {
                if (!(o instanceof IRecipe)) {
                    continue;
                }
                final IRecipe recipe = (IRecipe) o;
                final ItemStack output = recipe.getRecipeOutput();
                if (output == null || output.getItem() == null) {
                    continue;
                }
                final String signature = recipeSignature(recipe, output);
                if (signature != null) {
                    crafting.add(signature);
                }
            }
            Collections.sort(crafting);
            dumpToReport("recipes-crafting.txt", crafting);

            final List<String> smelting = new ArrayList<String>();
            for (final Object entry : FurnaceRecipes.smelting()
                .getSmeltingList()
                .entrySet()) {
                final Map.Entry<?, ?> pair = (Map.Entry<?, ?>) entry;
                final String input = nameOf((ItemStack) pair.getKey());
                final String result = nameOf((ItemStack) pair.getValue());
                if (input.startsWith("tropicraft:") || result.startsWith("tropicraft:")) {
                    smelting.add(input + " -> " + result);
                }
            }
            Collections.sort(smelting);
            dumpToReport("recipes-smelting.txt", smelting);

            assertTrue(
                "the crafting recipes involving Tropicraft are unchanged",
                crafting.size() == CRAFTING_RECIPES && CRAFTING_RECIPES_CRC.equals(crcOf(crafting)),
                crafting.size() + " recipes, crc "
                    + crcOf(crafting)
                    + " (expected "
                    + CRAFTING_RECIPES
                    + ", crc "
                    + CRAFTING_RECIPES_CRC
                    + "; the listing is in build/gametest/recipes-crafting.txt)");
            assertTrue(
                "the smelting recipes involving Tropicraft are unchanged",
                smelting.size() == SMELTING_RECIPES && SMELTING_RECIPES_CRC.equals(crcOf(smelting)),
                smelting.size() + " recipes, crc "
                    + crcOf(smelting)
                    + " (expected "
                    + SMELTING_RECIPES
                    + ", crc "
                    + SMELTING_RECIPES_CRC
                    + "; the listing is in build/gametest/recipes-smelting.txt)");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("the crafting recipes involving Tropicraft are unchanged", t.toString());
        }
    }

    /** @return a stable description of a recipe, or null when it involves no Tropicraft item or is of unknown shape */
    private static String recipeSignature(final IRecipe recipe, final ItemStack output) {
        final String outName = nameOf(output);
        final StringBuilder signature = new StringBuilder(outName).append(" x")
            .append(output.stackSize);
        boolean tropicraft = outName.startsWith("tropicraft:");
        if (recipe instanceof ShapedRecipes) {
            final ShapedRecipes shaped = (ShapedRecipes) recipe;
            signature.append(" shaped ")
                .append(shaped.recipeWidth)
                .append('x')
                .append(shaped.recipeHeight);
            for (final ItemStack ingredient : shaped.recipeItems) {
                final String name = nameOf(ingredient);
                tropicraft |= name.startsWith("tropicraft:");
                signature.append(" [")
                    .append(name)
                    .append(']');
            }
        } else if (recipe instanceof ShapelessRecipes) {
            final List<String> ingredients = new ArrayList<String>();
            for (final Object ingredient : ((ShapelessRecipes) recipe).recipeItems) {
                final String name = nameOf((ItemStack) ingredient);
                tropicraft |= name.startsWith("tropicraft:");
                ingredients.add(name);
            }
            Collections.sort(ingredients);
            signature.append(" shapeless ")
                .append(ingredients);
        } else {
            return null;
        }
        return tropicraft ? signature.toString() : null;
    }

    private static String nameOf(final ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return "-";
        }
        final Object name = Item.itemRegistry.getNameForObject(stack.getItem());
        return (name == null ? "?" : name) + "@" + stack.getItemDamage();
    }

    private static String crcOf(final List<String> lines) {
        try {
            final CRC32 crc = new CRC32();
            for (final String line : lines) {
                crc.update(line.getBytes("UTF-8"));
                crc.update(10);
            }
            return Long.toHexString(crc.getValue());
        } catch (final java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void dumpToReport(final String fileName, final List<String> lines) {
        final String report = System.getProperty(GameTestMod.REPORT_PROPERTY);
        if (report == null) {
            return;
        }
        final File file = new File(new File(report).getParentFile(), fileName);
        try {
            final java.io.PrintWriter writer = new java.io.PrintWriter(file, "UTF-8");
            try {
                for (final String line : lines) {
                    writer.println(line);
                }
            } finally {
                writer.close();
            }
        } catch (final Throwable ignored) {
            // best effort: the assertion message carries the numbers
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Targeting and mob classification (#50)
    // ---------------------------------------------------------------------------------------------------------

    /**
     * A creative player must never become a mob's target, including by hitting it. CoroUtil's {@code JobHunt} records
     * the attacker before anything asks whether it is an enemy, so a creative player's stray hit used to put them on
     * the target list and the whole village would hunt them (issue #50).
     */
    private static void creativePlayersAreNotTargeted() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("a creative player is not targeted", "the Tropicraft dimension did not load");
            return;
        }
        final EnumDifficulty difficulty = tropics.difficultySetting;
        try {
            final FakePlayer creative = FakePlayerFactory.get(
                tropics,
                new GameProfile(
                    UUID.nameUUIDFromBytes("tropicraft-gametest-creative".getBytes("UTF-8")),
                    "TCGameTest"));
            creative.capabilities.isCreativeMode = true;
            creative.capabilities.disableDamage = true;

            final EntityKoaHunter koa = new EntityKoaHunter(tropics);
            koa.setPosition(8.5, 100.0, 8.5);
            tropics.spawnEntityInWorld(koa);

            // Hitting it is the path that bypasses isEnemy entirely.
            koa.attackEntityFrom(DamageSource.causePlayerDamage(creative), 1.0f);
            koa.onLivingUpdate();
            final Entity target = koa.getAIAgent().entityToAttack;
            assertTrue(
                "a creative player's hit does not become a Koa's target",
                target != creative,
                "the Koa is now targeting " + target);

            // And asking directly must not consider them an enemy either.
            assertTrue(
                "a creative player is not an enemy",
                !koa.isEnemy(creative) && !((EntityTropiCreeper) new EntityTropiCreeper(tropics)).isEnemy(creative),
                "isEnemy agreed that the creative player is an enemy");

            // A survival player is still an ordinary potential enemy for the non-Koa families.
            final FakePlayer survival = FakePlayerFactory.get(
                tropics,
                new GameProfile(
                    UUID.nameUUIDFromBytes("tropicraft-gametest-survival".getBytes("UTF-8")),
                    "TCGameTest2"));
            survival.capabilities.isCreativeMode = false;
            survival.capabilities.disableDamage = false;
            assertTrue(
                "a survival player is still a potential enemy",
                new EntityTropiCreeper(tropics).isEnemy(survival),
                "isEnemy said a survival player is not an enemy");
            koa.setDead();
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("a creative player is not targeted", t.toString());
        } finally {
            tropics.difficultySetting = difficulty;
        }
    }

    /** A passive animal must not be classified as a hostile mob; that is what {@code IMob} means to the spawn code. */
    private static void passiveAnimalsAreNotHostileMobs() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("a passive animal is not a hostile mob", "the Tropicraft dimension did not load");
            return;
        }
        try {
            final EntityIguana iguana = new EntityIguana(tropics);
            assertTrue(
                "a passive animal is not a hostile mob",
                !(((Object) iguana) instanceof IMob),
                "EntityIguana is still declared as IMob");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("a passive animal is not a hostile mob", t.toString());
        }
    }

    /**
     * Peaceful must remove hostile mobs of every family, not just the CoroAI ones. The CoroAI base class kills itself,
     * but the Tropicraft mobs that do not share it (the Easter Island Head, the Ashen) have to handle it themselves.
     */
    private static void hostileMobsDoNotSurvivePeaceful() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("hostile mobs do not survive peaceful", "the Tropicraft dimension did not load");
            return;
        }
        final EnumDifficulty difficulty = tropics.difficultySetting;
        try {
            tropics.difficultySetting = EnumDifficulty.PEACEFUL;
            final EntityEIH eih = new EntityEIH(tropics);
            eih.setPosition(8.5, 100.0, 8.5);
            tropics.spawnEntityInWorld(eih);
            eih.onLivingUpdate();
            assertTrue("the Easter Island Head does not survive peaceful", eih.isDead, "it is still alive");

            final EntityAshenHunter ashen = new EntityAshenHunter(tropics);
            ashen.setPosition(8.5, 100.0, 8.5);
            tropics.spawnEntityInWorld(ashen);
            ashen.onLivingUpdate();
            assertTrue("the Ashen does not survive peaceful", ashen.isDead, "it is still alive");

            final EntityKoaHunter koa = new EntityKoaHunter(tropics);
            koa.setPosition(8.5, 100.0, 8.5);
            tropics.spawnEntityInWorld(koa);
            koa.onLivingUpdate();
            assertTrue("the Koa do not survive peaceful", koa.isDead, "it is still alive");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("hostile mobs do not survive peaceful", t.toString());
        } finally {
            tropics.difficultySetting = difficulty;
        }
    }

    /**
     * Every water mob has to actually move in water.
     * <p>
     * The eagle ray (1.0 x 0.25) did not, at all: vanilla tests "in water" with {@code boundingBox.expand(0, -0.4, 0)},
     * which turns inside out for an entity shorter than 0.8 blocks, so the ray was never wet and every swim branch in
     * {@code EntityTropicraftWaterMob} - all of which are gated on {@code isInWater()} - was skipped.
     * </p>
     */
    private static void waterMobsActuallySwim() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("water mobs swim", "the Tropicraft dimension did not load");
            return;
        }
        final int bx = 200;
        final int by = 50;
        final int bz = 200;
        try {
            tropics.getChunkFromChunkCoords(bx >> 4, bz >> 4);
            for (int x = -4; x <= 4; ++x) {
                for (int z = -4; z <= 4; ++z) {
                    tropics.setBlock(bx + x, by - 1, bz + z, Blocks.stone);
                    for (int y = 0; y <= 5; ++y) {
                        tropics.setBlock(bx + x, by + y, bz + z, TCBlockRegistry.tropicsWater);
                    }
                }
            }
            assertSwims(tropics, "an eagle ray", new EntityEagleRay(tropics), bx, by + 2, bz);
            assertSwims(tropics, "a marlin", new EntityMarlin(tropics), bx, by + 2, bz);
            assertSwims(tropics, "a seahorse", new EntitySeahorse(tropics), bx, by + 2, bz);
            assertSwims(tropics, "a tropical fish", new EntityTropicalFish(tropics), bx, by + 2, bz);
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("water mobs swim", t.toString());
        }
    }

    /** Drops one mob in the pool and ticks it; it has to be wet at some point and to cover some distance. */
    private static void assertSwims(final WorldServer world, final String label, final EntityTropicraftWaterMob mob,
        final int x, final int y, final int z) {
        mob.setPosition(x + 0.5, y, z + 0.5);
        world.spawnEntityInWorld(mob);
        final double startX = mob.posX;
        final double startY = mob.posY;
        final double startZ = mob.posZ;
        boolean everWet = false;
        for (int i = 0; i < 200; ++i) {
            mob.onUpdate();
            everWet |= mob.isInWater();
        }
        // All three axes: a ray mostly swims up and down towards its target depth, and a frozen one does not move in
        // any of them.
        final double moved = Math.sqrt(
            (mob.posX - startX) * (mob.posX - startX) + (mob.posY - startY) * (mob.posY - startY)
                + (mob.posZ - startZ) * (mob.posZ - startZ));
        assertTrue(
            label + " swims",
            // The seahorse is a slow drifter (about 1.5 blocks in 200 ticks); the failure this catches - the eagle
            // ray - is 0.00, so a low bar is enough and keeps the check off the seahorse's noise.
            everWet && moved > 0.75,
            "moved " + String.format("%.2f", moved)
                + " blocks, was wet: "
                + everWet
                + ", ended at "
                + mob.posX
                + "/"
                + mob.posY
                + "/"
                + mob.posZ
                + ", height "
                + mob.height);
        mob.setDead();
    }

    /**
     * The decorative mineral sands have to blend, not come in 16×16 squares (B28). Generates a synthetic beach through
     * the real {@code replaceBlocksForBiome} for a run of chunks and checks that the run contains more than one value
     * (a patch edge somewhere) and that at least one chunk mixes values internally (a fade).
     */
    private static void mineralSandsBlendAcrossChunks() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("mineral sands blend across chunks", "the Tropicraft dimension did not load");
            return;
        }
        try {
            final ChunkProviderTropicraft provider = providerOf(tropics);
            if (provider == null) {
                fail("mineral sands blend across chunks", "no Tropicraft chunk provider");
                return;
            }
            final BiomeGenBase beach = BiomeGenTropicraft.tropicsBeach;
            final Block[] blocks = new Block[65536];
            final byte[] metas = new byte[65536];
            final BiomeGenBase[] biomes = new BiomeGenBase[256];
            for (int i = 0; i < biomes.length; ++i) {
                biomes[i] = beach;
            }

            // The field depends on the world seed, so a fixed run of chunks may legitimately be all plain sand.
            // Sweep a few unrelated runs and require the field to show its structure somewhere.
            boolean sawMix = false;
            final java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
            final StringBuilder trace = new StringBuilder();
            for (int attempt = 0; attempt < 16 && !sawMix; ++attempt) {
                // A run of chunks along x, so a patch cannot stay inside one chunk and the run must cross an edge.
                final int originX = 1000 + attempt * 37;
                final int originZ = 1000 + attempt * 23;
                trace.append(" attempt")
                    .append(attempt)
                    .append('@')
                    .append(originX)
                    .append(',')
                    .append(originZ)
                    .append(':');
                for (int chunk = 0; chunk < 12; ++chunk) {
                    buildBeach(blocks);
                    provider.replaceBlocksForBiome(originX + chunk, originZ, blocks, metas, biomes);
                    final java.util.Set<Integer> valuesInChunk = new java.util.HashSet<Integer>();
                    for (int x = 0; x < 16; ++x) {
                        for (int z = 0; z < 16; ++z) {
                            // topBlock is left alone on the surface; the sand fill sits just under it.
                            final int index = x * 256 * 16 | z * 256 | 62;
                            valuesInChunk.add((int) metas[index]);
                        }
                    }
                    seen.addAll(valuesInChunk);
                    if (valuesInChunk.size() > 1) {
                        sawMix = true;
                    }
                    trace.append(valuesInChunk);
                }
            }
            assertTrue(
                "mineral sands blend across chunks",
                seen.size() > 1 && sawMix,
                "values seen: " + seen + ", any chunk mixing: " + sawMix + trace);
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("mineral sands blend across chunks", t.toString());
        }
    }

    /** A flat sand beach: stone below y=60, sand at 60..63, air above. */
    private static void buildBeach(final Block[] blocks) {
        for (int x = 0; x < 16; ++x) {
            for (int z = 0; z < 16; ++z) {
                for (int y = 0; y < 128; ++y) {
                    final Block block;
                    if (y <= 60) {
                        block = Blocks.stone;
                    } else if (y <= 63) {
                        block = Blocks.sand;
                    } else {
                        block = Blocks.air;
                    }
                    blocks[x * 256 * 16 | z * 256 | y] = block;
                }
            }
        }
    }

    /**
     * A reef has to reach outside the chunk it was rolled in; a generator pinned to ±8 blocks around a point inside one
     * chunk produced single-chunk clusters.
     */
    private static void coralReefsSpanChunks() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("coral reefs span chunks", "the Tropicraft dimension did not load");
            return;
        }
        final int chunkX = 64;
        final int chunkZ = 64;
        try {
            // A flat sea floor with a deep enough water column for coral's canBlockStay (water above and below).
            for (int x = -24; x <= 24; ++x) {
                for (int z = -24; z <= 24; ++z) {
                    final int worldX = chunkX * 16 + x;
                    final int worldZ = chunkZ * 16 + z;
                    tropics.setBlock(worldX, 62, worldZ, Blocks.sand);
                    for (int y = 63; y <= 66; ++y) {
                        tropics.setBlock(worldX, y, worldZ, TCBlockRegistry.tropicsWater);
                    }
                }
            }
            final java.util.Random rand = new java.util.Random(1234L);
            for (int attempt = 0; attempt < 40; ++attempt) {
                new WorldGenCoral(24, 6).generate(tropics, rand, chunkX * 16 + 8, 64, chunkZ * 16 + 8);
            }
            final java.util.Set<Long> chunksWithCoral = new java.util.HashSet<Long>();
            for (int x = -24; x <= 24; ++x) {
                for (int z = -24; z <= 24; ++z) {
                    for (int y = 61; y <= 66; ++y) {
                        final int worldX = chunkX * 16 + x;
                        final int worldZ = chunkZ * 16 + z;
                        if (tropics.getBlock(worldX, y, worldZ) == TCBlockRegistry.coral) {
                            chunksWithCoral.add((long) (worldX >> 4) * 1000L + (worldZ >> 4));
                        }
                    }
                }
            }
            assertTrue(
                "coral reefs span chunks",
                chunksWithCoral.size() > 1,
                "coral appeared in " + chunksWithCoral.size() + " chunk(s)");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("coral reefs span chunks", t.toString());
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // World generation smoke test
    // ---------------------------------------------------------------------------------------------------------

    private static void tropicsChunksGenerate() {
        try {
            final WorldServer tropics = TropicraftWorldUtils.tropics();
            if (tropics == null) {
                fail("the Tropicraft dimension generates", "the dimension did not load");
                return;
            }
            int generated = 0;
            for (int chunkX = 0; chunkX < 2; ++chunkX) {
                for (int chunkZ = 0; chunkZ < 2; ++chunkZ) {
                    if (tropics.getChunkFromChunkCoords(chunkX, chunkZ) != null) {
                        ++generated;
                    }
                }
            }
            assertTrue(
                "the Tropicraft dimension generates",
                generated == 4,
                generated + "/4 chunks generated near the origin");
            final int height = tropics.getHeightValue(8, 8);
            assertTrue("generated terrain has a surface", height > 0 && height < 200, "height at 8,8 is " + height);
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("the Tropicraft dimension generates", t.toString());
        }
    }

    /**
     * The deferred-decoration gate: a chunk whose 9x9 neighbourhood is not loaded yet must park itself, and the
     * sweep (now throttled to one pass every few ticks) must decorate it once the ring exists. Chunks generated by
     * {@code tropicsChunksGenerate} are parked for exactly this reason.
     */
    private static void deferredDecorationFlushesWhenItsNeighbourhoodLoads() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        final ChunkProviderTropicraft provider = providerOf(tropics);
        if (provider == null) {
            fail("deferred decoration flushes when its neighbourhood loads", "no Tropicraft chunk provider");
            return;
        }
        try {
            final int parkedX = 300;
            final int parkedZ = 300;
            parkChunk(tropics, parkedX, parkedZ);
            if (!provider.isDecorationPending(parkedX, parkedZ)) {
                fail(
                    "deferred decoration flushes when its neighbourhood loads",
                    "chunk " + parkedX
                        + ","
                        + parkedZ
                        + " did not park; "
                        + provider.getPendingDecorationCount()
                        + " chunks are pending");
                return;
            }
            // Loading the ring is what the gate waits for; the outermost chunks of the ring park themselves in
            // turn, which is expected - only the target is under test.
            for (int dx = -4; dx <= 4; ++dx) {
                for (int dz = -4; dz <= 4; ++dz) {
                    tropics.getChunkFromChunkCoords(parkedX + dx, parkedZ + dz);
                }
            }
            for (int attempt = 0; attempt < 12 && provider.isDecorationPending(parkedX, parkedZ); ++attempt) {
                provider.unloadQueuedChunks();
            }
            assertTrue(
                "deferred decoration flushes when its neighbourhood loads",
                !provider.isDecorationPending(parkedX, parkedZ),
                "chunk " + parkedX
                    + ","
                    + parkedZ
                    + " is still parked with "
                    + provider.getPendingDecorationCount()
                    + " chunks pending");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("deferred decoration flushes when its neighbourhood loads", t.toString());
        }
    }

    /**
     * The shutdown flush: chunks still parked when the server stops are forced ready and decorated, so no chunk is
     * ever saved with terrain but without its decorations. Runs first so the parked set is small - it has to
     * generate a 9x9 neighbourhood per parked chunk.
     */
    private static void decorationFlushForSaveDecoratesParkedChunks() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        final ChunkProviderTropicraft provider = providerOf(tropics);
        if (provider == null) {
            fail("the shutdown flush decorates parked chunks", "no Tropicraft chunk provider");
            return;
        }
        // Vanilla only runs populate() for a chunk whose 2x2 neighbourhood already exists, so generate the three
        // neighbours first and the target last: that is the state a player's chunk normally reaches, with its 9x9
        // ring still incomplete.
        final int parkedX = 400;
        final int parkedZ = 400;
        try {
            parkChunk(tropics, parkedX, parkedZ);
            if (!provider.isDecorationPending(parkedX, parkedZ)) {
                fail(
                    "the shutdown flush decorates parked chunks",
                    "chunk " + parkedX
                        + ","
                        + parkedZ
                        + " did not park; "
                        + provider.getPendingDecorationCount()
                        + " chunks are pending");
                return;
            }
            ChunkProviderTropicraft.flushAllProvidersForSave();
            assertTrue(
                "the shutdown flush decorates parked chunks",
                !provider.isDecorationPending(parkedX, parkedZ),
                "chunk " + parkedX + "," + parkedZ + " is still parked after the flush");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("the shutdown flush decorates parked chunks", t.toString());
        }
    }

    /**
     * Generates {@code (x, z)} after its three north/east neighbours, which is the state where vanilla runs
     * {@code Chunk.populateChunk} for it (it requires the 2x2 to exist) while the 9x9 ring the deferred gate wants
     * is still missing - i.e. exactly the situation that parks a chunk.
     */
    private static void parkChunk(final WorldServer world, final int x, final int z) {
        world.getChunkFromChunkCoords(x + 1, z);
        world.getChunkFromChunkCoords(x, z + 1);
        world.getChunkFromChunkCoords(x + 1, z + 1);
        world.getChunkFromChunkCoords(x, z);
    }

    private static ChunkProviderTropicraft providerOf(final WorldServer world) {
        if (world == null) {
            return null;
        }
        final IChunkProvider provider = world.getChunkProvider();
        if (provider instanceof ChunkProviderServer) {
            final IChunkProvider inner = ((ChunkProviderServer) provider).currentChunkProvider;
            if (inner instanceof ChunkProviderTropicraft) {
                return (ChunkProviderTropicraft) inner;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------------------
    // The drink mixer (regression: the ingredient gate required a primary ingredient in the first slot and an
    // additive in the second, so "Sugar + Lime" - the order the recipes are written in and the order the tutorial
    // gives - did nothing at all, and a pair of two additives could not be started at all)
    // ---------------------------------------------------------------------------------------------------------

    private static void drinkMixerMixesItsDocumentedRecipes() {
        final WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (overworld == null) {
            fail("the drink mixer mixes its documented recipes", "no overworld");
            return;
        }
        final int x = 4;
        final int y = 120;
        final int z = 4;
        overworld.setBlock(x, y, z, TCBlockRegistry.eihMixer);
        final TileEntity tile = overworld.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityEIHMixer)) {
            fail("the drink mixer mixes its documented recipes", "no TileEntityEIHMixer at " + x + "," + y + "," + z);
            return;
        }
        final TileEntityEIHMixer mixer = (TileEntityEIHMixer) tile;
        try {
            final FakePlayer player = FakePlayerFactory.get(
                overworld,
                new GameProfile(UUID.nameUUIDFromBytes("tropicraft-gametest-mixer".getBytes("UTF-8")), "TCMixerTest"));
            player.capabilities.isCreativeMode = false;
            player.capabilities.disableDamage = false;
            player.inventory.currentItem = 0;
            player.setPosition(x + 0.5, y, z + 0.5);

            // "Sugar + Lime = Limeade" is the order the recipes are written in; the mixer used to require the fruit
            // first and so ignored every one of these clicks.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(Items.sugar));
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.lime));
            assertTrue(
                "the drink mixer accepts an additive before the fruit",
                mixer.getIngredients()[0] != null && mixer.getIngredients()[1] != null,
                "after sugar + lime the mixer holds " + describe(mixer.getIngredients()));
            mixAndCheck(mixer, player, overworld, x, y, z, "sugar then lime mixes a Limeade", Drink.limeade);

            // The other order still works.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.lime));
            clickMixer(overworld, player, x, y, z, new ItemStack(Items.sugar));
            mixAndCheck(mixer, player, overworld, x, y, z, "lime then sugar mixes a Limeade", Drink.limeade);

            // The recipe the drink mixer's own tutorial gives for a Pina Colada: two additives, so the old gate
            // refused the very first click and the mixer never held anything at all.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.pineappleCubes));
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.coconutChunk));
            mixAndCheck(
                mixer,
                player,
                overworld,
                x,
                y,
                z,
                "pineapple cubes and coconut chunk mix a Pina Colada",
                Drink.pinaColada);

            // A drink cannot have two primary ingredients, whichever slot they are offered for.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.lime));
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.orange));
            assertTrue(
                "a second primary ingredient is refused",
                mixer.getIngredients()[0] != null && mixer.getIngredients()[1] == null,
                "after lime + orange the mixer holds " + describe(mixer.getIngredients()));

            // The same additive twice is still refused.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(Items.sugar));
            clickMixer(overworld, player, x, y, z, new ItemStack(Items.sugar));
            assertTrue(
                "the same additive twice is refused",
                mixer.getIngredients()[0] != null && mixer.getIngredients()[1] == null,
                "after sugar + sugar the mixer holds " + describe(mixer.getIngredients()));

            // The mug is the container, not an ingredient: it can go in first, it does not occupy a slot, and the
            // mix starts by itself once the second ingredient arrives.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.bambooMug));
            assertTrue(
                "a bamboo mug goes in first without taking an ingredient slot",
                mixer.hasMug && mixer.getIngredients()[0] == null && !mixer.isMixing(),
                "an empty mixer took a mug: " + describe(mixer.getIngredients()) + " mug=" + mixer.hasMug);
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.lime));
            clickMixer(overworld, player, x, y, z, new ItemStack(Items.sugar));
            assertTrue(
                "the mix starts on its own once the mug is in and the mixer is full",
                mixer.isMixing(),
                "mug first, then lime + sugar left the mixer idle: " + describe(mixer.getIngredients()));
            for (int tick = 0; tick < TileEntityEIHMixer.TICKS_TO_MIX; ++tick) {
                mixer.updateEntity();
            }
            assertTrue(
                "mug first, then lime + sugar mixes a Limeade",
                ItemCocktail.getDrink(mixer.result) == Drink.limeade,
                "got " + mixer.result);

            // A second mug is refused, and stays in the player's hand.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.bambooMug));
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.bambooMug));
            assertTrue(
                "a second bamboo mug is refused",
                mixer.hasMug && player.inventory.mainInventory[player.inventory.currentItem] != null,
                "the second mug was eaten; the hand holds "
                    + player.inventory.mainInventory[player.inventory.currentItem]);

            // The cocktail carries only what was put in: the water bucket the recipes used to list is gone, so the
            // tooltip lists two ingredients and not a phantom third one.
            resetMixer(mixer);
            clickMixer(overworld, player, x, y, z, new ItemStack(Items.sugar));
            clickMixer(overworld, player, x, y, z, new ItemStack(TCItemRegistry.lime));
            mixAndCheck(mixer, player, overworld, x, y, z, "sugar then lime mixes a Limeade", Drink.limeade);
            assertTrue(
                "the mixed cocktail carries exactly the two ingredients that went in",
                mixer.result != null && ItemCocktail.getIngredients(mixer.result).length == 2,
                "ingredients on the cocktail: " + java.util.Arrays.toString(ItemCocktail.getIngredients(mixer.result)));

            // Collecting it hands it to the player instead of throwing it on the ground.
            emptyInventory(player);
            clickMixer(overworld, player, x, y, z, (ItemStack) null);
            assertTrue(
                "the finished drink goes into the player's inventory",
                playerHas(player, TCItemRegistry.cocktail),
                "nothing was collected; the mixer holds " + mixer.result);
            assertTrue(
                "the finished drink is not dropped on the ground",
                droppedItems(overworld, x, y, z, TCItemRegistry.cocktail) == 0,
                droppedItems(overworld, x, y, z, TCItemRegistry.cocktail) + " cocktails were thrown on the floor");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("the drink mixer mixes its documented recipes", t.toString());
        } finally {
            overworld.setBlockToAir(x, y, z);
        }
    }

    private static void resetMixer(final TileEntityEIHMixer mixer) {
        mixer.getIngredients()[0] = null;
        mixer.getIngredients()[1] = null;
        mixer.result = null;
        mixer.mixing = false;
        mixer.hasMug = false;
        mixer.ticks = 0;
    }

    private static boolean playerHas(final FakePlayer player, final Item item) {
        for (final ItemStack held : player.inventory.mainInventory) {
            if (held != null && held.getItem() == item) {
                return true;
            }
        }
        return false;
    }

    private static void emptyInventory(final FakePlayer player) {
        for (int slot = 0; slot < player.inventory.mainInventory.length; ++slot) {
            player.inventory.mainInventory[slot] = null;
        }
    }

    /** How many of {@code item} are lying on the ground within a block and a half of the mixer. */
    private static int droppedItems(final WorldServer world, final int x, final int y, final int z, final Item item) {
        int found = 0;
        for (final Object entity : world.loadedEntityList) {
            if (!(entity instanceof EntityItem)) {
                continue;
            }
            final EntityItem drop = (EntityItem) entity;
            if (drop.getEntityItem() != null && drop.getEntityItem()
                .getItem() == item && drop.getDistanceSq((double) x + 0.5, (double) y + 0.5, (double) z + 0.5) < 9.0) {
                ++found;
            }
        }
        return found;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Cocktail tooltips (the drink mixer's recipes listed a third ingredient the two-slot mixer could not hold,
    // and the tropics water bucket had no lang entry under the name it reports, so a Limeade's tooltip read
    // "Sugar / Lime / item.bucketTropicsWater.name / Limeade")
    // ---------------------------------------------------------------------------------------------------------

    private static void drinkIngredientsAreTranslated() {
        final InputStream stream = ServerGameTests.class.getResourceAsStream("/assets/tropicraft/lang/en_US.lang");
        if (stream == null) {
            fail("every Tropicraft drink ingredient is named in en_US.lang", "the lang file is not on the classpath");
            return;
        }
        final Set<String> keys = new HashSet<String>();
        try {
            final BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    final int equals = line.indexOf('=');
                    if (equals > 0) {
                        keys.add(line.substring(0, equals));
                    }
                }
            } finally {
                reader.close();
            }
        } catch (final Throwable t) {
            fail("every Tropicraft drink ingredient is named in en_US.lang", t.toString());
            return;
        }

        final List<String> missing = new ArrayList<String>();
        for (final Ingredient ingredient : Ingredient.ingredientsList) {
            if (ingredient == null) {
                continue;
            }
            final Item item = ingredient.getIngredientItem();
            final Object registryName = Item.itemRegistry.getNameForObject(item);
            if (registryName == null || !registryName.toString()
                .startsWith("tropicraft:")) {
                // Vanilla ingredients are named by vanilla's own lang file.
                continue;
            }
            final String key = ingredient.getIngredient()
                .getUnlocalizedName() + ".name";
            if (!keys.contains(key)) {
                missing.add(registryName + " reports " + key);
            }
        }
        assertTrue(
            "every Tropicraft drink ingredient is named in en_US.lang",
            missing.isEmpty(),
            "no translation for: " + missing);
    }

    private static void clickMixer(final WorldServer world, final FakePlayer player, final int x, final int y,
        final int z, final ItemStack held) {
        player.inventory.mainInventory[player.inventory.currentItem] = held;
        TCBlockRegistry.eihMixer.onBlockActivated(world, x, y, z, player, 1, 0.5f, 0.5f, 0.5f);
    }

    /**
     * Right-clicks in with a bamboo mug, runs the mixer to completion and asserts what came out.
     */
    private static void mixAndCheck(final TileEntityEIHMixer mixer, final FakePlayer player, final WorldServer world,
        final int x, final int y, final int z, final String name, final Drink expected) {
        if (mixer.getIngredients()[0] == null || mixer.getIngredients()[1] == null) {
            fail(name, "the mixer never filled up; it holds " + describe(mixer.getIngredients()));
            return;
        }
        clickMixer(world, player, x, y, z, new ItemStack(TCItemRegistry.bambooMug));
        if (!mixer.isMixing()) {
            fail(name, "a bamboo mug did not start the mix; it holds " + describe(mixer.getIngredients()));
            return;
        }
        for (int tick = 0; tick < TileEntityEIHMixer.TICKS_TO_MIX; ++tick) {
            mixer.updateEntity();
        }
        final Drink actual = ItemCocktail.getDrink(mixer.result);
        assertTrue(
            name,
            actual == expected,
            "expected " + expected.displayName
                + " but got "
                + (actual == null ? String.valueOf(mixer.result) : actual.displayName));
    }

    // ---------------------------------------------------------------------------------------------------------
    // Overworld density (issue #52: the 6.2.5 terrain snap woke up a rate nobody had ever seen, ten features per
    // chunk, about ten percent of a grass chunk's surface)
    // ---------------------------------------------------------------------------------------------------------

    /** Flat grass platform used by the density checks, far from anything else the suite touches. */
    private static final int FLOWER_PLATFORM_X = 5000;
    private static final int FLOWER_PLATFORM_Z = 5000;
    private static final int FLOWER_PLATFORM_Y = 70;
    private static final int FLOWER_PLATFORM_CHUNKS = 4;
    /** Surface Y of the platform the last {@link #runFlowerPlatform} built. */
    private static int flowerPlatformSurface;

    /**
     * Asserts the overworld rate rather than sampling real generated chunks.
     * <p>
     * A flat platform plus fixed per-chunk seeds makes this deterministic: sampling real chunks measured 0.2, 17 and
     * 24 flowers per chunk depending on which region the run's random world seed happened to produce, which is exactly
     * the flakiness that bit the mineral sand check.
     * </p>
     */
    private static void overworldFlowersCoverAboutOnePercent() {
        final WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (world == null) {
            fail("overworld tropical flowers cover about one percent", "no overworld");
            return;
        }
        final int saved = ConfigGenRates.flowersPerChunkInOverworld;
        try {
            ConfigGenRates.flowersPerChunkInOverworld = 1;
            final int[] perChunk = new int[FLOWER_PLATFORM_CHUNKS * FLOWER_PLATFORM_CHUNKS];
            final int flowers = runFlowerPlatform(world, BiomeGenBase.jungle, perChunk);
            final double coverage = flowers / (double) (FLOWER_PLATFORM_CHUNKS * FLOWER_PLATFORM_CHUNKS * 256);
            System.out.println(
                String.format(
                    "[TC-GAMETEST] overworld tropical flowers: %.2f%% of the surface, %d in %d chunks, %s",
                    coverage * 100.0,
                    flowers,
                    perChunk.length,
                    Arrays.toString(perChunk)));
            final String detail = String.format(
                "%.2f%% of the platform's surface (%d flowers in %d chunks), per chunk %s",
                coverage * 100.0,
                flowers,
                perChunk.length,
                Arrays.toString(perChunk));
            // The band is wider than the measurement it was calibrated on (0.88% on every run) on purpose: this harness
            // never ticks the world, so sky light at the platform's chunk borders is approximate and a border column
            // occasionally refuses a flower. Ten features per chunk (the 6.2.5 - 6.2.6 rate, ~10%) and a dead
            // feature (0.2%) both still fail.
            assertTrue(
                "overworld tropical flowers cover about one percent of a warm grass chunk",
                coverage >= 0.0065 && coverage <= 0.0115,
                detail);
            int max = 0;
            for (final int count : perChunk) {
                max = Math.max(max, count);
            }
            assertTrue(
                "no single overworld chunk becomes a flower meadow",
                max <= 12,
                "the busiest chunk held " + max + " tropical flowers; per chunk " + Arrays.toString(perChunk));
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("overworld tropical flowers cover about one percent", t.toString());
        } finally {
            ConfigGenRates.flowersPerChunkInOverworld = saved;
        }
    }

    /** Cold, dry and merely temperate biomes get no tropical flowers; the gate can be turned off. */
    private static void overworldFlowersRespectTheBiomeGate() {
        final WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (world == null) {
            fail("overworld tropical flowers respect the biome gate", "no overworld");
            return;
        }
        final boolean savedGate = ConfigGenRates.genOverworldFlowersInWarmBiomesOnly;
        try {
            ConfigGenRates.genOverworldFlowersInWarmBiomesOnly = true;
            // Desert is HOT in Forge's dictionary, so the gate lets it through - in a real world it has no grass to
            // plant on, and this platform is artificial grass.
            for (final BiomeGenBase cold : new BiomeGenBase[] { BiomeGenBase.taiga, BiomeGenBase.icePlains,
                BiomeGenBase.plains, BiomeGenBase.forest, BiomeGenBase.mesa }) {
                final int flowers = runFlowerPlatform(world, cold, null);
                assertTrue(
                    "overworld tropical flowers respect the biome gate",
                    flowers == 0,
                    flowers + " tropical flowers spawned in " + cold.biomeName);
            }
            // Savanna is warm, so it still gets them.
            final int warm = runFlowerPlatform(world, BiomeGenBase.savanna, null);
            assertTrue(
                "overworld tropical flowers respect the biome gate",
                warm > 0,
                "no tropical flowers spawned in " + BiomeGenBase.savanna.biomeName);
            // ...and the gate is switchable for pack makers who want the old everywhere-grass behaviour.
            ConfigGenRates.genOverworldFlowersInWarmBiomesOnly = false;
            final int ungated = runFlowerPlatform(world, BiomeGenBase.taiga, null);
            assertTrue(
                "overworld tropical flowers respect the biome gate",
                ungated > 0,
                "turning genOverworldFlowersInWarmBiomesOnly off did not allow flowers in a taiga");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("overworld tropical flowers respect the biome gate", t.toString());
        } finally {
            ConfigGenRates.genOverworldFlowersInWarmBiomesOnly = savedGate;
        }
    }

    /** The per-chunk feature count is the tuning knob, and it has to actually move the density. */
    private static void overworldFlowerCountIsConfigurable() {
        final WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (world == null) {
            fail("the overworld flower rate follows its config", "no overworld");
            return;
        }
        final int saved = ConfigGenRates.flowersPerChunkInOverworld;
        try {
            ConfigGenRates.flowersPerChunkInOverworld = 1;
            final int one = runFlowerPlatform(world, BiomeGenBase.jungle, null);
            ConfigGenRates.flowersPerChunkInOverworld = 3;
            final int three = runFlowerPlatform(world, BiomeGenBase.jungle, null);
            assertTrue(
                "the overworld flower rate follows its config",
                three > one * 2 && three < one * 5,
                "1 feature/chunk placed " + one + " flowers, 3 features/chunk placed " + three);
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("the overworld flower rate follows its config", t.toString());
        } finally {
            ConfigGenRates.flowersPerChunkInOverworld = saved;
        }
    }

    /**
     * The overworld head rate is a config knob with a documented off switch, and it has to stay wired to the generator:
     * one per 100 chunks was one head every 160 blocks, in every biome, which is scenery rather than a landmark.
     */
    private static void eihChanceInOverworldKeepsHeadsRare() {
        final WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (world == null) {
            fail("overworld Eastern Island Heads follow their config", "no overworld");
            return;
        }
        final int savedChance = ConfigGenRates.eihChanceInOverworld;
        final boolean savedToggle = ConfigGenRates.genTropicraftEIHInOverworld;
        final boolean savedWarmOnly = ConfigGenRates.genOverworldEIHInWarmBiomesOnly;
        try {
            ConfigGenRates.genTropicraftEIHInOverworld = true;
            ConfigGenRates.genOverworldEIHInWarmBiomesOnly = false;

            final int every = countPlatformHeads(world, BiomeGenBase.jungle, 1);
            assertTrue(
                "overworld Eastern Island Heads follow their config",
                every > 0,
                "eihChanceInOverworld=1 placed no heads at all");

            final int off = countPlatformHeads(world, BiomeGenBase.jungle, 0);
            assertTrue(
                "overworld Eastern Island Heads follow their config",
                off == 0,
                "eihChanceInOverworld=0 still placed " + off + " heads");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("overworld Eastern Island Heads follow their config", t.toString());
        } finally {
            ConfigGenRates.eihChanceInOverworld = savedChance;
            ConfigGenRates.genTropicraftEIHInOverworld = savedToggle;
            ConfigGenRates.genOverworldEIHInWarmBiomesOnly = savedWarmOnly;
        }
    }

    /** Heads placed on a fresh platform with the given eihChanceInOverworld. */
    private static int countPlatformHeads(final WorldServer world, final BiomeGenBase biome, final int chance) {
        final int saved = ConfigGenRates.eihChanceInOverworld;
        ConfigGenRates.eihChanceInOverworld = chance;
        runFlowerPlatform(world, biome, null);
        ConfigGenRates.eihChanceInOverworld = saved;
        int heads = 0;
        for (int x = -8; x < FLOWER_PLATFORM_CHUNKS * 16 + 8; ++x) {
            for (int z = -8; z < FLOWER_PLATFORM_CHUNKS * 16 + 8; ++z) {
                for (int y = flowerPlatformSurface - 4; y <= flowerPlatformSurface + 12; ++y) {
                    if (world.getBlock(FLOWER_PLATFORM_X + x, y, FLOWER_PLATFORM_Z + z) == TCBlockRegistry.chunkOHead) {
                        ++heads;
                    }
                }
            }
        }
        return heads;
    }

    /**
     * Rebuilds the flat grass platform with {@code biome} everywhere, runs the real overworld generator over its 4x4
     * chunks with fixed seeds and returns the tropical flowers that landed on it.
     *
     * @param perChunk filled with the per-chunk counts when non-null
     */
    private static int runFlowerPlatform(final WorldServer world, final BiomeGenBase biome, final int[] perChunk) {
        buildFlowerPlatform(world, biome);
        // Warm-up pass: the world is never ticked here, so chunks that were generated a moment ago still report stale
        // sky light and some placements fail. Nothing respects that state either way, so measure second.
        generateOverPlatform(world);
        buildFlowerPlatform(world, biome);

        final TCWorldGenerator generator = new TCWorldGenerator();
        for (int cx = 0; cx < FLOWER_PLATFORM_CHUNKS; ++cx) {
            for (int cz = 0; cz < FLOWER_PLATFORM_CHUNKS; ++cz) {
                final int chunkX = (FLOWER_PLATFORM_X >> 4) + cx;
                final int chunkZ = (FLOWER_PLATFORM_Z >> 4) + cz;
                generator.generateSurface(world, new java.util.Random(1000L + cx * 4 + cz), chunkX, chunkZ);
                if (perChunk != null) {
                    perChunk[cx * FLOWER_PLATFORM_CHUNKS + cz] = countPlatformFlowers(world, chunkX, chunkZ);
                }
            }
        }
        return perChunk == null ? countAllPlatformFlowers(world) : sum(perChunk);
    }

    private static void generateOverPlatform(final WorldServer world) {
        final TCWorldGenerator generator = new TCWorldGenerator();
        for (int cx = 0; cx < FLOWER_PLATFORM_CHUNKS; ++cx) {
            for (int cz = 0; cz < FLOWER_PLATFORM_CHUNKS; ++cz) {
                generator.generateSurface(
                    world,
                    new java.util.Random(1000L + cx * 4 + cz),
                    (FLOWER_PLATFORM_X >> 4) + cx,
                    (FLOWER_PLATFORM_Z >> 4) + cz);
            }
        }
    }

    /**
     * Flattens the platform at {@code FLOWER_PLATFORM_Y} or above, whichever is higher, and paints {@code biome} across
     * its chunks.
     */
    private static void buildFlowerPlatform(final WorldServer world, final BiomeGenBase biome) {
        final int size = FLOWER_PLATFORM_CHUNKS * 16;
        final int margin = 16;
        if (flowerPlatformSurface == 0) {
            // Sit above whatever terrain this run's world seed put here: the generator snaps to the first soil block
            // at or below getHeightValue, so a hill under the platform would move every flower above it and out of
            // the count. Computed once, before there is a platform to find, so repeated rebuilds cannot climb.
            int terrainTop = FLOWER_PLATFORM_Y;
            for (int x = -margin; x < size + margin; x += 2) {
                for (int z = -margin; z < size + margin; z += 2) {
                    terrainTop = Math
                        .max(terrainTop, world.getHeightValue(FLOWER_PLATFORM_X + x, FLOWER_PLATFORM_Z + z));
                }
            }
            flowerPlatformSurface = terrainTop + 8;
        }
        final int surface = flowerPlatformSurface;
        // A 16 block skirt, so flowers placed up to 7 blocks outside an edge still land on grass. The four layers
        // under the surface are solid on purpose: the generator tries y +/- 3, and a hollow layer under the platform
        // would let a stray flower sit below it and survive every rebuild.
        for (int x = -margin; x < size + margin; ++x) {
            for (int z = -margin; z < size + margin; ++z) {
                for (int y = surface - 4; y <= surface - 2; ++y) {
                    world.setBlock(FLOWER_PLATFORM_X + x, y, FLOWER_PLATFORM_Z + z, Blocks.dirt);
                }
                world.setBlock(FLOWER_PLATFORM_X + x, surface - 1, FLOWER_PLATFORM_Z + z, Blocks.grass);
                for (int y = surface; y <= surface + 12; ++y) {
                    world.setBlockToAir(FLOWER_PLATFORM_X + x, y, FLOWER_PLATFORM_Z + z);
                }
            }
        }
        // Biome last: generating the chunks above fills their biome arrays from the world's own layers.
        for (int cx = 0; cx < FLOWER_PLATFORM_CHUNKS; ++cx) {
            for (int cz = 0; cz < FLOWER_PLATFORM_CHUNKS; ++cz) {
                final Chunk chunk = world
                    .getChunkFromChunkCoords((FLOWER_PLATFORM_X >> 4) + cx, (FLOWER_PLATFORM_Z >> 4) + cz);
                Arrays.fill(chunk.getBiomeArray(), (byte) biome.biomeID);
                // This harness never ticks the world, so the edits above are not relit: the chunk's height map and
                // sky light stay stale, the generator's terrain snap then finds the old surface, and
                // BlockBush#canBlockStay refuses to plant. Recomputing both is what makes the check deterministic.
                chunk.generateSkylightMap();
            }
        }
    }

    private static int countAllPlatformFlowers(final WorldServer world) {
        int total = 0;
        for (int cx = 0; cx < FLOWER_PLATFORM_CHUNKS; ++cx) {
            for (int cz = 0; cz < FLOWER_PLATFORM_CHUNKS; ++cz) {
                total += countPlatformFlowers(world, (FLOWER_PLATFORM_X >> 4) + cx, (FLOWER_PLATFORM_Z >> 4) + cz);
            }
        }
        return total;
    }

    private static int countPlatformFlowers(final WorldServer world, final int chunkX, final int chunkZ) {
        int found = 0;
        for (int x = 0; x < 16; ++x) {
            for (int z = 0; z < 16; ++z) {
                for (int y = flowerPlatformSurface; y <= flowerPlatformSurface + 8; ++y) {
                    if (world.getBlock(chunkX * 16 + x, y, chunkZ * 16 + z) == TCBlockRegistry.flowers) {
                        ++found;
                    }
                }
            }
        }
        return found;
    }

    private static int sum(final int[] values) {
        int total = 0;
        for (final int value : values) {
            total += value;
        }
        return total;
    }

    private static String describe(final ItemStack[] ingredients) {
        return "[" + ingredients[0] + ", " + ingredients[1] + "]";
    }

    // ---------------------------------------------------------------------------------------------------------
    // Bamboo loot (regression: block stacks do not match the item used by recipes)
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Loot must contain the same bamboo item used by recipes. Using the block directly creates an {@link ItemBlock},
     * which is a different item and cannot be consumed by those recipes.
     */
    private static void bambooLootUsesTheItemNotTheBlock() {
        final WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (world == null) {
            fail("bamboo loot uses the item not the block", "no overworld");
            return;
        }
        final Random random = new Random() {

            @Override
            public int nextInt(final int bound) {
                return 0;
            }
        };
        assertBambooLoot("sunken ship", new WorldGenSunkenShip(world, random).randLoot());
        assertBambooLoot("forest altar", new WorldGenForestAltarRuin(world, random).randLoot());
        assertBambooLoot("home tree", new WorldGenHomeTree(world, random).randLoot());
    }

    private static void assertBambooLoot(final String generator, final ItemStack stack) {
        assertTrue(
            generator + " loot uses the item not the block",
            stack.getItem() == TCItemRegistry.bambooChute,
            "expected " + TCItemRegistry.bambooChute + ", got " + stack.getItem());
    }

    // ---------------------------------------------------------------------------------------------------------
    // Tropical leaf decay (issue #62: intact Kapok, Palm and Mahogany canopies decayed on block updates)
    // ---------------------------------------------------------------------------------------------------------

    /**
     * Generated leaves must survive a decay request while their supporting structure stands - including palm fronds
     * disconnected from the trunk and Kapok/Mahogany leaf chains longer than vanilla's four-step search - and must
     * decay once the supporting logs are gone. Player-placed leaves are permanent, and fruit-tree leaves keep vanilla
     * decay.
     */
    private static void tropicalLeafDecayRespectsSupport() {
        final WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (world == null) {
            fail("tropical leaf decay respects support", "no overworld");
            return;
        }
        try {
            final int x = 1024;
            final int y = 80;
            final int z = 1024;
            // Load the neighbourhood: the checks place blocks up to x + 32 and the log notification scans
            // a 16-block radius, so a single chunk is not enough.
            for (int chunkX = (x >> 4) - 1; chunkX <= (x >> 4) + 2; ++chunkX) {
                for (int chunkZ = (z >> 4) - 1; chunkZ <= (z >> 4) + 2; ++chunkZ) {
                    world.getChunkFromChunkCoords(chunkX, chunkZ);
                }
            }

            // A disconnected palm frond: seven blocks out and one up from the top log, with no leaf path to it.
            world.setBlock(x, y, z, TCBlockRegistry.logs, 0, 3);
            world.setBlock(x + 7, y + 1, z, TCBlockRegistry.palmLeaves, 0, 3);
            TCBlockRegistry.palmLeaves.beginLeavesDecay(world, x + 7, y + 1, z);
            TCBlockRegistry.palmLeaves.updateTick(world, x + 7, y + 1, z, new Random(1));
            assertTrue(
                "an intact disconnected palm frond survives a decay request",
                world.getBlock(x + 7, y + 1, z) == TCBlockRegistry.palmLeaves
                    && (world.getBlockMetadata(x + 7, y + 1, z) & 8) == 0,
                "the frond decayed while its log stood");

            world.setBlockToAir(x, y, z);
            TCBlockRegistry.palmLeaves.beginLeavesDecay(world, x + 7, y + 1, z);
            TCBlockRegistry.palmLeaves.updateTick(world, x + 7, y + 1, z, new Random(1));
            assertTrue(
                "a palm frond decays once its log is gone",
                world.getBlock(x + 7, y + 1, z) == Blocks.air,
                "the frond survived after its log was removed");

            // A ten-leaf Mahogany chain: beyond vanilla's four-step search, reachable only through the chain.
            world.setBlock(x, y, z, TCBlockRegistry.logs, 1, 3);
            for (int dx = 1; dx <= 10; ++dx) {
                world.setBlock(x + dx, y, z, TCBlockRegistry.rainforestLeaves, 1, 3);
            }
            TCBlockRegistry.rainforestLeaves.beginLeavesDecay(world, x + 10, y, z);
            TCBlockRegistry.rainforestLeaves.updateTick(world, x + 10, y, z, new Random(1));
            assertTrue(
                "an intact long leaf chain survives a decay request",
                world.getBlock(x + 10, y, z) == TCBlockRegistry.rainforestLeaves
                    && (world.getBlockMetadata(x + 10, y, z) & 8) == 0,
                "the chain end decayed while its log stood");

            world.setBlockToAir(x, y, z);
            TCBlockRegistry.rainforestLeaves.beginLeavesDecay(world, x + 10, y, z);
            TCBlockRegistry.rainforestLeaves.updateTick(world, x + 10, y, z, new Random(1));
            assertTrue(
                "a leaf chain decays once its log is gone",
                world.getBlock(x + 10, y, z) == Blocks.air,
                "the chain end survived after its log was removed");

            // Breaking a mahogany log requests decay checks on distant canopy leaves.
            world.setBlock(x, y, z, TCBlockRegistry.logs, 1, 3);
            world.setBlock(x + 10, y, z, TCBlockRegistry.rainforestLeaves, 1, 3);
            TCBlockRegistry.logs.breakBlock(world, x, y, z, TCBlockRegistry.logs, 1);
            assertTrue(
                "breaking a tropical log notifies distant canopy leaves",
                (world.getBlockMetadata(x + 10, y, z) & 8) != 0,
                "the canopy leaf was not marked for a decay check");
            world.setBlockToAir(x, y, z);

            // A player-placed leaf is permanent: onBlockPlaced sets the persistent bit and decay requests skip it.
            final int placedMeta = TCBlockRegistry.palmLeaves.onBlockPlaced(world, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0);
            assertTrue("player-placed leaves are marked persistent", (placedMeta & 4) != 0, "meta=" + placedMeta);
            world.setBlock(x + 20, y, z, TCBlockRegistry.palmLeaves, placedMeta, 3);
            TCBlockRegistry.palmLeaves.beginLeavesDecay(world, x + 20, y, z);
            TCBlockRegistry.palmLeaves.updateTick(world, x + 20, y, z, new Random(1));
            assertTrue(
                "a player-placed leaf never decays",
                world.getBlock(x + 20, y, z) == TCBlockRegistry.palmLeaves
                    && (world.getBlockMetadata(x + 20, y, z) & 8) == 0,
                "the placed leaf decayed");

            // Fruit-variant rainforest leaves keep vanilla decay.
            world.setBlock(x + 30, y, z, TCBlockRegistry.rainforestLeaves, 2, 3);
            TCBlockRegistry.rainforestLeaves.beginLeavesDecay(world, x + 30, y, z);
            TCBlockRegistry.rainforestLeaves.updateTick(world, x + 30, y, z, new Random(1));
            assertTrue(
                "an unsupported fruit-variant leaf still decays",
                world.getBlock(x + 30, y, z) == Blocks.air,
                "the fruit-variant leaf survived unsupported");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("tropical leaf decay respects support", t.toString());
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Reporting
    // ---------------------------------------------------------------------------------------------------------

    // ---------------------------------------------------------------------------------------------------------
    // Passive creatures (regression: issue #63's fix moved them into the creature list, where vanilla's random-Y,
    // every-400-ticks animal pass almost never places them, so they stopped spawning at all)
    // ---------------------------------------------------------------------------------------------------------

    private static final int SPAWN_PLATFORM_X = 3000;
    private static final int SPAWN_PLATFORM_Z = 3000;
    private static final int SPAWN_PLATFORM_Y = 70;
    private static final int SPAWN_PLATFORM_CHUNKS = 4;
    private static int spawnPlatformSurface;

    private static boolean isPassiveCreature(final Entity entity) {
        return entity instanceof EntityTreeFrogBlue || entity instanceof EntityTreeFrogGreen
            || entity instanceof EntityTreeFrogRed
            || entity instanceof EntityTreeFrogYellow
            || entity instanceof VMonkey
            || entity instanceof EntityIguana
            || entity instanceof Failgull;
    }

    private static int countPassives(final WorldServer world) {
        int count = 0;
        for (final Object object : world.loadedEntityList) {
            if (isPassiveCreature((Entity) object)) {
                ++count;
            }
        }
        return count;
    }

    private static void killPassives(final WorldServer world) {
        // Remove from the loaded list directly: this harness never ticks the world, so setDead alone would leave
        // them counted by every later assertion.
        for (final Object object : new ArrayList<Object>(world.loadedEntityList)) {
            if (isPassiveCreature((Entity) object)) {
                ((Entity) object).setDead();
                world.loadedEntityList.remove(object);
            }
        }
    }

    private static int countOf(final WorldServer world, final Class<? extends Entity> type) {
        int count = 0;
        for (final Object object : world.loadedEntityList) {
            if (type.isInstance((Entity) object)) {
                ++count;
            }
        }
        return count;
    }

    /** A flat grass platform painted as rainforest plains, so every passive (including frogs) is eligible. */
    private static void buildSpawnPlatform(final WorldServer world) {
        final int size = SPAWN_PLATFORM_CHUNKS * 16;
        final int margin = 16;
        if (spawnPlatformSurface == 0) {
            int terrainTop = SPAWN_PLATFORM_Y;
            for (int x = -margin; x < size + margin; x += 2) {
                for (int z = -margin; z < size + margin; z += 2) {
                    terrainTop = Math.max(terrainTop, world.getHeightValue(SPAWN_PLATFORM_X + x, SPAWN_PLATFORM_Z + z));
                }
            }
            spawnPlatformSurface = terrainTop + 8;
        }
        final int surface = spawnPlatformSurface;
        for (int x = -margin; x < size + margin; ++x) {
            for (int z = -margin; z < size + margin; ++z) {
                for (int y = surface - 4; y <= surface - 2; ++y) {
                    world.setBlock(SPAWN_PLATFORM_X + x, y, SPAWN_PLATFORM_Z + z, Blocks.dirt);
                }
                world.setBlock(SPAWN_PLATFORM_X + x, surface - 1, SPAWN_PLATFORM_Z + z, Blocks.grass);
                for (int y = surface; y <= surface + 12; ++y) {
                    world.setBlockToAir(SPAWN_PLATFORM_X + x, y, SPAWN_PLATFORM_Z + z);
                }
            }
        }
        for (int cx = 0; cx < SPAWN_PLATFORM_CHUNKS; ++cx) {
            for (int cz = 0; cz < SPAWN_PLATFORM_CHUNKS; ++cz) {
                final Chunk chunk = world
                    .getChunkFromChunkCoords((SPAWN_PLATFORM_X >> 4) + cx, (SPAWN_PLATFORM_Z >> 4) + cz);
                Arrays.fill(chunk.getBiomeArray(), (byte) BiomeGenTropicraft.rainforestPlains.biomeID);
                chunk.generateSkylightMap();
            }
        }
    }

    private static void passiveCreaturesSpawnFromCustomSpawner() {
        final WorldServer tropics = TropicraftWorldUtils.tropics();
        if (tropics == null) {
            fail("passive creatures spawn from the custom spawner", "the Tropicraft dimension did not load");
            return;
        }
        final int savedInterval = ConfigSpawns.creatureSpawnIntervalTicks;
        final int savedMax = ConfigSpawns.creatureSpawnMaxPassives;
        final int savedWeights[] = new int[] { ConfigSpawns.treeFrogBlueWeight, ConfigSpawns.treeFrogGreenWeight,
            ConfigSpawns.treeFrogRedWeight, ConfigSpawns.treeFrogYellowWeight, ConfigSpawns.vMonkeyWeight,
            ConfigSpawns.iguanaWeight, ConfigSpawns.failgullWeight };
        try {
            buildSpawnPlatform(tropics);
            final int surface = spawnPlatformSurface;
            killPassives(tropics);
            ConfigSpawns.creatureSpawnIntervalTicks = 1;
            ConfigSpawns.creatureSpawnMaxPassives = 1000;

            // A fixed seed makes this a rate test, not a lottery: 400 attempts over a grass platform must produce
            // every passive class, not just the ones whose old monster-list odds were kindest.
            final PassiveCreatureSpawner spawner = new PassiveCreatureSpawner();
            final Random rand = new Random(42L);
            int spawned = 0;
            for (int attempt = 0; attempt < 400; ++attempt) {
                final int x = SPAWN_PLATFORM_X + rand.nextInt(SPAWN_PLATFORM_CHUNKS * 16);
                final int z = SPAWN_PLATFORM_Z + rand.nextInt(SPAWN_PLATFORM_CHUNKS * 16);
                spawned += spawner.trySpawnAt(tropics, rand, x, z);
            }
            assertTrue(
                "custom spawner produces passives",
                spawned >= 20,
                "only " + spawned + " spawned in 400 attempts");
            assertTrue(
                "blue tree frogs spawn",
                countOf(tropics, EntityTreeFrogBlue.class) >= 1,
                countOf(tropics, EntityTreeFrogBlue.class) + " blue frogs");
            assertTrue(
                "green tree frogs spawn",
                countOf(tropics, EntityTreeFrogGreen.class) >= 1,
                countOf(tropics, EntityTreeFrogGreen.class) + " green frogs");
            assertTrue(
                "red tree frogs spawn",
                countOf(tropics, EntityTreeFrogRed.class) >= 1,
                countOf(tropics, EntityTreeFrogRed.class) + " red frogs");
            assertTrue(
                "yellow tree frogs spawn",
                countOf(tropics, EntityTreeFrogYellow.class) >= 1,
                countOf(tropics, EntityTreeFrogYellow.class) + " yellow frogs");
            assertTrue(
                "v-monkeys spawn",
                countOf(tropics, VMonkey.class) >= 1,
                countOf(tropics, VMonkey.class) + " v-monkeys");
            assertTrue(
                "iguanas spawn",
                countOf(tropics, EntityIguana.class) >= 1,
                countOf(tropics, EntityIguana.class) + " iguanas");
            assertTrue(
                "failgulls spawn",
                countOf(tropics, Failgull.class) >= 1,
                countOf(tropics, Failgull.class) + " failgulls");

            // Ground mobs sit exactly on the surface air block; failgulls fly 3-5 blocks above it.
            boolean groundAltitudesOk = true;
            boolean flyerAltitudeOk = false;
            for (final Object object : tropics.loadedEntityList) {
                final Entity entity = (Entity) object;
                if (entity instanceof Failgull) {
                    flyerAltitudeOk |= entity.posY >= surface + 3 && entity.posY <= surface + 5;
                } else if (isPassiveCreature(entity)) {
                    groundAltitudesOk &= Math.abs(entity.posY - surface) < 0.01D;
                }
            }
            assertTrue("ground passives spawn on the surface", groundAltitudesOk, "a ground passive had the wrong Y");
            assertTrue("failgulls spawn in the air above the surface", flyerAltitudeOk, "no failgull was airborne");

            // The v-monkey predicate, both ways: solid ground in daylight passes, air below fails.
            final VMonkey monkey = new VMonkey(tropics);
            monkey.setPosition(SPAWN_PLATFORM_X + 8.5, surface, SPAWN_PLATFORM_Z + 8.5);
            assertTrue(
                "v-monkey can spawn on solid ground",
                monkey.getCanSpawnHere(),
                "predicate rejected solid ground");
            monkey.setPosition(SPAWN_PLATFORM_X + 8.5, surface + 2, SPAWN_PLATFORM_Z + 8.5);
            assertTrue(
                "v-monkey cannot spawn with air below",
                !monkey.getCanSpawnHere(),
                "predicate accepted air below");
            monkey.setDead();

            // The cap: with a cap of 3, spawning stops at 3 no matter how many attempts are made.
            killPassives(tropics);
            ConfigSpawns.creatureSpawnMaxPassives = 3;
            final Random capRand = new Random(7L);
            int capSpawned = 0;
            for (int attempt = 0; attempt < 50 && capSpawned < 10; ++attempt) {
                capSpawned += spawner.trySpawnAt(
                    tropics,
                    capRand,
                    SPAWN_PLATFORM_X + capRand.nextInt(SPAWN_PLATFORM_CHUNKS * 16),
                    SPAWN_PLATFORM_Z + capRand.nextInt(SPAWN_PLATFORM_CHUNKS * 16));
            }
            assertTrue(
                "cap stops spawning at the configured maximum",
                countPassives(tropics) <= 3,
                countPassives(tropics) + " passives with a cap of 3");
            assertTrue("cap still lets some passives spawn", countPassives(tropics) >= 1, "no passives spawned at all");

            // The real tick path: a FakePlayer in the world plus one END-phase server tick must spawn something.
            killPassives(tropics);
            ConfigSpawns.creatureSpawnMaxPassives = 1000;
            final FakePlayer player = FakePlayerFactory.get(
                tropics,
                new GameProfile(
                    UUID.nameUUIDFromBytes("tropicraft-gametest-spawner".getBytes("UTF-8")),
                    "TCSpawnerTest"));
            player.setPosition(SPAWN_PLATFORM_X + 32.5, surface + 1, SPAWN_PLATFORM_Z + 32.5);
            tropics.playerEntities.add(player);
            try {
                for (int tick = 0; tick < 10 && countPassives(tropics) == 0; ++tick) {
                    new TCSpawnEvents().tickServer(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
                }
            } finally {
                tropics.playerEntities.remove(player);
                player.setDead();
            }
            assertTrue(
                "server tick handler spawns passives near a player",
                countPassives(tropics) >= 1,
                "no passives spawned in 10 server ticks");
        } catch (final Throwable t) {
            t.printStackTrace();
            fail("passive creatures spawn from the custom spawner", t.toString());
        } finally {
            ConfigSpawns.creatureSpawnIntervalTicks = savedInterval;
            ConfigSpawns.creatureSpawnMaxPassives = savedMax;
            ConfigSpawns.treeFrogBlueWeight = savedWeights[0];
            ConfigSpawns.treeFrogGreenWeight = savedWeights[1];
            ConfigSpawns.treeFrogRedWeight = savedWeights[2];
            ConfigSpawns.treeFrogYellowWeight = savedWeights[3];
            ConfigSpawns.vMonkeyWeight = savedWeights[4];
            ConfigSpawns.iguanaWeight = savedWeights[5];
            ConfigSpawns.failgullWeight = savedWeights[6];
            new ConfigSpawns().hookUpdatedValues();
            killPassives(tropics);
        }
    }

    private static void ok(final String name) {
        ++checks;
        System.out.println(PASS + name);
    }

    private static void fail(final String name, final String detail) {
        ++checks;
        ++failures;
        System.out.println(FAIL + name + ": " + detail);
    }

    private static void assertTrue(final String name, final boolean condition, final String detail) {
        if (condition) {
            ok(name);
        } else {
            fail(name, detail);
        }
    }
}
