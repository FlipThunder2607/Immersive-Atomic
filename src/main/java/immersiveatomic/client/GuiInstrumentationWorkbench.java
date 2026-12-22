package immersiveatomic.client;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.gui.GuiIEContainerBase;
import immersiveatomic.ImmersiveAtomic;
import immersiveatomic.common.InstrumentationWorkbenchRecipe;
import immersiveatomic.common.gui.ContainerInstrumentationWorkbench;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * The Instrumentation Workbench's interface (15/11/2026, approved as sketch v4; picture redone 13/12/2026 as sketch v5, the new bench model): the bench seen from the front and above, laid out like its
 * model. The fixed picture is our sheet (textures/gui/instrumentation_workbench_gui.png, by ferramentas/gui_bancada_in_v5_esboco.py --jogo,
 * the same numbers as ContainerInstrumentationWorkbench); IE's slot frames and wooden inventory are drawn from IE's own sheet. The blueprint's
 * family shows on the work mat, 12 a page: a click chooses (again: clears), the tooltip lists the materials it takes; the two
 * buttons at the mat's end turn the pages. No text on the screen.
 */
public class GuiInstrumentationWorkbench extends GuiIEContainerBase
{
	static final String IE = "immersiveengineering:textures/gui/refinery.png";
	static final String SHEET = ImmersiveAtomic.MODID + ":textures/gui/instrumentation_workbench_gui.png";
	static final int SHEET_SIZE = 512;
	static final int[] IE_SLOT = {35, 13, 20, 20};
	/** The paper on the drafting board: x, y, w, h on the screen; its sprite is at (0, 256) in our sheet. */
	static final int[] PAPER = {13, 31, 56, 56};
	/** The page buttons at the mat's right end: x, y (up), y (down), w, h. */
	static final int PAGE_X = 210, PAGE_UP_Y = 35, PAGE_DOWN_Y = 56, PAGE_W = 7, PAGE_H = 16;
	/** The tape's keys at the right of its two slots (22/11/2026): load over unload: x, y, w, h. */
	static final int[][] TAPE_KEYS = {{119, 2, 8, 9}, {119, 12, 8, 9}};

	final ContainerInstrumentationWorkbench container;
	int page;

	public GuiInstrumentationWorkbench(ContainerInstrumentationWorkbench container)
	{
		super(container);
		this.container = container;
		xSize = ContainerInstrumentationWorkbench.WIDTH;
		ySize = ContainerInstrumentationWorkbench.HEIGHT;
	}

	List<InstrumentationWorkbenchRecipe> recipes()
	{
		return container.tile.recipes();
	}

	/** Whether the materials on the mat (as the interface shows them) make this recipe. */
	boolean canMake(InstrumentationWorkbenchRecipe r)
	{
		return r.matches(container.tile.inventory, immersiveatomic.common.block.TileInstrumentationWorkbench.SLOT_MATERIALS,
				immersiveatomic.common.block.TileInstrumentationWorkbench.MATERIALS);
	}

	/** How many of an input the materials hold. */
	int have(IngredientStack in)
	{
		int n = 0;
		for(int s = 0; s < immersiveatomic.common.block.TileInstrumentationWorkbench.MATERIALS; s++)
		{
			ItemStack st = container.tile.inventory.getStackInSlot(immersiveatomic.common.block.TileInstrumentationWorkbench.SLOT_MATERIALS + s);
			if(!st.isEmpty() && in.matchesItemStackIgnoringSize(st))
				n += st.getCount();
		}
		return n;
	}

	int pages()
	{
		return Math.max(1, (recipes().size() + ContainerInstrumentationWorkbench.PER_PAGE - 1) / ContainerInstrumentationWorkbench.PER_PAGE);
	}

	/** The recipe index under the mouse on the mat, or -1. */
	int choiceAt(int mx, int my)
	{
		int x = mx - guiLeft - (ContainerInstrumentationWorkbench.CHOICE_X - 2), y = my - guiTop - (ContainerInstrumentationWorkbench.CHOICE_Y - 2);
		if(x < 0 || y < 0)
			return -1;
		int i = x / ContainerInstrumentationWorkbench.CHOICE_STEP, j = y / ContainerInstrumentationWorkbench.CHOICE_STEP;
		if(i >= ContainerInstrumentationWorkbench.CHOICE_COLS || j >= ContainerInstrumentationWorkbench.CHOICE_ROWS || x % ContainerInstrumentationWorkbench.CHOICE_STEP >= 20
				|| y % ContainerInstrumentationWorkbench.CHOICE_STEP >= 20)
			return -1;
		int index = page * ContainerInstrumentationWorkbench.PER_PAGE + j * ContainerInstrumentationWorkbench.CHOICE_COLS + i;
		return index < recipes().size() ? index : -1;
	}

	boolean in(int mx, int my, int x, int y, int w, int h)
	{
		return mx >= guiLeft + x && mx < guiLeft + x + w && my >= guiTop + y && my < guiTop + y + h;
	}

