package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.gui.Panel;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.Widget;

/**
 * Arrow shown in the left 20px strip that opens the chapter panel on hover
 *
 * @author LatvianModder
 */
public class ButtonExpandChapters extends Widget
{
	public final GuiQuestTree treeGui;

	public ButtonExpandChapters(GuiQuestTree gui)
	{
		super(gui);
		treeGui = gui;
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		if (!treeGui.chapterPanel.isExpanded())
		{
			ButtonChapterGroupRow.ARROW_COLLAPSED.draw(x + (w - 12) / 2, y + (h - 12) / 2, 12, 12);
		}
	}

	@Override
	public void updateMouseOver(int mouseX, int mouseY)
	{
		super.updateMouseOver(mouseX, mouseY);

		if (!treeGui.chapterPanel.isExpanded() && isMouseOver() && treeGui.getViewedQuest() == null)
		{
			treeGui.chapterPanel.setExpanded(true);
		}
	}
}
