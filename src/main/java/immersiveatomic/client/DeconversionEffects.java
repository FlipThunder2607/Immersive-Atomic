package immersiveatomic.client;

import java.util.Random;

import immersiveatomic.common.block.TileDeconversionUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.Vec3d;

/**
 * What the Deconversion Unit gives off (points in the Blockbench model's units, 16 to the block): a thin haze from the condenser's
 * chimney while it works, and the steam that blows the candle filters clean, out round the valves on their tops.
 */
public final class DeconversionEffects
{
	static final double CHIMNEY_X = -70, CHIMNEY_Y = 167, CHIMNEY_Z = 50, VALVE_Y = 158.5, VALVE_Z = 25.5;
	static final double[] VALVE_X = {12, -18};

	private DeconversionEffects()
	{
	}

	/** On the client, each tick of the master; exhaust from 0 to 1. */
	public static void tick(TileDeconversionUnit te, float exhaust, boolean blowing)
	{
		if(exhaust < .01F && !blowing)
			return;
		int setting = Minecraft.getMinecraft().gameSettings.particleSetting;
		Random r = te.getWorld().rand;
		if(setting == 2 || !ViewDistance.particles(te.getPos()) || setting == 1 && r.nextBoolean())
			return;
		if(r.nextFloat() < .16F * exhaust)
		{
			Vec3d from = te.modelPoint(CHIMNEY_X + r.nextDouble() * 3 - 1.5, CHIMNEY_Y + 1, CHIMNEY_Z + r.nextDouble() * 3 - 1.5);
			double height = 1.1 + r.nextDouble() * .6;
			puff(te, from, from.add(0, height * .6, 0), from.add((r.nextDouble() - .5) * .9, height, (r.nextDouble() - .5) * .9), 60 + r.nextInt(24), .24F, .87F);
		}
		if(!blowing)
			return;
		// a jet to each side of both valves, thrown out fast and then rising
		for(double x : VALVE_X)
			for(int i = 0; i < 2; i++)
			{
				double a = r.nextDouble() * Math.PI * 2, reach = 10 + r.nextDouble() * 10;
				Vec3d from = te.modelPoint(x + Math.cos(a) * 3.2, VALVE_Y, VALVE_Z + Math.sin(a) * 3.2);
				Vec3d out = te.modelPoint(x + Math.cos(a) * reach, VALVE_Y + 2, VALVE_Z + Math.sin(a) * reach);
				puff(te, from, out, out.add(0, .5 + r.nextDouble() * .5, 0), 14 + r.nextInt(10), .6F, .97F);
			}
	}

	private static void puff(TileDeconversionUnit te, Vec3d from, Vec3d by, Vec3d to, int age, float alpha, float grey)
	{
		Minecraft.getMinecraft().effectRenderer.addEffect(new AchesonEffects.Fume(te.getWorld(), from, by, to, age, alpha, grey));
	}
}
