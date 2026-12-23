package immersiveatomic.common.multiblock;

import java.util.HashMap;
import java.util.Map;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.TileEntityIESlab;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockEnrichmentUnit;
import immersiveatomic.common.block.EnrichmentUnitProcess;
import immersiveatomic.common.block.TileEnrichmentUnit;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;

/**
 * The growing Enrichment Unit in a world of IE's own blocks: forms with the modules already there, in all 8 orientations,
 * grows by the hammer without losing what it holds, and gives every block back. Then its process (EnrichmentUnitProcess).
 */
public class EnrichmentUnitTest
{
	static final BlockPos TRIGGER = new BlockPos(100, 64, -30);

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	static void blocks()
	{
		((ForgeRegistry)ForgeRegistries.BLOCKS).unfreeze();
		((ForgeRegistry)ForgeRegistries.ITEMS).unfreeze();
		for(Block b : IEContent.registeredIEBlocks)   // IE makes them all as its class loads
			ForgeRegistries.BLOCKS.register(b.setRegistryName("minecraft", b.getTranslationKey()));
		for(net.minecraft.item.Item i : IEContent.registeredIEItems)
			if(i instanceof ItemBlock)
				ForgeRegistries.ITEMS.register(i.setRegistryName("minecraft", ((ItemBlock)i).getBlock().getTranslationKey()));
		IAContent.blockEngineering = new Block[5];
		IAContent.blockEngineering[4] = new Block(Material.IRON) { }.setRegistryName("minecraft", "chemical_engineering");
		ForgeRegistries.BLOCKS.register(IAContent.blockEngineering[4]);
		ForgeRegistries.ITEMS.register(new ItemBlock(IAContent.blockEngineering[4]).setRegistryName("minecraft", "chemical_engineering"));
		IAContent.blockEnrichmentUnit = new BlockEnrichmentUnit();
		TileEntity.register("test_enrichment", TileEnrichmentUnit.class);
		TileEntity.register("test_slab", TileEntityIESlab.class);
		TileEntity.register("test_pipe", blusunrize.immersiveengineering.common.blocks.metal.TileEntityFluidPipe.class);
		TileEntity.register("test_pump", blusunrize.immersiveengineering.common.blocks.metal.TileEntityFluidPump.class);
	}

	static class World extends MachineMultiblockTest.FakeWorld
	{
		@Override public BlockPos getSpawnPoint() { return TRIGGER; }

		void build(EnumFacing facing, boolean mirror, int from, int to)
		{
			MultiblockEnrichmentUnit m = MultiblockEnrichmentUnit.of(to);
			int first = from == 0 ? m.structure.minDz : EnrichmentUnitStructure.shape(from).maxDz + 1;
			for(int dy = m.structure.minDy; dy <= m.structure.maxDy; dy++)
				for(int dz = first; dz <= m.structure.maxDz; dz++)
					for(int dx = m.structure.minDx; dx <= m.structure.maxDx; dx++)
						if(m.structure.isPart(dx, dy, dz))
						{
							char c = m.structure.get(dx, dy, dz);
							BlockPos p = m.toWorld(TRIGGER, facing, mirror, dx, dy, dz);
							setBlockState(p, m.stateFor(c));
							if(c == 'u')
								((TileEntityIESlab)getTileEntity(p)).slabType = 1;
						}
		}

		/** The blocks not formed yet. */
		Map<BlockPos, IBlockState> loose()
		{
			Map<BlockPos, IBlockState> out = new HashMap<>(blocks);
			out.values().removeIf(b -> b.getBlock() == Blocks.AIR || b.getBlock() == IAContent.blockEnrichmentUnit);
			return out;
		}

		void formed(EnumFacing facing, boolean mirror, int modules)
		{
			String who = facing + (mirror ? " mirrored, " : ", ") + modules + ": ";
			int parts = 0, masters = 0;
			for(Map.Entry<BlockPos, TileEntity> e : tiles.entrySet())
				if(e.getValue() instanceof TileEnrichmentUnit)
				{
					TileEnrichmentUnit t = (TileEnrichmentUnit)e.getValue();
					parts++;
					masters += t.isMaster() ? 1 : 0;
					check(t.modules() == modules, who + "a part has " + t.modules() + " modules");
					check(t.getTriggerPos().equals(TRIGGER) && t.getFacing() == facing && t.isMirrored() == mirror && t.getMaster() != null, who + "part at " + e.getKey());
				}
			check(parts == 281 + 151 * (modules - 1) && masters == 1, who + parts + " parts, " + masters + " masters");
		}
	}

