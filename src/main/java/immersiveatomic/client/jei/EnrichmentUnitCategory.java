package immersiveatomic.client.jei;

import java.util.Arrays;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileEnrichmentUnit;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiFluidStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * JEI page of the Enrichment Unit in THE standard: natural hexafluoride > the machine's 3D model over the modules it takes >
 * enriched, depleted; the plaque with the cycle's time and its IF per tick. One page per grade, on the smallest machine that makes it.
 */
public class EnrichmentUnitCategory implements IRecipeCategory<EnrichmentUnitCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".enrichment_unit";
	static final int W = 160, H = 78, TANK_Y = 6;
	static final int FEED_X = 8, PRODUCT_X = 110, TAILS_X = 132, MODEL_X = 29, MODEL_W = 80;

	public static class Recipe implements IRecipeWrapper
	{
		final int grade;

		public Recipe(int grade)
		{
			this.grade = grade;
		}

		int modules()
		{
			return grade + 1;
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			int feed = TileEnrichmentUnit.feedFor(grade, modules()), product = TileEnrichmentUnit.productOf(grade, feed);
			ingredients.setInput(VanillaTypes.FLUID, new FluidStack(IAContent.fluidUF6, feed));
			ingredients.setOutputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(TileEnrichmentUnit.fluidOf(grade), product), new FluidStack(IAContent.fluidUF6Depleted, feed - product)));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.text(mc, I18n.format(modules() == 1 ? "jei.immersiveatomic.enrichment_unit.module" : "jei.immersiveatomic.enrichment_unit.modules", modules()), MODEL_X, 48, MODEL_W);
			JeiGraphite.info(mc, w, TileEnrichmentUnit.CYCLE_TICKS, TileEnrichmentUnit.ENERGY * modules());
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemEnrichmentUnit);

	public EnrichmentUnitCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.enrichment_unit.name");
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
		g.tankFramed(mc, FEED_X, TANK_Y);
		g.tankFramed(mc, PRODUCT_X, TANK_Y);
		g.tankFramed(mc, TAILS_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 41);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, FEED_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK, false, g.gaugeFramed);
		fluids.init(1, false, PRODUCT_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK, false, g.gaugeFramed);
		fluids.init(2, false, TAILS_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
