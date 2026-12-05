package immersiveatomic.client;

import java.util.ArrayList;
import java.util.List;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.block.ConduitWires;
import immersiveatomic.common.wire.ConduitRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.pipeline.UnpackedBakedQuad;

/**
 * The wires laid in a conduit, as baked quads (ConduitBakedModel puts them in the chunk with the tray). Each lies in its lane: a wire running east-west is offset along z, one running north-south along x, one
 * running up or down along both, by the same amount, so all three meet at one point. Lane 0 is south and east, and the wires keep their sides through every turn and crossing (the user, 06/11/2026). That
 * makes them cross each other there: in a block where wires run both ways, the east-west ones climb over the others across the tray and come back down to the bed at its edge. Data cables fill a lane, the
 * power wire four, so a full conduit has no gaps. A data cable that changes lanes in a block crosses over everything, one level higher.
 * Same shapes as the special renderer they replace; the shading of each face now comes from the chunk's own lighting (top 1, bottom 0.5, north/south 0.8, east/west 0.6, as before), plus smooth light.
 */
final class ConduitWireGeometry
{
	private static final float PX = 1 / 16f;
	/** Half the height of a wire, and half the width of a data cable and of the power wire. */
	private static final float HALF = 0.5f * PX, HALF_DATA = 0.48f * PX, HALF_POWER = 1.96f * PX;
	/** Middle of a wire lying on the tray's bed, and of one climbing over the others. */
	private static final float LOW = 6 * PX + HALF, HIGH = LOW + PX, TOP = HIGH + PX;
	/** The middle of lane 0, the middle of the power wire, and where the lanes begin and end across the tray. */
	private static final float FIRST_LANE = 11.5f * PX, POWER_MIDDLE = 10 * PX, TRAY_START = 4 * PX, TRAY_END = 12 * PX;

	private ConduitWireGeometry()
	{
	}

	static List<BakedQuad> bake(ConduitWires wires)
	{
		List<BakedQuad> out = new ArrayList<>();
		if(wires.isEmpty())
			return out;
		TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
		TextureAtlasSprite power = atlas.getAtlasSprite(ImmersiveAtomic.MODID + ":blocks/computers/cabo_energia"), data = atlas.getAtlasSprite(ImmersiveAtomic.MODID + ":blocks/computers/cabo_dados");
		boolean eastWest = false, northSouth = false;
		int lanes = 0;    // Branches of the power wire are one wire
		for(int i = 0; i < wires.size(); i++)
		{
			lanes |= 1 << wires.laneA(i) | 1 << wires.laneB(i);
			EnumFacing.Axis a = EnumFacing.byIndex(wires.sideA(i)).getAxis(), b = EnumFacing.byIndex(wires.sideB(i)).getAxis();
			eastWest |= a == EnumFacing.Axis.X || b == EnumFacing.Axis.X;
			northSouth |= a == EnumFacing.Axis.Z || b == EnumFacing.Axis.Z;
		}
		boolean crossing = Integer.bitCount(lanes) > 1 && eastWest && northSouth;
		for(int i = 0; i < wires.size(); i++)
		{
			boolean isPower = wires.kind(i) == ConduitRules.POWER;
			TextureAtlasSprite sprite = isPower ? power : data;
			int laneA = wires.laneA(i), laneB = wires.laneB(i);
			EnumFacing sideA = EnumFacing.byIndex(wires.sideA(i)), sideB = EnumFacing.byIndex(wires.sideB(i));
			float acrossA = isPower ? POWER_MIDDLE : FIRST_LANE - laneA * PX, acrossB = isPower ? POWER_MIDDLE : FIRST_LANE - laneB * PX, half = isPower ? HALF_POWER : HALF_DATA;
			boolean a = sideA.getAxis() == EnumFacing.Axis.X, b = sideB.getAxis() == EnumFacing.Axis.X;
			arm(out, sprite, acrossA, half, sideA, crossing);
			arm(out, sprite, acrossB, half, sideB, crossing);
			if(laneA != laneB)
			{
				float low = Math.min(acrossA, acrossB), high = Math.max(acrossA, acrossB);
				box(out, sprite, acrossA - half, LOW - HALF, acrossA - half, acrossA + half, TOP + HALF, acrossA + half);
				box(out, sprite, acrossB - half, LOW - HALF, acrossB - half, acrossB + half, TOP + HALF, acrossB + half);
				box(out, sprite, acrossA - half, TOP - HALF, low - half, acrossA + half, TOP + HALF, high + half);
				box(out, sprite, low - half, TOP - HALF, acrossB - half, high + half, TOP + HALF, acrossB + half);
				continue;
			}
			float across = acrossA;
			// A wire turning off the east-west run comes down at the meeting point
			if(crossing && a != b)
				box(out, sprite, across - half, LOW - HALF, across - half, across + half, HIGH + HALF, across + half);
		}
		return out;
	}

