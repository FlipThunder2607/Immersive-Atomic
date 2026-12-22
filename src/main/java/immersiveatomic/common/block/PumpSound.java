package immersiveatomic.common.block;

import immersiveatomic.common.IASounds;

import immersiveatomic.common.IAContent;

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
		super(() -> IASounds.soundPumpStart, () -> IASounds.soundPumpLoop, () -> IASounds.soundPumpStop, LOOP_DELAY);
	}

	public PumpSound(float volume)
	{
		this();
		this.volume = volume;
	}
}
