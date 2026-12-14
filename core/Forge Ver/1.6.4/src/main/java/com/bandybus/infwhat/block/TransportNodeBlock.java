package com.bandybus.infwhat.block;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.container.ModGuiHandler;
import com.bandybus.infwhat.creative.ModCreativeTab;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.transport.PlayerIds;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Transport Node block: pair link, per-block channels and the node GUI. */
public class TransportNodeBlock extends BlockContainer {

    private static final AxisAlignedBB SHAPE = AxisAlignedBB.getBoundingBox(0.25D, 0.25D, 0.25D,
            0.75D, 0.75D, 0.75D);

    public TransportNodeBlock(int blockId, String name) {
        super(blockId, Material.iron);
        this.setUnlocalizedName(InfinityWhat.MODID + "." + name);
        this.setTextureName(InfinityWhat.MODID + ":" + name);
        this.setHardness(3.0F);
        this.setResistance(6.0F);
        this.setStepSound(Block.soundMetalFootstep);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
        this.setBlockBounds(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World worldIn, int x, int y, int z) {
        return SHAPE;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 3;
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new TransportNodeTileEntity();
    }

    @Override
    public void onBlockPlacedBy(World worldIn, int x, int y, int z, EntityLivingBase placer,
                                ItemStack stack) {
        super.onBlockPlacedBy(worldIn, x, y, z, placer, stack);
        TileEntity be = worldIn.getBlockTileEntity(x, y, z);
        if (!worldIn.isRemote && placer instanceof EntityPlayer
                && be instanceof TransportNodeTileEntity) {
            TransportNodeTileEntity node = (TransportNodeTileEntity) be;
            node.setOwner(PlayerIds.of((EntityPlayer) placer));
            node.scanContainers((WorldServer) worldIn);
        }
    }

    @Override
    public void onNeighborBlockChange(World worldIn, int x, int y, int z, int blockId) {
        super.onNeighborBlockChange(worldIn, x, y, z, blockId);
        TileEntity be = worldIn.getBlockTileEntity(x, y, z);
        if (!worldIn.isRemote && be instanceof TransportNodeTileEntity) {
            ((TransportNodeTileEntity) be).scanContainers((WorldServer) worldIn);
        }
    }

    @Override
    public boolean onBlockActivated(World worldIn, int x, int y, int z, EntityPlayer playerIn,
                                    int side, float hitX, float hitY, float hitZ) {
        ItemStack held = playerIn.getHeldItem();
        if (held != null && held.getItem() == ModItems.NODE_CONNECTOR) {
            return false;
        }
        if (!worldIn.isRemote
                && worldIn.getBlockTileEntity(x, y, z) instanceof TransportNodeTileEntity) {
            cpw.mods.fml.common.network.FMLNetworkHandler.openGui(playerIn,
                    InfinityWhat.instance, ModGuiHandler.TRANSPORT_NODE, worldIn, x, y, z);
        }
        return true;
    }

    @Override
    public void breakBlock(World worldIn, int x, int y, int z, int blockId, int meta) {
        TileEntity be = worldIn.getBlockTileEntity(x, y, z);
        if (!worldIn.isRemote && be instanceof TransportNodeTileEntity) {
            ((TransportNodeTileEntity) be).unlink();
        }
        super.breakBlock(worldIn, x, y, z, blockId, meta);
    }
}
