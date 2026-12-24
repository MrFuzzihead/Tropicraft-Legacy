package net.tropicraft.block;

import java.util.Random;

import net.minecraft.block.BlockLeaves;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.tropicraft.registry.TCBlockRegistry;
import net.tropicraft.registry.TCCreativeTabRegistry;
import net.tropicraft.util.TropicraftNames;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockPalmLeaves extends BlockLeaves {

    public BlockPalmLeaves() {
        this.disableStats();
        this.setCreativeTab(TCCreativeTabRegistry.tabBlock);
    }

    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public int onBlockPlaced(final World world, final int x, final int y, final int z, final int side, final float hitX,
        final float hitY, final float hitZ, final int metadata) {
        // Leaves placed by a player are permanent. World generation bypasses this hook, so generated canopy
        // leaves stay decayable.
        return LeafDecay.persistentMetadata(metadata);
    }

    @Override
    public void beginLeavesDecay(final World world, final int x, final int y, final int z) {
        LeafDecay.requestDecay(world, x, y, z);
    }

    @Override
    public void updateTick(final World world, final int x, final int y, final int z, final Random random) {
        if (world.isRemote) {
            return;
        }
        final int metadata = world.getBlockMetadata(x, y, z);
        if (!LeafDecay.hasDecayRequest(metadata) || LeafDecay.isPersistent(metadata)) {
            return;
        }
        // Palm crowns are deliberately disconnected from the trunk: outer fronds sit up to eleven blocks away
        // in Manhattan distance and are not connected by leaves. Keep the leaf while a leaf path to a sustaining
        // block or a palm log nearby exists, and let it decay only once the supporting structure is gone.
        if (LeafDecay.hasLeafPathToSustainingBlock(world, x, y, z, LeafDecay.MAX_LEAF_PATH)
            || LeafDecay.hasMatchingLogNearby(world, x, y, z, LeafDecay.PALM_LOG_RADIUS, TCBlockRegistry.logs, 0)) {
            LeafDecay.clearDecayRequest(world, x, y, z, metadata);
            return;
        }
        LeafDecay.removeLeaf(this, world, x, y, z, metadata);
    }

    @SideOnly(Side.CLIENT)
    public int getRenderColor(final int i) {
        return 4764952;
    }

    @SideOnly(Side.CLIENT)
    public int colorMultiplier(final IBlockAccess iblockaccess, final int i, final int j, final int k) {
        return 4764952;
    }

    public String getUnlocalizedName() {
        return TropicraftNames.block(super.getUnlocalizedName());
    }

    public int quantityDropped(final Random random) {
        return (random.nextInt(20) == 0) ? 1 : 0;
    }

    public Item getItemDropped(final int metadata, final Random random, final int j) {
        return Item.getItemFromBlock(TCBlockRegistry.saplings);
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(final int var1, final int var2) {
        return this.blockIcon;
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(final IIconRegister register) {
        this.blockIcon = register.registerIcon("tropicraft:leafPalm");
    }

    public String[] func_150125_e() {
        return new String[] { "palm" };
    }
}
