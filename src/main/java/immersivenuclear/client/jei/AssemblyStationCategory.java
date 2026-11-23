package immersivenuclear.client.jei;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import immersivenuclear.ImmersiveNuclear;
import immersivenuclear.common.AssemblyStationRecipe;
import immersivenuclear.common.INAssembly;
import immersivenuclear.common.INContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * JEI page of the Modular Assembly Station (23/11/2026, like the Instrumentation Workbench's, on the graphite plate): the blueprint
 * and the jig, the materials the recipe takes (only those), the arrow and the product; under them the five modules the jig takes,
 * each under its place's colour, and the energy and the time. One page per item the station makes.
 */
public class AssemblyStationCategory implements IRecipeCategory<AssemblyStationCategory.Wrapper>
{
	public static final String UID = ImmersiveNuclear.MODID + ".assembly_station";
	static final int H = 70;
	static final int BP_X = 6, JIG_X = 26, ROW_Y = 8, MAT_X = 52, STEP = 20, MOD_Y = 38, TEXT_Y = 60;
	/** The five places' colours, as on the station's interface. */
	static final int[] PLACE = {0xffe84434, 0xfff09a30, 0xffe8c030, 0xff5cc860, 0xff4a8ae0};
	final int W;

	static int arrowX(int inputs)
	{
		return MAT_X + inputs * STEP + 2;
	}

	static int outX(int inputs)
	{
		return arrowX(inputs) + 26;
	}

	public static class Wrapper implements IRecipeWrapper
	{
		final AssemblyStationRecipe recipe;
		final int jig;
		static AssemblyStationCategory category;

		public Wrapper(AssemblyStationRecipe recipe)
		{
			this.recipe = recipe;
			this.jig = AssemblyStationRecipe.jigFor(recipe.blueprint);
		}

		@Override
		public void drawInfo(Minecraft mc, int w, int h, int mx, int my)
		{
			if(category == null)
				return;
			int n = recipe.inputs.length;
			category.g.slot(mc, BP_X, ROW_Y, null);
			category.g.slot(mc, JIG_X, ROW_Y, null);
			for(int i = 0; i < n; i++)
				category.g.slot(mc, MAT_X + i * STEP, ROW_Y, null);
			GlStateManager.color(1, 1, 1, 1);
			category.arrow.draw(mc, arrowX(n), ROW_Y + 2);
			category.g.slot(mc, outX(n), ROW_Y, null);
			for(int k = 0; k < 5; k++)
			{
				category.g.slot(mc, MAT_X + k * STEP, MOD_Y, null);          // the modules in slots too (the user)
				JeiGraphite.rect(MAT_X + k * STEP + 4, MOD_Y - 6, 8, 2, PLACE[k]);
			}
			mc.fontRenderer.drawString(I18n.format("jei.immersivenuclear.assembly_station.cost", AssemblyStationRecipe.ENERGY_PER_TICK,
					AssemblyStationRecipe.CYCLE_TICKS / 20), BP_X, TEXT_Y, JeiGraphite.TEXT);
		}

		@Override
		public void getIngredients(IIngredients ingredients)
		{
			List<List<ItemStack>> in = new ArrayList<>();
			in.add(Collections.singletonList(new ItemStack(recipe.blueprint)));
			in.add(Collections.singletonList(new ItemStack(INAssembly.itemJigs[jig])));
			for(IngredientStack s : recipe.inputs)
				in.add(s.getSizedStackList());
			for(int m : AssemblyStationRecipe.JIG_MODULES[jig])
				in.add(Collections.singletonList(new ItemStack(INAssembly.itemModules[m])));
			ingredients.setInputLists(VanillaTypes.ITEM, in);
			ingredients.setOutput(VanillaTypes.ITEM, recipe.output.copy());
		}
	}

	/** Every item the station has a recipe for. */
	public static List<Wrapper> recipes()
	{
		List<Wrapper> l = new ArrayList<>();
		for(Item bp : INAssembly.itemBlueprints)
			for(AssemblyStationRecipe r : AssemblyStationRecipe.of(bp))
				if(r.defined)
					l.add(new Wrapper(r));
		return l;
	}

	final JeiGraphite g;
	final IDrawable background, icon, arrow;

	public AssemblyStationCategory(IGuiHelper helper)
	{
		g = new JeiGraphite(helper);
		int most = 1;
		for(Wrapper w : recipes())
			most = Math.max(most, w.recipe.inputs.length);
		W = Math.max(outX(most) + 24, MAT_X + 5 * STEP + 6);
		background = helper.createBlankDrawable(W, H);
		arrow = helper.createDrawable(JeiGraphite.GRAPHITE, 184, 0, 19, 13);
		icon = helper.createDrawableIngredient(new ItemStack(INContent.itemAssemblyStation));
		Wrapper.category = this;
	}

	@Override
	public String getUid()
	{
		return UID;
	}

	@Override
	public String getTitle()
	{
		return I18n.format("tile.immersivenuclear.modular_assembly_station.name");
	}

	@Override
	public String getModName()
	{
		return "Immersive Nuclear";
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
		g.plate(mc, W, H);
	}

	@Override
	public void setRecipe(IRecipeLayout layout, Wrapper recipe, IIngredients ingredients)
	{
		IGuiItemStackGroup items = layout.getItemStacks();
		int n = recipe.recipe.inputs.length, i = 0;
		items.init(i++, true, BP_X - 1, ROW_Y - 1);
		items.init(i++, true, JIG_X - 1, ROW_Y - 1);
		for(int k = 0; k < n; k++)
			items.init(i++, true, MAT_X + k * STEP - 1, ROW_Y - 1);
		for(int k = 0; k < 5; k++)
			items.init(i++, true, MAT_X + k * STEP - 1, MOD_Y - 1);
		items.init(i, false, outX(n) - 1, ROW_Y - 1);
		items.set(ingredients);
	}
}
