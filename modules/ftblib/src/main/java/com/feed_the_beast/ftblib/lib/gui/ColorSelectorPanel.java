package com.feed_the_beast.ftblib.lib.gui;

import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * @author LatvianModder
 */
public class ColorSelectorPanel extends Panel
{
	private static final Icon WHEEL = GuiIcons.COLOR_HSB;
	private static final Pattern HEX = Pattern.compile("^[0-9a-fA-F]{1,8}$");
	private static final Map<String, List<Color4I>> PALETTES = new LinkedHashMap<>();
	private static final List<Color4I> RECENT = new ArrayList<>();
	private static String currentPalette = "chat";

	static
	{
		List<Color4I> chat = new ArrayList<>();

		for (int i = 0; i < 16; i++)
		{
			chat.add(Color4I.getChatFormattingColor(i));
		}

		PALETTES.put("chat", chat);

		List<Color4I> dye = new ArrayList<>();

		for (EnumDyeColor color : EnumDyeColor.values())
		{
			dye.add(Color4I.getDyeColor(color, false));
		}

		PALETTES.put("dye", dye);

		PALETTES.put("nord", make("#FF2E3440", "#FF3B4252", "#FF434C5E", "#FF4C566A",
				"#FFD8DEE9", "#FFE5E9F0", "#FFECEFF4", "#FF8FBCBB",
				"#FF88C0D0", "#FF81A1C1", "#FF5E81AC", "#FFBF616A",
				"#FFD08770", "#FFEBCB8B", "#FFA3BE8C", "#FFB48EAD"));

		PALETTES.put("reds", make("#FF560d0d", "#FF5c1010", "#FF6f0000", "#FF940000", "#FFc30101", "#FFFF0000"));
		PALETTES.put("greens", make("#FF1E5631", "#FF4C9A2A", "#FF76BA1B", "#FF68BB59", "#FFA4DE02", "#FFACDF87"));
		PALETTES.put("blues", make("#FF0000FF", "#FF0044FF", "#FF0066FF", "#FF3388FF", "#FF55AAFF", "#FF77CCFF"));
		PALETTES.put("recent", RECENT);
	}

	private static List<Color4I> make(String... colors)
	{
		List<Color4I> list = new ArrayList<>(colors.length);

		for (String color : colors)
		{
			list.add(Color4I.fromString(color));
		}

		return list;
	}

	private static String getPaletteName(String palette)
	{
		return Character.toUpperCase(palette.charAt(0)) + palette.substring(1);
	}

	private final Consumer<Color4I> callback;
	private final float[] hsb = new float[3];
	private Color4I color;
	private boolean allowAlphaEdit = false;

	private final BrightnessButton brightnessButton;
	private final HueSaturationButton hueSaturationButton;
	private final AlphaButton alphaButton;
	private final RGBTextBox rgbBox;
	private final PaletteSelectorButton presetButton;
	private final SimpleTextButton acceptButton, cancelButton;
	private final List<PaletteButton> paletteButtons = new ArrayList<>();

	public ColorSelectorPanel(Panel panel, Color4I c, Consumer<Color4I> callback)
	{
		super(panel);
		this.callback = callback;
		color = c.isEmpty() ? Color4I.WHITE : c;
		setSize(224, 138);

		brightnessButton = new BrightnessButton();
		hueSaturationButton = new HueSaturationButton();
		alphaButton = new AlphaButton();
		rgbBox = new RGBTextBox();
		presetButton = new PaletteSelectorButton();

		acceptButton = new SimpleTextButton(this, I18n.format("gui.accept"), GuiIcons.ACCEPT)
		{
			@Override
			public void onClicked(MouseButton button)
			{
				done(true);
			}

			@Override
			public boolean renderTitleInCenter()
			{
				return true;
			}
		};

		cancelButton = new SimpleTextButton(this, I18n.format("gui.close"), GuiIcons.CANCEL)
		{
			@Override
			public void onClicked(MouseButton button)
			{
				done(false);
			}

			@Override
			public boolean renderTitleInCenter()
			{
				return true;
			}
		};

		for (int i = 0; i < 16; i++)
		{
			paletteButtons.add(new PaletteButton());
		}

		updateHSB(color);
		selectPalette(currentPalette);
	}

	public static ColorSelectorPanel popupAtMouse(GuiBase gui, Color4I color, Consumer<Color4I> callback)
	{
		ColorSelectorPanel panel = new ColorSelectorPanel(gui, color, callback);
		gui.openContextMenu(panel);
		return panel;
	}

	public Color4I getColor()
	{
		return color;
	}

	public void setAllowAlphaEdit(boolean v)
	{
		allowAlphaEdit = v;
	}

	@Override
	public void addWidgets()
	{
		add(brightnessButton);
		add(hueSaturationButton);
		add(alphaButton);
		add(rgbBox);
		add(presetButton);
		add(acceptButton);
		add(cancelButton);
		addAll(paletteButtons);
	}

