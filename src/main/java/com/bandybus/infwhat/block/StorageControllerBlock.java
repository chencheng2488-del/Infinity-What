package com.bandybus.infwhat.block;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.entity.StorageControllerTileEntity;
import com.bandybus.infwhat.container.ModGuiHandler;
import com.bandybus.infwhat.creative.ModCreativeTab;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Aggregates adjacent item/fluid generators and exposes combined legacy handlers.
 *
 * <p>1.6.4 port of the 2.3.5 StorageControllerBlock: reading the controller is generator-only;
 * chests and other mods' inventories are never inspected.</p>
 */
public class StorageControllerBlock extends BlockContainer {

    public StorageControllerBlock(int blockId, String name) {
        super(blockId, Material.iron);
        this.setUnlocalizedName(InfinityWhat.MODID + "." + name);
        this.setTextureName(InfinityWhat.MODID + ":" + name);
        this.setHardness(3.0F);
        this.setResistance(6.0F);
        this.setStepSound(Block.soundMetalFootstep);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
    }

    @Override
    public int getRenderType() {
        return 3;
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new StorageControllerTileEntity();
    }

    @Override
    public boolean onBlockActivated(World worldIn, int x, int y, int z, EntityPlayer playerIn,
                                    int side, float hitX, float hitY, float hitZ) {
        if (!worldIn.isRemote) {
            cpw.mods.fml.common.network.FMLNetworkHandler.openGui(playerIn,
                    InfinityWhat.instance, ModGuiHandler.STORAGE_CONTROLLER, worldIn, x, y, z);
        }
        return true;
    }

    /** A changed neighbor may add or remove a source; rescan on the next tick. */
    @Override
    public void onNeighborBlockChange(World worldIn, int x, int y, int z, int blockId) {
        super.onNeighborBlockChange(worldIn, x, y, z, blockId);
        if (!worldIn.isRemote) {
            TileEntity tileEntity = worldIn.getBlockTileEntity(x, y, z);
            if (tileEntity instanceof StorageControllerTileEntity) {
                ((StorageControllerTileEntity) tileEntity).markDirty();
            }
        }
    }
}
