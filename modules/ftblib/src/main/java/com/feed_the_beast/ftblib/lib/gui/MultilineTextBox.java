package com.feed_the_beast.ftblib.lib.gui;

import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Text box that supports multiple lines and soft wrapping
 *
 * @author LatvianModder
 */
public class MultilineTextBox extends TextBox
{
	private static class Line
	{
		private final int start, end;

		private Line(int s, int e)
		{
			start = s;
			end = e;
		}
	}

	private static final int PADDING = 4;

	private int cursor = 0;
	private int selection = 0;
	private int frame = 0;

	public MultilineTextBox(Panel panel)
	{
		super(panel);
		recalculateHeight();
	}

	private List<Line> getLines(int maxWidth)
	{
		Theme theme = getGui().getTheme();
		String text = getText();
		List<Line> lines = new ArrayList<>();
		int start = 0;
		int w = 0;

		for (int i = 0; i < text.length(); i++)
		{
			char c = text.charAt(i);

			if (c == '\n')
			{
				lines.add(new Line(start, i));
				start = i + 1;
				w = 0;
				continue;
			}

			int charWidth = theme.getStringWidth(String.valueOf(c));

			if (i > start && w + charWidth > maxWidth)
			{
				lines.add(new Line(start, i));
				start = i;
				w = 0;
			}

			w += charWidth;
		}

		lines.add(new Line(start, text.length()));
		return lines;
	}

	private List<Line> getLines()
	{
		return getLines(Math.max(1, width - PADDING * 2));
	}

	public void recalculateHeight()
	{
		setHeight(PADDING * 2 + getLines().size() * (getGui().getTheme().getFontHeight() + 1));
	}

	private static int getLineIndex(List<Line> lines, int pos)
	{
		for (int i = 0; i < lines.size(); i++)
		{
			if (pos <= lines.get(i).end)
			{
				return i;
			}
		}

		return lines.size() - 1;
	}

	private int getPosAt(List<Line> lines, int lineIndex, int x)
	{
		Line line = lines.get(MathHelper.clamp(lineIndex, 0, lines.size() - 1));
		Theme theme = getGui().getTheme();
		int w = 0;

		for (int i = line.start; i < line.end; i++)
		{
			int charWidth = theme.getStringWidth(String.valueOf(getText().charAt(i)));

			if (w + charWidth / 2 > x)
			{
				return i;
			}

			w += charWidth;
		}

		return line.end;
	}

	private void moveCursor(int pos, boolean select)
	{
		cursor = MathHelper.clamp(pos, 0, getText().length());

		if (!select)
		{
			selection = cursor;
		}
	}

	public int getCursorPos()
	{
		return cursor;
	}

	public boolean hasSelection()
	{
		return cursor != selection;
	}

	@Override
	public String getSelectedText()
	{
		return getText().substring(Math.min(cursor, selection), Math.max(cursor, selection));
	}

	public void insertText(String s)
	{
		if (s.isEmpty() || !allowInput())
		{
			return;
		}

		String text = getText();
		int start = Math.min(cursor, selection);
		int end = Math.max(cursor, selection);
		int limit = charLimit - (text.length() - (end - start));
		String insert = s.length() > limit ? s.substring(0, Math.max(0, limit)) : s;
		setText(text.substring(0, start) + insert + text.substring(end));
		moveCursor(start + insert.length(), false);
		recalculateHeight();
	}

	private void delete(int dir)
	{
		if (!allowInput())
		{
			return;
		}

		String text = getText();
		int start = Math.min(cursor, selection);
		int end = Math.max(cursor, selection);

		if (start == end)
		{
			if (dir < 0)
			{
				if (cursor == 0)
				{
					return;
				}

				start = cursor - 1;
			}
			else
			{
				if (cursor >= text.length())
				{
					return;
				}

				end = cursor + 1;
			}
		}

		setText(text.substring(0, start) + text.substring(end));
		moveCursor(start, false);
		recalculateHeight();
	}

	private void moveCursorVertical(int dir)
	{
		List<Line> lines = getLines();
		int lineIndex = getLineIndex(lines, cursor);
		int x = getGui().getTheme().getStringWidth(getText().substring(lines.get(lineIndex).start, cursor));
		int target = MathHelper.clamp(lineIndex + dir, 0, lines.size() - 1);

		if (target == lineIndex)
		{
			moveCursor(dir < 0 ? 0 : getText().length(), isShiftKeyDown());
		}
		else
		{
			moveCursor(getPosAt(lines, target, x), isShiftKeyDown());
		}
	}

