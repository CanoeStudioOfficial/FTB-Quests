package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.gui.Panel;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.Widget;
import com.feed_the_beast.ftblib.lib.gui.WidgetLayout;
import com.feed_the_beast.ftblib.lib.util.TooltipList;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * Chapter list on the left side of the quest screen
 *
 * @author LatvianModder
 */
public class PanelChapters extends Panel
{
	public final GuiQuestTree treeGui;
	private final Map<Integer, Boolean> collapsed = new HashMap<>();
	private boolean pinned = false;
	private boolean expanded = false;
	private boolean firstAlign = true;
	private int curX, prevX;

	public PanelChapters(GuiQuestTree panel)
	{
		super(panel);
		treeGui = panel;
		setPosAndSize(0, 0, 100, 0);
	}

	public boolean isExpanded()
	{
		return expanded;
	}

	public boolean isPinned()
	{
		return pinned;
	}

	public void setPinned(boolean b)
	{
		pinned = b;
		setExpanded(b);
	}

	public void setExpanded(boolean b)
	{
		if (expanded != b)
		{
			expanded = b;
			treeGui.alignWidgets();
		}
	}

	public boolean isCollapsed(Chapter chapter)
	{
		Boolean b = collapsed.get(chapter.id);
		return b != null && b;
	}

	public void toggleCollapsed(Chapter chapter)
	{
		collapsed.put(chapter.id, !isCollapsed(chapter));
	}

	public void keepChapterInView(Chapter chapter)
	{
		if (!expanded)
		{
			return;
		}

		for (Widget widget : widgets)
		{
			boolean found = false;

			if (widget instanceof ButtonChapter)
			{
				found = ((ButtonChapter) widget).chapter == chapter;
			}
			else if (widget instanceof ButtonChapterGroupRow)
			{
				found = ((ButtonChapterGroupRow) widget).chapter == chapter;
			}

			if (!found)
			{
				continue;
			}

			int y = widget.posY;
			int max = Math.max(0, getContentHeight() - height);

			if (y < getScrollY())
			{
				setScrollY(MathHelper.clamp(y, 0, max));
			}
			else if (y + widget.height > getScrollY() + height)
			{
				setScrollY(MathHelper.clamp(y + widget.height - height, 0, max));
			}

			return;
		}
	}

	@Override
	public void addWidgets()
	{
		add(new ButtonModpackRow(this));

		boolean canEdit = treeGui.file.canEdit();

		for (Chapter chapter : treeGui.file.chapters)
		{
			if ((chapter.group != null && !chapter.group.invalid) || (!canEdit && !chapter.isVisible(treeGui.file.self)))
			{
				continue;
			}

			if (chapter.hasChildren())
			{
				add(new ButtonChapterGroupRow(this, chapter));

				if (!isCollapsed(chapter))
				{
					for (Chapter child : chapter.getChildren())
					{
						if (canEdit || child.isVisible(treeGui.file.self))
						{
							add(new ButtonChapter(this, child));
						}
					}
				}
			}
			else
			{
				add(new ButtonChapter(this, chapter));
			}
		}

		if (canEdit)
		{
			add(new ButtonAddChapter(this));
		}
	}

	@Override
	public void alignWidgets()
	{
		int wd = 100;

		for (Widget widget : widgets)
		{
			if (widget instanceof ButtonListRow)
			{
				wd = MathHelper.clamp(wd, ((ButtonListRow) widget).getActualWidth(), 800);
			}
		}

		setPosAndSize(0, 0, wd, treeGui.height);

		for (Widget widget : widgets)
		{
			widget.setWidth(wd);
		}

		align(WidgetLayout.VERTICAL);

		if (firstAlign)
		{
			firstAlign = false;
			curX = expanded ? 0 : -width;
			prevX = curX;
		}
		else
		{
			curX = MathHelper.clamp(curX, -width, 0);
		}
	}

	@Override
	public void tick()
	{
		super.tick();

		prevX = curX;

		if (expanded && curX < 0)
		{
			curX = Math.min(curX + 40, 0);
		}
		else if (!expanded && curX > -width)
		{
			curX = Math.max(curX - 40, -width);
		}
	}

	@Override
	public int getX()
	{
		return (int) MathHelper.clampedLerp(prevX, curX, getPartialTicks());
	}

	@Override
	public boolean shouldDraw()
	{
		return treeGui.getViewedQuest() == null;
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		ThemeProperties.CHAPTER_PANEL_BACKGROUND.get(treeGui.selectedChapter).draw(x, y, w, h);
	}

	@Override
	public void updateMouseOver(int mouseX, int mouseY)
	{
		super.updateMouseOver(mouseX, mouseY);

		if (expanded && !pinned && !isMouseOver())
		{
			setExpanded(false);
		}
	}

	@Override
	public boolean checkMouseOver(int mouseX, int mouseY)
	{
		return expanded && super.checkMouseOver(mouseX, mouseY);
	}

	@Override
	public boolean mousePressed(MouseButton button)
	{
		return expanded && super.mousePressed(button);
	}

	@Override
	public void addMouseOverText(TooltipList list)
	{
		if (expanded)
		{
			super.addMouseOverText(list);
		}
	}

	@Override
	public boolean mouseScrolled(int scroll)
	{
		return expanded && super.mouseScrolled(scroll);
	}
}
