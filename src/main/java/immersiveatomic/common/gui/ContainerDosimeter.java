package immersiveatomic.common.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

/** Nothing in it: the game opens an interface only with a container. It carries the reading. */
public class ContainerDosimeter extends Container
{
	/** R. */
	public final double dose;

	public ContainerDosimeter(double dose)
	{
		this.dose = dose;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return true;
	}
}
