package immersiveatomic.client;

import immersiveatomic.common.IAConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;

/** How far this player sees the machines' moving parts, lights and particles (the config's performance tab). */
public final class ViewDistance
{
	private ViewDistance()
	{
	}

	/** x, y, z: the master as a renderer gets it, from the eye. */
	static boolean moving(double x, double y, double z)
	{
		return within(x, y, z, IAConfig.performance.movingPartsDistance);
	}

	static boolean lights(double x, double y, double z)
	{
		return within(x, y, z, IAConfig.performance.lightsDistance);
	}

	private static boolean within(double x, double y, double z, int distance)
	{
		return (x + .5) * (x + .5) + (y + .5) * (y + .5) + (z + .5) * (z + .5) < distance * distance;
	}

	/** For the machines' getMaxRenderDistanceSquared: their renderer runs while any of the two is seen. */
	public static double machineSquared()
	{
		int d = Math.max(IAConfig.performance.movingPartsDistance, IAConfig.performance.lightsDistance);
		return d * d;
	}

	public static double movingSquared()
	{
		return IAConfig.performance.movingPartsDistance * IAConfig.performance.movingPartsDistance;
	}

	public static boolean particles(BlockPos pos)
	{
		Entity eye = Minecraft.getMinecraft().getRenderViewEntity();
		int d = IAConfig.performance.particlesDistance;
		return IAConfig.performance.particles && eye != null && eye.getDistanceSq(pos) <= d * d;
	}
}
