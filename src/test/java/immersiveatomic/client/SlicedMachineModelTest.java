package immersiveatomic.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/** A long quad is cut at the blocks' sides: same surface, same texture, every piece in its own block. */
public class SlicedMachineModelTest
{
	public static void main(String[] args)
	{
		// facing south, x -2.25 to 3.5, y 0.2 to 0.6 at the left and 0.1 to 0.7 at the right; u follows x, v follows y
		float[][] corners = {{-2.25F, .2F, .5F}, {3.5F, .1F, .5F}, {3.5F, .7F, .5F}, {-2.25F, .6F, .5F}};
		List<BakedQuad> pieces = SlicedMachineModel.cut(quad(corners));
		Set<BlockPos> cells = new HashSet<>();
		double area = 0;
		for(BakedQuad q : pieces)
		{
			float[][] p = new float[4][];
			for(int v = 0; v < 4; v++)
			{
				int[] d = q.getVertexData();
				p[v] = new float[]{Float.intBitsToFloat(d[v * 7]), Float.intBitsToFloat(d[v * 7 + 1])};
				check(Math.abs(Float.intBitsToFloat(d[v * 7 + 4]) - p[v][0] / 8) < 1e-5 && Math.abs(Float.intBitsToFloat(d[v * 7 + 5]) - p[v][1] / 8) < 1e-5, "texture");
			}
			BlockPos cell = SlicedMachineModel.cell(q);
			for(float[] c : p)
				check(c[0] >= cell.getX() - SlicedMachineModel.REACH - 1e-5 && c[0] <= cell.getX() + 1 + SlicedMachineModel.REACH + 1e-5, "stays in its block");
			double a = 0;
			for(int v = 0; v < 4; v++)
				a += p[v][0] * p[(v + 1) % 4][1] - p[(v + 1) % 4][0] * p[v][1];
			check(a > 0, "same side out");
			area += a / 2;
			check(cells.add(cell), "one piece per block");
		}
		check(pieces.size() == 5 && Math.abs(area - 5.75 * .5) < 1e-4, pieces.size() + " pieces, area " + area);
		check(SlicedMachineModel.cut(quad(new float[][]{{0, 0, .5F}, {1.4F, 0, .5F}, {1.4F, 1, .5F}, {0, 1, .5F}})).size() == 1, "a short reach is left alone");
		// the row's machines: a closing plate's sides against the pipe's, and which way is left
		check(RowMachineModel.isPlate(quad(new float[][]{{.3F, 1 / 16F, 1}, {.7F, 1 / 16F, 1}, {.7F, 7 / 16F, 1}, {.3F, 7 / 16F, 1}}), EnumFacing.SOUTH), "a plate");
		check(!RowMachineModel.isPlate(quad(new float[][]{{.3F, 2 / 16F, 15 / 16F}, {.3F, 2 / 16F, 1}, {.3F, 6 / 16F, 1}, {.3F, 6 / 16F, 15 / 16F}}), EnumFacing.SOUTH), "the pipe's last unit");
		check(!RowMachineModel.isPlate(quad(new float[][]{{.3F, 1 / 16F, 1}, {.7F, 1 / 16F, 1}, {.7F, 7 / 16F, 1}, {.3F, 7 / 16F, 1}}), EnumFacing.NORTH), "the other end's stays");
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirror : new boolean[]{false, true})
				for(int side = -1; side <= 1; side += 2)
				{
					int[] w = immersiveatomic.common.multiblock.MachineStructure.rotate(0, side, immersiveatomic.common.multiblock.MultiblockReductionUnit.instance.turns(facing), mirror);
					EnumFacing end = RowMachineModel.end(facing, mirror, side < 0 ? immersiveatomic.common.block.TileRowMachine.JOINED_LEFT : immersiveatomic.common.block.TileRowMachine.JOINED_RIGHT);
					check(end.getXOffset() == w[0] && end.getZOffset() == w[1], "side " + side + " of " + facing + (mirror ? " mirrored" : ""));
				}
		System.out.println("SlicedMachineModelTest OK");
	}

	private static BakedQuad quad(float[][] corners)
	{
		int[] data = new int[28];
		for(int v = 0; v < 4; v++)
		{
			for(int i = 0; i < 3; i++)
				data[v * 7 + i] = Float.floatToRawIntBits(corners[v][i]);
			data[v * 7 + 3] = -1;
			data[v * 7 + 4] = Float.floatToRawIntBits(corners[v][0] / 8);
			data[v * 7 + 5] = Float.floatToRawIntBits(corners[v][1] / 8);
		}
		return new BakedQuad(data, -1, EnumFacing.SOUTH, null, true, DefaultVertexFormats.ITEM);
	}

	private static void check(boolean ok, String what)
	{
		if(!ok)
			throw new AssertionError(what);
	}
}
