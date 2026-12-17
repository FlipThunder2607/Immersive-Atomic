package immersiveatomic.client.jei;

import java.util.Arrays;

import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileChemicalSeparator;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraftforge.fluids.FluidStack;

/**
 * One extraction batch and one stripping batch of the unit, with the amounts the tile uses (TileChemicalSeparator):
 * crude solution and stripping solution in, the solvent lost by the batch made up; chemical effluent and purified
 * solution out (the solvent goes round inside).
 */
public class ChemicalSeparatorRecipe implements IRecipeWrapper
{
	/** TileChemicalSeparator.MAT_*: the uranium's page and the zirconium's. */
	final int material;

	public ChemicalSeparatorRecipe()
	{
		this(TileChemicalSeparator.MAT_URANIUM);
	}

	public ChemicalSeparatorRecipe(int material)
	{
		this.material = material;
	}

	@Override
	public void getIngredients(IIngredients ingredients)
	{
		ingredients.setInputs(VanillaTypes.FLUID, Arrays.asList(
				new FluidStack(TileChemicalSeparator.crudeOf(material), TileChemicalSeparator.aAqueous(material)),
				new FluidStack(INContent.fluidStrippingSolution, TileChemicalSeparator.B_AQUEOUS),
				new FluidStack(INContent.fluidSolvent, TileChemicalSeparator.solventLoss(material))));
		ingredients.setOutputs(VanillaTypes.FLUID, Arrays.asList(
				new FluidStack(TileChemicalSeparator.effluentOf(material), TileChemicalSeparator.aAqueous(material)),
				new FluidStack(TileChemicalSeparator.purifiedOf(material), TileChemicalSeparator.B_AQUEOUS)));
	}

	@Override
	public void drawInfo(net.minecraft.client.Minecraft mc, int w, int h, int mx, int my)
	{
		JeiGraphite.info(mc, ChemicalSeparatorCategory.W, ticks(), Math.round(energy() / (float)ticks()));
	}

	/** Mixing both batches, then the pumps draining both settlers (each drains its two layers at once). */
	int energy()
	{
		int mixA = TileChemicalSeparator.A_FILL_TICKS;
		int mixB = TileChemicalSeparator.B_SOLVENT / TileChemicalSeparator.B_SOLVENT_RATE;
		int drainA = Math.max(TileChemicalSeparator.aAqueous(material), TileChemicalSeparator.A_SOLVENT) / TileChemicalSeparator.DRAIN_PER_TICK;
		int drainB = Math.max(TileChemicalSeparator.B_AQUEOUS, TileChemicalSeparator.B_SOLVENT) / TileChemicalSeparator.DRAIN_PER_TICK;
		return (mixA + mixB) * TileChemicalSeparator.MIXER_ENERGY + (drainA + drainB) * TileChemicalSeparator.PUMP_ENERGY;
	}

	/** One settler's round: filling, settling, draining (the two stages run side by side). */
	int ticks()
	{
		return TileChemicalSeparator.A_FILL_TICKS + TileChemicalSeparator.SETTLE_TICKS
				+ Math.max(TileChemicalSeparator.aAqueous(material), TileChemicalSeparator.A_SOLVENT) / TileChemicalSeparator.DRAIN_PER_TICK;
	}
}
