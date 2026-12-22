package immersiveatomic.client;

import java.util.Arrays;

import org.lwjgl.opengl.GL11;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import immersiveatomic.common.IAContent;
import immersiveatomic.common.block.TileMetalExtractor;
import immersiveatomic.common.item.ItemElectrode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;

/** Client-only scrap visuals, attached to the same model transforms as the comb and tray. */
final class MetalExtractorScrapEffects
{
	private static final float PIXEL = 1 / 16F;
	// Dark browns and mineral flecks sampled from mixed_metal_deposit.png.
	private static final int[] CRUST_COLOURS = {0x453C35, 0x554A40, 0x685A4D, 0x796858, 0x8B7764};
	private static final int COPPER_GRAIN = 0xC47840, PALE_GRAIN = 0xB4BAC0;
	private final float[][] bounds;
	private final float combY, trayY;
	private final RenderMetalExtractor.Motion carriage, comb, tray;

	MetalExtractorScrapEffects(JsonObject json, RenderMetalExtractor.Motion carriage,
			RenderMetalExtractor.Motion comb, RenderMetalExtractor.Motion tray)
	{
		this.carriage = carriage;
		this.comb = comb;
		this.tray = tray;
		combY = json.get("combY").getAsFloat();
		trayY = json.get("trayY").getAsFloat();
		JsonArray plates = json.getAsJsonArray("plates");
		bounds = new float[plates.size()][6];
		for(int i = 0; i < bounds.length; i++)
			for(int axis = 0; axis < bounds[i].length; axis++)
				bounds[i][axis] = plates.get(i).getAsJsonArray().get(axis).getAsFloat();
	}

	private float scraperHeight(float tick)
	{
		return combY + comb.translation(1, tick);
	}

	void renderCrust(int[] tiers, float growth, float tick, int light)
	{
		float lift = carriage.translation(1, tick);
		// Deposit only on the surfaces reached by the downward stroke.
		float cutTick = Math.max(tick, TileMetalExtractor.TRAY_IN);
		float ceiling = scraperHeight(cutTick) - carriage.translation(1, cutTick);
		float lightLevel = .35F + .65F * Math.max(light & 0xFFFF, light >> 16 & 0xFFFF) / 240F;
		GlStateManager.disableTexture2D();
		Tessellator tess = Tessellator.getInstance();
		BufferBuilder buf = tess.getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for(int i = 0; i < bounds.length; i++)
		{
			if(tiers[i] == 0)
				continue;
			float[] box = bounds[i];
			for(int side = 0; side < 2; side++)
				for(int row = 0; box[1] + (4 * row + 1) * PIXEL < Math.min(ceiling, box[4]); row++)
					for(int column = 0; box[0] + (4 * column + 1) * PIXEL < box[3]; column++)
					{
						int seed = (i * 137 + side * 53 + row * 41 + column * 89) ^ (row * column * 47);
						float threshold = (seed & 15) / 20F;
						if((seed >>> 4) % 5 >= 3 || growth <= threshold)
							continue;
						float x = box[0] + (4 * column + 1) * PIXEL;
						float y = box[1] + (4 * row + 1) * PIXEL;
						float x1 = Math.min(box[3] - PIXEL / 2, x + ((seed & 4) == 0 ? 2 : 3) * PIXEL);
						float y1 = Math.min(Math.min(ceiling, box[4] - PIXEL / 2), y + ((seed & 8) == 0 ? 2 : 3) * PIXEL);
						if(x1 <= x || y1 <= y)
							continue;
						float base = box[side == 0 ? 2 : 5];
						float depth = PIXEL * (.26F + (seed & 3) * .13F) * Math.min(1, (growth - threshold) * 4);
						float outer = base + (side == 0 ? -depth : depth);
						int colour = CRUST_COLOURS[(seed >>> 6) % CRUST_COLOURS.length];
						crustPatch(buf, x, y + lift, x1, y1 + lift, base, outer, colour, lightLevel);
						if(seed % 7 == 0 && x1 - x >= PIXEL && y1 - y >= PIXEL)
						{
							float grainX = (seed & 32) == 0 ? x : x1 - PIXEL;
							float grainY = (seed & 64) == 0 ? y : y1 - PIXEL;
							int grain = seed % 3 == 0 ? PALE_GRAIN : COPPER_GRAIN;
							patchFace(buf, grainX, grainY + lift, grainX + PIXEL, grainY + lift + PIXEL,
									outer + (side == 0 ? -.001F : .001F), grain, lightLevel * .74F);
						}
					}
		}
		tess.draw();
		GlStateManager.enableTexture2D();
	}

