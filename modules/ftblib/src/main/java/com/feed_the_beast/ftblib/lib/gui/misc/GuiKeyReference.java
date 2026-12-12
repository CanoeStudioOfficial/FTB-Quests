package com.feed_the_beast.ftblib.lib.gui.misc;

import com.feed_the_beast.ftblib.lib.gui.GuiBase;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.GuiIcons;
import com.feed_the_beast.ftblib.lib.gui.Panel;
import com.feed_the_beast.ftblib.lib.gui.PanelScrollBar;
import com.feed_the_beast.ftblib.lib.gui.SimpleTextButton;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.Widget;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import net.minecraft.client.resources.I18n;

import java.util.ArrayList;
import java.util.List;

/**
 * @author LatvianModder
 */
public class GuiKeyReference extends GuiBase
{
	private static final int GUTTER_SIZE = 2;
	private static final int SCROLLBAR_WIDTH = 16;
	private static final int SPACING = 4;

	private class TextWidget extends Widget
	{
		private final List<String> lines;
		private final List<String> wrapped = new ArrayList<>();

		private TextWidget(Panel panel, List<String> l)
		{
			super(panel);
			lines = l;
		}

		@Override
		public void setWidth(int v)
		{
			super.setWidth(v);

			Theme theme = getGui().getTheme();
			wrapped.clear();

			for (String line : lines)
			{
				wrapped.addAll(theme.listFormattedStringToWidth(line, width));
			}

			setHeight(wrapped.size() * (theme.getFontHeight() + 1));
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			for (String line : wrapped)
			{
				theme.drawString(line, x, y);
				y += theme.getFontHeight() + 1;
			}
		}
	}

	private class TextPanel extends Panel
	{
		private final TextWidget textWidget;

		private TextPanel(Panel panel, List<String> lines)
		{
			super(panel);
			textWidget = new TextWidget(this, lines);
		}

		@Override
		public void addWidgets()
		{
			add(textWidget);
		}

		@Override
		public void alignWidgets()
		{
			textWidget.setPos(SPACING, 2);
			textWidget.setWidth(width - SPACING * 2);
		}

		@Override
		public void drawBackground(Theme theme, int x, int y, int w, int h)
		{
			drawTextBackground(theme, x, y, w, h);
		}
	}

	private final Panel textPanel;
	private final PanelScrollBar scrollBar;
	private final SimpleTextButton closeButton;
	private final List<String> lines;
	private final int widestLine;

	public GuiKeyReference(String... translationKeys)
	{
		lines = new ArrayList<>();

		for (String translationKey : translationKeys)
		{
			lines.add(I18n.format(translationKey));
		}

		Theme theme = getGui().getTheme();
		int widest = 0;

		for (String line : lines)
		{
			widest = Math.max(widest, theme.getStringWidth(line));
		}

		widestLine = widest;

		textPanel = new TextPanel(this, lines);

		closeButton = new SimpleTextButton(this, I18n.format("gui.close"), GuiIcons.CANCEL)
		{
			@Override
			public void onClicked(MouseButton button)
			{
				GuiHelper.playClickSound();
				onBack();
			}
		};

		scrollBar = new PanelScrollBar(this, textPanel);
	}

	protected void drawTextBackground(Theme theme, int x, int y, int w, int h)
	{
		theme.drawPanelBackground(x, y, w, h);
	}

	@Override
	public boolean onInit()
	{
		Theme theme = getTheme();
		int border = GUTTER_SIZE * 2 + SPACING * 2 + SCROLLBAR_WIDTH + SPACING;
		int maxWidth = getScreen().getScaledWidth() * 3 / 4;
		int maxHeight = getScreen().getScaledHeight() * 4 / 5;
		int w = Math.min(maxWidth, widestLine + border);
		int textWidth = w - border;
		int h = SPACING;

		for (String line : lines)
		{
			h += Math.max(1, theme.listFormattedStringToWidth(line, textWidth).size()) * (theme.getFontHeight() + 1);
		}

		setSize(w, Math.min(maxHeight, h + GUTTER_SIZE * 2 + closeButton.height + SPACING));
		return true;
	}

	@Override
	public void addWidgets()
	{
		add(textPanel);
		add(scrollBar);
		add(closeButton);
	}

	@Override
	public void alignWidgets()
	{
		textPanel.setPosAndSize(GUTTER_SIZE, GUTTER_SIZE, width - GUTTER_SIZE * 2 - SCROLLBAR_WIDTH - SPACING, height - GUTTER_SIZE * 2 - closeButton.height - SPACING);
		textPanel.alignWidgets();

		scrollBar.setPosAndSize(textPanel.posX + textPanel.width + SPACING, textPanel.posY, SCROLLBAR_WIDTH, textPanel.height);
		scrollBar.setMaxValue(textPanel.getContentHeight());

		closeButton.setPos((width - closeButton.width) / 2, height - closeButton.height - GUTTER_SIZE);
	}
}
