package immersiveatomic.common.item;

import java.util.List;

import javax.annotation.Nullable;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.BlockRadiationDetector;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The field detector. It works only in the hand: the case hangs on the chest by its strap, the probe in the hand (client,
 * WornDetector), and it clicks. A click changes the scale; sneaking, a click on a floor or a wall puts it there
 * (BlockRadiationDetector), where it goes on measuring.
 */
public class ItemRadiationDetector extends Item
{
	/** The three scales' ends, R per minute. */
	public static final int[] SCALES = {1, 10, 100};
	private static final String TAG = "scale";

	public ItemRadiationDetector()
	{
		setRegistryName(ImmersiveAtomic.MODID, "radiation_detector");
		setTranslationKey(ImmersiveAtomic.MODID + ".radiation_detector");
		setCreativeTab(IAContent.TAB);
		setMaxStackSize(1);
	}

	/** Which of the scales is chosen. */
	public static int scale(ItemStack stack)
	{
		NBTTagCompound tag = stack.getTagCompound();
		return tag == null ? 0 : Math.floorMod(tag.getInteger(TAG), SCALES.length);
	}

	public static ItemStack withScale(int scale)
	{
		ItemStack stack = new ItemStack(IAContent.itemRadiationDetector);
		if(scale != 0)
		{
			stack.setTagCompound(new NBTTagCompound());
			stack.getTagCompound().setInteger(TAG, scale);
		}
		return stack;
	}

	/** The hand holding a detector, the main one first; null for none. */
	@Nullable
	public static EnumHand hand(EntityPlayer player)
	{
		for(EnumHand hand : EnumHand.values())
			if(player.getHeldItem(hand).getItem() == IAContent.itemRadiationDetector)
				return hand;
		return null;
	}

	/** The first detector in the hotbar; empty for none. */
	public static ItemStack inHotbar(EntityPlayer player)
	{
		for(int i = 0; i < InventoryPlayer.getHotbarSize(); i++)
			if(player.inventory.mainInventory.get(i).getItem() == IAContent.itemRadiationDetector)
				return player.inventory.mainInventory.get(i);
		return ItemStack.EMPTY;
	}

	public static void tellScale(EntityPlayer player, int scale)
	{
		player.sendStatusMessage(new TextComponentTranslation("desc.immersiveatomic.radiation_detector.scale", SCALES[scale]), true);
	}

	@Override
	public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand)
	{
		ItemStack stack = player.getHeldItem(hand);
		if(player.isSneaking())
			return new ActionResult<>(EnumActionResult.PASS, stack);
		if(!world.isRemote)
		{
			int next = (scale(stack) + 1) % SCALES.length;
			if(!stack.hasTagCompound())
				stack.setTagCompound(new NBTTagCompound());
			stack.getTagCompound().setInteger(TAG, next);
			tellScale(player, next);
		}
		return new ActionResult<>(EnumActionResult.SUCCESS, stack);
	}

	@Override
	public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		return player.isSneaking() ? BlockRadiationDetector.place(player, world, pos, hand, side) : EnumActionResult.PASS;
	}

	/** Changing the scale is no new item in the hand. */
	@Override
	public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged)
	{
		return slotChanged || from.getItem() != to.getItem();
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag)
	{
		tooltip.add("§7" + I18n.format("desc.immersiveatomic.radiation_detector.scale", SCALES[scale(stack)]));
		tooltip.add("§7" + I18n.format("desc.immersiveatomic.radiation_detector.info"));
		tooltip.add("§7" + I18n.format("desc.immersiveatomic.radiation_detector.place"));
	}
}
