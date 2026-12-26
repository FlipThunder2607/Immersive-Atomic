package immersiveatomic.common.radiation;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.stone.BlockTypes_StoneDecoration;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.OreDictionary;

/**
 * How much radiation there is at a place: the blocks that radiate, by distance and by what stands between. Only the test
 * source does so far; items, fluids and machines do not yet. Both sides work it out for themselves: the client for its detectors' clicks and
 * needles, the server for the dose and the detectors' redstone.
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public final class Radiation
{
	/** The radiating tiles of each world; a world's own thread is the only one to touch its set. */
	private static final Map<World, Set<BlockPos>> SOURCES = Collections.synchronizedMap(new WeakHashMap<>());

	private Radiation()
	{
	}

	public static void add(TileEntity source)
	{
		SOURCES.computeIfAbsent(source.getWorld(), w -> new HashSet<>()).add(source.getPos());
	}

	public static void remove(TileEntity source)
	{
		Set<BlockPos> set = SOURCES.get(source.getWorld());
		if(set != null)
			set.remove(source.getPos());
	}

	@SubscribeEvent
	public static void onWorldUnload(WorldEvent.Unload event)
	{
		SOURCES.remove(event.getWorld());
	}

	/** R per minute round a player. */
	public static double around(EntityPlayer player)
	{
		return at(player.world, player.posX, player.posY + player.height / 2, player.posZ);
	}

	/** R per minute at a place. */
	public static double at(World world, double x, double y, double z)
	{
		if(!IAConfig.radiation.enabled)
			return 0;
		double sum = 0;
		Set<BlockPos> set = SOURCES.get(world);
		if(set != null)
			for(BlockPos p : set)
			{
				double sx = p.getX() + .5, sy = p.getY() + .5, sz = p.getZ() + .5, d = distance(sx - x, sy - y, sz - z);
				if(d > IAConfig.Radiation.MAX_RANGE || !world.isBlockLoaded(p))
					continue;
				TileEntity te = world.getTileEntity(p);
				if(te instanceof IRadiationSource)
					sum += reaching(world, ((IRadiationSource)te).radiation(), ((IRadiationSource)te).radiationRange(), d, sx, sy, sz, x, y, z);
			}
		return sum * IAConfig.radiation.strength;
	}

	private static double distance(double x, double y, double z)
	{
		return Math.sqrt(x * x + y * y + z * z);
	}

	private static double reaching(World world, double atOneBlock, double range, double d, double sx, double sy, double sz, double x, double y, double z)
	{
		double rate = Dose.rate(atOneBlock, range, d);
		if(rate <= 0)
			return 0;
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		return rate * Dose.through(sx, sy, sz, x, y, z, (bx, by, bz) -> shielding(world, p.setPos(bx, by, bz)));
	}

	/** What a block lets through: a whole machine as much as a block of lead. */
	static double shielding(World world, BlockPos pos)
	{
		if(!world.isBlockLoaded(pos))
			return 1;
		IBlockState state = world.getBlockState(pos);
		Block block = state.getBlock();
		if(block == Blocks.AIR)
			return 1;
		if(block == Blocks.CONCRETE)
			return .6;
		if(block == IAContent.blockLeadedGlass)
			return .5;
		if(block == IEContent.blockStoneDecoration)
		{
			int meta = block.getMetaFromState(state);
			return meta == BlockTypes_StoneDecoration.CONCRETE_LEADED.getMeta() ? .4
					: meta == BlockTypes_StoneDecoration.CONCRETE.getMeta() || meta == BlockTypes_StoneDecoration.CONCRETE_TILE.getMeta() ? .6 : 1;
		}
		if(block.hasTileEntity(state))
			return world.getTileEntity(pos) instanceof TileMachinePart ? .25 : 1;
		return lead(state) ? .25 : 1;
	}

	private static Map<IBlockState, Boolean> lead;

	/** A lead block of any mod (blockLead in the ore dictionary). */
	private static synchronized boolean lead(IBlockState state)
	{
		if(lead == null)
		{
			lead = new HashMap<>();
			for(ItemStack ore : OreDictionary.getOres("blockLead", false))
			{
				Block b = Block.getBlockFromItem(ore.getItem());
				if(b != Blocks.AIR)
					for(IBlockState s : b.getBlockState().getValidStates())
						if(ore.getMetadata() == OreDictionary.WILDCARD_VALUE || b.damageDropped(s) == ore.getMetadata())
							lead.put(s, true);
			}
		}
		return lead.containsKey(state);
	}
}
