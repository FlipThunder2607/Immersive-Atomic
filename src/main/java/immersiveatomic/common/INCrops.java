package immersiveatomic.common;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.BlockCastorPlant;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import blusunrize.immersiveengineering.api.crafting.CrusherRecipe;
import blusunrize.immersiveengineering.api.crafting.SqueezerRecipe;
import net.minecraft.item.ItemDye;

/**
 * The plant oils' crop (27/11/2026): the castor plant (the green castor), its seeds and its pods. The seeds come from tall grass
 * at first (a rare drop), then from the plants themselves. Pods -> dried pods (a plain furnace, or later the sun drying floor;
 * the industrial Dryer is too much for this, the user 28/11)
 * -> IE's Crusher (hulling) -> seeds -> IE's Squeezer -> castor oil + castor cake (a fertiliser, like bone meal).
 */
public final class INCrops
{
	public static BlockCastorPlant blockCastor;
	public static Item itemSeeds, itemPods, itemPodsDried, itemCake;
	// provisional amounts (balancing later)
	public static final int OIL_PER_SEED = 100, CRUSH_ENERGY = 2000, SQUEEZE_ENERGY = 6400, SEEDS_PER_POD = 2;

	private INCrops()
	{
	}

	static void blocks(RegistryEvent.Register<Block> event)
	{
		blockCastor = new BlockCastorPlant();
		event.getRegistry().register(blockCastor);
	}

	static void items(RegistryEvent.Register<Item> event)
	{
		itemSeeds = new Seeds("castor_seeds");
		itemPods = new Item().setRegistryName(ImmersiveAtomic.MODID, "castor_pods").setTranslationKey(ImmersiveAtomic.MODID + ".castor_pods").setCreativeTab(INContent.TAB);
		itemPodsDried = plain("castor_pods_dried");
		itemCake = new Cake();
		event.getRegistry().registerAll(itemSeeds, itemPods, itemPodsDried, itemCake);
	}

	/** A rare drop of tall grass, like wheat seeds (wheat weighs 10). */
	static void grassSeeds()
	{
		if(INConfig.crops.castor.grassSeedWeight > 0)
			MinecraftForge.addGrassSeed(new ItemStack(itemSeeds), INConfig.crops.castor.grassSeedWeight);
	}

	static Item plain(String name)
	{
		return new Item().setRegistryName(ImmersiveAtomic.MODID, name).setTranslationKey(ImmersiveAtomic.MODID + "." + name).setCreativeTab(INContent.TAB);
	}

	/** Dried pods (a furnace), hulled in IE's Crusher, the seeds pressed in IE's Squeezer: castor oil + castor cake. */
	static void recipes()
	{
		OreDictionary.registerOre("seedCastor", itemSeeds);
		GameRegistry.addSmelting(itemPods, new ItemStack(itemPodsDried), 0.1f);
		CrusherRecipe.addRecipe(new ItemStack(itemSeeds, SEEDS_PER_POD), new ItemStack(itemPodsDried), CRUSH_ENERGY);
		SqueezerRecipe.addRecipe(new FluidStack(INPlantFluids.castorOil, OIL_PER_SEED), new ItemStack(itemCake), "seedCastor", SQUEEZE_ENERGY);
	}

	public static Item[] items()
	{
		return new Item[]{itemSeeds, itemPods, itemPodsDried, itemCake};
	}

	/** Seeds that plant a castor seedling on grass, dirt or farmland. */
	static class Seeds extends Item
	{
		Seeds(String name)
		{
			setRegistryName(ImmersiveAtomic.MODID, name);
			setTranslationKey(ImmersiveAtomic.MODID + "." + name);
			setCreativeTab(INContent.TAB);
		}

		@Override
		public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hx, float hy, float hz)
		{
			if(facing != EnumFacing.UP)
				return EnumActionResult.FAIL;
			BlockPos up = pos.up();
			Block soil = world.getBlockState(pos).getBlock();
			boolean ground = soil == Blocks.GRASS || soil == Blocks.DIRT || soil == Blocks.FARMLAND;
			if(!ground || !world.isAirBlock(up) || !player.canPlayerEdit(up, facing, player.getHeldItem(hand)))
				return EnumActionResult.FAIL;
			if(!world.isRemote)
			{
				IBlockState s = blockCastor.getDefaultState();
				world.setBlockState(up, s, 3);
				if(!player.capabilities.isCreativeMode)
					player.getHeldItem(hand).shrink(1);
			}
			return EnumActionResult.SUCCESS;
		}
	}

	/** Castor cake: the pressed seed meal, a fertiliser used like bone meal. */
	static class Cake extends Item
	{
		Cake()
		{
			setRegistryName(ImmersiveAtomic.MODID, "castor_cake");
			setTranslationKey(ImmersiveAtomic.MODID + ".castor_cake");
			setCreativeTab(INContent.TAB);
		}

		@Override
		public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hx, float hy, float hz)
		{
			ItemStack stack = player.getHeldItem(hand);
			if(!player.canPlayerEdit(pos.offset(facing), facing, stack))
				return EnumActionResult.FAIL;
			if(ItemDye.applyBonemeal(stack, world, pos, player, hand))
			{
				if(!world.isRemote)
					world.playEvent(2005, pos, 0);
				return EnumActionResult.SUCCESS;
			}
			return EnumActionResult.PASS;
		}
	}
}
