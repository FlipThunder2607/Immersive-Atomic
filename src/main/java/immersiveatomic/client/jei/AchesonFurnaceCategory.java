package immersiveatomic.client.jei;

import blusunrize.immersiveengineering.common.IEContent;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.AchesonRecipe;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.block.TileAchesonFurnace;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

public class AchesonFurnaceCategory implements IRecipeCategory<AchesonFurnaceCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".acheson_furnace";
	private static final int WIDTH = 160, HEIGHT = 78;
	private static final int[] X = {22, 43, 22, 43, 132, 132};
	private static final int[] Y = {8, 8, 32, 32, 8, 32};
	private final JeiGraphite graphite;
	private final IDrawable background, icon;
	private final ItemStack model = new ItemStack(IAContent.itemAchesonFurnace);

	public AchesonFurnaceCategory(IGuiHelper helper)
	{
		graphite = new JeiGraphite(helper);
		background = helper.createBlankDrawable(WIDTH, HEIGHT);
		icon = helper.createDrawableIngredient(model);
	}

	public static class Recipe implements IRecipeWrapper
	{
		private final AchesonRecipe recipe;

		public Recipe(AchesonRecipe recipe) { this.recipe = recipe; }

		private List<ItemStack> ore(String key, int count)
		{
			return OreDictionary.getOres(key).stream().map(stack -> {
				ItemStack copy = stack.copy();
				copy.setCount(count);
				return copy;
			}).collect(Collectors.toList());
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			List<ItemStack> electrode = Collections.singletonList(new ItemStack(IEContent.itemGraphiteElectrode));
			ingredients.setInputLists(VanillaTypes.ITEM, Arrays.asList(recipe.input.getSizedStackList(), ore("dustCoke", 1), electrode, electrode));
			ingredients.setInputs(VanillaTypes.FLUID, recipe.acid > 0 ? Arrays.asList(oil(), acid()) : Collections.singletonList(oil()));
			ingredients.setOutputs(VanillaTypes.ITEM, recipe.slag > 0 ? Arrays.asList(recipe.output, TileAchesonFurnace.slag(recipe.slag)) : Collections.singletonList(recipe.output));
		}

		/** What one item's share of the current wears out of the transformer's oil. */
		FluidStack oil()
		{
			return new FluidStack(IAPlantFluids.insulatingOil, OilWear.perCycle(OilWear.scaled(TileAchesonFurnace.CYCLE_TICKS * TileAchesonFurnace.ENERGY_PER_TICK, TileAchesonFurnace.OIL_WEAR)));
		}

		FluidStack acid()
		{
			return new FluidStack(IAContent.fluidHydrofluoricAcid, recipe.acid);
		}

		@Override
		public void drawInfo(Minecraft mc, int width, int height, int mx, int my)
		{
			JeiGraphite.info(mc, WIDTH, TileAchesonFurnace.CYCLE_TICKS, TileAchesonFurnace.ENERGY_PER_TICK);
		}
	}

	@Override public String getUid() { return UID; }
	@Override public String getTitle() { return I18n.format("tile.immersiveatomic.acheson_furnace.name"); }
	@Override public String getModName() { return "Immersive Atomic"; }
	@Override public IDrawable getBackground() { return background; }
	@Override public IDrawable getIcon() { return icon; }

	@Override
	public void drawExtras(Minecraft mc)
	{
		JeiGraphite.panel(mc, WIDTH, HEIGHT);
		for(int i = 0; i < X.length; i++)
			graphite.slotFramed(mc, X[i] + 2, Y[i] + 2);
		JeiGraphite.blit(mc, ElectrolyzerCategory.WELL_SHEET, 8, 7, GuiStandard.WELL_X, GuiStandard.WELL_Y, GuiStandard.WELL_W, GuiStandard.WELL_H);
		graphite.tankFramed(mc, 65, 6);
		JeiGraphite.model(mc, model, 86, 6, 45, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe wrapper, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		for(int i = 0; i < X.length; i++)
			items.init(i, i < 4, X[i] + 1, Y[i] + 1);
		items.set(ingredients);
		items.addTooltipCallback((id, input, stack, tooltip) -> {
			if(id == 2 || id == 3)
				tooltip.add(I18n.format("jei.immersiveatomic.acheson_furnace.electrode"));
		});
		layout.getFluidStacks().init(0, true, 67, 8, 16, 47, Math.max(1, wrapper.recipe.acid), false, graphite.gaugeFramed);
		layout.getFluidStacks().init(1, true, 10, 9, 7, 46, 20, false, null);          // a small scale, or an item's few mB would not show
		if(wrapper.recipe.acid > 0)
			layout.getFluidStacks().set(0, wrapper.acid());
		layout.getFluidStacks().set(1, wrapper.oil());
	}
}