	private static void crustPatch(BufferBuilder buf, float x0, float y0, float x1, float y1, float inner, float outer, int colour, float shade)
	{
		patchFace(buf, x0, y0, x1, y1, outer, colour, shade);

		float rim = shade * 1.17F;
		vertex(buf, x0, y1, inner, colour, rim); vertex(buf, x0, y1, outer, colour, rim);
		vertex(buf, x1, y1, outer, colour, rim); vertex(buf, x1, y1, inner, colour, rim);

		rim = shade * .76F;
		vertex(buf, x0, y0, inner, colour, rim); vertex(buf, x0, y0, outer, colour, rim);
		vertex(buf, x0, y1, outer, colour, rim); vertex(buf, x0, y1, inner, colour, rim);
		vertex(buf, x1, y0, outer, colour, rim); vertex(buf, x1, y0, inner, colour, rim);
		vertex(buf, x1, y1, inner, colour, rim); vertex(buf, x1, y1, outer, colour, rim);
		vertex(buf, x0, y0, outer, colour, rim); vertex(buf, x0, y0, inner, colour, rim);
		vertex(buf, x1, y0, inner, colour, rim); vertex(buf, x1, y0, outer, colour, rim);
	}

	private static void patchFace(BufferBuilder buf, float x0, float y0, float x1, float y1, float z, int colour, float shade)
	{
		vertex(buf, x0, y0, z, colour, shade); vertex(buf, x1, y0, z, colour, shade);
		vertex(buf, x1, y1, z, colour, shade); vertex(buf, x0, y1, z, colour, shade);
	}

	private static void vertex(BufferBuilder buf, float x, float y, float z, int colour, float shade)
	{
		float light = shade / 255F;
		buf.pos(x, y, z).color((colour >> 16 & 255) * light, (colour >> 8 & 255) * light,
				(colour & 255) * light, 1F).endVertex();
	}

	/** Small metallic flecks at the active edge of the comb on each installed plate. */
	void renderFlecks(int[] tiers, float tick)
	{
		if(tick < TileMetalExtractor.TRAY_IN || tick >= TileMetalExtractor.CLEANED + 6)
			return;
		GlStateManager.disableTexture2D();
		Tessellator tess = Tessellator.getInstance();
		BufferBuilder buf = tess.getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for(int i = 0; i < bounds.length; i++)
		{
			if(tiers[i] == 0)
				continue;
			float[] box = bounds[i];
			for(int j = 0; j < 3; j++)
			{
				int offset = (i * 13 + j * 7) % 11;
				int stroke = (int)Math.floor((tick - TileMetalExtractor.TRAY_IN - offset) / 6F);
				int born = TileMetalExtractor.TRAY_IN + offset + stroke * 6;
				if(born < TileMetalExtractor.TRAY_IN || born >= TileMetalExtractor.CLEANED)
					continue;
				float age = tick - born;
				float size = PIXEL * (.34F - age * .035F);
				int seed = i * 29 + j * 47 + stroke * 17;
				float x = box[0] + (box[3] - box[0]) * (.1F + (seed % 23) / 29F);
				float y = scraperHeight(born) - .04F - age * age * .008F;
				float z = shedSide(box, .04F + age * .017F);
				int colour = CRUST_COLOURS[seed % CRUST_COLOURS.length];
				crustPatch(buf, x, y, x + size, y + size, z, z + size, colour, 1 - age * .07F);
			}
		}
		tess.draw();
		GlStateManager.enableTexture2D();
	}

