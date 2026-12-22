package immersiveatomic.common.block;

import immersiveatomic.common.IAAssembly;
import immersiveatomic.common.InstrumentationWorkbenchRecipe;
import immersiveatomic.common.item.ItemComponentTape;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraftforge.items.ItemStackHandler;

/**
 * The Instrumentation Workbench's contents, on its main half: the blueprint, the component tape on its holder, the six materials, and the
 * chosen item of the blueprint's family (-1: none). With no item chosen, the components among the materials load into the tape
 * (free; one kind per tape, up to 128).
 */
public class TileInstrumentationWorkbench extends TileEntity implements ITickable
{
	public static final int SLOT_BLUEPRINT = 0, SLOT_TAPE = 1, SLOT_MATERIALS = 2, MATERIALS = InstrumentationWorkbenchRecipe.MAX_INPUTS,
			/** The loose components beside the tape (loaded into it, or unloaded out of it, by the keys over them). */
			SLOT_LOOSE = 2 + MATERIALS, SLOTS = 3 + MATERIALS;
	public static final int LOAD_TICKS = 5;

	public final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public int getSlotLimit(int slot)
		{
			return slot == SLOT_MATERIALS - 1 || slot == SLOT_BLUEPRINT ? 1 : 64;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			if(slot == SLOT_BLUEPRINT)
				return isBenchBlueprint(stack);
			if(slot == SLOT_TAPE)
				return stack.getItem() == IAAssembly.itemComponentTape;
			if(slot == SLOT_LOOSE)
				return componentIndex(stack.getItem()) >= 0;
			return true;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			if(slot == SLOT_BLUEPRINT)
			{
				if(selected >= recipes().size())
					selected = -1;
				// the paper on the board shows or goes: the clients redraw the bench
				sync();
			}
			else if(slot >= SLOT_TAPE && slot < SLOT_MATERIALS + MATERIALS)   // the tape on its holder and the materials on the stone show on the bench
				sync();
			markDirty();
		}
	};
	/** The chosen recipe of the blueprint's family, or -1. */
	public int selected = -1;
	int ticks;

	public static boolean isBenchBlueprint(ItemStack stack)
	{
		return !stack.isEmpty() && !InstrumentationWorkbenchRecipe.of(stack.getItem()).isEmpty();
	}

	public List<InstrumentationWorkbenchRecipe> recipes()
	{
		ItemStack b = inventory.getStackInSlot(SLOT_BLUEPRINT);
		return b.isEmpty() ? java.util.Collections.emptyList() : InstrumentationWorkbenchRecipe.of(b.getItem());
	}

	/** The chosen recipe, if any. */
	public InstrumentationWorkbenchRecipe recipe()
	{
		List<InstrumentationWorkbenchRecipe> r = recipes();
		return selected >= 0 && selected < r.size() ? r.get(selected) : null;
	}

	/** What the product's slot shows: the chosen item when the materials hold its inputs. */
	public ItemStack product()
	{
		InstrumentationWorkbenchRecipe r = recipe();
		return r != null && r.matches(inventory, SLOT_MATERIALS, MATERIALS) ? r.output.copy() : ItemStack.EMPTY;
	}

	/** Makes one: takes the inputs out and returns the product (empty when it cannot). */
	public ItemStack craft()
	{
		InstrumentationWorkbenchRecipe r = recipe();
		if(r == null || !r.matches(inventory, SLOT_MATERIALS, MATERIALS))
			return ItemStack.EMPTY;
		r.consume(inventory, SLOT_MATERIALS, MATERIALS);
		markDirty();
		return r.output.copy();
	}

	static int componentIndex(Item item)
	{
		for(int i = 0; i < IAAssembly.itemComponents.length; i++)
			if(IAAssembly.itemComponents[i] == item)
				return i;
		return -1;
	}

	/**
	 * The tape's keys (22/11/2026, the user: the automatic loading was buggy): LOAD puts the components of the loose slot into the
	 * tape (one kind per tape, up to 128); UNLOAD takes them out of the tape into the loose slot (up to a stack).
	 */
	/** The keys work only with the Component Tapes blueprint on the board (the user, 22/11/2026). */
	public boolean tapesBlueprint()
	{
		ItemStack b = inventory.getStackInSlot(SLOT_BLUEPRINT);
		return b.getItem() instanceof immersiveatomic.common.item.ItemIABlueprint && "component_tapes".equals(((immersiveatomic.common.item.ItemIABlueprint)b.getItem()).family);
	}

	public void loadTape()
	{
		if(!tapesBlueprint())
			return;
		ItemStack tape = inventory.getStackInSlot(SLOT_TAPE), loose = inventory.getStackInSlot(SLOT_LOOSE);
		int c = loose.isEmpty() ? -1 : componentIndex(loose.getItem());
		if(tape.isEmpty() || c < 0)
			return;
		int kind = ItemComponentTape.component(tape), count = ItemComponentTape.count(tape);
		if(kind >= 0 && kind != c || count >= ItemComponentTape.CAPACITY)
			return;
		int move = Math.min(loose.getCount(), ItemComponentTape.CAPACITY - count);
		ItemStack rest = loose.copy();
		rest.shrink(move);
		inventory.setStackInSlot(SLOT_LOOSE, rest.isEmpty() ? ItemStack.EMPTY : rest);
		inventory.setStackInSlot(SLOT_TAPE, ItemComponentTape.of(IAAssembly.itemComponentTape, c, count + move));
	}

	public void unloadTape()
	{
		if(!tapesBlueprint())
			return;
		ItemStack tape = inventory.getStackInSlot(SLOT_TAPE), loose = inventory.getStackInSlot(SLOT_LOOSE);
		int kind = tape.isEmpty() ? -1 : ItemComponentTape.component(tape), count = ItemComponentTape.count(tape);
		if(kind < 0 || count <= 0)
			return;
		Item part = IAAssembly.itemComponents[kind];
		if(!loose.isEmpty() && loose.getItem() != part)
			return;
		int room = (loose.isEmpty() ? part.getItemStackLimit(new ItemStack(part)) : loose.getMaxStackSize() - loose.getCount());
		int move = Math.min(room, count);
		if(move <= 0)
			return;
		inventory.setStackInSlot(SLOT_LOOSE, new ItemStack(part, (loose.isEmpty() ? 0 : loose.getCount()) + move));
		inventory.setStackInSlot(SLOT_TAPE, ItemComponentTape.of(IAAssembly.itemComponentTape, kind, count - move));
	}

	Item lastBlueprint;
	boolean primed;

	/** The blueprint on the drafting board makes the paper sound going on or off (the station's, the user, 22/11/2026). */
	@Override
	public void update()
	{
		if(world.isRemote)
			return;
		if(needsSync)
		{
			needsSync = false;
			net.minecraft.block.state.IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 3);
		}
		ItemStack bp = inventory.getStackInSlot(SLOT_BLUEPRINT);
		Item now = bp.isEmpty() ? null : bp.getItem();
		if(primed && now != lastBlueprint)
			world.playSound(null, pos, now != null ? immersiveatomic.common.IASounds.soundStationBlueprintIn : immersiveatomic.common.IASounds.soundStationBlueprintOut,
					net.minecraft.util.SoundCategory.BLOCKS, 1F, 1F);
		lastBlueprint = now;
		primed = true;
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		// item by item: a bench saved before the loose components' slot (8 slots) must not shrink the inventory
		ItemStackHandler saved = new ItemStackHandler();
		saved.deserializeNBT(nbt.getCompoundTag("inventory"));
		for(int i = 0; i < SLOTS; i++)
			inventory.setStackInSlot(i, i < saved.getSlots() ? saved.getStackInSlot(i) : ItemStack.EMPTY);
		selected = nbt.hasKey("selected") ? nbt.getInteger("selected") : -1;
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		nbt.setTag("inventory", inventory.serializeNBT());
		nbt.setInteger("selected", selected);
		return nbt;
	}

	/** On the clients: whether a blueprint lies on the board (the paper drawn on the block). The inventory itself only goes
	 * through the open interface, so a block update never overwrites what the interface shows. */
	public boolean clientBlueprint;
	/** On the clients, for RenderInstrumentationWorkbench (13/12/2026, the user): the chosen item (its outline drawn on the blueprint), the
	 * materials (lying on the stone plate) and the tape (hanging on its holder). */
	public ItemStack clientDrawing = ItemStack.EMPTY, clientTape = ItemStack.EMPTY;
	public final ItemStack[] clientMaterials = new ItemStack[MATERIALS];
	{
		java.util.Arrays.fill(clientMaterials, ItemStack.EMPTY);
	}

	/** What the bench shows changed: sent to the clients watching it once at the end of the tick (a shift-click or the tape's
	 * keys change several slots at once: one packet, not one per slot). */
	boolean needsSync;

	public void sync()
	{
		if(world != null && !world.isRemote)
			needsSync = true;
	}

	void readShown(NBTTagCompound t)
	{
		boolean had = clientBlueprint;
		clientBlueprint = t.getBoolean("blueprint");
		clientDrawing = new ItemStack(t.getCompoundTag("drawing"));
		clientTape = new ItemStack(t.getCompoundTag("tape"));
		net.minecraft.nbt.NBTTagList l = t.getTagList("materials", 10);
		for(int i = 0; i < MATERIALS; i++)
			clientMaterials[i] = i < l.tagCount() ? new ItemStack(l.getCompoundTagAt(i)) : ItemStack.EMPTY;
		if(had != clientBlueprint && world != null)        // only the paper is in the block model: the rest is drawn by the renderer
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	public boolean hasBlueprint()
	{
		return world != null && world.isRemote ? clientBlueprint : !inventory.getStackInSlot(SLOT_BLUEPRINT).isEmpty();
	}

	@Override
	public NBTTagCompound getUpdateTag()
	{
		NBTTagCompound t = super.getUpdateTag();
		t.setBoolean("blueprint", !inventory.getStackInSlot(SLOT_BLUEPRINT).isEmpty());
		InstrumentationWorkbenchRecipe r = recipe();
		t.setTag("drawing", (r == null ? ItemStack.EMPTY : r.output).writeToNBT(new NBTTagCompound()));
		t.setTag("tape", inventory.getStackInSlot(SLOT_TAPE).writeToNBT(new NBTTagCompound()));
		net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
		for(int i = 0; i < MATERIALS; i++)
			l.appendTag(inventory.getStackInSlot(SLOT_MATERIALS + i).writeToNBT(new NBTTagCompound()));
		t.setTag("materials", l);
		return t;
	}

	@Override
	public void handleUpdateTag(NBTTagCompound tag)
	{
		readShown(tag);
	}

	@Override
	public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket()
	{
		return new net.minecraft.network.play.server.SPacketUpdateTileEntity(pos, 0, getUpdateTag());
	}

	@Override
	public void onDataPacket(net.minecraft.network.NetworkManager net, net.minecraft.network.play.server.SPacketUpdateTileEntity pkt)
	{
		readShown(pkt.getNbtCompound());
	}

	net.minecraft.util.math.AxisAlignedBB renderBox;

	/** Both halves: the renderer draws over the dummy half too (made once, the frustum check asks every frame). */
	@Override
	public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox()
	{
		if(renderBox == null)
			renderBox = new net.minecraft.util.math.AxisAlignedBB(pos.add(-1, 0, -1), pos.add(2, 2, 2));
		return renderBox;
	}

	/** The items on the bench are a few pixels big: drawn up to 32 blocks away, not 64. */
	@Override
	@net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
	public double getMaxRenderDistanceSquared()
	{
		return Math.min(32 * 32, immersiveatomic.client.ViewDistance.movingSquared());
	}

	/** Everything it holds, dropped when the bench is broken. */
	public void dropContents()
	{
		for(int s = 0; s < SLOTS; s++)
		{
			ItemStack st = inventory.getStackInSlot(s);
			if(!st.isEmpty())
				net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX() + .5, pos.getY() + .8, pos.getZ() + .5, st);
			inventory.setStackInSlot(s, ItemStack.EMPTY);
		}
	}
}
