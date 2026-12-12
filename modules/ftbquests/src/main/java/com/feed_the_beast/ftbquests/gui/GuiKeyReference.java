package com.feed_the_beast.ftbquests.gui;

import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;

/**
 * @author LatvianModder
 */
public class GuiKeyReference extends com.feed_the_beast.ftblib.lib.gui.misc.GuiKeyReference
{
	public GuiKeyReference(String... translationKeys)
	{
		super(translationKeys);
	}

	@Override
	protected void drawTextBackground(Theme theme, int x, int y, int w, int h)
	{
		ThemeProperties.KEY_REFERENCE_BACKGROUND.get().draw(x, y, w, h);
	}
}
