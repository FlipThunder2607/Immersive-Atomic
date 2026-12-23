package immersiveatomic.common.multiblock;

import java.util.HashMap;
import java.util.Map;

import blusunrize.immersiveengineering.common.blocks.metal.TileEntityConveyorBelt;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockReductionUnit;
import immersiveatomic.common.block.ReductionUnitProcess;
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
		String codes = "sSNATfpHQCXGchlLR";
		int[] counts = {123, 105, 75, 56, 30, 32, 25, 21, 19, 16, 5, 5, 4, 4, 4, 6, 1};
		for(int i = 0; i < counts.length; i++)
			check(SHAPE.count(codes.charAt(i)) == counts[i], codes.charAt(i) + ": " + SHAPE.count(codes.charAt(i)));
		check(SHAPE.totalParts() == 531, "parts: " + SHAPE.totalParts());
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
		TileEntity.register("test_ladder", blusunrize.immersiveengineering.common.blocks.metal.TileEntityLadder.class);
		TileEntity.register("test_heater", blusunrize.immersiveengineering.common.blocks.metal.TileEntityFurnaceHeater.class);
	}

	static void forms(EnumFacing facing, boolean mirror)
	{
		String who = facing + (mirror ? " mirrored" : "");
		EnrichmentUnitTest.World world = new EnrichmentUnitTest.World();
		MultiblockReductionUnit m = MultiblockReductionUnit.instance;
		BlockPos trigger = EnrichmentUnitTest.TRIGGER;
		for(int dy = SHAPE.minDy; dy <= SHAPE.maxDy; dy++)
			for(int dz = SHAPE.minDz; dz <= SHAPE.maxDz; dz++)
				for(int dx = SHAPE.minDx; dx <= SHAPE.maxDx; dx++)
					if(SHAPE.isPart(dx, dy, dz))
						world.setBlockState(m.toWorld(trigger, facing, mirror, dx, dy, dz), m.stateFor(SHAPE.get(dx, dy, dz)));
		Map<BlockPos, IBlockState> before = new HashMap<>(world.blocks);
		BlockPos some = m.toWorld(trigger, facing, mirror, -5, 7, 1);
		IBlockState kept = world.getBlockState(some);
		check(kept.getBlock() != Blocks.AIR, "the reactor's top");
		world.setBlockState(some, Blocks.AIR.getDefaultState());
		check(!m.createStructure(world, trigger, EnumFacing.UP, new EnrichmentUnitTest.Player(world)), who + ": unfinished");
		world.setBlockState(some, kept);
		check(m.createStructure(world, trigger, EnumFacing.UP, new EnrichmentUnitTest.Player(world)), who + ": forms");
		int parts = 0, masters = 0;
		for(TileEntity te : world.tiles.values())
			if(te instanceof TileReductionUnit)
			{
				TileReductionUnit t = (TileReductionUnit)te;
				parts++;
				masters += t.isMaster() ? 1 : 0;
				check(t.getFacing() == facing && t.isMirrored() == mirror && t.getMaster() != null, who + ": part");
			}
		check(parts == 531 && masters == 1, who + ": " + parts + " parts, " + masters + " masters");
		ReductionUnitProcess.ports(world, trigger, facing, mirror);
		world.setBlockState(some, Blocks.AIR.getDefaultState());
		before.remove(some);
		for(Map.Entry<BlockPos, IBlockState> e : before.entrySet())
			check(world.getBlockState(e.getKey()) == e.getValue(), who + ": not put back at " + e.getKey() + ": " + world.getBlockState(e.getKey()));
	}

	public static void main(String[] args)
	{
		Bootstrap.register();
		structure();
		blocks();
		ReductionUnitProcess.content();
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				forms(facing, mirror);
		ReductionUnitProcess.run();
		System.out.println("ReductionUnitTest OK");
	}
}
