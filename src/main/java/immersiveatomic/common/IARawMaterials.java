package immersiveatomic.common;

import java.util.ArrayList;
import java.util.List;

import blusunrize.immersiveengineering.api.crafting.ArcFurnaceRecipe;
import blusunrize.immersiveengineering.api.crafting.CrusherRecipe;
import blusunrize.immersiveengineering.api.crafting.MetalPressRecipe;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.BlockChromiteStairs;
import immersiveatomic.common.block.BlockIAOre;
import immersiveatomic.common.block.BlockSaltOre;
import immersiveatomic.common.block.BlockSheetmetalSlab;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

/**
 * The raw materials of line 3 (14/11/2026), in two scales (the user's rule):
 * - NORMAL, IE's way, for general use: ore -> IE's Crusher -> dust -> IE's Arc Furnace -> ingot (zirconium, ferroboron);
 * - NUCLEAR, for the mod's own things (above all the reactor): the dust through line 1's purification machines, into nuclear
 *   zirconium and hafnium (cladding, control rods) and boric acid and boron carbide. Line 1's machines take these recipes
 *   in the next step; here are the items, the fluids and IE's part (Arc Furnace, Crusher, Metal Press).
 * The mod's metals also get, as IE's: a plate (Metal Press or hammer), a storage block, a sheet metal block and its slab;
 * the depleted uranium too.
 * Amounts, times and energy are provisional (balancing later).
 */
public final class IARawMaterials
{
	/**
	 * A metal: ingot and nugget, and, unless it is a ferro-alloy, IE's family of plate, storage block, sheet metal block and sheet
	 * metal slab. The ferro-alloys (ferroboron, ferrochrome) are additives that go into other alloys, broken lumps out of the
	 * furnace: no plate nor blocks (the user, 15/11/2026). Names shared with other mods through the ore dictionary
	 * (NuclearCraft's ingotFerroboron / ingotZircaloy, GregTech's ingotStainlessSteel, everyone's ingotTin...).
	 */
	public enum Metal
	{
		ZIRCONIUM("zirconium", "Zirconium", true), ZIRCONIUM_NUCLEAR("zirconium_nuclear", "ZirconiumNuclear", true),
		ZIRCALOY("zircaloy", "Zircaloy", true), HAFNIUM("hafnium", "Hafnium", true), TIN("tin", "Tin", true),
		TUNGSTEN("tungsten", "Tungsten", true), TITANIUM("titanium", "Titanium", true),
		FERROBORON("ferroboron", "Ferroboron", false), FERROCHROME("ferrochrome", "Ferrochrome", false),
		STAINLESS_STEEL("stainless_steel", "StainlessSteel", true), BORATED_STEEL("borated_steel", "BoratedSteel", true),
		DEPLETED_URANIUM("depleted_uranium", "DepletedUranium", true);

		public final String id, ore;
		/** Has the plate and the blocks (false for the ferro-alloys). */
		public final boolean family;
		public Block storage, sheetmetal;
		public BlockSheetmetalSlab slab, slabDouble;
		public Item ingot, nugget, plate, storageItem, sheetmetalItem, slabItem;

		Metal(String id, String ore, boolean family)
		{
			this.id = id;
			this.ore = ore;
			this.family = family;
		}
	}

	public static Block zirconOreGranite, zirconOreSand, boraxOreTerracotta, boraxOreSand, tinOre, tungstenOre, chromiteOre, haliteOre, saltCrust;
	public static Item itemZirconOreGranite, itemZirconOreSand, itemBoraxOreTerracotta, itemBoraxOreSand, itemTinOre, itemTungstenOre, itemChromiteOre, itemHaliteOre, itemSaltCrust, itemSalt;
	/** Nine ingots each: IE's HOP graphite, and the nuclear graphite. */
	public static Block graphiteBlock, nuclearGraphiteBlock;
	public static Item itemGraphiteBlock, itemNuclearGraphiteBlock;
	public static Item itemTinDust, itemTungstenDust, itemTitaniumDust, itemChromiteDust;
	/** The Acheson Furnace's refractory: chromite dust, sand and clay, fired in a furnace; four bricks make the block. */
	public static Item itemRawChromiteBrick, itemChromiteBrick;
	public static Block chromiteBricks, chromiteBrickStairs, reinforcedChromiteBricks;
	public static BlockSheetmetalSlab chromiteBrickSlab, chromiteBrickSlabDouble, reinforcedChromiteBrickSlab, reinforcedChromiteBrickSlabDouble;
	public static Item itemChromiteBricks, itemChromiteBrickStairs, itemChromiteBrickSlab, itemReinforcedChromiteBricks, itemReinforcedChromiteBrickSlab;
	public static Item itemZirconDust, itemBoraxDust, itemZirconiumPrecipitate, itemHafniumPrecipitate, itemBoricAcid, itemBoronCarbide;
	public static Fluid fluidZirconiumSolution, fluidZirconiumSolutionPurified, fluidHafniumSolution, fluidBoricAcidSolution, fluidFluorosilicicAcid;

