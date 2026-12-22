package immersiveatomic.common;

import immersiveatomic.common.block.TileChemicalSeparator;

/** The Chemical Separation Unit's batches: nothing appears or vanishes between the two settlers, and all of it fits. */
public class SeparatorBatchTest
{
	static void expect(int got, int want, String what)
	{
		if(got != want)
			throw new AssertionError(what + ": " + got + ", expected " + want);
	}

	public static void main(String[] args)
	{
		for(int m = 0; m < TileChemicalSeparator.MATERIALS; m++)
		{
			int in = TileChemicalSeparator.aAqueous(m) + TileChemicalSeparator.aSolvent(m);
			expect(TileChemicalSeparator.effluentAmount(m) + TileChemicalSeparator.bSolvent(m), in, "settler A, material " + m);
			if(in > TileChemicalSeparator.SETTLER_CAPACITY || TileChemicalSeparator.aSolvent(m) > TileChemicalSeparator.MAKEUP_LEVEL)
				throw new AssertionError("a batch does not fit, material " + m);
		}
		int c = TileChemicalSeparator.MAT_CRESOL;
		expect(TileChemicalSeparator.bSolvent(c) + TileChemicalSeparator.bAqueous(c) - TileChemicalSeparator.purifiedAmount(c), 3000, "cresol water lost");
		expect(TileChemicalSeparator.aSolventRate(c) * TileChemicalSeparator.A_FILL_TICKS, TileChemicalSeparator.aSolvent(c), "cresol soda over the filling");
		System.out.println("SeparatorBatchTest OK");
	}
}
