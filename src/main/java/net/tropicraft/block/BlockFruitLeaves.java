package net.tropicraft.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.BlockLeaves;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.tropicraft.registry.TCBlockRegistry;
import net.tropicraft.registry.TCCreativeTabRegistry;
import net.tropicraft.registry.TCItemRegistry;
import net.tropicraft.util.TropicraftNames;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockFruitLeaves extends BlockLeaves {

    public static final String[][] imageNames;
    public static final String[] treeNames;
    @SideOnly(Side.CLIENT)
    protected IIcon[][] icons;

    public BlockFruitLeaves() {
        this.disableStats();
        this.setCreativeTab(TCCreativeTabRegistry.tabBlock);
        if (FMLCommonHandler.instance()
            .getEffectiveSide() == Side.CLIENT) {
            this.icons = new IIcon[2][];
        }
    }

    @Override
    public int onBlockPlaced(final World world, final int x, final int y, final int z, final int side, final float hitX,
        final float hitY, final float hitZ, final int metadata) {
        // Leaves placed by a player are permanent. World generation bypasses this hook, so generated fruit-tree
        // leaves keep vanilla decay.
        return LeafDecay.persistentMetadata(metadata);
    }

    @Override
    public void beginLeavesDecay(final World world, final int x, final int y, final int z) {
        LeafDecay.requestDecay(world, x, y, z);
    }

    public void dropBlockAsItemWithChance(final World par1World, final int x, final int y, final int z, final int meta,
        final float par6, final int par7) {
        if (!par1World.isRemote && par1World.rand.nextInt(3) == 0) {
            final Item item = this.getItemDropped(meta, par1World.rand, par7);
            if (item == Item.getItemFromBlock(TCBlockRegistry.saplings)) {
                super.dropBlockAsItem(par1World, x, y, z, new ItemStack(item, 1, this.damageDropped(meta) + 2));
            } else {
                super.dropBlockAsItem(par1World, x, y, z, new ItemStack(item, 1, this.damageDropped(meta)));
            }
        }
    }

    public int damageDropped(final int meta) {
        return meta & 0x3;
    }

    public String getUnlocalizedName() {
        return TropicraftNames.block(super.getUnlocalizedName());
    }

    public boolean isOpaqueCube() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    public int getRenderColor(final int p_149741_1_) {
        return 16777215;
    }

    @SideOnly(Side.CLIENT)
    public int colorMultiplier(final IBlockAccess p_149720_1_, final int p_149720_2_, final int p_149720_3_,
        final int p_149720_4_) {
        return 16777215;
    }

    @SideOnly(Side.CLIENT)
    public void getSubBlocks(final Item item, final CreativeTabs tab, final List list) {
        list.add(new ItemStack(item, 1, 0));
        list.add(new ItemStack(item, 1, 1));
        list.add(new ItemStack(item, 1, 2));
        list.add(new ItemStack(item, 1, 3));
    }

    public int quantityDropped(final Random random) {
        return (random.nextInt(3) == 0) ? 1 : 0;
    }

    public Item getItemDropped(final int metadata, final Random random, final int j) {
        final int treeType = metadata & 0x3;
        if (random.nextFloat() >= 0.8f) {
            return Item.getItemFromBlock(TCBlockRegistry.saplings);
        }
        if (treeType == 0) {
            return TCItemRegistry.grapefruit;
        }
        if (treeType == 1) {
            return TCItemRegistry.lemon;
        }
        if (treeType == 2) {
            return TCItemRegistry.lime;
        }
        return TCItemRegistry.orange;
    }

    public IIcon getIcon(final int var1, final int meta) {
        return ((meta & 0x3) == 0x1) ? this.icons[this.field_150127_b][1]
            : (((meta & 0x3) == 0x3) ? this.icons[this.field_150127_b][3]
                : (((meta & 0x3) == 0x2) ? this.icons[this.field_150127_b][2] : this.icons[this.field_150127_b][0]));
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(final IIconRegister iconRegister) {
        for (int i = 0; i < BlockFruitLeaves.imageNames.length; ++i) {
            this.icons[i] = new IIcon[BlockFruitLeaves.imageNames[i].length];
            for (int j = 0; j < BlockFruitLeaves.imageNames[i].length; ++j) {
                this.icons[i][j] = iconRegister.registerIcon("tropicraft:" + BlockFruitLeaves.imageNames[i][j]);
            }
        }
    }

    public String[] func_150125_e() {
        return BlockFruitLeaves.treeNames;
    }

    static {
        imageNames = new String[][] { { "leafGrapefruit", "leafLemon", "leafLime", "leafOrange" },
            { "leafGrapefruitFast", "leafLemonFast", "leafLimeFast", "leafOrangeFast" } };
        treeNames = new String[] { "grapefruit", "lemon", "lime", "orange" };
    }
}
