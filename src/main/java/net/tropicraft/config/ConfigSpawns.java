package net.tropicraft.config;

import net.tropicraft.world.biomes.BiomeGenTropicraft;

import modconfig.ConfigComment;
import modconfig.IConfigCategory;

/**
 * Spawn weights and group sizes for every Tropics mob (issue #63).
 * <p>
 * Each mob has three values: a {@code Weight} (relative chance of being picked when a spawn roll happens;
 * higher is more common, 0 disables that mob), and a {@code MinGroup} / {@code MaxGroup} range for how many
 * spawn together. The defaults are the toned-down values from the issue #63 fix. Changes apply to spawns
 * immediately: {@link #hookUpdatedValues()} rebuilds the biome spawn lists, so no restart is needed.
 */
public class ConfigSpawns implements IConfigCategory {

    @ConfigComment({ "Spawn weight for blue tree frogs (rainforest biomes). Higher is more common; 0 disables." })
    public static int treeFrogBlueWeight;
    public static int treeFrogBlueMinGroup;
    public static int treeFrogBlueMaxGroup;

    @ConfigComment({ "Spawn weight for green tree frogs (rainforest biomes). Higher is more common; 0 disables." })
    public static int treeFrogGreenWeight;
    public static int treeFrogGreenMinGroup;
    public static int treeFrogGreenMaxGroup;

    @ConfigComment({ "Spawn weight for red tree frogs (rainforest biomes). Higher is more common; 0 disables." })
    public static int treeFrogRedWeight;
    public static int treeFrogRedMinGroup;
    public static int treeFrogRedMaxGroup;

    @ConfigComment({ "Spawn weight for yellow tree frogs (rainforest biomes). Higher is more common; 0 disables." })
    public static int treeFrogYellowWeight;
    public static int treeFrogYellowMinGroup;
    public static int treeFrogYellowMaxGroup;

    @ConfigComment({ "Spawn weight for v-monkeys. Higher is more common; 0 disables." })
    public static int vMonkeyWeight;
    public static int vMonkeyMinGroup;
    public static int vMonkeyMaxGroup;

    @ConfigComment({ "Spawn weight for iguanas. Higher is more common; 0 disables." })
    public static int iguanaWeight;
    public static int iguanaMinGroup;
    public static int iguanaMaxGroup;

    @ConfigComment({ "Spawn weight for failgulls. Higher is more common; 0 disables." })
    public static int failgullWeight;
    public static int failgullMinGroup;
    public static int failgullMaxGroup;

    @ConfigComment({ "Spawn weight for tropi creepers. Higher is more common; 0 disables." })
    public static int tropiCreeperWeight;
    public static int tropiCreeperMinGroup;
    public static int tropiCreeperMaxGroup;

    @ConfigComment({ "Spawn weight for Eastern Island Heads (the mob). Higher is more common; 0 disables." })
    public static int eihWeight;
    public static int eihMinGroup;
    public static int eihMaxGroup;

    @ConfigComment({ "Spawn weight for tropi skeletons. Higher is more common; 0 disables." })
    public static int tropiSkeletonWeight;
    public static int tropiSkeletonMinGroup;
    public static int tropiSkeletonMaxGroup;

    @ConfigComment({ "Spawn weight for ashen hunters. Higher is more common; 0 disables." })
    public static int ashenHunterWeight;
    public static int ashenHunterMinGroup;
    public static int ashenHunterMaxGroup;

    @ConfigComment({ "Spawn weight for adult spiders. Higher is more common; 0 disables." })
    public static int spiderAdultWeight;
    public static int spiderAdultMinGroup;
    public static int spiderAdultMaxGroup;

    @ConfigComment({ "Spawn weight for tropical fish. Higher is more common; 0 disables." })
    public static int tropicalFishWeight;
    public static int tropicalFishMinGroup;
    public static int tropicalFishMaxGroup;

    @ConfigComment({ "Spawn weight for eagle rays. Higher is more common; 0 disables." })
    public static int eagleRayWeight;
    public static int eagleRayMinGroup;
    public static int eagleRayMaxGroup;

    @ConfigComment({ "Spawn weight for sea turtles. Higher is more common; 0 disables." })
    public static int seaTurtleWeight;
    public static int seaTurtleMinGroup;
    public static int seaTurtleMaxGroup;

    @ConfigComment({ "Spawn weight for seahorses. Higher is more common; 0 disables." })
    public static int seahorseWeight;
    public static int seahorseMinGroup;
    public static int seahorseMaxGroup;

    @ConfigComment({ "Spawn weight for marlins. Higher is more common; 0 disables." })
    public static int marlinWeight;
    public static int marlinMinGroup;
    public static int marlinMaxGroup;

    @ConfigComment({ "Spawn weight for man o' wars. Higher is more common; 0 disables." })
    public static int manOWarWeight;
    public static int manOWarMinGroup;
    public static int manOWarMaxGroup;

    @ConfigComment({ "Spawn weight for starfish. Higher is more common; 0 disables." })
    public static int starfishWeight;
    public static int starfishMinGroup;
    public static int starfishMaxGroup;

