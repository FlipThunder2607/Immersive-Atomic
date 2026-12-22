package immersiveatomic.client.jei;

import java.util.Collections;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileChemicalSeparator;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiFluidStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

/**
 * JEI page of the Chemical Separation Unit, THE standard (16/12/2026): inputs > the machine's own 3D model > outputs,
 * the tanks as in the interface, the plaque with one batch's time and IF per tick under them.
 *   crude solution | stripping solution | the model | chemical effluent | purified solution
 * The solvent made up per batch stays an ingredient (JEI finds the machine from it) without a tank on the page.
 */
public class ChemicalSeparatorCategory implements IRecipeCategory<ChemicalSeparatorRecipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".chemical_separator";
	static final int W = 160, H = 78;
	static final int WELL_X = 8;
	static final net.minecraft.util.ResourceLocation WELL_SHEET = new net.minecraft.util.ResourceLocation(ImmersiveAtomic.MODID, "textures/gui/chemical_separator_simple_gui.png");
	static final int[] IN_X = {22, 44}, OUT_X = {110, 132};
	static final int TANK_Y = 6, MODEL_X = 66, MODEL_W = 43;

	static JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemChemicalSeparator);

	public ChemicalSeparatorCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.chemical_separator.name");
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
		JeiGraphite.blit(mc, WELL_SHEET, WELL_X, TANK_Y + 1, immersiveatomic.client.GuiChemicalSeparator.WELL_X, immersiveatomic.client.GuiChemicalSeparator.WELL_Y, 11, immersiveatomic.client.GuiChemicalSeparator.WELL_H);   // the interface's own well
		for(int x : IN_X)
			g.tankFramed(mc, x, TANK_Y);
		for(int x : OUT_X)
			g.tankFramed(mc, x, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, ChemicalSeparatorRecipe recipe, IIngredients ingredients)
	{
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		int cap = MachineSettings.TANK;
		fluids.init(0, true, IN_X[0] + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.init(1, true, IN_X[1] + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.init(2, true, WELL_X + 2, TANK_Y + 3, 7, 46, Math.max(1000, TileChemicalSeparator.solventLoss(recipe.material)), false, null);   // the solvent lost per batch (make-up)
		fluids.init(3, false, OUT_X[0] + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.init(4, false, OUT_X[1] + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.set(ingredients);
	}

	@Override
	public List<String> getTooltipStrings(int mx, int my)
	{
		return Collections.emptyList();
	}
}
