package com.feed_the_beast.ftblib.lib.gui;

import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import net.minecraft.client.resources.I18n;

/**
 * Bottom bar with accept/cancel buttons
 *
 * @author LatvianModder
 */
public class LowerButtonPanel extends Panel
{
	private final SimpleTextButton buttonAccept;
	private final SimpleTextButton buttonCancel;
	private boolean stretchButtons = false;

	public LowerButtonPanel(Panel parent, Runnable onAccept, Runnable onCancel)
	{
		this(parent, I18n.format("gui.yes"), I18n.format("gui.no"), onAccept, onCancel);
	}

	public LowerButtonPanel(Panel parent, String acceptText, String cancelText, final Runnable onAccept, final Runnable onCancel)
	{
		super(parent);

		buttonAccept = new SimpleTextButton(this, acceptText, GuiIcons.ACCEPT)
		{
			@Override
			public void onClicked(MouseButton button)
			{
				GuiHelper.playClickSound();
				onAccept.run();
			}

			@Override
			public boolean renderTitleInCenter()
			{
				return true;
			}
		};

		buttonCancel = new SimpleTextButton(this, cancelText, GuiIcons.CANCEL)
		{
			@Override
			public void onClicked(MouseButton button)
			{
				GuiHelper.playClickSound();
				onCancel.run();
			}

			@Override
			public boolean renderTitleInCenter()
			{
				return true;
			}
		};
	}

	public LowerButtonPanel stretchButtons(boolean v)
	{
		stretchButtons = v;
		return this;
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
		int bw = stretchButtons ? (width - 12) / 2 : Math.min(80, (width - 12) / 2);
		int bh = Math.min(16, height - 8);
		int y = (height - bh) / 2;

		buttonAccept.setPosAndSize(width - bw * 2 - 9, y, bw, bh);
		buttonCancel.setPosAndSize(width - bw - 5, y, bw, bh);
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		theme.drawPanelBackground(x, y, w, h);
		Color4I.GRAY.withAlpha(64).draw(x, y, w, 1);
	}
}