    @ConfigComment({ "Spawn weight for sea urchins. Higher is more common; 0 disables." })
    public static int seaUrchinWeight;
    public static int seaUrchinMinGroup;
    public static int seaUrchinMaxGroup;

    /**
     * How often (in ticks, 20 per second) the custom passive spawner attempts a spawn near each player. 0 disables it.
     */
    @ConfigComment({
        "How often the custom passive spawner attempts a spawn near each player, in ticks (20 per second). 0 disables the custom spawner." })
    public static int creatureSpawnIntervalTicks;
    /**
     * Maximum number of passive Tropics mobs loaded at once before the custom spawner stops spawning. 0 disables it.
     */
    public static int creatureSpawnMaxPassives;

    public String getConfigFileName() {
        return "Tropicraft_Spawns";
    }

    public String getCategory() {
        return "Tropicraft Spawn Config";
    }

    public void hookUpdatedValues() {
        BiomeGenTropicraft.refreshAllSpawnLists();
    }

    static {
        ConfigSpawns.creatureSpawnIntervalTicks = 100;
        ConfigSpawns.creatureSpawnMaxPassives = 24;
        ConfigSpawns.treeFrogBlueWeight = 10;
        ConfigSpawns.treeFrogBlueMinGroup = 1;
        ConfigSpawns.treeFrogBlueMaxGroup = 2;
        ConfigSpawns.treeFrogGreenWeight = 10;
        ConfigSpawns.treeFrogGreenMinGroup = 1;
        ConfigSpawns.treeFrogGreenMaxGroup = 2;
        ConfigSpawns.treeFrogRedWeight = 10;
        ConfigSpawns.treeFrogRedMinGroup = 1;
        ConfigSpawns.treeFrogRedMaxGroup = 2;
        ConfigSpawns.treeFrogYellowWeight = 10;
        ConfigSpawns.treeFrogYellowMinGroup = 1;
        ConfigSpawns.treeFrogYellowMaxGroup = 2;
        ConfigSpawns.vMonkeyWeight = 10;
        ConfigSpawns.vMonkeyMinGroup = 1;
        ConfigSpawns.vMonkeyMaxGroup = 2;
        ConfigSpawns.iguanaWeight = 10;
        ConfigSpawns.iguanaMinGroup = 1;
        ConfigSpawns.iguanaMaxGroup = 1;
        ConfigSpawns.failgullWeight = 10;
        ConfigSpawns.failgullMinGroup = 2;
        ConfigSpawns.failgullMaxGroup = 4;
        ConfigSpawns.tropiCreeperWeight = 2;
        ConfigSpawns.tropiCreeperMinGroup = 1;
        ConfigSpawns.tropiCreeperMaxGroup = 2;
        ConfigSpawns.eihWeight = 10;
        ConfigSpawns.eihMinGroup = 1;
        ConfigSpawns.eihMaxGroup = 1;
        ConfigSpawns.tropiSkeletonWeight = 15;
        ConfigSpawns.tropiSkeletonMinGroup = 1;
        ConfigSpawns.tropiSkeletonMaxGroup = 4;
        ConfigSpawns.ashenHunterWeight = 2;
        ConfigSpawns.ashenHunterMinGroup = 3;
        ConfigSpawns.ashenHunterMaxGroup = 12;
        ConfigSpawns.spiderAdultWeight = 25;
        ConfigSpawns.spiderAdultMinGroup = 1;
        ConfigSpawns.spiderAdultMaxGroup = 2;
        ConfigSpawns.tropicalFishWeight = 10;
        ConfigSpawns.tropicalFishMinGroup = 1;
        ConfigSpawns.tropicalFishMaxGroup = 12;
        ConfigSpawns.eagleRayWeight = 6;
        ConfigSpawns.eagleRayMinGroup = 1;
        ConfigSpawns.eagleRayMaxGroup = 3;
        ConfigSpawns.seaTurtleWeight = 6;
        ConfigSpawns.seaTurtleMinGroup = 1;
        ConfigSpawns.seaTurtleMaxGroup = 3;
        ConfigSpawns.seahorseWeight = 6;
        ConfigSpawns.seahorseMinGroup = 1;
        ConfigSpawns.seahorseMaxGroup = 3;
        ConfigSpawns.marlinWeight = 10;
        ConfigSpawns.marlinMinGroup = 1;
        ConfigSpawns.marlinMaxGroup = 3;
        ConfigSpawns.manOWarWeight = 4;
        ConfigSpawns.manOWarMinGroup = 1;
        ConfigSpawns.manOWarMaxGroup = 2;
        ConfigSpawns.starfishWeight = 4;
        ConfigSpawns.starfishMinGroup = 1;
        ConfigSpawns.starfishMaxGroup = 4;
        ConfigSpawns.seaUrchinWeight = 4;
        ConfigSpawns.seaUrchinMinGroup = 1;
        ConfigSpawns.seaUrchinMaxGroup = 4;
    }
}
