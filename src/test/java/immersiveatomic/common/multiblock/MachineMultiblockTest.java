package immersiveatomic.common.multiblock;

import java.util.HashMap;
import java.util.Map;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import immersiveatomic.common.block.BlockMachine;
import immersiveatomic.common.block.TileMachinePart;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.WorldInfo;

/** Forming and taking apart a small machine of vanilla blocks in all 8 orientations: every block comes back, with its data. */
public class MachineMultiblockTest
{
	static
	{
		Bootstrap.register();   // before the blocks below
	}

	/** Only blocks and tiles, in maps. */
	static class FakeWorld extends World
	{
		final Map<BlockPos, IBlockState> blocks = new HashMap<>();
		final Map<BlockPos, TileEntity> tiles = new HashMap<>();

		FakeWorld()
		{
			super(null, new WorldInfo(new NBTTagCompound()), new WorldProviderSurface(), new Profiler(), false);
		}

		@Override protected IChunkProvider createChunkProvider() { return null; }

		@Override protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) { return true; }

		@Override public boolean isBlockLoaded(BlockPos pos) { return true; }

		@Override public IBlockState getBlockState(BlockPos pos) { return blocks.getOrDefault(pos, Blocks.AIR.getDefaultState()); }

		@Override public TileEntity getTileEntity(BlockPos pos) { return tiles.get(pos); }

		@Override public void removeTileEntity(BlockPos pos) { tiles.remove(pos); }

		@Override public void markChunkDirty(BlockPos pos, TileEntity te) { }

		@Override public void updateComparatorOutputLevel(BlockPos pos, Block block) { }

		@Override public void notifyBlockUpdate(BlockPos pos, IBlockState a, IBlockState b, int flags) { }