	@Override
	public boolean keyPressed(int key, char keyChar)
	{
		if (!isFocused())
		{
			return false;
		}
		else if (isKeyComboCtrlA(key))
		{
			cursor = getText().length();
			selection = 0;
			return true;
		}
		else if (isKeyComboCtrlC(key))
		{
			setClipboardString(getSelectedText());
			return true;
		}
		else if (isKeyComboCtrlX(key))
		{
			setClipboardString(getSelectedText());
			delete(1);
			return true;
		}
		else if (isKeyComboCtrlV(key))
		{
			insertText(getClipboardString());
			return true;
		}

		switch (key)
		{
			case Keyboard.KEY_RETURN:
				if (isShiftKeyDown())
				{
					setFocused(false);
					onEnterPressed();
				}
				else
				{
					insertText("\n");
				}
				return true;
			case Keyboard.KEY_TAB:
				setFocused(false);
				onTabPressed();
				return true;
			case Keyboard.KEY_BACK:
				delete(-1);
				return true;
			case Keyboard.KEY_DELETE:
				delete(1);
				return true;
			case Keyboard.KEY_LEFT:
				moveCursor(cursor - 1, isShiftKeyDown());
				return true;
			case Keyboard.KEY_RIGHT:
				moveCursor(cursor + 1, isShiftKeyDown());
				return true;
			case Keyboard.KEY_UP:
				moveCursorVertical(-1);
				return true;
			case Keyboard.KEY_DOWN:
				moveCursorVertical(1);
				return true;
			case Keyboard.KEY_HOME:
			{
				List<Line> lines = getLines();
				moveCursor(lines.get(getLineIndex(lines, cursor)).start, isShiftKeyDown());
				return true;
			}
			case Keyboard.KEY_END:
			{
				List<Line> lines = getLines();
				moveCursor(lines.get(getLineIndex(lines, cursor)).end, isShiftKeyDown());
				return true;
			}
			default:
				if (allowInput() && ChatAllowedCharacters.isAllowedCharacter(keyChar))
				{
					insertText(Character.toString(keyChar));
					return true;
				}

				return false;
		}
	}

	@Override
	public boolean mousePressed(MouseButton button)
	{
		if (!isMouseOver())
		{
			setFocused(false);
			return false;
		}

		setFocused(true);

		if (button.isLeft())
		{
			int lineHeight = getGui().getTheme().getFontHeight() + 1;
			int lineIndex = (getMouseY() - getY() - PADDING) / lineHeight;
			moveCursor(getPosAt(getLines(), lineIndex, getMouseX() - getX() - PADDING), isShiftKeyDown());
		}
		else if (button.isRight() && allowInput())
		{
			setText("");
			moveCursor(0, false);
			recalculateHeight();
		}

		return true;
	}

	@Override
	public void tick()
	{
		frame++;
	}

	@Override
	public void draw(Theme theme, int x, int y, int w, int h)
	{
		recalculateHeight();
		drawTextBox(theme, x, y, w, h);

		String text = getText();
		int lineHeight = theme.getFontHeight() + 1;

		if (text.isEmpty() && !isFocused())
		{
			if (!ghostText.isEmpty())
			{
				theme.drawString(TextFormatting.ITALIC + ghostText, x + PADDING, y + PADDING, Color4I.GRAY, 0);
			}

			return;
		}

		Color4I col = isTextValid() ? (textColor.isEmpty() ? theme.getContentColor(WidgetType.NORMAL) : textColor) : Color4I.RED;
		List<Line> lines = getLines(Math.max(1, w - PADDING * 2));
		int selStart = Math.min(cursor, selection);
		int selEnd = Math.max(cursor, selection);

		GuiHelper.pushScissor(getScreen(), x, y, w, h);

		for (int i = 0; i < lines.size(); i++)
		{
			Line line = lines.get(i);
			int lineY = y + PADDING + i * lineHeight;

			if (selStart != selEnd)
			{
				int from = Math.max(selStart, line.start);
				int to = Math.min(selEnd, line.end);

				if (from < to)
				{
					int x0 = x + PADDING + theme.getStringWidth(text.substring(line.start, from));
					int x1 = x + PADDING + theme.getStringWidth(text.substring(line.start, to));
					Color4I.WHITE.withAlpha(60).draw(x0, lineY - 1, x1 - x0, theme.getFontHeight() + 1);
				}
			}

			theme.drawString(text.substring(line.start, line.end), x + PADDING, lineY, col, 0);
		}

		if (isFocused() && frame / 6 % 2 == 0)
		{
			int lineIndex = getLineIndex(lines, cursor);
			Line line = lines.get(lineIndex);
			int cursorX = x + PADDING + theme.getStringWidth(text.substring(line.start, Math.min(cursor, line.end)));
			col.draw(cursorX, y + PADDING + lineIndex * lineHeight, 1, theme.getFontHeight());
		}

		GuiHelper.popScissor(getScreen());
	}
}
