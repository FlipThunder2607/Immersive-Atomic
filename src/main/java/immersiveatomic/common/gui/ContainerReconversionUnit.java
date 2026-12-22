package immersiveatomic.common.gui;

import immersiveatomic.common.block.TileReconversionUnit;
import immersiveatomic.common.block.TileMachinePart;
import java.util.Arrays;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** The Reconversion Unit's console (06/12/2026), 176 x 240: the drums' slot, the product's, the two modules', our inventory; the fluids by pipe only. */
public class ContainerReconversionUnit extends Container
{
	public static final int WIDTH = 176, HEIGHT = 240, INV_X = 8, INV_Y = 158, DRUM_X = 67, PRODUCT_X = 150, SLOT_Y = 123, ARM_X = 88, FEEDER_X = 128, MODULE_Y = 99, MACHINE_SLOTS = TileReconversionUnit.SLOTS;
	/** The keys' messages, in the console's order. */
	static final int RUN = 0, RUN_CABIN = 1, SWAP = 2, EJECT = 3;

	final TileReconversionUnit tile;
	/** Client: the master's values (TileReconversionUnit.guiValues). Server: what was last sent. */
	final int[] values;

	public ContainerReconversionUnit(InventoryPlayer playerInv, TileReconversionUnit tile)
	{
		this.tile = tile;
		values = tile.guiValues();
		if(!tile.getWorld().isRemote)
			Arrays.fill(values, -1);
		addSlotToContainer(new SlotItemHandler(tile.inventory, TileReconversionUnit.SLOT_DRUM, DRUM_X, SLOT_Y));
		addSlotToContainer(new SlotItemHandler(tile.inventory, TileReconversionUnit.SLOT_PRODUCT, PRODUCT_X, SLOT_Y));
		addSlotToContainer(new SlotItemHandler(tile.inventory, TileReconversionUnit.SLOT_ARM, ARM_X, MODULE_Y));
		addSlotToContainer(new SlotItemHandler(tile.inventory, TileReconversionUnit.SLOT_FEEDER, FEEDER_X, MODULE_Y));
		for(int i = 0; i < 3; i++)
			for(int j = 0; j < 9; j++)
				addSlotToContainer(new Slot(playerInv, j + i * 9 + 9, INV_X + j * 18, INV_Y + i * 18));
		for(int i = 0; i < 9; i++)
			addSlotToContainer(new Slot(playerInv, i, INV_X + i * 18, INV_Y + 58));
	}

	/** Hexafluoride, steam, hydrogen, hydrofluoric acid (mB). */
	public int tank(int i)
	{
		return values[i == 0 ? 0 : i + 1];
	}

	/** The hexafluoride's grade, or -1. */
	public int tankGrade()
	{
		return values[1] - 1;
	}

	public int energy()
	{
		return values[5] | values[6] << 15;
	}

	/** The batch's progress, 0..1. */
	public float progress()
	{
		return values[7] / 1000F;
	}

	/** The reactors' state. */
	public int state()
	{
		return values[8];
	}

	public int selected()
	{
		return values[9];
	}

	/** The reactors (0) or the cabin (1): not paused. */
	public boolean running(int half)
	{
		return values[half == 0 ? 11 : 10] != 0;
	}

	public int cabinState()
	{
		return values[17];
	}

	/** The lamp of the reactors (0) or the cabin (1), the same as on the machine: 0 dark, 1 green, 2 amber, 3 red. */
	public int lamp(int half)
	{
		return values[18 + half];
	}

	public int drumFill()
	{
		return values[12];
	}

	/** The grade being worked, or -1. */
	public int grade()
	{
		return values[13] - 1;
	}

	/** Powder in the silo. */
	public int silo()
	{
		return values[14];
	}

	public int oil()
	{
		return values[15];
	}

	public boolean canEject()
	{
		return values[16] != 0;
	}

	public boolean modulesReady()
	{
		return tile.moduleReady(TileReconversionUnit.SLOT_ARM) && tile.moduleReady(TileReconversionUnit.SLOT_FEEDER);
	}

	@Override
	public void detectAndSendChanges()
	{
		super.detectAndSendChanges();
		int[] now = tile.guiValues();
		for(int i = 0; i < now.length; i++)
			if(now[i] != values[i])
			{
				for(IContainerListener l : listeners)
					WideValues.send(this, l, i, now[i]);
				values[i] = now[i];
			}
	}

	private final WideValues wide = new WideValues();

	@Override
	public void updateProgressBar(int id, int data)
	{
		if(wide.receive(id, data))
			update(id / 2, wide.value);
	}

	private void update(int id, int data)
	{
		if(id >= 0 && id < values.length)
			values[id] = data;
	}

	@Override
	public boolean enchantItem(EntityPlayer player, int id)
	{
		if(id == RUN)
			tile.toggleRunning();
		else if(id == EJECT)
			tile.eject();
		else if(id == RUN_CABIN)
			tile.toggleCabin();
		else if(id == SWAP)
			tile.swap();
		else
			return false;
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, 9);
	}

	/** Shift click: machine to player; drums and modules to their slots. */
	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		Slot slot = inventorySlots.get(index);
		if(slot == null || !slot.getHasStack())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getStack(), copy = stack.copy();
		boolean moved = false;
		if(index < MACHINE_SLOTS)
			moved = mergeItemStack(stack, MACHINE_SLOTS, inventorySlots.size(), true);
		else
			for(int i = 0; i < MACHINE_SLOTS && !moved; i++)
				if(inventorySlots.get(i).isItemValid(stack))
				{
					// through the handler: it knows a module slot takes one
					ItemStack rest = tile.inventory.insertItem(i, stack.copy(), false);
					moved = rest.getCount() < stack.getCount();
					stack.setCount(rest.getCount());
				}
		if(!moved)
			return ItemStack.EMPTY;
		if(stack.isEmpty())
			slot.putStack(ItemStack.EMPTY);
		else
			slot.onSlotChanged();
		if(stack.getCount() == copy.getCount())
			return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return copy;
	}
}
