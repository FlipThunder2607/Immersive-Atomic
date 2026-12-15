package immersiveatomic.common;

import immersiveatomic.client.GuiChemicalProcessor;
import immersiveatomic.client.GuiChemicalSeparator;
import immersiveatomic.client.GuiConcentrateDrum;
import immersiveatomic.client.GuiFilterPress;
import immersiveatomic.client.GuiIndustrialDryer;
import immersiveatomic.client.GuiMetalExtractor;
import immersiveatomic.client.GuiPrecipitationUnit;
import immersiveatomic.client.GuiSulfuricAcidUnit;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileConcentrateDrum;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TilePrecipitationUnit;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import immersiveatomic.common.gui.ContainerChemicalProcessor;
import immersiveatomic.common.gui.ContainerChemicalSeparator;
import immersiveatomic.common.gui.ContainerConcentrateDrum;
import immersiveatomic.common.gui.ContainerFilterPress;
import immersiveatomic.common.gui.ContainerIndustrialDryer;
import immersiveatomic.common.gui.ContainerMetalExtractor;
import immersiveatomic.common.gui.ContainerPrecipitationUnit;
import immersiveatomic.common.gui.ContainerSulfuricAcidUnit;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** Opened with the master's position; the client class is only touched on the client. */
public class INGuiHandler implements IGuiHandler
{
	public static final int ACHESON_FURNACE = 16, PELLET_PRESS = 17;

	private static immersiveatomic.common.gui.ContainerPelletPress pelletPress(EntityPlayer player, World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TilePelletPress && ((immersiveatomic.common.block.TilePelletPress)te).isMaster() ? new immersiveatomic.common.gui.ContainerPelletPress(player.inventory, (immersiveatomic.common.block.TilePelletPress)te) : null;
	}

	private static immersiveatomic.common.gui.ContainerAchesonFurnace acheson(EntityPlayer player, World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		if(te instanceof immersiveatomic.common.block.TileAchesonFurnace && ((immersiveatomic.common.block.TileAchesonFurnace)te).isMaster())
			return new immersiveatomic.common.gui.ContainerAchesonFurnace(player.inventory, (immersiveatomic.common.block.TileAchesonFurnace)te);
		return null;
	}
	public static final int CHEMICAL_PROCESSOR = 0, FILTER_PRESS = 1, CHEMICAL_SEPARATOR = 2, METAL_EXTRACTOR = 3, PRECIPITATION_UNIT = 4, INDUSTRIAL_DRYER = 5, CONCENTRATE_DRUM = 6, SULFURIC_ACID_UNIT = 7, HF_KILN = 8, ELECTROLYZER = 9, CONVERSION_UNIT = 10, ENRICHMENT_UNIT = 11, DECONVERSION_UNIT = 12, IN_WORKBENCH = 13, ASSEMBLY_STATION = 14, RECONVERSION_UNIT = 15;

	static TileChemicalProcessor master(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TileChemicalProcessor && ((TileChemicalProcessor)te).isMaster() ? (TileChemicalProcessor)te : null;
	}

	static TileFilterPress filterPress(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TileFilterPress && ((TileFilterPress)te).isMaster() ? (TileFilterPress)te : null;
	}

	static TileChemicalSeparator separator(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TileChemicalSeparator && ((TileChemicalSeparator)te).isMaster() ? (TileChemicalSeparator)te : null;
	}

	static TileMetalExtractor extractor(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TileMetalExtractor && ((TileMetalExtractor)te).isMaster() ? (TileMetalExtractor)te : null;
	}

	static TilePrecipitationUnit precipitation(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TilePrecipitationUnit && ((TilePrecipitationUnit)te).isMaster() ? (TilePrecipitationUnit)te : null;
	}

	static TileIndustrialDryer dryer(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TileIndustrialDryer && ((TileIndustrialDryer)te).isMaster() ? (TileIndustrialDryer)te : null;
	}

	static TileSulfuricAcidUnit acidUnit(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TileSulfuricAcidUnit && ((TileSulfuricAcidUnit)te).isMaster() ? (TileSulfuricAcidUnit)te : null;
	}

	static immersiveatomic.common.block.TileHFKiln kiln(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TileHFKiln && ((immersiveatomic.common.block.TileHFKiln)te).isMaster() ? (immersiveatomic.common.block.TileHFKiln)te : null;
	}

	static immersiveatomic.common.block.TileDeconversionUnit deconversionUnit(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TileDeconversionUnit && ((immersiveatomic.common.block.TileDeconversionUnit)te).isMaster() ? (immersiveatomic.common.block.TileDeconversionUnit)te : null;
	}

	static immersiveatomic.common.block.TileConversionUnit conversionUnit(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TileConversionUnit && ((immersiveatomic.common.block.TileConversionUnit)te).isMaster() ? (immersiveatomic.common.block.TileConversionUnit)te : null;
	}

	static immersiveatomic.common.block.TileEnrichmentBase enrichmentUnit(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TileEnrichmentBase && ((immersiveatomic.common.block.TileEnrichmentBase)te).isMaster() ? (immersiveatomic.common.block.TileEnrichmentBase)te : null;
	}

