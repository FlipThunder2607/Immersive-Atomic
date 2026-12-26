package immersiveatomic.common.item;

import java.util.List;

import javax.annotation.Nullable;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAGuiHandler;
import immersiveatomic.common.radiation.BodyDose;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The pocket dosimeter: one reading of the dose in the body, through its lens, and it is used up. */
public class ItemDosimeterPen extends Item
{
	public ItemDosimeterPen()
	{
		setRegistryName(ImmersiveAtomic.MODID, "dosimeter_pen");
		setTranslationKey(ImmersiveAtomic.MODID + ".dosimeter_pen");
		setCreativeTab(IAContent.TAB);
		setMaxStackSize(16);
	}

	@Override
	public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand)
	{
		ItemStack stack = player.getHeldItem(hand);
		if(!world.isRemote)
		{
			// the dose, in tenths of R, goes to the lens in place of a position
			player.openGui(ImmersiveAtomic.instance, IAGuiHandler.DOSIMETER_PEN, world, (int)Math.min(1e8, Math.round(BodyDose.of(player) * 10)), 0, 0);
			if(!player.isCreative())
				stack.shrink(1);
		}
		return new ActionResult<>(EnumActionResult.SUCCESS, stack);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag)
	{
		tooltip.add("§7" + I18n.format("desc.immersiveatomic.dosimeter_pen.info"));
	}
}
