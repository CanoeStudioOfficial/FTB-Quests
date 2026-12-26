package com.feed_the_beast.ftbquests.client.mui;

import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * 任务/奖励类型选择器的状态（选中类型后才会真正创建对象）。
 * 尺寸字段由 {@link QuestTreeScreen#drawPicker} 每帧写入，点击时直接复用。
 */
@SideOnly(Side.CLIENT)
final class TypePicker
{
	@Nullable
	Quest targetQuest = null;
	@Nullable
	double[] pos = null;
	boolean reward = false;
	double scroll = 0D;
	int x = 0;
	int y = 0;
	int w = 0;
	int h = 0;
	int listTop = 0;
	int listH = 0;
}

/** 章节面板里的一行（含层级缩进和已算好的显示标题） */
@SideOnly(Side.CLIENT)
final class Row
{
	final Chapter chapter;
	final String title;
	final int depth;
	int x = 0;
	int y = 0;
	int w = 0;
	int h = 0;

	Row(Chapter chapter)
	{
		this.chapter = chapter;
		this.title = chapter.getTitle();
		int d = 0;
		Chapter group = chapter.group;

		while (group != null)
		{
			d++;
			group = group.group;
		}

		this.depth = d;
	}
}

/** 左侧 20px 条上的章节标签 */
@SideOnly(Side.CLIENT)
final class ChapterTab
{
	final Chapter chapter;
	final int x;
	final int y;
	final int w;
	final int h;

	ChapterTab(Chapter chapter, int x, int y, int w, int h)
	{
		this.chapter = chapter;
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}
}

/** 右侧竖排按钮 */
@SideOnly(Side.CLIENT)
final class ScreenButton
{
	final int x;
	final int y;
	final Icon icon;
	final Runnable action;

	ScreenButton(int x, int y, Icon icon, Runnable action)
	{
		this.x = x;
		this.y = y;
		this.icon = icon;
		this.action = action;
	}
}
