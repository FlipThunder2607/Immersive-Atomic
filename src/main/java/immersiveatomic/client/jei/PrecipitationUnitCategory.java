package immersiveatomic.client.jei;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TilePrecipitationUnit;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiFluidStackGroup;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

/**
 * JEI page of the Precipitation Unit in THE standard (05/12/2026): solution, agent > the machine's 3D model > wet
 * concentrate (or the material's precipitate), liquor or effluent; the plaque with the batch's time (fill aside) and
 * its mean IF per tick. One page per material.
 */
public class PrecipitationUnitCategory implements IRecipeCategory<PrecipitationUnitRecipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".precipitation_unit";
	static final int W = 160, H = 78, TANK_Y = 6, SLOT_Y = 21;
	static final int SOLUTION_X = 8, AGENT_X = 30, PRODUCT_X = 110, LIQUID_X = 132, MODEL_X = 51, MODEL_W = 58;

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemPrecipitationUnit);

	public PrecipitationUnitCategory(IGuiHelper helper)
	{
		g = new JeiGraphite(helper);
		background = helper.createBlankDrawable(W, H);
		icon = helper.createDrawableIngredient(model);
	}

	@Override
	public String getUid()
	{
		return UID;
	}

	@Override
	public String getTitle()
	{
		return I18n.format("tile.immersiveatomic.precipitation_unit.name");
	}

	@Override
	public String getModName()
	{
		return "Immersive Atomic";
	}

	@Override
	public IDrawable getBackground()
	{
		return background;
	}

	@Override
	public IDrawable getIcon()
	{
		return icon;
	}

	@Override
	public void drawExtras(Minecraft mc)
	{
		JeiGraphite.panel(mc, W, H);
		g.tankFramed(mc, SOLUTION_X, TANK_Y);
		g.slotFramed(mc, AGENT_X + 2, SLOT_Y + 2);
		g.slotFramed(mc, PRODUCT_X + 2, SLOT_Y + 2);
		g.tankFramed(mc, LIQUID_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
		JeiGraphite.info(mc, W, PrecipitationUnitRecipe.ticks(), PrecipitationUnitRecipe.energy() / PrecipitationUnitRecipe.ticks());
	}

	@Override
	public void setRecipe(IRecipeLayout layout, PrecipitationUnitRecipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, AGENT_X + 1, SLOT_Y + 1);
		items.init(1, false, PRODUCT_X + 1, SLOT_Y + 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, SOLUTION_X + 2, TANK_Y + 2, 16, 47, TilePrecipitationUnit.BATCH_SOLUTION, false, g.gaugeFramed);
		fluids.init(1, false, LIQUID_X + 2, TANK_Y + 2, 16, 47, TilePrecipitationUnit.BATCH_SOLUTION, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
