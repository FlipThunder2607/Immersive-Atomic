package immersiveatomic.client;

import java.util.HashMap;
import java.util.Map;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INContent;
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
		items.put(INContent.itemReagent, new String[]{OXID});
		items.put(INContent.itemResidue, new String[]{RAD, CORR});
		items.put(INContent.itemNeutralizedResidue, new String[]{RAD});
		items.put(INContent.itemQuicklime, new String[]{CAUSTIC});
		items.put(INContent.itemCake, new String[]{TRACE});
		items.put(INContent.itemMixedDeposit, new String[]{TRACE});
		items.put(INContent.itemAgglomerate, new String[]{TRACE});
		items.put(INContent.itemWetConcentrate, new String[]{RAD, TOXIC});
		items.put(INContent.itemYellowcake, new String[]{RAD, TOXIC});
		items.put(INContent.itemUraniumDioxide, new String[]{RAD, TOXIC});
		items.put(INContent.itemGreenSalt, new String[]{RAD, TOXIC});
		items.put(INContent.itemFluorinationAsh, new String[]{RAD, TOXIC});
		items.put(INContent.itemDepletedUraniumOxide, new String[]{TRACE, TOXIC});
		items.put(INContent.itemDepletedUraniumIngot, new String[]{TRACE});
		immersiveatomic.common.INRawMaterials.Metal du = immersiveatomic.common.INRawMaterials.Metal.DEPLETED_URANIUM;
		for(Item i : new Item[]{du.plate, du.storageItem, du.sheetmetalItem, du.slabItem})
			items.put(i, new String[]{TRACE});
		// the fuel line: the enriched powder is radioactive and toxic; pellets, rods and elements radioactive (sealed in the rod: no dust)
		items.put(immersiveatomic.common.INFuel.itemEnrichedUraniumDioxide, new String[]{RAD, TOXIC});
		items.put(immersiveatomic.common.INFuel.itemEnrichedPowderDrum, new String[]{RAD, TOXIC});
		for(Item i : new Item[]{immersiveatomic.common.INFuel.itemGreenPellet, immersiveatomic.common.INFuel.itemSinteredPellet,
				immersiveatomic.common.INFuel.itemFuelRod, immersiveatomic.common.INFuel.itemFuelElement})
			items.put(i, new String[]{RAD});
		fluids = new HashMap<>();
		fluids.put(INContent.fluidSlurry.getName(), new String[]{CORR, RAD});
		fluids.put(INContent.fluidCrudeSolution.getName(), new String[]{CORR, RAD});
		fluids.put(INContent.fluidPurifiedSolution.getName(), new String[]{CORR, RAD});
		fluids.put(INContent.fluidEffluent.getName(), new String[]{CORR, TRACE});
		fluids.put(INContent.fluidDepletedEffluent.getName(), new String[]{CORR});
		fluids.put(INContent.fluidSolvent.getName(), new String[]{FIRE});
		fluids.put(INContent.fluidSludge.getName(), new String[]{TRACE});
		fluids.put(INContent.fluidSulfuricAcid.getName(), new String[]{CORR, OXID});
		fluids.put(INContent.fluidSteam.getName(), new String[]{HOT});
		fluids.put(INContent.fluidHydrofluoricAcid.getName(), new String[]{CORR, TOXIC});
		fluids.put(INContent.fluidDiluteHydrofluoricAcid.getName(), new String[]{CORR, TOXIC});
		for(net.minecraftforge.fluids.Fluid f : new net.minecraftforge.fluids.Fluid[]{immersiveatomic.common.INRawMaterials.fluidZirconiumSolution,
				immersiveatomic.common.INRawMaterials.fluidZirconiumSolutionPurified, immersiveatomic.common.INRawMaterials.fluidHafniumSolution,
				immersiveatomic.common.INRawMaterials.fluidBoricAcidSolution})
			fluids.put(f.getName(), new String[]{CORR});
		fluids.put(INContent.fluidHydrogen.getName(), new String[]{FIRE});
		fluids.put(INContent.fluidOxygen.getName(), new String[]{OXID});
		for(net.minecraftforge.fluids.Fluid f : new net.minecraftforge.fluids.Fluid[]{INContent.fluidUF6, INContent.fluidUF6Low, INContent.fluidUF6Medium, INContent.fluidUF6High, INContent.fluidUF6VeryHigh})
			fluids.put(f.getName(), new String[]{RAD, CORR, TOXIC});
		fluids.put(INContent.fluidUF6Depleted.getName(), new String[]{TRACE, CORR, TOXIC});
		fluids.put(INContent.fluidFluorinatedEffluent.getName(), new String[]{CORR, TOXIC, TRACE});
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
		// Unfinished content (INRelease): the last line says so
		FluidStack contained = FluidUtil.getFluidContained(stack);
		if(immersiveatomic.common.INRelease.unfinished(stack.getItem()) || contained != null && immersiveatomic.common.INRelease.unfinished(contained.getFluid()))
			event.getToolTip().add(I18n.format("desc.immersiveatomic.work_in_progress"));
	}
}
