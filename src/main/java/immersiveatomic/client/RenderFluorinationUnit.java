package immersiveatomic.client;

import java.util.HashMap;
import java.util.Map;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.TileFluorinationUnit;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

import static immersiveatomic.common.block.TileFluorinationUnit.*;

/**
 * The Fluorination Unit (23/12/2026), drawn by the master only.
 *   The cells: the electrodes that are in, their tips glowing in the bath while the cells work, the bubbles of the gases round them, more
 *   of them as the fluorine charge grows, and the bath's own light and haze.
 *   The desk's lamps: red stopped, yellow filling with fluorine, green working; the gauges while it has power.
 *   The flame zone's bands glow while the flame burns.
 */
public class RenderFluorinationUnit extends TileEntitySpecialRenderer<TileFluorinationUnit>
{
	static final String ANIM = "block/obj/fluorination_unit_anim", SHEET = "#fluorination_unit_sheet";
	static final GlowLayer GLOW = new GlowLayer("fluorination_unit", new String[]{"led_red", "led_yellow", "led_green", "gauges"}, RenderReductionUnit.GLOW.emissive).offsetPanelFaces();
	static final GlowLayer COPPER = new GlowLayer("fluorination_unit", new String[]{"heater"}, ImmutableMap.of(SHEET, "immersiveatomic:blocks/conversion_coil_heat"));
	static final Map<String, String> OWN = new HashMap<>();
	static
	{
		OWN.put(SHEET, null);
	}
	static final GlowLayer BATH = new GlowLayer("fluorination_unit", new String[]{"bath"}, OWN);
	static final float BATH_GLOW = .7F;
	static final IBakedModel[] ELECTRODE = new IBakedModel[ELECTRODES];

	/** In the Blockbench model's units: the bath's window opening round each electrode, the haze's three sheets, the bubbles round the electrode (to its side, depth). */
	private static final float BATH_LOW = 33.2F, BATH_TOP = 46.2F, BATH_HALF = 6, TIP = 37.2F, FRONT = -61.5F;
	private static final float[] HAZE_Z = {-57.3F, -61.8F, -65};
	private static final float[][] BUBBLES = {{-3, -60.5F}, {2.4F, -62.5F}, {-1, -63.5F}, {3.4F, -59.5F}, {-2.2F, -62.4F}, {.6F, -63.2F}, {-4.2F, -61.5F}, {4.3F, -61}, {1.6F, -64}};

	static void bake()
	{
		GLOW.bake();
		COPPER.bake();
		BATH.bake();
		java.util.Arrays.fill(ELECTRODE, null);
		try
		{
			JsonObject side = RenderPelletPress.json("models/" + ANIM + ".json");
			ImmutableMap.Builder<String, String> textures = ImmutableMap.builder();
			for(Map.Entry<String, JsonElement> e : side.getAsJsonObject("textures").entrySet())
				textures.put(e.getKey(), e.getValue().getAsString());
			net.minecraftforge.client.model.IModel model = RenderFilterPress.load(ANIM + ".obj", textures.build());
			for(int i = 0; i < ELECTRODES; i++)
				ELECTRODE[i] = RenderFilterPress.bakeGroup(model, "electrode_" + (i + 1));
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the fluorination unit's electrodes", e);
		}
	}

	@Override
	public void render(TileFluorinationUnit te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		if(!te.isMaster())
			return;
		BlockPos pos = te.getPos();
		IBlockState state = te.getWorld().getBlockState(pos).getActualState(te.getWorld(), pos);
		boolean working = te.clientState == STATE_RUNNING, charging = te.clientState == STATE_CHARGING,
				ready = te.clientCharge == 1 && (te.clientState == STATE_NO_INPUT || te.clientState == STATE_OUTPUT_FULL), mirrored = te.isMirrored();
		float charge = te.chargeLast + (te.chargeShown - te.chargeLast) * partialTicks, flame = te.flameLast + (te.flameShown - te.flameLast) * partialTicks;
		if(flame > 0)
			COPPER.renderFaded(RenderReductionUnit.COPPER_GLOW * flame, state, te.getFacing(), mirrored, x, y, z, true);
		if(charge > 0)
			BATH.renderFaded(BATH_GLOW * charge, state, te.getFacing(), mirrored, x, y, z, true);
		if(te.clientPowered)
			GLOW.render(state, te.getFacing(), mirrored, x, y, z, !working && !charging && !ready, charging || ready, working || ready, true);
		if(!ViewDistance.moving(x, y, z))
			return;

		// the light in front of the windows; the bath's own is added to it as the charge grows
		int light = te.getWorld().getCombinedLight(new BlockPos(te.modelPoint(FluorinationEffects.ELECTRODE_X[1], 40, -80)), 0), sky = light >> 16 & 0xFFFF, block = light & 0xFFFF;
		int lit = Math.round(block + (240 - block) * BATH_GLOW * charge);
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		GlStateManager.translate(0.5, 0, 0.5);
		GlStateManager.rotate(-RenderChemicalProcessor.turnDegrees(te.getFacing()), 0, 1, 0);
		GlStateManager.translate(-0.5, 0, -0.5);
		if(mirrored)
		{
			// the mirrored OBJs swap z for 1 - z
			GlStateManager.translate(0, 0, 1);
			GlStateManager.scale(1, 1, -1);
		}
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.shadeModel(GL11.GL_SMOOTH);
		GlStateManager.enableCull();
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.FRONT);
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		for(int e = 0; e < ELECTRODES; e++)
			if((te.clientElectrodes >> e & 1) != 0)
				ModelLists.drawShaded(state, ELECTRODE[e], light, null);
		if(mirrored)
			GlStateManager.cullFace(GlStateManager.CullFace.BACK);

