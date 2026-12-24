package immersiveatomic.common.block;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import immersiveatomic.common.AchesonRecipe;
import immersiveatomic.common.gui.ContainerAchesonFurnace;
import immersiveatomic.common.item.ItemUHPElectrode;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;

import static immersiveatomic.common.block.TileAchesonFurnace.*;

public class AchesonInventoryTest
{
	public static class Master extends TileAchesonFurnace
	{
		@Override public boolean isMaster() { return true; }
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		net.minecraft.tileentity.TileEntity.register("acheson_test", Master.class);
		TileAchesonFurnace tile = new Master();
		ItemStackHandler current = tile.getInventory();
		if(current.getSlots() != SLOTS || ContainerAchesonFurnace.X.length != SLOTS)
			throw new AssertionError("The inventory and the screen must have the same machine slots");

		OreDictionary.registerOre("achesonTestMaterial", Items.STICK);
		current.setStackInSlot(0, new ItemStack(Items.STICK, 3));
		current.setStackInSlot(1, new ItemStack(Items.COAL, 64));
		current.setStackInSlot(11, new ItemStack(Items.STICK, 5));
		if(tile.take(MATERIAL, COKE, new IngredientStack("achesonTestMaterial"), 8, true) != 0
				|| current.getStackInSlot(0).getCount() != 3)
			throw new AssertionError("Simulation must count matching stacks without consuming them");
		if(tile.take(MATERIAL, COKE, new IngredientStack("achesonTestMaterial"), 8, false) != 0
				|| !current.getStackInSlot(0).isEmpty() || !current.getStackInSlot(11).isEmpty()
				|| current.getStackInSlot(1).getCount() != 64)
			throw new AssertionError("The batch must consume only matching ingredients across the entire grid");

		current.setStackInSlot(OUTPUT, new ItemStack(Items.IRON_INGOT, 60));
		current.setStackInSlot(OUTPUT + 1, new ItemStack(Items.COAL, 64));
		current.setStackInSlot(OUTPUT + 2, new ItemStack(Items.IRON_INGOT, 60));
		ItemStack product = new ItemStack(Items.IRON_INGOT, 8);
		if(tile.storeProduct(product, true) != 0 || current.getStackInSlot(OUTPUT).getCount() != 60)
			throw new AssertionError("Output simulation must find space across stacks without changing them");
		if(tile.storeProduct(product, false) != 0 || current.getStackInSlot(OUTPUT).getCount() != 64
				|| current.getStackInSlot(OUTPUT + 2).getCount() != 64)
			throw new AssertionError("Products must fill both compatible output stacks");
		for(int slot = OUTPUT + 3; slot < BYPRODUCT; slot++)
			current.setStackInSlot(slot, new ItemStack(Items.COAL, 64));
		if(tile.storeProduct(product, true) != 8 || !current.getStackInSlot(BYPRODUCT).isEmpty())
			throw new AssertionError("Full product slots must block the next batch");

		// The material port shares what comes in evenly
		AchesonRecipe.RECIPES.add(new AchesonRecipe(new ItemStack(Items.DIAMOND), new IngredientStack(new ItemStack(Items.BRICK)), 0, 0, true));
		for(int slot = 0; slot < COKE; slot++)
			current.setStackInSlot(slot, ItemStack.EMPTY);
		ItemStack bricks = new ItemStack(Items.BRICK, 60);
		if(!tile.materialIn.insertItem(0, bricks, true).isEmpty() || !current.getStackInSlot(0).isEmpty())
			throw new AssertionError("A simulated delivery must fit and change nothing");
		tile.materialIn.insertItem(0, bricks, false);
		for(int slot = 0; slot < COKE; slot++)
			expect(current.getStackInSlot(slot).getCount(), 5, "slot " + slot);
		for(int i = 0; i < 12; i++)
			tile.materialIn.insertItem(0, new ItemStack(Items.BRICK, 64), false);
		expect(tile.materialIn.insertItem(0, new ItemStack(Items.BRICK, 5), true).getCount(), 5, "what a full furnace sends back");

