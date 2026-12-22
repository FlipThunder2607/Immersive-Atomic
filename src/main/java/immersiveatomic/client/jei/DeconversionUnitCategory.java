package immersiveatomic.client.jei;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileDeconversionUnit;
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
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * JEI page of the Deconversion Unit, II-style (05/12/2026, the user): inputs > the machine's own 3D model > outputs, the
 * tanks and the slot as in the interface, and under them the plaque with what one cycle takes (time, IF per tick).
 *   UF6 | steam | the model | HF | the oxide
 */
public class DeconversionUnitCategory implements IRecipeCategory<DeconversionUnitCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".deconversion_unit";
	static final int W = 160, H = 78;
	static final int UF6_X = 8, STEAM_X = 30, HF_X = 110, TANK_Y = 6, OXIDE_X = 136, OXIDE_Y = 23;
	static final int MODEL_X = 51, MODEL_Y = 6, MODEL_W = 59, MODEL_H = 51;
	static final int PLAQUE_X = 8, PLAQUE_Y = 58;

	/** One cycle, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ingredients.setInputs(VanillaTypes.FLUID, Arrays.asList(new FluidStack(IAContent.fluidUF6Depleted, TileDeconversionUnit.UF6_PER_CYCLE),
					new FluidStack(IAContent.fluidSteam, TileDeconversionUnit.STEAM_PER_CYCLE)));
			ingredients.setOutput(VanillaTypes.ITEM, new ItemStack(IAContent.itemDepletedUraniumOxide, TileDeconversionUnit.OXIDE_PER_CYCLE));
			ingredients.setOutput(VanillaTypes.FLUID, new FluidStack(IAContent.fluidHydrofluoricAcid, TileDeconversionUnit.HF_PER_CYCLE));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			int t = TileDeconversionUnit.CYCLE_TICKS;
			String time = (t % 20 == 0 ? String.valueOf(t / 20) : String.format("%.1f", t / 20f)) + " s";
			String energy = TileDeconversionUnit.ENERGY_PER_TICK + " IF/t";
			JeiGraphite.clock(mc, PLAQUE_X + 7, PLAQUE_Y + 3);   // clear of the rivets
			JeiGraphite.engraved(mc, time, PLAQUE_X + 17, PLAQUE_Y + 3);
			int tx = W - 17 - mc.fontRenderer.getStringWidth(energy);
			JeiGraphite.bolt(mc, tx - 9, PLAQUE_Y + 3);
			JeiGraphite.engraved(mc, energy, tx, PLAQUE_Y + 3);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemDeconversionUnit);

	public DeconversionUnitCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.deconversion_unit.name");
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
		g.tankFramed(mc, UF6_X, TANK_Y);
		g.tankFramed(mc, STEAM_X, TANK_Y);
		g.tankFramed(mc, HF_X, TANK_Y);
		g.slotFramed(mc, OXIDE_X, OXIDE_Y);
		JeiGraphite.plaque(mc, PLAQUE_X, PLAQUE_Y, W - 16);

		// The machine itself: its item model (the 3D OBJ), scaled up to fill the middle
		float s = Math.min(MODEL_W, MODEL_H) / 16f;
		GlStateManager.pushMatrix();
		GlStateManager.translate(MODEL_X + (MODEL_W - 16 * s) / 2f, MODEL_Y + (MODEL_H - 16 * s) / 2f, 0);
		GlStateManager.scale(s, s, s);
		RenderHelper.enableGUIStandardItemLighting();
		mc.getRenderItem().renderItemAndEffectIntoGUI(model, 0, 0);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
		GlStateManager.enableBlend();
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, false, OXIDE_X - 1, OXIDE_Y - 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, UF6_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, true, STEAM_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(2, false, HF_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}

	@Override
	public List<String> getTooltipStrings(int mx, int my)
	{
		return Collections.emptyList();
	}
}
