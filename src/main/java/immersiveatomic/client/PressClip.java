package immersiveatomic.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Pellet Press' Blockbench clip (models/block/obj/pellet_press_clip.json, written by ferramentas/prensa_preparo_jogo.py), played
 * in the game (09/12/2026). Each moving part keeps its keyframes in Blockbench's own values (bb units, degrees); here they become
 * transforms in the OBJ's space. The OBJ holds every part posed at the clip's rest time without its scale, so a part is drawn with
 * its chain at the time asked, times the inverse of its chain at rest.
 * <p>
 * The clip plays over the lot ({@link #time}): a full lot at the modules' pace takes the clip's own time.
 * Groups turned at rest above a moving one come as parts too (no keys), as they set its axes.
 */
public final class PressClip
{
	/** The clip's work ends here; a full lot at the modules' pace lasts as long (PelletPressRecipe's times). */
	static final float PRESSED = 38.3f;

	public static final class Part
	{
		public final String key;
		Part parent;
		final float[] pivot, turned;
		final float[][] position, rotation, scale;
		final float[] restInverse;
		/** Moves only when the lot came in a drum. */
		boolean drum;

		Part(String key, JsonObject o, Part parent, float rest)
		{
			this.key = key;
			this.parent = parent;
			pivot = floats(o.getAsJsonArray("pivot"));
			position = keys(o, "position");
			rotation = keys(o, "rotation");
			scale = keys(o, "scale");
			turned = o.has("rest") ? floats(o.getAsJsonArray("rest")) : new float[3];
			String name = o.get("name").getAsString();
			drum = parent != null && parent.drum || name.equals("tambor") || name.equals("tremonha") || name.equals("pistao-do-tambor")
					|| name.startsWith("lamina-");
			restInverse = rigidInverse(chain(rest, false));
		}

		/** The part and its parents at clip time t, in the OBJ's space. */
		float[] chain(float t, boolean scaled)
		{
			float[] own = local(t, scaled);
			return parent == null ? own : mul(parent.chain(t, scaled), own);
		}

		float[] local(float t, boolean scaled)
		{
			float[] p = sample(position, t, 0), a = sample(rotation, t, 0), s = scaled ? sample(scale, t, 1) : ONE;
			// Blockbench adds the clip's turn to the group's own, one Euler
			float[] r = {turned[0] + a[0], turned[1] + a[1], turned[2] + a[2]};
			// Blockbench x, y, z -> the OBJ: x along -z, y along y, z along x; half a block a unit
			float[] m = translation(pivot[0] + p[2] / 2, pivot[1] + p[1] / 2, pivot[2] - p[0] / 2);
			m = mul(m, rotationAbout(1, 0, 0, r[2]));
			m = mul(m, rotationAbout(0, 1, 0, r[1]));
			m = mul(m, rotationAbout(0, 0, -1, r[0]));
			m = mul(m, scaling(s[2], s[1], s[0]));
			return mul(m, translation(-pivot[0], -pivot[1], -pivot[2]));
		}

		/** False while the part (or a parent) is shrunk to nothing. */
		boolean shown(float t)
		{
			for(Part p = this; p != null; p = p.parent)
			{
				float[] s = sample(p.scale, t, 1);
				if(Math.abs(s[0]) < 1e-3 || Math.abs(s[1]) < 1e-3 || Math.abs(s[2]) < 1e-3)
					return false;
			}
			return true;
		}

		/** Column-major, for OpenGL: the part's move from where the OBJ holds it. */
		public float[] gl(float t)
		{
			float[] m = mul(chain(t, true), restInverse), out = new float[16];
			for(int i = 0; i < 4; i++)
				for(int j = 0; j < 4; j++)
					out[j * 4 + i] = m[i * 4 + j];
			return out;
		}
	}

	public final List<Part> parts = new ArrayList<>();
	final float rest;

	public PressClip(JsonObject json)
	{
		rest = json.get("rest").getAsFloat();
		Map<String, Part> byKey = new LinkedHashMap<>();
		for(Map.Entry<String, JsonElement> e : json.getAsJsonObject("parts").entrySet())
		{
			JsonObject o = e.getValue().getAsJsonObject();
			Part parent = o.get("parent").isJsonNull() ? null : byKey.get(o.get("parent").getAsString());
			Part p = new Part(e.getKey(), o, parent, rest);
			byKey.put(e.getKey(), p);
			parts.add(p);
		}
	}

	/** The clip time a part shows: the lot's progress over the clip (need 0: no lot, at rest). A lot of loose powder leaves the drum still. */
	public float time(Part part, float work, int need, boolean drum)
	{
		if(need <= 0 || work >= need || part.drum && !drum)
			return rest;
		return PRESSED * work / need;
	}

	// ---------- keyframes ----------
	private static final float[] ONE = {1, 1, 1};

	static float[][] keys(JsonObject o, String channel)
	{
		if(!o.has(channel))
			return null;
		JsonArray a = o.getAsJsonArray(channel);
		float[][] k = new float[a.size()][];
		for(int i = 0; i < k.length; i++)
			k[i] = floats(a.get(i).getAsJsonArray());
		return k;
	}

	static float[] floats(JsonArray a)
	{
		float[] f = new float[a.size()];
		for(int i = 0; i < f.length; i++)
			f[i] = a.get(i).getAsFloat();
		return f;
	}

	/** Keys: {time, x, y, z, step}; linear between them, held after a step key. */
	static float[] sample(float[][] keys, float t, float none)
	{
		if(keys == null)
			return none == 1 ? ONE : new float[3];
		if(t <= keys[0][0])
			return new float[]{keys[0][1], keys[0][2], keys[0][3]};
		for(int i = 0; i < keys.length - 1; i++)
		{
			float[] a = keys[i], b = keys[i + 1];
			if(t < b[0])
			{
				float u = a[4] != 0 || b[0] <= a[0] ? 0 : (t - a[0]) / (b[0] - a[0]);
				return new float[]{a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u, a[3] + (b[3] - a[3]) * u};
			}
		}
		float[] z = keys[keys.length - 1];
		return new float[]{z[1], z[2], z[3]};
	}

	// ---------- 4x4, row-major ----------
	static float[] translation(float x, float y, float z)
	{
		return new float[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1};
	}

	static float[] scaling(float x, float y, float z)
	{
		return new float[]{x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0, 0, 0, 0, 1};
	}

	static float[] rotationAbout(float x, float y, float z, float degrees)
	{
		if(degrees == 0)
			return translation(0, 0, 0);
		double a = Math.toRadians(degrees);
		float c = (float)Math.cos(a), s = (float)Math.sin(a), k = 1 - c;
		return new float[]{x * x * k + c, x * y * k - z * s, x * z * k + y * s, 0, y * x * k + z * s, y * y * k + c, y * z * k - x * s, 0,
				z * x * k - y * s, z * y * k + x * s, z * z * k + c, 0, 0, 0, 0, 1};
	}

	static float[] mul(float[] a, float[] b)
	{
		float[] m = new float[16];
		for(int i = 0; i < 4; i++)
			for(int j = 0; j < 4; j++)
				m[i * 4 + j] = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j] + a[i * 4 + 3] * b[12 + j];
		return m;
	}

	/** A turn and a move (no scale): the turn transposed, the move turned back. */
	static float[] rigidInverse(float[] m)
	{
		float[] r = new float[16];
		for(int i = 0; i < 3; i++)
			for(int j = 0; j < 3; j++)
				r[i * 4 + j] = m[j * 4 + i];
		for(int i = 0; i < 3; i++)
			r[i * 4 + 3] = -(r[i * 4] * m[3] + r[i * 4 + 1] * m[7] + r[i * 4 + 2] * m[11]);
		r[15] = 1;
		return r;
	}
}
