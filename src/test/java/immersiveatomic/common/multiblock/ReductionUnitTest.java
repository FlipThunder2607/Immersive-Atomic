package immersiveatomic.common.multiblock;

import java.util.HashMap;
import java.util.Map;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.blocks.TileEntityIESlab;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityConveyorBelt;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockReductionUnit;
import immersiveatomic.common.block.ReductionUnitProcess;
import immersiveatomic.common.block.TileMachinePart;
import immersiveatomic.common.block.TileReductionUnit;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import static immersiveatomic.common.multiblock.ReductionUnitStructure.*;

/** The Reduction Unit: its build as in the save, formed and taken apart in all 8 orientations; then its process (ReductionUnitProcess). */
public class ReductionUnitTest
{
	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	static void structure()
	{
		String codes = "sSNATfpHQCXGchlbaR";
		int[] counts = {45, 105, 75, 50, 30, 129, 27, 21, 19, 16, 5, 5, 4, 4, 4, 7, 6, 1};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() - SHAPE.count('a') == 547, "parts: " + SHAPE.totalParts());
		check(SHAPE.get(0, 0, 0) == TRIGGER && SHAPE.portAt(0, 0, 0) == PORT_REDSTONE, "trigger");
		check(SHAPE.get(SHAPE.masterDx, SHAPE.masterDy, SHAPE.masterDz) == 'Q', "the master is the reactor's core");
		for(int[] p : PORTS)
		{
			check(SHAPE.portAt(p[0], p[1], p[2]) == p[3], "port " + p[3]);
			char c = SHAPE.get(p[0], p[1], p[2]);
			check(c == (p[3] == PORT_ENERGY ? 'H' : p[3] == PORT_REDSTONE ? 'R' : p[3] == PORT_HYDROGEN || p[3] == PORT_WATER ? 'Q' : 'X'), "port " + p[3] + " on " + c);
			check(p[4] == 0 && p[5] == 0 || !SHAPE.isPart(p[0] + p[4], p[1], p[2] + p[5]), "port face blocked: " + p[3]);
		}
		check(!SHAPE.isPart(0, 3, 1), "nothing over the socket");
	}

	static void blocks()
	{
		EnrichmentUnitTest.blocks();
		IAContent.blockEngineering[3] = new Block(Material.IRON) { }.setRegistryName("minecraft", "radioactive_engineering");
		ForgeRegistries.BLOCKS.register(IAContent.blockEngineering[3]);
		ForgeRegistries.ITEMS.register(new ItemBlock(IAContent.blockEngineering[3]).setRegistryName("minecraft", "radioactive_engineering"));
		IAContent.blockReductionUnit = new BlockReductionUnit();
		TileEntity.register("test_reduction", TileReductionUnit.class);
		TileEntity.register("test_conveyor", TileEntityConveyorBelt.class);
		TileEntity.register("test_heater", blusunrize.immersiveengineering.common.blocks.metal.TileEntityFurnaceHeater.class);
	}

	/** Built, spoilt by one block, formed and taken apart; `then` looks at the formed machine. Every block has to come back, the ladders' cells empty. */
	static void forms(MachineMultiblock m, EnumFacing facing, boolean mirror, java.util.function.Consumer<EnrichmentUnitTest.World> then)
	{
		String who = m.getUniqueName() + " " + facing + (mirror ? " mirrored" : "");
		MachineStructure shape = m.structure;
		EnrichmentUnitTest.World world = new EnrichmentUnitTest.World();
		BlockPos trigger = EnrichmentUnitTest.TRIGGER, ladder = null;
		build(m, world, trigger, facing, mirror);
		for(int dy = shape.minDy; dy <= shape.maxDy; dy++)
			for(int dz = shape.minDz; dz <= shape.maxDz; dz++)
				for(int dx = shape.minDx; dx <= shape.maxDx; dx++)
					if(shape.get(dx, dy, dz) == 'a')
					{
						ladder = m.toWorld(trigger, facing, mirror, dx, dy, dz);
						check(shape.isLadder(dx, dy, dz), who + ": an empty part that is no ladder");
					}
		Map<BlockPos, IBlockState> before = new HashMap<>(world.blocks);
		Map<BlockPos, Integer> halves = new HashMap<>();
		world.tiles.forEach((p, te) -> {
			if(te instanceof TileEntityIESlab)
				halves.put(p, ((TileEntityIESlab)te).slabType);
		});
		for(BlockPos p : halves.keySet())
		{
			TileEntityIESlab slab = (TileEntityIESlab)world.getTileEntity(p);
			slab.slabType = 1 - slab.slabType;
			check(!m.createStructure(world, trigger, EnumFacing.UP, new EnrichmentUnitTest.Player(world)), who + ": a slab in the other half at " + p);
			slab.slabType = halves.get(p);
		}
		BlockPos some = m.toWorld(trigger, facing, mirror, shape.masterDx, shape.masterDy, shape.masterDz);
		IBlockState kept = world.getBlockState(some);
		world.setBlockState(some, Blocks.AIR.getDefaultState());
		check(!m.createStructure(world, trigger, EnumFacing.UP, new EnrichmentUnitTest.Player(world)), who + ": unfinished");
		world.setBlockState(some, kept);
		if(ladder != null)
		{
			world.setBlockState(ladder, kept);
			check(!m.createStructure(world, trigger, EnumFacing.UP, new EnrichmentUnitTest.Player(world)), who + ": something in the ladder's way");
			world.setBlockState(ladder, Blocks.AIR.getDefaultState());
		}
		check(m.createStructure(world, trigger, EnumFacing.UP, new EnrichmentUnitTest.Player(world)), who + ": forms");
		int parts = 0, masters = 0;
		for(TileEntity te : world.tiles.values())
			if(te instanceof TileMachinePart)
			{
				TileMachinePart t = (TileMachinePart)te;
				parts++;
				masters += t.isMaster() ? 1 : 0;
				check(t.getFacing() == facing && t.isMirrored() == mirror && t.getTriggerPos().equals(trigger), who + ": part");
			}
		check(parts == shape.totalParts() && masters == 1, who + ": " + parts + " parts, " + masters + " masters");
		if(ladder != null)
		{
			IBlockState climbed = world.getBlockState(ladder);
			check(climbed.getBlock().isLadder(climbed, world, ladder, null) && !climbed.getBlock().isLadder(climbed, world, some, null), who + ": the ladder");
		}
		then.accept(world);
		world.setBlockState(some, Blocks.AIR.getDefaultState());
		before.remove(some);
		for(Map.Entry<BlockPos, IBlockState> e : before.entrySet())
			check(world.getBlockState(e.getKey()) == e.getValue(), who + ": not put back at " + e.getKey() + ": " + world.getBlockState(e.getKey()));
		check(ladder == null || world.isAirBlock(ladder), who + ": the ladder's cell is empty again");
		halves.forEach((p, half) -> check(((TileEntityIESlab)world.getTileEntity(p)).slabType == half, who + ": slab half at " + p));
		for(IngredientStack stack : m.getTotalMaterials())
			check(!stack.stack.isEmpty(), "an empty material");
	}

	static void build(MachineMultiblock m, EnrichmentUnitTest.World world, BlockPos trigger, EnumFacing facing, boolean mirror)
	{
		MachineStructure shape = m.structure;
		for(int dy = shape.minDy; dy <= shape.maxDy; dy++)
			for(int dz = shape.minDz; dz <= shape.maxDz; dz++)
				for(int dx = shape.minDx; dx <= shape.maxDx; dx++)
				{
					char c = shape.get(dx, dy, dz);
					if(!shape.isPart(dx, dy, dz) || m.stateFor(c) == null)
						continue;
					BlockPos p = m.toWorld(trigger, facing, mirror, dx, dy, dz);
					world.setBlockState(p, m.stateFor(c));
					if(m.slabTypeFor(c) >= 0)
						((TileEntityIESlab)world.getTileEntity(p)).slabType = m.slabTypeFor(c);
				}
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		structure();
		blocks();
		ReductionUnitProcess.content();
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				forms(MultiblockReductionUnit.instance, facing, mirror, world -> ReductionUnitProcess.ports(world, EnrichmentUnitTest.TRIGGER, facing, mirror));
		ReductionUnitProcess.run();
		System.out.println("ReductionUnitTest OK");
	}
}
