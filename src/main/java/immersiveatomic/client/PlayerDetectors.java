package immersiveatomic.client;

import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableMap;
import org.lwjgl.opengl.GL11;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.item.ItemPortableCounter;
import immersiveatomic.common.item.ItemRadiationDetector;
import immersiveatomic.common.radiation.Dose;
import immersiveatomic.common.radiation.Radiation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The radiation instruments on a player. A field detector in the hand hangs on the chest, its probe in that hand and the cable
 * between them; in first person the case moves as a map does, so looking down brings its dial into view. One in the hotbar hangs
 * there too, switched off, its probe at the side of the case. The portable counter
 * hangs from the belt, in front on the left, for the player who carries it: the game does not tell the others what is in someone's inventory.
 * The models have 80 units to a block, x to the player's right, y up from the feet, z behind.
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID, value = Side.CLIENT)
public final class PlayerDetectors implements LayerRenderer<AbstractClientPlayer>
{
	/** Where the approved preview has them (design/8-radiacao-e-seguranca/previa-no-jogador.bbmodel). */
	private static final double[] CASE = {0, 74, -23}, NEEDLE = {-6, 13, 2}, KNOB = {14, 12, -4}, SOCKET = {22, 79, -19};
	/** From the end of the hand to the middle of the probe's grip, and from there to where the cable goes in. */
	private static final double GRIP_Y = -2 / 80D, GRIP_Z = -8 / 80D, TAIL_Z = 7.5 / 80D;
	/** Where the probe hangs, upright, while the detector is not in the hand. */
	private static final double[] REST = {24.5, 72, -33};
	/** The probe in first person, so close to the eyes, is drawn larger. */
	private static final double PROBE_SCALE = 1.8;
	private static final double PLAYER_SCALE = .9375, CASE_SCALE = 1.15;

	private static final Map<EntityPlayer, State> STATES = new WeakHashMap<>();
	private static IBakedModel body, neck, bandLeft, bandRight, needle, knob, probe, counter;

	static final class State
	{
		/** R per minute. */
		double rate;
		/** Holds the field detector. */
		boolean detector;
		/** Something measures and clicks: the detector in the hand or a counter carried. */
		boolean works;
		/** The detector in the hotbar, only hanging; empty for none or for one in the hand. */
		ItemStack hung = ItemStack.EMPTY;
		/** The portable counter hangs from the belt. */
		boolean counter;
		final Dose.Needle needle = new Dose.Needle();
		/** Ticks left in which the hand stays up after a click, and how far down it was drawn last. */
		int steady;
		float equip;
	}

	private final RenderPlayer renderer;

	private PlayerDetectors(RenderPlayer renderer)
	{
		this.renderer = renderer;
	}

	/** Once, on the client: on both kinds of player model. */
	public static void addLayers()
	{
		for(RenderPlayer r : Minecraft.getMinecraft().getRenderManager().getSkinMap().values())
			r.addLayer(new PlayerDetectors(r));
	}

	static void bake()
	{
		body = neck = bandLeft = bandRight = needle = knob = probe = counter = null;
		try
		{
			IModel worn = RenderFilterPress.load("block/obj/radiation_detector_worn.obj", ImmutableMap.of("#sheet", "immersiveatomic:blocks/radiation_detector_worn"));
			body = RenderFilterPress.bakeGroup(worn, "body");
			neck = RenderFilterPress.bakeGroup(worn, "neck");
			bandLeft = RenderFilterPress.bakeGroup(worn, "band_left");
			bandRight = RenderFilterPress.bakeGroup(worn, "band_right");
			needle = RenderFilterPress.bakeGroup(worn, "needle");
			knob = RenderFilterPress.bakeGroup(worn, "knob");
			probe = RenderFilterPress.bakeGroup(worn, "probe");
			counter = RenderFilterPress.bakeGroup(RenderFilterPress.load("block/obj/portable_counter.obj", ImmutableMap.of("#sheet", "immersiveatomic:blocks/portable_counter")), "body");
		}
		catch(Exception e)
		{
			ImmersiveAtomic.logger.error("Could not load the radiation instruments' models", e);
		}
	}

