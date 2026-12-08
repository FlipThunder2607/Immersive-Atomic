package immersiveatomic.common.item;

import immersiveatomic.common.INFuel;
import immersiveatomic.common.block.BlockPowderDrum;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The closed drum of enriched powder. A full one (16 powder) only carries its grade; one the Reconversion Unit let go early also
 * carries how much it holds (4, 8 or 12), shows it in the name and with a bar in the grade's colour, and can go back in to be topped up.
 */
public class ItemPowderDrum extends ItemGraded
{
	public static final String TAG_POWDER = "powder";
	public static final int FULL = 16;
	/** The grades' label colours (3, 5, 20, 90 %), as on the icons. */
	public static final int[] LABELS = {0x70be54, 0xe2ce3c, 0xe88c30, 0xd44234};

	public ItemPowderDrum(String name)
	{
		super(name, false);
	}

	public static int powder(ItemStack stack)
	{
		NBTTagCompound t = stack.getTagCompound();
		return t == null || !t.hasKey(TAG_POWDER) ? FULL : Math.max(0, Math.min(FULL, t.getInteger(TAG_POWDER)));
	}

	public static ItemStack of(int grade, int powder)
	{
		ItemStack s = withGrade(INFuel.itemEnrichedPowderDrum, grade, 1);
		if(powder < FULL)
			s.getTagCompound().setInteger(TAG_POWDER, powder);
		return s;
	}

	@Override
	public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		ItemStack stack = player.getHeldItem(hand);
		return BlockPowderDrum.place(INFuel.blockEnrichedPowderDrum.state(grade(stack), powder(stack)), player, world, pos, hand, side);
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack)
	{
		int p = powder(stack);
		return super.getItemStackDisplayName(stack) + (p < FULL ? " " + p + "/" + FULL : "");
	}

	@Override
	public boolean showDurabilityBar(ItemStack stack)
	{
		return powder(stack) < FULL;
	}

	@Override
	public double getDurabilityForDisplay(ItemStack stack)
	{
		return 1 - powder(stack) / (double)FULL;
	}

	@Override
	public int getRGBDurabilityForDisplay(ItemStack stack)
	{
		return LABELS[grade(stack)];
	}
}
