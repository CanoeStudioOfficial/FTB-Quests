package com.feed_the_beast.ftblib.lib.util;

/**
 * Immutable 2D double vector
 *
 * @author LatvianModder
 */
public final class Vec2d
{
	public static final Vec2d ZERO = new Vec2d(0D, 0D);
	public static final Vec2d ONE = new Vec2d(1D, 1D);
	public static final Vec2d UNIT_X = new Vec2d(1D, 0D);
	public static final Vec2d NEG_UNIT_X = new Vec2d(-1D, 0D);
	public static final Vec2d UNIT_Y = new Vec2d(0D, 1D);
	public static final Vec2d NEG_UNIT_Y = new Vec2d(0D, -1D);

	public final double x, y;

	public Vec2d(double x, double y)
	{
		this.x = x;
		this.y = y;
	}

	public Vec2d scale(double s)
	{
		return new Vec2d(x * s, y * s);
	}

	public double dot(Vec2d v)
	{
		return x * v.x + y * v.y;
	}

	public Vec2d add(Vec2d rhs)
	{
		return new Vec2d(x + rhs.x, y + rhs.y);
	}

	public Vec2d sub(Vec2d rhs)
	{
		return new Vec2d(x - rhs.x, y - rhs.y);
	}

	public Vec2d add(double v)
	{
		return new Vec2d(x + v, y + v);
	}

	public Vec2d normalized()
	{
		double dist = Math.sqrt(x * x + y * y);
		return dist < 1.0E-4F ? ZERO : new Vec2d(x / dist, y / dist);
	}

	public double length()
	{
		return Math.sqrt(x * x + y * y);
	}

	public double lengthSquared()
	{
		return x * x + y * y;
	}

	public double distanceToSqr(Vec2d p)
	{
		double xd = p.x - x;
		double yd = p.y - y;
		return xd * xd + yd * yd;
	}

	public Vec2d negated()
	{
		return new Vec2d(-x, -y);
	}

	@Override
	public boolean equals(Object o)
	{
		if (o == this)
		{
			return true;
		}
		else if (!(o instanceof Vec2d))
		{
			return false;
		}

		Vec2d v = (Vec2d) o;
		return x == v.x && y == v.y;
	}

	@Override
	public int hashCode()
	{
		return Double.hashCode(x) * 31 + Double.hashCode(y);
	}

	@Override
	public String toString()
	{
		return "Vec2d[" + x + ", " + y + "]";
	}
}
