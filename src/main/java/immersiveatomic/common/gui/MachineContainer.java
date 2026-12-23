package immersiveatomic.common.gui;

import java.util.function.Supplier;

import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * What every machine's interface shares: the machine's slots over the player's inventory, the values sent to the client
 * and the shift click. A machine gives its slots and its values, keeps the client copies as fields and fills them in
 * update; its constructor ends with {@link #read()}. The layout is THE standard's (05/12/2026, GuiStandard).
 */
public abstract class MachineContainer extends Container
{
	public static final int WIDTH = 176, HEIGHT = 176, INV_X = 8, INV_Y = 94;

	private final TileEntity tile;
	/** The master's values; update gets them by index. */
	private final Supplier<int[]> values;
	private final int machineSlots;
	private int[] sent;
	private final WideValues wide = new WideValues();
	/** How much of the interface's arrow is filled, in pixels: sent only as it grows by one. */
	public static final int ARROW_LENGTH = 18;
	private static final int ARROW_ID = 1000;
	public int arrow;

	/**
	 * @param slotIds the inventory's slot behind each machine slot
	 * @param slotXY  the machine slots' items, top left of the 16x16
	 */
	protected MachineContainer(InventoryPlayer playerInv, TileEntity tile, IItemHandler inventory, Supplier<int[]> values, int[] slotIds, int[][] slotXY, int invX, int invY)
	{
		this.tile = tile;
		this.values = values;
		this.machineSlots = slotIds.length;
		for(int i = 0; i < slotIds.length; i++)
			addSlotToContainer(new SlotItemHandler(inventory, slotIds[i], slotXY[i][0], slotXY[i][1]));
		for(int i = 0; i < 3; i++)
			for(int j = 0; j < 9; j++)
				addSlotToContainer(new Slot(playerInv, j + i * 9 + 9, invX + j * 18, invY + i * 18));
		for(int i = 0; i < 9; i++)
			addSlotToContainer(new Slot(playerInv, i, invX + i * 18, invY + 58));
	}

	/** Server side: mirror the tile into the client copies, so the same fields can be read on both sides. */
	protected final void read()
	{
		int[] v = values.get();
		for(int i = 0; i < v.length; i++)
			update(i, v[i]);
	}

	@Override
	public void detectAndSendChanges()
	{
		super.detectAndSendChanges();
		int[] v = values.get();
		for(int i = 0; i < v.length; i++)
			if(sent == null || v[i] != sent[i])
				for(IContainerListener l : listeners)
					WideValues.send(this, l, i, v[i]);
		sent = v;
		read();
		int now = tile instanceof TileMachinePart ? MathHelper.ceil(((TileMachinePart)tile).arrowDone() * ARROW_LENGTH) : 0;
		if(now != arrow)
			for(IContainerListener l : listeners)
				WideValues.send(this, l, ARROW_ID, now);
		arrow = now;
	}

	@Override
	public final void updateProgressBar(int id, int data)
	{
		if(!wide.receive(id, data))
			return;
		if(id / 2 == ARROW_ID)
			arrow = wide.value;
		else
			update(id / 2, wide.value);
	}

	/** One of the master's values, into its client copy. */
	protected abstract void update(int id, int data);

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, 9);
	}

	/** Shift click: machine to player; player to the first machine slot that takes the item. */
	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		Slot slot = inventorySlots.get(index);
		if(slot == null || !slot.getHasStack())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getStack();
		ItemStack copy = stack.copy();
		if(index < machineSlots)
		{
			if(!mergeItemStack(stack, machineSlots, inventorySlots.size(), true))
				return ItemStack.EMPTY;
		}
		else
		{
			// Slot by slot: mergeItemStack would also top up an output slot holding the same item
			boolean moved = false;
			for(int i = 0; i < machineSlots && !stack.isEmpty(); i++)
				if(inventorySlots.get(i).isItemValid(stack))
					moved |= mergeItemStack(stack, i, i + 1, false);
			if(!moved)
				return ItemStack.EMPTY;
		}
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
