package immersiveatomic.common;

import net.minecraft.nbt.NBTTagCompound;

/** Old names reach the current ones, in the registries and in saved machines. */
public class IARemapTest
{
	static void check(String saved, String expected)
	{
		NBTTagCompound tag = new NBTTagCompound();
		tag.setString("id", saved);
		String got = IARemap.TILE_IDS.fixTagCompound(tag).getString("id");
		if(!got.equals(expected))
			throw new AssertionError(saved + " became " + got);
	}

	public static void main(String[] args)
	{
		check("immersiveatomic:in_workbench", "immersiveatomic:instrumentation_workbench");
		check("immersivenuclear:in_workbench", "immersiveatomic:instrumentation_workbench");
		check("immersivenuclear:filter_press", "immersiveatomic:filter_press");
		check("immersiveatomic:filter_press", "immersiveatomic:filter_press");
		check("minecraft:chest", "minecraft:chest");
		System.out.println("IARemapTest OK");
	}
}
