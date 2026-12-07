package immersiveatomic.common;

/** Run by the drumCycleTest Gradle task (part of check): powder is never made or lost, whatever stops or lets the drum go. */
public class DrumCycleTest
{
	public static void main(String[] args)
	{
		for(int ticks : new int[]{80, 137, 800, 4000})
		{
			expect(run(ticks, 0, 64, -1), 16, "full drum");
			for(int start = 4; start < 16; start += 4)
				expect(run(ticks, start, 64, -1), 16, "topped up from " + start);
			for(int n = 1; n < 4; n++)
				expect(run(ticks, 0, 4 * n, 4 * n), 4 * n, "let go with " + 4 * n);
			expect(run(ticks, 8, 4, 12), 12, "came back with 8, let go with 12");
		}
		// waits open, without moving, until there is powder again
		DrumCycle c = new DrumCycle();
		c.start(0);
		for(int i = 0; i < 2000; i++)
			c.step(800, c.fill < 4, false);
		expect(c.fill, 4, "waiting drum");
		expect(c.tick, DrumCycle.at(15, 800), "waits at the second filling");
		expect(highest(0) <= 16 ? 1 : 0, 1, "the silo stays low with the reactors at full speed");
		expect(highest(64) <= 16 ? 1 : 0, 1, "a full silo empties");
		System.out.println("DrumCycleTest OK");
	}

	/** The reactors (a batch in 200 ticks) and the cabin (720 a drum) side by side for two hours: the most the silo holds in the last one. */
	static int highest(int silo)
	{
		DrumCycle c = new DrumCycle();
		int most = 0;
		for(int i = 1, batch = 0; i <= 144000; i++)
		{
			if(!c.inside && silo >= DrumCycle.FILL)
				c.start(0);
			int before = c.fill;
			if(c.inside && c.step(720, silo >= DrumCycle.FILL, false) == DrumCycle.OUT)
			{
				c.inside = false;
				c.tick = c.fill = before = 0;
			}
			silo -= c.fill - before;
			if((batch > 0 || silo + DrumCycle.FILL <= 64) && ++batch == 200)
			{
				batch = 0;
				silo += DrumCycle.FILL;
			}
			if(i > 72000)
				most = Math.max(most, silo);
		}
		return most;
	}

	/** Runs one drum with this powder in the silo; leave: let go once it holds that much (-1: never). Returns what it ends with. */
	static int run(int ticks, int start, int silo, int leave)
	{
		DrumCycle c = new DrumCycle();
		c.start(start);
		int total = start + silo;
		for(int i = 0; i < ticks * 3; i++)
		{
			int before = c.fill, r = c.step(ticks, silo >= DrumCycle.FILL, leave >= 0 && c.fill >= leave);
			silo -= c.fill - before;
			if(silo < 0 || silo + c.fill != total || c.fill > DrumCycle.FULL)
				throw new AssertionError("powder: silo " + silo + " drum " + c.fill + " at " + c.tick + "/" + ticks);
			if(r == DrumCycle.OUT)
				return c.fill;
		}
		throw new AssertionError("never came out: " + c.tick + "/" + ticks + " with " + c.fill);
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
