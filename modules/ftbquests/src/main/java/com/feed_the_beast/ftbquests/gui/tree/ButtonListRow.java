package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.gui.Button;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.icon.Icon;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Base class for all rows in the chapter list
 *
 * @author LatvianModder
 */
public abstract class ButtonListRow extends Button
{
	public final PanelChapters chapterPanel;

	public ButtonListRow(PanelChapters panel, String title, Icon icon)
	{
		super(panel, title, icon);
		chapterPanel = panel;
		setSize(100, 14);
	}

	public Theme getTheme()
	{
		return getGui().getTheme();
	}

	public int getActualWidth()
	{
		return getTheme().getStringWidth(getTitle()) + 20;
	}

	@Override
	public void addMouseOverText(List<String> list)
	{
	}

	@Nullable
	@Override
	public Object getIngredientUnderMouse()
	{
		return icon.getIngredient();
	}
}
