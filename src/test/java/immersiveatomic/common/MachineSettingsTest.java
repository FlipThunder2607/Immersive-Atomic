package immersiveatomic.common;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import immersiveatomic.common.block.*;
import net.minecraft.init.Bootstrap;
import net.minecraftforge.common.config.Config;

/** The machines' config: the defaults are the machines' own numbers, a server's numbers arrive whole, and the smallest sizes still work. */
public class MachineSettingsTest
{
	static final Class<?>[] TILES = {TileChemicalProcessor.class, TileFilterPress.class, TileChemicalSeparator.class, TileMetalExtractor.class,
			TilePrecipitationUnit.class, TileIndustrialDryer.class, TileSulfuricAcidUnit.class, TileHFKiln.class, TileElectrolyzer.class,
			TileDeconversionUnit.class, TileAssemblyStation.class, TileReconversionUnit.class, TileAchesonFurnace.class, TilePelletPress.class, PressLot.class, TileReductionUnit.class, TileHydrofluorinator.class, TileNeutralizer.class, TileDownsCell.class, TileDistiller.class, TileFluorinationUnit.class};

	/** Every number the config can change in the machines. */
	static Map<String, Double> numbers() throws Exception
	{
		Map<String, Double> out = new TreeMap<>();
		for(Class<?> c : TILES)
			for(Field f : c.getFields())
				if(Modifier.isStatic(f.getModifiers()) && !Modifier.isFinal(f.getModifiers()) && f.getType().isPrimitive() && f.getType() != boolean.class)
					out.put(c.getSimpleName() + "." + f.getName(), ((Number)f.get(null)).doubleValue());
		return out;
	}

	static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}

	/** A config with every number at one end of its range. */
	static IAConfig.Machines extreme(boolean max) throws Exception
	{
		IAConfig.Machines m = new IAConfig.Machines();
		for(Field machine : IAConfig.Machines.class.getFields())
			for(Field f : machine.getType().getFields())
			{
				Config.RangeInt i = f.getAnnotation(Config.RangeInt.class);
				Config.RangeDouble d = f.getAnnotation(Config.RangeDouble.class);
				check(i != null || d != null, machine.getName() + "." + f.getName() + " has no range");
				double now = ((Number)f.get(machine.get(m))).doubleValue(), low = i != null ? i.min() : d.min(), high = i != null ? i.max() : d.max();
				check(now >= low && now <= high, machine.getName() + "." + f.getName() + ": default out of range");
				if(i != null)
					f.setInt(machine.get(m), max ? i.max() : i.min());
				else
					f.setDouble(machine.get(m), max ? d.max() : d.min());
			}
		return m;
	}

	public static void main(String[] args) throws Exception
	{
		Bootstrap.register();
		Map<String, Double> own = numbers();
		MachineSettings.apply(new IAConfig.Machines());
		Map<String, Double> set = numbers();
		for(String k : own.keySet())
			check(own.get(k).equals(set.get(k)), k + ": " + own.get(k) + " became " + set.get(k) + " with the default config");

		for(boolean max : new boolean[]{true, false})
		{
			double[] sent = MachineSettings.write(extreme(max));
			IAConfig.Machines got = MachineSettings.read(sent);
			check(Arrays.equals(sent, MachineSettings.write(got)), "the server's numbers changed on the way");
			MachineSettings.apply(got);
			for(Map.Entry<String, Double> e : numbers().entrySet())
				check(e.getValue() >= 0 && (e.getValue() > 0 || e.getKey().matches(".*(IDLE\\w*|PANEL_ENERGY|MAX_RECYCLED|fastLoss|BED_SPEED)")), e.getKey() + " = " + e.getValue());
		}
		// at the smallest sizes (set last) a batch still fits
		check(TileChemicalProcessor.TANK_CAPACITY >= TileChemicalProcessor.BATCH_WATER, "chemical processor");
		check(TileFilterPress.TANK_CAPACITY >= TileFilterPress.BATCH && TileFilterPress.SUPPLY_CAPACITY >= TileFilterPress.WASH_WATER, "filter press");
		check(TileChemicalSeparator.TANK_CAPACITY >= TileChemicalSeparator.aAqueous(TileChemicalSeparator.MAT_ZIRCONIUM)
				&& TileChemicalSeparator.SOLVENT_CAPACITY >= TileChemicalSeparator.MAKEUP_LEVEL + TileChemicalSeparator.B_SOLVENT, "separator");
		check(TileMetalExtractor.DEPLETED_CAPACITY >= TileMetalExtractor.BATCH, "metal extractor");
		check(TilePrecipitationUnit.STORAGE_CAPACITY >= TilePrecipitationUnit.BATCH_SOLUTION && TilePrecipitationUnit.EFFLUENT_CAPACITY >= TilePrecipitationUnit.EFFLUENT_PER_BATCH, "precipitation");
		check(TileSulfuricAcidUnit.WATER_CAPACITY >= 9 * TileSulfuricAcidUnit.WATER_PER_CYCLE && TileSulfuricAcidUnit.STEAM_CAPACITY >= 9 * TileSulfuricAcidUnit.STEAM_PER_CYCLE, "acid unit, a block of sulfur");
		check(TileElectrolyzer.H2_CAPACITY >= TileElectrolyzer.H2_PER_CYCLE && TileElectrolyzer.HEAVY_WATER_CAPACITY >= TileElectrolyzer.HEAVY_WATER_PER_CYCLE, "electrolyzer");
		check(TileReductionUnit.TANK_CAPACITY >= TileReductionUnit.HYDROGEN_PER_CYCLE && TileReductionUnit.TANK_CAPACITY >= TileReductionUnit.WATER_PER_CYCLE, "reduction");
		check(TileHydrofluorinator.TANK_CAPACITY >= TileHydrofluorinator.ACID_PER_CYCLE && TileHydrofluorinator.TANK_CAPACITY >= TileHydrofluorinator.DILUTE_PER_CYCLE, "hydrofluorinator");
		check(TileNeutralizer.TANK_CAPACITY >= TileNeutralizer.RESIDUE_PER_CYCLE && TileNeutralizer.TANK_CAPACITY >= TileNeutralizer.SLUDGE_PER_CYCLE, "neutralizer");
		check(TileDistiller.TANK_CAPACITY >= TileDistiller.WATER_PER_BATCH && TileDistiller.STEAM_CAPACITY >= TileDistiller.STEAM_PER_BATCH, "distiller");
		check(TileDownsCell.TANK_CAPACITY >= TileDownsCell.SODIUM_PER_BATCH && TileDownsCell.TANK_CAPACITY >= TileDownsCell.CHLORINE_PER_BATCH, "Downs cell");
		check(TileFluorinationUnit.TANK_CAPACITY >= TileFluorinationUnit.HEXAFLUORIDE_PER_CYCLE && TileFluorinationUnit.TANK_CAPACITY / 2 >= TileFluorinationUnit.HYDROGEN_PER_CYCLE, "fluorination");
		check(TileDeconversionUnit.UF6_CAPACITY >= TileDeconversionUnit.UF6_PER_CYCLE && TileDeconversionUnit.STEAM_CAPACITY >= TileDeconversionUnit.STEAM_PER_CYCLE + TileDeconversionUnit.STEAM_PER_CLEANING, "deconversion");
		check(TileReconversionUnit.TANK_CAPACITY >= TileReconversionUnit.UF6_PER_CYCLE, "reconversion");
		System.out.println("MachineSettingsTest OK");
	}
}
