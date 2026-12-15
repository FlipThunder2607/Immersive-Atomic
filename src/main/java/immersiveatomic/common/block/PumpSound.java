package immersiveatomic.common.block;

import immersiveatomic.common.INSounds;

import immersiveatomic.common.INContent;

/**
 * The pump sound every machine plays while fluid moves inside it (filling, draining, pressurising, solvent lines...),
 * from the part where that pump stands.
 */
public class PumpSound extends LoopSound
{
	/** The loop comes in as the 3.27 s start-up ends, less the 65 ms crossfade of the recording. */
	static final int LOOP_DELAY = 64;

	public PumpSound()
	{
		super(() -> INSounds.soundPumpStart, () -> INSounds.soundPumpLoop, () -> INSounds.soundPumpStop, LOOP_DELAY);
	}

	public PumpSound(float volume)
	{
		this();
		this.volume = volume;
	}
}
