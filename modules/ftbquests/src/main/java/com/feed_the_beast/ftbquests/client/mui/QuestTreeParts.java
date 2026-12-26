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
	/** 是否是章节组（1.12.2 的章节组就是“有子章节的父章节”），是的话行左侧画展开箭头 */
	final boolean hasChildren;
	/** 章节组当前是否展开 */
	final boolean expanded;
	int x = 0;
	int y = 0;
	int w = 0;
	int h = 0;

	Row(Chapter chapter, boolean expanded)
	{
		this.chapter = chapter;
		this.title = chapter.getTitle();
		int d = 0;
		Chapter group = chapter.group;

		while (group != null && !group.invalid)
		{
			d++;
			group = group.group;
		}

		this.depth = d;
		this.hasChildren = chapter.hasChildren();
		this.expanded = hasChildren && expanded;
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
