package immersiveatomic.client;

import java.util.Random;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import immersiveatomic.common.block.TileAchesonFurnace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The Acheson Furnace at work (points in its Blockbench model's units): fumes rise from the hot bed, and thinner ones from the
 * insulating collars round the electrodes, and are drawn in under the hood; washed, they leave by the scrubber's stack. IE's own
 * Arc Furnace sparks fly off the collars and the bed over the electrodes' tips.
 */
public final class AchesonEffects
{
	static final double RANGE = 48, BED_X = 4.8, HOOD_Y = 8.3, MIDDLE_Z = -1, COLLAR_X = 6.2, COLLAR_Y = 3.7;

	private AchesonEffects()
	{
	}

	public static void tick(TileAchesonFurnace te)
	{
		float heat = te.heat();
		Minecraft mc = Minecraft.getMinecraft();
		Entity eye = mc.getRenderViewEntity();
		if(heat <= .15F || mc.gameSettings.particleSetting == 2 || eye == null || eye.getDistanceSq(te.getPos()) > RANGE * RANGE)
			return;
		Random r = te.getWorld().rand;
		if(mc.gameSettings.particleSetting == 1 && r.nextBoolean())
			return;
		boolean running = te.running();
		float fumes = heat * (running ? 1 : .35F);
		if(r.nextFloat() < .7F * fumes)
		{
			double x = (r.nextDouble() * 2 - 1) * BED_X, z = MIDDLE_Z + (r.nextDouble() * 2 - 1) * 1.8;
			fume(te, new Vec3d(x, 6.9, z), new Vec3d(x, 7.8, z), new Vec3d(x * .9, HOOD_Y, MIDDLE_Z + (z - MIDDLE_Z) * .3), 34 + r.nextInt(14), .32F, .78F);
		}
		for(int end = -1; end <= 1; end += 2)
		{
			if(r.nextFloat() < .22F * fumes)
			{
				double z = MIDDLE_Z + (r.nextDouble() - .5);
				fume(te, new Vec3d(end * COLLAR_X, COLLAR_Y + .9, z), new Vec3d(end * 7, 7.5, z), new Vec3d(end * 4.8, 8, MIDDLE_Z), 44 + r.nextInt(12), .26F, .86F);
			}
			if(!running || heat <= TileAchesonFurnace.ARC_HEAT)
				continue;
			if(r.nextInt(4) == 0)
			{
				double a = r.nextDouble() * Math.PI * 2;
				spark(te, new Vec3d(end * COLLAR_X, COLLAR_Y + Math.sin(a) * .85, MIDDLE_Z + Math.cos(a) * .85), new Vec3d(end * (.03 + r.nextDouble() * .05), .05, (r.nextDouble() - .5) * .1));
			}
			if(r.nextInt(5) == 0)
				spark(te, new Vec3d(end * (3.4 + r.nextDouble() * 1.4), 7.1, MIDDLE_Z + (r.nextDouble() - .5) * 2), new Vec3d((r.nextDouble() - .5) * .1, .06, (r.nextDouble() - .5) * .1));
		}
		if(r.nextFloat() < .4F * fumes)
		{
			double dx = (r.nextDouble() - .5) * 1.2, dz = (r.nextDouble() - .5) * 1.2;
			fume(te, new Vec3d(-6, 11.8, 4), new Vec3d(-6, 13.4, 4), new Vec3d(-6 + dx, 15 + r.nextDouble(), 4 + dz), 46 + r.nextInt(16), .4F, .95F);
		}
	}

	static void spark(TileAchesonFurnace te, Vec3d at, Vec3d speed)
	{
		Vec3d p = te.modelPoint(at.x, at.y, at.z), v = te.modelDirection(speed.x, speed.y, speed.z);
		ImmersiveEngineering.proxy.spawnSparkFX(te.getWorld(), p.x, p.y, p.z, v.x, v.y, v.z);
	}

	static void fume(TileAchesonFurnace te, Vec3d from, Vec3d by, Vec3d to, int age, float alpha, float grey)
	{
		Minecraft.getMinecraft().effectRenderer.addEffect(new Fume(te.getWorld(), te.modelPoint(from.x, from.y, from.z), te.modelPoint(by.x, by.y, by.z), te.modelPoint(to.x, to.y, to.z), age, alpha, grey));
	}

	/** A puff that follows a curve (from one point, bent towards a second, to a third), growing and fading at both ends. */
	static class Fume extends Particle
	{
		final Vec3d from, by, to;
		final float strength, size;

		Fume(World world, Vec3d from, Vec3d by, Vec3d to, int age, float strength, float grey)
		{
			super(world, from.x, from.y, from.z);
			this.from = from;
			this.by = by;
			this.to = to;
			this.strength = strength;
			this.size = .8F + rand.nextFloat() * .5F;
			particleMaxAge = age;
			canCollide = false;
			setRBGColorF(grey, grey, grey);
			look();
		}

		void look()
		{
			float t = particleAge / (float)particleMaxAge;
			particleAlpha = strength * Math.min(1, Math.min(t * 5, (1 - t) * 3));
			particleScale = size * (1 + 1.4F * t);
			setParticleTextureIndex(7 - (int)(t * 5));
		}

		@Override
		public void onUpdate()
		{
			prevPosX = posX;
			prevPosY = posY;
			prevPosZ = posZ;
			if(++particleAge >= particleMaxAge)
			{
				setExpired();
				return;
			}
			double t = particleAge / (double)particleMaxAge, s = 1 - t;
			setPosition(s * s * from.x + 2 * s * t * by.x + t * t * to.x, s * s * from.y + 2 * s * t * by.y + t * t * to.y, s * s * from.z + 2 * s * t * by.z + t * t * to.z);
			look();
		}
	}
}
