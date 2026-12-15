package immersiveatomic.common.block;

import net.minecraft.util.EnumFacing;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.property.IUnlistedProperty;

/**
 * A formed machine's block whose model is cut into one slice per block: every part draws, with the chunk it stands in,
 * the piece of the machine's model inside its own block (see client/SlicedMachineModel). So the machine does not vanish
 * with the master's chunk section, each piece takes the light where it stands, and nothing is drawn every frame.
 */
public interface MachinePartBlock
{
	/**
	 * The part's tile for the render state, never made on the spot. The chunk builders read the world from their own threads
	 * through a ChunkCache, whose plain getTileEntity makes a missing tile right away: made while the client was still reading
	 * the chunk from the server, it broke that read (ConcurrentModificationException) and the machine's parts there stayed
	 * blank (09/12/2026, the Pellet Press across four chunks: repeated slices, no interface).
	 */
	static TileEntity existingTile(IBlockAccess world, BlockPos pos)
	{
		return world instanceof ChunkCache ? ((ChunkCache)world).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK) : world.getTileEntity(pos);
	}

	/** The part's offset from the master, in world blocks (extended state, set from the tile entity). */
	IUnlistedProperty<BlockPos> OFFSET = new IUnlistedProperty<BlockPos>()
	{
		@Override
		public String getName()
		{
			return "offset";
		}

		@Override
		public boolean isValid(BlockPos value)
		{
			return true;
		}

		@Override
		public Class<BlockPos> getType()
		{
			return BlockPos.class;
		}

		@Override
		public String valueToString(BlockPos value)
		{
			return value.toString();
		}
	};

	/** Whether a world offset from the master is one of the structure's blocks, for a structure turned and mirrored so. */
	boolean isPartAt(EnumFacing facing, boolean mirrored, BlockPos offset);
}
