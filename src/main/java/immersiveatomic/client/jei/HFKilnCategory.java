package immersiveatomic.client.jei;

import java.util.Arrays;
import java.util.Collections;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileHFKiln;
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
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * JEI page of the HF Kiln in THE standard (05/12/2026): sulfuric acid in the interface's slim well, fluorite or dilute acid > the
 * machine's 3D model > hydrofluoric acid, gypsum; the plaque with the cycle time and IF per tick.
 */
public class HFKilnCategory implements IRecipeCategory<HFKilnCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".hf_kiln";
	static final int W = 160, H = 78, TANK_Y = 6, SLOT_Y = 21;
	static final int WELL_X = 8, FLUORITE_X = 22, DILUTE_X = 44, HF_X = 110, GYPSUM_X = 132, MODEL_X = 65, MODEL_W = 44;
	static final ResourceLocation WELL_SHEET = new ResourceLocation(ImmersiveAtomic.MODID, "textures/gui/hf_kiln_simple_gui.png");

	/** One cycle, on fluorite or on the dilute acid, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		final boolean recovery;

		public Recipe(boolean recovery)
		{
			this.recovery = recovery;
		}

		FluidStack acid()
		{
			return new FluidStack(IAContent.fluidSulfuricAcid, recovery ? TileHFKiln.ACID_PER_RECOVERY : TileHFKiln.ACID_PER_CYCLE);
		}

		FluidStack dilute()
		{
			return new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, TileHFKiln.DILUTE_PER_RECOVERY);
		}

		FluidStack hf()
		{
			return new FluidStack(IAContent.fluidHydrofluoricAcid, recovery ? TileHFKiln.HF_PER_RECOVERY : TileHFKiln.HF_PER_CYCLE);
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ingredients.setInputs(VanillaTypes.FLUID, recovery ? Arrays.asList(acid(), dilute()) : Collections.singletonList(acid()));
			ingredients.setOutput(VanillaTypes.FLUID, hf());
			if(recovery)
				return;
			ingredients.setInputLists(VanillaTypes.ITEM, Collections.singletonList(OreDictionary.getOres(TileHFKiln.FLUORITE)));
			ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(IAContent.itemGypsum, TileHFKiln.GYPSUM_PER_CYCLE));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, W, TileHFKiln.CYCLE_TICKS, TileHFKiln.ENERGY_PER_TICK);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemHFKiln);

	public HFKilnCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.hf_kiln.name");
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
		g.slotFramed(mc, FLUORITE_X + 2, SLOT_Y + 2);
		g.tankFramed(mc, DILUTE_X, TANK_Y);
		g.tankFramed(mc, HF_X, TANK_Y);
		g.slotFramed(mc, GYPSUM_X + 2, SLOT_Y + 2);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, FLUORITE_X + 1, SLOT_Y + 1);
		items.init(1, false, GYPSUM_X + 1, SLOT_Y + 1);
		if(!recipe.recovery)
			items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, WELL_X + 2, TANK_Y + 3, 7, 46, MachineSettings.TANK / 8, false, null);
		fluids.init(2, true, DILUTE_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, false, HF_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(0, recipe.acid());
		fluids.set(1, recipe.hf());
		if(recipe.recovery)
			fluids.set(2, recipe.dilute());
	}
}
