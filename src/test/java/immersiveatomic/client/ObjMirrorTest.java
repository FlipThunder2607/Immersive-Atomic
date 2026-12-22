package immersiveatomic.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Run by the objMirrorTest Gradle task (part of check). The jar leaves the _mirrored.obj files out, so each one the
 * exporters wrote has to be the mirror ObjMirror makes: same faces, in the same order, with the same materials.
 */
public class ObjMirrorTest
{
	/** The exporters round to 5 or 6 decimals before or after mirroring. */
	static final double TOLERANCE = 2e-4;

	public static void main(String[] args) throws IOException
	{
		Path models = Paths.get(args[0]);
		List<Path> mirrored;
		try(Stream<Path> s = Files.walk(models))
		{
			mirrored = s.filter(p -> p.toString().endsWith("_mirrored.obj")).sorted().collect(Collectors.toList());
		}
		if(mirrored.isEmpty())
			throw new AssertionError("no mirrored models in " + models.toAbsolutePath());
		for(Path file : mirrored)
		{
			String name = file.getFileName().toString(), base = name.replace("_mirrored.obj", "");
			compare(name, faces(ObjMirror.mirror(read(file.resolveSibling(base + ".obj")))), faces(read(file)));
			if(!read(file.resolveSibling(base + ".mtl")).equals(read(file.resolveSibling(base + "_mirrored.mtl"))))
				throw new AssertionError(name + ": its .mtl is not the normal model's");
		}
		System.out.println("ObjMirrorTest OK (" + mirrored.size() + " models)");
	}

	static String read(Path p) throws IOException
	{
		return new String(Files.readAllBytes(p), StandardCharsets.UTF_8).replace("\r", "");
	}

	static void compare(String name, List<Object[]> made, List<Object[]> exported)
	{
		if(made.size() != exported.size())
			throw new AssertionError(name + ": " + made.size() + " faces made, " + exported.size() + " exported");
		for(int i = 0; i < made.size(); i++)
		{
			double[] a = (double[])made.get(i)[1], b = (double[])exported.get(i)[1];
			boolean same = made.get(i)[0].equals(exported.get(i)[0]) && a.length == b.length;
			for(int k = 0; same && k < a.length; k++)
				same = Math.abs(a[k] - b[k]) <= TOLERANCE;
			if(!same)
				throw new AssertionError(name + ": face " + i + " is not the mirror of the normal model's; export the machine again");
		}
	}

	/** Every face as {"group|material", x y z u v of each corner}. */
	static List<Object[]> faces(String obj)
	{
		List<double[]> v = new ArrayList<>(), vt = new ArrayList<>();
		List<Object[]> out = new ArrayList<>();
		String group = "", material = "";
		for(String line : obj.split("\n"))
		{
			String[] p = line.trim().split("\\s+");
			switch(p[0])
			{
				case "v": v.add(numbers(p, 3)); break;
				case "vt": vt.add(numbers(p, 2)); break;
				case "g": group = line; break;
				case "usemtl": material = line; break;
				case "f":
					double[] c = new double[(p.length - 1) * 5];
					for(int i = 1; i < p.length; i++)
					{
						String[] at = p[i].split("/");
						System.arraycopy(v.get(Integer.parseInt(at[0]) - 1), 0, c, (i - 1) * 5, 3);
						System.arraycopy(vt.get(Integer.parseInt(at[1]) - 1), 0, c, (i - 1) * 5 + 3, 2);
					}
					out.add(new Object[]{group + "|" + material, c});
					break;
				case "vn": throw new AssertionError("ObjMirror does not turn normals");
				default:
			}
		}
		return out;
	}

	static double[] numbers(String[] p, int n)
	{
		double[] d = new double[n];
		for(int i = 0; i < n; i++)
			d[i] = Double.parseDouble(p[i + 1]);
		return d;
	}
}
