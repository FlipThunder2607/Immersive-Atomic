package immersiveatomic.common.item;

import java.util.List;

import javax.annotation.Nullable;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.gui.ContainerArcFurnace;
import blusunrize.immersiveengineering.common.gui.IESlot;
import blusunrize.immersiveengineering.common.items.ItemGraphiteElectrode;
import blusunrize.immersiveengineering.common.util.ItemNBTHelper;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The UHP (ultra high power) electrode: IE's graphite electrode made denser with nuclear graphite and a carbon binder in the Acheson
 * Furnace, which also renews a worn one. It goes wherever IE's does and lasts several times as long.
 */
public class ItemUHPElectrode extends Item
{
	/** How many times as long as IE's electrode it lasts (the config's; the user, 23/12/2026). */
	public static int LIFE = 8;
	/** As IE's: a stack saves its own damage as a short, too small for this. */
	private static final String WEAR = "wear";

	public ItemUHPElectrode()
	{
		setRegistryName(ImmersiveAtomic.MODID, "uhp_electrode");
		setTranslationKey(ImmersiveAtomic.MODID + ".uhp_electrode");
		setCreativeTab(IAContent.TAB);
		setMaxStackSize(1);
		setNoRepair();
	}

	/** Whether a stack is an electrode for a machine that works with graphite ones: IE's or this. */
	public static boolean isGraphite(ItemStack stack)
	{
		return !stack.isEmpty() && (stack.getItem() == IEContent.itemGraphiteElectrode || stack.getItem() instanceof ItemUHPElectrode);
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		return ItemGraphiteElectrode.electrodeMaxDamage * LIFE;
	}

	@Override
	public int getDamage(ItemStack stack)
	{
		return ItemNBTHelper.getInt(stack, WEAR);
	}

	@Override
	public boolean isDamaged(ItemStack stack)
	{
		return getDamage(stack) > 0;
	}

	@Override
	public void setDamage(ItemStack stack, int damage)
	{
		ItemNBTHelper.setInt(stack, WEAR, damage);
	}

	@Override
	public double getDurabilityForDisplay(ItemStack stack)
	{
		return getDamage(stack) / (double)getMaxDamage(stack);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag)
	{
		tooltip.add(String.format("%s %.2f %%", I18n.format("desc.immersiveengineering.info.electrodeIntegrity"), 100 - 100 * getDurabilityForDisplay(stack)));
		tooltip.add("§7" + I18n.format("item.immersiveatomic.uhp_electrode.life", LIFE));
	}

	/** IE's Arc Furnace works with any item in its electrode slots, but the slots of its interface only take IE's own: they take this one too. */
	public static void openTo(Container container)
	{
		if(!(container instanceof ContainerArcFurnace))
			return;
		for(int i = 0; i < container.inventorySlots.size(); i++)
		{
			Slot ie = container.inventorySlots.get(i);
			if(ie.getClass() != IESlot.ArcElectrode.class)
				continue;
			Slot slot = new IESlot.ArcElectrode(container, ie.inventory, ie.getSlotIndex(), ie.xPos, ie.yPos)
			{
				@Override
				public boolean isItemValid(ItemStack stack)
				{
					return isGraphite(stack);
				}
			};
			slot.slotNumber = ie.slotNumber;
			container.inventorySlots.set(i, slot);
		}
	}
}
