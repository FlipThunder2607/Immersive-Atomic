package immersiveatomic.client.jei;

import java.util.Arrays;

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
	/** TileChemicalSeparator.MAT_*: the uranium's page, the zirconium's and the cresol's. */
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
				new FluidStack(TileChemicalSeparator.strippingOf(material), TileChemicalSeparator.bAqueous(material)),
				new FluidStack(TileChemicalSeparator.solventOf(material), TileChemicalSeparator.solventLoss(material))));
		ingredients.setOutputs(VanillaTypes.FLUID, Arrays.asList(
				new FluidStack(TileChemicalSeparator.effluentOf(material), TileChemicalSeparator.effluentAmount(material)),
				new FluidStack(TileChemicalSeparator.purifiedOf(material), TileChemicalSeparator.purifiedAmount(material))));
	}

	@Override
	public void drawInfo(net.minecraft.client.Minecraft mc, int w, int h, int mx, int my)
	{
		JeiGraphite.info(mc, ChemicalSeparatorCategory.W, TileChemicalSeparator.batchTicks(material), Math.round(TileChemicalSeparator.batchEnergy(material) / (float)TileChemicalSeparator.batchTicks(material)));
	}
}
