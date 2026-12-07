package immersiveatomic.common;

/**
 * The Reconversion Unit's cabin filling one drum, following its animation (40 s at the base speed): the drum comes up, is opened,
 * filled in four goes and closed. It only waits where the arm is parked and the drum stands open: before each filling. From there a
 * drum with powder in it can also be let go early; one that came back goes on from the filling where it stopped.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class DrumCycle
{
	public static final int FILL = 4, FULL = 16;
	public static final float SECONDS = 40;
	/** Start and end of the four fillings; where a drum let go early starts to close; where the closed drum is out of sight. */
	public static final float[][] FILLS = {{5.5F, 10}, {15, 20}, {25, 30}, {30.2F, 32.2F}};
	public static final float CLOSING = 31.1F, GONE = 39.2F;
	/** What a step did: waited open, moved, or the closed drum is out. */
	public static final int WAIT = 0, MOVE = 1, OUT = 2;

	/** A drum is inside; it is being let go early. */
	public boolean inside, early;
	/** Ticks into the cycle and powder in the drum. */
	public int tick, fill;
	/** Counts the skips to a later filling (the client has to hear of them). */
	public int skips;

	public static int at(float second, int ticks)
	{
		return Math.round(second * ticks / SECONDS);
	}

	public static float second(float tick, int ticks)
	{
		return tick * SECONDS / ticks;
	}

	public void start(int powder)
	{
		inside = true;
		early = false;
		tick = 0;
		fill = powder;
	}

	/** Powder the filling under way has still to take (its whole share was there when it started). */
	public int owed()
	{
		return inside ? (FILL - fill % FILL) % FILL : 0;
	}

	/**
	 * One tick of a cycle of this many. ready: the silo holds a filling's powder for this drum; leave: let it go instead of
	 * filling on. The powder taken is the growth of {@link #fill}.
	 */
	public int step(int ticks, boolean ready, boolean leave)
	{
		if(tick >= at(GONE, ticks))
			return OUT;
		if(!early)
			for(int i = 0; i < FILLS.length; i++)
				if(tick == at(FILLS[i][0], ticks))
				{
					if(i == 0 && fill > 0)
					{
						tick = at(FILLS[fill / FILL][0], ticks);
						skips++;
						return MOVE;
					}
					if(fill > 0 && leave)
					{
						early = true;
						tick = at(CLOSING, ticks);
						return MOVE;
					}
					if(!ready)
						return WAIT;
				}
		tick++;
		if(!early)
			for(int i = 0; i < FILLS.length; i++)
			{
				int a = at(FILLS[i][0], ticks), b = at(FILLS[i][1], ticks);
				if(tick > a && tick <= b)
					fill = Math.max(fill, FILL * i + (FILL * (tick - a) + b - a - 1) / (b - a));
			}
		return MOVE;
	}

	/** Powder in the drum, 0..1, smooth, at this second (the renderer's). */
	public float level(float second)
	{
		if(!early)
			for(int i = 0; i < FILLS.length; i++)
				if(second > FILLS[i][0] && second < FILLS[i][1] && (i > 0 || fill <= FILL))
					return (i + (second - FILLS[i][0]) / (FILLS[i][1] - FILLS[i][0])) * FILL / FULL;
		return fill / (float)FULL;
	}

	/** Whether powder is falling at this second. */
	public boolean pouring(float second)
	{
		if(!early)
			for(float[] f : FILLS)
				if(second > f[0] && second < f[1])
					return true;
		return false;
	}
}
