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
import net.tropicraft.registry.TCBlockRegistry;
import net.tropicraft.registry.TCCreativeTabRegistry;
import net.tropicraft.util.TropicraftNames;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockRainforestLeaves extends BlockLeaves {

    public static final String[][] imageNames;
    public static final String[] treeNames;
    @SideOnly(Side.CLIENT)
    protected IIcon[][] icons;

    public BlockRainforestLeaves() {
        this.disableStats();
        this.setCreativeTab(TCCreativeTabRegistry.tabBlock);
        if (FMLCommonHandler.instance()
            .getEffectiveSide() == Side.CLIENT) {
            this.icons = new IIcon[2][];
        }
    }

    public int damageDropped(final int meta) {
        final int type = meta & 0x3;
        // Kapok leaves belong to the mahogany tree family. Sapling metadata 0 is Palm, so remap them to Mahogany.
        return type == 0 ? 1 : type;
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
    }

    /*
     * The Server only annotation made the leaves drop birch saplings in offline worlds.
     * So I disabled it.
     */
    @Override
    // @SideOnly(Side.SERVER)
    public Item getItemDropped(final int metadata, final Random random, final int j) {
        return Item.getItemFromBlock(TCBlockRegistry.saplings);
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(final int id, final int meta) {
        if ((meta & 0x3) == 0x2) {
            return this.icons[this.field_150127_b][2];
        }
        if ((meta & 0x3) == 0x1) {
            return this.icons[this.field_150127_b][1];
        }
        return this.icons[this.field_150127_b][0];
    }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(final IIconRegister iconRegister) {
        this.icons = new IIcon[2][BlockRainforestLeaves.treeNames.length];
        for (int i = 0; i < 2; ++i) {
            for (int j = 0; j < BlockRainforestLeaves.treeNames.length; ++j) {
                this.icons[i][j] = iconRegister.registerIcon("tropicraft:" + BlockRainforestLeaves.imageNames[j][i]);
            }
        }
    }

    public String[] func_150125_e() {
        return BlockRainforestLeaves.treeNames;
    }

    static {
        // Column 0 is the fancy-graphics icon, column 1 the fast one (vanilla BlockLeaves). Kapok has no
        // leafKapokFast texture, so it reuses leafKapok for both; Mahogany used to take leafKapok for both of its
        // slots, which is why it looked like Kapok unless fast graphics was on.
        imageNames = new String[][] { { "leafKapok", "leafKapok" }, { "leafMahogany", "leafMahoganyFast" },
            { "leafFruit", "leafFruitFast" } };
        treeNames = new String[] { "kapok", "mahogany", "fruit" };
    }
}
