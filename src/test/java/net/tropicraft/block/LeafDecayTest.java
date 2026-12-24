package net.tropicraft.block;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

public class LeafDecayTest {

    @Test
    public void persistentMetadataPreservesVariantAndSetsPersistentBit() {
        Assert.assertEquals(4, LeafDecay.persistentMetadata(0));
        Assert.assertEquals(5, LeafDecay.persistentMetadata(1));
        Assert.assertEquals(6, LeafDecay.persistentMetadata(2));
        Assert.assertEquals(7, LeafDecay.persistentMetadata(3));
        // A stray decay request must not survive a player placement.
        Assert.assertEquals(4, LeafDecay.persistentMetadata(8));
        Assert.assertEquals(5, LeafDecay.persistentMetadata(9));
    }

    @Test
    public void bitPredicates() {
        Assert.assertTrue(LeafDecay.isPersistent(4));
        Assert.assertTrue(LeafDecay.isPersistent(7));
        Assert.assertFalse(LeafDecay.isPersistent(3));
        Assert.assertTrue(LeafDecay.hasDecayRequest(8));
        Assert.assertTrue(LeafDecay.hasDecayRequest(12));
        Assert.assertFalse(LeafDecay.hasDecayRequest(4));
    }

    @Test
    public void playerPlacedLeavesArePersistent() {
        final BlockPalmLeaves palm = Mockito.mock(BlockPalmLeaves.class, Mockito.CALLS_REAL_METHODS);
        Assert.assertEquals(4, palm.onBlockPlaced(null, 0, 0, 0, 1, 0.5f, 0.5f, 0.5f, 0));

        final BlockRainforestLeaves rainforest = Mockito.mock(BlockRainforestLeaves.class, Mockito.CALLS_REAL_METHODS);
        Assert.assertEquals(6, rainforest.onBlockPlaced(null, 0, 0, 0, 1, 0.5f, 0.5f, 0.5f, 2));
        Assert.assertEquals(4, rainforest.onBlockPlaced(null, 0, 0, 0, 1, 0.5f, 0.5f, 0.5f, 8));

        final BlockFruitLeaves fruit = Mockito.mock(BlockFruitLeaves.class, Mockito.CALLS_REAL_METHODS);
        Assert.assertEquals(7, fruit.onBlockPlaced(null, 0, 0, 0, 1, 0.5f, 0.5f, 0.5f, 3));
    }

    @Test
    public void requestDecayMarksNonPersistentLeavesOnlyOnce() {
        final World world = Mockito.mock(World.class);
        Mockito.when(world.getBlockMetadata(10, 64, 10))
            .thenReturn(1);
        LeafDecay.requestDecay(world, 10, 64, 10);
        Mockito.verify(world)
            .setBlockMetadataWithNotify(10, 64, 10, 9, 4);

        final World persistent = Mockito.mock(World.class);
        Mockito.when(persistent.getBlockMetadata(10, 64, 10))
            .thenReturn(5);
        LeafDecay.requestDecay(persistent, 10, 64, 10);
        Mockito.verify(persistent, Mockito.never())
            .setBlockMetadataWithNotify(
                Mockito.anyInt(),
                Mockito.anyInt(),
                Mockito.anyInt(),
                Mockito.anyInt(),
                Mockito.anyInt());

        final World alreadyRequested = Mockito.mock(World.class);
        Mockito.when(alreadyRequested.getBlockMetadata(10, 64, 10))
            .thenReturn(9);
        LeafDecay.requestDecay(alreadyRequested, 10, 64, 10);
        Mockito.verify(alreadyRequested, Mockito.never())
            .setBlockMetadataWithNotify(
                Mockito.anyInt(),
                Mockito.anyInt(),
                Mockito.anyInt(),
                Mockito.anyInt(),
                Mockito.anyInt());
    }

    @Test
    public void clearDecayRequestClearsOnlyTheDecayBit() {
        final World world = Mockito.mock(World.class);
        LeafDecay.clearDecayRequest(world, 10, 64, 10, 9);
        Mockito.verify(world)
            .setBlockMetadataWithNotify(10, 64, 10, 1, 4);
    }

    @Test
    public void removeLeafDropsAndClearsTheBlock() {
        final Block leaf = Mockito.mock(Block.class);
        final World world = Mockito.mock(World.class);
        LeafDecay.removeLeaf(leaf, world, 10, 64, 10, 9);
        Mockito.verify(leaf)
            .dropBlockAsItem(world, 10, 64, 10, 9, 0);
        Mockito.verify(world)
            .setBlockToAir(10, 64, 10);
    }

