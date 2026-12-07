package immersiveatomic.common.item;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INContent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * One of the Modular Assembly Station's nine machine modules (22/11/2026). Each assembly wears the five modules in use by one;
 * the wear is kept in the stack's NBT and shown with the durability bar tools have (the user: "os modulos ficam com a barra de uso
 * igual ferramentas"). A fresh module has no NBT, so fresh ones still stack. The life is provisional.
 */
public class ItemStationModule extends Item
{
	/** Assemblies a module lasts (provisional). */
	/** Assemblies a module lasts (config machines.modular_assembly_station.moduleLife). */
	public static final int LIFE = immersiveatomic.common.INConfig.machines.assemblyStation.moduleLife;
	static final String TAG_WEAR = "wear";

	public ItemStationModule(String name)
	{
		setRegistryName(ImmersiveAtomic.MODID, name);
		setTranslationKey(ImmersiveAtomic.MODID + "." + name);
		setCreativeTab(INContent.TAB);
		setMaxStackSize(16);
	}

	public static int wear(ItemStack stack)
	{
		NBTTagCompound t = stack.getTagCompound();
		return t == null ? 0 : Math.max(0, Math.min(LIFE, t.getInteger(TAG_WEAR)));
	}

	/** What is left of its life, 0..1. */
	public static float left(ItemStack stack)
	{
		return 1F - wear(stack) / (float)LIFE;
	}

	public static boolean worn(ItemStack stack)
	{
		return wear(stack) >= LIFE;
	}

	/** One assembly more on it (the stack holds one module). */
	public static void use(ItemStack stack)
	{
		if(!stack.hasTagCompound())
			stack.setTagCompound(new NBTTagCompound());
		stack.getTagCompound().setInteger(TAG_WEAR, Math.min(LIFE, wear(stack) + 1));
	}

	@Override
	public boolean showDurabilityBar(ItemStack stack)
	{
		return wear(stack) > 0;
	}

	@Override
	public double getDurabilityForDisplay(ItemStack stack)
	{
		return wear(stack) / (double)LIFE;
	}

	@Override
	public int getItemStackLimit(ItemStack stack)
	{
		return wear(stack) > 0 ? 1 : 16;
	}
}
