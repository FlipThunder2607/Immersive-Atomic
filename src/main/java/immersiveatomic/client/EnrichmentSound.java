package immersiveatomic.client;

import java.util.Map;
import java.util.WeakHashMap;

import immersiveatomic.common.IASounds;
import immersiveatomic.common.block.TileEnrichmentUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * The Enrichment Unit's sounds (22/12/2026). They follow the real speed, so nothing is timed: the centrifuges (ROTOR) and
 * their motors (DRIVE, only while they pull) rise and fall in pitch with the rotation, and the pumps (GAS) come in while it
 * processes. Each sounds from the point of the machine closest to the player, the first two along the centrifuge rows, the
 * last from the pumps to the last centrifuges: one sound whatever the modules, as loud beside any of them. IE's looping sound keeps one pitch, so these are the game's own moving sounds.
 */
public class EnrichmentSound extends MovingSound
{
	private static final int ROTOR = 0, DRIVE = 1, GAS = 2, KINDS = 3;
	/** Full loudness this near, nothing that far (the game's own falloff ends at 16, inside the machine). */
	private static final float NEAR = 4, HEARD = 32, AWAY = 64;
	/** Per tick: the speed between two packets (a little over the real rate) and a sound coming in or going out. */
	private static final float SPIN_STEP = 1 / 500F, FADE = .05F;
	/** The centrifuges step back while it processes, or they cover the pumps. */
	private static final float BEHIND = .55F;
	/** Client thread only. */
	private static final Map<TileEnrichmentUnit, EnrichmentSound[]> PLAYING = new WeakHashMap<>();

	private final TileEnrichmentUnit part;
	private final int kind;
	private float spin = -1, level, behind = 1;
	/** Nearer sounds need the channel. */
	private boolean waits;

	private EnrichmentSound(TileEnrichmentUnit part, int kind)
	{
		super(IASounds.soundEnrichment[kind], SoundCategory.BLOCKS);
		this.part = part;
		this.kind = kind;
		repeat = true;
		repeatDelay = 0;
		attenuationType = AttenuationType.NONE;          // update() does it, and the place
		update();
		volume = Math.max(volume, .01F);          // the game never starts a silent sound
	}

	/** Client, every tick, from the part that sounds. */
	public static void tick(TileEnrichmentUnit part)
	{
		TileEnrichmentUnit m = part.getMaster();
		Entity eye = Minecraft.getMinecraft().getRenderViewEntity();
		if(m == null || eye == null)
			return;
		EnrichmentSound[] all = PLAYING.computeIfAbsent(part, p -> new EnrichmentSound[KINDS]);
		for(int kind = 0; kind < KINDS; kind++)
		{
			if(all[kind] != null && (all[kind].donePlaying || part.getWorld().getTotalWorldTime() % 40 == 0
					&& !Minecraft.getMinecraft().getSoundHandler().isSoundPlaying(all[kind])))   // the game drops sounds when its channels run out
			{
				all[kind].donePlaying = true;
				all[kind] = null;
			}
			if(target(m, kind) == 0)
				continue;
			boolean admitted = TileSounds.admit(distance(eye, closest(part, m, kind, eye)), HEARD, all[kind] != null);
			if(all[kind] != null)
				all[kind].waits = !admitted;
			else if(admitted)
				Minecraft.getMinecraft().getSoundHandler().playSound(all[kind] = new EnrichmentSound(part, kind));
		}
	}

	/** The point closest to the player between the first centrifuges (the pumps, for the gas) and the last ones. */
	private static Vec3d closest(TileEnrichmentUnit part, TileEnrichmentUnit m, int kind, Entity eye)
	{
		BlockPos a = kind == GAS ? part.getPos() : m.cascade(0), b = m.cascade(m.modules() - 1);
		return new Vec3d(MathHelper.clamp(eye.posX, Math.min(a.getX(), b.getX()) + .5, Math.max(a.getX(), b.getX()) + .5), a.getY() + .5,
				MathHelper.clamp(eye.posZ, Math.min(a.getZ(), b.getZ()) + .5, Math.max(a.getZ(), b.getZ()) + .5));
	}

	private static float distance(Entity eye, Vec3d p)
	{
		return (float)eye.getDistance(p.x, p.y, p.z);
	}

	private static float target(TileEnrichmentUnit m, int kind)
	{
		switch(kind)
		{
			case ROTOR: return m.clientSpin > 0 ? 1 : 0;
			case DRIVE: return m.clientState == TileEnrichmentUnit.STATE_SPINNING_UP ? 1 : 0;
			default: return m.clientState == TileEnrichmentUnit.STATE_RUNNING ? 1 : 0;
		}
	}

	@Override
	public void update()
	{
		Entity eye = Minecraft.getMinecraft().getRenderViewEntity();
		TileEnrichmentUnit m = eye == null || part.isInvalid() || part.getWorld() != Minecraft.getMinecraft().world ? null : part.getMaster();
		if(m == null)
		{
			donePlaying = true;
			return;
		}
		Vec3d p = closest(part, m, kind, eye);
		// put far off in that direction: the place moves once a tick and the ear once a frame, so beside the player it stuttered as they ran
		Vec3d ear = eye.getPositionEyes(1), at = ear.add(p.subtract(ear).normalize().scale(AWAY));
		xPosF = (float)at.x;
		yPosF = (float)at.y;
		zPosF = (float)at.z;
		float falloff = MathHelper.clamp((TileSounds.reach(HEARD) - distance(eye, p)) / (TileSounds.reach(HEARD) - NEAR), 0, 1);
		float to = target(m, kind);
		if(spin < 0)
			spin = m.clientSpin;
		spin += MathHelper.clamp(m.clientSpin - spin, -SPIN_STEP, SPIN_STEP);
		level += MathHelper.clamp(to - level, -FADE, FADE);
		behind += MathHelper.clamp((kind == ROTOR && target(m, GAS) > 0 ? BEHIND : 1) - behind, -FADE / 2, FADE / 2);
		donePlaying = to == 0 && level <= 0 || falloff == 0 || waits;
		pitch = kind == GAS ? 1 : .5F + spin;
		// ferramentas/sons_enriquecimento_motores.py (take C) mixes the preview with these; at full speed the centrifuges are a little louder here
		float loud = kind == ROTOR ? Math.min(1, spin * 5) * (.6F + .4F * spin) : kind == DRIVE ? .7F : 1;
		volume = level * loud * behind * falloff;
	}
}
