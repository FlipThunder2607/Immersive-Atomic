package immersiveatomic.client;

import java.util.Random;

import immersiveatomic.common.block.TileIndustrialDryer;
import immersiveatomic.common.block.TileRowMachine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * What the conversion row's chimneys give off (points in the Blockbench models' units, 16 to the block). The Reduction Unit's, over
 * the water condenser: puffs of steam, and the hydrogen that is left burning at the mouth, bluish and best seen at night. The
 * Fluorination Unit's, after the gas scrubber: a thin, slow haze. Both come and go with the work (TileRowMachine.exhaust).
 */
public final class ChimneyEffects
{
	static final double MOUTH_Y = 142, MOUTH_Z = 58, REDUCTION_X = -62, FLUORINATION_X = -67, DRYER_X = -59;

	private ChimneyEffects()
	{
	}

	/** Whether to go on this tick, by the game's particle setting and the config's. */
	private static boolean seen(TileEntity te)
	{
		int setting = Minecraft.getMinecraft().gameSettings.particleSetting;
		return setting != 2 && ViewDistance.particles(te.getPos()) && (setting == 0 || te.getWorld().rand.nextBoolean());
	}

	public static void reduction(TileRowMachine te, float strength)
	{
		if(strength <= 0 || !seen(te))
			return;
		World world = te.getWorld();
		Random r = world.rand;
		double puff = Math.max(0, Math.sin(world.getTotalWorldTime() * .16));
		if(r.nextFloat() < .5F * strength * puff)
			rise(te, REDUCTION_X, 1.5 + r.nextDouble() * .7, 34 + r.nextInt(14), .4F, .97F);
		if(r.nextFloat() < strength)
			Minecraft.getMinecraft().effectRenderer.addEffect(new Flare(world, te.modelPoint(REDUCTION_X + r.nextDouble() * 3 - 1.5, MOUTH_Y + .5, MOUTH_Z + r.nextDouble() * 3 - 1.5)));
	}

	public static void fluorination(TileRowMachine te, float strength)
	{
		if(strength <= 0 || !seen(te))
			return;
		Random r = te.getWorld().rand;
		if(r.nextFloat() < .16F * strength)
			rise(te, FLUORINATION_X, 1.1 + r.nextDouble() * .6, 60 + r.nextInt(24), .24F, .87F);
	}

	/** The Industrial Dryer's: the damp air its condenser lets go while it dries, and a little yellow dust under the hood as a drum fills. */
	public static void dryer(TileIndustrialDryer te, boolean drying, boolean pouring)
	{
		if(!drying && !pouring || !seen(te))
			return;
		World world = te.getWorld();
		Random r = world.rand;
		if(drying && r.nextFloat() < .22F)
		{
			Vec3d from = te.modelPoint(DRYER_X + r.nextDouble() * 4 - 2, 86, 29 + r.nextDouble() * 4 - 2);
			double height = 1 + r.nextDouble() * .5;
			Minecraft.getMinecraft().effectRenderer.addEffect(new AchesonEffects.Fume(world, from, from.add(0, height * .6, 0), from.add((r.nextDouble() - .5) * .7, height, (r.nextDouble() - .5) * .7), 32 + r.nextInt(14), .3F, .95F));
		}
		if(pouring && r.nextFloat() < .3F)
		{
			Vec3d at = te.modelPoint(DRYER_X + r.nextDouble() * 8 - 4, 36, 8 + r.nextDouble() * 8 - 4);
			world.spawnParticle(EnumParticleTypes.REDSTONE, at.x, at.y, at.z, .9, .75, .2);
		}
	}

	/** One puff out of the mouth: straight up at first, then drifting. Height in blocks. */
	private static void rise(TileRowMachine te, double x, double height, int age, float alpha, float grey)
	{
		Random r = te.getWorld().rand;
		Vec3d from = te.modelPoint(x + r.nextDouble() * 3 - 1.5, MOUTH_Y + 1, MOUTH_Z + r.nextDouble() * 3 - 1.5);
		Vec3d to = from.add((r.nextDouble() - .5) * .9, height, (r.nextDouble() - .5) * .9);
		Minecraft.getMinecraft().effectRenderer.addEffect(new AchesonEffects.Fume(te.getWorld(), from, from.add(0, height * .6, 0), to, age, alpha, grey));
	}

	/** A lick of burning hydrogen: the game's flame, blue and see-through, fainter by day. */
	static class Flare extends Particle
	{
		private final float strength, size;

		Flare(World world, Vec3d at)
		{
			super(world, at.x, at.y, at.z);
			strength = .5F - .3F * world.getSunBrightness(1);
			size = .7F + rand.nextFloat() * .4F;
			motionX = motionZ = 0;
			motionY = .025 + rand.nextDouble() * .015;
			particleMaxAge = 8 + rand.nextInt(5);
			canCollide = false;
			setParticleTextureIndex(48);
			setRBGColorF(.42F, .62F, 1);
			look();
		}

		private void look()
		{
			float left = 1 - particleAge / (float)particleMaxAge;
			particleAlpha = strength * left;
			particleScale = size * (.4F + .6F * left);
		}

		@Override
		public void onUpdate()
		{
			prevPosX = posX;
			prevPosY = posY;
			prevPosZ = posZ;
			if(++particleAge >= particleMaxAge)
				setExpired();
			move(motionX, motionY, motionZ);
			look();
		}

		@Override
		public boolean shouldDisableDepth()
		{
			return true;
		}

		@Override
		public int getBrightnessForRender(float partialTicks)
		{
			return 240 | 240 << 16;
		}
	}
}
