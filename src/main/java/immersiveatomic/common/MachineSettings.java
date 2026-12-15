package immersiveatomic.common;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileAssemblyStation;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileConversionUnit;
import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.block.TileEnrichmentBase;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TilePrecipitationUnit;
import immersiveatomic.common.block.TileReconversionUnit;
import immersiveatomic.common.block.TileSulfuricAcidUnit;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The machines' energy and time modifiers (INConfig.machines) put into the machines' numbers. Each machine keeps its base
 * numbers and a configure(energy, time) that scales them; its public fields (CYCLE_TICKS, ENERGY_PER_TICK...) are what the
 * machine, its interface and its JEI page read. At start the local config is applied; a server sends its modifiers to each
 * player who joins, so the player's progress bars and tooltips use the server's numbers, and leaving the server puts the
 * local ones back (ClientEvents).
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public final class MachineSettings
{
	/** One energy and one time modifier per machine, in this order. */
	static final int MACHINES = 16;

	private static SimpleNetworkWrapper channel;

	private MachineSettings()
	{
	}

	public static void init()
	{
		channel = NetworkRegistry.INSTANCE.newSimpleChannel(ImmersiveAtomic.MODID);
		channel.registerMessage(Handler.class, Message.class, 0, Side.CLIENT);
		applyLocal();
	}

	public static void applyLocal()
	{
		apply(local());
	}

	static double[] local()
	{
		INConfig.Machines m = INConfig.machines;
		return new double[]{
				m.chemicalProcessor.energyModifier, m.chemicalProcessor.timeModifier,
				m.filterPress.energyModifier, m.filterPress.timeModifier,
				m.chemicalSeparator.energyModifier, m.chemicalSeparator.timeModifier,
				m.metalExtractor.energyModifier, m.metalExtractor.timeModifier,
				m.precipitationUnit.energyModifier, m.precipitationUnit.timeModifier,
				m.industrialDryer.energyModifier, m.industrialDryer.timeModifier,
				m.sulfuricAcidUnit.energyModifier, m.sulfuricAcidUnit.timeModifier,
				m.hfKiln.energyModifier, m.hfKiln.timeModifier,
				m.electrolyzer.energyModifier, m.electrolyzer.timeModifier,
				m.conversionUnit.energyModifier, m.conversionUnit.timeModifier,
				m.enrichmentUnit.energyModifier, m.enrichmentUnit.timeModifier,
				m.deconversionUnit.energyModifier, m.deconversionUnit.timeModifier,
				m.assemblyStation.energyModifier, m.assemblyStation.timeModifier,
				m.reconversionUnit.energyModifier, m.reconversionUnit.timeModifier,
				m.achesonFurnace.energyModifier, m.achesonFurnace.timeModifier,
				m.pelletPress.energyModifier, m.pelletPress.timeModifier};
	}

	static void apply(double[] v)
	{
		TileChemicalProcessor.configure(v[0], v[1]);
		TileFilterPress.configure(v[2], v[3]);
		TileChemicalSeparator.configure(v[4], v[5]);
		TileMetalExtractor.configure(v[6], v[7]);
		TilePrecipitationUnit.configure(v[8], v[9]);
		TileIndustrialDryer.configure(v[10], v[11]);
		TileSulfuricAcidUnit.configure(v[12], v[13]);
		TileHFKiln.configure(v[14], v[15]);
		TileElectrolyzer.configure(v[16], v[17]);
		TileConversionUnit.configure(v[18], v[19]);
		TileEnrichmentBase.configure(v[20], v[21]);
		TileDeconversionUnit.configure(v[22], v[23]);
		TileAssemblyStation.configure(v[24], v[25]);
		TileReconversionUnit.configure(v[26], v[27]);
		immersiveatomic.common.block.TileAchesonFurnace.configure(v[28], v[29]);
		immersiveatomic.common.block.TilePelletPress.configure(v[30], v[31]);
	}

	/** Energy per tick scaled, at least 1 when the base uses any. */
	public static int energy(int base, double modifier)
	{
		return base <= 0 ? base : Math.max(1, (int)Math.round(base * modifier));
	}

	/** A processing time in ticks scaled, at least 1. */
	public static int time(int base, double modifier)
	{
		return Math.max(1, (int)Math.round(base * modifier));
	}

	/** The energy buffer grows with the energy modifier (never shrinks), so a dearer machine can still hold a few seconds of work. */
	public static int capacity(int base, double energyModifier)
	{
		return (int)Math.min(Integer.MAX_VALUE, Math.round(base * Math.max(1, energyModifier)));
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event)
	{
		if(channel != null && event.player instanceof EntityPlayerMP)
			channel.sendTo(new Message(local()), (EntityPlayerMP)event.player);
	}

	public static class Message implements IMessage
	{
		double[] values = new double[MACHINES * 2];

		public Message()
		{
		}

		Message(double[] values)
		{
			this.values = values;
		}

		@Override
		public void fromBytes(ByteBuf buf)
		{
			for(int i = 0; i < values.length; i++)
				values[i] = buf.readDouble();
		}

		@Override
		public void toBytes(ByteBuf buf)
		{
			for(double v : values)
				buf.writeDouble(v);
		}
	}

	public static class Handler implements IMessageHandler<Message, IMessage>
	{
		@Override
		public IMessage onMessage(Message message, MessageContext ctx)
		{
			FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> apply(message.values));
			return null;
		}
	}
}