	private IARawMaterials()
	{
	}

	/** Called with the mod's fluids: the nuclear scale's solutions. */
	static Fluid[] fluids()
	{
		fluidZirconiumSolution = IAContent.fluid("zirconium_solution", 1150, 1200);
		fluidZirconiumSolutionPurified = IAContent.fluid("zirconium_solution_purified", 1080, 1100);
		fluidHafniumSolution = IAContent.fluid("hafnium_solution", 1100, 1100);
		fluidBoricAcidSolution = IAContent.fluid("boric_acid_solution", 1050, 1000);
		fluidFluorosilicicAcid = IAContent.fluid("fluorosilicic_acid", 1220, 1100);    // quartz dissolved in hydrofluoric acid (the silicon's chain)
		return new Fluid[]{fluidZirconiumSolution, fluidZirconiumSolutionPurified, fluidHafniumSolution, fluidBoricAcidSolution, fluidFluorosilicicAcid};
	}

	static Block metalBlock(String name)
	{
		return new immersiveatomic.common.block.BlockIAMetal(name);
	}

	static void blocks(RegistryEvent.Register<Block> event)
	{
		zirconOreGranite = new BlockIAOre("zircon_ore_granite", BlockIAOre.Ground.STONE);
		zirconOreSand = new BlockIAOre("zircon_ore_sand", BlockIAOre.Ground.SAND);
		boraxOreTerracotta = new BlockIAOre("borax_ore_terracotta", BlockIAOre.Ground.CLAY);
		boraxOreSand = new BlockIAOre("borax_ore_sand", BlockIAOre.Ground.SAND);
		tinOre = new BlockIAOre("tin_ore", BlockIAOre.Ground.STONE);
		tungstenOre = new BlockIAOre("tungsten_ore", BlockIAOre.Ground.STONE);
		chromiteOre = new BlockIAOre("chromite_ore", BlockIAOre.Ground.STONE);
		haliteOre = new BlockSaltOre("halite_ore", BlockIAOre.Ground.STONE);
		saltCrust = new BlockSaltOre("salt_crust", BlockIAOre.Ground.SAND);
		graphiteBlock = metalBlock("graphite_block");
		nuclearGraphiteBlock = metalBlock("nuclear_graphite_block");
		event.getRegistry().registerAll(zirconOreGranite, zirconOreSand, boraxOreTerracotta, boraxOreSand, tinOre, tungstenOre, chromiteOre, haliteOre, saltCrust, graphiteBlock, nuclearGraphiteBlock);
		// provisional hardness, near IE's blast brick
		chromiteBricks = brickBlock("chromite_bricks", 20f);
		chromiteBrickStairs = new BlockChromiteStairs(chromiteBricks.getDefaultState());
		reinforcedChromiteBricks = brickBlock("reinforced_chromite_bricks", 40f);
		chromiteBrickSlab = new BlockSheetmetalSlab.Half("chromite_brick_slab", Material.ROCK, SoundType.STONE);
		chromiteBrickSlabDouble = new BlockSheetmetalSlab.Double("chromite_brick_slab", Material.ROCK, SoundType.STONE);
		chromiteBrickSlabDouble.half = chromiteBrickSlab;
		reinforcedChromiteBrickSlab = new BlockSheetmetalSlab.Half("reinforced_chromite_brick_slab", Material.ROCK, SoundType.STONE);
		reinforcedChromiteBrickSlabDouble = new BlockSheetmetalSlab.Double("reinforced_chromite_brick_slab", Material.ROCK, SoundType.STONE);
		reinforcedChromiteBrickSlabDouble.half = reinforcedChromiteBrickSlab;
		event.getRegistry().registerAll(chromiteBricks, chromiteBrickStairs, chromiteBrickSlab, chromiteBrickSlabDouble,
				reinforcedChromiteBricks, reinforcedChromiteBrickSlab, reinforcedChromiteBrickSlabDouble);
		for(Metal m : Metal.values())
		{
			if(!m.family)
				continue;
			m.storage = metalBlock(m.id + "_block");
			m.sheetmetal = metalBlock(m.id + "_sheetmetal");
			m.slab = new BlockSheetmetalSlab.Half(m.id);
			m.slabDouble = new BlockSheetmetalSlab.Double(m.id);
			m.slabDouble.half = m.slab;
			event.getRegistry().registerAll(m.storage, m.sheetmetal, m.slab, m.slabDouble);
		}
	}

