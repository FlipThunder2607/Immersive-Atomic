package immersiveatomic.client;

import java.util.Random;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import immersiveatomic.common.block.TileFluorinationUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.Vec3d;

/** The Fluorination Unit's cells at work: now and then a spark at the socket of an electrode that is in, IE's Arc Furnace's (points in the Blockbench model's units, 16 to the block). */
public final class FluorinationEffects
{
	/** The electrodes' middle, from the left end; the sockets' top. */
	static final double[] ELECTRODE_X = {41, 59, 77};
	static final double ELECTRODE_Z = -59.5, SOCKET_Y = 58.6;

	private FluorinationEffects()
	{
	}

	public static void tick(TileFluorinationUnit te)
	{
		int setting = Minecraft.getMinecraft().gameSettings.particleSetting;
		if(setting == 2 || !ViewDistance.particles(te.getPos()))
			return;
		Random r = te.getWorld().rand;
		for(int e = 0; e < ELECTRODE_X.length; e++)
		{
			if((te.clientElectrodes >> e & 1) == 0 || r.nextInt(te.clientState == TileFluorinationUnit.STATE_RUNNING && setting == 0 ? 30 : 70) != 0)
				continue;
			double a = r.nextDouble() * Math.PI * 2, x = Math.cos(a), z = Math.sin(a);
			Vec3d p = te.modelPoint(ELECTRODE_X[e] + x * 2.5, SOCKET_Y, ELECTRODE_Z + z * 2.5), v = te.modelDirection(x * .4, .5, z * .4);
			ImmersiveEngineering.proxy.spawnSparkFX(te.getWorld(), p.x, p.y, p.z, v.x, v.y, v.z);
		}
	}
}
