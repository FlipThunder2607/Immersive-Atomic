package immersiveatomic.common;

/** The Pellet Press' lots: amounts, times and what comes back from a broken machine. */
public class PressLotTest
{
	static void expect(int got, int want, String what)
	{
		if(got != want)
			throw new AssertionError(what + ": " + got + ", expected " + want);
	}

	/** Runs a lot to its end; returns its ticks. */
	static int run(PressLot lot, int pace)
	{
		int ticks = 0, finished = 0, last = 0, units = lot.units;
		while(!lot.done())
		{
			finished += lot.step(pace);
			ticks++;
			if(lot.pressed() < last)
				throw new AssertionError("products went back");
			last = lot.pressed();
			if(lot.unused() * lot.total + lot.pressed() * units > units * lot.total)
				throw new AssertionError("a broken machine gives too much back at " + lot.work);
		}
		expect(finished, units, "material finished");
		expect(lot.pressed(), lot.total, "products at the end");
		expect(lot.unused(), 0, "material left at the end");
		return ticks;
	}

	public static void main(String[] args)
	{
		PressLot lot = new PressLot();
		expect(PressLot.capacity(4), 16, "powder in a lot");
		expect(PressLot.capacity(8), 8, "silicon in a lot");
		lot.start(16, 4, 450, false);
		expect(lot.total, 64, "precise drum");
		expect(lot.unused(), 16, "all the powder back at the start");
		expect(run(lot, 2), 7200, "precise: 6 minutes");
		lot.start(16, 4, 450, true);
		expect(lot.total, 48, "fast drum");
		expect(run(lot, 2), 2400, "fast: 2 minutes");
		lot.start(16, 4, 450, false);
		expect(run(lot, 1), 14400, "precise without modules: 12 minutes");
		lot.start(1, 4, 450, true);
		expect(lot.total, 3, "one powder, fast");
		run(lot, 1);
		lot.start(1, 1, 1, true);
		expect(lot.total, 1, "never nothing");
		run(lot, 2);
		System.out.println("PressLotTest OK");
	}
}
