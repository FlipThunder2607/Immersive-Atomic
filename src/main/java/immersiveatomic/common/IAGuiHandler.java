package immersiveatomic.common;

import immersiveatomic.client.GuiAchesonFurnace;
import immersiveatomic.client.GuiAssemblyStation;
import immersiveatomic.client.GuiChemicalProcessor;
import immersiveatomic.client.GuiChemicalSeparator;
import immersiveatomic.client.GuiConcentrateDrum;
import immersiveatomic.client.GuiDeconversionUnit;
import immersiveatomic.client.GuiElectrolyzer;
import immersiveatomic.client.GuiEnrichmentUnit;
import immersiveatomic.client.GuiFilterPress;
import immersiveatomic.client.GuiHFKiln;
import immersiveatomic.client.GuiInstrumentationWorkbench;
import immersiveatomic.client.GuiIndustrialDryer;
import immersiveatomic.client.GuiMetalExtractor;
import immersiveatomic.client.GuiPelletPress;
import immersiveatomic.client.GuiPrecipitationUnit;
import immersiveatomic.client.GuiReconversionUnit;
import immersiveatomic.client.GuiSulfuricAcidUnit;
import immersiveatomic.common.block.TileAchesonFurnace;
import immersiveatomic.common.block.TileAssemblyStation;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileConcentrateDrum;
import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.block.TileEnrichmentUnit;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.block.TileInstrumentationWorkbench;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileMachinePart;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TilePelletPress;
import immersiveatomic.common.block.TilePrecipitationUnit;
import immersiveatomic.common.block.TileReconversionUnit;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import immersiveatomic.common.gui.ContainerAchesonFurnace;
import immersiveatomic.common.gui.ContainerAssemblyStation;
import immersiveatomic.common.gui.ContainerChemicalProcessor;
import immersiveatomic.common.gui.ContainerChemicalSeparator;
import immersiveatomic.common.gui.ContainerConcentrateDrum;
import immersiveatomic.common.gui.ContainerDeconversionUnit;
import immersiveatomic.common.gui.ContainerElectrolyzer;
import immersiveatomic.common.gui.ContainerEnrichmentUnit;
import immersiveatomic.common.gui.ContainerFilterPress;
import immersiveatomic.common.gui.ContainerHFKiln;
import immersiveatomic.common.gui.ContainerInstrumentationWorkbench;
import immersiveatomic.common.gui.ContainerIndustrialDryer;
import immersiveatomic.common.gui.ContainerMetalExtractor;
import immersiveatomic.common.gui.ContainerPelletPress;
import immersiveatomic.common.gui.ContainerPrecipitationUnit;
import immersiveatomic.common.gui.ContainerReconversionUnit;
import immersiveatomic.common.gui.ContainerSulfuricAcidUnit;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** Opened with the master's position; the client classes are only touched on the client. A new interface: its id, a line in each switch. */
public class IAGuiHandler implements IGuiHandler
{
	public static final int CHEMICAL_PROCESSOR = 0, FILTER_PRESS = 1, CHEMICAL_SEPARATOR = 2, METAL_EXTRACTOR = 3, PRECIPITATION_UNIT = 4, INDUSTRIAL_DRYER = 5,
			CONCENTRATE_DRUM = 6, SULFURIC_ACID_UNIT = 7, HF_KILN = 8, ELECTROLYZER = 9, ENRICHMENT_UNIT = 11,
			DECONVERSION_UNIT = 12, IN_WORKBENCH = 13, ASSEMBLY_STATION = 14, RECONVERSION_UNIT = 15, ACHESON_FURNACE = 16, PELLET_PRESS = 17, REDUCTION_UNIT = 18, HYDROFLUORINATOR = 19, FLUORINATION_UNIT = 20, NEUTRALIZER = 21, DOWNS_CELL = 22, DISTILLER = 23, DOSIMETER_PEN = 24, TEST_SOURCE = 25;

