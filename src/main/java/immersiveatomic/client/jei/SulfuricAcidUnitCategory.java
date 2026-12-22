package immersiveatomic.client.jei;

import java.util.Collections;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiFluidStackGroup;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

/**
 * JEI page of the Sulfuric Acid Unit in THE standard (05/12/2026): sulfur, water > the machine's 3D model > sulfuric
 * acid, steam; the plaque with the cycle time and IF per tick (SulfuricAcidUnitRecipe.drawInfo). A block of sulfur is
 * nine cycles in one, so the tanks scale to the full tank.
 */
public class SulfuricAcidUnitCategory implements IRecipeCategory<SulfuricAcidUnitRecipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".sulfuric_acid_unit";
	static final int W = 160, H = 78, TANK_Y = 6, SLOT_Y = 21;
	static final int SULFUR_X = 8, WATER_X = 30, ACID_X = 110, STEAM_X = 132, MODEL_X = 51, MODEL_W = 58;

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemSulfuricAcidUnit);

	public SulfuricAcidUnitCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.sulfuric_acid_unit.name");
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
		g.slotFramed(mc, SULFUR_X + 2, SLOT_Y + 2);
		g.tankFramed(mc, WATER_X, TANK_Y);
		g.tankFramed(mc, ACID_X, TANK_Y);
		g.tankFramed(mc, STEAM_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, SulfuricAcidUnitRecipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, SULFUR_X + 1, SLOT_Y + 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		int k = recipe.size > 1 ? 1 : 4;                        // one cycle shows a quarter tank's scale; a block's nine, the full tank
		fluids.init(0, true, WATER_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / k, false, g.gaugeFramed);
		fluids.init(1, false, ACID_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / k, false, g.gaugeFramed);
		fluids.init(2, false, STEAM_X + 2, TANK_Y + 2, 16, 47, MachineSettings.SUPPLY_TANK / k, false, g.gaugeFramed);
		fluids.set(ingredients);
	}

	@Override
	public List<String> getTooltipStrings(int mx, int my)
	{
		return Collections.emptyList();
	}
}