	static Block brickBlock(String name, float resistance)
	{
		Block b = new Block(Material.ROCK).setHardness(3f).setResistance(resistance).setRegistryName(ImmersiveAtomic.MODID, name)
				.setTranslationKey(ImmersiveAtomic.MODID + "." + name).setCreativeTab(IAContent.TAB);
		b.setHarvestLevel("pickaxe", 1);
		return b;
	}

	static Item slab(RegistryEvent.Register<Item> event, BlockSheetmetalSlab half, BlockSheetmetalSlab full)
	{
		Item i = new ItemSlab(half, half, full).setRegistryName(half.getRegistryName());
		event.getRegistry().register(i);
		return i;
	}

	static Item block(RegistryEvent.Register<Item> event, Block b)
	{
		Item i = new ItemBlock(b).setRegistryName(b.getRegistryName());
		event.getRegistry().register(i);
		return i;
	}

	// Registered by kind, in IE's order (the user, 14/11: 'organize os itens, pos, escorias, blocos, chapas... igual no IE'):
	// IAContent.registerItems calls these between its own groups, so JEI's list and the creative tab follow kinds

	static void ores(RegistryEvent.Register<Item> event)
	{
		itemZirconOreGranite = block(event, zirconOreGranite);
		itemZirconOreSand = block(event, zirconOreSand);
		itemBoraxOreTerracotta = block(event, boraxOreTerracotta);
		itemBoraxOreSand = block(event, boraxOreSand);
		itemTinOre = block(event, tinOre);
		itemTungstenOre = block(event, tungstenOre);
		itemChromiteOre = block(event, chromiteOre);
		itemHaliteOre = block(event, haliteOre);
		itemSaltCrust = block(event, saltCrust);
	}

	/** The storage blocks, then the sheet metal blocks, then their slabs, as IE's. */
	static void metalBlocks(RegistryEvent.Register<Item> event)
	{
		for(Metal m : Metal.values())
			if(m.family)
				m.storageItem = block(event, m.storage);
		itemGraphiteBlock = block(event, graphiteBlock);
		itemNuclearGraphiteBlock = block(event, nuclearGraphiteBlock);
		for(Metal m : Metal.values())
			if(m.family)
				m.sheetmetalItem = block(event, m.sheetmetal);
		for(Metal m : Metal.values())
		{
			if(!m.family)
				continue;
			m.slabItem = new ItemSlab(m.slab, m.slab, m.slabDouble).setRegistryName(m.slab.getRegistryName());
			event.getRegistry().register(m.slabItem);
		}
	}

	static void buildingBlocks(RegistryEvent.Register<Item> event)
	{
		itemChromiteBricks = block(event, chromiteBricks);
		itemChromiteBrickStairs = block(event, chromiteBrickStairs);
		itemChromiteBrickSlab = slab(event, chromiteBrickSlab, chromiteBrickSlabDouble);
		itemReinforcedChromiteBricks = block(event, reinforcedChromiteBricks);
		itemReinforcedChromiteBrickSlab = slab(event, reinforcedChromiteBrickSlab, reinforcedChromiteBrickSlabDouble);
	}

	/** After the depleted uranium ingot exists (its family reuses it). */
	static void ingots(RegistryEvent.Register<Item> event)
	{
		for(Metal m : Metal.values())
			m.ingot = m == Metal.DEPLETED_URANIUM ? IAContent.itemDepletedUraniumIngot : IAContent.item(event, m.id + "_ingot");
	}

	/** The nuggets, after the ingots as IE's. */
	static void nuggets(RegistryEvent.Register<Item> event)
	{
		for(Metal m : Metal.values())
			m.nugget = IAContent.item(event, m.id + "_nugget");
	}

