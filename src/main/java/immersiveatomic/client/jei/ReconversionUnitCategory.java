package immersiveatomic.client.jei;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INContent;
import immersiveatomic.common.INFuel;
import immersiveatomic.common.block.TileReconversionUnit;
import immersiveatomic.common.item.ItemGraded;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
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
 * JEI page of the Reconversion Unit (06/12/2026), the standard page a little wider: hexafluoride | steam | hydrogen | the model |
 * acid | product. One page per grade and recipe; the drum's is the whole drum (four batches), with the empty drum and the cabin's two
 * modules under the model.
 */
public class ReconversionUnitCategory implements IRecipeCategory<ReconversionUnitCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".reconversion_unit";
	static final int W = 176, H = 78, TANK_Y = 6, SLOT_Y = 23, DRUM_X = 71, DRUM_Y = 39, HF_X = 126, PRODUCT_X = 150;
	static final int[] IN_X = {8, 28, 48};

	public static class Recipe implements IRecipeWrapper
	{
		final int grade, batches;
		final boolean drum;
		final JeiGraphite g;

		Recipe(int grade, boolean drum, JeiGraphite g)
		{
			this.grade = grade;
			this.drum = drum;
			this.g = g;
			batches = drum ? TileReconversionUnit.DRUM_POWDER / TileReconversionUnit.POWDER_PER_CYCLE : 1;
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ingredients.setInputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(TileReconversionUnit.hexafluoride(grade), TileReconversionUnit.UF6_PER_CYCLE * batches),
					new FluidStack(INContent.fluidSteam, TileReconversionUnit.STEAM_PER_CYCLE * batches), new FluidStack(INContent.fluidHydrogen, TileReconversionUnit.H2_PER_CYCLE * batches)));
			if(drum)
				ingredients.setInputs(VanillaTypes.ITEM, Arrays.asList(new ItemStack(INFuel.itemPowderDrum), TileReconversionUnit.newModule(TileReconversionUnit.SLOT_ARM), TileReconversionUnit.newModule(TileReconversionUnit.SLOT_FEEDER)));
			ingredients.setOutput(VanillaTypes.ITEM, drum ? ItemGraded.withGrade(INFuel.itemEnrichedPowderDrum, grade, 1)
					: ItemGraded.withGrade(INFuel.itemEnrichedUraniumDioxide, grade, TileReconversionUnit.POWDER_PER_CYCLE));
			ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(INContent.fluidHydrofluoricAcid, TileReconversionUnit.HF_PER_CYCLE * batches));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			for(int i = 0; drum && i < 3; i++)
				g.slotFramed(mc, DRUM_X + 18 * i, DRUM_Y);
			JeiGraphite.model(mc, new ItemStack(INContent.itemReconversionUnit), 69, drum ? 3 : TANK_Y, HF_X - 70, drum ? 34 : 51);
			JeiGraphite.info(mc, W, TileReconversionUnit.CYCLE_TICKS * batches, TileReconversionUnit.ENERGY_PER_TICK + (drum ? TileReconversionUnit.CABIN_ENERGY_PER_TICK : 0));
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;

	public ReconversionUnitCategory(IGuiHelper helper)
	{
		g = new JeiGraphite(helper);
		background = helper.createBlankDrawable(W, H);
		icon = helper.createDrawableIngredient(new ItemStack(INContent.itemReconversionUnit));
	}

	static List<Recipe> recipes(IGuiHelper helper)
	{
		JeiGraphite g = new JeiGraphite(helper);
		List<Recipe> l = new ArrayList<>();
		for(boolean drum : new boolean[]{false, true})
			for(int grade = 0; grade < INFuel.GRADES.length; grade++)
				l.add(new Recipe(grade, drum, g));
		return l;
	}

	@Override
	public String getUid()
	{
		return UID;
	}

	@Override
	public String getTitle()
	{
		return I18n.format("tile.immersiveatomic.reconversion_unit.name");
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
		for(int x : IN_X)
			g.tankFramed(mc, x, TANK_Y);
		g.tankFramed(mc, HF_X, TANK_Y);
		g.slotFramed(mc, PRODUCT_X, SLOT_Y);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		for(int i = 0; recipe.drum && i < 3; i++)
			layout.getItemStacks().init(i, true, DRUM_X - 1 + 18 * i, DRUM_Y - 1);
		layout.getItemStacks().init(3, false, PRODUCT_X - 1, SLOT_Y - 1);
		layout.getItemStacks().set(ingredients);
		int capacity = 2 * TileReconversionUnit.UF6_PER_CYCLE * recipe.batches;
		for(int i = 0; i < 4; i++)
			layout.getFluidStacks().init(i, i < 3, (i < 3 ? IN_X[i] : HF_X) + 2, TANK_Y + 2, 16, 47, capacity, false, g.gaugeFramed);
		layout.getFluidStacks().set(ingredients);
	}
}
