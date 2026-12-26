package immersiveatomic.common.gui;

import immersiveatomic.common.block.TileTestSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

/** The test source's: no slots, only the chosen strength, which goes to the server as a button. */
public class ContainerTestSource extends Container
{
	public final TileTestSource tile;

	public ContainerTestSource(TileTestSource tile)
	{
		this.tile = tile;
	}

	@Override
	public boolean enchantItem(EntityPlayer player, int id)
	{
		tile.choose(id);
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return !tile.isInvalid() && player.getDistanceSqToCenter(tile.getPos()) <= 64;
	}
}
