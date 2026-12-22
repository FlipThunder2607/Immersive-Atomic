package immersiveatomic.common.gui;

import immersiveatomic.common.block.TilePelletPress;
import immersiveatomic.common.block.TileMachinePart;
import java.util.Arrays;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** The Pellet Press' console (09/12/2026), 176 x 240: the material with the die over it, the two modules over the products and the empty drums, our inventory; the oil by pipe only. */
public class ContainerPelletPress extends Container
{
	public static final int WIDTH = 176, HEIGHT = 240, INV_X = 8, INV_Y = 158, MACHINE_SLOTS = TilePelletPress.SLOTS;
	/** x, y of the machine's slots, in TilePelletPress' order: material, die, the two modules, products, empty drums. */
	public static final int[][] AT = {{38, 123}, {38, 99}, {128, 99}, {150, 99}, {128, 123}, {150, 123}};
	/** TilePelletPress.guiValues: after the energy (two values), the state, running, the next lot's mode, the lot's (0 no lot, 1 precise, 2 fast), its stage and that
	 * stage's progress (thousandths), its material and how much is left, products pressed and in all, whether it came in a drum, the grade + 1, the oil, emptying, the lamp. */
	public static final int STATE = 2, RUNNING = 3, FAST = 4, LOT_MODE = 5, STAGE = 6, PROGRESS = 7, UNITS = 8, LEFT = 9, PRESSED = 10, TOTAL = 11, DRUM = 12, GRADE = 13, OIL = 14, EMPTYING = 15, LAMP = 16;
	/** The keys' messages, in the console's order. */
	static final int KEY_RUN = 0, KEY_MODE = 1, KEY_EMPTY = 2;

	final TilePelletPress tile;
	/** Client: the master's values. Server: what was last sent. */
	final int[] values;

	public ContainerPelletPress(InventoryPlayer playerInv, TilePelletPress tile)
	{
		this.tile = tile;
		values = tile.guiValues();
		if(!tile.getWorld().isRemote)
			Arrays.fill(values, -1);
		for(int i = 0; i < MACHINE_SLOTS; i++)
			addSlotToContainer(i != TilePelletPress.SLOT_DIE ? new SlotItemHandler(tile.inventory, i, AT[i][0], AT[i][1]) : new SlotItemHandler(tile.inventory, i, AT[i][0], AT[i][1])
			{
				/** The client only knows of the lot by the values sent. */
				@Override
				public boolean canTakeStack(EntityPlayer player)
				{
					return values[LOT_MODE] <= 0 && super.canTakeStack(player);
				}
			});
		for(int i = 0; i < 3; i++)
			for(int j = 0; j < 9; j++)
				addSlotToContainer(new Slot(playerInv, j + i * 9 + 9, INV_X + j * 18, INV_Y + i * 18));
		for(int i = 0; i < 9; i++)
			addSlotToContainer(new Slot(playerInv, i, INV_X + i * 18, INV_Y + 58));
	}

	public int value(int i)
	{
		return values[i];
	}

	public int energy()
	{
		return values[0] | values[1] << 15;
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
		if(id == KEY_RUN)
			tile.toggleRunning();
		else if(id == KEY_MODE)
			tile.swapMode();
		else if(id == KEY_EMPTY)
			tile.empty();
		else
			return false;
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, 9);
	}

	/** Shift click: machine to player; material, dies and modules to their slots. */
	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		Slot slot = inventorySlots.get(index);
		if(slot == null || !slot.getHasStack() || !slot.canTakeStack(player))
			return ItemStack.EMPTY;
		ItemStack stack = slot.getStack(), copy = stack.copy();
		boolean moved = false;
		if(index < MACHINE_SLOTS)
			moved = mergeItemStack(stack, MACHINE_SLOTS, inventorySlots.size(), true);
		else
			for(int i = 0; i < MACHINE_SLOTS && !moved; i++)
				if(inventorySlots.get(i).isItemValid(stack))
				{
					// through the handler: it knows a module or die slot takes one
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
