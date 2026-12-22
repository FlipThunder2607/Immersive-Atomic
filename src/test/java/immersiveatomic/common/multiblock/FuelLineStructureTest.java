package immersiveatomic.common.multiblock;

import static immersiveatomic.common.multiblock.FuelLineStructure.*;

/** Run by the fuelLineStructureTest Gradle task (part of check). */
public class FuelLineStructureTest
{
	public static void main(String[] args)
	{
		// The Reconversion Unit, read from the dev world build (x367..370, y4..7, z1246..1254, 06/12/2026)
		FuelLineStructure r = RECONVERSION;
		Object[][] counts = {{'s', 12}, {'P', 22}, {'R', 1}, {'H', 6}, {'G', 1}, {'K', 2}, {'S', 6}, {'c', 4}, {'b', 6}, {'N', 15}, {'T', 19}, {'A', 8}, {'Y', 4}, {'p', 5}, {'u', 2}};
		for(Object[] c : counts)
			expect(r.count((Character)c[0]), (Integer)c[1], "count of " + c[0]);
		expect(r.totalParts(), 113, "total parts");
		expect(r.maxDz, 8, "length");
		expect(r.portAt(-1, 0, 8), PORT_ITEM_OUT, "product out at the right end");
		expect(r.portAt(-2, 0, 8), PORT_FLUID_OUT, "acid out at the right end");
		expect(r.portFace(-1, 0, 8)[0], 0, "acid outlet face x");
		expect(r.portFace(-1, 0, 8)[1], 1, "acid outlet face z");
		expect(r.portAt(0, 0, 4), PORT_NONE, "old rear acid outlet disabled");
		expect(r.portAt(0, 0, 5), PORT_FLUID, "oil port");
		expect(r.portAt(0, 0, 7), PORT_MODULES, "module port");
		// The Pellet Press, read from the dev world build (x367..370, y4..7, z1258..1266, 09/12/2026)
		FuelLineStructure press = PELLET_PRESS;
		Object[][] pressCounts = {{'s', 23}, {'P', 30}, {'R', 1}, {'H', 7}, {'G', 1}, {'K', 2}, {'S', 6}, {'l', 2}, {'b', 7}, {'C', 6}, {'T', 12}, {'I', 3}, {'Y', 4}, {'p', 7}, {'u', 2}};
		for(Object[] c : pressCounts)
			expect(press.count((Character)c[0]), (Integer)c[1], "press count of " + c[0]);
		expect(press.totalParts(), 113, "press total parts");
		expect(press.maxDz, 8, "press length");
		expect(press.portAt(-2, 0, 0), PORT_ITEM_IN, "press way in");
		expect(press.portAt(-1, 0, 0), press.portAt(-1, 1, 2), "press: one way in");
		expect(press.portAt(-2, 0, 8), PORT_ITEM_OUT, "press way out");
		expect(press.portAt(-1, 0, 8), press.portAt(-1, 1, 2), "press: one way out");
		expect(press.portAt(0, 0, 5), PORT_FLUID, "press oil port");
		expect(press.portAt(0, 0, 7), PORT_MODULES, "press module port");
		expect(ACHESON.totalParts(), 183, "Acheson parts");
		expect(ACHESON.count('l'), 5, "Acheson light engineering blocks");
		expect(ACHESON.get(-3, -1, 0), 'l', "Acheson north-base light engineering west");
		expect(ACHESON.get(-1, -1, 0), 'l', "Acheson north-base light engineering east");
		expect(ACHESON.get(0, 3, 1), '.', "Acheson external power supply is not a formed part");
		expect(ACHESON.maxDz, 8, "Acheson length");
		expect(ACHESON.portAt(-3, -1, 0), PORT_ITEM_IN, "Acheson material inlet");
		expect(ACHESON.portAt(-1, -1, 0), PORT_SUPPLY_IN, "Acheson supply inlet");
		expect(ACHESON.portAt(-3, -1, 8), PORT_ITEM_OUT, "Acheson product outlet");
		expect(ACHESON.portAt(-1, -1, 8), PORT_BYPRODUCT_OUT, "Acheson by-product outlet");
		expect(ACHESON.count('L'), 36, "Acheson reinforced bricks");
		expect(ACHESON.count('m'), 28, "Acheson reinforced brick slabs");
		expect(ACHESON.get(-2, 1, 3), '.', "Acheson hollow");
		expect(ACHESON.portAt(0, -1, 7), PORT_FLUID, "Acheson acid inlet");
		expect(ACHESON.portAt(0, -1, 3), PORT_OIL, "Acheson insulating oil inlet");
		for(FuelLineStructure s : ALL)
		{
			if(s != r && s != press && s != ACHESON)
				expect(s.maxDz, 6, s.name + " length");
			expect(s.get(0, 0, 0), TRIGGER, s.name + " trigger");
			if(!s.isPart(MASTER_DX, s.masterDy, MASTER_DZ) || s.portAt(MASTER_DX, s.masterDy, MASTER_DZ) != PORT_NONE)
				throw new AssertionError(s.name + " master");
			for(String[] layer : s.layers)
			{
				expect(layer.length, s.maxDz + 1, s.name + " rows");
				for(String row : layer)
					expect(row.length(), MAX_DX - s.minDx + 1, s.name + " row width");
			}
			for(int[] p : s.ports)
			{
				if(!s.isPart(p[0], p[1], p[2]))
					throw new AssertionError(s.name + " port on air at " + p[0] + "," + p[1] + "," + p[2]);
				if((p[4] != 0 || p[5] != 0) && s.isPart(p[0] + p[4], p[1], p[2] + p[5]))
					throw new AssertionError(s.name + " port face blocked at " + p[0] + "," + p[1] + "," + p[2]);
			}
		}
		System.out.println("FuelLineStructureTest OK");
	}

	static void expect(int actual, int expected, String what)
	{
		if(actual != expected)
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
	}
}