	/** The wire from the meeting point out to the edge of the block on that side. */
	private static void arm(List<BakedQuad> out, TextureAtlasSprite s, float across, float half, EnumFacing side, boolean crossing)
	{
		float lo = across - half, hi = across + half;
		if(crossing && side.getAxis() == EnumFacing.Axis.X)
		{
			boolean west = side == EnumFacing.WEST;
			float edge = west ? TRAY_START : TRAY_END;
			// On the bed from the edge of the block to the tray, up, and over the wires to the meeting point
			box(out, s, west ? 0 : edge, LOW - HALF, lo, west ? edge : 1, LOW + HALF, hi);
			box(out, s, edge - HALF, LOW - HALF, lo, edge + HALF, HIGH + HALF, hi);
			box(out, s, west ? edge : lo, HIGH - HALF, lo, west ? hi : edge, HIGH + HALF, hi);
			return;
		}
		float x0 = lo, x1 = hi, y0 = LOW - HALF, y1 = LOW + HALF, z0 = lo, z1 = hi;
		switch(side)
		{
			case DOWN: y0 = 0; break;
			case UP: y1 = 1; break;
			case NORTH: z0 = 0; break;
			case SOUTH: z1 = 1; break;
			case WEST: x0 = 0; break;
			default: x1 = 1; break;
		}
		box(out, s, x0, y0, z0, x1, y1, z1);
	}

	/** A box, its six faces in the same corner order as the special renderer drew them. */
	private static void box(List<BakedQuad> out, TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1)
	{
		float u0 = s.getInterpolatedU(6), u1 = s.getInterpolatedU(10), v0 = s.getInterpolatedV(6), v1 = s.getInterpolatedV(10);
		out.add(quad(s, EnumFacing.UP, u0, u1, v0, v1, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0));
		out.add(quad(s, EnumFacing.DOWN, u0, u1, v0, v1, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1));
		out.add(quad(s, EnumFacing.NORTH, u0, u1, v0, v1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0));
		out.add(quad(s, EnumFacing.SOUTH, u0, u1, v0, v1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1));
		out.add(quad(s, EnumFacing.WEST, u0, u1, v0, v1, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1));
		out.add(quad(s, EnumFacing.EAST, u0, u1, v0, v1, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0));
	}

	private static BakedQuad quad(TextureAtlasSprite s, EnumFacing face, float u0, float u1, float v0, float v1, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
			float dx, float dy, float dz)
	{
		VertexFormat format = DefaultVertexFormats.ITEM;
		UnpackedBakedQuad.Builder builder = new UnpackedBakedQuad.Builder(format);
		builder.setTexture(s);
		builder.setQuadOrientation(face);
		builder.setApplyDiffuseLighting(true);
		vertex(builder, format, face, ax, ay, az, u0, v0);
		vertex(builder, format, face, bx, by, bz, u0, v1);
		vertex(builder, format, face, cx, cy, cz, u1, v1);
		vertex(builder, format, face, dx, dy, dz, u1, v0);
		return builder.build();
	}

	private static void vertex(UnpackedBakedQuad.Builder builder, VertexFormat format, EnumFacing face, float x, float y, float z, float u, float v)
	{
		for(int e = 0; e < format.getElementCount(); e++)
		{
			VertexFormatElement element = format.getElement(e);
			switch(element.getUsage())
			{
				case POSITION: builder.put(e, x, y, z, 1); break;
				case COLOR: builder.put(e, 1, 1, 1, 1); break;
				case UV: builder.put(e, element.getIndex() == 0 ? u : 0, element.getIndex() == 0 ? v : 0, 0, 1); break;
				case NORMAL: builder.put(e, face.getXOffset(), face.getYOffset(), face.getZOffset(), 0); break;
				default: builder.put(e); break;
			}
		}
	}
}
