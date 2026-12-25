package immersiveatomic.client.jei;

import java.util.Arrays;
import java.util.Collections;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.IARawMaterials;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileDistiller;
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
 * JEI pages of the Distiller in THE standard: water or bleached oil | the machine | what it makes, salt. Three: water on energy alone, the
 * well empty; water with steam in place of the heaters; bleached oil with the steam it needs.
 */
public class DistillerCategory implements IRecipeCategory<DistillerCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".distiller";
	static final int W = 160, H = 78;
	/** The well, the tanks' frames, and the salt's item (its frame 2 px outside). */
	static final int WELL_X = 8, FEED_X = 22, OUT_X = 108, SALT_X = 134, TANK_Y = 6, SLOT_Y = 23, MODEL_X = 43, MODEL_W = 64;

	/** One batch in a hot boiler, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		final boolean oil, steam;

		public Recipe(boolean oil, boolean steam)
		{
			this.oil = oil;
			this.steam = steam;
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			FluidStack feed = oil ? new FluidStack(IAPlantFluids.bleachedOil, TileDistiller.OIL_PER_BATCH) : new FluidStack(FluidRegistry.WATER, TileDistiller.WATER_PER_BATCH);
			ingredients.setInputs(VanillaTypes.FLUID, steam ? Arrays.asList(feed, new FluidStack(IAContent.fluidSteam, oil ? TileDistiller.STEAM_PER_BATCH : TileDistiller.STEAM_PER_TICK * TileDistiller.WATER_TICKS)) : Collections.singletonList(feed));
			ingredients.setOutput(VanillaTypes.FLUID, oil ? new FluidStack(IAPlantFluids.insulatingOil, TileDistiller.INSULATING_PER_BATCH) : new FluidStack(IAPlantFluids.distilledWater, TileDistiller.DISTILLED_PER_BATCH));
			if(!oil)
				ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(IARawMaterials.itemSalt));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, w, oil ? TileDistiller.OIL_TICKS : TileDistiller.WATER_TICKS, !oil && steam ? TileDistiller.STEAM_ENERGY : TileDistiller.ENERGY);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemDistiller);

	public DistillerCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.distiller.name");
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
		JeiGraphite.blit(mc, ElectrolyzerCategory.WELL_SHEET, WELL_X, TANK_Y + 1, GuiStandard.WELL_X, GuiStandard.WELL_Y, GuiStandard.WELL_W, GuiStandard.WELL_H);   // the interfaces' own well
		g.tankFramed(mc, FEED_X, TANK_Y);
		g.tankFramed(mc, OUT_X, TANK_Y);
		g.slotFramed(mc, SALT_X, SLOT_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		if(!recipe.oil)
		{
			IGuiItemStackGroup items = layout.getItemStacks();
			items.init(0, false, SALT_X - 1, SLOT_Y - 1);          // JEI puts the item 1 px inside the slot position
			items.addTooltipCallback((slot, input, stack, tip) -> tip.add(I18n.format("jei.immersiveatomic.distiller.salt", TileDistiller.SALT_EVERY)));
			items.set(ingredients);
		}
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, FEED_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		if(recipe.steam)
			fluids.init(1, true, WELL_X + 2, TANK_Y + 3, 7, 46, TileDistiller.STEAM_CAPACITY / 4, false, null);
		fluids.init(2, false, OUT_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
