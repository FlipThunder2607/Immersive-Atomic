package immersiveatomic.client.jei;

import blusunrize.immersiveengineering.common.IEContent;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.AchesonRecipe;
import immersiveatomic.common.INContent;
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
	private static final int[] X = {8, 30, 8, 30, 132, 132};
	private static final int[] Y = {8, 8, 32, 32, 8, 32};
	private final JeiGraphite graphite;
	private final IDrawable background, icon;
	private final ItemStack model = new ItemStack(INContent.itemAchesonFurnace);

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
			if(recipe.acid > 0)
				ingredients.setInput(VanillaTypes.FLUID, new FluidStack(INContent.fluidHydrofluoricAcid, recipe.acid));
			ingredients.setOutputs(VanillaTypes.ITEM, recipe.slag > 0 ? Arrays.asList(recipe.output, TileAchesonFurnace.slag(recipe.slag)) : Collections.singletonList(recipe.output));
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
		graphite.tankFramed(mc, 54, 6);
		JeiGraphite.model(mc, model, 75, 6, 56, 51);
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
		layout.getFluidStacks().init(0, true, 56, 8, 16, 47, Math.max(1, wrapper.recipe.acid), false, graphite.gaugeFramed);
		layout.getFluidStacks().set(ingredients);
	}
}

