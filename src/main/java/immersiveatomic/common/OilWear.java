package immersiveatomic.common;

/**
 * Wear of the transformer's insulating oil by the energy that goes through it: 1 mB per {@link #ENERGY_PER_MB} IF, the
 * same for every machine that has one (the user's rule, 21/12/2026). No Minecraft classes here, so it can be tested alone.
 */
public final class OilWear
{
	public static final int ENERGY_PER_MB = 24000;

	/** Energy used since the last mB of oil; saved with the machine. */
	public int energy;

	/** The oil a whole cycle or batch wears out, rounded, for the recipe pages. */
	public static int perCycle(int energy)
	{
		return Math.max(1, Math.round(energy / (float)ENERGY_PER_MB));
	}

	/** The energy as the oil feels it: times the machine's oilWearModifier. */
	public static int scaled(int energy, double modifier)
	{
		return (int)Math.round(energy * modifier);
	}

	/** Adds the energy used and gives the mB of oil it wears out, never more than there is (the rest stays owed). */
	public int use(int used, int oil)
	{
		energy += used;
		int due = Math.min(energy / ENERGY_PER_MB, oil);
		energy -= due * ENERGY_PER_MB;
		return due;
	}
}
