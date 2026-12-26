package immersiveatomic.common.radiation;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Standalone check of {@link Dose}, run by gradle's check task. */
public final class DoseTest
{
	public static void main(String[] args)
	{
		check(Dose.rate(1, 5, 1) == 1 && Dose.rate(1, 5, .2) == 1 && Dose.rate(1, 5, 2) == .25 && Dose.rate(1, 5, 5.1) == 0, "inverse square inside the range");
		check(Dose.after(0, 1, .5, 6000) == 50 && Dose.after(3, 0, .5, 600) == 0, "1 R/min for 100 minutes is 50 R, and the body recovers");
		check(Dose.level(49, 50, 100) == 0 && Dose.level(50, 50, 100) == 1 && Dose.level(999, 50, 100) == 2, "levels");
		check(Dose.clicks(0) == .5 && Dose.clicks(1) == 5 && Dose.clicks(100) == 120 && Dose.clicks(90) < 120, "clicks per second");
		check(Dose.storm(0) == 0 && Dose.storm(20) == 0 && Dose.storm(21) > 0 && Dose.storm(60) > .6 && Dose.storm(60) < .75 && Dose.storm(100) == 1 && Dose.storm(1000) == 1, "the storm over the clicks");

		Set<String> seen = new HashSet<>();
		double left = Dose.through(.5, .5, .5, 4.5, .5, .5, (x, y, z) -> {
			seen.add(x + "," + y + "," + z);
			return .5;
		});
		check(left == .125 && seen.size() == 3 && seen.contains("2,0,0"), "three blocks between, neither end: " + left + " " + seen);
		check(Dose.through(-3.5, 2.5, .5, -.5, -.5, 2.5, (x, y, z) -> .5) == Math.pow(.5, 7), "backwards and slanted");
		check(Dose.through(.5, .5, .5, .5, 1.5, .5, (x, y, z) -> 0) == 1, "side by side: nothing between");

		for(double fps : new double[]{60, 144, 25})
			rhythm(fps);
		System.out.println("DoseTest OK");
	}

	/** A minute at the most clicks: as many as there should be, and no two of them at once. */
	static void rhythm(double fps)
	{
		Dose.Clicks clicks = new Dose.Clicks();
		Random random = new Random(26);
		double[] delays = new double[16];
		double last = -1;
		int count = 0;
		for(int i = 0; i < fps * 70; i++)
		{
			double now = i / fps;
			int n = clicks.frame(now, 1 / fps, 100, random, delays);
			for(int k = 0; k < n; k++)
			{
				double at = now + delays[k];
				check(delays[k] < 1 / fps && (last < 0 || at - last > .00399), "gap " + (at - last) + " at " + fps + " fps");
				last = at;
				if(now >= 10)
					count++;
			}
		}
		check(Math.abs(count / 60D - 120) < 5, "120 clicks a second at " + fps + " fps, got " + count / 60D);
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}
}
