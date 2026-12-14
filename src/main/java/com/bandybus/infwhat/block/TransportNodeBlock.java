package com.bandybus.infwhat.block;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.container.ModGuiHandler;
import com.bandybus.infwhat.creative.ModCreativeTab;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;

/** Transport Node block: pair link, per-block channels and the node GUI. */
public class TransportNodeBlock extends BlockContainer {

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(4.0D / 16.0D, 4.0D / 16.0D,
            4.0D / 16.0D, 12.0D / 16.0D, 12.0D / 16.0D, 12.0D / 16.0D);

    public TransportNodeBlock(String name) {
        super(Material.iron);
        this.setRegistryName(InfinityWhat.MODID, name);
        this.setUnlocalizedName(InfinityWhat.MODID + "." + name);
        this.setHardness(3.0F);
        this.setResistance(6.0F);
        this.setStepSound(Block.soundTypeMetal);
        this.setHarvestLevel("pickaxe", 0);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
        this.setBlockBounds(4.0F / 16.0F, 4.0F / 16.0F, 4.0F / 16.0F,
                12.0F / 16.0F, 12.0F / 16.0F, 12.0F / 16.0F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World worldIn, BlockPos pos, IBlockState state) {
        return SHAPE;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isFullCube() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 3;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TransportNodeTileEntity();
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(worldIn, pos, state, placer, stack);
        TileEntity be = worldIn.getTileEntity(pos);
        if (!worldIn.isRemote && placer instanceof EntityPlayer
                && be instanceof TransportNodeTileEntity && worldIn instanceof WorldServer) {
            TransportNodeTileEntity node = (TransportNodeTileEntity) be;
            node.setOwner(((EntityPlayer) placer).getUniqueID());
            node.scanContainers((WorldServer) worldIn);
        }
    }

    @Override
    public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block blockIn) {
        super.onNeighborBlockChange(worldIn, pos, state, blockIn);
        TileEntity be = worldIn.getTileEntity(pos);
        if (!worldIn.isRemote && worldIn instanceof WorldServer
                && be instanceof TransportNodeTileEntity) {
            ((TransportNodeTileEntity) be).scanContainers((WorldServer) worldIn);
        }
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state,
                                    EntityPlayer playerIn, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = playerIn.getHeldItem();
        if (held != null && held.getItem() == ModItems.NODE_CONNECTOR) {
            return false;
        }
        if (!worldIn.isRemote
                && worldIn.getTileEntity(pos) instanceof TransportNodeTileEntity) {
            playerIn.openGui(InfinityWhat.instance, ModGuiHandler.TRANSPORT_NODE,
                    worldIn, pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        TileEntity be = worldIn.getTileEntity(pos);
        if (!worldIn.isRemote && be instanceof TransportNodeTileEntity) {
            ((TransportNodeTileEntity) be).unlink();
        }
        super.breakBlock(worldIn, pos, state);
    }
}
