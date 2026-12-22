package immersiveatomic.common.item;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.InstrumentationWorkbenchRecipe;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A sepia blueprint (15/11/2026): the family of items one can make. Its tooltip as IE's blueprint's (the user): where it works,
 * then "Created Items: Hold Shift", and with shift the items it makes.
 */
public class ItemIABlueprint extends Item
{
	public final String family;
	public final boolean bench;

	public ItemIABlueprint(String family, boolean bench)
	{
		this.family = family;
		this.bench = bench;
		setRegistryName(ImmersiveAtomic.MODID, "blueprint_" + family);
		setTranslationKey(ImmersiveAtomic.MODID + ".blueprint_" + family);
		setCreativeTab(IAContent.TAB);
		setMaxStackSize(1);
	}

	/** What only the Modular Assembly Station makes with this blueprint (its recipes come with the station). */
	public List<ItemStack> stationItems()
	{
		List<ItemStack> l = new java.util.ArrayList<>();
		Item[] parts = IAContent.itemComputerParts;
		switch(family)
		{
			case "computer_modules":
				l.add(new ItemStack(parts[2]));                     // the core memory
				break;
			case "media":
				l.add(new ItemStack(parts[5]));                     // disk pack
				l.add(new ItemStack(parts[8]));                     // magnetic tape
				break;
			case "panel_commands":
			case "panel_indicators":
			case "panel_text":
				// the console's modules, by kind: commands, indicators, text and colour (ItemPanelModule.kind)
				int kind = family.equals("panel_commands") ? 0 : family.equals("panel_indicators") ? 1 : 2;
				for(Item p : IAContent.itemPanelModules)
					if(((immersiveatomic.common.item.ItemPanelModule)p).kind == kind)
						l.add(new ItemStack(p));
				break;
			case "fuel_assembly":
				l.add(new ItemStack(immersiveatomic.common.IAFuel.itemFuelRod));
				l.add(new ItemStack(immersiveatomic.common.IAFuel.itemFuelElement));
				break;
			default:
				break;
		}
		return l;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag)
	{
		tooltip.add("§f" + I18n.format(bench ? "desc.immersiveatomic.blueprint.bench" : "desc.immersiveatomic.blueprint.station"));
		List<InstrumentationWorkbenchRecipe> recipes = InstrumentationWorkbenchRecipe.of(this);
		List<ItemStack> station = stationItems();
		if(recipes.isEmpty() && station.isEmpty())
			return;
		if(!GuiScreen.isShiftKeyDown())
		{
			tooltip.add("§f" + I18n.format("desc.immersiveatomic.blueprint.creates", "§6" + I18n.format("desc.immersiveatomic.blueprint.shift")));
			return;
		}
		tooltip.add("§f" + I18n.format("desc.immersiveatomic.blueprint.creates", ""));
		for(InstrumentationWorkbenchRecipe r : recipes)
			tooltip.add("§7 " + (r.output.getCount() > 1 ? r.output.getCount() + "x " : "") + r.output.getDisplayName());
		for(ItemStack s : station)
			tooltip.add("§7 " + s.getDisplayName() + (bench ? " §7(" + I18n.format("desc.immersiveatomic.blueprint.station_short") + ")" : ""));
		if("component_tapes".equals(family))
		{
			tooltip.add("§7 " + I18n.format("desc.immersiveatomic.blueprint.tapes_loaded"));
			tooltip.add("§7 " + I18n.format("desc.immersiveatomic.blueprint.tapes_bench"));
		}
		if(recipes.isEmpty())
			tooltip.add("§e" + I18n.format("desc.immersiveatomic.blueprint.later"));
	}
}
