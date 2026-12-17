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
	public static final int SLURRY = 0, SLUDGE = 1, WASH = 2, CLAY_OIL = 3, PHOSPHORIC = 4;
	final int kind;

	public FilterPressRecipe(int kind)
	{
		this.kind = kind;
	}

	@Override
	public void getIngredients(IIngredients ingredients)
	{
		int feed = kind == SLUDGE ? TileFilterPress.FEED_SLUDGE : kind == CLAY_OIL ? TileFilterPress.FEED_CLAY_OIL
				: kind == PHOSPHORIC ? TileFilterPress.FEED_PHOSPHORIC : TileFilterPress.FEED_SLURRY;
		// The cloths are worn, not used up: listed so they show the machine among their uses
		ingredients.setInput(VanillaTypes.ITEM, new ItemStack(INContent.itemFilter));
		ingredients.setInput(VanillaTypes.FLUID, new FluidStack(TileFilterPress.feedFluid(feed), TileFilterPress.BATCH));
		ingredients.setOutput(VanillaTypes.ITEM, TileFilterPress.solidOf(feed, TileFilterPress.RESIDUE_PER_BATCH));
		ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(TileFilterPress.liquidOf(feed), TileFilterPress.SOLUTION_PER_BATCH));
	}

	@Override
	public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
	{
		FilterPressCategory.clothSlot(mc);
		JeiGraphite.info(mc, FilterPressCategory.W, ticks(), Math.round(energy() / (float)ticks()));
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
