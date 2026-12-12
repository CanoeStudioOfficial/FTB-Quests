package com.feed_the_beast.ftblib.lib.util;

import net.minecraft.util.math.MathHelper;

import java.util.Random;

/**
 * Inclusive integer range
 *
 * @author LatvianModder
 */
public final class MinMax
{
	public final int min, max;

	private MinMax(int min, int max)
	{
		this.min = min;
		this.max = max;
	}

	public static MinMax of(int min, int max)
	{
		return new MinMax(min, max);
	}

	public static MinMax exact(int value)
	{
		return new MinMax(value, value);
	}

	public boolean isInRange(int value)
	{
		return value >= min && value <= max;
	}

	public boolean isExact()
	{
		return min == max;
	}

	public int randomInRange(Random random)
	{
		return min >= max ? min : min + random.nextInt(max - min + 1);
	}

	public int clamp(int value)
	{
		return MathHelper.clamp(value, min, max);
	}

	@Override
	public boolean equals(Object o)
	{
		if (o == this)
		{
			return true;
		}
		else if (!(o instanceof MinMax))
		{
			return false;
		}

		MinMax r = (MinMax) o;
		return min == r.min && max == r.max;
	}

	@Override
	public int hashCode()
	{
		return min * 31 + max;
	}

	@Override
	public String toString()
	{
		return "MinMax[" + min + ", " + max + "]";
	}
}