	@Override
	protected void mouseClicked(int mx, int my, int button) throws java.io.IOException
	{
		if(page >= pages())
			page = 0;
		for(int k = 0; k < 2; k++)
			if(button == 0 && in(mx, my, TAPE_KEYS[k][0], TAPE_KEYS[k][1], TAPE_KEYS[k][2], TAPE_KEYS[k][3]))
			{
				mc.playerController.sendEnchantPacket(container.windowId, k == 0 ? ContainerInstrumentationWorkbench.KEY_LOAD : ContainerInstrumentationWorkbench.KEY_UNLOAD);
				mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1F));
				return;
			}
		int c = choiceAt(mx, my);
		if(c >= 0 && button == 0 && (canMake(recipes().get(c)) || container.selected == c))
		{
			mc.playerController.sendEnchantPacket(container.windowId, c);
			container.selected = container.selected == c ? -1 : c;      // at once on the screen; the server confirms it
			mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1F));
			return;
		}
		if(in(mx, my, PAGE_X, PAGE_UP_Y, PAGE_W, PAGE_H) && page > 0 || in(mx, my, PAGE_X, PAGE_DOWN_Y, PAGE_W, PAGE_H) && page < pages() - 1)
		{
			page += in(mx, my, PAGE_X, PAGE_UP_Y, PAGE_W, PAGE_H) ? -1 : 1;
			mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1F));
			return;
		}
		super.mouseClicked(mx, my, button);
	}

	void frame(int x, int y)
	{
		drawTexturedModalRect(guiLeft + x, guiTop + y, IE_SLOT[0], IE_SLOT[1], IE_SLOT[2], IE_SLOT[3]);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my)
	{
		if(page >= pages())
			page = 0;
		GlStateManager.color(1, 1, 1, 1);
		GlStateManager.enableBlend();
		ClientUtils.bindTexture(SHEET);
		Gui.drawModalRectWithCustomSizedTexture(guiLeft, guiTop, 0, 0, xSize, ySize, SHEET_SIZE, SHEET_SIZE);
		// the sepia paper on the drafting board only with a blueprint in the bench (the board is bare without one)
		if(!container.tile.inventory.getStackInSlot(immersiveatomic.common.block.TileInstrumentationWorkbench.SLOT_BLUEPRINT).isEmpty())
			Gui.drawModalRectWithCustomSizedTexture(guiLeft + PAPER[0], guiTop + PAPER[1], 0, 256, PAPER[2], PAPER[3], SHEET_SIZE, SHEET_SIZE);
		ClientUtils.bindTexture(IE);
		drawTexturedModalRect(guiLeft + ContainerInstrumentationWorkbench.INV_X - 8, guiTop + ContainerInstrumentationWorkbench.INV_Y - 8, 0, 77, 176, 89);
		GuiGraphite.ieTint();
		for(int s = 0; s < ContainerInstrumentationWorkbench.BENCH_SLOTS; s++)
		{
			Slot slot = container.inventorySlots.get(s);
			frame(slot.xPos - 2, slot.yPos - 2);
		}
		for(int j = 0; j < ContainerInstrumentationWorkbench.CHOICE_ROWS; j++)
			for(int i = 0; i < ContainerInstrumentationWorkbench.CHOICE_COLS; i++)
				frame(ContainerInstrumentationWorkbench.CHOICE_X - 2 + i * ContainerInstrumentationWorkbench.CHOICE_STEP, ContainerInstrumentationWorkbench.CHOICE_Y - 2 + j * ContainerInstrumentationWorkbench.CHOICE_STEP);
		GuiGraphite.endTint();
		GlStateManager.color(1, 1, 1, 1);
		// the family's items on the mat; the chosen one framed in white, the one under the mouse lit
		List<InstrumentationWorkbenchRecipe> r = recipes();
		RenderHelper.enableGUIStandardItemLighting();
		for(int k = 0; k < ContainerInstrumentationWorkbench.PER_PAGE; k++)
		{
			int index = page * ContainerInstrumentationWorkbench.PER_PAGE + k;
			if(index >= r.size())
				break;
			int x = guiLeft + ContainerInstrumentationWorkbench.CHOICE_X + (k % ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			int y = guiTop + ContainerInstrumentationWorkbench.CHOICE_Y + (k / ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			itemRender.renderItemAndEffectIntoGUI(r.get(index).output, x, y);
			itemRender.renderItemOverlayIntoGUI(fontRenderer, r.get(index).output, x, y, null);
		}
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		// what the materials cannot make yet: dimmed
		for(int k = 0; k < ContainerInstrumentationWorkbench.PER_PAGE; k++)
		{
			int index = page * ContainerInstrumentationWorkbench.PER_PAGE + k;
			if(index >= r.size())
				break;
			if(canMake(r.get(index)))
				continue;
			int x = guiLeft + ContainerInstrumentationWorkbench.CHOICE_X + (k % ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			int y = guiTop + ContainerInstrumentationWorkbench.CHOICE_Y + (k / ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			drawRect(x, y, x + 16, y + 16, 0xa0303236);
		}
		int sel = container.selected;
		if(sel >= page * ContainerInstrumentationWorkbench.PER_PAGE && sel < (page + 1) * ContainerInstrumentationWorkbench.PER_PAGE && sel < r.size())
		{
			int k = sel - page * ContainerInstrumentationWorkbench.PER_PAGE;
			int x = guiLeft + ContainerInstrumentationWorkbench.CHOICE_X - 3 + (k % ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			int y = guiTop + ContainerInstrumentationWorkbench.CHOICE_Y - 3 + (k / ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			drawRect(x, y, x + 22, y + 1, 0xffffffff);
			drawRect(x, y + 21, x + 22, y + 22, 0xffffffff);
			drawRect(x, y, x + 1, y + 22, 0xffffffff);
			drawRect(x + 21, y, x + 22, y + 22, 0xffffffff);
		}
		int hover = choiceAt(mx, my);
		if(hover >= 0)
		{
			int k = hover - page * ContainerInstrumentationWorkbench.PER_PAGE;
			int x = guiLeft + ContainerInstrumentationWorkbench.CHOICE_X + (k % ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			int y = guiTop + ContainerInstrumentationWorkbench.CHOICE_Y + (k / ContainerInstrumentationWorkbench.CHOICE_COLS) * ContainerInstrumentationWorkbench.CHOICE_STEP;
			drawRect(x, y, x + 16, y + 16, 0x80ffffff);
		}
		// the page buttons grey out when there is nowhere to go
		if(page == 0)
			drawRect(guiLeft + PAGE_X, guiTop + PAGE_UP_Y, guiLeft + PAGE_X + PAGE_W, guiTop + PAGE_UP_Y + PAGE_H, 0x90202020);
		if(page >= pages() - 1)
			drawRect(guiLeft + PAGE_X, guiTop + PAGE_DOWN_Y, guiLeft + PAGE_X + PAGE_W, guiTop + PAGE_DOWN_Y + PAGE_H, 0x90202020);
		GlStateManager.enableDepth();
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks)
	{
		super.drawScreen(mx, my, partialTicks);
		int c = choiceAt(mx, my);
		if(c >= 0)
		{
			InstrumentationWorkbenchRecipe r = recipes().get(c);
			List<String> tip = new ArrayList<>();
			tip.add(r.output.getRarity().color + r.output.getDisplayName() + (r.output.getCount() > 1 ? " x" + r.output.getCount() : ""));
			boolean ok = canMake(r);
			tip.add("§7" + I18n.format(ok ? "gui.immersiveatomic.instrumentation_workbench.takes" : "gui.immersiveatomic.instrumentation_workbench.missing"));
			for(IngredientStack in : r.inputs)
			{
				ItemStack ex = in.getExampleStack();
				int got = have(in);
				String name = ex.isEmpty() ? (in.oreName != null ? in.oreName : "?") : ex.getDisplayName();
				tip.add((got >= in.inputSize ? "§a " : "§c ") + Math.min(got, in.inputSize) + "/" + in.inputSize + " " + name);
			}
			if(ok || container.selected == c)
				tip.add("§8" + I18n.format(container.selected == c ? "gui.immersiveatomic.instrumentation_workbench.clear" : "gui.immersiveatomic.instrumentation_workbench.choose"));
			drawHoveringText(tip, mx, my, fontRenderer);
		}
		else if(in(mx, my, TAPE_KEYS[0][0], TAPE_KEYS[0][1], TAPE_KEYS[0][2], TAPE_KEYS[0][3]))
			drawHoveringText(java.util.Arrays.asList(I18n.format("gui.immersiveatomic.instrumentation_workbench.load"), "§7" + I18n.format("gui.immersiveatomic.instrumentation_workbench.tapes_blueprint")), mx, my, fontRenderer);
		else if(in(mx, my, TAPE_KEYS[1][0], TAPE_KEYS[1][1], TAPE_KEYS[1][2], TAPE_KEYS[1][3]))
			drawHoveringText(java.util.Arrays.asList(I18n.format("gui.immersiveatomic.instrumentation_workbench.unload"), "§7" + I18n.format("gui.immersiveatomic.instrumentation_workbench.tapes_blueprint")), mx, my, fontRenderer);
		else if(in(mx, my, PAGE_X, PAGE_UP_Y, PAGE_W, PAGE_DOWN_Y + PAGE_H - PAGE_UP_Y) && pages() > 1)
			drawHoveringText(java.util.Collections.singletonList(I18n.format("gui.immersiveatomic.instrumentation_workbench.page", page + 1, pages())), mx, my, fontRenderer);
	}
}
