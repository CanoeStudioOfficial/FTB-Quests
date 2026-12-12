package com.feed_the_beast.ftblib.lib.gui;

import com.feed_the_beast.ftblib.lib.icon.Icon;

/**
 * Widget that only draws an icon at its own size
 *
 * @author LatvianModder
 */
public class ImageWidget extends Widget
{
	private final Icon icon;

	public ImageWidget(Panel parent, Icon icon, int width, int height)
	{
		super(parent);
		this.icon = icon == null ? Icon.EMPTY : icon;
		setSize(Math.max(1, width), Math.max(1, height));
	}

	public Icon getImage()
	{
		return icon;
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		icon.draw(x, y, w, h);
	}
}
