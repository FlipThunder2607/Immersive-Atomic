package immersiveatomic.client;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import blusunrize.immersiveengineering.common.util.sound.IETileSound;
import immersiveatomic.common.IAConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import paulscode.sound.SoundSystemConfig;

/**
 * The machines' running sounds within Minecraft's fixed number of sound channels. When they run out the game cuts any sound
 * that plays, near or far, so a hall full of machines kept cutting its own. Here a loop only plays where it can be heard,
 * and when there are still too many the nearest ones play and the others wait. Client thread only.
 */
public class TileSounds
{
	/** The game's own falloff: a sound at full volume ends here. */
	static final float REACH = 16;
	/** A loop already playing counts as this much nearer, so walking about doesn't swap two of them back and forth. */
	private static final float HOLD = 2;
	/** A reach shortened in the config fades over its last blocks instead of cutting. */
	private static final float FADE = 4;

	private static final Set<BlockPos> PLAYING = new HashSet<>();
	/** Sounds played louder than 1, which carry further than REACH, and their volume: a sound event does not tell it. */
	private static final Map<ResourceLocation, Float> LOUD = new HashMap<>();
	/** How far each loop that wants to play is, this tick. */
	private static float[] wanted = new float[64];
	private static int count;
	private static float cutoff = Float.MAX_VALUE;

	static Field mapField;
	static boolean broken;

	/** Client, every tick: IE's looping tile sound, while it is near enough. */
	public static void loop(SoundEvent sound, TileEntity te, boolean on, float volume, float pitch)
	{
		BlockPos pos = te.getPos();
		float distance = on ? distance(pos) : 0;
		float natural = natural(volume);
		on = on && admit(distance, natural, PLAYING.contains(pos));
		if(on)
		{
			PLAYING.add(pos);
			revive(te);
		}
		else
			PLAYING.remove(pos);
		ImmersiveEngineering.proxy.handleTileSound(sound, te, on, volume, pitch);
		if(on && IAConfig.performance.soundDistance < natural)
		{
			IETileSound playing = playing(pos);
			if(playing != null)
				playing.volume = Math.min(volume, 1) * Math.max(0, Math.min(1, (IAConfig.performance.soundDistance - distance) / FADE));
		}
	}

	/** Asked every tick for each loop that wants to play, also while it waits: whether it may. */
	static boolean admit(float distance, float reach, boolean playing)
	{
		if(playing)
			distance -= HOLD;
		if(distance >= reach(reach))
			return false;
		if(count == wanted.length)
			wanted = Arrays.copyOf(wanted, count * 2);
		wanted[count++] = distance;
		return distance <= cutoff;
	}

	/** The game's own rule: a volume over 1 is no louder beside the block, it carries that much further. */
	static float natural(float volume)
	{
		return REACH * Math.max(volume, 1);
	}

	/** Client: a short sound about to play at this volume. */
	public static void played(ResourceLocation sound, float volume)
	{
		if(volume > 1)
			LOUD.put(sound, volume);
	}

	/** How far one of the machines' short sounds is heard. */
	static float reach(ResourceLocation sound)
	{
		return reach(natural(LOUD.getOrDefault(sound, 1F)));
	}

	static float reach(float natural)
	{
		return Math.min(natural, IAConfig.performance.soundDistance);
	}

	/** Client, once per tick. A quarter of the channels stays free for everything else in the game. */
	static void tick()
	{
		if(Minecraft.getMinecraft().world == null)
			PLAYING.clear();
		if(count == 0)              // paused, or nothing runs
			return;
		cutoff = cutoff(wanted, count, SoundSystemConfig.getNumberNormalChannels() * 3 / 4);
		count = 0;
	}

	/** The distance up to which the loops fit in this many channels. Sorts the distances. */
	static float cutoff(float[] distances, int count, int channels)
	{
		if(count <= channels)
			return Float.MAX_VALUE;
		Arrays.sort(distances, 0, count);
		return distances[channels - 1];
	}

	static float distance(BlockPos pos)
	{
		Entity eye = Minecraft.getMinecraft().getRenderViewEntity();
		return eye == null ? Float.MAX_VALUE : (float)Math.sqrt(eye.getDistanceSqToCenter(pos));
	}

	/**
	 * Brings back a loop that the game dropped all the same. IE keeps its looping tile sound in a map and never notices, so
	 * the machine went quiet until it stopped and started again. Every 2 s: if the sound system no longer plays it, it comes
	 * out of IE's map, and IE's next handleTileSound starts it again.
	 */
	private static void revive(TileEntity te)
	{
		if((te.getWorld().getTotalWorldTime() + te.getPos().hashCode()) % 40 != 0 || Minecraft.getMinecraft().isGamePaused())
			return;
		IETileSound sound = playing(te.getPos());
		if(sound != null && !Minecraft.getMinecraft().getSoundHandler().isSoundPlaying(sound))
			ImmersiveEngineering.proxy.handleTileSound(null, te, false, 0, 0);
	}

	private static IETileSound playing(BlockPos pos)
	{
		if(broken)
			return null;
		try
		{
			if(mapField == null)
			{
				mapField = ImmersiveEngineering.proxy.getClass().getDeclaredField("tileSoundMap");
				mapField.setAccessible(true);
			}
			return (IETileSound)((Map<?, ?>)mapField.get(ImmersiveEngineering.proxy)).get(pos);
		}
		catch(ReflectiveOperationException | RuntimeException e)
		{
			broken = true;                             // another IE build: keep IE's own behaviour
			return null;
		}
	}
}
