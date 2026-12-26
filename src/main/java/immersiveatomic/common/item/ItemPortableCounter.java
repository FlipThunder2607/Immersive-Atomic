package immersiveatomic.common.item;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

import javax.annotation.Nullable;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAContent;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The small counter that only clicks: anywhere in the inventory, or in Baubles' belt slot when that mod is there. Baubles is
 * reached by name, so the mod neither needs nor ships it.
 */
public class ItemPortableCounter extends Item
{
	private static final String BAUBLES = "baubles";

	public ItemPortableCounter()
	{
		setRegistryName(ImmersiveAtomic.MODID, "portable_counter");
		setTranslationKey(ImmersiveAtomic.MODID + ".portable_counter");
		setCreativeTab(IAContent.TAB);
		setMaxStackSize(1);
	}

	public static boolean carried(EntityPlayer player)
	{
		for(ItemStack stack : player.inventory.mainInventory)
			if(stack.getItem() == IAContent.itemPortableCounter)
				return true;
		return player.getHeldItemOffhand().getItem() == IAContent.itemPortableCounter || Baubles.worn(player);
	}

	/** Whether one hangs from the belt: one taken in the hand no longer does. */
	public static boolean onBelt(EntityPlayer player)
	{
		for(int i = 0; i < player.inventory.mainInventory.size(); i++)
			if(i != player.inventory.currentItem && player.inventory.mainInventory.get(i).getItem() == IAContent.itemPortableCounter)
				return true;
		return Baubles.worn(player);
	}

	@Override
	@Nullable
	public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt)
	{
		return Baubles.BELT;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag)
	{
		tooltip.add("§7" + I18n.format("desc.immersiveatomic.portable_counter.info"));
	}

	private static final class Baubles
	{
		/** Null without Baubles. */
		static final ICapabilityProvider BELT;
		private static final Method EQUIPPED;

		static
		{
			ICapabilityProvider belt = null;
			Method equipped = null;
			if(Loader.isModLoaded(BAUBLES))
				try
				{
					Object type = Class.forName("baubles.api.BaubleType").getField("BELT").get(null);
					Class<?> bauble = Class.forName("baubles.api.IBauble");
					Object worn = Proxy.newProxyInstance(bauble.getClassLoader(), new Class<?>[]{bauble}, (proxy, method, args) -> {
						switch(method.getName())
						{
							case "getBaubleType": return type;
							case "canEquip": case "canUnequip": return true;
							case "willAutoSync": return false;
							case "equals": return proxy == args[0];
							case "hashCode": return System.identityHashCode(proxy);
							case "toString": return "Portable counter";
							default: return null;                  // worn, equipped, unequipped: nothing to do
						}
					});
					Capability<?> capability = (Capability<?>)Class.forName("baubles.api.cap.BaublesCapabilities").getField("CAPABILITY_ITEM_BAUBLE").get(null);
					if(capability == null)
						throw new IllegalStateException("no bauble capability");
					equipped = Class.forName("baubles.api.BaublesApi").getMethod("isBaubleEquipped", EntityPlayer.class, Item.class);
					belt = new ICapabilityProvider()
					{
						@Override
						public boolean hasCapability(Capability<?> c, @Nullable EnumFacing side)
						{
							return c == capability;
						}

						@Override
						@SuppressWarnings("unchecked")
						public <T> T getCapability(Capability<T> c, @Nullable EnumFacing side)
						{
							return c == capability ? (T)worn : null;
						}
					};
				}
				catch(ReflectiveOperationException | RuntimeException | LinkageError e)
				{
					ImmersiveAtomic.logger.warn("Baubles is not as expected: the portable counter works only in the inventory", e);
					belt = null;
					equipped = null;
				}
			BELT = belt;
			EQUIPPED = equipped;
		}

		static boolean worn(EntityPlayer player)
		{
			if(EQUIPPED == null)
				return false;
			try
			{
				return (int)EQUIPPED.invoke(null, player, IAContent.itemPortableCounter) >= 0;
			}
			catch(ReflectiveOperationException e)
			{
				return false;
			}
		}
	}
}