		// Spreading keeps every item and puts all the slots to work
		AchesonRecipe.RECIPES.add(new AchesonRecipe(new ItemStack(Items.DIAMOND), new IngredientStack(new ItemStack(Items.CLAY_BALL)), 0, 0, false));
		for(int slot = 0; slot < COKE; slot++)
			current.setStackInSlot(slot, ItemStack.EMPTY);
		current.setStackInSlot(3, new ItemStack(Items.BRICK, 64));
		tile.spread(false);
		expect(count(current, Items.BRICK), 64, "bricks after spreading");
		for(int slot = 0; slot < COKE; slot++)
			if(current.getStackInSlot(slot).getCount() < 5)
				throw new AssertionError("Slot " + slot + " got no share");
		ItemStack clay = new ItemStack(Items.CLAY_BALL, 64);
		expect(tile.materialIn.insertItem(0, clay, true).getCount(), 0, "clay offered to a furnace full of bricks");
		expect(count(current, Items.BRICK), 64, "bricks after a simulated delivery");
		expect(tile.materialIn.insertItem(0, clay, false).getCount(), 0, "clay sent back");
		tile.spread(true);
		expect(count(current, Items.BRICK), 64, "bricks next to the clay");
		expect(count(current, Items.CLAY_BALL), 64, "clay");
		int clays = 0;
		for(int slot = 0; slot < COKE; slot++)
			clays += current.getStackInSlot(slot).getItem() == Items.CLAY_BALL ? 1 : 0;
		expect(clays, 6, "slots for half of the material");
		for(int slot = 0; slot < COKE; slot++)
			current.setStackInSlot(slot, new ItemStack(slot < 7 ? Items.BRICK : Items.CLAY_BALL, slot == 0 ? 1 : 64));
		tile.spread(true);
		expect(count(current, Items.BRICK), 6 * 64 + 1, "bricks in a full furnace");
		expect(count(current, Items.CLAY_BALL), 5 * 64, "clay in a full furnace");

		// An item that has to stop (here: no coke) keeps how far it was, on the bar and through a reload
		tile.plan();
		for(int slot = 0; slot < COKE; slot++)
			tile.progress[slot] = CYCLE_TICKS / 2;
		tile.plan();
		expect(tile.actives, 0, "items running without coke");
		expect(tile.progress[5], CYCLE_TICKS / 2, "progress of a stopped item");
		expect(tile.guiValues()[4 + 5], BAR / 2, "bar of a stopped item");
		// The oil, as the save and the interface carry it (a stand-in fluid: ours is not registered in this test)
		tile.oil.setFluid(new FluidStack(FluidRegistry.WATER, 900));
		tile.oilWear.energy = 700;
		expect(tile.guiValues()[4 + COKE], 900, "oil in the interface");
		TileAchesonFurnace loaded = new Master();
		loaded.readFromNBT(tile.writeToNBT(new NBTTagCompound()));
		loaded.plan();
		expect(loaded.oil.getFluidAmount(), 900, "oil after a reload");
		expect(loaded.oilWear.energy, 700, "oil wear after a reload");
		expect(loaded.progress[5], CYCLE_TICKS / 2, "progress after a reload");
		electrodes();
	}

