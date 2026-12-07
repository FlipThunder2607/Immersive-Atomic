package immersiveatomic.client;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where every moving piece of the Reconversion Unit's cabin is at one second of its 40 s cycle (DrumCycle has the fillings' times). The space
 * is the one the animation was designed in: two units a block, x to the viewer's left, y up, z to the back; the long model's x is this
 * less SHIFT. The model holds the pieces as they stand at REST, so each is drawn moved from there. No Minecraft classes.
 */
final class ReconversionPose
{
	static final double SHIFT = 1.2, REST = 10.15;
	/** A pixel of the drum's icon; the drum at the hatch and under the nozzle; its base and centre; the hatch's half width; the lift's travel. */
	static final double PX = .78 / 14, X0 = -5.85, X1 = -4.6, Y = 3.478, Z = .6, R = .33, SINK = .86;
	/** The arm: its axis, the lid's shelf, shoulder height, the two links; the lid's screw. */
	static final double VX = -5.25, VZ = .05, LX = -6.39, LZ = -.06, SY = 4.92, A = .69, B = .65, SCREW = 1.2 * PX;
	static final double YAW_LID = Math.atan2(LZ - VZ, LX - VX), YAW_DRUM = Math.atan2(Z - VZ, X0 - VX) - 2 * Math.PI,
			REACH_LID = Math.hypot(LX - VX, LZ - VZ), REACH_DRUM = Math.hypot(X0 - VX, Z - VZ);
	static final double HIGH = 4.58, NEAR = 4.48, LABEL_X = X1 + .5 * PX, LABEL_Y = Y + 6.5 * PX, TRAY = Y + .315;
	/** The arm's two jobs between fillings, the label and the tray's vacuum: second, yaw, reach, wrist height, tool turned forward. */
	static final double[][][] JOBS = {
			{{10.3, YAW_LID, REACH_LID, HIGH, 0}, key(11.2, -5.2, -.45, NEAR, 0, false), key(11.6, -5.2, -.45, 3.948, 0, false), key(11.7, -5.2, -.45, 3.948, 0, false),
					key(12.1, -5.2, -.45, 4.4, 0, false), key(12.6, -4.85, -.3, 4.3, .6, false), key(13.05, LABEL_X, -.14, LABEL_Y, 1, false), key(13.4, LABEL_X, .02, LABEL_Y, 1, false),
					key(13.5, LABEL_X, .02, LABEL_Y, 1, false), key(13.8, LABEL_X, -.14, LABEL_Y, 1, false), key(14.2, -4.9, -.4, 4.4, .4, false), {15, YAW_LID, REACH_LID, HIGH, 0}},
			{{20.2, YAW_LID, REACH_LID, HIGH, 0}, key(21, -5.36, .44, NEAR, 0, true), key(21.3, -5.36, .44, TRAY, 0, true), key(21.8, -5.33, .69, TRAY, 0, true),
					key(22.3, -5.24, .44, TRAY, 0, true), key(22.8, -5.21, .69, TRAY, 0, true), key(23.3, -5.12, .44, TRAY, 0, true), key(23.8, -5.09, .69, TRAY, 0, true),
					key(24.1, -5.09, .69, NEAR, 0, true), {24.9, YAW_LID, REACH_LID, HIGH, 0}}};

	/** Each piece's place, as 3 x 4 matrices by rows. */
	final Map<String, double[]> at = new LinkedHashMap<>();
	/** The nozzle's tip and the powder's surface over the drum's base; the drum's and the hand's places. */
	double tip, surface;
	double[] drum, hand;

	static double[] key(double s, double x, double z, double y, double turned, boolean back)
	{
		return new double[]{s, Math.atan2(z - VZ, x - VX) - (back ? 2 * Math.PI : 0), Math.hypot(x - VX, z - VZ), y, turned};
	}

