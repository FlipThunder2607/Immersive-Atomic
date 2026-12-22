package immersiveatomic.client;

import java.math.BigDecimal;

/**
 * The mirrored side of a machine's OBJ, made from the normal one: z becomes 1 - z and every face is wound the other way.
 * The jar leaves the exported _mirrored.obj files out; ObjMirrorTest checks that they say the same as this.
 * No Minecraft classes here, so it can be tested on its own. Our exporters write no normals (vn).
 */
public final class ObjMirror
{
	private ObjMirror()
	{
	}

	public static String mirror(String obj)
	{
		StringBuilder out = new StringBuilder(obj.length());
		for(String line : obj.split("\r?\n"))
		{
			String[] p = line.trim().split("\\s+");
			if(p[0].equals("v"))
				out.append("v ").append(p[1]).append(' ').append(p[2]).append(' ').append(BigDecimal.ONE.subtract(new BigDecimal(p[3])).toPlainString());
			else if(p[0].equals("f"))
			{
				out.append('f');
				for(int i = p.length - 1; i > 0; i--)
					out.append(' ').append(p[i]);
			}
			else
				out.append(line);
			out.append('\n');
		}
		return out.toString();
	}
}
