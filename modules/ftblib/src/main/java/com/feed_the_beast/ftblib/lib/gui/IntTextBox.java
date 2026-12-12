package com.feed_the_beast.ftblib.lib.gui;

import net.minecraft.util.math.MathHelper;

import java.util.regex.Pattern;

/**
 * Text box that only accepts integer input
 *
 * @author LatvianModder
 */
public class IntTextBox extends TextBox
{
	// empty text and text with only '-' are allowed so that numbers can be typed in
	private static final Pattern IS_NUMBER = Pattern.compile("^-?[0-9]*$");

	private int min = Integer.MIN_VALUE;
	private int max = Integer.MAX_VALUE;

	public IntTextBox(Panel panel)
	{
		super(panel);
	}

	@Override
	public boolean isValid(String txt)
	{
		return IS_NUMBER.matcher(txt).matches();
	}

	public int getIntValue()
	{
		String text = getText();

		if (text.isEmpty() || text.equals("-"))
		{
			return MathHelper.clamp(0, min, max);
		}

		try
		{
			return Integer.parseInt(text);
		}
		catch (NumberFormatException ex)
		{
			return MathHelper.clamp(0, min, max);
		}
	}

	public void setMin(int v)
	{
		min = v;
	}

	public void setMax(int v)
	{
		max = v;
	}

	public void setMinMax(int minValue, int maxValue)
	{
		min = minValue;
		max = maxValue;
	}

	@Override
	public boolean mouseScrolled(int scroll)
	{
		if (scroll != 0 && allowInput() && isMouseOver())
		{
			setAmount(getIntValue() + scroll);
			return true;
		}

		return false;
	}

	public void setAmount(int amount)
	{
		setText(Integer.toString(amount));
	}

	@Override
	public void onTextChanged()
	{
		ensureValue();
	}

	public void ensureValue()
	{
		int amount = getIntValue();

		if (amount < min)
		{
			setAmount(min);
		}
		else if (amount > max)
		{
			setAmount(max);
		}
	}
}
