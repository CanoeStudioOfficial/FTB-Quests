package com.feed_the_beast.ftblib.lib.gui;

/**
 * Widget with no visuals or input, used to add spacing between other widgets
 *
 * @author LatvianModder
 */
public class SpacerWidget extends Widget
{
	private SpacerWidget(Panel parent, int w, int h)
	{
		super(parent);
		setSize(w, h);
	}

	public static SpacerWidget vertical(Panel parent, int h)
	{
		return new SpacerWidget(parent, 1, h);
	}

	public static SpacerWidget horizontal(Panel parent, int w)
	{
		return new SpacerWidget(parent, w, 1);
	}

	@Override
	public boolean isEnabled()
	{
		return false;
	}

	@Override
	public boolean shouldDraw()
	{
		return false;
	}
}
