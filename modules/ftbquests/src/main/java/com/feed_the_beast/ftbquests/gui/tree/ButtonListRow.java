package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.gui.Button;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.TooltipList;

import javax.annotation.Nullable;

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
		return GuiHelper.getStringWidth(getTheme(), getTitle()) + 20 + (icon.isEmpty() ? 0 : 12);
	}

	@Override
	public void addMouseOverText(TooltipList list)
	{
	}

	@Nullable
	@Override
	public Object getIngredientUnderMouse()
	{
		return icon.getIngredient();
	}
}