	private static float shedSide(float[] box, float distance)
	{
		// The outer plate drops towards the inside of the tray's raised lip.
		return box[5] >= -.1F ? box[2] - distance : box[5] + distance;
	}

	private static ItemElectrode electrode(int tier)
	{
		switch(tier)
		{
			case 1: return IAContent.itemElectrodeSteel;
			case 2: return IAContent.itemElectrodeLeadSilver;
			case 3: return IAContent.itemElectrodeElectrum;
			default: return null;
		}
	}

	private int[] fragmentSlots(int[] tiers)
	{
		int[] slots = new int[8];
		int count = 0;
		float yield = 0;
		for(int i = 0; i < bounds.length; i++)
		{
			ItemElectrode plate = electrode(tiers[i]);
			if(plate != null)
			{
				slots[count++] = i;
				yield += plate.yield * TileMetalExtractor.DEPOSITS_PER_BATCH / TileMetalExtractor.PLATES;
			}
		}
		int total = Math.min(slots.length, Math.round(yield));
		for(int tier = 3; tier >= 2 && count < total; tier--)
			for(int i = 0; i < bounds.length && count < total; i++)
				if(tiers[i] == tier)
					slots[count++] = i;
		return Arrays.copyOf(slots, count);
	}

	void renderFragments(int[] tiers, float tick, boolean mirrored)
	{
		int[] slots = fragmentSlots(tiers);
		if(slots.length == 0)
			return;
		Arrays.sort(slots);
		float exitScale = Math.min(1, (TileMetalExtractor.TRAY_HOME - tick) / 4F);
		ItemStack deposit = new ItemStack(IAContent.itemMixedDeposit);
		float insertedX = tray.translation(0, TileMetalExtractor.TRAY_IN);
		float trayX = tray.translation(0, tick);
		float deck = trayY + tray.translation(1, tick) + .027F;
		GlStateManager.enableRescaleNormal();
		for(int i = 0; i < slots.length; i++)
		{
			// Spread the icons across the downward scrape. Their positions depend on
			// the cycle tick, so pausing or reloading never spawns duplicate items.
			float born = TileMetalExtractor.TRAY_IN + 2
					+ i * (TileMetalExtractor.CLEANED - TileMetalExtractor.TRAY_IN - 5F) / Math.max(1, slots.length - 1);
			if(tick < born)
				continue;
			float[] box = bounds[slots[i]];
			float launchY = Math.max(box[1] + carriage.translation(1, born) + .035F, scraperHeight(born) - .075F);
			float distance = launchY - deck;
			float elapsed = tick - born;
			float fallTicks = (float)Math.sqrt(Math.max(1, distance / .011F));
			float progress = Math.min(1, elapsed / fallTicks);
			// Use the full length of the tray at each yield, keeping the hole clear.
			int landing = Math.round(i * 7F / Math.max(1, slots.length - 1));
			float landingX = landing % 2 == 0 ? -.76F : -.18F;
			float landingZ = -2.62F + .75F * (landing / 2);
			float launchX = (box[0] + box[3]) * .5F;
			float launchZ = shedSide(box, .065F);
			float x = launchX + (landingX - launchX) * progress;
			float z = launchZ + (landingZ - launchZ) * progress;
			float y = launchY - distance * progress * progress;
			GlStateManager.pushMatrix();
			GlStateManager.translate(x + trayX - insertedX, y, z);
			if(mirrored)
				GlStateManager.scale(1, 1, -1);
			GlStateManager.rotate(23 + i * 37 + Math.min(elapsed, fallTicks) * 9, 0, 1, 0);
			GlStateManager.rotate(-90 * progress, 1, 0, 0);
			float size = (.33F + .165F * progress) * exitScale;
			GlStateManager.scale(size, size, size);
			Minecraft.getMinecraft().getRenderItem().renderItem(deposit, ItemCameraTransforms.TransformType.NONE);
			GlStateManager.popMatrix();
		}
		GlStateManager.disableRescaleNormal();
	}
}
