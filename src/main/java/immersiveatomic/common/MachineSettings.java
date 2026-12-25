package immersiveatomic.common;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileAchesonFurnace;
import immersiveatomic.common.block.TileAssemblyStation;
import immersiveatomic.common.block.TileChemicalProcessor;
import immersiveatomic.common.block.TileChemicalSeparator;
import immersiveatomic.common.block.TileDeconversionUnit;
import immersiveatomic.common.block.TileReductionUnit;
import immersiveatomic.common.block.TileHydrofluorinator;
import immersiveatomic.common.block.TileDistiller;
import immersiveatomic.common.block.TileDownsCell;
import immersiveatomic.common.block.TileNeutralizer;
import immersiveatomic.common.block.TileFluorinationUnit;
import immersiveatomic.common.block.TileElectrolyzer;
import immersiveatomic.common.block.TileEnrichmentUnit;
import immersiveatomic.common.block.TileFilterPress;
import immersiveatomic.common.block.TileHFKiln;
import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.block.TilePelletPress;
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
 * The machines' numbers in the config (IAConfig.machines) put into the machines. Each machine keeps its base numbers and a
 * configure that takes its tab; its public fields (CYCLE_TICKS, TANK_CAPACITY...) are what the machine, its interface and its
 * JEI page read. At start the local config is applied; a server sends its numbers to each player who joins, so the player's
 * progress bars, tanks and tooltips use the server's, and leaving the server puts the local ones back (ClientEvents).
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public final class MachineSettings
{
	/** The main tanks' own size (mB), and the supply tanks': what the recipe pages' gauges are drawn against, whatever the config says. */
	public static final int TANK = 16000, SUPPLY_TANK = 4000;

	private static SimpleNetworkWrapper channel;
	/** On a server whose numbers are in use: the local config waits. */
	private static boolean fromServer;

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
		fromServer = false;
		apply(IAConfig.machines);
	}

	/** The config screen was saved: on a server its numbers stay. */
	static void localChanged()
	{
		if(!fromServer)
			applyLocal();
	}

	/** Every number of every machine's tab, by the names' order, so both sides walk them alike. */
	private static List<Field[]> numbers()
	{
		List<Field[]> out = new ArrayList<>();
		for(Field machine : sorted(IAConfig.Machines.class))
			for(Field number : sorted(machine.getType()))
				out.add(new Field[]{machine, number});
		return out;
	}

	private static Field[] sorted(Class<?> c)
	{
		Field[] fields = c.getFields();
		Arrays.sort(fields, Comparator.comparing(Field::getName));
		return fields;
	}

	static double[] write(IAConfig.Machines m)
	{
		try
		{
			List<Field[]> numbers = numbers();
			double[] v = new double[numbers.size()];
			for(int i = 0; i < v.length; i++)
				v[i] = ((Number)numbers.get(i)[1].get(numbers.get(i)[0].get(m))).doubleValue();
			return v;
		}
		catch(IllegalAccessException e)
		{
			throw new IllegalStateException(e);
		}
	}

	static IAConfig.Machines read(double[] v)
	{
		try
		{
			IAConfig.Machines m = new IAConfig.Machines();
			List<Field[]> numbers = numbers();
			for(int i = 0; i < v.length; i++)
			{
				Field f = numbers.get(i)[1];
				Object machine = numbers.get(i)[0].get(m);
				if(f.getType() == int.class)
					f.setInt(machine, (int)v[i]);
				else
					f.setDouble(machine, v[i]);
			}
			return m;
		}
		catch(IllegalAccessException e)
		{
			throw new IllegalStateException(e);
		}
	}

	static void apply(IAConfig.Machines m)
	{
		TileChemicalProcessor.configure(m.chemicalProcessor);
		TileFilterPress.configure(m.filterPress);
		TileChemicalSeparator.configure(m.chemicalSeparator);
		TileMetalExtractor.configure(m.metalExtractor);
		TilePrecipitationUnit.configure(m.precipitationUnit);
		TileIndustrialDryer.configure(m.industrialDryer);
		TileSulfuricAcidUnit.configure(m.sulfuricAcidUnit);
		TileHFKiln.configure(m.hfKiln);
		TileElectrolyzer.configure(m.electrolyzer);
		TileReductionUnit.configure(m.reductionUnit);
		TileHydrofluorinator.configure(m.hydrofluorinator);
		TileNeutralizer.configure(m.neutralizer);
		TileDownsCell.configure(m.downsCell);
		TileDistiller.configure(m.distiller);
		TileFluorinationUnit.configure(m.fluorinationUnit);
		TileEnrichmentUnit.configure(m.enrichmentUnit);
		TileDeconversionUnit.configure(m.deconversionUnit);
		TileAssemblyStation.configure(m.assemblyStation);
		TileReconversionUnit.configure(m.reconversionUnit);
		TileAchesonFurnace.configure(m.achesonFurnace);
		TilePelletPress.configure(m.pelletPress);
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
			channel.sendTo(new Message(write(IAConfig.machines)), (EntityPlayerMP)event.player);
	}

	public static class Message implements IMessage
	{
		double[] values = new double[numbers().size()];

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
			FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
				if(FMLCommonHandler.instance().getMinecraftServerInstance() != null)
					return;   // our own world: the numbers are already the local ones
				fromServer = true;
				apply(MachineSettings.read(message.values));
			});
			return null;
		}
	}
}