	static immersiveatomic.common.block.TileElectrolyzer electrolyzer(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TileElectrolyzer && ((immersiveatomic.common.block.TileElectrolyzer)te).isMaster() ? (immersiveatomic.common.block.TileElectrolyzer)te : null;
	}

	static immersiveatomic.common.block.TileReconversionUnit reconversion(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TileReconversionUnit && ((immersiveatomic.common.block.TileReconversionUnit)te).isMaster() ? (immersiveatomic.common.block.TileReconversionUnit)te : null;
	}

	static immersiveatomic.common.block.TileAssemblyStation station(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof immersiveatomic.common.block.TileAssemblyStation && ((immersiveatomic.common.block.TileAssemblyStation)te).isMaster()
				? (immersiveatomic.common.block.TileAssemblyStation)te : null;
	}

	static TileConcentrateDrum drum(World world, int x, int y, int z)
	{
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return te instanceof TileConcentrateDrum ? (TileConcentrateDrum)te : null;
	}

	@Override
	public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z)
	{
		if(id == PELLET_PRESS)
			return pelletPress(player, world, x, y, z);
		if(id == ACHESON_FURNACE)
			return acheson(player, world, x, y, z);
		if(id == RECONVERSION_UNIT)
		{
			immersiveatomic.common.block.TileReconversionUnit r = reconversion(world, x, y, z);
			return r == null ? null : new immersiveatomic.common.gui.ContainerReconversionUnit(player.inventory, r);
		}
		if(id == ASSEMBLY_STATION)
		{
			immersiveatomic.common.block.TileAssemblyStation st = station(world, x, y, z);
			return st == null ? null : new immersiveatomic.common.gui.ContainerAssemblyStation(player.inventory, st);
		}
		if(id == IN_WORKBENCH)
		{
			TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
			return te instanceof immersiveatomic.common.block.TileINWorkbench
					? new immersiveatomic.common.gui.ContainerINWorkbench(player.inventory, (immersiveatomic.common.block.TileINWorkbench)te) : null;
		}
		if(id == SULFURIC_ACID_UNIT)
		{
			TileSulfuricAcidUnit a = acidUnit(world, x, y, z);
			return a == null ? null : new ContainerSulfuricAcidUnit(player.inventory, a);
		}
		if(id == HF_KILN)
		{
			immersiveatomic.common.block.TileHFKiln k = kiln(world, x, y, z);
			return k == null ? null : new immersiveatomic.common.gui.ContainerHFKiln(player.inventory, k);
		}
		if(id == DECONVERSION_UNIT)
		{
			immersiveatomic.common.block.TileDeconversionUnit d = deconversionUnit(world, x, y, z);
			return d == null ? null : new immersiveatomic.common.gui.ContainerDeconversionUnit(player.inventory, d);
		}
		if(id == ELECTROLYZER)
		{
			immersiveatomic.common.block.TileElectrolyzer e = electrolyzer(world, x, y, z);
			return e == null ? null : new immersiveatomic.common.gui.ContainerElectrolyzer(player.inventory, e);
		}
		if(id == CONVERSION_UNIT)
		{
			immersiveatomic.common.block.TileConversionUnit c = conversionUnit(world, x, y, z);
			return c == null ? null : new immersiveatomic.common.gui.ContainerConversionUnit(player.inventory, c);
		}
		if(id == ENRICHMENT_UNIT)
		{
			immersiveatomic.common.block.TileEnrichmentBase e = enrichmentUnit(world, x, y, z);
			return e == null ? null : new immersiveatomic.common.gui.ContainerEnrichmentUnit(player.inventory, e);
		}
		if(id == CONCENTRATE_DRUM)
		{
			TileConcentrateDrum d = drum(world, x, y, z);
			return d == null ? null : new ContainerConcentrateDrum(player.inventory, d);
		}
		if(id == INDUSTRIAL_DRYER)
		{
			TileIndustrialDryer d = dryer(world, x, y, z);
			return d == null ? null : new ContainerIndustrialDryer(player.inventory, d);
		}
		if(id == PRECIPITATION_UNIT)
		{
			TilePrecipitationUnit p = precipitation(world, x, y, z);
			return p == null ? null : new ContainerPrecipitationUnit(player.inventory, p);
		}
		if(id == METAL_EXTRACTOR)
		{
			TileMetalExtractor e = extractor(world, x, y, z);
			return e == null ? null : new ContainerMetalExtractor(player.inventory, e);
		}
		if(id == CHEMICAL_SEPARATOR)
		{
			TileChemicalSeparator s = separator(world, x, y, z);
			return s == null ? null : new ContainerChemicalSeparator(player.inventory, s);
		}
		if(id == FILTER_PRESS)
		{
			TileFilterPress f = filterPress(world, x, y, z);
			return f == null ? null : new ContainerFilterPress(player.inventory, f);
		}
		TileChemicalProcessor m = id == CHEMICAL_PROCESSOR ? master(world, x, y, z) : null;
		return m == null ? null : new ContainerChemicalProcessor(player.inventory, m);
	}

	@Override
	public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z)
	{
		if(id == PELLET_PRESS)
		{
			immersiveatomic.common.gui.ContainerPelletPress press = pelletPress(player, world, x, y, z);
			return press == null ? null : new immersiveatomic.client.GuiPelletPress(press);
		}
		if(id == ACHESON_FURNACE)
		{
			immersiveatomic.common.gui.ContainerAchesonFurnace container = acheson(player, world, x, y, z);
			return container == null ? null : new immersiveatomic.client.GuiAchesonFurnace(container);
		}
		if(id == RECONVERSION_UNIT)
		{
			immersiveatomic.common.block.TileReconversionUnit r = reconversion(world, x, y, z);
			return r == null ? null : new immersiveatomic.client.GuiReconversionUnit(new immersiveatomic.common.gui.ContainerReconversionUnit(player.inventory, r));
		}
		if(id == ASSEMBLY_STATION)
		{
			immersiveatomic.common.block.TileAssemblyStation st = station(world, x, y, z);
			return st == null ? null : new immersiveatomic.client.GuiAssemblyStation(new immersiveatomic.common.gui.ContainerAssemblyStation(player.inventory, st));
		}
		if(id == IN_WORKBENCH)
		{
			TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
			return te instanceof immersiveatomic.common.block.TileINWorkbench ? new immersiveatomic.client.GuiINWorkbench(
					new immersiveatomic.common.gui.ContainerINWorkbench(player.inventory, (immersiveatomic.common.block.TileINWorkbench)te)) : null;
		}
		if(id == SULFURIC_ACID_UNIT)
		{
			TileSulfuricAcidUnit a = acidUnit(world, x, y, z);
			return a == null ? null : new GuiSulfuricAcidUnit(new ContainerSulfuricAcidUnit(player.inventory, a));
		}
		if(id == HF_KILN)
		{
			immersiveatomic.common.block.TileHFKiln k = kiln(world, x, y, z);
			return k == null ? null : new immersiveatomic.client.GuiHFKiln(new immersiveatomic.common.gui.ContainerHFKiln(player.inventory, k));
		}
		if(id == DECONVERSION_UNIT)
		{
			immersiveatomic.common.block.TileDeconversionUnit d = deconversionUnit(world, x, y, z);
			return d == null ? null : new immersiveatomic.client.GuiDeconversionUnit(new immersiveatomic.common.gui.ContainerDeconversionUnit(player.inventory, d));
		}
		if(id == ELECTROLYZER)
		{
			immersiveatomic.common.block.TileElectrolyzer e = electrolyzer(world, x, y, z);
			return e == null ? null : new immersiveatomic.client.GuiElectrolyzer(new immersiveatomic.common.gui.ContainerElectrolyzer(player.inventory, e));
		}
		if(id == CONVERSION_UNIT)
		{
			immersiveatomic.common.block.TileConversionUnit c = conversionUnit(world, x, y, z);
			return c == null ? null : new immersiveatomic.client.GuiConversionUnit(new immersiveatomic.common.gui.ContainerConversionUnit(player.inventory, c));
		}
		if(id == ENRICHMENT_UNIT)
		{
			immersiveatomic.common.block.TileEnrichmentBase e = enrichmentUnit(world, x, y, z);
			return e == null ? null : new immersiveatomic.client.GuiEnrichmentUnit(new immersiveatomic.common.gui.ContainerEnrichmentUnit(player.inventory, e));
		}
		if(id == CONCENTRATE_DRUM)
		{
			TileConcentrateDrum d = drum(world, x, y, z);
			return d == null ? null : new GuiConcentrateDrum(new ContainerConcentrateDrum(player.inventory, d));
		}
		if(id == INDUSTRIAL_DRYER)
		{
			TileIndustrialDryer d = dryer(world, x, y, z);
			return d == null ? null : new GuiIndustrialDryer(new ContainerIndustrialDryer(player.inventory, d));
		}
		if(id == PRECIPITATION_UNIT)
		{
			TilePrecipitationUnit p = precipitation(world, x, y, z);
			return p == null ? null : new GuiPrecipitationUnit(new ContainerPrecipitationUnit(player.inventory, p));
		}
		if(id == METAL_EXTRACTOR)
		{
			TileMetalExtractor e = extractor(world, x, y, z);
			return e == null ? null : new GuiMetalExtractor(new ContainerMetalExtractor(player.inventory, e));
		}
		if(id == CHEMICAL_SEPARATOR)
		{
			TileChemicalSeparator s = separator(world, x, y, z);
			return s == null ? null : new GuiChemicalSeparator(new ContainerChemicalSeparator(player.inventory, s));
		}
		if(id == FILTER_PRESS)
		{
			TileFilterPress f = filterPress(world, x, y, z);
			return f == null ? null : new GuiFilterPress(new ContainerFilterPress(player.inventory, f));
		}
		TileChemicalProcessor m = id == CHEMICAL_PROCESSOR ? master(world, x, y, z) : null;
		return m == null ? null : new GuiChemicalProcessor(new ContainerChemicalProcessor(player.inventory, m));
	}
}
