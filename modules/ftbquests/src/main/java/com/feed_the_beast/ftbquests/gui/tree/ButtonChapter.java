package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.gui.ContextMenuItem;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.util.TooltipList;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.client.FTBQuestsClient;
import com.feed_the_beast.ftbquests.net.edit.MessageMoveChapter;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.List;

/**
 * Single chapter row in the chapter panel
 *
 * @author LatvianModder
 */
public class ButtonChapter extends ButtonListRow
{
	public final Chapter chapter;
	public final List<String> description;

	public ButtonChapter(PanelChapters panel, Chapter c)
	{
		super(panel, c.getTitle(), c.getIcon());
		chapter = c;

		if (chapterPanel.treeGui.file.self != null)
		{
			int p = c.getRelativeProgress(chapterPanel.treeGui.file.self);

			if (p > 0 && p < 100)
			{
				title = title + " " + TextFormatting.DARK_GREEN + p + "%";
			}
		}

		description = new ArrayList<>();

		for (String v : chapter.subtitle)
		{
			description.add(TextFormatting.GRAY + FTBQuestsClient.addI18nAndColors(v));
		}
	}

	@Override
	public int getActualWidth()
	{
		int extra = chapter.group == null || chapter.group.invalid ? 0 : 7;
		return getTheme().getStringWidth(getTitle()) + 20 + extra + 16;
	}

	public int getIndent()
	{
		return chapter.group == null || chapter.group.invalid ? 0 : 7;
	}

	@Override
	public void onClicked(MouseButton button)
	{
		GuiQuestTree treeGui = chapterPanel.treeGui;

		if (treeGui.file.canEdit() || !chapter.quests.isEmpty() || chapter.hasChildren())
		{
			GuiHelper.playClickSound();

			if (treeGui.selectedChapter != chapter)
			{
				treeGui.open(chapter, false);
			}
		}

		if (treeGui.file.canEdit() && button.isRight())
		{
			List<ContextMenuItem> contextMenu = new ArrayList<>();
			contextMenu.add(new ContextMenuItem(I18n.format("gui.move"), ThemeProperties.MOVE_UP_ICON.get(), () -> new MessageMoveChapter(chapter.id, true).sendToServer()).setEnabled(() -> chapter.getIndex() > 0).setCloseMenu(false));
			contextMenu.add(new ContextMenuItem(I18n.format("gui.move"), ThemeProperties.MOVE_DOWN_ICON.get(), () -> new MessageMoveChapter(chapter.id, false).sendToServer()).setEnabled(() -> chapter.getIndex() < treeGui.file.chapters.size() - 1).setCloseMenu(false));
			contextMenu.add(ContextMenuItem.SEPARATOR);
			GuiQuestTree.addObjectMenuItems(contextMenu, treeGui, chapter);
			treeGui.openContextMenu(contextMenu);
		}
	}

	@Override
	public void addMouseOverText(TooltipList list)
	{
		list.addAll(description);
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		GuiQuestTree treeGui = chapterPanel.treeGui;
		boolean mouseOver = isMouseOver();
		int xOff = getIndent();

		if (treeGui.selectedChapter == chapter)
		{
			GuiHelper.drawGradientRect(x + 1, y, w - 2, h, ThemeProperties.SELECTED_HILITE_1.get(chapter), ThemeProperties.SELECTED_HILITE_2.get(chapter));
			GuiHelper.drawHollowRect(x + 1, y, w - 2, h, Color4I.GRAY.withAlpha(192), false);
		}
		else if (mouseOver)
		{
			Color4I.WHITE.withAlpha(40).draw(x + 1, y, w - 2, h);
		}

		Color4I textColor = mouseOver ? Color4I.WHITE : Color4I.GRAY;

		if (treeGui.file.self != null && treeGui.selectedChapter != chapter)
		{
			if (chapter.isComplete(treeGui.file.self))
			{
				textColor = ThemeProperties.QUEST_COMPLETED_COLOR.get(chapter);
			}
			else if (chapter.getRelativeProgress(treeGui.file.self) > 0)
			{
				textColor = ThemeProperties.QUEST_STARTED_COLOR.get(chapter);
			}
		}

		icon.draw(x + 2 + xOff, y + 1, 12, 12);
		theme.drawString(getTitle(), x + 16 + xOff, y + 3, textColor, Theme.SHADOW);

		if (chapter.hasUnclaimedRewards(Minecraft.getMinecraft().player.getUniqueID(), treeGui.file.self, true))
		{
			ThemeProperties.ALERT_ICON.get().draw(x + w - 12, y + 3, 8, 8);
		}
		else if (chapter.quests.isEmpty() && !chapter.hasChildren())
		{
			ThemeProperties.CLOSE_ICON.get().draw(x + w - 12, y + 3, 8, 8);
		}
		else if (treeGui.file.self != null && chapter.isComplete(treeGui.file.self))
		{
			ThemeProperties.CHECK_ICON.get().draw(x + w - 12, y + 3, 8, 8);
		}
	}
}