	/** Null for a player without an instrument at work. */
	@Nullable
	static State of(EntityPlayer player)
	{
		return STATES.get(player);
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event)
	{
		Minecraft mc = Minecraft.getMinecraft();
		if(event.phase != TickEvent.Phase.END || mc.world == null || mc.isGamePaused())
			return;
		for(EntityPlayer player : mc.world.playerEntities)
		{
			EnumHand hand = ItemRadiationDetector.hand(player);
			boolean carries = player == mc.player && ItemPortableCounter.carried(player);
			ItemStack hung = hand == null && player == mc.player ? ItemRadiationDetector.inHotbar(player) : ItemStack.EMPTY;
			if(hand == null && !carries && hung.isEmpty())
			{
				STATES.remove(player);
				continue;
			}
			State s = STATES.get(player);
			boolean first = s == null;
			if(first)
				STATES.put(player, s = new State());
			s.detector = hand != null;
			s.steady = hand == null ? 0 : Math.max(0, s.steady - 1);
			s.works = hand != null || carries;
			s.hung = hung;
			s.counter = carries && ItemPortableCounter.onBelt(player);
			if(s.works && (first || player.ticksExisted % 5 == 0))
				s.rate = Radiation.around(player);
			if(hand != null)
				s.needle.tick(s.rate / ItemRadiationDetector.SCALES[ItemRadiationDetector.scale(player.getHeldItem(hand))], player.world.rand);
			else
				s.needle.tick(0, player.world.rand);
		}
	}

	private static boolean right(EntityPlayer player, EnumHand hand)
	{
		return hand == EnumHand.MAIN_HAND == (player.getPrimaryHand() == EnumHandSide.RIGHT);
	}

	// ---------- third person ----------

