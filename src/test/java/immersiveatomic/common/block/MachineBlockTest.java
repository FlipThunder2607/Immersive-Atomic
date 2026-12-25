package immersiveatomic.common.block;

import java.util.TreeSet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.block.properties.IProperty;
import net.minecraft.init.Bootstrap;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Every machine block has exactly the properties its blockstate file names: one more or less and the model is missing in the game. */
public class MachineBlockTest
{
	public static void main(String[] args) throws Exception
	{
		Bootstrap.register();
		// a release forms none of line 3's machines; a development build, all
		for(immersiveatomic.common.multiblock.FuelLineStructure m : immersiveatomic.common.multiblock.FuelLineStructure.ALL)
			if(immersiveatomic.common.IARelease.forms(m) != (immersiveatomic.ImmersiveAtomic.VERSION.contains("-dev") || m == immersiveatomic.common.multiblock.FuelLineStructure.ACHESON))
				throw new AssertionError("line 3 in this build: " + m.kind());
		BlockMachine[] blocks = {new BlockChemicalProcessor(), new BlockMetalExtractor(), new BlockFilterPress(), new BlockChemicalSeparator(), new BlockPrecipitationUnit(),
				new BlockElectrolyzer(), new BlockHFKiln(), new BlockIndustrialDryer(), new BlockSulfuricAcidUnit(), new BlockDeconversionUnit(), new BlockEnrichmentUnit(), new BlockReductionUnit(), new BlockHydrofluorinator(), new BlockNeutralizer(), new BlockDownsCell(), new BlockDistiller(), new BlockFluorinationUnit()};
		for(BlockMachine b : blocks)
		{
			String name = b.getRegistryName().getPath();
			JsonObject variants;
			try(InputStreamReader in = new InputStreamReader(MachineBlockTest.class.getResourceAsStream("/assets/immersiveatomic/blockstates/" + name + ".json"), StandardCharsets.UTF_8))
			{
				variants = new JsonParser().parse(in).getAsJsonObject().getAsJsonObject("variants");
			}
			TreeSet<String> have = new TreeSet<>(), want = new TreeSet<>();
			if(b instanceof BlockEnrichmentUnit)   // one file per module count (ClientEvents)
				want.add(BlockEnrichmentUnit.MODULES.getName());
			for(IProperty<?> p : b.getDefaultState().getPropertyKeys())
				have.add(p.getName());
			for(java.util.Map.Entry<String, com.google.gson.JsonElement> e : variants.entrySet())
				if(e.getKey().contains("="))   // "facing=east,master=false"
					for(String pair : e.getKey().split(","))
						want.add(pair.substring(0, pair.indexOf('=')));
				else if(e.getValue().isJsonObject())   // Forge's "facing": {"east": ...}
					want.add(e.getKey());
			if(!have.equals(want))
				throw new AssertionError(name + " has " + have + ", its blockstate file " + want);
			if(!b.createTileEntity(null, b.getDefaultState()).getClass().getSimpleName().equals("Tile" + b.getClass().getSimpleName().substring(5)))
				throw new AssertionError(name + "'s tile");
		}
		System.out.println("MachineBlockTest OK");
	}
}
