package immersiveatomic.client;

import java.util.HashMap;
import java.util.Map;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Hazard notes under the name of our items and of any container holding our fluids (bucket, IE canister...). Only
 * a warning: no game effect exists yet (radiation and acid come with a later stage, see the catalogue).
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID, value = Side.CLIENT)
public class HazardTooltips
{
	static final String RAD = "radioactive", TRACE = "radioactive_traces", CORR = "corrosive", FIRE = "flammable",
			TOXIC = "toxic", OXID = "oxidizer", CAUSTIC = "caustic", HOT = "hot";
	static Map<Item, String[]> items;
	static Map<String, String[]> fluids;

	static void build()
	{
		items = new HashMap<>();
		items.put(IAContent.itemReagent, new String[]{OXID});
		items.put(IAContent.itemResidue, new String[]{RAD, CORR});
		items.put(IAContent.itemNeutralizedResidue, new String[]{RAD});
		items.put(IAContent.itemQuicklime, new String[]{CAUSTIC});
		items.put(IAContent.itemCake, new String[]{TRACE});
		items.put(IAContent.itemMixedDeposit, new String[]{TRACE});
		items.put(IAContent.itemAgglomerate, new String[]{TRACE});
		items.put(IAContent.itemWetConcentrate, new String[]{RAD, TOXIC});
		items.put(IAContent.itemYellowcake, new String[]{RAD, TOXIC});
		items.put(IAContent.itemUraniumDioxide, new String[]{RAD, TOXIC});
		items.put(IAContent.itemGreenSalt, new String[]{RAD, TOXIC});
		items.put(IAContent.itemFluorinationAsh, new String[]{RAD, TOXIC});
		items.put(IAContent.itemDepletedUraniumOxide, new String[]{TRACE, TOXIC});
		items.put(IAContent.itemDepletedUraniumIngot, new String[]{TRACE});
		immersiveatomic.common.IARawMaterials.Metal du = immersiveatomic.common.IARawMaterials.Metal.DEPLETED_URANIUM;
		for(Item i : new Item[]{du.plate, du.storageItem, du.sheetmetalItem, du.slabItem})
			items.put(i, new String[]{TRACE});
		// the fuel line: the enriched powder is radioactive and toxic; pellets, rods and elements radioactive (sealed in the rod: no dust)
		items.put(immersiveatomic.common.IAFuel.itemEnrichedUraniumDioxide, new String[]{RAD, TOXIC});
		items.put(immersiveatomic.common.IAFuel.itemEnrichedPowderDrum, new String[]{RAD, TOXIC});
		for(Item i : new Item[]{immersiveatomic.common.IAFuel.itemGreenPellet, immersiveatomic.common.IAFuel.itemSinteredPellet,
				immersiveatomic.common.IAFuel.itemFuelRod, immersiveatomic.common.IAFuel.itemFuelElement})
			items.put(i, new String[]{RAD});
		fluids = new HashMap<>();
		fluids.put(IAContent.fluidSlurry.getName(), new String[]{CORR, RAD});
		fluids.put(IAContent.fluidCrudeSolution.getName(), new String[]{CORR, RAD});
		fluids.put(IAContent.fluidPurifiedSolution.getName(), new String[]{CORR, RAD});
		fluids.put(IAContent.fluidEffluent.getName(), new String[]{CORR, TRACE});
		fluids.put(IAContent.fluidDepletedEffluent.getName(), new String[]{CORR});
		fluids.put(IAContent.fluidSolvent.getName(), new String[]{FIRE});
		fluids.put(IAContent.fluidSludge.getName(), new String[]{TRACE});
		fluids.put(IAContent.fluidSulfuricAcid.getName(), new String[]{CORR, OXID});
		fluids.put(IAContent.fluidSteam.getName(), new String[]{HOT});
		fluids.put(IAContent.fluidHydrofluoricAcid.getName(), new String[]{CORR, TOXIC});
		fluids.put(IAContent.fluidDiluteHydrofluoricAcid.getName(), new String[]{CORR, TOXIC});
		for(net.minecraftforge.fluids.Fluid f : new net.minecraftforge.fluids.Fluid[]{immersiveatomic.common.IARawMaterials.fluidZirconiumSolution,
				immersiveatomic.common.IARawMaterials.fluidZirconiumSolutionPurified, immersiveatomic.common.IARawMaterials.fluidHafniumSolution,
				immersiveatomic.common.IARawMaterials.fluidBoricAcidSolution})
			fluids.put(f.getName(), new String[]{CORR});
		fluids.put(IAContent.fluidHydrogen.getName(), new String[]{FIRE});
		fluids.put(IAContent.fluidOxygen.getName(), new String[]{OXID});
		for(net.minecraftforge.fluids.Fluid f : new net.minecraftforge.fluids.Fluid[]{IAContent.fluidUF6, IAContent.fluidUF6Low, IAContent.fluidUF6Medium, IAContent.fluidUF6High, IAContent.fluidUF6VeryHigh})
			fluids.put(f.getName(), new String[]{RAD, CORR, TOXIC});
		fluids.put(IAContent.fluidUF6Depleted.getName(), new String[]{TRACE, CORR, TOXIC});
		fluids.put(IAContent.fluidFluorinatedEffluent.getName(), new String[]{CORR, TOXIC, TRACE});
	}

	@SubscribeEvent
	public static void onTooltip(ItemTooltipEvent event)
	{
		ItemStack stack = event.getItemStack();
		if(stack.isEmpty())
			return;
		if(items == null)
			build();
		String[] hazards = items.get(stack.getItem());
		if(hazards == null)
		{
			FluidStack fluid = FluidUtil.getFluidContained(stack);
			if(fluid != null)
				hazards = fluids.get(fluid.getFluid().getName());
		}
		if(hazards != null)
			for(String h : hazards)
				event.getToolTip().add(I18n.format("desc.immersiveatomic.hazard." + h));
		// Unfinished content (IARelease): the last line says so
		FluidStack contained = FluidUtil.getFluidContained(stack);
		if(immersiveatomic.common.IARelease.unfinished(stack.getItem()) || contained != null && immersiveatomic.common.IARelease.unfinished(contained.getFluid()))
			event.getToolTip().add(I18n.format("desc.immersiveatomic.work_in_progress"));
	}
}
