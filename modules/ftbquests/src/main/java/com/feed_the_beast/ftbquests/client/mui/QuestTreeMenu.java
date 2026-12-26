package com.feed_the_beast.ftbquests.client.mui;

import com.feed_the_beast.ftblib.lib.icon.Icon;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 右键菜单的数据结构（对应原版 ContextMenu）。
 * <p>
 * 只保存条目和弹出位置；尺寸在绘制时按文字宽度实时计算，绘制与点击都在 {@link QuestTreeScreen} 里。
 */
@SideOnly(Side.CLIENT)
final class Menu
{
	final List<MenuItem> items = new ArrayList<>();
	int x = 0;
	int y = 0;

	int width(FontRenderer font)
	{
		int w = 40;

		for (MenuItem item : items)
		{
			if (!item.separator)
			{
				w = Math.max(w, font.getStringWidth(item.label) + 22);
			}
		}

		return w;
	}

	int height()
	{
		int h = 6;

		for (MenuItem item : items)
		{
			h += item.separator ? 5 : 12;
		}

		return h;
	}
}

/** 菜单条目：普通项、分隔线、纯文字标签 */
@SideOnly(Side.CLIENT)
final class MenuItem
{
	@Nullable
	final Icon icon;
	final String label;
	@Nullable
	final Runnable action;
	final boolean enabled;
	final boolean separator;
	/** 悬停时显示在 tooltip 里的当前值（配置项用） */
	@Nullable
	String info = null;
	int x = 0;
	int y = 0;
	int w = 0;
	int h = 0;

	MenuItem(@Nullable Icon icon, String label, @Nullable Runnable action)
	{
		this(icon, label, action, true);
	}

	MenuItem(@Nullable Icon icon, String label, @Nullable Runnable action, boolean enabled)
	{
		this.icon = icon;
		this.label = label;
		this.action = action;
		this.enabled = enabled;
		this.separator = false;
	}

	private MenuItem()
	{
		this.icon = null;
		this.label = "";
		this.action = null;
		this.enabled = false;
		this.separator = true;
	}

	static MenuItem separator()
	{
		return new MenuItem();
	}

	static MenuItem label(String label)
	{
		return new MenuItem(null, label, null, false);
	}
}