	/** Goes smoothly from 0 to 1 between two seconds. */
	static double e(double s, double a, double b)
	{
		double t = Math.max(0, Math.min(1, (s - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	static double mix(double a, double b, double t)
	{
		return a + (b - a) * t;
	}

	static double[] job(double s)
	{
		for(double[][] j : JOBS)
			if(s > j[0][0] && s < j[j.length - 1][0])
			{
				int i = 0;
				while(s > j[i + 1][0])
					i++;
				double t = e(s, j[i][0], j[i + 1][0]);
				return new double[]{mix(j[i][1], j[i + 1][1], t), mix(j[i][2], j[i + 1][2], t), mix(j[i][3], j[i + 1][3], t), mix(j[i][4], j[i + 1][4], t)};
			}
		return null;
	}

	/** fill: how full the drum is, 0..1. */
	ReconversionPose set(double s, double fill)
	{
		double open = e(s, 0, .7) - e(s, 5.4, 6) + e(s, 31.1, 31.8) - e(s, 38.6, 39.2), up = e(s, .7, 2) - e(s, 4.7, 5.4) + e(s, 31.8, 32.8) - e(s, 37.4, 38.6),
				go = e(s, 3.9, 4.9) - e(s, 32.8, 34), undo = e(s, 2.75, 3.5), done = e(s, 35.1, 36.2), screw = s < 20 ? undo : 1 - done, spin = 2 * Math.PI * (undo + done);
		at.put("leaf_a", move(0, 0, -open * (R + .01)));
		at.put("leaf_b", move(0, 0, open * (R + .01)));
		at.put("lift", move(0, Y - SINK * (1 - up), 0));
		double x = mix(X0, X1, go), dy = s < 2.5 || s > 37.3 ? -SINK * (1 - up) : 0, loose = .08 * (1 - e(s, 2, 2.4) + e(s, 36.9, 37.3));
		drum = move(x, Y + dy, Z);
		at.put("drum", drum);
		for(int i = 0; i < 4; i++)
		{
			double k = i * .08;
			at.put("clamp_" + i, mul(drum, mul(turn(1, (2 * i + 1) * Math.PI / 4), mul(move(0, 12.1 * PX, -4.75 * PX), turn(0, -2.05 * (e(s, 2.4 + k, 2.6 + k) - e(s, 36.2 + k, 36.38 + k)))))));
		}
		at.put("carriage", move(x, 0, 0));
		at.put("finger_a", move(x - loose, 0, 0));
		at.put("finger_b", move(x + loose, 0, 0));
		tip = 4.3 - .2 * (e(s, 5, 5.4) - e(s, 32.3, 32.7));
		at.put("nozzle", move(0, tip, 0));
		surface = PX + 9.8 * PX * fill;
		at.put("powder", mul(drum, move(0, surface, 0)));

		double turn = e(s, 1.2, 2) - e(s, 3.9, 4.6) + e(s, 33.9, 34.7) - e(s, 37.2, 38);
		double[] job = job(s);
		double yaw = job != null ? job[0] : mix(YAW_LID, YAW_DRUM, turn), reach = job != null ? job[1] : mix(REACH_LID, REACH_DRUM, turn);
		double high = 4.28 + .06 * Math.min(1, turn * 3), lidH = 2 * PX, shelf = 3.99 + SCREW + lidH, onDrum = Y + 14 * PX + SCREW * screw;
		double c = job != null ? job[2] - .3 : high - (high - onDrum) * (e(s, 2, 2.4) - e(s, 3.5, 3.9) + e(s, 34.7, 35.1) - e(s, 36.8, 37.2))
				- (high - shelf) * (e(s, 4.6, 4.95) - e(s, 5.05, 5.4) + e(s, 31.7, 32.2) - e(s, 32.3, 32.8));
		double[] arm = mul(move(VX, 0, VZ), turn(1, -yaw));
		at.put("arm", arm);
		double wy = c + .3 - SY, d = Math.hypot(reach, wy), t1 = Math.atan2(wy, reach) + Math.acos(Math.max(-1, Math.min(1, (A * A + d * d - B * B) / (2 * A * d))));
		double ex = A * Math.cos(t1), ey = A * Math.sin(t1), t2 = Math.atan2(wy - ey, reach - ex);
		at.put("link_1", mul(arm, mul(move(0, SY, 0), turn(2, t1))));
		at.put("link_2", mul(arm, mul(move(ex, SY + ey, 0), turn(2, t2))));
		hand = mul(arm, mul(move(reach, c + .3, 0), job != null ? forward(yaw, job[3]) : turn(1, spin)));
		at.put("wrist", hand);
		double[] lid = s > 2.45 && s < 5 || s > 32.25 && s < 36.75 ? move(VX + reach * Math.cos(yaw), c - lidH, VZ + reach * Math.sin(yaw))
				: s >= 5 && s <= 32.25 ? move(LX, 3.99 + SCREW, LZ) : mul(drum, move(0, 12 * PX, 0));
		at.put("lid", mul(lid, turn(1, spin)));

		// the cable along the arm, with its slack at the joints, and the piston
		double tm = (t1 + t2) / 2, mx = ex - .12 * Math.sin(tm), my = SY + ey + .12 * Math.cos(tm);
		double[] a = on(0, SY, t1, .12, .09), b = on(0, SY, t1, A - .14, .09), f = on(ex, SY + ey, t2, .16, .072), g = on(ex, SY + ey, t2, B - .14, .072), p = on(0, SY, t1, .4, -.06);
		at.put("cable_0", between(arm, -.1, SY + .02, a[0], a[1], .022));
		at.put("cable_1", between(arm, b[0], b[1], mx, my, .024));
		at.put("cable_2", between(arm, mx, my, f[0], f[1], .024));
		at.put("cable_3", between(arm, g[0], g[1], reach, c + .38, .02));
		double px = mix(.02, p[0], .6), py = mix(SY - .17, p[1], .6);
		at.put("piston", between(arm, .02, SY - .17, px, py, .036));
		at.put("rod", between(arm, px, py, p[0], p[1], .018));
		at.put("pinion", mul(move(VX + .385, 0, VZ), turn(1, -3.1 * yaw)));
		// the carriage's cable chain
		double xf = -4.25, xl = (xf + x - 1.75) / 2;
		at.put("chain_low", mul(move((xf + xl) / 2, 3.845, 1.18), stretch(xf - xl)));
		at.put("chain_up", mul(move((x + xl) / 2, 3.955, 1.18), stretch(x - xl)));
		at.put("chain_end", move(xl - .02, 3.9, 1.18));
		return this;
	}

	static double[] on(double x, double y, double t, double along, double off)
	{
		return new double[]{x + along * Math.cos(t) - off * Math.sin(t), y + along * Math.sin(t) + off * Math.cos(t)};
	}

	/** A unit long piece stretched between two points of the arm's plane. */
	static double[] between(double[] arm, double x0, double y0, double x1, double y1, double r)
	{
		return mul(arm, mul(move((x0 + x1) / 2, (y0 + y1) / 2, 0), mul(turn(2, Math.atan2(y1 - y0, x1 - x0)), stretch(Math.hypot(x1 - x0, y1 - y0) + r))));
	}

	/** The hand turned a share of the way from hanging down to pointing at the drum (a quaternion slerp). */
	static double[] forward(double yaw, double t)
	{
		double h = Math.sqrt(.5), cy = Math.cos(yaw / 2), sy = Math.sin(yaw / 2);
		double qx = -h * cy, qy = h * sy, qz = h * sy, qw = h * cy;          // about y by yaw, after about x by -90
		if(qw < 0)
		{
			qx = -qx;
			qy = -qy;
			qz = -qz;
			qw = -qw;
		}
		double half = Math.acos(Math.min(1, qw)), sin = Math.sin(half);
		if(t <= 0 || sin < 1e-6)
			return move(0, 0, 0);
		double k = Math.sin(t * half) / sin;
		qx *= k;
		qy *= k;
		qz *= k;
		qw = Math.cos(t * half);
		return new double[]{1 - 2 * (qy * qy + qz * qz), 2 * (qx * qy - qz * qw), 2 * (qx * qz + qy * qw), 0,
				2 * (qx * qy + qz * qw), 1 - 2 * (qx * qx + qz * qz), 2 * (qy * qz - qx * qw), 0,
				2 * (qx * qz - qy * qw), 2 * (qy * qz + qx * qw), 1 - 2 * (qx * qx + qy * qy), 0};
	}

	// ---------- 3 x 4 matrices ----------
	static double[] move(double x, double y, double z)
	{
		return new double[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z};
	}

	static double[] stretch(double x)
	{
		return new double[]{x, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
	}

	static double[] turn(int axis, double t)
	{
		double c = Math.cos(t), s = Math.sin(t);
		return axis == 0 ? new double[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0} : axis == 1 ? new double[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0}
				: new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0};
	}

	static double[] mul(double[] a, double[] b)
	{
		double[] m = new double[12];
		for(int r = 0; r < 3; r++)
			for(int c = 0; c < 4; c++)
				m[r * 4 + c] = a[r * 4] * b[c] + a[r * 4 + 1] * b[4 + c] + a[r * 4 + 2] * b[8 + c] + (c == 3 ? a[r * 4 + 3] : 0);
		return m;
	}

	static double[] inverse(double[] m)
	{
		double c0 = m[5] * m[10] - m[6] * m[9], c1 = m[6] * m[8] - m[4] * m[10], c2 = m[4] * m[9] - m[5] * m[8], d = 1 / (m[0] * c0 + m[1] * c1 + m[2] * c2);
		double[] i = {c0 * d, (m[2] * m[9] - m[1] * m[10]) * d, (m[1] * m[6] - m[2] * m[5]) * d, 0, c1 * d, (m[0] * m[10] - m[2] * m[8]) * d, (m[2] * m[4] - m[0] * m[6]) * d, 0,
				c2 * d, (m[1] * m[8] - m[0] * m[9]) * d, (m[0] * m[5] - m[1] * m[4]) * d, 0};
		for(int r = 0; r < 3; r++)
			i[r * 4 + 3] = -(i[r * 4] * m[3] + i[r * 4 + 1] * m[7] + i[r * 4 + 2] * m[11]);
		return i;
	}

	/** From this space to the master block's (the OBJ's); mirrored: left and right swapped, as bb2obj.py writes the mirrored OBJ. */
	static double[] toBlock(boolean mirrored)
	{
		double z = 1.5 + SHIFT / 2;
		return mirrored ? new double[]{0, 0, .5, 1, 0, .5, 0, -1, .5, 0, 0, 1 - z} : new double[]{0, 0, .5, 1, 0, .5, 0, -1, -.5, 0, 0, z};
	}
}
