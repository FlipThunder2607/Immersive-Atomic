package immersiveatomic.common;

/**
 * One lot inside the Pellet Press: so many pieces of material mixed, granulated, then pressed one product at a time. The modules
 * double the pace, so the work is counted in half ticks: 2 a tick with them, 1 without.
 * No Minecraft classes here, so it can be tested on its own.
 */
public final class PressLot
{
	/** What a lot makes at most: the boat's places. */
	public static final int BOAT = 64;
	/** How many times faster the fast mode is. */
	public static final int FAST_PACE = 3;
	/** The stages; mixing and granulating take a tenth of the lot each. */
	public static final int MIXING = 0, GRANULATING = 1, PRESSING = 2;

	/** Material in the lot (0: no lot), products it makes, half ticks done and needed, products already out. */
	public int units, total, work, need, taken;

	/** Pieces of material in a full lot, for a recipe that makes this many of each. */
	public static int capacity(int perUnit)
	{
		return Math.max(1, BOAT / perUnit);
	}

	/** Share of the product the fast mode loses (the config's fastModeLoss). */
	public static double fastLoss = .25;

	/** Products of a lot. */
	public static int products(int units, int perUnit, boolean fast)
	{
		return fast ? Math.max(1, (int)(units * perUnit * (1 - fastLoss) + 1E-6)) : units * perUnit;
	}

	/** ticks: what one piece of material takes in the precise mode, with the modules. */
	public void start(int units, int perUnit, int ticks, boolean fast)
	{
		this.units = units;
		total = products(units, perUnit, fast);
		need = (int)Math.max(2, Math.min(Integer.MAX_VALUE / 2, 2L * units * ticks / (fast ? FAST_PACE : 1)));
		work = taken = 0;
	}

	public void clear()
	{
		units = total = work = need = taken = 0;
	}

	public boolean active()
	{
		return units > 0;
	}

	public boolean done()
	{
		return work >= need;
	}

	/** Returns the pieces of material finished by this step (wear and oil go by them). */
	public int step(int halfTicks)
	{
		int before = finished();
		work = Math.min(need, work + halfTicks);
		return finished() - before;
	}

	private int finished()
	{
		return (int)((long)work * units / need);
	}

	public int stage()
	{
		return work < need / 10 ? MIXING : work < need / 5 ? GRANULATING : PRESSING;
	}

	/** The stage's progress, in thousandths. */
	public int stageProgress()
	{
		if(need == 0)
			return 0;
		int stage = stage(), from = stage == MIXING ? 0 : stage == GRANULATING ? need / 10 : need / 5, to = stage == MIXING ? need / 10 : stage == GRANULATING ? need / 5 : need;
		return (int)(1000L * (work - from) / Math.max(1, to - from));
	}

	public int pressed()
	{
		int from = need / 5;
		return need == 0 || work <= from ? 0 : (int)((long)(work - from) * total / (need - from));
	}

	/** Material no product was pressed from yet: it comes back when the machine is taken apart. */
	public int unused()
	{
		return total == 0 ? 0 : units - (int)(((long)pressed() * units + total - 1) / total);
	}
}