		@Override
		public boolean setBlockState(BlockPos pos, IBlockState state)
		{
			pos = pos.toImmutable();
			IBlockState old = getBlockState(pos);
			blocks.put(pos, state);
			if(old.getBlock() != state.getBlock())
				old.getBlock().breakBlock(this, pos, old);   // as Chunk does
			tiles.remove(pos);
			if(state.getBlock().hasTileEntity(state))
			{
				TileEntity te = state.getBlock().createTileEntity(this, state);
				te.setWorld(this);
				te.setPos(pos);
				tiles.put(pos, te);
			}
			return true;
		}
	}

	static class Part extends TileMachinePart
	{
		@Override protected Layout layout() { return MACHINE; }

		@Override public String boundsName() { return "test"; }

		@Override public void dropContents() { drops++; }
	}

	/** No symmetry, so one orientation only fits its own build: planks with a meta, a chest with items, a two-block pump. */
	static final MachineStructure SHAPE = new MachineStructure(new int[]{-2, -1, -1}, new int[]{-1, 0, 0}, new String[][]{
			{"wws", "wPw", "s.w", "cww"},
			{".w.", "sPR", "w..", "ss."},
	}, new int[][]{{0, 0, 0, 1, 1, 0}});

	static final MachineMultiblock MACHINE = new MachineMultiblock("test", SHAPE)
	{
		@Override protected Block block() { return FORMED; }

		@Override protected Item item() { return null; }

		@Override public float getManualScale() { return 1; }

		@Override protected boolean isPump(char c) { return c == 'P'; }

		@Override
		public ItemStack stackFor(char c)
		{
			switch(c)
			{
				case 'w': return new ItemStack(Blocks.PLANKS, 1, 2);
				case 's': return new ItemStack(Blocks.STONE);
				case 'c': return new ItemStack(Blocks.CHEST);
				case 'P': return new ItemStack(Blocks.IRON_BLOCK);
				case 'R': return new ItemStack(Blocks.REDSTONE_BLOCK);
				default: return ItemStack.EMPTY;
			}
		}
	};

	/** After MACHINE, which it is given. */
	static final Block FORMED = new BlockMachine("test_machine", MACHINE, 0, Part::new) { };
	static int drops;

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	static BlockPos at(EnumFacing facing, boolean mirror, int[] o)
	{
		return MACHINE.toWorld(TRIGGER, facing, mirror, o[0], o[1], o[2]);
	}

	static final BlockPos TRIGGER = new BlockPos(100, 64, -30);
	static final int[] CHEST = {-2, -1, 2}, PUMP = {-1, -1, 0}, PUMP_TOP = {-1, 0, 0}, STONE = {-2, 0, 0}, PLANKS = {-1, -1, -1};

	static FakeWorld build(EnumFacing facing, boolean mirror)
	{
		FakeWorld world = new FakeWorld();
		for(int dy = SHAPE.minDy; dy <= SHAPE.maxDy; dy++)
			for(int dz = SHAPE.minDz; dz <= SHAPE.maxDz; dz++)
				for(int dx = SHAPE.minDx; dx <= SHAPE.maxDx; dx++)
					if(SHAPE.isPart(dx, dy, dz))
						world.setBlockState(MACHINE.toWorld(TRIGGER, facing, mirror, dx, dy, dz), MACHINE.stateFor(SHAPE.get(dx, dy, dz)));
		((TileEntityChest)world.getTileEntity(at(facing, mirror, CHEST))).setInventorySlotContents(5, new ItemStack(Blocks.TNT, 7));
		return world;
	}

	/** Takes the formed machine apart by breaking one part; every other block must be as before, except those in gone. */
	static void breakAt(EnumFacing facing, boolean mirror, int[] broken, int[]... gone)
	{
		String who = facing + (mirror ? " mirrored: " : ": ");
		FakeWorld world = build(facing, mirror);
		Map<BlockPos, IBlockState> before = new HashMap<>(world.blocks);
		int fits = 0;
		for(EnumFacing f : EnumFacing.HORIZONTALS)
			for(boolean m : new boolean[]{false, true})
				if(MACHINE.structureCheck(world, TRIGGER, f, m))
				{
					fits++;
					check(f == facing && m == mirror, who + "found as " + f + m);
				}
		check(fits == 1, who + "found " + fits + " times");

		MACHINE.form(world, TRIGGER, facing, mirror);
		for(BlockPos p : before.keySet())
		{
			check(world.getBlockState(p).getBlock() == FORMED, who + "not formed at " + p);
			Part part = (Part)world.getTileEntity(p);
			check(part.getTriggerPos().equals(TRIGGER) && part.getMasterPos().equals(at(facing, mirror, MACHINE.master())), who + "part lost at " + p);
			BlockPos o = p.subtract(part.getMasterPos());
			check(SHAPE.isPartFromMaster(o.getX(), o.getY(), o.getZ(), MACHINE.turns(facing), mirror), who + "not a part from the master " + o);
		}

		BlockPos b = at(facing, mirror, broken);
		check(((Part)world.getTileEntity(b)).getOriginalStack().isItemEqual(MACHINE.stackFor(SHAPE.get(broken[0], broken[1], broken[2]))), who + "drop of the broken part");
		check(world.tiles.values().stream().filter(t -> t.shouldRenderInPass(0)).count() == 1, who + "only the master is asked to draw");
		drops = 0;
		world.setBlockState(b, Blocks.AIR.getDefaultState());   // the block takes the rest apart
		check(drops == 1, who + "contents dropped " + drops + " times");
		check(world.getBlockState(b).getBlock() == Blocks.AIR && world.getTileEntity(b) == null, who + "the broken part is gone");
		before.remove(b);
		for(int[] g : gone)
			before.put(at(facing, mirror, g), Blocks.AIR.getDefaultState());
		for(Map.Entry<BlockPos, IBlockState> e : before.entrySet())
			check(world.getBlockState(e.getKey()) == e.getValue(), who + "not put back at " + e.getKey() + ": " + world.getBlockState(e.getKey()));
		TileEntityChest chest = (TileEntityChest)world.getTileEntity(at(facing, mirror, CHEST));
		check(chest.getStackInSlot(5).getCount() == 7 && chest.getPos().equals(at(facing, mirror, CHEST)), who + "the chest's items");
	}

	public static void main(String[] args)
	{
		TileEntity.register("test_part", Part.class);
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
			{
				breakAt(facing, mirror, STONE);
				breakAt(facing, mirror, PLANKS);   // planks over planks: not a pump, the other one stays
				breakAt(facing, mirror, PUMP, PUMP_TOP);
				breakAt(facing, mirror, PUMP_TOP, PUMP);
			}
		check(MACHINE.isBlockTrigger(Blocks.REDSTONE_BLOCK.getDefaultState()) && !MACHINE.isBlockTrigger(Blocks.STONE.getDefaultState()), "trigger");

		int total = 0;
		for(IngredientStack m : MACHINE.getTotalMaterials())
		{
			total += m.inputSize;
			if(m.stack.getItem() == Item.getItemFromBlock(Blocks.IRON_BLOCK))
				check(m.inputSize == 1, "a pump is one item");
		}
		check(total == SHAPE.totalParts() - 1, "materials: " + total);
		System.out.println("MachineMultiblockTest OK");
	}
}