	@Override
	public void alignWidgets()
	{
		brightnessButton.setPosAndSize(5, 5, 16, 128);
		hueSaturationButton.setPosAndSize(26, 5, 96, 96);
		alphaButton.setPosAndSize(26, 106, 11 * AlphaButton.GRID_SIZE, 3 * AlphaButton.GRID_SIZE);
		rgbBox.setPosAndSize(159, 5, 60, 16);
		presetButton.setPosAndSize(130, 26, 90, 16);
		acceptButton.setPosAndSize(177, 113, 20, 20);
		cancelButton.setPosAndSize(199, 113, 20, 20);

		for (int i = 0; i < paletteButtons.size(); i++)
		{
			paletteButtons.get(i).setPosAndSize(132 + i % 4 * 12, 45 + i / 4 * 12, 10, 10);
		}
	}

	@Override
	public boolean keyPressed(int key, char keyChar)
	{
		if (key == Keyboard.KEY_ESCAPE)
		{
			done(false);
			return true;
		}
		else if (key == Keyboard.KEY_RETURN && isShiftKeyDown())
		{
			done(true);
			return true;
		}

		return super.keyPressed(key, keyChar);
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		theme.drawContextMenuBackground(x - 1, y - 1, w + 2, h + 2);
		Color4I.GRAY.withAlpha(40).draw(x + 130, y + 43, 50, 50);
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		super.draw(theme, x, y, w, h);
		String label = allowAlphaEdit ? "ARGB" : "RGB";
		theme.drawString(label, x + 157 - theme.getStringWidth("ARGB"), y + 9, theme.getContentColor(WidgetType.NORMAL), Theme.SHADOW);
	}

	private void done(boolean accept)
	{
		if (accept)
		{
			RECENT.remove(color);
			RECENT.add(color);

			if (RECENT.size() > 16)
			{
				RECENT.remove(0);
			}

			callback.accept(color);
		}

		if (getGui().contextMenu == this)
		{
			getGui().openContextMenu((Panel) null);
		}
		else
		{
			parent.widgets.remove(this);
		}
	}

	private void setColor(Color4I newColor)
	{
		color = newColor;
		rgbBox.setTextFromColor(newColor);
	}

	private void updateHSB(Color4I newColor)
	{
		java.awt.Color.RGBtoHSB(newColor.redi(), newColor.greeni(), newColor.bluei(), hsb);
	}

	private void selectPalette(String palette)
	{
		List<Color4I> colors = PALETTES.get(palette);

		if (colors == null)
		{
			return;
		}

		currentPalette = palette;
		presetButton.setTitle(getPaletteName(palette) + " \u25BC");

		for (int i = 0; i < paletteButtons.size(); i++)
		{
			paletteButtons.get(i).setPaletteColor(i < colors.size() ? colors.get(i) : Color4I.EMPTY);
		}
	}

	private class BrightnessButton extends SimpleButton
	{
		private BrightnessButton()
		{
			super(ColorSelectorPanel.this, "", Icon.EMPTY, (b, m) -> {});
		}

		@Override
		public void drawBackground(Theme theme, int x, int y, int w, int h)
		{
			GuiHelper.drawGradientRect(x, y, w, h, Color4I.hsb(hsb[0], hsb[1], 1F), Color4I.BLACK);
			GuiHelper.drawHollowRect(x, y, w, h, Color4I.BLACK, false);
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			super.draw(theme, x, y, w, h);
			int yVal = (int) (y + h * (1F - hsb[2]));
			Color4I.BLACK.draw(x - 2, yVal, width + 4, 3);
			Color4I.GRAY.draw(x - 1, yVal + 1, width + 2, 1);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			int yVal = height - 1 - (getMouseY() - getY());
			hsb[2] = MathHelper.clamp(yVal / (float) (height - 1), 0F, 1F);
			setColor(Color4I.hsb(hsb[0], hsb[1], hsb[2]).withAlpha(color.alphai()));
		}
	}

	private class HueSaturationButton extends SimpleButton
	{
		private HueSaturationButton()
		{
			super(ColorSelectorPanel.this, "", Icon.EMPTY, (b, m) -> {});
		}

