package immersiveatomic;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.IAGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = ImmersiveAtomic.MODID, name = "Immersive Atomic", version = ImmersiveAtomic.VERSION, dependencies = "required-after:immersiveengineering@[0.12-98,);")
public class ImmersiveAtomic
{
	public static final String MODID = "immersiveatomic";
	public static final String VERSION = "@VERSION@";
	public static final Logger logger = LogManager.getLogger(MODID);

	@Mod.Instance(MODID)
	public static ImmersiveAtomic instance;

	/** Steam is registered here, before any mod's preInit (see IAContent.constructFluids). */
	public ImmersiveAtomic()
	{
		immersiveatomic.common.IAContent.constructFluids();
	}

	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent event)
	{
		IAContent.preInit();
		immersiveatomic.common.IARemap.registerTileFixer();
	}

	@Mod.EventHandler
	public void init(FMLInitializationEvent event)
	{
		IAContent.init();
		immersiveatomic.common.MachineSettings.init();     // after the registries: it loads the machines' classes
		NetworkRegistry.INSTANCE.registerGuiHandler(this, new IAGuiHandler());
	}

	@Mod.EventHandler
	public void postInit(FMLPostInitializationEvent event)
	{
		immersiveatomic.common.IARawMaterials.lateRecipes();
		// IE builds its Engineer's Manual in its own client postInit, which runs before ours
		if(event.getSide().isClient())
		{
			immersiveatomic.client.ManualEntries.register();
			immersiveatomic.client.PlayerDetectors.addLayers();
		}
	}

	/** Every mod's items and ore names are in by now: check that each of our recipes can be made (RecipeCheck, in the log). */
	@Mod.EventHandler
	public void loadComplete(FMLLoadCompleteEvent event)
	{
		immersiveatomic.common.RecipeCheck.run();
	}
}
