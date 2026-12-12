package com.feed_the_beast.ftbquests.gui.tree;

import com.feed_the_beast.ftblib.lib.gui.ImageWidget;
import com.feed_the_beast.ftblib.lib.gui.Panel;
import com.feed_the_beast.ftblib.lib.gui.TextField;
import com.feed_the_beast.ftblib.lib.gui.WidgetVerticalSpace;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inline image in quest description text, syntax: {image:ftbquests:textures/gui/icon.png width:100 height:100 align:center fit:true}
 *
 * @author LatvianModder
 */
public final class DescriptionImage
{
	public enum Align
	{
		LEFT,
		CENTER,
		RIGHT
	}

	private static final Pattern TOKEN = Pattern.compile("\\{image:[^}]*}");

	private final Icon icon;
	private final int width;
	private final int height;
	private final Align align;
	private final boolean fit;

	private DescriptionImage(Icon icon, int width, int height, Align align, boolean fit)
	{
		this.icon = icon;
		this.width = width;
		this.height = height;
		this.align = align;
		this.fit = fit;
	}

	private static int parseInt(String value, int def)
	{
		try
		{
			return Integer.parseInt(value);
		}
		catch (NumberFormatException ex)
		{
			return def;
		}
	}

	private static DescriptionImage parse(String token)
	{
		String body = token.substring(7, token.length() - 1).trim();

		if (body.isEmpty())
		{
			return null;
		}

		String[] parts = body.split(" +");
		Icon icon = Icon.getIcon(parts[0]);

		if (icon == null || icon.isEmpty())
		{
			return null;
		}

		int width = 100;
		int height = 100;
		Align align = Align.CENTER;
		boolean fit = false;

		for (int i = 1; i < parts.length; i++)
		{
			int index = parts[i].indexOf(':');

			if (index <= 0)
			{
				continue;
			}

			String key = parts[i].substring(0, index);
			String value = parts[i].substring(index + 1);

			switch (key)
			{
				case "width":
					width = parseInt(value, width);
					break;
				case "height":
					height = parseInt(value, height);
					break;
				case "align":
					align = value.equals("left") ? Align.LEFT : value.equals("right") ? Align.RIGHT : Align.CENTER;
					break;
				case "fit":
					fit = value.equals("true");
					break;
				default:
					break;
			}
		}

		return new DescriptionImage(icon, Math.max(1, width), Math.max(1, height), align, fit);
	}

	/**
	 * Adds one description line to the panel, splitting out every inline image
	 */
	public static void addLine(Panel panel, String line)
	{
		if (line.isEmpty())
		{
			panel.add(new WidgetVerticalSpace(panel, 4));
			return;
		}

		Matcher matcher = TOKEN.matcher(line);
		int start = 0;
		boolean added = false;

		while (matcher.find())
		{
			String text = line.substring(start, matcher.start());

			if (!text.isEmpty())
			{
				addText(panel, text);
			}

			DescriptionImage image = parse(matcher.group());

			if (image == null)
			{
				addText(panel, matcher.group());
			}
			else
			{
				image.addTo(panel);
			}

			added = true;
			start = matcher.end();
		}

		String rest = line.substring(start);

		if (!rest.isEmpty() || !added)
		{
			addText(panel, rest);
		}
	}

	private static void addText(Panel panel, String text)
	{
		panel.add(new TextField(panel).setMaxWidth(panel.width).setSpacing(9).setText(StringUtils.addFormatting(text)));
	}

	private void addTo(Panel panel)
	{
		int panelWidth = Math.max(1, panel.width);
		int w = Math.min(width, panelWidth);
		int h = height;

		if (fit)
		{
			double scale = panelWidth / (double) width;
			w = panelWidth;
			h = Math.max(1, (int) (height * scale));
		}

		ImageWidget widget = new ImageWidget(panel, icon, w, h);
		panel.add(widget);

		int x = align == Align.LEFT ? 0 : align == Align.RIGHT ? panelWidth - w : (panelWidth - w) / 2;
		widget.setX(x);
	}
}