	@Override
	public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTicks, float age, float headYaw, float headPitch, float scale)
	{
		State s = of(player);
		if(s == null || player.isInvisible() || body == null)
			return;
		ModelBiped model = renderer.getMainModel();
		int light = player.getBrightnessForRender();
		GlStateManager.pushMatrix();
		if(player.isSneaking())
			GlStateManager.translate(0, .2F, 0);
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		GlStateManager.color(1, 1, 1, 1);
		EnumHand hand = ItemRadiationDetector.hand(player);
		if(hand != null || !s.hung.isEmpty())
		{
			double out = player.getItemStackFromSlot(EntityEquipmentSlot.CHEST).isEmpty() ? 0 : -5 / 80D;
			GlStateManager.pushMatrix();
			model.bipedBody.postRender(.0625F);
			GlStateManager.rotate(180, 0, 0, 1);        // from here y is up and x to the right, as in the models
			GlStateManager.translate(0, -1.5, out);
			worn(s, hand != null ? player.getHeldItem(hand) : s.hung, partialTicks, light);
			ModelLists.drawTurning(neck, null, light);
			if(hand == null)
			{
				GlStateManager.translate((REST[0] - CASE[0]) / 80, (REST[1] - CASE[1]) / 80, (REST[2] - CASE[2]) / 80);
				GlStateManager.rotate(90, 1, 0, 0);
				ModelLists.drawTurning(probe, null, light);
			}
			GlStateManager.popMatrix();
			if(hand == null)
				cable(on(model.bipedBody, new Vec3d(-SOCKET[0] / 80, 1.5 - SOCKET[1] / 80, SOCKET[2] / 80 + out)),
						on(model.bipedBody, new Vec3d(-REST[0] / 80, 1.5 - REST[1] / 80 + TAIL_Z, REST[2] / 80 + out)));
		}
		if(hand != null)
		{
			double out = player.getItemStackFromSlot(EntityEquipmentSlot.CHEST).isEmpty() ? 0 : -5 / 80D;
			int side = right(player, hand) ? 1 : -1;
			ModelRenderer arm = side > 0 ? model.bipedRightArm : model.bipedLeftArm;
			// the hand's end; the probe itself stays level, whatever the arm does
			Vec3d end = on(arm, new Vec3d(-side / 16D, 10 / 16D, 0));
			Vec3d grip = end.add(0, -GRIP_Y, GRIP_Z);
			GlStateManager.pushMatrix();
			GlStateManager.translate(grip.x, grip.y, grip.z);
			GlStateManager.rotate(180, 0, 0, 1);
			ModelLists.drawTurning(probe, null, light);
			GlStateManager.popMatrix();
			cable(on(model.bipedBody, new Vec3d(-side * SOCKET[0] / 80, 1.5 - SOCKET[1] / 80, SOCKET[2] / 80 + out)), grip.add(0, 0, TAIL_Z));
		}
		if(s.counter)
		{
			model.bipedBody.postRender(.0625F);
			GlStateManager.rotate(180, 0, 0, 1);
			GlStateManager.translate(-50 / 80D, 30.5 / 80 - 1.5, -55 / 80D - (player.getItemStackFromSlot(EntityEquipmentSlot.LEGS).isEmpty() ? 0 : 3 / 80D));
			ModelLists.drawTurning(counter, null, light);
		}
		GlStateManager.popMatrix();
		lit();
	}

	/** Where a point of a body part is, with the part turned as it is now. */
	private static Vec3d on(ModelRenderer part, Vec3d p)
	{
		double c = MathHelper.cos(part.rotateAngleX), s = MathHelper.sin(part.rotateAngleX);
		p = new Vec3d(p.x, p.y * c - p.z * s, p.y * s + p.z * c);
		c = MathHelper.cos(part.rotateAngleY);
		s = MathHelper.sin(part.rotateAngleY);
		p = new Vec3d(p.x * c + p.z * s, p.y, -p.x * s + p.z * c);
		c = MathHelper.cos(part.rotateAngleZ);
		s = MathHelper.sin(part.rotateAngleZ);
		return new Vec3d(p.x * c - p.y * s + part.rotationPointX / 16, p.x * s + p.y * c + part.rotationPointY / 16, p.z + part.rotationPointZ / 16);
	}

	@Override
	public boolean shouldCombineTextures()
	{
		return false;
	}

	// ---------- first person ----------

	/** The game lowers and raises the hand after every use of an item; changing the scale should not. */
	@SubscribeEvent
	public static void onUse(PlayerInteractEvent.RightClickItem event)
	{
		State s = event.getWorld().isRemote ? of(event.getEntityPlayer()) : null;
		if(s != null && event.getItemStack().getItem() == immersiveatomic.common.IAContent.itemRadiationDetector && !event.getEntityPlayer().isSneaking())
			s.steady = 8;
	}

	@SubscribeEvent
	public static void onRenderHand(RenderSpecificHandEvent event)
	{
		if(event.getItemStack().getItem() != immersiveatomic.common.IAContent.itemRadiationDetector)
			return;
		event.setCanceled(true);
		Minecraft mc = Minecraft.getMinecraft();
		AbstractClientPlayer player = mc.player;
		State s = of(player);
		if(s == null || body == null || event.getHand() != ItemRadiationDetector.hand(player))
			return;
		int light = player.getBrightnessForRender(), side = right(player, event.getHand()) ? 1 : -1;
		float pitch = event.getInterpolatedPitch(), equip = s.steady > 0 ? Math.min(s.equip, event.getEquipProgress()) : event.getEquipProgress();
		s.equip = equip;

		GlStateManager.enableRescaleNormal();
		Vec3d fist = arm(player, side, equip, event.getSwingProgress());
		mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		GlStateManager.color(1, 1, 1, 1);
		// the case alone moves as a map does: its far edge at the bottom of the view, and up to face the eyes as they look down
		float low = MathHelper.clamp(1.1F - pitch / 45, 0, 1);
		low = .5F - .5F * MathHelper.cos(low * (float)Math.PI);
		double x = -side * .2, y = .04 - .74 * low - equip * 1.2, up = -.04 - .13 * (1 - low);
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, -.72);
		GlStateManager.rotate(-85 * low, 1, 0, 0);
		GlStateManager.translate(0, up, 0);
		GlStateManager.rotate(90, 1, 0, 0);
		GlStateManager.scale(CASE_SCALE, CASE_SCALE, CASE_SCALE);
		ModelLists.drawTurning(body, null, light);
		dial(needle, knob, s.needle.at(event.getPartialTicks()), ItemRadiationDetector.scale(event.getItemStack()), light);
		GlStateManager.popMatrix();

		Vec3d grip = fist.add(-side * .17, .14, .04);
		GlStateManager.pushMatrix();
		GlStateManager.translate(grip.x, grip.y, grip.z);
		GlStateManager.rotate(side * 14, 0, 1, 0);
		GlStateManager.rotate(12, 1, 0, 0);
		double size = PLAYER_SCALE * PROBE_SCALE;
		GlStateManager.scale(size, size, size);
		ModelLists.drawTurning(probe, null, light);
		GlStateManager.popMatrix();
		// where the cable leaves the case, through the same turns
		double a = Math.toRadians(-85 * low), sy = up - (SOCKET[2] - CASE[2] + 2) / 80 * CASE_SCALE, sz = (SOCKET[1] - CASE[1]) / 80 * CASE_SCALE;
		cable(new Vec3d(x + side * SOCKET[0] / 80 * CASE_SCALE, y + sy * Math.cos(a) - sz * Math.sin(a), sy * Math.sin(a) + sz * Math.cos(a) - .72), grip.add(side * .037, -.033, .150));
		lit();
	}

	/** The player's own arm as the game draws an empty hand; returns where its fist is. */
	private static Vec3d arm(AbstractClientPlayer player, int side, float equip, float swing)
	{
		float root = MathHelper.sqrt(swing), pi = (float)Math.PI;
		double x = side * (-.3F * MathHelper.sin(root * pi) + .64F), y = .4F * MathHelper.sin(root * pi * 2) - .6F - equip * .6F, z = -.4F * MathHelper.sin(swing * pi) - .72F;
		if(!player.isInvisible())
		{
			GlStateManager.pushMatrix();
			GlStateManager.translate(x, y, z);
			GlStateManager.rotate(side * 45, 0, 1, 0);
			GlStateManager.translate(side * -1, 3.6F, 3.5F);
			GlStateManager.rotate(side * 120, 0, 0, 1);
			GlStateManager.rotate(200, 1, 0, 0);
			GlStateManager.rotate(side * -135, 0, 1, 0);
			GlStateManager.translate(side * 5.6F, 0, 0);
			RenderPlayer render = (RenderPlayer)Minecraft.getMinecraft().getRenderManager().<AbstractClientPlayer>getEntityRenderObject(player);
			Minecraft.getMinecraft().getTextureManager().bindTexture(player.getLocationSkin());
			GlStateManager.disableCull();
			if(side > 0)
				render.renderRightArm(player);
			else
				render.renderLeftArm(player);
			GlStateManager.enableCull();
			GlStateManager.popMatrix();
		}
		// from (0.64, -0.6, -0.72) to the fist, worked out from the turns above
		return new Vec3d(x + side * .095, y + .121, z - .418);
	}

	// ---------- both ----------

	/** The case with its needle and knob, from the feet's middle. */
	private static void worn(State s, ItemStack stack, float partialTicks, int light)
	{
		GlStateManager.translate(CASE[0] / 80, CASE[1] / 80, CASE[2] / 80);
		ModelLists.drawTurning(body, null, light);
		ModelLists.drawTurning(bandLeft, null, light);
		ModelLists.drawTurning(bandRight, null, light);
		dial(needle, knob, s.needle.at(partialTicks), ItemRadiationDetector.scale(stack), light);
	}

	/** The needle and the knob on a case lying with its dial up. */
	static void dial(IBakedModel needle, IBakedModel knob, float reading, int scale, int light)
	{
		part(needle, NEEDLE, 60 - 120 * reading, light);
		part(knob, KNOB, 90 - 90 * scale, light);
	}

	private static void part(IBakedModel model, double[] pivot, float angle, int light)
	{
		GlStateManager.pushMatrix();
		GlStateManager.translate(pivot[0] / 80, pivot[1] / 80, pivot[2] / 80);
		GlStateManager.rotate(angle, 0, 1, 0);
		ModelLists.drawTurning(model, null, light);
		GlStateManager.popMatrix();
	}

	/** For the placed detector, the same two parts. */
	static void dial(float reading, int scale, int light)
	{
		dial(needle, knob, reading, scale, light);
	}

	/** drawTurning leaves the lights off; what is drawn next expects them. */
	private static void lit()
	{
		GlStateManager.enableLighting();
		GlStateManager.enableLight(0);
		GlStateManager.enableLight(1);
		GlStateManager.enableColorMaterial();
		GlStateManager.color(1, 1, 1, 1);
	}

	/** A black cable, two units thick, straight from a to b. */
	private static void cable(Vec3d a, Vec3d b)
	{
		Vec3d d = b.subtract(a).normalize(), u = d.crossProduct(Math.abs(d.y) > .9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize().scale(1 / 80D), v = d.crossProduct(u);
		Vec3d[] corners = {u.add(v), u.subtract(v), u.scale(-1).subtract(v), v.subtract(u)};
		int[] shades = {44, 36, 30, 38};
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		BufferBuilder buf = Tessellator.getInstance().getBuffer();
		buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for(int i = 0; i < 4; i++)
		{
			Vec3d p = corners[i], q = corners[(i + 1) % 4];
			for(Vec3d c : new Vec3d[]{a.add(p), a.add(q), b.add(q), b.add(p)})
				buf.pos(c.x, c.y, c.z).color(shades[i], shades[i] - 3, shades[i] - 5, 255).endVertex();
		}
		Tessellator.getInstance().draw();
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
	}
}
