package immersiveatomic.common.gui;

import java.util.Arrays;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.block.TileAchesonFurnace;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.SlotItemHandler;

public class ContainerAchesonFurnace extends Container
{
	public static final int HEIGHT = 210, INV_X = 8, INV_Y = 128;
	/** The machine slots' items, laid out as IE's Arc Furnace (the numbers of ferramentas/gui_acheson_arco.py). */
	public static final int[] X = new int[TileAchesonFurnace.SLOTS], Y = new int[X.length];
	static
	{
		grid(TileAchesonFurnace.MATERIAL, 3, 4, 9, 33, 21);
		grid(TileAchesonFurnace.COKE, 1, 2, 112, 33, 18);
		grid(TileAchesonFurnace.LEFT, 2, 1, 75, 10, 18);
		grid(TileAchesonFurnace.OUTPUT, 3, 2, 83, 79, 18);
		grid(TileAchesonFurnace.BYPRODUCT, 1, 1, 137, 97, 18);
	}

	private static void grid(int first, int columns, int rows, int x, int y, int pitch)
	{
		for(int row = 0; row < rows; row++)
			for(int column = 0; column < columns; column++)
			{
				int slot = first + row * columns + column;
				X[slot] = x + column * pitch;
				Y[slot] = y + row * 18;
			}
	}
	private final TileAchesonFurnace tile;
	private final int[] sent = new int[TileAchesonFurnace.GUI_VALUES];
	public final FluidTank acid = new FluidTank(TileAchesonFurnace.ACID_CAPACITY), oil = new FluidTank(TileAchesonFurnace.OIL_CAPACITY);
	/** See TileAchesonFurnace.guiValues. */
	public int energy, heat;
	public boolean autoSpread;
	/** The keys (enchantItem ids): spread the material now, turn the automatic spreading on or off. */
	public static final int SPREAD = 0, AUTO = 1;
	public final int[] progress = new int[TileAchesonFurnace.COKE];

	public ContainerAchesonFurnace(InventoryPlayer player, TileAchesonFurnace tile)
	{
		this.tile = tile;
		Arrays.fill(sent, -2);
		Arrays.fill(progress, -1);
		for(int i = 0; i < X.length; i++)
			addSlotToContainer(new SlotItemHandler(tile.getInventory(), i, X[i], Y[i]));
		for(int row = 0; row < 3; row++)
			for(int column = 0; column < 9; column++)
				addSlotToContainer(new Slot(player, 9 + row * 9 + column, INV_X + column * 18, INV_Y + row * 18));
		for(int column = 0; column < 9; column++)
			addSlotToContainer(new Slot(player, column, INV_X + column * 18, INV_Y + 58));
	}

	@Override
	public void detectAndSendChanges()
	{
		super.detectAndSendChanges();
		int[] values = tile.guiValues();
		for(int i = 0; i < values.length; i++)
			if(values[i] != sent[i])
			{
				for(IContainerListener listener : listeners)
					WideValues.send(this, listener, i, values[i]);
				sent[i] = values[i];
			}
	}

	private final WideValues wide = new WideValues();

	@Override
	public void updateProgressBar(int id, int data)
	{
		if(wide.receive(id, data))
			update(id / 2, wide.value);
	}

	private void update(int id, int value)
	{
		if(id == 0) fill(value, creosote);
		else if(id == 1) energy = value;
		else if(id == 2) heat = value;
		else if(id - 3 < progress.length) progress[id - 3] = value;
		else if(id == 3 + progress.length) autoSpread = value != 0;
		else if(id == 5 + progress.length) fill(acid.getFluidAmount(), value != 0);
		else oil.setFluid(value > 0 ? new FluidStack(IAPlantFluids.insulatingOil, value) : null);
	}

	/** Client: whether the tank holds creosote, not acid. */
	private boolean creosote;

	private void fill(int amount, boolean creosote)
	{
		this.creosote = creosote;
		acid.setFluid(amount > 0 ? new FluidStack(creosote ? IAPlantFluids.dephenolizedCreosote : IAContent.fluidHydrofluoricAcid, amount) : null);
	}

	@Override
	public boolean enchantItem(EntityPlayer player, int id)
	{
		if(id == SPREAD)
			tile.spread(true);
		else if(id == AUTO)
			tile.toggleSpread();
		else
			return false;
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, 9);
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		Slot slot = inventorySlots.get(index);
		if(!slot.getHasStack())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getStack(), before = stack.copy();
		if(index < X.length)
			mergeItemStack(stack, X.length, inventorySlots.size(), true);
		else if(inventorySlots.get(TileAchesonFurnace.LEFT).isItemValid(stack))
		{
			// an electrode goes in as one while there is room, then as material
			if(!mergeItemStack(stack, TileAchesonFurnace.LEFT, TileAchesonFurnace.OUTPUT, false) && inventorySlots.get(TileAchesonFurnace.MATERIAL).isItemValid(stack))
				mergeItemStack(stack, TileAchesonFurnace.MATERIAL, TileAchesonFurnace.COKE, false);
		}
		else if(inventorySlots.get(TileAchesonFurnace.COKE).isItemValid(stack))
			mergeItemStack(stack, TileAchesonFurnace.COKE, TileAchesonFurnace.LEFT, false);
		else if(inventorySlots.get(TileAchesonFurnace.MATERIAL).isItemValid(stack))
		{
			if(!player.world.isRemote)
				tile.makeRoom(stack);
			mergeItemStack(stack, TileAchesonFurnace.MATERIAL, TileAchesonFurnace.COKE, false);
		}
		if(before.getCount() == stack.getCount())
			return ItemStack.EMPTY;
		if(stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
		else slot.onSlotChanged();
		slot.onTake(player, stack);
		return before;
	}
}

