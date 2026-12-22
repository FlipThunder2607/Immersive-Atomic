package immersiveatomic.common.block;

import immersiveatomic.common.MachineSettings;

import immersiveatomic.common.INSounds;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ISoundTile;
import immersiveatomic.common.INContent;
import immersiveatomic.common.multiblock.ChemicalProcessorStructure;
import immersiveatomic.common.multiblock.MultiblockChemicalProcessor;
import immersiveatomic.common.multiblock.SharedTanks;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;

/**
 * One part of a formed Chemical Processing Unit: which template block it replaced and how the structure is turned.
 * The master part also holds the machine (inventory, tanks, energy, progress); the port parts hand their
 * capability, on their own face only, to the master's storage (see {@link ChemicalProcessorStructure#PORTS}).
 * Right click opens the interface (ContainerChemicalProcessor / GuiChemicalProcessor) on the master.
 *
 * The reactor works in batches, like a settler: 1 fill (the hopper doses the uranium powder and the reagent, the pump
 * brings the water in), 2 react (the agitator turns, the water turns into slurry), 3 drain (the pump empties the
 * reactor into the slurry tank). A batch only starts with its solids at hand and room for all its slurry.
 * Recycled liquor: the chemical effluent (machine 3), the depleted effluent (Metal Extractor) or the Industrial Dryer's
 * process condensate (only water to it: it saves no reagent) can make up to half of
 * a batch's liquid, from its own port and tank. The acid left in
 * it saves reagent: a batch with the full half recycled takes a quarter less (the saving scales with the share).
 * Machines side by side, turned the same way, join (08/12/2026): the legs and the stack between them go, and the water
 * and the recycled liquor pass along the row ({@link #shareRow}), so the pipes at the leftmost machine feed them all.
 * Sounds: the machine's own sound while the agitator turns; the mod's pump sound ({@link PumpSound}), on the pump
 * part, while the reactor fills or drains.
 */
public class TileChemicalProcessor extends TileMachinePart implements ITickable, IHammerInteraction, ISoundTile
{
	/** The structure, from ChemicalProcessorStructure and MultiblockChemicalProcessor (TileMachinePart). */
	static final Layout LAYOUT = new Layout()
	{
		@Override public char get(int dx, int dy, int dz) { return ChemicalProcessorStructure.get(dx, dy, dz); }
		@Override public int portAt(int dx, int dy, int dz) { return ChemicalProcessorStructure.portAt(dx, dy, dz); }
		@Override public int[] portFace(int dx, int dy, int dz) { return ChemicalProcessorStructure.portFace(dx, dy, dz); }
		@Override public int[] rotate(int dx, int dz, int turns, boolean mirror) { return ChemicalProcessorStructure.rotate(dx, dz, turns, mirror); }
		@Override public int turns(EnumFacing facing) { return MultiblockChemicalProcessor.turns(facing); }
		@Override public BlockPos toWorld(BlockPos trigger, EnumFacing facing, boolean mirror, int dx, int dy, int dz) { return MultiblockChemicalProcessor.toWorld(trigger, facing, mirror, dx, dy, dz); }
		@Override public ItemStack stackFor(char c) { return MultiblockChemicalProcessor.stackFor(c); }
		@Override public int[] master() { return new int[]{ChemicalProcessorStructure.MASTER_DX, ChemicalProcessorStructure.MASTER_DY, ChemicalProcessorStructure.MASTER_DZ}; }
	};

	@Override
	protected Layout layout()
	{
		return LAYOUT;
	}

	public TileChemicalProcessor getMaster()
	{
		return (TileChemicalProcessor)master();
	}

	// One batch (line 1 rebalance, 16/12/2026): 8000 mB of liquid, 8 solids and 4 reagent make 8000 mB; the same for every
	// material (silica takes no reagent). Gameplay values, not real chemistry.
	public static final int BATCH_WATER = 8000, BATCH_SOLIDS = 8, BATCH_REAGENT = 4;
	/** Most of a batch that can be recycled liquor (half), and the reagent that saves with all of it: chemical effluent, depleted effluent (20/12/2026). */
	public static final int MAX_RECYCLED = BATCH_WATER / 2, REAGENT_SAVED = 1, REAGENT_SAVED_DEPLETED = 2;
	/** Base numbers, scaled by the config's energy and time modifiers (configure, called by MachineSettings). */
	static final int BASE_REACT_ENERGY = 40, BASE_PUMP_ENERGY = 16, BASE_REACT_TICKS = 640, BASE_ENERGY_CAPACITY = 16000;
	public static int REACT_ENERGY = BASE_REACT_ENERGY, PUMP_ENERGY = BASE_PUMP_ENERGY, REACT_TICKS = BASE_REACT_TICKS, ENERGY_CAPACITY = BASE_ENERGY_CAPACITY;

	public static void configure(double energy, double time)
	{
		REACT_ENERGY = MachineSettings.energy(BASE_REACT_ENERGY, energy);
		PUMP_ENERGY = MachineSettings.energy(BASE_PUMP_ENERGY, energy);
		REACT_TICKS = MachineSettings.time(BASE_REACT_TICKS, time);
		ENERGY_CAPACITY = MachineSettings.capacity(BASE_ENERGY_CAPACITY, energy);
		BATCH_TICKS = BATCH_WATER / FILL_PER_TICK + REACT_TICKS + BATCH_WATER / DRAIN_PER_TICK;
	}

	public static final int FILL_PER_TICK = 100, DRAIN_PER_TICK = 50;
	/** Fill, react and drain, for JEI. */
	public static int BATCH_TICKS = BATCH_WATER / FILL_PER_TICK + REACT_TICKS + BATCH_WATER / DRAIN_PER_TICK;
	public static final int PHASE_IDLE = 0, PHASE_FILL = 1, PHASE_REACT = 2, PHASE_DRAIN = 3;
	public static final int TANK_CAPACITY = 16000;
	/** Pushed per tick from the slurry port into whatever is on its face (pipe, tank). */
	public static final int SLURRY_PUSH_PER_TICK = 100;

