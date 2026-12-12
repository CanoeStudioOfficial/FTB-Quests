package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.config.ConfigString;
import com.feed_the_beast.ftblib.lib.gui.ContextMenuItem;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.misc.GuiEditConfigValue;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.net.edit.MessageCreateObject;
import com.feed_the_beast.ftbquests.net.edit.MessageMoveChapter;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;
import net.minecraft.client.resources.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A chapter that contains other chapters, shown as a collapsible group row
 *
 * @author LatvianModder
 */
public class ButtonChapterGroupRow extends ButtonListRow
{
	public static final Icon ARROW_COLLAPSED = Icon.getIcon(FTBQuests.MOD_ID + ":textures/gui/arrow_collapsed.png");
	public static final Icon ARROW_EXPANDED = Icon.getIcon(FTBQuests.MOD_ID + ":textures/gui/arrow_expanded.png");

	public final Chapter chapter;

	public ButtonChapterGroupRow(PanelChapters panel, Chapter c)
	{
		super(panel, c.getTitle(), c.getIcon());
		chapter = c;
		setHeight(18);
	}

	@Override
	public int getActualWidth()
	{
		return getTheme().getStringWidth(getTitle()) + 20 + (chapterPanel.treeGui.file.canEdit() ? 16 : 0);
	}

	@Override
	public void onClicked(MouseButton button)
	{
		boolean canEdit = chapterPanel.treeGui.file.canEdit();

		if (canEdit && button.isLeft() && getMouseX() > getX() + width - 15)
		{
			addChapterToGroup();
			return;
		}

		if (canEdit && button.isRight())
		{
			GuiHelper.playClickSound();
			List<ContextMenuItem> contextMenu = new ArrayList<>();
			contextMenu.add(new ContextMenuItem(I18n.format("gui.move"), ThemeProperties.MOVE_UP_ICON.get(), () -> new MessageMoveChapter(chapter.id, true).sendToServer()).setEnabled(() -> chapter.getIndex() > 0).setCloseMenu(false));
			contextMenu.add(new ContextMenuItem(I18n.format("gui.move"), ThemeProperties.MOVE_DOWN_ICON.get(), () -> new MessageMoveChapter(chapter.id, false).sendToServer()).setEnabled(() -> chapter.getIndex() < chapterPanel.treeGui.file.chapters.size() - 1).setCloseMenu(false));
			contextMenu.add(ContextMenuItem.SEPARATOR);
			GuiQuestTree.addObjectMenuItems(contextMenu, chapterPanel.treeGui, chapter);
			chapterPanel.treeGui.openContextMenu(contextMenu);
			return;
		}

		GuiHelper.playClickSound();

		if (getMouseX() < getX() + 13)
		{
			chapterPanel.toggleCollapsed(chapter);
			chapterPanel.refreshWidgets();
		}
		else
		{
			chapterPanel.treeGui.open(chapter, false);
		}
	}

	private void addChapterToGroup()
	{
		GuiHelper.playClickSound();

		new GuiEditConfigValue("title", new ConfigString("", Pattern.compile("^.+$")), (value, set) ->
		{
			chapterPanel.treeGui.openGui();

			if (set)
			{
				Chapter c = new Chapter(chapterPanel.treeGui.file);
				c.title = value.getString();
				c.group = chapter;
				new MessageCreateObject(c, null).sendToServer();
			}
		}).openGui();
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		boolean mouseOver = isMouseOver();
		Color4I textColor = mouseOver ? Color4I.WHITE : Color4I.GRAY;

		if (chapterPanel.treeGui.selectedChapter == chapter)
		{
			GuiHelper.drawGradientRect(x + 1, y, w - 2, h, ThemeProperties.SELECTED_HILITE_1.get(chapter), ThemeProperties.SELECTED_HILITE_2.get(chapter));
			GuiHelper.drawHollowRect(x + 1, y, w - 2, h, Color4I.GRAY.withAlpha(192), false);
		}
		else if (mouseOver)
		{
			Color4I.WHITE.withAlpha(40).draw(x + 1, y, w - 2, h);
		}

		(chapterPanel.isCollapsed(chapter) ? ARROW_COLLAPSED : ARROW_EXPANDED).withColor(textColor).draw(x + 3, y + 5, 8, 8);
		theme.drawString(getTitle(), x + 15, y + 5, textColor, Theme.SHADOW);

		if (chapterPanel.treeGui.file.canEdit())
		{
			ThemeProperties.ADD_ICON.get().draw(x + w - 14, y + 3, 12, 12);
		}
	}
}
