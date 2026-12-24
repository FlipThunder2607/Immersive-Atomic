package immersiveatomic.client;

/** Which loops play when the sound channels run out. */
public class TileSoundsTest
{
	public static void main(String[] args)
	{
		check(TileSounds.cutoff(new float[]{9, 3, 5, 0}, 3, 3) == Float.MAX_VALUE, "all fit");
		check(TileSounds.cutoff(new float[]{9, 3, 5, 1, 0}, 4, 2) == 3, "the two nearest");

		// the config's reach, then two loops a block apart for one channel: whoever plays keeps it
		check(!TileSounds.admit(16, TileSounds.REACH, false) && TileSounds.admit(15, TileSounds.REACH, false), "reach");
		check(TileSounds.admit(17, TileSounds.REACH, true), "one that plays holds on at the edge");
		check(TileSounds.cutoff(new float[]{10 - 2, 9}, 2, 1) == 8, "playing at 10 beats waiting at 9");
		// a big machine's sound carries further, and its start and stop with it
		net.minecraft.util.ResourceLocation bed = new net.minecraft.util.ResourceLocation("immersiveatomic", "bed");
		check(TileSounds.natural(.6F) == 16 && TileSounds.natural(2) == 32 && TileSounds.reach(bed) == 16, "natural reach");
		TileSounds.played(bed, 2);
		check(TileSounds.reach(bed) == 32, "a loud short sound");
		System.out.println("TileSoundsTest OK");
	}

	private static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}
}