    @Test
    public void leafPathReachesWoodBeyondVanillaRange() {
        final Block leafBlock = Mockito.mock(Block.class);
        final Block logBlock = Mockito.mock(Block.class);
        Mockito.when(
            leafBlock.isLeaves(Mockito.any(IBlockAccess.class), Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(true);
        Mockito
            .when(
                logBlock.canSustainLeaves(
                    Mockito.any(IBlockAccess.class),
                    Mockito.anyInt(),
                    Mockito.anyInt(),
                    Mockito.anyInt()))
            .thenReturn(true);

        final IBlockAccess world = Mockito.mock(IBlockAccess.class);
        // Generic fallback first: the most recently registered matching stub wins in Mockito.
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(Mockito.mock(Block.class));
        for (int x = 1; x <= 10; ++x) {
            Mockito.when(world.getBlock(x, 64, 10))
                .thenReturn(leafBlock);
        }
        Mockito.when(world.getBlock(0, 64, 10))
            .thenReturn(logBlock);

        // Ten leaf steps to the log: beyond vanilla's four, within the tropical allowance.
        Assert.assertTrue(LeafDecay.hasLeafPathToSustainingBlock(world, 10, 64, 10, LeafDecay.MAX_LEAF_PATH));
        Assert.assertFalse(LeafDecay.hasLeafPathToSustainingBlock(world, 10, 64, 10, 4));
    }

    @Test
    public void leafPathFailsWithoutWood() {
        final Block leafBlock = Mockito.mock(Block.class);
        Mockito.when(
            leafBlock.isLeaves(Mockito.any(IBlockAccess.class), Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(true);

        final IBlockAccess world = Mockito.mock(IBlockAccess.class);
        Mockito.when(world.getBlock(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt()))
            .thenReturn(leafBlock);

        Assert.assertFalse(LeafDecay.hasLeafPathToSustainingBlock(world, 10, 64, 10, LeafDecay.MAX_LEAF_PATH));
    }

    @Test
    public void palmLogNearbyUsesManhattanRadiusAndVariant() {
        final Block logBlock = Mockito.mock(Block.class);
        final IBlockAccess world = Mockito.mock(IBlockAccess.class);
        // Palm log exactly at the radius limit: dx=7, dy=1, dz=4 -> Manhattan 12.
        Mockito.when(world.getBlock(17, 65, 14))
            .thenReturn(logBlock);
        Mockito.when(world.getBlockMetadata(17, 65, 14))
            .thenReturn(0);
        Assert.assertTrue(LeafDecay.hasMatchingLogNearby(world, 10, 64, 10, LeafDecay.PALM_LOG_RADIUS, logBlock, 0));

        // One block further out (Manhattan 13) is outside the radius.
        final IBlockAccess far = Mockito.mock(IBlockAccess.class);
        Mockito.when(far.getBlock(17, 65, 15))
            .thenReturn(logBlock);
        Assert.assertFalse(LeafDecay.hasMatchingLogNearby(far, 10, 64, 10, LeafDecay.PALM_LOG_RADIUS, logBlock, 0));

        // A mahogany log (low bit 1) does not support palm leaves.
        final IBlockAccess mahogany = Mockito.mock(IBlockAccess.class);
        Mockito.when(mahogany.getBlock(17, 65, 14))
            .thenReturn(logBlock);
        Mockito.when(mahogany.getBlockMetadata(17, 65, 14))
            .thenReturn(1);
        Assert
            .assertFalse(LeafDecay.hasMatchingLogNearby(mahogany, 10, 64, 10, LeafDecay.PALM_LOG_RADIUS, logBlock, 0));
    }

    @Test
    public void notifyLeavesNearSkipsUnloadedChunks() {
        final World world = Mockito.mock(World.class);
        Mockito
            .when(
                world.checkChunksExist(
                    Mockito.anyInt(),
                    Mockito.anyInt(),
                    Mockito.anyInt(),
                    Mockito.anyInt(),
                    Mockito.anyInt(),
                    Mockito.anyInt()))
            .thenReturn(false);
        LeafDecay.notifyLeavesNear(world, 10, 64, 10, 12, Mockito.mock(Block.class));
        Mockito.verify(world, Mockito.never())
            .getBlock(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt());
    }
}
