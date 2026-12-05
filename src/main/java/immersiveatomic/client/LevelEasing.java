package immersiveatomic.client;

/**
 * Eases a shown value (a tank window's liquid level) towards its synced target at the same speed at any frame rate.
 * It used to move 10 % of the way every frame, so it ran four times faster at 240 FPS than at 60. Now it keeps the
 * 60 FPS feel per game tick: 0.9^3 of the gap left after one tick, whatever the frame rate.
 */
final class LevelEasing
{
	private static final double KEEP_PER_TICK = Math.pow(0.9, 3);

	private LevelEasing()
	{
	}

	/**
	 * @param shownAt the time (world ticks + partial) of the last step, 0 before the first
	 * @param now     the time of this frame
	 * @return the new shown value
	 */
	static float step(float shown, float target, float shownAt, float now)
	{
		// first frame, or a long pause (chunk reloaded, game paused): one tick's worth, never a jump
		float ticks = shownAt <= 0 ? 1 : Math.max(0, Math.min(20, now - shownAt));
		return target + (shown - target) * (float)Math.pow(KEEP_PER_TICK, ticks);
	}
}
