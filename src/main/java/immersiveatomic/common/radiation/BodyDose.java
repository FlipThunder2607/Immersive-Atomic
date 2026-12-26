package immersiveatomic.common.radiation;

import java.util.UUID;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.IAConfig;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The dose in each player's body and what it does to them. Server only; the pocket dosimeter is what reads it. */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID)
public final class BodyDose
{
	/** Outside Forge's persisted tag, so it does not survive death. */
	private static final String TAG = ImmersiveAtomic.MODID + ":dose";
	private static final UUID LESS_HEALTH = UUID.fromString("5b1b3a52-8a5e-4b0e-9c55-5e6f1f0a2c91");
	static final DamageSource DAMAGE = new DamageSource(ImmersiveAtomic.MODID + ".radiation").setDamageBypassesArmor();

	private BodyDose()
	{
	}

	/** R. */
	public static double of(EntityPlayer player)
	{
		return player.getEntityData().getDouble(TAG);
	}

	/** How ill the player is: 0 well, 1 moderate, 2 high, 3 severe, 4 lethal. */
	static int level(EntityPlayer player)
	{
		IAConfig.Radiation c = IAConfig.radiation;
		return !c.enabled || !c.effects || player.isCreative() || player.isSpectator() ? 0 : Dose.level(of(player), c.moderateDose, c.highDose, c.severeDose, c.lethalDose);
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		EntityPlayer player = event.player;
		if(event.phase != TickEvent.Phase.END || player.world.isRemote || player.ticksExisted % 20 != 0 || !player.isEntityAlive())
			return;
		double dose = of(player);
		if(IAConfig.radiation.enabled && !player.isCreative() && !player.isSpectator())
		{
			double now = Dose.after(dose, Radiation.around(player), IAConfig.radiation.recovery, 1);
			if(now != dose)
				player.getEntityData().setDouble(TAG, now);
		}
		int level = level(player), seconds = player.ticksExisted / 20;
		IAttributeInstance health = player.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
		if(level >= 3 != (health.getModifier(LESS_HEALTH) != null))
		{
			if(level >= 3)
				health.applyModifier(new AttributeModifier(LESS_HEALTH, "Radiation", -6, 0).setSaved(false));
			else
				health.removeModifier(LESS_HEALTH);
			if(player.getHealth() > player.getMaxHealth())
				player.setHealth(player.getMaxHealth());
		}
		if(level == 0)
			return;
		effect(player, MobEffects.HUNGER, 60);
		effect(player, MobEffects.WEAKNESS, 60);
		if(level >= 2 && seconds % 60 == 0)
			effect(player, MobEffects.NAUSEA, 200);
		if(level >= 4 ? seconds % 2 == 0 : level == 3 && seconds % 10 == 0)
			player.attackEntityFrom(DAMAGE, level >= 4 ? 2 : 1);
	}

	private static void effect(EntityPlayer player, Potion potion, int ticks)
	{
		player.addPotionEffect(new PotionEffect(potion, ticks, 0, true, false));
	}

	/** From a high dose on, wounds no longer close by themselves; potions still work. */
	@SubscribeEvent
	public static void onHeal(LivingHealEvent event)
	{
		if(event.getAmount() <= 1 && event.getEntityLiving() instanceof EntityPlayer && !event.getEntityLiving().world.isRemote
				&& !event.getEntityLiving().isPotionActive(MobEffects.REGENERATION) && level((EntityPlayer)event.getEntityLiving()) >= 2)
			event.setCanceled(true);
	}

	/** Back from the End the player is a new entity, but the same body. */
	@SubscribeEvent
	public static void onClone(PlayerEvent.Clone event)
	{
		if(!event.isWasDeath())
			event.getEntityPlayer().getEntityData().setDouble(TAG, of(event.getOriginal()));
	}
}