	/** The UHP electrode: its wear, its renewal (a worn one only), its supply, and the tank changing from one fluid to another. */
	private static void electrodes()
	{
		blusunrize.immersiveengineering.common.items.ItemGraphiteElectrode.electrodeMaxDamage = 96000;
		Item uhp = new ItemUHPElectrode();
		net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.register(uhp);
		ItemStack worn = new ItemStack(uhp);
		int life = worn.getMaxDamage();
		expect(life, 8 * blusunrize.immersiveengineering.common.items.ItemGraphiteElectrode.electrodeMaxDamage, "life");
		worn.setItemDamage(life - 1);
		expect(new ItemStack(worn.writeToNBT(new NBTTagCompound())).getItemDamage(), life - 1, "wear after a reload");
		if(!ItemUHPElectrode.isGraphite(worn) || worn.copy().attemptDamageItem(1, new java.util.Random(), null) || !worn.copy().attemptDamageItem(2, new java.util.Random(), null))
			throw new AssertionError("It must break right after its whole life");

		AchesonRecipe.RECIPES.add(new AchesonRecipe(new ItemStack(uhp), new IngredientStack(worn.copy()), new IngredientStack(new ItemStack(Items.FLINT, 2)), FluidRegistry.WATER, 250, 0, true));
		AchesonRecipe.RECIPES.add(new AchesonRecipe(new ItemStack(Items.DIAMOND), new IngredientStack(new ItemStack(Items.BONE)), new IngredientStack(new ItemStack(Items.FLINT)), FluidRegistry.LAVA, 60, 0, true));
		if(AchesonRecipe.of(new ItemStack(uhp)) != null || AchesonRecipe.of(worn) == null)
			throw new AssertionError("Only a worn electrode is renewed");

		TileAchesonFurnace tile = new Master();
		ItemStackHandler in = tile.getInventory();
		in.setStackInSlot(0, worn.copy());
		in.setStackInSlot(1, worn.copy());
		in.setStackInSlot(COKE, new ItemStack(Items.FLINT, 1));
		in.setStackInSlot(COKE + 1, new ItemStack(Items.FLINT, 2));
		tile.plan();
		expect(tile.actives, 0, "running without the fluid");
		FluidTank tank = tile.acid;
		expect(tank.fill(new FluidStack(FluidRegistry.LAVA, 600), true), 600, "the other fluid");
		tile.plan();
		expect(tile.actives, 0, "running on the wrong fluid");
		expect(tank.fill(new FluidStack(FluidRegistry.WATER, 1000), true), 0, "a second fluid over a full batch");
		tank.drainInternal(560, true);
		expect(tank.fill(new FluidStack(FluidRegistry.WATER, 1000), false), 1000, "simulated over a useless rest");
		expect(tank.getFluidAmount(), 40, "the rest after a simulation");
		expect(tank.fill(new FluidStack(FluidRegistry.WATER, 1000), true), 1000, "over a useless rest");
		tile.plan();
		expect(tile.actives, 1, "electrodes with three supplies for two each");
		for(int slot = 0; slot < 2; slot++)
			if(tile.active[slot])
				tile.finish(slot);
		expect(tank.getFluidAmount(), 750, "binder left");
		expect(in.getStackInSlot(COKE).getCount() + in.getStackInSlot(COKE + 1).getCount(), 1, "supply left");
		if(in.getStackInSlot(OUTPUT).getItem() != uhp || in.getStackInSlot(OUTPUT).isItemDamaged())
			throw new AssertionError("A renewed electrode is whole");

		// they do not stack: spreading and the port keep each one, with its own wear, in a slot of its own
		ItemStack other = worn.copy();
		other.setItemDamage(5);
		for(int slot = 0; slot < SLOTS; slot++)
			in.setStackInSlot(slot, ItemStack.EMPTY);
		in.setStackInSlot(0, worn.copy());
		in.setStackInSlot(1, worn.copy());
		in.setStackInSlot(2, other.copy());
		for(int slot = 3; slot < COKE - 1; slot++)
			in.setStackInSlot(slot, new ItemStack(Items.BONE, slot));
		expect(tile.materialIn.insertItem(0, worn.copy(), false).getCount(), 0, "an electrode through the port");
		tile.spread(false);
		tile.spread(true);
		int alike = 0, others = 0;
		for(int slot = 0; slot < COKE; slot++)
			if(in.getStackInSlot(slot).getItem() == uhp)
			{
				expect(in.getStackInSlot(slot).getCount(), 1, "electrodes in slot " + slot);
				if(in.getStackInSlot(slot).getItemDamage() == 5)
					others++;
				else if(in.getStackInSlot(slot).getItemDamage() == life - 1)
					alike++;
			}
		expect(alike, 3, "electrodes alike after spreading");
		expect(others, 1, "the electrode with another wear");

		// no more at once than the output has room for
		for(int slot = 0; slot < COKE; slot++)
			in.setStackInSlot(slot, worn.copy());
		in.setStackInSlot(COKE, new ItemStack(Items.FLINT, 64));
		tank.fill(new FluidStack(FluidRegistry.WATER, 16000), true);
		tile.plan();
		expect(tile.actives, BYPRODUCT - OUTPUT, "electrodes at once");
		boolean[] ran = tile.active.clone();
		for(int slot = 0; slot < COKE; slot++)
			if(ran[slot])
				tile.finish(slot);
		for(int slot = OUTPUT; slot < BYPRODUCT; slot++)
			expect(in.getStackInSlot(slot).getItem() == uhp ? in.getStackInSlot(slot).getCount() : 0, 1, "electrodes in output " + slot);
		tile.plan();
		expect(tile.actives, 0, "electrodes with the output full");

		// IE's: only a whole one becomes a UHP
		Item ie = new blusunrize.immersiveengineering.common.items.ItemGraphiteElectrode();
		blusunrize.immersiveengineering.common.items.ItemGraphiteElectrode.electrodeMaxDamage = 96000;
		if(ie.getRegistryName() == null)
			ie.setRegistryName("minecraft", "test_electrode");
		if(!net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.containsValue(ie))
			net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.register(ie);
		AchesonRecipe.RECIPES.add(new AchesonRecipe(new ItemStack(uhp), new IngredientStack(new ItemStack(ie)), 0, 0, true));
		ItemStack used = new ItemStack(ie);
		if(AchesonRecipe.of(used) == null)
			throw new AssertionError("A whole IE electrode is taken");
		used.setItemDamage(100);
		if(AchesonRecipe.of(used) != null)
			throw new AssertionError("A worn IE electrode is not");
	}

	private static int count(ItemStackHandler inventory, Item item)
	{
		int n = 0;
		for(int slot = 0; slot < COKE; slot++)
			n += inventory.getStackInSlot(slot).getItem() == item ? inventory.getStackInSlot(slot).getCount() : 0;
		return n;
	}

	private static void expect(int got, int wanted, String what)
	{
		if(got != wanted)
			throw new AssertionError(what + ": " + got + ", expected " + wanted);
	}
}