	static BlockPos converter(EnumFacing facing, boolean mirror, int module)
	{
		return MultiblockEnrichmentUnit.of(4).toWorld(TRIGGER, facing, mirror, 1, 1, 2 + 5 * (module - 1));
	}

	static void grows(EnumFacing facing, boolean mirror)
	{
		World world = new World();
		EntityPlayer player = new Player(world);
		MultiblockEnrichmentUnit m = MultiblockEnrichmentUnit.instance;
		String who = facing + (mirror ? " mirrored" : "");
		world.build(facing, mirror, 0, 1);
		Map<BlockPos, IBlockState> before = new HashMap<>(world.blocks);
		check(!m.createStructure(world, converter(facing, mirror, 1), EnumFacing.UP, player), who + ": a converter alone forms nothing");
		check(m.isBlockTrigger(world.getBlockState(TRIGGER)) && m.isBlockTrigger(world.getBlockState(converter(facing, mirror, 1))), "triggers");
		check(m.createStructure(world, TRIGGER, EnumFacing.WEST, player), who + ": forms");
		world.formed(facing, mirror, 1);
		TileEnrichmentUnit master = ((TileEnrichmentUnit)world.getTileEntity(TRIGGER)).getMaster();
		EnrichmentUnitProcess.fill(master, 5000);

		check(!m.createStructure(world, converter(facing, mirror, 2), EnumFacing.UP, player), who + ": nothing to add");
		world.build(facing, mirror, 1, 2);
		before.putAll(world.loose());
		world.setBlockState(MultiblockEnrichmentUnit.of(2).toWorld(TRIGGER, facing, mirror, 5, 1, 9), Blocks.AIR.getDefaultState());
		check(!m.createStructure(world, converter(facing, mirror, 2), EnumFacing.UP, player), who + ": an unfinished module stays out");
		world.formed(facing, mirror, 1);
		world.build(facing, mirror, 1, 2);
		check(m.createStructure(world, converter(facing, mirror, 2), EnumFacing.UP, player), who + ": grows by one");
		world.formed(facing, mirror, 2);
		check(((TileEnrichmentUnit)world.getTileEntity(TRIGGER)).getMaster() == master && EnrichmentUnitProcess.feed(master) == 5000, who + ": keeps what it holds");

		world.build(facing, mirror, 2, 4);
		before.putAll(world.loose());
		check(m.createStructure(world, converter(facing, mirror, 4), EnumFacing.UP, player), who + ": grows by two at once");
		world.formed(facing, mirror, 4);

		BlockPos broken = MultiblockEnrichmentUnit.of(4).toWorld(TRIGGER, facing, mirror, 4, 2, 21);   // a centrifuge of the last module
		world.setBlockState(broken, Blocks.AIR.getDefaultState());
		before.remove(broken);
		check(before.size() == 281 + 151 * 3 - 1, "blocks to compare " + before.size());
		for(Map.Entry<BlockPos, IBlockState> e : before.entrySet())
			check(world.getBlockState(e.getKey()) == e.getValue(), who + ": not put back at " + e.getKey() + ": " + world.getBlockState(e.getKey()));
		int slabs = 0;
		for(TileEntity te : world.tiles.values())
			if(te instanceof TileEntityIESlab)
			{
				slabs++;
				check(((TileEntityIESlab)te).slabType == 1, who + ": slab half");
			}
		check(slabs == 7 + 3 * 5, who + ": " + slabs + " slabs");
		world.build(facing, mirror, 0, 4);
		check(m.createStructure(world, TRIGGER, EnumFacing.UP, player), who + ": forms whole");
		world.formed(facing, mirror, 4);
	}

	static class Player extends EntityPlayer
	{
		Player(World world)
		{
			super(world, new com.mojang.authlib.GameProfile(new java.util.UUID(0, 1), "test"));
		}

		@Override public boolean isSpectator() { return false; }

		@Override public boolean isCreative() { return true; }
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		EnrichmentUnitProcess.fluids();
		blocks();
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				grows(facing, mirror);
		EnrichmentUnitProcess.run();
		System.out.println("EnrichmentUnitTest OK");
	}
}