		@Override
		public void drawBackground(Theme theme, int x, int y, int w, int h)
		{
			WHEEL.draw(x, y, w, h);
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			super.draw(theme, x, y, w, h);

			int xc = width / 2;
			int yc = height / 2;
			double rad = Math.PI / 2D - hsb[0] * Math.PI * 2D;
			int dx = x + (int) (xc + xc * hsb[1] * Math.cos(rad));
			int dy = y + (int) (yc - yc * hsb[1] * Math.sin(rad));

			Color4I.BLACK.draw(dx - 1, dy - 5, 3, 11);
			Color4I.BLACK.draw(dx - 5, dy - 1, 11, 3);
			Color4I.GRAY.draw(dx, dy - 4, 1, 9);
			Color4I.GRAY.draw(dx - 4, dy, 9, 1);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			int xc = width / 2;
			int yc = height / 2;
			int dx = getMouseX() - getX() - xc;
			int dy = height - 1 - (getMouseY() - getY()) - yc;
			int dSq = dx * dx + dy * dy;

			if (dSq < xc * xc)
			{
				double angle = Math.PI / 2D - Math.atan2(dy, dx);

				if (angle < 0D)
				{
					angle += Math.PI * 2D;
				}

				hsb[0] = (float) (angle / (Math.PI * 2D));
				hsb[1] = (float) Math.sqrt(dSq / (double) (xc * xc));
				setColor(Color4I.hsb(hsb[0], hsb[1], hsb[2]).withAlpha(color.alphai()));
			}
		}
	}

	private class AlphaButton extends SimpleButton
	{
		public static final int GRID_SIZE = 9;

		private AlphaButton()
		{
			super(ColorSelectorPanel.this, "", Icon.EMPTY, (b, m) -> {});
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			GuiHelper.drawHollowRect(x, y, w, h, Color4I.BLACK, false);

			if (allowAlphaEdit && color.alphai() < 255)
			{
				for (int i = 0; i < w; i += GRID_SIZE)
				{
					for (int j = 0; j < h; j += GRID_SIZE)
					{
						((i + j) / GRID_SIZE % 2 == 0 ? Color4I.WHITE : Color4I.GRAY).draw(x + i, y + j, GRID_SIZE, GRID_SIZE);
					}
				}
			}

			color.draw(x, y, w, h);

			if (allowAlphaEdit)
			{
				int xVal = x + (w - 1) * color.alphai() / 255;
				Color4I.BLACK.draw(xVal, y - 2, 3, height + 4);
				Color4I.GRAY.draw(xVal + 1, y - 1, 1, height + 2);
			}
		}

		@Override
		public void onClicked(MouseButton button)
		{
			if (allowAlphaEdit)
			{
				int xVal = width - 1 - (getMouseX() - getX());
				int newAlpha = 255 - MathHelper.clamp(xVal * 255 / width, 0, 255);
				setColor(Color4I.hsb(hsb[0], hsb[1], hsb[2]).withAlpha(newAlpha));
			}
		}
	}

	private class RGBTextBox extends TextBox
	{
		private RGBTextBox()
		{
			super(ColorSelectorPanel.this);
			setTextFromColor(color);
		}

		private void setTextFromColor(Color4I c)
		{
			setText(allowAlphaEdit ? String.format("#%08x", c.rgba()) : String.format("#%06x", c.rgb()));
		}

		@Override
		public boolean isValid(String txt)
		{
			return txt.isEmpty() || HEX.matcher(txt.startsWith("#") ? txt.substring(1) : txt).matches();
		}

		@Override
		public void onEnterPressed()
		{
			String s = getText();

			if (s.startsWith("#"))
			{
				s = s.substring(1);
			}

			if (s.length() == 6 || !allowAlphaEdit)
			{
				s = "FF" + s;
			}

			try
			{
				int col = (int) Long.parseLong(s, 16);
				setColor(allowAlphaEdit ? Color4I.rgba(col) : Color4I.rgb(col & 0xFFFFFF));
				updateHSB(color);
			}
			catch (NumberFormatException ignored)
			{
			}
		}
	}

	private class PaletteSelectorButton extends SimpleTextButton
	{
		private PaletteSelectorButton()
		{
			super(ColorSelectorPanel.this, getPaletteName(currentPalette) + " \u25BC", Icon.EMPTY);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			List<String> palettes = new ArrayList<>(PALETTES.keySet());
			int index = palettes.indexOf(currentPalette) + (button.isRight() ? -1 : 1);
			selectPalette(palettes.get((index + palettes.size()) % palettes.size()));
		}
	}

	private class PaletteButton extends SimpleButton
	{
		private Color4I paletteColor = Color4I.EMPTY;

		private PaletteButton()
		{
			super(ColorSelectorPanel.this, "", Color4I.EMPTY, (b, m) -> ((PaletteButton) b).applyColor());
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			if (!paletteColor.isEmpty())
			{
				paletteColor.draw(x, y, w, h);
				Color4I shade = paletteColor.addBrightness(-0.15F);
				shade.draw(x, y + h - 1, w, 1);
				shade.draw(x + w - 1, y, 1, h);
			}
		}

		private void setPaletteColor(Color4I c)
		{
			paletteColor = c;
		}

		private void applyColor()
		{
			if (!paletteColor.isEmpty())
			{
				setColor(paletteColor);
				updateHSB(paletteColor);
			}
		}
	}
}
