package immersiveatomic.common.block;

import immersiveatomic.common.IAContent;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.registry.GameRegistry;

import static immersiveatomic.common.block.TileDeconversionUnit.*;

/** The Deconversion Unit's cycle and its filters: the dust, the steam that blows it off, the slower cycles without it. */
public class DeconversionCycleTest
{
	public static class Master extends TileDeconversionUnit
	{
		@Override public boolean isMaster() { return true; }

		@Override boolean signalled() { return false; }
	}

	static Fluid fluid(String name)
	{
		Fluid f = new Fluid(name, new ResourceLocation("test"), new ResourceLocation("test"));
		FluidRegistry.registerFluid(f);
		return f;
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	static int oxide(TileDeconversionUnit t)
	{
		return t.inventory.getStackInSlot(SLOT_OXIDE).getCount();
	}

	/** One cycle with so much steam in the tank: its length in ticks; the acid is taken away first. */
	static int cycle(TileDeconversionUnit t, int steam)
	{
		t.uf6.setFluid(new FluidStack(IAContent.fluidUF6Depleted, UF6_PER_CYCLE));
		t.steam.setFluid(new FluidStack(IAContent.fluidSteam, steam));
		t.hf.setFluid(null);
		int ticks = 0;
		do
		{
			t.energy.set(ENERGY_CAPACITY);
			t.process();
			check(t.state == STATE_RUNNING, "It stopped: state " + t.state);
		}
		while(++ticks < 10000 && t.progress > 0);
		check(t.uf6.getFluidAmount() == 0 && t.hf.getFluidAmount() == HF_PER_CYCLE, "A cycle takes its hexafluoride and gives its acid");
		return ticks;
	}

	static TileDeconversionUnit clogged()
	{
		TileDeconversionUnit t = new Master();
		t.dust = DUST_FULL;
		return t;
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		IAContent.fluidUF6Depleted = fluid("test_depleted");
		IAContent.fluidSteam = fluid("test_steam");
		IAContent.fluidHydrofluoricAcid = fluid("test_acid");
		IAContent.itemDepletedUraniumOxide = Items.COAL;
		int plenty = STEAM_PER_CYCLE + STEAM_PER_CLEANING;

		TileDeconversionUnit t = new Master();
		for(int n = 1; n <= DUST_FULL; n++)
		{
			check(cycle(t, plenty) == CYCLE_TICKS, "Cycle " + n + " at full speed");
			check(t.dust == n && oxide(t) == n * OXIDE_PER_CYCLE && t.steam.getFluidAmount() == STEAM_PER_CLEANING, "Cycle " + n + ": dust " + t.dust + ", oxide " + oxide(t));
		}
		int before = oxide(t);
		check(t.dustSignal() == 15, "The comparator's 15 with the filters full");
		check(cycle(t, plenty) == CYCLE_TICKS && t.dust == 1 && t.steam.getFluidAmount() == 0, "Blown clean, with its own steam, before the next cycle, which runs at full speed");
		check(oxide(t) == before + OXIDE_PER_CYCLE + OXIDE_PER_CLEANING, "The dust comes back as one oxide");

		t = clogged();
		check(cycle(t, plenty - 1) == CLOGGED_TICKS && t.dust == DUST_FULL && oxide(t) == OXIDE_PER_CYCLE, "Short of steam it only runs slower, and keeps the dust");
		check(CLOGGED_TICKS > CYCLE_TICKS, "Slower is longer");
		check(cycle(t, plenty) == CYCLE_TICKS && t.dust == 1, "With the steam back it cleans itself");

		t = clogged();
		t.inventory.setStackInSlot(SLOT_OXIDE, new ItemStack(Items.COAL, 64 - OXIDE_PER_CYCLE));
		check(cycle(t, plenty) == CLOGGED_TICKS && t.dust == DUST_FULL && oxide(t) == 64 && t.steam.getFluidAmount() == STEAM_PER_CLEANING, "No room for the oxide: no cleaning, nothing lost");

		t = clogged();
		t.steam.setFluid(new FluidStack(IAContent.fluidSteam, 16000));
		for(int i = 0; i < 100; i++)
			t.process();
		check(t.dust == DUST_FULL && t.steam.getFluidAmount() == 16000 && t.state == STATE_NO_INPUT, "It cleans only when a cycle can start");

		NBTTagCompound client = new NBTTagCompound();
		t.dust = 7;
		t.writeClient(client);
		TileDeconversionUnit seen = new Master();
		seen.clientDust = DUST_FULL;
		seen.readClient(client);
		check(seen.clientDust == 7 && seen.blowing > 0, "The client sees the dust go, with the steam");
		GameRegistry.registerTileEntity(Master.class, new ResourceLocation("immersiveatomic", "test_deconversion"));
		NBTTagCompound saved = t.writeToNBT(new NBTTagCompound());
		TileDeconversionUnit loaded = new Master();
		loaded.readFromNBT(saved);
		check(loaded.dust == 7 && loaded.steam.getFluidAmount() == 16000, "The dust is saved");
		saved.getCompoundTag("machine").removeTag("dust");
		loaded.readFromNBT(saved);
		check(loaded.dust == 0, "A machine saved before has clean filters");
		System.out.println("DeconversionCycleTest OK");
	}
}
