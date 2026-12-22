package immersiveatomic.common.gui;

import immersiveatomic.common.AssemblyStationRecipe;
import immersiveatomic.common.block.TileAssemblyStation;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.SlotItemHandler;

/**
 * The Modular Assembly Station's console (06/12/2026, 256 x 240, the numbers of ferramentas/gui_estacao_console.py). Always there: the
 * blueprint, the jig, the five modules in use. Production: the nine supplies, the tapes or the tank's containers (by the jig), the products
 * and the empty reels. Reserves, in the same places: the fifteen spare modules and the worn ones. The page is the client's: the other page's
 * slots are switched off on the screen (the server keeps them all).
 */
public class ContainerAssemblyStation extends Container
{
	public static final int WIDTH = 256, HEIGHT = 240, INV_X = 9, INV_Y = 157, BLUEPRINT_X = 9, BLUEPRINT_Y = 103, JIG_Y = 123, SUPPLY_X = 34, SUPPLY_Y = 95,
			TAPE_X = 95, TAPE_Y = 104, FLUID_X = 115, FLUID_IN_Y = 96, FLUID_OUT_Y = 129, PRODUCT_X = 187, PRODUCT_Y = 104, BYPRODUCT_X = 229,
			SPARE_X = 34, SPARE_STEP = 20, SPARE_Y = 95, WORN_X = 208;
	/** The slots' numbers here, in the order they are added. */
	public static final int AT_BLUEPRINT = 0, AT_JIG = 1, AT_SUPPLIES = 2, AT_FLUID = AT_SUPPLIES + TileAssemblyStation.SUPPLY_SLOTS.length, AT_PRODUCTS = AT_FLUID + 2,
			AT_BYPRODUCTS = AT_PRODUCTS + TileAssemblyStation.PRODUCTS, AT_MODULES = AT_BYPRODUCTS + TileAssemblyStation.BYPRODUCTS, AT_TAPES = AT_MODULES + TileAssemblyStation.MODULES,
			AT_SPARES = AT_TAPES + TileAssemblyStation.TAPES, AT_WORN = AT_SPARES + TileAssemblyStation.SPARES;

	/** The modules in use: three and two, the lamp in the sixth place. */
	public static int moduleX(int k)
	{
		return 178 + 19 * (k % 3);
	}

	public static int moduleY(int k)
	{
		return 159 + 21 * (k / 3);
	}

	public static final int PAGE_PRODUCTION = 0, PAGE_RESERVES = 1;
	public static final int KEY_RUN = 1000, CURSOR = 2000;

	public final TileAssemblyStation tile;
	/** The page on the screen (client only). */
	public int page = PAGE_PRODUCTION;
	/** Mirrored on the client. */
	public int energy, progress, state, selected = -1, fluidAmount, fluidKind, cursor;
	/** Whether the cursor kept by the station has come (the screen starts there). */
	public boolean cursorKnown;
	public boolean running, redstoneInverted;
	public final FluidTank tank = new FluidTank(TileAssemblyStation.TANK_CAPACITY);
	final java.util.List<ItemStack> sent = new java.util.ArrayList<>();
	final int[] last = new int[9];

	class PageSlot extends SlotItemHandler
	{
		final int onPage;
		/** 0 always, 1 only with a jig that takes tapes, 2 only with a jig that uses a fluid. */
		final int needs;

		PageSlot(int index, int x, int y, int onPage)
		{
			this(index, x, y, onPage, 0);
		}

		PageSlot(int index, int x, int y, int onPage, int needs)
		{
			super(tile.inventory, index, x, y);
			this.onPage = onPage;
			this.needs = needs;
		}

		@Override
		public boolean isEnabled()
		{
			int jig = tile.jig();
			return (onPage < 0 || onPage == page) && (needs == 0 || needs == 1 && TileAssemblyStation.usesTapes(jig)
					|| needs == 2 && TileAssemblyStation.fluidFor(jig) > 0);
		}
	}