	static void plates(RegistryEvent.Register<Item> event)
	{
		for(Metal m : Metal.values())
			if(m.family)
				m.plate = IAContent.item(event, m.id + "_plate");
	}

	static void dusts(RegistryEvent.Register<Item> event)
	{
		itemZirconDust = IAContent.item(event, "zircon_dust");
		itemBoraxDust = IAContent.item(event, "borax_dust");
		itemTinDust = IAContent.item(event, "tin_dust");
		itemTungstenDust = IAContent.item(event, "tungsten_dust");
		itemTitaniumDust = IAContent.item(event, "titanium_dust");
		itemChromiteDust = IAContent.item(event, "chromite_dust");
		itemSalt = IAContent.item(event, "salt");
		itemRawChromiteBrick = IAContent.item(event, "raw_chromite_brick");
		itemChromiteBrick = IAContent.item(event, "chromite_brick");
		itemBoricAcid = IAContent.item(event, "boric_acid");
		itemBoronCarbide = IAContent.item(event, "boron_carbide");
	}

	static void precipitates(RegistryEvent.Register<Item> event)
	{
		itemZirconiumPrecipitate = IAContent.item(event, "zirconium_precipitate");
		itemHafniumPrecipitate = IAContent.item(event, "hafnium_precipitate");
	}

	public static Item[] oreItems()
	{
		return new Item[]{itemZirconOreGranite, itemZirconOreSand, itemBoraxOreTerracotta, itemBoraxOreSand, itemTinOre, itemTungstenOre, itemChromiteOre, itemHaliteOre, itemSaltCrust};
	}

	public static Item[] metalBlockItems()
	{
		List<Item> l = new ArrayList<>();
		for(Metal m : Metal.values())
			if(m.family)
				l.add(m.storageItem);
		l.add(itemGraphiteBlock);
		l.add(itemNuclearGraphiteBlock);
		for(Metal m : Metal.values())
			if(m.family)
				l.add(m.sheetmetalItem);
		for(Metal m : Metal.values())
			if(m.family)
				l.add(m.slabItem);
		return l.toArray(new Item[0]);
	}

	public static Item[] ingotItems()
	{
		List<Item> l = new ArrayList<>();
		for(Metal m : Metal.values())
			l.add(m.ingot);
		return l.toArray(new Item[0]);
	}

	public static Item[] nuggetItems()
	{
		List<Item> l = new ArrayList<>();
		for(Metal m : Metal.values())
			l.add(m.nugget);
		return l.toArray(new Item[0]);
	}

	public static Item[] plateItems()
	{
		List<Item> l = new ArrayList<>();
		for(Metal m : Metal.values())
			if(m.family)
				l.add(m.plate);
		return l.toArray(new Item[0]);
	}

	public static Item[] dustItems()
	{
		return new Item[]{itemZirconDust, itemBoraxDust, itemTinDust, itemTungstenDust, itemTitaniumDust, itemChromiteDust, itemSalt, itemBoricAcid, itemBoronCarbide};
	}

	public static Item[] chromiteBrickItems()
	{
		return new Item[]{itemRawChromiteBrick, itemChromiteBrick, itemChromiteBricks, itemChromiteBrickStairs, itemChromiteBrickSlab,
				itemReinforcedChromiteBricks, itemReinforcedChromiteBrickSlab};
	}

	public static Item[] precipitateItems()
	{
		return new Item[]{itemZirconiumPrecipitate, itemHafniumPrecipitate};
	}

	/** All of them (models, hazards). */
	static Item[] creativeGroup()
	{
		List<Item> l = new ArrayList<>();
		for(Item[] g : new Item[][]{oreItems(), metalBlockItems(), ingotItems(), nuggetItems(), plateItems(), dustItems(), chromiteBrickItems(), precipitateItems()})
			l.addAll(java.util.Arrays.asList(g));
		return l.toArray(new Item[0]);
	}

	/** Every item with a plain inventory model (ClientEvents); the depleted uranium ingot has its own already. */
	public static Item[] modelItems()
	{
		List<Item> l = new ArrayList<>();
		for(Item i : creativeGroup())
			if(i != IAContent.itemDepletedUraniumIngot)
				l.add(i);
		l.addAll(java.util.Arrays.asList(IAFuel.items()));
		l.addAll(java.util.Arrays.asList(IAAssembly.items()));
		return l.toArray(new Item[0]);
	}

