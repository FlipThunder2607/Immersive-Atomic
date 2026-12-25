package immersiveatomic.client.waila;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.*;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaPlugin;
import mcp.mobius.waila.api.IWailaRegistrar;
import mcp.mobius.waila.api.WailaPlugin;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Hwyla: a formed machine's part shows the machine (its name and its 3D model), while picking the block (the middle
 * button) gives the block the part replaced (the user, 01/11). Hwyla finds this class by its annotation; nothing else
 * refers to it, so the mod runs without Hwyla.
 */
@WailaPlugin
public class IAWailaPlugin implements IWailaPlugin
{
	@Override
	public void register(IWailaRegistrar registrar)
	{
		machine(registrar, BlockChemicalProcessor.class, () -> IAContent.itemChemicalProcessor);
		machine(registrar, BlockFilterPress.class, () -> IAContent.itemFilterPress);
		machine(registrar, BlockChemicalSeparator.class, () -> IAContent.itemChemicalSeparator);
		machine(registrar, BlockMetalExtractor.class, () -> IAContent.itemMetalExtractor);
		machine(registrar, BlockPrecipitationUnit.class, () -> IAContent.itemPrecipitationUnit);
		machine(registrar, BlockIndustrialDryer.class, () -> IAContent.itemIndustrialDryer);
		machine(registrar, BlockSulfuricAcidUnit.class, () -> IAContent.itemSulfuricAcidUnit);
		machine(registrar, BlockHFKiln.class, () -> IAContent.itemHFKiln);
		machine(registrar, immersiveatomic.common.block.BlockDeconversionUnit.class, () -> IAContent.itemDeconversionUnit);
		machine(registrar, BlockElectrolyzer.class, () -> IAContent.itemElectrolyzer);
		machine(registrar, immersiveatomic.common.block.BlockReductionUnit.class, () -> IAContent.itemReductionUnit);
		machine(registrar, immersiveatomic.common.block.BlockHydrofluorinator.class, () -> IAContent.itemHydrofluorinator);
		machine(registrar, immersiveatomic.common.block.BlockDownsCell.class, () -> IAContent.itemDownsCell);
		machine(registrar, immersiveatomic.common.block.BlockDistiller.class, () -> IAContent.itemDistiller);
		machine(registrar, immersiveatomic.common.block.BlockNeutralizer.class, () -> IAContent.itemNeutralizer);
		machine(registrar, immersiveatomic.common.block.BlockFluorinationUnit.class, () -> IAContent.itemFluorinationUnit);
		machine(registrar, immersiveatomic.common.block.BlockEnrichmentUnit.class, () -> IAContent.itemEnrichmentUnit);
		registrar.registerStackProvider(new IWailaDataProvider()
		{
			@Override
			public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config)
			{
				// Hwyla's accessor can still hold the block from before the structure formed: ask the world, and take no stack from anything else
				Block block = accessor.getWorld().getBlockState(accessor.getPosition()).getBlock();
				return block instanceof immersiveatomic.common.block.BlockComputerMachine
						? new ItemStack(IAContent.itemComputerMachines[((immersiveatomic.common.block.BlockComputerMachine)block).structure.index]) : ItemStack.EMPTY;
			}
		}, immersiveatomic.common.block.BlockComputerMachine.class);
		// the fuel line family: the station and the Reconversion Unit show as themselves (the others have no icon yet)
		registrar.registerStackProvider(new IWailaDataProvider()
		{
			@Override
			public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config)
			{
				Block block = accessor.getWorld().getBlockState(accessor.getPosition()).getBlock();
				int kind = block instanceof immersiveatomic.common.block.BlockFuelLine ? ((immersiveatomic.common.block.BlockFuelLine)block).kind() : -1;
				return kind == immersiveatomic.common.multiblock.FuelLineStructure.ASSEMBLY_STATION.kind() ? new ItemStack(IAContent.itemAssemblyStation)
						: kind == immersiveatomic.common.multiblock.FuelLineStructure.RECONVERSION.kind() ? new ItemStack(IAContent.itemReconversionUnit)
						: kind == immersiveatomic.common.multiblock.FuelLineStructure.ACHESON.kind() ? new ItemStack(IAContent.itemAchesonFurnace) : ItemStack.EMPTY;
			}
		}, immersiveatomic.common.block.BlockFuelLine.class);
	}

	static void machine(IWailaRegistrar registrar, Class<? extends Block> block, java.util.function.Supplier<Item> item)
	{
		registrar.registerStackProvider(new IWailaDataProvider()
		{
			@Override
			public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config)
			{
				return new ItemStack(item.get());
			}
		}, block);
	}
}
