package immersiveatomic.client.jei;

import java.util.Collections;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.client.GuiStandard;
import immersiveatomic.common.INContent;
import immersiveatomic.common.block.TileMetalExtractor;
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
import net.minecraft.util.ResourceLocation;

/**
 * JEI page of the Metal Extractor, THE standard (17/12/2026, as the filter press's): the insulating oil's well | effluent | the six plates | the
 * machine's own 3D model | depleted effluent | deposit, the plaque with one batch's time and IF per tick under them.
 */
public class MetalExtractorCategory implements IRecipeCategory<MetalExtractorRecipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".metal_extractor";
	static final int W = 160, H = 78;
	static final int WELL_X = 8, IN_X = 22, PLATE_X = 46, OUT_X = 110, DEPOSIT_X = 136, TANK_Y = 6, SLOT_Y = 23;
	static final int MODEL_X = 66, MODEL_W = 43;
	static final ResourceLocation WELL_SHEET = new ResourceLocation(ImmersiveAtomic.MODID, "textures/gui/metal_extractor_simple_gui.png");

	static JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(INContent.itemMetalExtractor);

	public MetalExtractorCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.metal_extractor.name");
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
		g.tankFramed(mc, IN_X, TANK_Y);
		g.tankFramed(mc, OUT_X, TANK_Y);
		g.slotFramed(mc, PLATE_X, SLOT_Y);
		g.slotFramed(mc, DEPOSIT_X, SLOT_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, MetalExtractorRecipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, PLATE_X - 1, SLOT_Y - 1);
		items.init(1, false, DEPOSIT_X - 1, SLOT_Y - 1);
		items.set(ingredients);
		items.addTooltipCallback((slot, input, stack, tooltip) -> {
			if(slot == 0)
				tooltip.add("\u00a77" + I18n.format("jei.immersiveatomic.metal_extractor.electrodes"));
		});
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		int cap = TileMetalExtractor.BATCH;
		fluids.init(0, true, IN_X + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.init(1, true, WELL_X + 2, TANK_Y + 3, 7, 46, 40, false, null);        // a small scale, or a batch's 20 to 26 mB would not show
		fluids.init(2, false, OUT_X + 2, TANK_Y + 2, 16, 47, cap, false, g.gaugeFramed);
		fluids.set(ingredients);
	}

	@Override
	public List<String> getTooltipStrings(int mx, int my)
	{
		return Collections.emptyList();
	}
}
