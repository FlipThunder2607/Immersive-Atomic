package immersiveatomic.client.jei;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileReductionUnit;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiFluidStackGroup;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** JEI page of the Reduction Unit in THE standard: yellowcake, hydrogen | the machine | uranium dioxide powder, water. */
public class ReductionUnitCategory implements IRecipeCategory<ReductionUnitCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".reduction_unit";
	static final int W = 160, H = 78;
	/** The slots' items (their frames 2 px outside) and the tanks' frames. */
	static final int YELLOWCAKE_X = 10, HYDROGEN_X = 30, POWDER_X = 112, WATER_X = 132, TANK_Y = 6, SLOT_Y = 23, MODEL_X = 51, MODEL_W = 58;

	/** One cycle, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ingredients.setInput(VanillaTypes.ITEM, new ItemStack(IAContent.itemYellowcake));
			ingredients.setInput(VanillaTypes.FLUID, new FluidStack(IAContent.fluidHydrogen, TileReductionUnit.HYDROGEN_PER_CYCLE));
			ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(IAContent.itemUraniumDioxide));
			ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(FluidRegistry.WATER, TileReductionUnit.WATER_PER_CYCLE));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, w, TileReductionUnit.CYCLE_TICKS, TileReductionUnit.ENERGY);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemReductionUnit);

	public ReductionUnitCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.reduction_unit.name");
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
		g.slotFramed(mc, YELLOWCAKE_X, SLOT_Y);
		g.tankFramed(mc, HYDROGEN_X, TANK_Y);
		g.slotFramed(mc, POWDER_X, SLOT_Y);
		g.tankFramed(mc, WATER_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, YELLOWCAKE_X - 1, SLOT_Y - 1);
		items.init(1, false, POWDER_X - 1, SLOT_Y - 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, HYDROGEN_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, false, WATER_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
