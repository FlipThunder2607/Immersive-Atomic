package immersiveatomic.client.jei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileDownsCell;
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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.oredict.OreDictionary;

/** JEI page of the Downs Cell in THE standard: salt over the flux | the machine | liquid sodium, chlorine. */
public class DownsCellCategory implements IRecipeCategory<DownsCellCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".downs_cell";
	static final int W = 160, H = 78;
	/** The slots' items (their frames 2 px outside) and the tanks' frames. */
	static final int SALT_X = 10, SODIUM_X = 110, CHLORINE_X = 132, TANK_Y = 6, SALT_Y = 8, FLUX_Y = 39, MODEL_X = 29, MODEL_W = 80;

	/** One batch, with the amounts the tile uses; with the flux, all the batches one lasts. */
	public static class Recipe implements IRecipeWrapper
	{
		final boolean flux;
		final int batches;

		public Recipe(boolean flux)
		{
			this.flux = flux;
			batches = flux ? TileDownsCell.FLUX_BATCHES : 1;
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			List<ItemStack> salt = new ArrayList<>();
			for(ItemStack s : OreDictionary.getOres("dustSalt"))
				salt.add(ItemHandlerHelper.copyStackWithSize(s, TileDownsCell.SALT_PER_BATCH * batches));
			ingredients.setInputLists(VanillaTypes.ITEM, flux ? Arrays.asList(salt, OreDictionary.getOres("dustCalciumChloride")) : Collections.singletonList(salt));
			ingredients.setOutputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(IAPlantFluids.liquidSodium, TileDownsCell.SODIUM_PER_BATCH * batches), new FluidStack(IAPlantFluids.chlorine, TileDownsCell.CHLORINE_PER_BATCH * batches)));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, w, TileDownsCell.BATCH_TICKS * batches, flux ? TileDownsCell.FLUX_ENERGY : TileDownsCell.ENERGY);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemDownsCell);

	public DownsCellCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.downs_cell.name");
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
		g.slotFramed(mc, SALT_X, SALT_Y);
		g.slotFramed(mc, SALT_X, FLUX_Y);
		g.tankFramed(mc, SODIUM_X, TANK_Y);
		g.tankFramed(mc, CHLORINE_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, SALT_X - 1, SALT_Y - 1);
		items.init(1, true, SALT_X - 1, FLUX_Y - 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, false, SODIUM_X + 2, TANK_Y + 2, 16, 47, recipe.flux ? MachineSettings.TANK : MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, false, CHLORINE_X + 2, TANK_Y + 2, 16, 47, recipe.flux ? MachineSettings.TANK : MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
