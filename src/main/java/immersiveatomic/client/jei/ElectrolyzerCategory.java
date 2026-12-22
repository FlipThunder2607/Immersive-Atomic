package immersiveatomic.client.jei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileElectrolyzer;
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
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/**
 * JEI page of the Electrolyzer in THE standard: the insulating oil's well, water (or steam) > the machine's 3D model >
 * hydrogen, oxygen, heavy water (from water only); the plaque with the cycle time and IF per tick (steam takes less). One page for water, one for steam.
 */
public class ElectrolyzerCategory implements IRecipeCategory<ElectrolyzerCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".electrolyzer";
	static final int W = 160, H = 78, TANK_Y = 6;
	static final int WELL_X = 8, WATER_X = 22, H2_X = 88, O2_X = 110, HEAVY_X = 132, MODEL_X = 43, MODEL_W = 44;
	static final ResourceLocation WELL_SHEET = new ResourceLocation(ImmersiveAtomic.MODID, "textures/gui/electrolyzer_simple_gui.png");

	/** One cycle on water or on steam, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		final Fluid feed;
		final boolean steam;

		public Recipe(Fluid feed, boolean steam)
		{
			this.feed = feed;
			this.steam = steam;
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			int oil = OilWear.perCycle(OilWear.scaled(energyPerTick() * TileElectrolyzer.CYCLE_TICKS, TileElectrolyzer.OIL_WEAR));
			ingredients.setInputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(feed, TileElectrolyzer.WATER_PER_CYCLE), new FluidStack(IAPlantFluids.insulatingOil, oil)));
			List<FluidStack> out = new ArrayList<>(Arrays.asList(new FluidStack(IAContent.fluidHydrogen, TileElectrolyzer.H2_PER_CYCLE),
					new FluidStack(IAContent.fluidOxygen, TileElectrolyzer.O2_PER_CYCLE)));
			if(!steam)
				out.add(new FluidStack(IAPlantFluids.heavyWater, TileElectrolyzer.HEAVY_WATER_PER_CYCLE));
			ingredients.setOutputs(VanillaTypes.FLUID, out);
		}

		int energyPerTick()
		{
			return steam ? TileElectrolyzer.ENERGY_PER_TICK_STEAM : TileElectrolyzer.ENERGY_PER_TICK;
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, W, TileElectrolyzer.CYCLE_TICKS, energyPerTick());
		}
	}

	public static List<Recipe> recipes()
	{
		Fluid steam = FluidRegistry.getFluid("steam");
		return steam == null ? Collections.singletonList(new Recipe(FluidRegistry.WATER, false))
				: Arrays.asList(new Recipe(FluidRegistry.WATER, false), new Recipe(steam, true));
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemElectrolyzer);

	public ElectrolyzerCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.electrolyzer.name");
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
		JeiGraphite.blit(mc, WELL_SHEET, WELL_X, TANK_Y + 1, GuiStandard.WELL_X, GuiStandard.WELL_Y, GuiStandard.WELL_W, GuiStandard.WELL_H);   // the interface's own well
		g.tankFramed(mc, WATER_X, TANK_Y);
		g.tankFramed(mc, H2_X, TANK_Y);
		g.tankFramed(mc, O2_X, TANK_Y);
		g.tankFramed(mc, HEAVY_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, WATER_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, true, WELL_X + 2, TANK_Y + 3, 7, 46, 20, false, null);        // small scales, or a cycle's few mB would not show
		fluids.init(2, false, H2_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(3, false, O2_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(4, false, HEAVY_X + 2, TANK_Y + 2, 16, 47, 20, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
