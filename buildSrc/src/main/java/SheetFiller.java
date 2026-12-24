import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

/**
 * Fills the empty space around each piece of the machines' texture sheets with the piece's own edge, in the built resources only.
 * From afar the graphics card may read the texel just past a face's edge, and an empty one there is a hole in the machine. What a
 * face covers is never touched, so gratings and windows stay see-through.
 */
public final class SheetFiller
{
	/** Texels filled around a piece (the smallest mipmap's reach); samples a texel; an alpha under this is a hole in the cutout layer. */
	private static final int REACH = 16, FINE = 8, SOLID = 26;
	private static final int[][] AROUND = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
	private static final String OURS = "immersiveatomic:blocks/";

	private SheetFiller()
	{
	}

	/** Returns how many sheets changed. */
	public static int run(File assets) throws IOException
	{
		Path root = assets.toPath(), objs = root.resolve("models/block/obj");
		// material of the OBJs -> our textures, as the blockstates say; those that plain JSON models use too stay out
		Map<String, Set<String>> names = new HashMap<>();
		for(Path p : files(root.resolve("blockstates"), ".json"))
			for(Matcher m = Pattern.compile("\"#([^\"]+)\"\\s*:\\s*\"" + OURS + "([^\"]+)\"").matcher(text(p)); m.find(); )
				names.computeIfAbsent(m.group(1), k -> new HashSet<>()).add(m.group(2));
		Set<String> plain = new HashSet<>();
		for(Path p : files(root.resolve("models"), ".json"))
			if(!p.getParent().equals(objs))
				for(Matcher m = Pattern.compile(OURS + "([^\"]+)\"").matcher(text(p)); m.find(); )
					plain.add(m.group(1));

		Map<String, Set<List<Double>>> sheets = new TreeMap<>();
		for(Path p : files(objs, ".obj"))
			faces(p).forEach((material, uvs) -> {
				for(String name : names.getOrDefault(material, Collections.singleton(material)))
					sheets.computeIfAbsent(name, k -> new HashSet<>()).addAll(uvs);
			});
		int changed = 0;
		for(Map.Entry<String, Set<List<Double>>> e : sheets.entrySet())
		{
			File png = root.resolve("textures/blocks/" + e.getKey() + ".png").toFile();
			if(png.isFile() && !plain.contains(e.getKey()) && !new File(png + ".mcmeta").exists() && fill(png, e.getValue()))
				changed++;
		}
		return changed;
	}

	private static List<Path> files(Path dir, String end) throws IOException
	{
		try(Stream<Path> all = Files.walk(dir))
		{
			return all.filter(p -> p.toString().endsWith(end)).collect(Collectors.toList());
		}
	}

	private static String text(Path p) throws IOException
	{
		return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
	}

	/** Material -> its faces' UVs, u and v in turn (0 to 1, v down). */
	private static Map<String, Set<List<Double>>> faces(Path obj) throws IOException
	{
		Map<String, Set<List<Double>>> out = new HashMap<>();
		List<double[]> uvs = new ArrayList<>();
		Set<List<Double>> now = null;
		for(String line : Files.readAllLines(obj, StandardCharsets.UTF_8))
		{
			String[] p = line.trim().split("\\s+");
			if(p[0].equals("vt"))
				uvs.add(new double[]{Double.parseDouble(p[1]), 1 - Double.parseDouble(p[2])});
			else if(p[0].equals("usemtl"))
				now = out.computeIfAbsent(p[1], k -> new HashSet<>());
			else if(p[0].equals("f") && now != null)
			{
				List<Double> face = new ArrayList<>();
				for(int i = 1; i < p.length; i++)
					for(double c : uvs.get(Integer.parseInt(p[i].split("/")[1]) - 1))
						face.add(c);
				now.add(face);
			}
		}
		return out;
	}

	private static boolean fill(File png, Set<List<Double>> faces) throws IOException
	{
		BufferedImage read = ImageIO.read(png);
		int w = read.getWidth(), h = read.getHeight();
		int[] was = read.getRGB(0, 0, w, h, null, 0, w), colour = was.clone();
		boolean[] known = covered(faces, w, h);
		boolean changed = false;
		for(int ring = 0; ring < REACH; ring++)          // a ring at a time, from what was known before it
		{
			boolean[] before = known.clone();
			for(int i = 0; i < before.length; i++)
				for(int k = 0; k < AROUND.length && !known[i]; k++)
				{
					int x = i % w + AROUND[k][0], y = i / w + AROUND[k][1];
					if(x < 0 || y < 0 || x >= w || y >= h || !before[y * w + x])
						continue;
					known[i] = true;
					colour[i] = colour[y * w + x];
					if(was[i] >>> 24 < SOLID && colour[i] >>> 24 >= SOLID)
						changed = true;
					else if(was[i] >>> 24 < SOLID)
						colour[i] = was[i];
				}
		}
		if(!changed)
			return false;
		for(int i = 0; i < was.length; i++)
			if(was[i] >>> 24 >= SOLID)
				colour[i] = was[i];
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		out.setRGB(0, 0, w, h, colour, 0, w);
		return ImageIO.write(out, "png", png);
	}

	/** A little towards the middle, so that rounding does not make a face that ends on a texel's edge take the next one. */
	private static double inside(double at, double middle)
	{
		return at + Math.max(-.1, Math.min(.1, middle - at));
	}

	/** The texels some face covers, even in part. */
	private static boolean[] covered(Set<List<Double>> faces, int w, int h)
	{
		BufferedImage fine = new BufferedImage(w * FINE, h * FINE, BufferedImage.TYPE_BYTE_GRAY);
		Graphics2D g = fine.createGraphics();
		g.setColor(Color.WHITE);
		for(List<Double> face : faces)
		{
			Path2D.Double shape = new Path2D.Double();
			double u = 0, v = 0;
			for(int i = 0; i < face.size(); i += 2)
			{
				u += face.get(i) * 2 / face.size();
				v += face.get(i + 1) * 2 / face.size();
			}
			for(int i = 0; i < face.size(); i += 2)
			{
				double x = inside(face.get(i) * w, u * w) * FINE, y = inside(face.get(i + 1) * h, v * h) * FINE;
				if(i == 0)
					shape.moveTo(x, y);
				else
					shape.lineTo(x, y);
			}
			shape.closePath();
			g.fill(shape);
		}
		g.dispose();
		boolean[] out = new boolean[w * h];
		byte[] data = ((java.awt.image.DataBufferByte)fine.getRaster().getDataBuffer()).getData();
		for(int i = 0; i < data.length; i++)
			if(data[i] != 0)
				out[i / (w * FINE) / FINE * w + i % (w * FINE) / FINE] = true;
		return out;
	}
}
