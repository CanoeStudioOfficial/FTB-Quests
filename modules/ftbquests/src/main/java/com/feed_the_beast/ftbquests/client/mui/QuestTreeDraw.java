package com.feed_the_beast.ftbquests.client.mui;

import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * 立即模式绘图原语。所有方法都是无状态的静态工具，供 {@link QuestTreeScreen} 直接静态导入使用。
 * <p>
 * 每个方法在绘制前后都会复位 GL 状态，避免和 ModularUI / 原版 FTB 图标的绘制状态互相污染。
 */
@SideOnly(Side.CLIENT)
public final class QuestTreeDraw
{
	private QuestTreeDraw()
	{
	}

	/** 纯色矩形 */
	static void fill(int x, int y, int w, int h, Color4I color)
	{
		if (w <= 0 || h <= 0 || color == null || color.isEmpty())
		{
			return;
		}

		GuiHelper.setupDrawing();
		color.draw(x, y, w, h);
		GlStateManager.enableTexture2D();
		GlStateManager.color(1F, 1F, 1F, 1F);
	}

	/** 1px 边框（画在给定矩形内侧） */
	static void frame(int x, int y, int w, int h, Color4I color)
	{
		fill(x, y, w, 1, color);
		fill(x, y + h - 1, w, 1, color);
		fill(x, y, 1, h, color);
		fill(x + w - 1, y, 1, h, color);
	}

	/** Icon 绘制（含 GL 复位） */
	static void icon(@Nullable Icon icon, int x, int y, int w, int h)
	{
		if (icon == null || icon.isEmpty() || w <= 0 || h <= 0)
		{
			return;
		}

		try
		{
			GuiHelper.setupDrawing();
			GlStateManager.enableTexture2D();
			GlStateManager.color(1F, 1F, 1F, 1F);
			icon.draw(x, y, w, h);
		}
		finally
		{
			RenderHelper.disableStandardItemLighting();
			GuiHelper.setupDrawing();
			GlStateManager.color(1F, 1F, 1F, 1F);
		}
	}

	/** 带阴影的普通文字 */
	static void text(String value, int x, int y, int color)
	{
		if (value == null || value.isEmpty())
		{
			return;
		}

		GuiHelper.setupDrawing();
		Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(value, x, y, color);
	}

	/** 矩形命中测试（宽高必须为正） */
	static boolean inRect(int mx, int my, int x, int y, int w, int h)
	{
		return w > 0 && h > 0 && mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** 按像素宽度截断字符串，超出时补 "..."。 */
	static String trim(String value, int width)
	{
		if (value == null)
		{
			return "";
		}

		FontRenderer font = Minecraft.getMinecraft().fontRenderer;

		if (font.getStringWidth(value) <= width)
		{
			return value;
		}

		StringBuilder builder = new StringBuilder();
		int used = 0;

		for (char c : value.toCharArray())
		{
			int w = font.getCharWidth(c);

			if (used + w > width - 10)
			{
				return builder.append("...").toString();
			}

			builder.append(c);
			used += w;
		}

		return builder.toString();
	}
}