	public ContainerAssemblyStation(InventoryPlayer inv, TileAssemblyStation tile)
	{
		this.tile = tile;
		addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_BLUEPRINT, BLUEPRINT_X, BLUEPRINT_Y, -1));
		addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_JIG, BLUEPRINT_X, JIG_Y, -1));
		for(int k = 0; k < TileAssemblyStation.SUPPLY_SLOTS.length; k++)
			addSlotToContainer(new PageSlot(TileAssemblyStation.SUPPLY_SLOTS[k], SUPPLY_X + 18 * (k % 3), SUPPLY_Y + 18 * (k / 3), PAGE_PRODUCTION));
		addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_FLUID_IN, FLUID_X, FLUID_IN_Y, PAGE_PRODUCTION, 2));
		addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_FLUID_OUT, FLUID_X, FLUID_OUT_Y, PAGE_PRODUCTION, 2));
		for(int k = 0; k < TileAssemblyStation.PRODUCTS; k++)
			addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_PRODUCTS + k, PRODUCT_X + 18 * (k % 2), PRODUCT_Y + 18 * (k / 2), PAGE_PRODUCTION));
		for(int k = 0; k < TileAssemblyStation.BYPRODUCTS; k++)
			addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_BYPRODUCTS + k, BYPRODUCT_X, PRODUCT_Y + 18 * k, PAGE_PRODUCTION));
		for(int k = 0; k < TileAssemblyStation.MODULES; k++)
			addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_MODULES + k, moduleX(k), moduleY(k), -1));
		for(int k = 0; k < TileAssemblyStation.TAPES; k++)
			addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_TAPES + k, TAPE_X + 18 * (k % 2), TAPE_Y + 18 * (k / 2), PAGE_PRODUCTION, 1));
		for(int k = 0; k < TileAssemblyStation.SPARES; k++)
			addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_SPARES + k, SPARE_X + SPARE_STEP * (k / 3), SPARE_Y + 18 * (k % 3), PAGE_RESERVES));
		for(int k = 0; k < TileAssemblyStation.WORN; k++)
			addSlotToContainer(new PageSlot(TileAssemblyStation.SLOT_WORN + k, WORN_X, SPARE_Y + 18 * k, PAGE_RESERVES));
		for(int r = 0; r < 3; r++)
			for(int c = 0; c < 9; c++)
				addSlotToContainer(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
		for(int c = 0; c < 9; c++)
			addSlotToContainer(new Slot(inv, c, INV_X + c * 18, INV_Y + 58));
		java.util.Arrays.fill(last, Integer.MIN_VALUE);
	}

	int[] values()
	{
		FluidStack f = tile.tank.getFluid();
		return new int[]{tile.energy.getEnergyStored(), tile.progress, tile.state, tile.selected + 1, tile.running ? 1 : 0,
				tile.redstoneInverted ? 1 : 0, f == null ? 0 : f.amount, TileAssemblyStation.fluidIndex(f), tile.cursor};
	}

	@Override
	public void detectAndSendChanges()
	{
		super.detectAndSendChanges();
		// a craft changes slots on the server only: what the client has not got yet goes on the next tick (see ContainerInstrumentationWorkbench)
		boolean free = !listeners.isEmpty();
		for(IContainerListener l : listeners)
			if(l instanceof net.minecraft.entity.player.EntityPlayerMP && ((net.minecraft.entity.player.EntityPlayerMP)l).isChangingQuantityOnly)
				free = false;
		while(sent.size() < inventorySlots.size())
			sent.add(ItemStack.EMPTY);
		if(free)
			for(int i = 0; i < inventorySlots.size(); i++)
			{
				ItemStack now = inventorySlots.get(i).getStack();
				if(!ItemStack.areItemStacksEqual(now, sent.get(i)))
				{
					for(IContainerListener l : listeners)
						l.sendSlotContents(this, i, now);
					sent.set(i, now.copy());
				}
			}
		int[] v = values();
		for(int i = 0; i < v.length; i++)
			if(v[i] != last[i])
			{
				last[i] = v[i];
				for(IContainerListener l : listeners)
					WideValues.send(this, l, i, v[i]);
			}
	}

	@Override
	public void addListener(IContainerListener listener)
	{
		super.addListener(listener);
		sent.clear();
		for(Slot slot : inventorySlots)
			sent.add(slot.getStack().copy());
		int[] v = values();
		for(int i = 0; i < v.length; i++)
			WideValues.send(this, listener, i, v[i]);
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
		switch(id)
		{
			case 0: energy = data; break;
			case 1: progress = data; break;
			case 2: state = data; break;
			case 3: selected = data - 1; tile.selected = selected; break;     // the client's tile too (the piece, the tapes)
			case 4: running = data != 0; break;
			case 5: redstoneInverted = data != 0; break;
			case 6: fluidAmount = data; break;
			case 7: fluidKind = data; break;
			case 8: cursor = data; cursorKnown = true; break;
			default: break;
		}
		tank.setFluid(fluidAmount > 0 && fluidKind > 0
				? new FluidStack(fluidKind == 1 ? FluidRegistry.WATER : FluidRegistry.getFluid("oil"), fluidAmount) : null);
	}

	/** The keys under the screen: an item's index (OK on it), or KEY_RUN. */
	@Override
	public boolean enchantItem(EntityPlayer player, int id)
	{
		if(id == KEY_RUN)
			tile.toggleRunning();
		else if(id >= CURSOR)
		{
			tile.cursor = Math.max(0, Math.min(Math.max(0, tile.recipes().size() - 1), id - CURSOR));
			tile.markDirty();
		}
		else
			tile.choose(id);
		return true;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player)
	{
		return TileMachinePart.canUse(tile, player, 9);
	}

	int machineSlots()
	{
		return 2 + TileAssemblyStation.SUPPLY_SLOTS.length + 2 + TileAssemblyStation.PRODUCTS + TileAssemblyStation.BYPRODUCTS + TileAssemblyStation.MODULES
				+ TileAssemblyStation.SPARES + TileAssemblyStation.WORN + TileAssemblyStation.TAPES;
	}

	/** The container slot that shows a tile slot. */
	int slotOf(int tileSlot)
	{
		for(int i = 0; i < machineSlots(); i++)
			if(inventorySlots.get(i).getSlotIndex() == tileSlot)
				return i;
		return -1;
	}

	boolean mergeTile(ItemStack stack, int first, int count)
	{
		boolean moved = false;
		for(int s = first; s < first + count && !stack.isEmpty(); s++)
		{
			int i = slotOf(s);
			if(i >= 0 && inventorySlots.get(i).isItemValid(stack))
				moved |= mergeItemStack(stack, i, i + 1, false);
		}
		return moved;
	}

	boolean mergeSupplies(ItemStack stack)
	{
		boolean moved = false;
		for(int s : TileAssemblyStation.SUPPLY_SLOTS)
			moved |= mergeTile(stack, s, 1);
		return moved;
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index)
	{
		Slot slot = inventorySlots.get(index);
		if(slot == null || !slot.getHasStack())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getStack(), copy = stack.copy();
		int n = machineSlots();
		if(index < n)
		{
			if(!mergeItemStack(stack, n, inventorySlots.size(), true))
				return ItemStack.EMPTY;
		}
		else
		{
			boolean moved;
			if(AssemblyStationRecipe.jigFor(stack.getItem()) >= 0)
				moved = mergeTile(stack, TileAssemblyStation.SLOT_BLUEPRINT, 1);
			else if(AssemblyStationRecipe.jigIndex(stack) >= 0)
				moved = mergeTile(stack, TileAssemblyStation.SLOT_JIG, 1);
			else if(stack.getItem() == immersiveatomic.common.IAAssembly.itemComponentTape)
				moved = mergeTile(stack, TileAssemblyStation.SLOT_TAPES, TileAssemblyStation.TAPES);
			else if(AssemblyStationRecipe.moduleIndex(stack) >= 0)
				moved = mergeTile(stack, TileAssemblyStation.SLOT_SPARES, TileAssemblyStation.SPARES);
			else if(FluidUtil.getFluidContained(stack) != null)
				moved = mergeTile(stack, TileAssemblyStation.SLOT_FLUID_IN, 1) || mergeSupplies(stack);
			else
				moved = mergeSupplies(stack);
			if(!moved)
				return ItemStack.EMPTY;
		}
		if(stack.isEmpty())
			slot.putStack(ItemStack.EMPTY);
		else
			slot.onSlotChanged();
		return copy;
	}
}
