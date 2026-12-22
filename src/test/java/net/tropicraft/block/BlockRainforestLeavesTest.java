package net.tropicraft.block;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * Regression tests for the rainforest leaves' sapling metadata.
 * <p>
 * Kapok leaves are used with mahogany logs in this version, but sapling metadata 0 is Palm. The drop metadata must
 * therefore be remapped to Mahogany (1), including when the leaves have decay bits set.
 */
public class BlockRainforestLeavesTest {

    private final BlockRainforestLeaves leaves = Mockito.mock(BlockRainforestLeaves.class, Mockito.CALLS_REAL_METHODS);

    @Test
    public void kapokLeavesDropMahoganySaplings() {
        Assert.assertEquals(1, this.leaves.damageDropped(0));
    }

    @Test
    public void decayedKapokLeavesAlsoDropMahoganySaplings() {
        Assert.assertEquals(1, this.leaves.damageDropped(4));
        Assert.assertEquals(1, this.leaves.damageDropped(8));
        Assert.assertEquals(1, this.leaves.damageDropped(12));
    }

    @Test
    public void otherRainforestLeafMetadataIsUnchanged() {
        Assert.assertEquals(1, this.leaves.damageDropped(1));
        Assert.assertEquals(2, this.leaves.damageDropped(2));
        Assert.assertEquals(3, this.leaves.damageDropped(3));
        Assert.assertEquals(2, this.leaves.damageDropped(6));
    }
}
