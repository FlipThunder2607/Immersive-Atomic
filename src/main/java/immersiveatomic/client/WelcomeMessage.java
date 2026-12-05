package immersiveatomic.client;

import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.INConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * While the mod is in pre-alpha: a short note in chat the first time the player enters a world after starting the game,
 * thanking them, saying it is a pre-alpha, and linking the wiki (the roadmap) and the issue tracker. Off in
 * config/immersiveatomic.cfg (welcomeMessage). Once per game start, so changing dimension or world does not repeat it.
 */
@Mod.EventBusSubscriber(modid = ImmersiveAtomic.MODID, value = Side.CLIENT)
public final class WelcomeMessage
{
	private static final String WIKI = "https://flipthunder2607.github.io/Immersive-Atomic-wiki/";
	private static final String ISSUES = "https://github.com/FlipThunder2607/Immersive-Atomic/issues";
	/** About two seconds after joining, so the chat is up and the lines are not lost among the join messages. */
	private static final int DELAY_TICKS = 40;

	private static boolean shown;
	private static int countdown = -1;

	private WelcomeMessage()
	{
	}

	@SubscribeEvent
	public static void onJoin(EntityJoinWorldEvent event)
	{
		if(!shown && countdown < 0 && event.getWorld().isRemote && event.getEntity() == Minecraft.getMinecraft().player && INConfig.welcomeMessage)
			countdown = DELAY_TICKS;
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event)
	{
		if(event.phase != TickEvent.Phase.END || countdown < 0)
			return;
		Minecraft mc = Minecraft.getMinecraft();
		if(mc.player == null)
		{
			countdown = -1;
			return;
		}
		if(countdown-- > 0)
			return;
		shown = true;
		ITextComponent tag = new TextComponentString("[Immersive Atomic] ");
		tag.getStyle().setColor(TextFormatting.GOLD);
		mc.player.sendMessage(tag.createCopy().appendSibling(new TextComponentTranslation("chat.immersiveatomic.welcome.thanks")));
		ITextComponent alpha = new TextComponentTranslation("chat.immersiveatomic.welcome.alpha");
		alpha.getStyle().setColor(TextFormatting.YELLOW);
		mc.player.sendMessage(alpha);
		mc.player.sendMessage(new TextComponentTranslation("chat.immersiveatomic.welcome.links",
				link("chat.immersiveatomic.welcome.wiki", WIKI), link("chat.immersiveatomic.welcome.issues", ISSUES)));
	}

	private static ITextComponent link(String key, String url)
	{
		ITextComponent text = new TextComponentTranslation(key);
		text.getStyle().setColor(TextFormatting.AQUA).setUnderlined(true)
				.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
				.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString(url)));
		return text;
	}
}
