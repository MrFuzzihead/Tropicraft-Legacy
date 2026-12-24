package net.tropicraft.entity.hostile;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockGrass;
import net.minecraft.block.BlockStone;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.tropicraft.entity.passive.EntityTreeFrogGreen;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * Covers the issue #63 frog fixes: leaps no longer retrigger every other tick, frogs no longer take fall damage
 * from their own leaps, and moving them into the creature list did not make them spawn on peaceful.
 */
public class EntityTreeFrogTest {

    /**
     * A mock world the entity constructor can survive: {@code Entity.<init>} reads the {@code provider} final
     * field, which a plain mock leaves null, so it has to be injected by reflection.
     */
    private static World mockWorld(final EnumDifficulty difficulty) throws Exception {
        final World world = Mockito.mock(World.class);
        world.difficultySetting = difficulty;
        final WorldProvider provider = Mockito.mock(WorldProvider.class);
        provider.dimensionId = -127;
        final Field providerField = World.class.getField("provider");
        providerField.setAccessible(true);
        providerField.set(world, provider);
        return world;
    }

    @Test
    public void jumpDelayNeverFallsBelowTheMinimum() {
        final Random rand = new Random(42L);
        boolean sawAboveMinimum = false;
        for (int i = 0; i < 1000; ++i) {
            final int delay = EntityTreeFrog.rollJumpDelay(rand);
            Assert.assertTrue("Jump delay must be at least the minimum", delay >= EntityTreeFrog.MIN_JUMP_DELAY);
            Assert.assertTrue("Jump delay must not exceed the maximum", delay <= EntityTreeFrog.MAX_JUMP_DELAY);
            sawAboveMinimum |= delay > EntityTreeFrog.MIN_JUMP_DELAY;
        }
        Assert.assertTrue("Jump delay should vary, not be stuck on the minimum", sawAboveMinimum);
    }

    @Test
    public void fallDamageIsSwallowed() throws Exception {
        // The override must live on EntityTreeFrog itself, not be inherited from EntityLivingBase.
        Assert.assertNotNull(EntityTreeFrog.class.getDeclaredMethod("fall", float.class));

        final EntityTreeFrogGreen frog = new EntityTreeFrogGreen(mockWorld(EnumDifficulty.NORMAL));
        final float healthBefore = frog.getHealth();
        frog.fall(10.0f);
        Assert.assertEquals(healthBefore, frog.getHealth(), 0.001f);
    }

    @Test
    public void frogsDoNotSpawnOnPeaceful() throws Exception {
        final EntityTreeFrogGreen frog = new EntityTreeFrogGreen(mockWorld(EnumDifficulty.PEACEFUL));
        Assert.assertFalse(frog.getCanSpawnHere());
    }

    /**
     * {@code Blocks.grass} is read from Forge's block registry, which is empty in a headless test JVM, so it is
     * null and {@code getBlock(...) == Blocks.grass} would pass vacuously. Install a real block into the field so
     * the identity check in {@code EntityAnimal.getCanSpawnHere} is actually exercised.
     */
    private static BlockGrass installGrassBlock() throws Exception {
        final BlockGrass grass = Mockito.mock(BlockGrass.class);
        final Field field = Blocks.class.getField("grass");
        field.setAccessible(true);
        // Static final fields refuse a plain set(); clear the FINAL modifier first (Java 8 reflection idiom).
        final Field modifiers = Field.class.getDeclaredField("modifiers");
        modifiers.setAccessible(true);
        modifiers.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        field.set(null, grass);
        return grass;
    }

    private static void stubPermissiveWorld(final World world, final Block blockBelow) {
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(blockBelow);
        Mockito.when(world.getFullBlockLightValue(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(15);
        Mockito.when(world.checkNoEntityCollision(Mockito.any()))
            .thenReturn(true);
        Mockito.when(world.getCollidingBoundingBoxes(Mockito.any(), Mockito.any()))
            .thenReturn(new ArrayList<AxisAlignedBB>());
        Mockito.when(world.isAnyLiquid(Mockito.any()))
            .thenReturn(false);
    }

    @Test
    public void frogsSpawnOnNormalDifficultyOnGrassInDaylight() throws Exception {
        final World world = mockWorld(EnumDifficulty.NORMAL);
        stubPermissiveWorld(world, installGrassBlock());
        final EntityTreeFrogGreen frog = new EntityTreeFrogGreen(world);
        Assert.assertTrue(frog.getCanSpawnHere());
    }

    @Test
    public void frogsDoNotSpawnOffGrass() throws Exception {
        installGrassBlock();
        final World world = mockWorld(EnumDifficulty.NORMAL);
        stubPermissiveWorld(world, Mockito.mock(BlockStone.class));

        final EntityTreeFrogGreen frog = new EntityTreeFrogGreen(world);
        Assert.assertFalse(frog.getCanSpawnHere());
    }
}
