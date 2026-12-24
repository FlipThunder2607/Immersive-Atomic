package immersiveatomic.client.jei;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileHydrofluorinator;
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

/** JEI page of the Hydrofluorinator in THE standard: uranium dioxide powder, hydrofluoric acid | the machine | green salt, dilute acid. */
public class HydrofluorinatorCategory implements IRecipeCategory<HydrofluorinatorCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".hydrofluorinator";
	static final int W = 160, H = 78;
	/** The slots' items (their frames 2 px outside) and the tanks' frames. */
	static final int POWDER_X = 10, ACID_X = 30, SALT_X = 112, DILUTE_X = 132, TANK_Y = 6, SLOT_Y = 23, MODEL_X = 51, MODEL_W = 58;

	/** One cycle, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ingredients.setInput(VanillaTypes.ITEM, new ItemStack(IAContent.itemUraniumDioxide));
			ingredients.setInput(VanillaTypes.FLUID, new FluidStack(IAContent.fluidHydrofluoricAcid, TileHydrofluorinator.ACID_PER_CYCLE));
			ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(IAContent.itemGreenSalt));
			ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(IAContent.fluidDiluteHydrofluoricAcid, TileHydrofluorinator.DILUTE_PER_CYCLE));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, w, TileHydrofluorinator.CYCLE_TICKS, TileHydrofluorinator.ENERGY);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemHydrofluorinator);

	public HydrofluorinatorCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.hydrofluorinator.name");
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
		g.slotFramed(mc, POWDER_X, SLOT_Y);
		g.tankFramed(mc, ACID_X, TANK_Y);
		g.slotFramed(mc, SALT_X, SLOT_Y);
		g.tankFramed(mc, DILUTE_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, POWDER_X - 1, SLOT_Y - 1);
		items.init(1, false, SALT_X - 1, SLOT_Y - 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, ACID_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, false, DILUTE_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
