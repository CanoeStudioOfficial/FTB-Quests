package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.gui.ContextMenuItem;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.TooltipList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Context menu item with extra tooltip lines
 *
 * @author LatvianModder
 */
public class TooltipContextMenuItem extends ContextMenuItem
{
	private final List<String> tooltips = new ArrayList<>();

	public TooltipContextMenuItem(String title, Icon icon, Runnable callback, String... lines)
	{
		super(title, icon, callback);
		tooltips.addAll(Arrays.asList(lines));
	}

	@Override
	public void addMouseOverText(TooltipList list)
	{
		list.addAll(tooltips);
	}
}
