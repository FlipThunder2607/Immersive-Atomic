package immersiveatomic.client;

import immersiveatomic.common.IAConfig;
import immersiveatomic.common.IASounds;
import immersiveatomic.common.block.TileRadiationDetector;
import immersiveatomic.common.radiation.Dose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

/**
 * What one detector sounds like when its clicks can no longer be told apart: the tube saturates and the torn buzz of it
 * swallows them. Two loops over the clicks, one while it rises and one at the full; both climb in pitch with the radiation.
 */
final class GeigerStorm
{
	/** Per tick: the way to the real level, and out when the detector is put away. */
	private static final float EASE = .08F, STOP = .35F;
	/** How far off it is put, in its direction: it moves once a tick, the ear once a frame (EnrichmentSound). */
	private static final float AWAY = 64;
	/** Ticks without a frame asking for it. */
	private static final int QUIET = 10;

	/** The placed detector, or null for the one the player carries. */
	private final TileRadiationDetector te;
	private final Loop[] loops = new Loop[IASounds.soundGeigerStorm.length];
	private double rate;
	private float gain;
	private int silent;
	private long checked;

	GeigerStorm(TileRadiationDetector te)
	{
		this.te = te;
	}

	/** Client, every frame while the detector works. */
	void play(double rate, float gain)
	{
		this.rate = rate;
		this.gain = gain * (float)IAConfig.radiation.detectorVolume;
		silent = 0;
		if(Dose.storm(rate) == 0)
			return;
		long now = System.nanoTime();
		boolean check = now - checked > 1_000_000_000L;             // the game drops sounds when its channels run out
		if(check)
			checked = now;
		SoundHandler sounds = Minecraft.getMinecraft().getSoundHandler();
		for(int i = 0; i < loops.length; i++)
		{
			if(loops[i] != null && check && !loops[i].isDonePlaying() && !sounds.isSoundPlaying(loops[i]))
				loops[i].end();
			if(loops[i] == null || loops[i].isDonePlaying())
				sounds.playSound(loops[i] = new Loop(i));
		}
	}

	private final class Loop extends MovingSound
	{
		private final boolean full;
		private float level;

		Loop(int kind)
		{
			super(IASounds.soundGeigerStorm[kind], te == null ? SoundCategory.PLAYERS : SoundCategory.BLOCKS);
			full = kind == 1;
			repeat = true;
			repeatDelay = 0;
			attenuationType = AttenuationType.NONE;                 // update() does it, and the place
			update();
			volume = Math.max(volume, .01F);                        // the game never starts a silent sound
		}

		void end()
		{
			donePlaying = true;
		}

		@Override
		public void update()
		{
			Minecraft mc = Minecraft.getMinecraft();
			Entity eye = mc.getRenderViewEntity();
			if(eye == null || te != null && (te.isInvalid() || te.getWorld() != mc.world))
			{
				donePlaying = true;
				return;
			}
			boolean off = ++silent > QUIET;
			float to = off ? 0 : (float)Dose.storm(rate);
			level += (to - level) * (off ? STOP : EASE);
			donePlaying = to == 0 && level < .01F;
			Vec3d ear = eye.getPositionEyes(1), way = eye.getLook(1);
			float falloff = 1;
			if(te != null)
			{
				Vec3d to3 = new Vec3d(te.getPos()).add(.5, .5, .5).subtract(ear);
				way = to3.normalize();
				falloff = Math.max(0, 1 - (float)to3.length() / TileSounds.reach(TileSounds.REACH));
			}
			xPosF = (float)(ear.x + way.x * AWAY);
			yPosF = (float)(ear.y + way.y * AWAY);
			zPosF = (float)(ear.z + way.z * AWAY);
			volume = gain * falloff * (full ? (float)Math.pow(level, 1.4) : Math.min(1, level * 2.5F) * (1 - .7F * level));
			pitch = .88F + .24F * level;
		}
	}
}