	public static final int STATE_IDLE = 0, STATE_RUNNING = 1, STATE_DISABLED = 2, STATE_NO_INPUT = 3, STATE_NO_POWER = 4, STATE_OUTPUT_FULL = 5;
	/** The two solids are the machine's slots; the rest were the old interface's container slots, kept so that old machines give back what they held. */
	public static final int SLOT_URANIUM = 0, SLOT_REAGENT = 1, SLOT_WATER_IN = 2, SLOT_WATER_OUT = 3, SLOT_SLURRY_IN = 4, SLOT_SLURRY_OUT = 5,
			/** The recycled liquor's own container pair (added at the end, so older machines keep their slots). */
			SLOT_RECYCLED_IN = 6, SLOT_RECYCLED_OUT = 7, SLOTS = 8;

	/** The block this part replaced, put back on disassembly. */

	// ---------- master only ----------
	final ItemStackHandler inventory = new ItemStackHandler(SLOTS)
	{
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			switch(slot)
			{
				case SLOT_URANIUM: return solidsMaterial(stack) >= 0;
				case SLOT_REAGENT: return stack.getItem() == INContent.itemReagent;
				default: return false;
			}
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			// ItemStackHandler does not check isItemValid itself in every Forge build
			return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			markDirty();
		}
	};
	final FluidTank water = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return fluid != null && isBatchLiquid(fluid.getFluid());
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	/** Recycled liquor: chemical effluent, depleted effluent or process condensate (one at a time). */
	final FluidTank recycled = new FluidTank(TANK_CAPACITY)
	{
		@Override
		public boolean canFillFluidType(FluidStack fluid)
		{
			return isRecycled(fluid);
		}

		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final FluidTank slurry = new FluidTank(TANK_CAPACITY)
	{
		@Override
		protected void onContentsChanged()
		{
			markDirty();
		}
	};
	final MachineEnergy energy = new MachineEnergy(this, ENERGY_CAPACITY);
	int state = STATE_IDLE;
	/** The batch: its step, the ticks in it, the liquid in the reactor (mB), the recycled liquor it takes (mB). */
	int phase = PHASE_IDLE, phaseTicks, reactor, batchRecycled;
	/** The material of the batch in the reactor (MAT_*). */
	int material = MAT_URANIUM;
	/** What moved this tick: water into the reactor, slurry out of it. */
	boolean filling, draining;
	/** What the client last got for the reactor window (see RenderChemicalProcessor); sent every SYNC_TICKS when it changes. */
	int sentWindow = Integer.MIN_VALUE;
	public static final int SYNC_TICKS = 5;
	/** The reaction as the window shows it, in steps of 1/MIX_STEPS. */
	public static final int MIX_STEPS = 32;

	// ---------- client only: the reactor seen through the windows of the model, and the sounds ----------
	public int clientReactor, clientPhase, clientMix, clientMaterial;
	public boolean clientFilling, clientDraining, clientRunning, clientPowered;
	/** The agitator: where it stands (degrees) and how fast it turns, 0..1 (spins up and down). */
	public float rotorAngle, rotorSpeed;
	public static final float ROTOR_DEGREES_PER_TICK = 9;
	/** Smoothed level the renderer draws, 0..1 of the reactor. */
	public float shownLevel, shownAt;
	/** Sides where another machine is joined on (JOINED_*), on every part: the model and the hit boxes drop that end's legs and stack. */
	volatile int joined;
	public static final int JOINED_LEFT = 1, JOINED_RIGHT = 2;
	static final int JOIN_CHECK_TICKS = 10, SHARE_TICKS = 4;
	/** Its control systems, while it waits: the panel goes dark when the energy runs out. */
	public static final int IDLE_PER_TICK = 1;
	/** Saved with every part; goes up when the structure changes (3: 82 blocks, 08/12/2026; 4: 84, the motor on the lid, 17/12/2026). A part of an older one comes apart by itself. */
	static final int LAYOUT_VERSION = 4;
	boolean oldLayout;
	/** IE convention: a redstone signal stops the machine; hammering the redstone port inverts that. */
	boolean redstoneInverted;

	{
		water.setCanDrain(false);
		recycled.setCanDrain(false);
		slurry.setCanFill(false);
	}


	/** An item port: inserts into one slot of the master, never gives items back. */
	static class SlotPort implements IItemHandler
	{
		final IItemHandler inv;
		final int slot;

		SlotPort(IItemHandler inv, int slot)
		{
			this.inv = inv;
			this.slot = slot;
		}

		@Override
		public int getSlots()
		{
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int i)
		{
			return inv.getStackInSlot(slot);
		}

		@Override
		public ItemStack insertItem(int i, ItemStack stack, boolean simulate)
		{
			return inv.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int i, int amount, boolean simulate)
		{
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int i)
		{
			return inv.getSlotLimit(slot);
		}

		public boolean isItemValid(int i, ItemStack stack)
		{
			return inv.isItemValid(slot, stack);
		}
	}

	/** What the recycled liquor tank takes: chemical or depleted effluent, or a plant batch's second liquid. */
	public static boolean isRecycled(FluidStack fluid)
	{
		if(savesReagent(fluid))
			return true;
		for(int m = MAT_PHOSPHATE; m < MATERIALS; m++)
			if(fluid != null && secondOf(m) != null && INContent.isFluid(fluid.getFluid(), secondOf(m)))
				return true;
		return false;
	}

	/** The effluents still carry acid and oxidizer, so they save reagent; the condensate is little more than water. */
	public static boolean savesReagent(FluidStack fluid)
	{
		return fluid != null && (fluid.getFluid() == INContent.fluidEffluent || fluid.getFluid() == INContent.fluidDepletedEffluent);
	}

	/** Reagent for a batch taking this much of this recycled liquor: the full half saves the most, less saves less. */
	public static int reagentFor(int recycled, FluidStack liquor)
	{
		if(!savesReagent(liquor))
			return BATCH_REAGENT;
		int saved = liquor.getFluid() == INContent.fluidDepletedEffluent ? REAGENT_SAVED_DEPLETED : REAGENT_SAVED;
		return BATCH_REAGENT - Math.round(saved * recycled / (float)MAX_RECYCLED);
	}

	/** Recycled liquor a batch would take now: what the tank holds, up to half the batch. */
	public static int recycledShare(int inTank)
	{
		return Math.min(MAX_RECYCLED, inTank);   // the last few mB too, or a remainder would block another liquor for good
	}

	/**
	 * The materials it leaches (15/11/2026, line 3's raw materials in the nuclear scale): the uranium dusts (and the
	 * fluorination ash) into the slurry for the Filter Press, as always; zircon dust into the zirconium solution (straight to the
	 * Chemical Separation, no Filter Press: one step less); borax dust into the boric acid solution (for the Precipitation Unit).
	 * Same reagent and water for all; one batch is one material, and the output tank only takes another once it is empty.
	 */
	public static final int MAT_URANIUM = 0, MAT_ZIRCONIUM = 1, MAT_BORON = 2, MAT_SILICA = 3, MATERIALS_LINE_1 = 4;
	/**
	 * The plant chemicals (16/12/2026, the oils' chain): bone meal in sulfuric acid into the phosphoric slurry (gypsum filtered
	 * out in the Filter Press); water and liquid sodium into caustic soda (the hydrogen is lost); cresol and phosphoric acid
	 * into tricresyl phosphate; castor oil hydrogenated with hydrogen (nickel dust as catalyst); the hydrogenated oil saponified
	 * with caustic soda into thickener soap (lubricating oil's base); castor oil degummed with phosphoric acid and the degummed oil
	 * neutralized with caustic soda (insulating oil's chain). No reagent; the second liquid comes in through the recycled liquor's
	 * port and tank, the whole amount before the batch starts.
	 */
	public static final int MAT_PHOSPHATE = 4, MAT_SODA = 5, MAT_TCP = 6, MAT_HYDROGENATION = 7, MAT_SAPONIFICATION = 8, MAT_DEGUMMING = 9,
			MAT_NEUTRALIZATION = 10, MATERIALS = 11;

	public static boolean isPlant(int material)
	{
		return material >= MAT_PHOSPHATE;
	}

	/** A plant batch's second liquid (recycled liquor tank), or null. */
	public static net.minecraftforge.fluids.Fluid secondOf(int material)
	{
		switch(material)
		{
			case MAT_SODA: return immersiveatomic.common.INPlantFluids.liquidSodium;
			case MAT_TCP: case MAT_DEGUMMING: return immersiveatomic.common.INPlantFluids.phosphoricAcid;
			case MAT_HYDROGENATION: return INContent.fluidHydrogen;
			case MAT_SAPONIFICATION: case MAT_NEUTRALIZATION: return immersiveatomic.common.INPlantFluids.causticSoda;
			default: return null;
		}
	}

	/** mB of the first liquid (the water's tank) and of the second one in a batch. */
	public static int firstAmount(int material)
	{
		return material == MAT_TCP ? 6000 : BATCH_WATER;
	}

	public static int secondAmount(int material)
	{
		switch(material)
		{
			case MAT_SODA: case MAT_HYDROGENATION: case MAT_SAPONIFICATION: case MAT_DEGUMMING: case MAT_NEUTRALIZATION: return 1000;
			case MAT_TCP: return 2000;
			default: return 0;
		}
	}

	/** Everything that goes into the reactor: a line 1 batch is BATCH_WATER whatever share of it is recycled liquor. */
	public static int batchTotal(int material)
	{
		return isPlant(material) ? firstAmount(material) + secondAmount(material) : BATCH_WATER;
	}

	/** Solids per batch, and the liquid a batch gives (the reaction changes the volume: tricresyl phosphate is 4000 of 8000). */
	public static int solidsFor(int material)
	{
		switch(material)
		{
			case MAT_SODA: case MAT_TCP: case MAT_SAPONIFICATION: case MAT_DEGUMMING: case MAT_NEUTRALIZATION: return 0;
			case MAT_HYDROGENATION: return 1;     // the catalyst wears slowly: one nickel dust a batch
			default: return BATCH_SOLIDS;
		}
	}

	public static int outputAmount(int material)
	{
		return material == MAT_TCP ? 4000 : BATCH_WATER;
	}

	/** Index lists for the interface (the fluid each tank may hold). */
	public static net.minecraftforge.fluids.Fluid[] firstLiquids()
	{
		return new net.minecraftforge.fluids.Fluid[]{FluidRegistry.WATER, INContent.fluidHydrofluoricAcid, INContent.fluidSulfuricAcid,
				immersiveatomic.common.INPlantFluids.cresol, immersiveatomic.common.INPlantFluids.castorOil,
				immersiveatomic.common.INPlantFluids.hydrogenatedCastorOil, immersiveatomic.common.INPlantFluids.degummedOil};
	}

	public static net.minecraftforge.fluids.Fluid[] secondLiquids()
	{
		return new net.minecraftforge.fluids.Fluid[]{null, INContent.fluidEffluent, INContent.fluidDepletedEffluent,
				immersiveatomic.common.INPlantFluids.liquidSodium, immersiveatomic.common.INPlantFluids.phosphoricAcid, INContent.fluidHydrogen,
				immersiveatomic.common.INPlantFluids.causticSoda};
	}

	static int indexOf(net.minecraftforge.fluids.Fluid[] list, FluidStack f)
	{
		for(int i = 0; i < list.length; i++)
			if(f != null && list[i] != null && INContent.isFluid(f.getFluid(), list[i]))
				return i;
		return 0;
	}

	/** A batch with no solids, chosen by what the two tanks hold, or -1. */
	int liquidOnlyMaterial()
	{
		for(int m : new int[]{MAT_SODA, MAT_TCP, MAT_SAPONIFICATION, MAT_DEGUMMING, MAT_NEUTRALIZATION})
			if(water.getFluid() != null && INContent.isFluid(water.getFluid().getFluid(), liquidOf(m))
					&& recycled.getFluid() != null && INContent.isFluid(recycled.getFluid().getFluid(), secondOf(m)))
				return m;
		return -1;
	}

	/**
	 * The liquid a batch of a material takes (15/11/2026): water for all, but quartz: quartz dust is dissolved in HYDROFLUORIC
	 * ACID (line 2's) into fluorosilicic acid, which the Precipitation Unit turns into pure silica (the silicon's chain). The acid
	 * comes in by the water port into the water's tank; a silica batch takes no reagent and no recycled liquor.
	 */
	public static net.minecraftforge.fluids.Fluid liquidOf(int material)
	{
		switch(material)
		{
			case MAT_SILICA: return INContent.fluidHydrofluoricAcid;
			case MAT_PHOSPHATE: return INContent.fluidSulfuricAcid;
			case MAT_TCP: return immersiveatomic.common.INPlantFluids.cresol;
			case MAT_HYDROGENATION: case MAT_DEGUMMING: return immersiveatomic.common.INPlantFluids.castorOil;
			case MAT_SAPONIFICATION: return immersiveatomic.common.INPlantFluids.hydrogenatedCastorOil;
			case MAT_NEUTRALIZATION: return immersiveatomic.common.INPlantFluids.degummedOil;
			default: return FluidRegistry.WATER;
		}
	}

	/** What the water's tank takes: water or another batch's first liquid. */
	public static boolean isBatchLiquid(net.minecraftforge.fluids.Fluid f)
	{
		for(net.minecraftforge.fluids.Fluid l : firstLiquids())
			if(INContent.isFluid(f, l))
				return true;
		return false;
	}

	/** The material of a solid for the hopper, or -1. */
	public static int solidsMaterial(ItemStack stack)
	{
		if(isUraniumPowder(stack))
			return MAT_URANIUM;
		if(stack.isEmpty())
			return -1;
		for(int id : OreDictionary.getOreIDs(stack))
		{
			String name = OreDictionary.getOreName(id);
			if("dustZircon".equals(name))
				return MAT_ZIRCONIUM;
			if("dustBorax".equals(name))
				return MAT_BORON;
			if("dustQuartz".equals(name))
				return MAT_SILICA;
			if("dustNickel".equals(name))
				return MAT_HYDROGENATION;
		}
		if(stack.getItem() == net.minecraft.init.Items.DYE && stack.getMetadata() == 15)   // bone meal
			return MAT_PHOSPHATE;
		return -1;
	}

	/** What a batch of a material leaves in the output tank. */
	public static net.minecraftforge.fluids.Fluid outputOf(int material)
	{
		switch(material)
		{
			case MAT_ZIRCONIUM: return immersiveatomic.common.INRawMaterials.fluidZirconiumSolution;
			case MAT_BORON: return immersiveatomic.common.INRawMaterials.fluidBoricAcidSolution;
			case MAT_SILICA: return immersiveatomic.common.INRawMaterials.fluidFluorosilicicAcid;
			case MAT_PHOSPHATE: return immersiveatomic.common.INPlantFluids.phosphoricSlurry;
			case MAT_SODA: return immersiveatomic.common.INPlantFluids.causticSoda;
			case MAT_TCP: return immersiveatomic.common.INPlantFluids.tricresylPhosphate;
			case MAT_HYDROGENATION: return immersiveatomic.common.INPlantFluids.hydrogenatedCastorOil;
			case MAT_SAPONIFICATION: return immersiveatomic.common.INPlantFluids.thickenerSoap;
			case MAT_DEGUMMING: return immersiveatomic.common.INPlantFluids.degummedOil;
			case MAT_NEUTRALIZATION: return immersiveatomic.common.INPlantFluids.neutralOil;
			default: return INContent.fluidSlurry;
		}
	}

	/** The material of an output fluid, or -1. */
	public static int outputMaterial(net.minecraftforge.fluids.Fluid f)
	{
		for(int m = 0; m < MATERIALS; m++)
			if(f != null && f == outputOf(m))
				return m;
		return -1;
	}

	/** The batch's material and the output tank's (MAT_*; the tank may still empty an older batch). */
	public int getMaterial()
	{
		return material;
	}

	public int getOutputMaterial()
	{
		return slurry.getFluid() == null ? material : Math.max(0, outputMaterial(slurry.getFluid().getFluid()));
	}

	public static boolean isUraniumPowder(ItemStack stack)
	{
		if(stack.isEmpty())
			return false;
		if(stack.getItem() == INContent.itemFluorinationAsh)     // the Conversion Unit's ash: its leftover uranium is leached out like the ore's
			return true;
		int id = OreDictionary.getOreID("dustUranium");
		for(int i : OreDictionary.getOreIDs(stack))
			if(i == id)
				return true;
		return false;
	}

	@Override
	public String boundsName()
	{
		return dz == ChemicalProcessorStructure.MIN_DZ && (joined & JOINED_LEFT) != 0 || dz == ChemicalProcessorStructure.MAX_DZ && (joined & JOINED_RIGHT) != 0
				? "chemical_processor_joined" : "chemical_processor";
	}

	boolean portServes(Capability<?> cap, EnumFacing side)
	{
		int port = getPort();
		boolean right;
		if(cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			right = port == ChemicalProcessorStructure.PORT_URANIUM || port == ChemicalProcessorStructure.PORT_REAGENT;
		else if(cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
			right = port == ChemicalProcessorStructure.PORT_WATER || port == ChemicalProcessorStructure.PORT_EFFLUENT || port == ChemicalProcessorStructure.PORT_SLURRY;
		else if(cap == CapabilityEnergy.ENERGY)
			right = port == ChemicalProcessorStructure.PORT_ENERGY;
		else
			return false;
		if(!right)
			return false;
		EnumFacing face = portWorldFace();
		return side == null || face == null || side == face;
	}

	@Override
	public boolean hasCapability(Capability<?> cap, EnumFacing side)
	{
		if(portServes(cap, side) && getMaster() != null)
			return true;
		return super.hasCapability(cap, side);
	}

	@Override
	public <T> T getCapability(Capability<T> cap, EnumFacing side)
	{
		if(portServes(cap, side))
		{
			TileChemicalProcessor m = getMaster();
			if(m != null)
			{
				int port = getPort();
				if(port == ChemicalProcessorStructure.PORT_URANIUM)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(new SlotPort(m.inventory, SLOT_URANIUM));
				if(port == ChemicalProcessorStructure.PORT_REAGENT)
					return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(new SlotPort(m.inventory, SLOT_REAGENT));
				if(port == ChemicalProcessorStructure.PORT_WATER)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.water);
				if(port == ChemicalProcessorStructure.PORT_EFFLUENT)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.recycled);
				if(port == ChemicalProcessorStructure.PORT_SLURRY)
					return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(m.slurry);
				if(port == ChemicalProcessorStructure.PORT_ENERGY)
					return CapabilityEnergy.ENERGY.cast(m.energy);
			}
		}
		return super.getCapability(cap, side);
	}

	/** Running sound: start-up once, then the loop (IE's tile sound, like its machines), shutdown once. */
	static final float SOUND_VOLUME = 1.0F, SOUND_PITCH = 1.0F;
	/** The loop comes in just before the 3.2 s start-up ends (its tail fades out under the loop). */
	static final int LOOP_DELAY_TICKS = 58;
	/** A machine that stops for less than this (between two cycles) keeps its sound going. */
	static final int STOP_GRACE_TICKS = 20;
	// client only
	boolean soundOn;
	int loopDelay, offTicks;
	final PumpSound pump = new PumpSound();
	/** The part that plays the pump: the slurry pump (generator) at the front left. */
	static final int PUMP_DX = -3, PUMP_DY = 0, PUMP_DZ = -3;

	boolean isPumpPart()
	{
		return dx == PUMP_DX && dy == PUMP_DY && dz == PUMP_DZ;
	}

	@Override
	public void update()
	{
		if(oldLayout)
		{
			if(!world.isRemote)
				comeApart();
			return;
		}
		if(!isMaster())
			joinedFromMaster();
		// parts with nothing to do on this side leave the tick list (TickRetire): the master, the output ports and the animated parts stay
		if(TickRetire.idle(this, world.isRemote ? isMaster() || isPumpPart() : isMaster() || getPort() == ChemicalProcessorStructure.PORT_SLURRY))
			return;
		if(world.isRemote)
		{
			if(isMaster())
			{
				updateSound();
				updateJoined();
				rotorSpeed += ((reacting() ? 1 : 0) - rotorSpeed) * 0.04F;
				rotorAngle = (rotorAngle + rotorSpeed * ROTOR_DEGREES_PER_TICK) % 360;
				steam();
			}
			else if(isPumpPart())
			{
				TileChemicalProcessor m = getMaster();
				pump.update(this, m != null && m.clientRunning && (m.clientFilling || m.clientDraining));
			}
			return;
		}
		if(getPort() == ChemicalProcessorStructure.PORT_SLURRY)
			pushSlurry();
		if(isMaster())
		{
			updateJoined();
			shareRow();
			process();
			if(state != STATE_RUNNING)
				energy.use(IDLE_PER_TICK);
			syncTankWindow();
		}
	}

	/** The reactor for the windows of the model and the sounds: level, step, reaction, what moves; sent when it changes. */
	void syncTankWindow()
	{
		if(world.getTotalWorldTime() % SYNC_TICKS != 0)
			return;
		int key = (((reactor * 64 / BATCH_WATER * 4 + phase) * (MIX_STEPS + 1) + mix()) * 2 + (filling ? 1 : 0)) * 4
				+ (draining ? 2 : 0) + (state == STATE_RUNNING ? 1 : 0);
		key = key * 2 + (energy.getEnergyStored() > 0 ? 1 : 0);
		if(key != sentWindow)
		{
			sentWindow = key;
			IBlockState st = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, st, st, 2);
		}
	}

	/** How far the reactor's liquid has turned from water into slurry, 0..MIX_STEPS. */
	int mix()
	{
		return phase == PHASE_DRAIN ? MIX_STEPS : phase == PHASE_REACT ? phaseTicks * MIX_STEPS / REACT_TICKS : 0;
	}

	/** A part of the old structure: gives back the block it replaced, and the items the machine held. */
	void comeApart()
	{
		boolean before = BlockChemicalProcessor.disassembling;
		BlockChemicalProcessor.disassembling = true;
		try
		{
			dropContents();
			if(originalState != null)
				MultiblockChemicalProcessor.restore(world, pos, originalState, originalNbt);
			else
				world.setBlockToAir(pos);
		}
		finally
		{
			BlockChemicalProcessor.disassembling = before;
		}
	}

	// ---------- machines side by side ----------
	/** The machine joined on this one's left (-1) or right (1), seen from the front; null when there is none. Master only. */
	TileChemicalProcessor neighbour(int side)
	{
		int[] w = ChemicalProcessorStructure.rotate(0, side * ChemicalProcessorStructure.WIDTH, MultiblockChemicalProcessor.turns(facing), mirrored);
		BlockPos p = pos.add(w[0], 0, w[1]);
		if(!world.isBlockLoaded(p))
			return null;
		TileEntity te = world.getTileEntity(p);
		if(!(te instanceof TileChemicalProcessor) || te.isInvalid())
			return null;
		TileChemicalProcessor m = (TileChemicalProcessor)te;
		return m.isMaster() && !m.oldLayout && m.facing == facing && m.mirrored == mirrored ? m : null;
	}

	/** Looks for neighbours now and then; a change goes to every part, and the client redraws them. */
	void updateJoined()
	{
		if(world.getTotalWorldTime() % JOIN_CHECK_TICKS != 0)
			return;
		int now = (neighbour(-1) != null ? JOINED_LEFT : 0) | (neighbour(1) != null ? JOINED_RIGHT : 0);
		if(now == joined)
			return;
		joined = now;
		BlockPos trigger = getTriggerPos();
		for(int y = ChemicalProcessorStructure.MIN_DY; y <= ChemicalProcessorStructure.MAX_DY; y++)
			for(int z = ChemicalProcessorStructure.MIN_DZ; z <= ChemicalProcessorStructure.MAX_DZ; z++)
				for(int x = ChemicalProcessorStructure.MIN_DX; x <= ChemicalProcessorStructure.MAX_DX; x++)
				{
					BlockPos p = MultiblockChemicalProcessor.toWorld(trigger, facing, mirrored, x, y, z);
					TileEntity te = ChemicalProcessorStructure.isPart(x, y, z) && world.isBlockLoaded(p) ? world.getTileEntity(p) : null;
					if(te instanceof TileChemicalProcessor)
						((TileChemicalProcessor)te).joined = now;
				}
		if(world.isRemote)
			world.markBlockRangeForRenderUpdate(pos.add(-3, -2, -3), pos.add(3, 3, 3));
	}

	/** A part that loads after its master asks it, before it leaves the tick list. */
	void joinedFromMaster()
	{
		TileChemicalProcessor m = getMaster();
		if(m == null || m.joined == joined)
			return;
		joined = m.joined;
		if(world.isRemote)
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	public int getJoined()
	{
		return joined;
	}

	/** The leftmost machine levels the row's water tanks and its recycled liquor tanks. */
	void shareRow()
	{
		if(world.getTotalWorldTime() % SHARE_TICKS != 0 || neighbour(-1) != null)
			return;
		TileChemicalProcessor m = neighbour(1);
		if(m == null)
			return;
		java.util.List<TileChemicalProcessor> row = new java.util.ArrayList<>();
		row.add(this);
		for(; m != null; m = m.neighbour(1))
			row.add(m);
		share(row, false);
		share(row, true);
	}

	FluidTank inTank(boolean liquor)
	{
		return liquor ? recycled : water;
	}

	/**
	 * What this machine's tank takes from the row: what it holds. Empty, the recycled liquor's takes any (null) and the
	 * water's only what its solids need, so acid for quartz does not end up in a machine that works with water.
	 */
	net.minecraftforge.fluids.Fluid wanted(boolean liquor)
	{
		FluidStack held = inTank(liquor).getFluid();
		if(held != null && held.amount > 0)
			return held.getFluid();
		return liquor ? null : liquidOf(phase == PHASE_FILL ? material : solidsMaterial(inventory.getStackInSlot(SLOT_URANIUM)));
	}

	/** Levels one liquid over each run of neighbours that take the same one. */
	static void share(java.util.List<TileChemicalProcessor> row, boolean liquor)
	{
		for(int from = 0, to; from < row.size(); from = to)
		{
			net.minecraftforge.fluids.Fluid fluid = row.get(from).wanted(liquor);
			for(to = from + 1; to < row.size(); to++)
			{
				net.minecraftforge.fluids.Fluid f = row.get(to).wanted(liquor);
				if(fluid == null)
					fluid = f;
				else if(f != null && f != fluid)
					break;
			}
			if(fluid == null || to - from < 2)
				continue;
			int[] amounts = new int[to - from], reserved = new int[to - from];
			for(int i = 0; i < amounts.length; i++)
			{
				TileChemicalProcessor m = row.get(from + i);
				amounts[i] = m.inTank(liquor).getFluidAmount();
				// a batch that is filling keeps the recycled liquor it was started with
				reserved[i] = liquor && m.phase == PHASE_FILL ? Math.min(amounts[i], Math.max(0, m.batchRecycled - m.reactor)) : 0;
			}
			int[] level = SharedTanks.level(amounts, reserved);
			for(int i = 0; i < level.length; i++)
				if(level[i] != amounts[i])
				{
					TileChemicalProcessor m = row.get(from + i);
					m.inTank(liquor).setFluid(level[i] > 0 ? new FluidStack(fluid, level[i]) : null);
					m.markDirty();
				}
		}
	}

	// ---------- client ----------
	boolean reacting()
	{
		return clientRunning && clientPhase == PHASE_REACT;
	}

	/** The stack's mouth, in template blocks from the trigger block's corner (boca-da-chamine in processamento-definitivo; the model's highest part is the motor). */
	static final double STACK_X = .5, STACK_Y = 6.06, STACK_Z = .45;

	/** Every machine has its stack, in a row too: it steams while its own batch reacts. */
	void steam()
	{
		java.util.Random r = world.rand;
		if(!reacting() || r.nextInt(4) != 0)
			return;
		int turns = MultiblockChemicalProcessor.turns(facing);
		int[] ex = ChemicalProcessorStructure.rotate(1, 0, turns, mirrored), ez = ChemicalProcessorStructure.rotate(0, 1, turns, mirrored);
		BlockPos t = getTriggerPos();
		double u = STACK_X - .5 + (r.nextDouble() - .5) * .2, v = STACK_Z - .5 + (r.nextDouble() - .5) * .2;
		world.spawnParticle(EnumParticleTypes.CLOUD, t.getX() + .5 + ex[0] * u + ez[0] * v, t.getY() + STACK_Y, t.getZ() + .5 + ex[1] * u + ez[1] * v,
				0, .03 + r.nextDouble() * .03, 0);
	}

	void process()
	{
		int before = state;
		filling = draining = false;
		if(world.isBlockPowered(getTriggerPos()) != redstoneInverted)
		{
			state = STATE_DISABLED;
			if(state != before)
				markDirty();
			return;
		}
		switch(phase)
		{
			case PHASE_IDLE:
				// A new batch: the hopper doses the solids (less reagent with recycled liquor), then the reactor fills
				int next = solidsMaterial(inventory.getStackInSlot(SLOT_URANIUM));
				if(next < 0)
					next = liquidOnlyMaterial();
				boolean plant = isPlant(next), acid = next == MAT_SILICA || plant;
				// a line 1 batch takes effluent for up to half its water; a plant batch takes all its second liquid
				int share = plant ? secondAmount(next) : acid || !savesReagent(recycled.getFluid()) ? 0 : recycledShare(recycled.getFluidAmount());
				int reagent = acid ? 0 : reagentFor(share, recycled.getFluid());
				boolean liquidOk = next >= 0 && water.getFluid() != null && INContent.isFluid(water.getFluid().getFluid(), liquidOf(next));
				boolean secondOk = share == 0 || !plant || recycled.getFluid() != null && INContent.isFluid(recycled.getFluid().getFluid(), secondOf(next))
						&& recycled.getFluidAmount() >= share;
				if(next < 0 || inventory.getStackInSlot(SLOT_URANIUM).getCount() < solidsFor(next) || inventory.getStackInSlot(SLOT_REAGENT).getCount() < reagent
						|| !secondOk || !liquidOk && share < batchTotal(next) || (liquidOk ? water.getFluidAmount() : 0) + share < FILL_PER_TICK)
					state = STATE_NO_INPUT;
				else if(slurry.getCapacity() - slurry.getFluidAmount() < outputAmount(next)
						|| slurry.getFluid() != null && slurry.getFluid().getFluid() != outputOf(next))
					state = STATE_OUTPUT_FULL;    // another material still in the output tank: it has to empty first
				else
				{
					material = next;
					inventory.extractItem(SLOT_URANIUM, solidsFor(next), false);
					inventory.extractItem(SLOT_REAGENT, reagent, false);
					batchRecycled = share;
					next(PHASE_FILL);
					state = STATE_RUNNING;
				}
				break;
			case PHASE_FILL:
				// The recycled liquor first, then the water
				int in = Math.min(FILL_PER_TICK, batchTotal(material) - reactor);
				FluidTank from = reactor < batchRecycled ? recycled : water;
				if(from == recycled)
					in = Math.min(in, batchRecycled - reactor);
				if(from.getFluidAmount() < in)
					state = STATE_NO_INPUT;
				else if(!energy.use(PUMP_ENERGY))
					state = STATE_NO_POWER;
				else
				{
					from.drainInternal(in, true);
					reactor += in;
					filling = true;
					phaseTicks++;
					state = STATE_RUNNING;
					if(reactor >= batchTotal(material))
						next(PHASE_REACT);
				}
				break;
			case PHASE_REACT:
				if(!energy.use(REACT_ENERGY))
					state = STATE_NO_POWER;
				else
				{
					state = STATE_RUNNING;
					if(++phaseTicks >= REACT_TICKS)
					{
						reactor = outputAmount(material);   // the reaction's volume change (a line 1 batch keeps its 8000 mB)
						next(PHASE_DRAIN);
					}
				}
				break;
			default:
				if(!energy.use(PUMP_ENERGY))
					state = STATE_NO_POWER;
				else
				{
					int out = slurry.fillInternal(new FluidStack(outputOf(material), Math.min(DRAIN_PER_TICK, reactor)), true);
					reactor -= out;
					draining = out > 0;
					phaseTicks++;
					state = out > 0 ? STATE_RUNNING : STATE_OUTPUT_FULL;
					if(reactor <= 0)
					{
						reactor = 0;
						next(PHASE_IDLE);
					}
				}
		}
		if(state != before || state == STATE_RUNNING)
			markDirty();
	}

	void next(int phase)
	{
		this.phase = phase;
		phaseTicks = 0;
	}

	/** The slurry port empties the tank into whatever accepts fluid on its face. */
	void pushSlurry()
	{
		TileChemicalProcessor m = getMaster();
		EnumFacing face = portWorldFace();
		if(m == null || face == null || m.slurry.getFluidAmount() <= 0)
			return;
		TileEntity out = loadedTile(world, pos.offset(face));
		if(out == null || !out.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite()))
			return;
		IFluidHandler target = out.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, face.getOpposite());
		if(target == null)
			return;
		FluidStack offer = m.slurry.drainInternal(SLURRY_PUSH_PER_TICK, false);
		int taken = offer == null ? 0 : target.fill(offer, true);
		if(taken > 0)
			m.slurry.drainInternal(taken, true);
	}

	/** Hammer on the redstone port: invert the redstone control, like IE's machines, and say so in the chat. */
	@Override
	public boolean hammerUseSide(EnumFacing side, EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		if(getPort() != ChemicalProcessorStructure.PORT_REDSTONE)
			return false;
		TileChemicalProcessor m = getMaster();
		if(m == null)
			return false;
		if(!world.isRemote)
		{
			m.toggleRedstone();
			player.sendStatusMessage(new TextComponentTranslation(m.redstoneInverted ? "chat.immersiveatomic.redstone.inverted" : "chat.immersiveatomic.redstone.normal"), false);
		}
		return true;
	}

	// ---------- for the interface (master only) ----------
	public IItemHandler getInventory()
	{
		return inventory;
	}

	/** The water's tank holds hydrofluoric acid (for quartz). */
	public boolean holdsAcid()
	{
		return water.getFluid() != null && water.getFluid().getFluid() != FluidRegistry.WATER;
	}

	public int getWater()
	{
		return water.getFluidAmount();
	}

	public int getRecycled()
	{
		return recycled.getFluidAmount();
	}

	/** Index in secondLiquids() (0: empty). */
	public int getRecycledType()
	{
		return indexOf(secondLiquids(), recycled.getFluid());
	}

	/** Index in firstLiquids(). */
	public int getWaterType()
	{
		return indexOf(firstLiquids(), water.getFluid());
	}

	public int getSlurry()
	{
		return slurry.getFluidAmount();
	}

	public int getEnergy()
	{
		return energy.getEnergyStored();
	}

	public void toggleRedstone()
	{
		redstoneInverted = !redstoneInverted;
		markDirty();
	}

	/** Contents that drop when the structure comes apart (fluids and energy are lost, like IE's tanks). */
	public void dropContents()
	{
		for(int i = 0; i < inventory.getSlots(); i++)
		{
			ItemStack s = inventory.getStackInSlot(i);
			if(!s.isEmpty())
				Block.spawnAsEntity(world, pos, s.copy());
			inventory.setStackInSlot(i, ItemStack.EMPTY);
		}
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		readPart(nbt);
		oldLayout = nbt.getInteger("layout") < LAYOUT_VERSION;
		originalState = nbt.hasKey("originalState") ? Block.getStateById(nbt.getInteger("originalState")) : null;
		originalNbt = nbt.hasKey("originalNbt") ? nbt.getCompoundTag("originalNbt") : null;
		if(nbt.hasKey("machine"))
		{
			NBTTagCompound m = nbt.getCompoundTag("machine");
			NBTTagCompound inv = m.getCompoundTag("inventory");
			inv.setInteger("Size", SLOTS); // 0.6.0 saved 2 slots; keep the handler at full size
			inventory.deserializeNBT(inv);
			water.readFromNBT(m.getCompoundTag("water"));
			recycled.readFromNBT(m.getCompoundTag("recycled"));
			batchRecycled = m.getInteger("batchRecycled");
			slurry.readFromNBT(m.getCompoundTag("slurry"));
			energy.set(m.getInteger("energy"));
			phase = m.getInteger("phase");
			material = m.getInteger("material");   // absent in machines from before: 0, the uranium
			phaseTicks = m.getInteger("phaseTicks");
			reactor = m.getInteger("reactor");
			state = m.getInteger("state");
			redstoneInverted = m.getBoolean("redstoneInverted");
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		super.writeToNBT(nbt);
		writePart(nbt);
		if(!oldLayout)
			nbt.setInteger("layout", LAYOUT_VERSION);
		if(originalState != null)
			nbt.setInteger("originalState", Block.getStateId(originalState));
		if(originalNbt != null)
			nbt.setTag("originalNbt", originalNbt);
		if(isMaster() || oldLayout)
		{
			NBTTagCompound m = new NBTTagCompound();
			m.setTag("inventory", inventory.serializeNBT());
			m.setTag("water", water.writeToNBT(new NBTTagCompound()));
			m.setTag("recycled", recycled.writeToNBT(new NBTTagCompound()));
			m.setInteger("batchRecycled", batchRecycled);
			m.setTag("slurry", slurry.writeToNBT(new NBTTagCompound()));
			m.setInteger("energy", energy.getEnergyStored());
			m.setInteger("phase", phase);
			m.setInteger("material", material);
			m.setInteger("phaseTicks", phaseTicks);
			m.setInteger("reactor", reactor);
			m.setInteger("state", state);
			m.setBoolean("redstoneInverted", redstoneInverted);
			nbt.setTag("machine", m);
		}
		return nbt;
	}

	/** The client only needs the part (and, on the master, the tank window), not the replaced block. */
	@Override
	public NBTTagCompound getUpdateTag()
	{
		NBTTagCompound nbt = super.writeToNBT(new NBTTagCompound());
		writeClient(nbt);
		return nbt;
	}

	@Override
	public void handleUpdateTag(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		readClient(nbt);
	}

	@Override
	public SPacketUpdateTileEntity getUpdatePacket()
	{
		NBTTagCompound nbt = new NBTTagCompound();
		writeClient(nbt);
		return new SPacketUpdateTileEntity(pos, 0, nbt);
	}

	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt)
	{
		int ox = dx, oy = dy, oz = dz;
		EnumFacing of = facing;
		boolean om = mirrored;
		readClient(pkt.getNbtCompound());
		// The model depends on the part, so redraw only when that changed (level updates come every few ticks)
		if(ox != dx || oy != dy || oz != dz || of != facing || om != mirrored)
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	void writeClient(NBTTagCompound nbt)
	{
		writePart(nbt);
		if(isMaster())
		{
			nbt.setInteger("reactor", reactor);
			nbt.setInteger("phase", phase);
			nbt.setInteger("mix", mix());
			nbt.setBoolean("filling", filling);
			nbt.setBoolean("draining", draining);
			nbt.setBoolean("running", state == STATE_RUNNING);
			nbt.setInteger("material", material);
			nbt.setBoolean("powered", energy.getEnergyStored() > 0);
		}
	}

	void readClient(NBTTagCompound nbt)
	{
		readPart(nbt);
		clientReactor = nbt.getInteger("reactor");
		clientPhase = nbt.getInteger("phase");
		clientMix = nbt.getInteger("mix");
		clientFilling = nbt.getBoolean("filling");
		clientDraining = nbt.getBoolean("draining");
		clientRunning = nbt.getBoolean("running");
		clientPowered = nbt.getBoolean("powered");
		clientMaterial = nbt.getInteger("material");
	}

	/** The machine's own sound runs while the agitator turns. */
	void updateSound()
	{
		boolean running = reacting();
		offTicks = running ? 0 : offTicks + 1;
		boolean on = running || soundOn && offTicks < STOP_GRACE_TICKS;
		if(on && !soundOn)
		{
			playOnce(INSounds.soundStart);
			loopDelay = LOOP_DELAY_TICKS;
		}
		else if(!on && soundOn)
			playOnce(INSounds.soundStop);
		soundOn = on;
		if(loopDelay > 0)
			loopDelay--;
		if(on && loopDelay == 0 && !isInvalid())
			immersiveatomic.client.TileSounds.revive(this);
		ImmersiveEngineering.proxy.handleTileSound(INSounds.soundLoop, this, on && loopDelay == 0 && !isInvalid(), SOUND_VOLUME, SOUND_PITCH);
	}

	/** IE's looping tile sound asks this every 2 s and ends the loop when it is false (or the tile is not an ISoundTile). */
	@Override
	public boolean shoudlPlaySound(String sound)
	{
		if(isPumpPart())
			return pump.shouldPlay(this, sound);
		return isMaster() && !isInvalid() && soundOn && loopDelay == 0 && INSounds.soundLoop.getSoundName().toString().equals(sound);
	}

	void playOnce(SoundEvent sound)
	{
		world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, sound, SoundCategory.BLOCKS, SOUND_VOLUME, SOUND_PITCH, false);
	}

	/** Stop the loop when the structure comes apart or the chunk unloads. */
	@Override
	public void invalidate()
	{
		super.invalidate();
		if(world != null && world.isRemote && isMaster())
			ImmersiveEngineering.proxy.handleTileSound(INSounds.soundLoop, this, false, SOUND_VOLUME, SOUND_PITCH);
		if(world != null && world.isRemote && isPumpPart())
			pump.stop(this);
	}

	@Override
	public void onChunkUnload()
	{
		super.onChunkUnload();
		if(world != null && world.isRemote && isMaster())
			ImmersiveEngineering.proxy.handleTileSound(INSounds.soundLoop, this, false, SOUND_VOLUME, SOUND_PITCH);
		if(world != null && world.isRemote && isPumpPart())
			pump.stop(this);
	}

	/** The master draws the agitator, the liquid and the panel's lights, well outside its own block. */
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		return isMaster() ? new AxisAlignedBB(pos.add(-3, -2, -3), pos.add(4, 6, 4)) : super.getRenderBoundingBox();
	}
}
