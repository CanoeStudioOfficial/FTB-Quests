package com.feed_the_beast.ftblib.lib.gui;

import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.util.TooltipList;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/**
 * Context menu with a search box and a scrollable item list
 *
 * @author LatvianModder
 */
public class DropDownMenu extends Panel
{
	private static final int ITEM_HEIGHT = 12;
	private static final int PADDING = 3;
	private static final int SCROLLBAR_WIDTH = 14;
	private static final int MIN_WIDTH = 128;

	public final List<ContextMenuItem> items;
	public final boolean hasIcons;
	public final TextBox searchBox;
	public final Panel itemPanel;
	public final PanelScrollBar scrollBar;
	private float maxHeightPercent = 0.5F;

	public DropDownMenu(Panel panel, List<ContextMenuItem> i)
	{
		super(panel);
		items = i;

		boolean icons = false;

		for (ContextMenuItem item : items)
		{
			if (!item.icon.isEmpty())
			{
				icons = true;
				break;
			}
		}

		hasIcons = icons;

		searchBox = new TextBox(this)
		{
			@Override
			public void onTextChanged()
			{
				itemPanel.refreshWidgets();
				scrollBar.setValue(0);
				updateSize();
			}
		};

		searchBox.ghostText = I18n.format("gui.search_box");

		itemPanel = new Panel(this)
		{
			@Override
			public void addWidgets()
			{
				String filter = searchBox.getText().toLowerCase();

				for (ContextMenuItem item : items)
				{
					if (item.title.toLowerCase().contains(filter))
					{
						if (item == ContextMenuItem.SEPARATOR)
						{
							add(new ContextMenu.CSeperator(this));
						}
						else
						{
							add(new ItemButton(this, item, hasIcons));
						}
					}
				}
			}

			@Override
			public void alignWidgets()
			{
				int y = 0;

				for (Widget widget : widgets)
				{
					widget.setPosAndSize(0, y, widget.width, ITEM_HEIGHT);
					y += ITEM_HEIGHT;
				}

				setWidth(getContentWidth());
				setHeight(y);
			}
		};

		scrollBar = new PanelScrollBar(this, ScrollBar.Plane.VERTICAL, itemPanel);
		scrollBar.setScrollStep(ITEM_HEIGHT * 3);
		updateSize();
	}

	public DropDownMenu setMaxHeightPercent(float percent)
	{
		maxHeightPercent = percent;
		return this;
	}

	@Override
	public void addWidgets()
	{
		add(searchBox);
		add(itemPanel);
		add(scrollBar);
	}

	@Override
	public void alignWidgets()
	{
		updateSize();
	}

	private void updateSize()
	{
		int contentH = itemPanel.getContentHeight();
		int screenH = getGui().getScreen().getScaledHeight();

		setWidth(Math.max(itemPanel.getContentWidth() + PADDING * 3 + SCROLLBAR_WIDTH, MIN_WIDTH));

		int maxHeight = (int) (screenH * maxHeightPercent);
		maxHeight = Math.max(maxHeight, ITEM_HEIGHT * 2);
		int listHeight = MathHelper.clamp(contentH, ITEM_HEIGHT * 2, maxHeight);

		setHeight(PADDING * 2 + ITEM_HEIGHT + 2 + listHeight);

		searchBox.setPosAndSize(PADDING, PADDING, width - PADDING * 2, ITEM_HEIGHT - 2);

		int listWidth = width - PADDING * 2 - SCROLLBAR_WIDTH - 1;
		itemPanel.setPosAndSize(PADDING, PADDING + ITEM_HEIGHT + 2, listWidth, listHeight);

		scrollBar.setPosAndSize(width - PADDING - SCROLLBAR_WIDTH, itemPanel.posY, SCROLLBAR_WIDTH, listHeight);
		scrollBar.setMaxValue(Math.max(itemPanel.getContentHeight(), listHeight));
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		theme.drawContextMenuBackground(x, y, w, h);
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		Color4I.BLACK.withAlpha(45).draw(x + 3, y + 3, w, h);
		super.draw(theme, x, y, w, h);
	}

	@Override
	public boolean mousePressed(MouseButton button)
	{
		boolean pressed = super.mousePressed(button);

		if (!pressed && !isMouseOver())
		{
			getGui().closeContextMenu();
			return true;
		}

		return pressed;
	}

	public static class ItemButton extends Button
	{
		public final ContextMenuItem item;
		private final boolean hasIcons;

		public ItemButton(Panel panel, ContextMenuItem i, boolean icons)
		{
			super(panel, i.title, i.icon);
			item = i;
			hasIcons = icons;
			setSize(panel.getGui().getTheme().getStringWidth(i.title) + (icons ? 14 : 4), ITEM_HEIGHT);
		}

		@Override
		public void addMouseOverText(TooltipList list)
		{
			item.addMouseOverText(list);
		}

		@Override
		public WidgetType getWidgetType()
		{
			return item.enabled.getAsBoolean() ? super.getWidgetType() : WidgetType.DISABLED;
		}

		@Override
		public void drawIcon(Theme theme, int x, int y, int w, int h)
		{
			item.drawIcon(theme, x, y, w, h);
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			if (hasIcons)
			{
				drawIcon(theme, x + 1, y + 2, 8, 8);
				theme.drawString(getTitle(), x + 11, y + 2, theme.getContentColor(getWidgetType()), Theme.SHADOW);
			}
			else
			{
				theme.drawString(getTitle(), x + 2, y + 2, theme.getContentColor(getWidgetType()), Theme.SHADOW);
			}
		}

		@Override
		public void onClicked(MouseButton button)
		{
			GuiHelper.playClickSound();

			if (item.yesNoText.isEmpty())
			{
				item.onClicked(parent, button);
			}
			else
			{
				getGui().openYesNo(item.yesNoText, "", () -> item.onClicked(parent, button));
			}
		}
	}
}
