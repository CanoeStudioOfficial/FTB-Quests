package com.feed_the_beast.ftblib.lib.util;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.Collection;

/**
 * Tooltip line list. Extends List&lt;String&gt; so it can be passed to any
 * {@code addMouseOverText(List&lt;String&gt;)} implementation.
 *
 * @author LatvianModder
 */
public class TooltipList extends ArrayList<String>
{
	public TooltipList()
	{
	}

	public TooltipList(Collection<String> collection)
	{
		super(collection);
	}

	public void addAll(String... lines)
	{
		for (String line : lines)
		{
			add(line);
		}
	}

	public void blankLine()
	{
		add("");
	}

	public void string(String text)
	{
		add(text);
	}

	public void styledString(String text, TextFormatting color)
	{
		add(color + text);
	}

	public void translate(String key, Object... objects)
	{
		add(I18n.format(key, objects));
	}

	public void styledTranslate(String key, TextFormatting color, Object... objects)
	{
		add(color + I18n.format(key, objects));
	}
}
