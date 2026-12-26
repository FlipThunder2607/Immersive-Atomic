package immersiveatomic.common.radiation;

import java.util.Random;

/** Radiation's arithmetic, without Minecraft. Rates in R per minute, doses in R, distances in blocks, times in seconds. */
public final class Dose
{
	/** The most clicks a second: beyond this they no longer sound clean. */
	public static final double MAX_CLICKS = 120;
	/** The least time between two clicks. */
	static final double DEAD_TIME = .004;

	private Dose()
	{
	}

	/** What a source of this rate at one block gives at a distance: the inverse square, nothing past its range. */
	public static double rate(double atOneBlock, double range, double distance)
	{
		return distance > range ? 0 : atOneBlock / Math.max(1, distance * distance);
	}

	/** The body's dose after some time in a field. */
	public static double after(double dose, double rate, double recovery, double seconds)
	{
		return Math.max(0, dose + (rate - recovery) * seconds / 60);
	}

	/** How many of the limits (ascending) the dose has reached. */
	public static int level(double dose, double... limits)
	{
		int level = 0;
		while(level < limits.length && dose >= limits[level])
			level++;
		return level;
	}

	/** A detector's clicks per second. */
	public static double clicks(double rate)
	{
		return Math.min(MAX_CLICKS, .5 + 4.5 * Math.pow(Math.max(0, rate), .7125));
	}

	/** How much of a saturated tube's roar covers the clicks: from 20 R/min, all of it at 100. */
	public static double storm(double rate)
	{
		return rate <= 20 ? 0 : Math.min(1, Math.log(rate / 20) / Math.log(5));
	}

	/** What a block lets through. */
	public interface Shielding
	{
		double at(int x, int y, int z);
	}

	/** The part that gets from a to b: every block the straight line crosses, but not the two it starts and ends in. */
	public static double through(double ax, double ay, double az, double bx, double by, double bz, Shielding blocks)
	{
		double[] a = {ax, ay, az}, d = {bx - ax, by - ay, bz - az}, next = new double[3], step = new double[3];
		int[] cell = new int[3], dir = new int[3];
		int crossings = 0;
		for(int i = 0; i < 3; i++)
		{
			cell[i] = (int)Math.floor(a[i]);
			crossings += Math.abs((int)Math.floor(a[i] + d[i]) - cell[i]);
			dir[i] = d[i] < 0 ? -1 : 1;
			step[i] = d[i] == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / d[i]);
			next[i] = d[i] == 0 ? Double.POSITIVE_INFINITY : (d[i] > 0 ? cell[i] + 1 - a[i] : a[i] - cell[i]) * step[i];
		}
		double left = 1;
		while(--crossings > 0)
		{
			int i = next[0] <= next[1] ? next[0] <= next[2] ? 0 : 2 : next[1] <= next[2] ? 1 : 2;
			cell[i] += dir[i];
			next[i] += step[i];
			left *= blocks.at(cell[0], cell[1], cell[2]);
		}
		return left;
	}

	/** When one detector clicks. Asked once per frame for the clicks that fall before the next one. */
	public static final class Clicks
	{
		private double heard = .5, next = -1;

		/** The detector was quiet (paused, put away): begin again instead of catching up. */
		public void reset()
		{
			next = -1;
		}

		/**
		 * @param delays filled with how long after now each click comes
		 * @return how many
		 */
		public int frame(double now, double length, double rate, Random random, double[] delays)
		{
			// the rate heard eases towards the real one, so it never jumps
			heard *= Math.pow(clicks(rate) / heard, 1 - Math.exp(-length / .9));
			if(next < 0 || now - next > .1 || next - now > 3 / heard)
				next = now + gap(random);
			int n = 0;
			while(next < now + length && n < delays.length)
			{
				delays[n++] = Math.max(0, next - now);
				next += gap(random);
			}
			return n;
		}

		private double gap(Random random)
		{
			return DEAD_TIME - Math.log(1 - random.nextDouble()) * (1 / heard - DEAD_TIME);
		}
	}

	/** A dial's needle, 0 to a little past the end of its scale, moved once a tick. */
	public static final class Needle
	{
		private double before, now;

		public void tick(double reading, Random random)
		{
			before = now;
			double goal = Math.min(1.03, reading) + (random.nextDouble() - .5) * .03 * Math.min(1, reading * 4);
			now += (Math.max(0, goal) - now) * .295;
		}

		public float at(float partialTicks)
		{
			return (float)(before + (now - before) * partialTicks);
		}
	}
}
