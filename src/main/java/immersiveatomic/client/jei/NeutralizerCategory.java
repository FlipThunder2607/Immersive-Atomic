package immersiveatomic.client.jei;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.MachineSettings;
import immersiveatomic.common.block.TileNeutralizer;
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

/** JEI page of the Neutralizer in THE standard: quicklime, a residue | the machine | the solid (none from the effluents), the liquid. */
public class NeutralizerCategory implements IRecipeCategory<NeutralizerCategory.Recipe>
{
	public static final String UID = ImmersiveAtomic.MODID + ".neutralizer";
	static final int W = 160, H = 78;
	/** The slots' items (their frames 2 px outside) and the tanks' frames. */
	static final int LIME_X = 10, RESIDUE_X = 30, SOLID_X = 112, LIQUID_X = 132, TANK_Y = 6, SLOT_Y = 23, MODEL_X = 51, MODEL_W = 58;

	/** One cycle on one residue, with the amounts the tile uses. */
	public static class Recipe implements IRecipeWrapper
	{
		final int kind;

		public Recipe(int kind)
		{
			this.kind = kind;
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			ingredients.setInput(VanillaTypes.ITEM, new ItemStack(IAContent.itemQuicklime));
			ingredients.setInput(VanillaTypes.FLUID, new FluidStack(TileNeutralizer.residue(kind), TileNeutralizer.RESIDUE_PER_CYCLE));
			if(TileNeutralizer.liquid(kind) != null)
				ingredients.setOutput(VanillaTypes.FLUID, TileNeutralizer.liquid(kind));
			if(!TileNeutralizer.solid(kind).isEmpty())
				ingredients.setOutput(VanillaTypes.ITEM, TileNeutralizer.solid(kind));
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			JeiGraphite.info(mc, w, TileNeutralizer.CYCLE_TICKS, TileNeutralizer.ENERGY);
		}
	}

	final JeiGraphite g;
	final IDrawable background, icon;
	final ItemStack model = new ItemStack(IAContent.itemNeutralizer);

	public NeutralizerCategory(IGuiHelper helper)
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
		return I18n.format("tile.immersiveatomic.neutralizer.name");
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
		g.slotFramed(mc, LIME_X, SLOT_Y);
		g.tankFramed(mc, RESIDUE_X, TANK_Y);
		g.slotFramed(mc, SOLID_X, SLOT_Y);
		g.tankFramed(mc, LIQUID_X, TANK_Y);
		JeiGraphite.model(mc, model, MODEL_X, TANK_Y, MODEL_W, 51);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Recipe recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		// JEI puts the item 1 px inside the slot position
		items.init(0, true, LIME_X - 1, SLOT_Y - 1);
		items.init(1, false, SOLID_X - 1, SLOT_Y - 1);
		items.set(ingredients);
		IGuiFluidStackGroup fluids = layout.getFluidStacks();
		fluids.init(0, true, RESIDUE_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.init(1, false, LIQUID_X + 2, TANK_Y + 2, 16, 47, MachineSettings.TANK / 4, false, g.gaugeFramed);
		fluids.set(ingredients);
	}
}
