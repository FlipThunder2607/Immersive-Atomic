package immersiveatomic.client.jei;

import java.util.Collections;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileChemicalProcessor;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiFluidStackGroup;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

/**
 * JEI page of the Chemical Processing Unit, in THE standard (05/12/2026): the powder over the reagent, the batch's liquid (and
 * the recycled liquor, on the pages that use it) > the machine's own 3D model > the slurry; under them the batch's time and
 * the energy while it reacts.
 */
public class ChemicalProcessorCategory implements IRecipeCategory<ChemicalProcessorRecipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".chemical_processor";
	static final int W = 160, H = 78;
	static final int SLOT_X = 10, WATER_X = 30, RECYCLED_X = 52, SLURRY_X = 132, TANK_Y = 6;
	static final int[] SLOT_Y = {8, 39};
	static final int MODEL_X = 73, MODEL_W = 58;

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemChemicalProcessor);

	public ChemicalProcessorCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.chemical_processor.name");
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
		for(int y : SLOT_Y)
			g.slotFramed(mc, SLOT_X, y);
		g.tankFramed(mc, WATER_X, TANK_Y);
		g.tankFramed(mc, SLURRY_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	/** The recycled liquor's tank, only on the pages that use it (called by the recipe). */
	static void recycledTank(Minecraft mc)
	{
		GlStateManager.color(0.8F, 0.8F, 0.8F, 1);
		JeiGraphite.blit(mc, JeiGraphite.IE, RECYCLED_X, TANK_Y, 11, 18, 20, 51);
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, ChemicalProcessorRecipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		for(int i = 0; i < SLOT_Y.length; i++)
			items.init(i, true, SLOT_X - 1, SLOT_Y[i] - 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		int cap = MachineSettings.TANK;
		fluids.init(0, true, WATER_X + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		if(recipe.recycled || TileChemicalProcessor.secondOf(recipe.material) != null)
			fluids.init(2, true, RECYCLED_X + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.init(1, false, SLURRY_X + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.set(ingredients);
	}

	@Override
	public List<String> getTooltipStrings(int mx, int my)
	{
		return Collections.emptyList();
	}
}
