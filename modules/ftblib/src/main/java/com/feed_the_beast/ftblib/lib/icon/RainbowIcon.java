package com.feed_the_beast.ftblib.lib.icon;

/**
 * Horizontal rainbow gradient icon
 *
 * @author LatvianModder
 */
public class RainbowIcon extends Icon
{
	public static final RainbowIcon INSTANCE = new RainbowIcon();

	@Override
	public void draw(int x, int y, int w, int h)
	{
		if (w <= 0 || h <= 0)
		{
			return;
		}

		for (int i = 0; i < w; i++)
		{
			Color4I.hsb((float) i / (float) w, 1F, 1F).draw(x + i, y, 1, h);
		}
	}

	@Override
	public int hashCode()
	{
		return 1;
	}

	@Override
	public boolean equals(Object o)
	{
		return o == this;
	}

	@Override
	public String toString()
	{
		return "rainbow";
	}
}
