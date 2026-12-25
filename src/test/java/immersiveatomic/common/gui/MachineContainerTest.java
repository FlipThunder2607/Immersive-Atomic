package immersiveatomic.common.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import immersiveatomic.common.block.*;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.items.ItemStackHandler;

/** The machines' shared interface: shift click, and only changed values sent; then every machine's own opens and reads all its values. */
public class MachineContainerTest
{
	static int[] now = {5, 0};

	static class Fake extends MachineContainer
	{
		final int[] got = new int[2];

		/** Slot 0 of the inventory only takes what the machine puts there; slot 2 takes coal. */
		Fake(InventoryPlayer inv, ItemStackHandler items)
		{
			super(inv, null, items, () -> now.clone(), new int[]{0, 2}, new int[][]{{0, 0}, {20, 0}}, INV_X, INV_Y);
			read();
		}

		@Override protected void update(int id, int data) { got[id] = data; }
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		ItemStackHandler items = new ItemStackHandler(3)
		{
			@Override public boolean isItemValid(int slot, ItemStack s) { return slot == 2 && s.getItem() == Items.COAL; }

			@Override public ItemStack insertItem(int slot, ItemStack s, boolean simulate) { return isItemValid(slot, s) ? super.insertItem(slot, s, simulate) : s; }
		};
		InventoryPlayer inv = new InventoryPlayer(null);
		Fake c = new Fake(inv, items);
		check(c.inventorySlots.size() == 2 + 36 && c.got[0] == 5, "slots and first values");

		// Shift click: the output's coal goes to the player, the player's never into the output
		items.setStackInSlot(0, new ItemStack(Items.COAL, 10));
		inv.setInventorySlotContents(9, new ItemStack(Items.COAL, 60));
		c.transferStackInSlot(null, 2);
		check(items.getStackInSlot(0).getCount() == 10 && items.getStackInSlot(2).getCount() == 60 && inv.getStackInSlot(9).isEmpty(), "into the input only");
		c.transferStackInSlot(null, 0);
		check(items.getStackInSlot(0).isEmpty() && inv.getStackInSlot(8).getCount() == 10, "output to the player");
		inv.setInventorySlotContents(9, new ItemStack(Items.APPLE, 3));
		check(c.transferStackInSlot(null, 2).isEmpty() && inv.getStackInSlot(9).getCount() == 3, "nothing takes an apple");

		// Everything on the first look, then only what changed
		List<String> sent = new ArrayList<>();
		c.addListener(new IContainerListener()
		{
			@Override public void sendAllContents(Container k, NonNullList<ItemStack> l) { }
			@Override public void sendSlotContents(Container k, int slot, ItemStack s) { }
			@Override public void sendWindowProperty(Container k, int id, int v) { sent.add(id + "=" + v); }
			@Override public void sendAllWindowProperties(Container k, IInventory i) { }
		});
		check(sent.equals(Arrays.asList("1=0", "0=5", "3=0", "2=0")), "first: " + sent);
		sent.clear();
		c.detectAndSendChanges();
		check(sent.isEmpty(), "unchanged: " + sent);
		now[1] = 7;
		c.detectAndSendChanges();
		check(sent.equals(Arrays.asList("3=0", "2=7")) && c.got[1] == 7, "changed: " + sent);

		// More than a short holds, and below zero: as the network brings them
		Fake client = new Fake(inv, items);
		for(int v : new int[]{32768, 40000, 65536, 1000000, 100000000, -1, 0})
		{
			sent.clear();
			now[1] = v;
			c.detectAndSendChanges();
			for(String s : sent)
				client.updateProgressBar(Integer.parseInt(s.split("=")[0]), (short)Integer.parseInt(s.split("=")[1]));
			check(client.got[1] == v, v + " came as " + client.got[1]);
		}

		int[] slots = {2, 1, 0, 1, 2, 4, 1, 2, 0, 1, 4, 2, 5, 2, 2, 1};
		MachineContainer[] all = {new ContainerChemicalProcessor(inv, new TileChemicalProcessor()), new ContainerFilterPress(inv, new TileFilterPress()),
				new ContainerChemicalSeparator(inv, new TileChemicalSeparator()), new ContainerMetalExtractor(inv, new TileMetalExtractor()),
				new ContainerPrecipitationUnit(inv, new TilePrecipitationUnit()), new ContainerIndustrialDryer(inv, new TileIndustrialDryer()),
				new ContainerSulfuricAcidUnit(inv, new TileSulfuricAcidUnit()), new ContainerHFKiln(inv, new TileHFKiln()),
				new ContainerElectrolyzer(inv, new TileElectrolyzer()), new ContainerDeconversionUnit(inv, new TileDeconversionUnit()),
				new ContainerReductionUnit(inv, new immersiveatomic.common.block.TileReductionUnit()), new ContainerHydrofluorinator(inv, new immersiveatomic.common.block.TileHydrofluorinator()),
				new ContainerFluorinationUnit(inv, new immersiveatomic.common.block.TileFluorinationUnit()), new ContainerNeutralizer(inv, new immersiveatomic.common.block.TileNeutralizer()),
				new ContainerDownsCell(inv, new immersiveatomic.common.block.TileDownsCell()), new ContainerDistiller(inv, new immersiveatomic.common.block.TileDistiller())};
		for(int i = 0; i < all.length; i++)
			check(all[i].inventorySlots.size() == slots[i] + 36, all[i].getClass().getSimpleName() + " has " + (all[i].inventorySlots.size() - 36) + " slots");
		System.out.println("MachineContainerTest OK");
	}
}