	/** The items with a JEI page of their own. */
	public static Item[] infoItems()
	{
		return new Item[]{itemZirconOreGranite, itemZirconOreSand, itemZirconDust, itemBoraxOreTerracotta, itemBoraxOreSand, itemBoraxDust,
				Metal.ZIRCONIUM.ingot, Metal.ZIRCONIUM_NUCLEAR.ingot, Metal.HAFNIUM.ingot, Metal.FERROBORON.ingot,
				itemZirconiumPrecipitate, itemHafniumPrecipitate, itemBoricAcid, itemBoronCarbide,
				itemHaliteOre, itemSaltCrust, itemSalt, itemTinOre, itemTinDust, itemTungstenOre, itemTungstenDust, itemTitaniumDust, itemChromiteOre, itemChromiteDust, itemRawChromiteBrick, itemChromiteBrick, itemChromiteBricks, itemReinforcedChromiteBricks, Metal.TIN.ingot, Metal.TUNGSTEN.ingot, Metal.TITANIUM.ingot, Metal.FERROCHROME.ingot, Metal.STAINLESS_STEEL.ingot,
				Metal.BORATED_STEEL.ingot, Metal.ZIRCALOY.ingot,
				IAFuel.itemEnrichedUraniumDioxide, IAFuel.itemPowderDrum, IAFuel.itemEnrichedPowderDrum, IAFuel.itemGreenPellet, IAFuel.itemSinteredPellet, IAFuel.itemZircaloyTube, IAFuel.itemFuelRod,
				IAFuel.itemFuelElement, IAFuel.itemMoldTube, IAFuel.itemHafniumControlRod};
	}

	// provisional amounts (balancing later)
	public static final int ORE_DUST = 2, HALITE_SALT = 4, CRUSH_ENERGY = 4000, ARC_TICKS = 100, ARC_ENERGY = 512, PRESS_ENERGY = 2400;
	/** Arc Furnace alloys: steel ingots per batch (stainless, borated: + 1 ferro-alloy), nuclear zirconium per Zircaloy batch. */
	public static final int STEEL_PER_ALLOY = 3, ALLOY_OUT = 4, ZIRCONIUM_PER_ZIRCALOY = 6, ZIRCALOY_OUT = 8;

	/**
	 * Recipes for other mods' ores, added only when some mod has them (in postInit, once every mod has registered its ore
	 * names): GregTech's cassiterite ore crushes into our tin dust. The recipe check found it matching nothing without them.
	 */
	public static void lateRecipes()
	{
		if(!OreDictionary.getOres("oreCassiterite", false).isEmpty())
			CrusherRecipe.addRecipe(new ItemStack(itemTinDust, ORE_DUST), "oreCassiterite", CRUSH_ENERGY);
		if(!OreDictionary.getOres("ingotChrome", false).isEmpty())
			chromeAlloys("ingotChrome");
		IARecipes.limestone();
	}

