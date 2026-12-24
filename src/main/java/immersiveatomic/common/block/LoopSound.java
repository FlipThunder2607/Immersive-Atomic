package immersiveatomic.common.block;

import java.util.function.Supplier;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.Vec3d;

/**
 * A machine part's running sound: start-up once, then IE's looping tile sound, shutdown once. IE keeps one looping
 * sound per block, so each sound of a machine plays from its own part (the block where that pump or mixer stands).
 * The tile must be an ISoundTile and answer {@link #shouldPlay} in shoudlPlaySound.
 */
public class LoopSound
{
	static final float VOLUME = 1.0F, PITCH = 1.0F;
	/** A pause shorter than this (between two batches) keeps the sound going. */
	static final int STOP_GRACE_TICKS = 20;

	/** The sounds are read when played: they are registered after the tiles' classes load. */
	final Supplier<SoundEvent> start, loop, stop;
	/** The loop comes in as the start-up ends. */
	final int loopDelayTicks;
	/** A big machine's reactor: heard as far as the Enrichment Unit, 32 blocks. */
	static final float BIG = 2;
	/** This machine's loudness (1 = as recorded; over 1 it carries further instead: 16 blocks times this). */
	float volume = VOLUME;
	boolean on;
	int loopDelay, offTicks;

	public LoopSound(Supplier<SoundEvent> start, Supplier<SoundEvent> loop, Supplier<SoundEvent> stop, int loopDelayTicks)
	{
		this.start = start;
		this.loop = loop;
		this.stop = stop;
		this.loopDelayTicks = loopDelayTicks;
	}

	LoopSound volume(float volume)
	{
		this.volume = volume;
		return this;
	}

	/** Client, every tick: whether the part is working now. */
	public void update(TileEntity te, boolean running)
	{
		offTicks = running ? 0 : offTicks + 1;
		boolean now = running || on && offTicks < STOP_GRACE_TICKS;
		if(now && !on)
		{
			play(te, start.get(), volume);
			loopDelay = loopDelayTicks;
		}
		else if(!now && on)
			play(te, stop.get(), volume);
		on = now;
		if(loopDelay > 0)
			loopDelay--;
		boolean playing = on && loopDelay == 0 && !te.isInvalid();
		immersiveatomic.client.TileSounds.loop(loop.get(), te, playing, volume, PITCH);
	}

	public boolean shouldPlay(TileEntity te, String sound)
	{
		return on && loopDelay == 0 && !te.isInvalid() && loop.get().getSoundName().toString().equals(sound);
	}

	/** When the structure comes apart or the chunk unloads. */
	public void stop(TileEntity te)
	{
		on = false;
		ImmersiveEngineering.proxy.handleTileSound(loop.get(), te, false, volume, PITCH);
	}

	static void play(TileEntity te, SoundEvent sound)
	{
		play(te, sound, VOLUME);
	}

	static void play(TileEntity te, SoundEvent sound, float volume)
	{
		play(te, new Vec3d(te.getPos()).add(.5, .5, .5), sound, volume);
	}

	static void play(TileEntity te, Vec3d at, SoundEvent sound, float volume)
	{
		immersiveatomic.client.TileSounds.played(sound.getSoundName(), volume);
		te.getWorld().playSound(at.x, at.y, at.z, sound, SoundCategory.BLOCKS, volume, PITCH, false);
	}
}
