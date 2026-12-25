package immersiveatomic.client.jei;

import java.util.Arrays;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileIndustrialDryer;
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

/**
 * JEI pages of the Industrial Dryer in THE standard: wet concentrate | the machine | yellowcake, water. Two: on energy alone, the wells
 * empty, and with steam and stripping solution in them, which gives one more yellowcake every so many batches (under the others).
 */
public class IndustrialDryerCategory implements IRecipeCategory<IndustrialDryerCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".industrial_dryer";
	static final int W = 160, H = 78;
	/** The slots' items (their frames 2 px outside), the wells and the tank's frame. */
	static final int[] WELL_X = {8, 20};
	static final int WET_X = 36, CAKE_X = 112, WATER_X = 132, TANK_Y = 6, SLOT_Y = 23, CAKE_Y = 8, EXTRA_Y = 39, MODEL_X = 55, MODEL_W = 53;

	/** One batch in a hot chamber, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		final boolean supplied;

		public Recipe(boolean supplied)
		{
			this.supplied = supplied;
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ItemStack cakes = new ItemStack(IAContent.itemYellowcake, TileIndustrialDryer.YELLOWCAKE_PER_BATCH);
			ingredients.setInput(VanillaTypes.ITEM, new ItemStack(IAContent.itemWetConcentrate, TileIndustrialDryer.WET_PER_BATCH));
			ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(FluidRegistry.WATER, TileIndustrialDryer.WATER_PER_BATCH));
			if(!supplied)
			{
				ingredients.setOutput(VanillaTypes.ITEM, cakes);
				return;
			}
			ingredients.setOutputs(VanillaTypes.ITEM, Arrays.asList(cakes, new ItemStack(IAContent.itemYellowcake)));
			ingredients.setInputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(IAContent.fluidSteam, TileIndustrialDryer.STEAM_PER_TICK * TileIndustrialDryer.DRY_TICKS),
					new FluidStack(IAContent.fluidStrippingSolution, TileIndustrialDryer.SOLUTION_PER_BATCH)));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, w, TileIndustrialDryer.batchTicks(), TileIndustrialDryer.MOTOR_ENERGY + (supplied ? 0 : TileIndustrialDryer.HOLD_ENERGY));
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemIndustrialDryer);

	public IndustrialDryerCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.industrial_dryer.name");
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
		for(int x : WELL_X)
			JeiGraphite.blit(mc, ElectrolyzerCategory.WELL_SHEET, x, TANK_Y + 1, GuiStandard.WELL_X, GuiStandard.WELL_Y, GuiStandard.WELL_W, GuiStandard.WELL_H);   // the interfaces' own well
		g.slotFramed(mc, WET_X, SLOT_Y);
		g.slotFramed(mc, CAKE_X, CAKE_Y);
		g.slotFramed(mc, CAKE_X, EXTRA_Y);
		g.tankFramed(mc, WATER_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, WET_X - 1, SLOT_Y - 1);
		items.init(1, false, CAKE_X - 1, CAKE_Y - 1);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		if(recipe.supplied)
		{
			items.init(2, false, CAKE_X - 1, EXTRA_Y - 1);
			items.addTooltipCallback((slot, input, stack, tip) -> {
				if(slot == 2)
					tip.add(I18n.format("jei.immersiveatomic.industrial_dryer.extra", TileIndustrialDryer.FINES_EVERY));
			});
			for(int i = 0; i < WELL_X.length; i++)
				fluids.init(i, true, WELL_X[i] + 2, TANK_Y + 3, 7, 46, TileIndustrialDryer.SUPPLY_CAPACITY, false, null);
		}
		items.set(ingredients);
		fluids.init(2, false, WATER_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