		// the see-through things, from the back to the front
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lit, sky);
		GlStateManager.disableCull();
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		GlStateManager.disableAlpha();
		GlStateManager.depthMask(false);
		BufferBuilder b = Tessellator.getInstance().getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		double now = te.getWorld().getTotalWorldTime() % 24000 + partialTicks;
		haze(b, HAZE_Z[0]);
		for(int e = 0; e < ELECTRODES; e++)
			if((te.clientElectrodes >> e & 1) != 0 && (working || charging))
			{
				tip(b, (float)FluorinationEffects.ELECTRODE_X[e], charge);
				bubbles(b, (float)FluorinationEffects.ELECTRODE_X[e], charge, now + e * 37);
			}
		haze(b, HAZE_Z[1]);
		haze(b, HAZE_Z[2]);
		Tessellator.getInstance().draw();
		GlStateManager.depthMask(true);
		GlStateManager.enableAlpha();
		GlStateManager.disableBlend();
		GlStateManager.enableTexture2D();
		GlStateManager.enableCull();
		GlStateManager.shadeModel(GL11.GL_FLAT);
		RenderHelper.enableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/** A corner given in the model's units, in the master's block (the reference orientation). */
	private static void corner(BufferBuilder b, float x, float y, float z, int r, int g, int bl, int a)
	{
		b.pos((z + 24) / 16, (y - 64) / 16, (8 - x) / 16).color(r, g, bl, a).endVertex();
	}

	/** The bath's colour, a third as thick, in the three cells. */
	private static void haze(BufferBuilder b, float z)
	{
		for(double middle : FluorinationEffects.ELECTRODE_X)
		{
			float x = (float)middle;
			corner(b, x - BATH_HALF, BATH_LOW, z, 48, 129, 138, 96);
			corner(b, x + BATH_HALF, BATH_LOW, z, 48, 129, 138, 96);
			corner(b, x + BATH_HALF, BATH_TOP, z, 101, 193, 189, 96);
			corner(b, x - BATH_HALF, BATH_TOP, z, 101, 193, 189, 96);
		}
	}

	/** The electrode's end, orange at the tip and out half way up, a hair over its three sides in sight. */
	private static void tip(BufferBuilder b, float x, float charge)
	{
		int a = Math.round(60 + 130 * charge);
		float w = 2.05F, front = FRONT - .05F, back = -57.5F, top = TIP + 6.5F;
		float[][] sides = {{x - w, front, x + w, front}, {x - w, back, x - w, front}, {x + w, front, x + w, back}};
		for(float[] s : sides)
		{
			corner(b, s[0], TIP, s[1], 255, 140, 50, a);
			corner(b, s[2], TIP, s[3], 255, 140, 50, a);
			corner(b, s[2], top, s[3], 255, 170, 70, 0);
			corner(b, s[0], top, s[1], 255, 170, 70, 0);
		}
	}

	/** Bubbles 1 unit wide going up round the electrode by the world's clock, from three to all as the charge grows. */
	private static void bubbles(BufferBuilder b, float x, float charge, double now)
	{
		int count = Math.min(BUBBLES.length, 3 + (int)(charge * (BUBBLES.length - 3)));
		float path = BATH_TOP - BATH_LOW - 2;
		for(int i = 0; i < count; i++)
		{
			double speed = .16 + .05 * (i * 5 % 4), up = (now * speed + i * 4.7) % path;
			float low = BATH_LOW + .5F + (float)up, side = x + BUBBLES[i][0] - .5F + .4F * MathHelper.sin((float)(now * .11 + i * 2)), z = BUBBLES[i][1];
			int a = (int)(215 * Math.min(1, Math.min(up, path - up)));
			corner(b, side, low, z, 190, 240, 235, a);
			corner(b, side + 1, low, z, 190, 240, 235, a);
			corner(b, side + 1, low + 1, z, 190, 240, 235, a);
			corner(b, side, low + 1, z, 190, 240, 235, a);
		}
	}

	/** Its parts may be in sight while the master's chunk section is not. */
	@Override
	public boolean isGlobalRenderer(TileFluorinationUnit te)
	{
		return te.isMaster();
	}
}
