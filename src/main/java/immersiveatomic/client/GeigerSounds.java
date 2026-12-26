package immersiveatomic.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.block.TileRadiationDetector;
import immersiveatomic.common.radiation.Dose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The detectors' clicks. Up to 120 a second are more than the game's twenty ticks can place, and even a frame holds several:
 * each frame starts the clicks due before the next one, each from the copy of the sound with as much silence in front as it
 * still has to wait (ferramentas/sons_geiger.py).
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID, value = Side.CLIENT)
public final class GeigerSounds
{
	/** The silence between one copy of the sound and the next (s). */
	private static final double STEP = .004;
	/** The level the clicks were approved at, and the small counter's part of it. */
	private static final float GAIN = .62F, COUNTER = .75F;
	/** How many placed detectors click at once, the nearest ones. */
	private static final int MOST = 3;

	private static final Random RANDOM = new Random();
	private static final double[] DELAYS = new double[32];
	private static final Dose.Clicks CARRIED = new Dose.Clicks();
	private static final GeigerStorm CARRIED_STORM = new GeigerStorm(null);
	private static final Map<BlockPos, Placed> PLACED = new HashMap<>();
	private static long last;

	private static final class Placed
	{
		final Dose.Clicks clicks = new Dose.Clicks();
		final GeigerStorm storm;
		final TileRadiationDetector tile;
		float distance;

		Placed(TileRadiationDetector tile)
		{
			this.tile = tile;
			storm = new GeigerStorm(tile);
		}
	}

	private GeigerSounds()
	{
	}

	/** Client, every tick, from a placed detector. */
	public static void placed(TileRadiationDetector te)
	{
		float distance = TileSounds.distance(te.getPos());
		if(distance >= TileSounds.reach(TileSounds.REACH))
			return;
		Placed p = PLACED.get(te.getPos());
		if(p == null || p.tile != te)
			PLACED.put(te.getPos(), p = new Placed(te));
		p.distance = distance;
	}

	@SubscribeEvent
	public static void onFrame(TickEvent.RenderTickEvent event)
	{
		if(event.phase != TickEvent.Phase.START)
			return;
		Minecraft mc = Minecraft.getMinecraft();
		long nanos = System.nanoTime();
		double now = nanos / 1e9, length = Math.min(.05, (nanos - last) / 1e9);
		last = nanos;
		if(mc.world == null)
		{
			PLACED.clear();
			CARRIED.reset();
			return;
		}
		if(mc.player == null || mc.isGamePaused() || !IAConfig.radiation.enabled || IAConfig.radiation.detectorVolume <= 0)
			return;                                 // the clocks start again by themselves after a pause
		PlayerDetectors.State mine = PlayerDetectors.of(mc.player);
		if(mine == null || !mine.works)
			CARRIED.reset();
		else
		{
			// a block ahead of the eyes: at the ear itself the sound would jump from side to side
			Vec3d at = mc.player.getPositionEyes(event.renderTickTime).add(mc.player.getLook(event.renderTickTime));
			play(CARRIED, now, length, mine.rate, mine.detector ? GAIN : GAIN * COUNTER, SoundCategory.PLAYERS, at.x, at.y, at.z);
			CARRIED_STORM.play(mine.rate, mine.detector ? 1 : COUNTER);
		}
		for(Iterator<Placed> i = PLACED.values().iterator(); i.hasNext(); )
		{
			Placed p = i.next();
			p.distance = TileSounds.distance(p.tile.getPos());
			if(p.tile.isInvalid() || p.tile.getWorld() != mc.world || p.distance >= TileSounds.reach(TileSounds.REACH))
				i.remove();
		}
		for(Placed p : PLACED.values())
		{
			int nearer = 0;
			for(Placed other : PLACED.values())
				if(other.distance < p.distance)
					nearer++;
			BlockPos pos = p.tile.getPos();
			if(nearer >= MOST)
				continue;
			play(p.clicks, now, length, p.tile.rate, GAIN, SoundCategory.BLOCKS, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
			p.storm.play(p.tile.rate, 1);
		}
	}

	private static void play(Dose.Clicks clicks, double now, double length, double rate, float gain, SoundCategory category, double x, double y, double z)
	{
		int n = clicks.frame(now, length, rate, RANDOM, DELAYS);
		for(int i = 0; i < n; i++)
		{
			int copy = Math.min(IASounds.soundGeiger.length - 1, (int)Math.round(DELAYS[i] / STEP));
			float volume = gain * (.75F + RANDOM.nextFloat() * .25F) * (float)IAConfig.radiation.detectorVolume;
			Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(IASounds.soundGeiger[copy], category, volume, 1, (float)x, (float)y, (float)z));
		}
	}
}
