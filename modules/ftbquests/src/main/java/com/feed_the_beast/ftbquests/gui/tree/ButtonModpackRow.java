package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.config.ConfigString;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.misc.GuiEditConfigValue;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.net.edit.MessageCreateObject;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;

import java.util.regex.Pattern;

/**
 * Top row of the chapter panel - modpack title, pin and add buttons
 *
 * @author LatvianModder
 */
public class ButtonModpackRow extends ButtonListRow
{
	public ButtonModpackRow(PanelChapters panel)
	{
		super(panel, panel.treeGui.file.getTitle(), panel.treeGui.file.getIcon());
		setHeight(18);
	}

	@Override
	public int getActualWidth()
	{
		return getTheme().getStringWidth(getTitle()) + 36 + (chapterPanel.treeGui.file.canEdit() ? 16 : 0);
	}

	@Override
	public void onClicked(MouseButton button)
	{
		if (getMouseX() > getX() + width - 18)
		{
			GuiHelper.playClickSound();
			chapterPanel.setExpanded(!chapterPanel.isExpanded());
		}
		else if (chapterPanel.treeGui.file.canEdit() && getMouseX() > getX() + width - 34)
		{
			GuiHelper.playClickSound();

			new GuiEditConfigValue("title", new ConfigString("", Pattern.compile("^.+$")), (value, set) ->
			{
				chapterPanel.treeGui.openGui();

				if (set)
				{
					Chapter chapter = new Chapter(chapterPanel.treeGui.file);
					chapter.title = value.getString();
					new MessageCreateObject(chapter, null).sendToServer();
				}
			}).openGui();
		}
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		boolean mouseOver = isMouseOver();
		Color4I textColor = mouseOver ? Color4I.WHITE : Color4I.GRAY;

		if (mouseOver)
		{
			Color4I.WHITE.withAlpha(40).draw(x + 1, y + 1, w - 2, h - 2);
		}

		icon.draw(x + 2, y + 3, 12, 12);
		theme.drawString(getTitle(), x + 16, y + 5, textColor, Theme.SHADOW);
		ThemeProperties.WIDGET_BORDER.get(chapterPanel.treeGui.selectedChapter).draw(x, y + h - 1, w, 1);

		(chapterPanel.isExpanded() ? ThemeProperties.PIN_ICON_ON : ThemeProperties.PIN_ICON_OFF).get().draw(x + w - 16, y + 3, 12, 12);

		if (chapterPanel.treeGui.file.canEdit())
		{
			ThemeProperties.ADD_ICON.get().draw(x + w - 31, y + 3, 12, 12);
		}
	}
}