	/** Null when the tile is not the machine's (it may be gone, or another's, by the time the client opens it). */
	@Override
	public Container getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z)
	{
		if(id == DOSIMETER_PEN)                    // no place: x is the dose, in tenths of R
			return new immersiveatomic.common.gui.ContainerDosimeter(x / 10D);
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		if(te instanceof TileMachinePart && !((TileMachinePart)te).isMaster())
			return null;
		InventoryPlayer inv = player.inventory;
		switch(id)
		{
			case CHEMICAL_PROCESSOR: return te instanceof TileChemicalProcessor ? new ContainerChemicalProcessor(inv, (TileChemicalProcessor)te) : null;
			case FILTER_PRESS: return te instanceof TileFilterPress ? new ContainerFilterPress(inv, (TileFilterPress)te) : null;
			case CHEMICAL_SEPARATOR: return te instanceof TileChemicalSeparator ? new ContainerChemicalSeparator(inv, (TileChemicalSeparator)te) : null;
			case METAL_EXTRACTOR: return te instanceof TileMetalExtractor ? new ContainerMetalExtractor(inv, (TileMetalExtractor)te) : null;
			case PRECIPITATION_UNIT: return te instanceof TilePrecipitationUnit ? new ContainerPrecipitationUnit(inv, (TilePrecipitationUnit)te) : null;
			case INDUSTRIAL_DRYER: return te instanceof TileIndustrialDryer ? new ContainerIndustrialDryer(inv, (TileIndustrialDryer)te) : null;
			case CONCENTRATE_DRUM: return te instanceof TileConcentrateDrum ? new ContainerConcentrateDrum(inv, (TileConcentrateDrum)te) : null;
			case SULFURIC_ACID_UNIT: return te instanceof TileSulfuricAcidUnit ? new ContainerSulfuricAcidUnit(inv, (TileSulfuricAcidUnit)te) : null;
			case HF_KILN: return te instanceof TileHFKiln ? new ContainerHFKiln(inv, (TileHFKiln)te) : null;
			case ELECTROLYZER: return te instanceof TileElectrolyzer ? new ContainerElectrolyzer(inv, (TileElectrolyzer)te) : null;
			case ENRICHMENT_UNIT: return te instanceof TileEnrichmentUnit ? new ContainerEnrichmentUnit(inv, (TileEnrichmentUnit)te) : null;
			case DECONVERSION_UNIT: return te instanceof TileDeconversionUnit ? new ContainerDeconversionUnit(inv, (TileDeconversionUnit)te) : null;
			case REDUCTION_UNIT: return te instanceof immersiveatomic.common.block.TileReductionUnit ? new immersiveatomic.common.gui.ContainerReductionUnit(inv, (immersiveatomic.common.block.TileReductionUnit)te) : null;
			case HYDROFLUORINATOR: return te instanceof immersiveatomic.common.block.TileHydrofluorinator ? new immersiveatomic.common.gui.ContainerHydrofluorinator(inv, (immersiveatomic.common.block.TileHydrofluorinator)te) : null;
			case DOWNS_CELL: return te instanceof immersiveatomic.common.block.TileDownsCell ? new immersiveatomic.common.gui.ContainerDownsCell(inv, (immersiveatomic.common.block.TileDownsCell)te) : null;
			case TEST_SOURCE: return te instanceof immersiveatomic.common.block.TileTestSource ? new immersiveatomic.common.gui.ContainerTestSource((immersiveatomic.common.block.TileTestSource)te) : null;
			case DISTILLER: return te instanceof immersiveatomic.common.block.TileDistiller ? new immersiveatomic.common.gui.ContainerDistiller(inv, (immersiveatomic.common.block.TileDistiller)te) : null;
			case NEUTRALIZER: return te instanceof immersiveatomic.common.block.TileNeutralizer ? new immersiveatomic.common.gui.ContainerNeutralizer(inv, (immersiveatomic.common.block.TileNeutralizer)te) : null;
			case FLUORINATION_UNIT: return te instanceof immersiveatomic.common.block.TileFluorinationUnit ? new immersiveatomic.common.gui.ContainerFluorinationUnit(inv, (immersiveatomic.common.block.TileFluorinationUnit)te) : null;
			case IN_WORKBENCH: return te instanceof TileInstrumentationWorkbench ? new ContainerInstrumentationWorkbench(inv, (TileInstrumentationWorkbench)te) : null;
			case ASSEMBLY_STATION: return te instanceof TileAssemblyStation ? new ContainerAssemblyStation(inv, (TileAssemblyStation)te) : null;
			case RECONVERSION_UNIT: return te instanceof TileReconversionUnit ? new ContainerReconversionUnit(inv, (TileReconversionUnit)te) : null;
			case ACHESON_FURNACE: return te instanceof TileAchesonFurnace ? new ContainerAchesonFurnace(inv, (TileAchesonFurnace)te) : null;
			case PELLET_PRESS: return te instanceof TilePelletPress ? new ContainerPelletPress(inv, (TilePelletPress)te) : null;
			default: return null;
		}
	}

	@Override
	public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z)
	{
		Container c = getServerGuiElement(id, player, world, x, y, z);
		if(c == null)
			return null;
		switch(id)
		{
			case CHEMICAL_PROCESSOR: return new GuiChemicalProcessor((ContainerChemicalProcessor)c);
			case FILTER_PRESS: return new GuiFilterPress((ContainerFilterPress)c);
			case CHEMICAL_SEPARATOR: return new GuiChemicalSeparator((ContainerChemicalSeparator)c);
			case METAL_EXTRACTOR: return new GuiMetalExtractor((ContainerMetalExtractor)c);
			case PRECIPITATION_UNIT: return new GuiPrecipitationUnit((ContainerPrecipitationUnit)c);
			case INDUSTRIAL_DRYER: return new GuiIndustrialDryer((ContainerIndustrialDryer)c);
			case CONCENTRATE_DRUM: return new GuiConcentrateDrum((ContainerConcentrateDrum)c);
			case SULFURIC_ACID_UNIT: return new GuiSulfuricAcidUnit((ContainerSulfuricAcidUnit)c);
			case HF_KILN: return new GuiHFKiln((ContainerHFKiln)c);
			case ELECTROLYZER: return new GuiElectrolyzer((ContainerElectrolyzer)c);
			case ENRICHMENT_UNIT: return new GuiEnrichmentUnit((ContainerEnrichmentUnit)c);
			case DECONVERSION_UNIT: return new GuiDeconversionUnit((ContainerDeconversionUnit)c);
			case REDUCTION_UNIT: return new immersiveatomic.client.GuiReductionUnit((immersiveatomic.common.gui.ContainerReductionUnit)c);
			case HYDROFLUORINATOR: return new immersiveatomic.client.GuiHydrofluorinator((immersiveatomic.common.gui.ContainerHydrofluorinator)c);
			case DOWNS_CELL: return new immersiveatomic.client.GuiDownsCell((immersiveatomic.common.gui.ContainerDownsCell)c);
			case DOSIMETER_PEN: return new immersiveatomic.client.GuiDosimeter((immersiveatomic.common.gui.ContainerDosimeter)c);
			case TEST_SOURCE: return new immersiveatomic.client.GuiTestSource((immersiveatomic.common.gui.ContainerTestSource)c);
			case DISTILLER: return new immersiveatomic.client.GuiDistiller((immersiveatomic.common.gui.ContainerDistiller)c);
			case NEUTRALIZER: return new immersiveatomic.client.GuiNeutralizer((immersiveatomic.common.gui.ContainerNeutralizer)c);
			case FLUORINATION_UNIT: return new immersiveatomic.client.GuiFluorinationUnit((immersiveatomic.common.gui.ContainerFluorinationUnit)c);
			case IN_WORKBENCH: return new GuiInstrumentationWorkbench((ContainerInstrumentationWorkbench)c);
			case ASSEMBLY_STATION: return new GuiAssemblyStation((ContainerAssemblyStation)c);
			case RECONVERSION_UNIT: return new GuiReconversionUnit((ContainerReconversionUnit)c);
			case ACHESON_FURNACE: return new GuiAchesonFurnace((ContainerAchesonFurnace)c);
			case PELLET_PRESS: return new GuiPelletPress((ContainerPelletPress)c);
			default: return null;
		}
	}
}
