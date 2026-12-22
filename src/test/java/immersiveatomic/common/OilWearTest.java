package immersiveatomic.common;

/** Standalone check of {@link OilWear}, run by gradle's check task. */
public final class OilWearTest
{
	public static void main(String[] args)
	{
		OilWear w = new OilWear();
		int oil = 4000;
		for(int i = 0; i < 250 * 75; i++)                       // 75 Electrolyzer cycles on water, tick by tick
			oil -= w.use(1024, oil);
		check(4000 - oil == 800 && w.energy == 0, "75 cycles of 256,000 IF wear 800 mB, got " + (4000 - oil));

		check(w.use(OilWear.ENERGY_PER_MB * 3, 2) == 2 && w.energy == OilWear.ENERGY_PER_MB, "takes only what there is and owes the rest");
		check(w.use(0, 5) == 1 && w.energy == 0, "pays the debt once there is oil");
		System.out.println("OilWearTest OK");
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}
}
