package immersiveatomic.client.jei;

import java.util.Arrays;

import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileFilterPress;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/**
 * One batch of the Filtration Unit, with the amounts the tile uses (TileFilterPress): uranium slurry (crude solution
 * and residue), neutralized sludge (water and neutralization cake), or the cloths' wash every WASH_EVERY batches
 * (stripping solution in, chemical effluent and one wet residue out).
 */
public class FilterPressRecipe implements IRecipeWrapper
{
	public static final int SLURRY = 0, SLUDGE = 1, WASH = 2;
	final int kind;

	public FilterPressRecipe(int kind)
	{
		this.kind = kind;
	}

	@Override
	public void getIngredients(IIngredients ingredients)
	{
		if(kind == WASH)
		{
			ingredients.setInput(VanillaTypes.FLUID, new FluidStack(INContent.fluidStrippingSolution, TileFilterPress.WASH_WATER));
			ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(INContent.itemResidue));
			ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(INContent.fluidEffluent, TileFilterPress.WASH_WATER));
			return;
		}
		boolean sludge = kind == SLUDGE;
		// The cloths are worn, not used up: listed so they show the machine among their uses
		ingredients.setInput(VanillaTypes.ITEM, new ItemStack(INContent.itemFilter));
		ingredients.setInput(VanillaTypes.FLUID, new FluidStack(sludge ? INContent.fluidSludge : INContent.fluidSlurry, TileFilterPress.BATCH));
		ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(sludge ? INContent.itemCake : INContent.itemResidue, TileFilterPress.RESIDUE_PER_BATCH));
		ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(sludge ? FluidRegistry.WATER : INContent.fluidCrudeSolution, TileFilterPress.SOLUTION_PER_BATCH));
	}

	@Override
	public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
	{
		int t = kind == WASH ? TileFilterPress.WASH_TICKS : ticks();
		int perTick = kind == WASH ? TileFilterPress.WASH_ENERGY : Math.round(energy() / (float)ticks());
		if(kind != WASH)
			FilterPressCategory.clothSlot(mc);
		JeiGraphite.info(mc, FilterPressCategory.W, t, perTick);
	}

	/** Energy of one batch: pump, both actuator strokes, filtering. */
	public static int energy()
	{
		return TileFilterPress.PUMP_ENERGY * TileFilterPress.PRESSURIZE_TICKS + TileFilterPress.ACTUATOR_ENERGY * (TileFilterPress.CLOSE_TICKS + TileFilterPress.OPEN_MOVE_TICKS)
				+ TileFilterPress.FILTER_ENERGY * TileFilterPress.FILTER_TICKS;
	}

	/** Ticks of one batch once the machine is running (the pump works during the previous batch). */
	public static int ticks()
	{
		return TileFilterPress.CLOSE_TICKS + TileFilterPress.FILTER_TICKS + TileFilterPress.OPEN_TICKS;
	}
}
