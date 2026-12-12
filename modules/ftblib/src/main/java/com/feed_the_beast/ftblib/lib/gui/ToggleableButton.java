package com.feed_the_beast.ftblib.lib.gui;

import com.feed_the_beast.ftblib.lib.icon.Icon;
import net.minecraft.client.resources.I18n;

/**
 * Button that keeps a boolean state and swaps its icon and title when toggled
 *
 * @author LatvianModder
 */
public class ToggleableButton extends SimpleButton
{
	public interface ToggleableCallback
	{
		void onClicked(ToggleableButton widget, boolean newState);
	}

	private final Icon enabledIcon;
	private final Icon disabledIcon;
	private boolean state;
	private boolean drawBackground = false;
	private String enabledText = I18n.format("gui.enabled");
	private String disabledText = I18n.format("gui.disabled");

	public ToggleableButton(Panel panel, boolean defaultState, Icon enabled, Icon disabled, ToggleableCallback callback)
	{
		super(panel, "", defaultState ? enabled : disabled, (widget, button) -> {
			ToggleableButton b = (ToggleableButton) widget;
			b.state = !b.state;
			b.updateState();
			callback.onClicked(b, b.state);
		});

		enabledIcon = enabled;
		disabledIcon = disabled;
		state = defaultState;
		updateState();
	}

	public ToggleableButton(Panel panel, boolean defaultState, ToggleableCallback callback)
	{
		this(panel, defaultState, GuiIcons.ACCEPT, GuiIcons.CANCEL, callback);
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		if (drawBackground)
		{
			theme.drawButton(x, y, w, h, getWidgetType());
		}
	}

	public ToggleableButton setDrawBackground(boolean v)
	{
		drawBackground = v;
		return this;
	}

	public String getEnabledText()
	{
		return enabledText;
	}

	public ToggleableButton setEnabledText(String text)
	{
		enabledText = text;
		updateState();
		return this;
	}

	public String getDisabledText()
	{
		return disabledText;
	}

	public ToggleableButton setDisabledText(String text)
	{
		disabledText = text;
		updateState();
		return this;
	}

	public boolean getState()
	{
		return state;
	}

	/**
	 * Changes the state without calling the toggle callback
	 */
	public void setState(boolean v)
	{
		state = v;
		updateState();
	}

	private void updateState()
	{
		setIcon(state ? enabledIcon : disabledIcon);
		setTitle(state ? enabledText : disabledText);
	}
}
