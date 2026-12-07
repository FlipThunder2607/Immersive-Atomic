package immersiveatomic.client;

import java.text.Normalizer;
import java.util.Locale;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;

/** The consoles' own letters (capitals without accents, digits): one row of white 6 x 6 cells on each console's sheet, tinted here. */
final class PhosphorText
{
	private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789%/-:", WIDTHS = "4444444434445544444545545443444444445331";

	static int width(String s)
	{
		int w = -1;
		for(int k = 0; k < s.length(); k++)
		{
			int i = CHARS.indexOf(s.charAt(k));
			w += i < 0 ? 3 : WIDTHS.charAt(i) - '0' + 1;
		}
		return w;
	}

	/** The sheet must be bound; v is the letters' row on it. */
	static void draw(String s, int x, int y, int argb, int v, int sheetW, int sheetH)
	{
		GlStateManager.color((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, 1);
		for(int k = 0; k < s.length(); k++)
		{
			int i = CHARS.indexOf(s.charAt(k)), w = i < 0 ? 2 : WIDTHS.charAt(i) - '0';
			if(i >= 0)
				Gui.drawModalRectWithCustomSizedTexture(x, y, i * 6, v, w, 6, sheetW, sheetH);
			x += w + 1;
		}
	}

	/** An item's name in these letters, or null when they cannot write it (another alphabet). */
	static String of(String name)
	{
		String s = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}+|\u00a7.", "").toUpperCase(Locale.ROOT);
		for(int k = 0; k < s.length(); k++)
			if(Character.isLetter(s.charAt(k)) && CHARS.indexOf(s.charAt(k)) < 0)
				return null;
		return s;
	}

	/** One line, or two that fit, broken between words. */
	static String[] lines(String s, int w)
	{
		if(width(s) <= w)
			return new String[]{s};
		for(int at = s.lastIndexOf(' '); at > 0; at = s.lastIndexOf(' ', at - 1))
			if(width(s.substring(0, at)) <= w)
				return new String[]{s.substring(0, at), cut(s.substring(at + 1), w)};
		return new String[]{cut(s, w)};
	}

	private static String cut(String s, int w)
	{
		while(width(s) > w)
			s = s.substring(0, s.length() - 1);
		return s.trim();
	}

	private PhosphorText()
	{
	}
}
