package immersiveatomic.client;

import java.util.List;
import java.util.function.Supplier;

import blusunrize.lib.manual.ManualInstance;
import blusunrize.lib.manual.ManualPages;
import blusunrize.lib.manual.gui.GuiManual;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;

/**
 * A machine's table at the end of its manual entry (22/12/2026, the user): IE's own table page, its rows read from
 * ie.manual.entry.&lt;key&gt;.rows (rows split by &lt;br&gt;, columns by |) each time it opens, so the figures follow
 * the config and the language. The first column never wraps: keep it to one short word.
 */
public class ManualTable extends ManualPages
{
	final Supplier<Object[]> figures;
	ManualPages.Table table;

	public ManualTable(ManualInstance manual, String key, Supplier<Object[]> figures)
	{
		super(manual, key);
		this.figures = figures;
	}

	@Override
	public void initPage(GuiManual gui, int x, int y, List<GuiButton> buttons)
	{
		String[] rows = I18n.format("ie.manual.entry." + text + ".rows", figures.get()).split("<br>");
		String[][] cells = new String[rows.length][];
		for(int i = 0; i < rows.length; i++)
			cells[i] = rows[i].replace("%", "%%").split("\\|");   // IE formats every cell once more
		table = new ManualPages.Table(manual, text, cells, true);
		table.initPage(gui, x, y, buttons);
	}

	@Override
	public void renderPage(GuiManual gui, int x, int y, int mx, int my)
	{
		if(table != null)
			table.renderPage(gui, x, y, mx, my);
	}

	@Override
	public boolean listForSearch(String searchTag)
	{
		return false;
	}
}
