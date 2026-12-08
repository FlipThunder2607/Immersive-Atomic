package immersiveatomic.common.multiblock;

/**
 * How a row of joined machines shares one liquid: everyone ends up with the same amount, but a machine never goes below
 * what its running batch still has to take. No Minecraft classes here, so it can be tested on its own.
 */
public final class SharedTanks
{
	private SharedTanks()
	{
	}

	/** New amount per tank (same total). reserved[i] must not be above amounts[i]. */
	public static int[] level(int[] amounts, int[] reserved)
	{
		int n = amounts.length, rest = 0, free = n;
		for(int a : amounts)
			rest += a;
		int[] out = new int[n];
		boolean[] fixed = new boolean[n];
		for(boolean again = true; again; )
		{
			again = false;
			for(int i = 0; i < n; i++)
				if(!fixed[i] && reserved[i] > rest / free)
				{
					// it keeps its reserve; the others share what is left
					fixed[i] = again = true;
					out[i] = reserved[i];
					rest -= reserved[i];
					free--;
				}
		}
		for(int i = 0, k = 0; i < n; i++)
			if(!fixed[i])
				out[i] = rest / free + (k++ < rest % free ? 1 : 0);
		return out;
	}
}
