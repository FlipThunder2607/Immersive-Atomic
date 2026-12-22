package immersiveatomic.common;

import net.minecraftforge.fluids.Fluid;

/**
 * The plant's planned fluids: sodium and chlorine from salt, the plant oils and the
 * power plant's utilities. They are registered (with their bucket and fluid block) so their textures exist in the game; no
 * machine makes or uses them yet. Density and viscosity are provisional: gases are lighter than air, liquid sodium is light but
 * flows like a thin metal, oils are thick.
 */
public final class INPlantFluids
{
	public static Fluid chlorine, liquidSodium;
	public static Fluid castorOil, hydraulicOil, lubricatingOil, insulatingOil, phosphoricAcid, cresol, tricresylPhosphate;
	public static Fluid causticSoda, dephenolizedCreosote, clayOilSlurry, phosphoricSlurry;
	public static Fluid hydrogenatedCastorOil, thickenerSoap, degummedOil, neutralOil, bleachedOil;
	public static Fluid superheatedSteam, distilledWater, heavyWater, warmWater, compressedAir;

	private INPlantFluids()
	{
	}

	/** Called with the mod's fluids. */
	static Fluid[] fluids()
	{
		chlorine = INContent.fluid("chlorine", -10, 150);
		liquidSodium = INContent.fluid("liquid_sodium", 930, 700);
		castorOil = INContent.fluid("castor_oil", 960, 6000);
		hydraulicOil = INContent.fluid("hydraulic_oil", 1150, 2500);
		lubricatingOil = INContent.fluid("lubricating_oil", 900, 4000);
		insulatingOil = INContent.fluid("insulating_oil", 900, 2000);
		phosphoricAcid = INContent.fluid("phosphoric_acid", 1680, 2500);
		cresol = INContent.fluid("cresol", 1030, 1500);
		tricresylPhosphate = INContent.fluid("tricresyl_phosphate", 1160, 3000);
		causticSoda = INContent.fluid("caustic_soda", 1330, 1500);
		dephenolizedCreosote = INContent.fluid("dephenolized_creosote", 1050, 2000);
		clayOilSlurry = INContent.fluid("clay_oil_slurry", 1200, 5000);
		phosphoricSlurry = INContent.fluid("phosphoric_slurry", 1500, 3500);
		// the oils' longer chains (16/12/2026): lubricating oil through hydrogenation and saponification, insulating oil through
		// degumming, neutralization and bleaching (its last step, steam deodorization, waits for the Distiller)
		hydrogenatedCastorOil = INContent.fluid("hydrogenated_castor_oil", 1000, 8000);
		thickenerSoap = INContent.fluid("thickener_soap", 1050, 9000);
		degummedOil = INContent.fluid("degummed_oil", 955, 5000);
		neutralOil = INContent.fluid("neutral_oil", 950, 4500);
		bleachedOil = INContent.fluid("bleached_oil", 940, 4000);
		superheatedSteam = INContent.fluid("superheated_steam", -150, 150);
		distilledWater = INContent.fluid("distilled_water", 1000, 1000);
		heavyWater = INContent.fluid("heavy_water", 1110, 1250);		// a trace out of the Electrolyzer, for the planned heavy water reactor
		warmWater = INContent.fluid("warm_water", 990, 900);
		compressedAir = INContent.fluid("compressed_air", -50, 100);
		return new Fluid[]{chlorine, liquidSodium, castorOil, hydraulicOil,
				lubricatingOil, insulatingOil, phosphoricAcid, cresol, tricresylPhosphate, causticSoda, dephenolizedCreosote, clayOilSlurry, phosphoricSlurry, superheatedSteam, distilledWater, heavyWater, warmWater, compressedAir,
				hydrogenatedCastorOil, thickenerSoap, degummedOil, neutralOil, bleachedOil};
	}
}
