package com.feed_the_beast.ftblib.lib.gui;

import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import net.minecraft.client.resources.I18n;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Full screen overlay with a centered dialog and yes/no buttons
 *
 * @author LatvianModder
 */
public class ModalPanel extends Panel
{
	private final GuiBase gui;
	private final String title;
	private final String description;
	private final Runnable onAccept;
	@Nullable
	private final Runnable onCancel;
	private final SimpleTextButton buttonAccept;
	private final SimpleTextButton buttonCancel;

	private int boxX, boxY, boxW, boxH;

	public ModalPanel(GuiBase g, String t, String d, @Nullable final Runnable accept, @Nullable final Runnable cancel)
	{
		super(g);
		gui = g;
		title = t;
		description = d;
		onAccept = accept;
		onCancel = cancel;
		setOnlyRenderWidgetsInside(false);
		setOnlyInteractWithWidgetsInside(false);

		buttonAccept = new SimpleTextButton(this, I18n.format("gui.yes"), GuiIcons.ACCEPT)
		{
			@Override
			public void onClicked(MouseButton button)
			{
				accept();
			}

			@Override
			public boolean renderTitleInCenter()
			{
				return true;
			}
		};

		buttonCancel = new SimpleTextButton(this, I18n.format("gui.no"), GuiIcons.CANCEL)
		{
			@Override
			public void onClicked(MouseButton button)
			{
				cancel();
			}

			@Override
			public boolean renderTitleInCenter()
			{
				return true;
			}
		};
	}

	public void open()
	{
		gui.modalPanel = this;

		if (!gui.widgets.contains(this))
		{
			gui.add(this);
		}

		refreshWidgets();
	}

	public void close()
	{
		if (gui.modalPanel == this)
		{
			gui.modalPanel = null;
		}

		gui.widgets.remove(this);
	}

	public void accept()
	{
		GuiHelper.playClickSound();
		close();

		if (onAccept != null)
		{
			onAccept.run();
		}
	}

	public void cancel()
	{
		GuiHelper.playClickSound();
		close();

		if (onCancel != null)
		{
			onCancel.run();
		}
	}

	@Override
	public void addWidgets()
	{
		add(buttonAccept);
		add(buttonCancel);
	}

	@Override
	public void alignWidgets()
	{
		int screenW = gui.getScreen().getScaledWidth();
		int screenH = gui.getScreen().getScaledHeight();

		setPosAndSize(-gui.getX(), -gui.getY(), screenW, screenH);

		Theme theme = gui.getTheme();
		boxW = Math.min(240, screenW - 40);

		int textWidth = boxW - 16;
		List<String> lines = description.isEmpty() ? java.util.Collections.emptyList() : theme.listFormattedStringToWidth(description, textWidth);
		int textHeight = Math.max(10, lines.size() * (theme.getFontHeight() + 2));

		boxH = 16 + theme.getFontHeight() + 4 + textHeight + 8 + 20 + 8;
		boxX = (screenW - boxW) / 2;
		boxY = (screenH - boxH) / 2;

		int bw = (boxW - 24) / 2;
		int by = boxY + boxH - 24;

		buttonAccept.setPosAndSize(boxX + 8, by, bw, 16);
		buttonCancel.setPosAndSize(boxX + 16 + bw, by, bw, 16);
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		Color4I.BLACK.withAlpha(150).draw(x, y, w, h);
	}

	@Override
	public void drawOffsetBackground(Theme theme, int x, int y, int w, int h)
	{
		theme.drawContextMenuBackground(boxX, boxY, boxW, boxH);
		theme.drawString(title, boxX + 8, boxY + 8, theme.getContentColor(WidgetType.NORMAL), Theme.SHADOW);

		if (description.isEmpty())
		{
			return;
		}

		int textY = boxY + 12 + theme.getFontHeight();
		List<String> lines = theme.listFormattedStringToWidth(description, boxW - 16);

		for (String line : lines)
		{
			theme.drawString(line, boxX + 8, textY, Color4I.GRAY, 0);
			textY += theme.getFontHeight() + 2;
		}
	}

	@Override
	public boolean checkMouseOver(int mouseX, int mouseY)
	{
		return true;
	}

	@Override
	public boolean mousePressed(MouseButton button)
	{
		super.mousePressed(button);
		return true;
	}

	@Override
	public boolean shouldAddMouseOverText()
	{
		return false;
	}
}
