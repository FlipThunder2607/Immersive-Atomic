package immersiveatomic.client.jei;

import java.util.Arrays;
import java.util.Collections;

import blusunrize.immersiveengineering.common.IEContent;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAPlantFluids;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.OilWear;
import immersiveatomic.common.block.TileFluorinationUnit;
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

/**
 * JEI page of the Fluorination Unit in THE standard: the insulating oil's well, green salt over the electrodes, hydrofluoric acid | the machine | uranium hexafluoride, hydrogen, and the ash that
 * comes once in so many cycles (as its chance).
 */
public class FluorinationUnitCategory implements IRecipeCategory<FluorinationUnitCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".fluorination_unit";
	static final int W = 176, H = 78;
	/** The slots' items (their frames 2 px outside) and the tanks' frames. */
	static final int WELL_X = 8, SALT_X = 23, SALT_Y = 10, ELECTRODE_Y = 36, ACID_X = 43, HEXAFLUORIDE_X = 104, HYDROGEN_X = 126, ASH_X = 150, TANK_Y = 6, SLOT_Y = 23, MODEL_X = 64, MODEL_W = 39;

	/** One cycle, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ingredients.setInputLists(VanillaTypes.ITEM, Arrays.asList(Collections.singletonList(new ItemStack(IAContent.itemGreenSalt)), Arrays.asList(new ItemStack(IEContent.itemGraphiteElectrode), new ItemStack(IAContent.itemUHPElectrode))));
			ingredients.setInputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(IAContent.fluidHydrofluoricAcid, TileFluorinationUnit.ACID_PER_CYCLE), new FluidStack(IAPlantFluids.insulatingOil,
					OilWear.perCycle(OilWear.scaled(TileFluorinationUnit.ENERGY * TileFluorinationUnit.CYCLE_TICKS, TileFluorinationUnit.OIL_WEAR)))));
			ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(IAContent.itemFluorinationAsh));
			ingredients.setOutputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(IAContent.fluidUF6, TileFluorinationUnit.HEXAFLUORIDE_PER_CYCLE), new FluidStack(IAContent.fluidHydrogen, TileFluorinationUnit.HYDROGEN_PER_CYCLE)));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, w, TileFluorinationUnit.CYCLE_TICKS, TileFluorinationUnit.ENERGY);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemFluorinationUnit);

	public FluorinationUnitCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.fluorination_unit.name");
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
		g.slotFramed(mc, SALT_X, SALT_Y);
		g.slotFramed(mc, SALT_X, ELECTRODE_Y);
		g.tankFramed(mc, ACID_X, TANK_Y);
		g.tankFramed(mc, HEXAFLUORIDE_X, TANK_Y);
		g.tankFramed(mc, HYDROGEN_X, TANK_Y);
		g.slotFramed(mc, ASH_X, SLOT_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, SALT_X - 1, SALT_Y - 1);
		items.init(1, true, SALT_X - 1, ELECTRODE_Y - 1);
		items.init(2, false, ASH_X - 1, SLOT_Y - 1);
		items.set(ingredients);
		items.addTooltipCallback((slot, input, stack, tip) -> {
			if(slot > 0)
				tip.add(input ? I18n.format("jei.immersiveatomic.acheson_furnace.electrode") : I18n.format("jei.immersiveatomic.fluorination_unit.ash", TileFluorinationUnit.CYCLES_PER_ASH));
		});
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, ACID_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, true, WELL_X + 2, TANK_Y + 3, 7, 46, 20, false, null);        // a small scale, or a cycle's few mB would not show
		fluids.init(2, false, HEXAFLUORIDE_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(3, false, HYDROGEN_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