	/** Stainless steel and Zircaloy with this chromium. */
	private static void chromeAlloys(String cr)
	{
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.STAINLESS_STEEL.ingot, ALLOY_OUT), new blusunrize.immersiveengineering.api.crafting.IngredientStack("ingotSteel", STEEL_PER_ALLOY),
				ItemStack.EMPTY, ARC_TICKS * 2, ARC_ENERGY, cr);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.ZIRCALOY.ingot, ZIRCALOY_OUT),
				new blusunrize.immersiveengineering.api.crafting.IngredientStack("ingotZirconiumNuclear", ZIRCONIUM_PER_ZIRCALOY), ItemStack.EMPTY,
				ARC_TICKS * 2, ARC_ENERGY, "ingotTin", cr);
	}

	static void recipes()
	{
		// ore dictionary: shared with other mods (their zirconium, hafnium, boron... work in our machines and the other way)
		OreDictionary.registerOre("oreZircon", zirconOreGranite);
		OreDictionary.registerOre("oreZircon", zirconOreSand);
		OreDictionary.registerOre("oreBorax", boraxOreTerracotta);
		OreDictionary.registerOre("oreBorax", boraxOreSand);
		OreDictionary.registerOre("dustZircon", itemZirconDust);
		OreDictionary.registerOre("dustBorax", itemBoraxDust);
		OreDictionary.registerOre("dustBoricAcid", itemBoricAcid);
		OreDictionary.registerOre("dustBoronCarbide", itemBoronCarbide);
		OreDictionary.registerOre("ingotNuclearGraphite", IAContent.itemNuclearGraphite);
		OreDictionary.registerOre("oreTin", tinOre);
		OreDictionary.registerOre("oreTungsten", tungstenOre);
		OreDictionary.registerOre("oreChromite", chromiteOre);
		OreDictionary.registerOre("oreSalt", haliteOre);
		OreDictionary.registerOre("dustSalt", itemSalt);
		OreDictionary.registerOre("blockGraphite", graphiteBlock);
		OreDictionary.registerOre("blockNuclearGraphite", nuclearGraphiteBlock);
		OreDictionary.registerOre("dustTin", itemTinDust);
		OreDictionary.registerOre("dustTungsten", itemTungstenDust);
		OreDictionary.registerOre("dustTitanium", itemTitaniumDust);
		OreDictionary.registerOre("dustChromite", itemChromiteDust);
		for(Metal m : Metal.values())
		{
			if(m != Metal.DEPLETED_URANIUM)
				OreDictionary.registerOre("ingot" + m.ore, m.ingot);
			OreDictionary.registerOre("nugget" + m.ore, m.nugget);
			if(!m.family)
				continue;
			OreDictionary.registerOre("plate" + m.ore, m.plate);
			OreDictionary.registerOre("block" + m.ore, m.storage);
			OreDictionary.registerOre("blockSheetmetal" + m.ore, m.sheetmetal);
			OreDictionary.registerOre("slabSheetmetal" + m.ore, m.slab);
			// IE's Metal Press, the plate mould
			MetalPressRecipe.addRecipe(new ItemStack(m.plate), "ingot" + m.ore,
					new ItemStack(blusunrize.immersiveengineering.common.IEContent.itemMold, 1, 0), PRESS_ENERGY);
		}
		// IE's Crusher: two dusts per ore, as its own metal ores
		// the rutile that comes with the zircon, as in the heavy mineral sands: the only source of titanium (the user, 27/11/2026)
		CrusherRecipe zircon = CrusherRecipe.addRecipe(new ItemStack(itemZirconDust, ORE_DUST), "oreZircon", CRUSH_ENERGY);
		if(IAConfig.ores.zircon.titaniumChance > 0)
			zircon.addToSecondaryOutput(new ItemStack(itemTitaniumDust), (float)IAConfig.ores.zircon.titaniumChance);
		CrusherRecipe.addRecipe(new ItemStack(itemBoraxDust, ORE_DUST), "oreBorax", CRUSH_ENERGY);
		CrusherRecipe.addRecipe(new ItemStack(itemTinDust, ORE_DUST), "oreTin", CRUSH_ENERGY);
		CrusherRecipe.addRecipe(new ItemStack(itemChromiteDust, ORE_DUST), "oreChromite", CRUSH_ENERGY);
		CrusherRecipe.addRecipe(new ItemStack(itemSalt, HALITE_SALT), "oreSalt", CRUSH_ENERGY);
		CrusherRecipe.addRecipe(new ItemStack(itemTinDust), "ingotTin", CRUSH_ENERGY / 2);
		CrusherRecipe.addRecipe(new ItemStack(itemTungstenDust, ORE_DUST), "oreTungsten", CRUSH_ENERGY);
		CrusherRecipe.addRecipe(new ItemStack(itemTungstenDust), "ingotTungsten", CRUSH_ENERGY / 2);
		CrusherRecipe.addRecipe(new ItemStack(itemTitaniumDust), "ingotTitanium", CRUSH_ENERGY / 2);
		// IE's Arc Furnace. Normal scale: the zircon to common zirconium (hafnium left in it), as IE's ores and dusts;
		// the borax with iron and coke to ferroboron (the alloy the steel industry adds boron with)
		ItemStack slag = new ItemStack(blusunrize.immersiveengineering.common.IEContent.itemMaterial, 1, IARecipes.SLAG_META);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.ZIRCONIUM.ingot, 2), "oreZircon", slag, ARC_TICKS * 2, ARC_ENERGY);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.ZIRCONIUM.ingot), "dustZircon", ItemStack.EMPTY, ARC_TICKS, ARC_ENERGY);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.FERROBORON.ingot), "dustBorax", slag, ARC_TICKS, ARC_ENERGY, "ingotIron", "dustCoke");
		GameRegistry.addSmelting(itemRawChromiteBrick, new ItemStack(itemChromiteBrick), .3F);
		// tin as IE's metals; chromite reduced with coke into ferrochrome (the chromite brings its own iron)
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.TIN.ingot, 2), "oreTin", slag, ARC_TICKS * 2, ARC_ENERGY);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.TIN.ingot), "dustTin", ItemStack.EMPTY, ARC_TICKS, ARC_ENERGY);
		// tungsten and titanium only in the normal scale: none of their uses asks for a purified one (the user, 27/11/2026)
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.TUNGSTEN.ingot, 2), "oreTungsten", slag, ARC_TICKS * 2, ARC_ENERGY);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.TUNGSTEN.ingot), "dustTungsten", ItemStack.EMPTY, ARC_TICKS, ARC_ENERGY);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.TITANIUM.ingot), "dustTitanium", ItemStack.EMPTY, ARC_TICKS, ARC_ENERGY);
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.FERROCHROME.ingot), "dustChromite", slag, ARC_TICKS, ARC_ENERGY, "dustCoke");
		// the alloys (15/11/2026): steel + a ferro-alloy into stainless or borated steel; nuclear zirconium + tin + ferrochrome into
		// Zircaloy-4. GregTech's pure chrome is taken in place of the ferrochrome
		// (the pure chrome only when a mod has it: an empty ingredient showed in JEI as a Zircaloy without chromium, the user 15/11)
		chromeAlloys("ingotFerrochrome");
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.BORATED_STEEL.ingot, ALLOY_OUT), new blusunrize.immersiveengineering.api.crafting.IngredientStack("ingotSteel", STEEL_PER_ALLOY),
				ItemStack.EMPTY, ARC_TICKS * 2, ARC_ENERGY, "ingotFerroboron");
		// Nuclear scale: the precipitates (from line 1's Precipitation Unit) reduced with coke (boron carbide is the Acheson Furnace's)
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.ZIRCONIUM_NUCLEAR.ingot), new ItemStack(itemZirconiumPrecipitate), ItemStack.EMPTY, ARC_TICKS, ARC_ENERGY, "dustCoke");
		ArcFurnaceRecipe.addRecipe(new ItemStack(Metal.HAFNIUM.ingot), new ItemStack(itemHafniumPrecipitate), ItemStack.EMPTY, ARC_TICKS, ARC_ENERGY, "dustCoke");
		// the Overworld and IE's Excavator
		GameRegistry.registerWorldGenerator(new immersiveatomic.common.world.WorldGenRawMaterials(), 0);
		// zircon with the heavy minerals it is mined with (iron oxides) and quartz; borax with the gypsum of the same dry lakes;
		// cassiterite with the quartz and iron of its granite veins, wolframite with the cassiterite and quartz of the same veins; chromite with the iron and nickel of the deep rocks
		excavatorVein("Zircon", IAConfig.ores.zircon.excavator, new String[]{"oreZircon", "oreIron", "gemQuartz"}, new float[]{.65F, .25F, .1F});
		excavatorVein("Borax", IAConfig.ores.borax.excavator, new String[]{"oreBorax", "dustGypsum"}, new float[]{.8F, .2F});
		excavatorVein("Cassiterite", IAConfig.ores.tin.excavator, new String[]{"oreTin", "oreIron", "gemQuartz"}, new float[]{.7F, .2F, .1F});
		excavatorVein("Wolframite", IAConfig.ores.tungsten.excavator, new String[]{"oreTungsten", "oreTin", "gemQuartz"}, new float[]{.6F, .2F, .2F});
		excavatorVein("Chromite", IAConfig.ores.chromite.excavator, new String[]{"oreChromite", "oreIron", "oreNickel"}, new float[]{.6F, .25F, .15F});
		excavatorVein("Halite", IAConfig.ores.salt.excavator, new String[]{"oreSalt", "dustGypsum"}, new float[]{.85F, .15F});
		IAFuel.recipes();
	}

	/** A mineral vein for IE's Excavator, if the config (ores.<mineral>.excavator) keeps it. */
	private static void excavatorVein(String name, IAConfig.Excavator c, String[] ores, float[] chances)
	{
		if(c.enabled)
			blusunrize.immersiveengineering.api.tool.ExcavatorHandler.addMineral(name, c.weight, (float)c.failChance, ores, chances);
	}
}
