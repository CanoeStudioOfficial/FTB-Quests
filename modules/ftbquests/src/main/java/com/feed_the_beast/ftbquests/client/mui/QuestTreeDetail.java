package com.feed_the_beast.ftbquests.client.mui;

import com.cleanroommc.modularui.api.widget.Interactable;
import com.feed_the_beast.ftblib.lib.gui.GuiIcons;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.WidgetType;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftbquests.client.ClientQuestData;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.gui.FTBQuestsTheme;
import com.feed_the_beast.ftbquests.net.MessageTogglePinned;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.reward.Reward;
import com.feed_the_beast.ftbquests.quest.reward.RewardAutoClaim;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskData;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.fill;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.frame;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.icon;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.inRect;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.text;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.trim;

/**
 * 任务详情面板（原版 QuestView）。
 * <p>
 * 独立持有面板状态（当前任务、尺寸、描述滚动），绘制和点击都由本类完成；
 * 屏幕只负责在 {@link #viewed} 上开关面板，并把鼠标事件转进来。
 */
@SideOnly(Side.CLIENT)
final class QuestTreeDetail
{
	private static final int SLOT = 18;
	private static final int SLOT_GAP = 2;
	private static final int GRID_Y = 32;
	private static final int C_PANEL_TEXT = 0xFFFFFFFF;

	private final QuestTreeScreen screen;

	/** 当前查看的任务；null 表示面板关闭 */
	@Nullable
	Quest viewed = null;

	int x = 0;
	int y = 0;
	int w = 0;
	int h = 0;
	int w2 = 0;
	int cols = 1;
	int gridH = 0;
	int textTop = 0;
	int taskSlots = 0;
	int rewardSlots = 0;
	/** 描述文字的滚动行数 */
	int scroll = 0;
	int scrollId = 0;
	boolean editing = false;
	private final List<Reward> rewards = new ArrayList<>();
	private final List<String> lines = new ArrayList<>();

	QuestTreeDetail(QuestTreeScreen screen)
	{
		this.screen = screen;
	}

	/** 鼠标是否落在面板上（面板关闭时永远为 false）。 */
	boolean contains(int mx, int my)
	{
		return viewed != null && inRect(mx, my, x, y, w, h);
	}

	/**
	 * 计算面板规格：16px 标题栏 + 任务/奖励双列网格 + 分隔线 + 描述区，
	 * 尺寸随标题宽度、任务/奖励数量和描述行数自适应，超出屏幕时截断。
	 */
	boolean layout()
	{
		rewards.clear();
		lines.clear();

		Quest quest = viewed;

		if (quest == null || quest.invalid)
		{
			viewed = null;
			return false;
		}

		FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		boolean edit = screen.canEdit();
		editing = edit;

		for (Reward reward : quest.rewards)
		{
			if (edit || reward.getAutoClaimType() != RewardAutoClaim.INVISIBLE)
			{
				rewards.add(reward);
			}
		}

		int ww = SLOT;

		if (!edit && quest.tasks.isEmpty())
		{
			ww = Math.max(ww, font.getStringWidth(I18n.format("ftbquests.gui.no_tasks")) + 8);
		}

		if (!edit && rewards.isEmpty())
		{
			ww = Math.max(ww, font.getStringWidth(I18n.format("ftbquests.gui.no_rewards")) + 8);
		}

		ww = MathHelper.clamp(ww, 70, 140);

		int width = Math.max(200, font.getStringWidth(quest.getTitle()) + 50);
		width = Math.max(width, ww * 2 + 10);
		width = Math.max(width, quest.minWidth);

		if (ThemeProperties.FULL_SCREEN_QUEST.get(quest) == 1)
		{
			width = screen.pw - 1;
		}

		width = Math.min(width, screen.pw - 4);

		// 宽度取奇数：中间 1px 分隔线正好落在中心，左右两半等宽
		if ((width & 1) == 0)
		{
			width--;
		}

		int width2 = width / 2;
		int colCount = Math.max(1, (width2 - 6) / (SLOT + SLOT_GAP));
		int taskCount = quest.tasks.size() + (edit ? 1 : 0);
		int rewardCount = rewards.size() + (edit ? 1 : 0);
		int taskRows = Math.max(1, (taskCount + colCount - 1) / colCount);
		int rewardRows = Math.max(1, (rewardCount + colCount - 1) / colCount);
		int gridHeight = Math.max(taskRows, rewardRows) * (SLOT + SLOT_GAP);

		String subtitle = quest.getSubtitle();

		if (subtitle != null && !subtitle.isEmpty())
		{
			lines.addAll(font.listFormattedStringToWidth(TextFormatting.ITALIC.toString() + TextFormatting.GRAY + subtitle, width - 14));
		}

		boolean showText = !quest.hideTextUntilComplete || (screen.data() != null && quest.isComplete(screen.data()));

		if (showText && !quest.description.isEmpty())
		{
			if (!lines.isEmpty())
			{
				lines.add("");
			}

			for (String line : quest.description)
			{
				List<String> wrapped = line == null || line.isEmpty() ? Collections.emptyList() : font.listFormattedStringToWidth(line, width - 14);

				if (wrapped.isEmpty())
				{
					lines.add("");
				}
				else
				{
					lines.addAll(wrapped);
				}
			}
		}

		int top = 44 + gridHeight;
		int height = Math.max(top, Math.min(top + lines.size() * 9 + 8, screen.ph - 10));
		// 面板整体不能超出屏幕，否则居中出现负坐标
		height = Math.min(height, screen.ph - 4);

		w = width;
		h = height;
		x = (screen.pw - width) / 2;
		y = (screen.ph - height) / 2;
		w2 = width2;
		cols = colCount;
		gridH = gridHeight;
		textTop = top;
		taskSlots = taskCount;
		rewardSlots = rewardCount;
		return true;
	}

	/** 格子矩形。reward = false 是任务列，true 是奖励列；整列在各自半区内居中对齐。 */
	int[] slotRect(boolean reward, int index, int total)
	{
		int usedCols = Math.min(cols, Math.max(1, total));
		int gridW = usedCols * (SLOT + SLOT_GAP) - SLOT_GAP;
		// 左右半区：左 x+1 .. x+w2-1，右 x+w2+1 .. x+w-2，两半等宽
		int halfW = w2 - 1;
		int offX = Math.max(0, (halfW - gridW) / 2);
		int rows = Math.max(1, (total + cols - 1) / cols);
		int maxRows = Math.max(1, (Math.max(taskSlots, rewardSlots) + cols - 1) / cols);
		int offY = Math.max(0, (maxRows - rows) * (SLOT + SLOT_GAP) / 2);
		int sx = x + (reward ? w2 + 1 : 1) + offX + (index % cols) * (SLOT + SLOT_GAP);
		int sy = y + GRID_Y + offY + (index / cols) * (SLOT + SLOT_GAP);
		return new int[] {sx, sy, SLOT, SLOT};
	}

	void draw(int mx, int my)
	{
		if (!layout())
		{
			return;
		}

		Quest quest = viewed;
		Theme theme = FTBQuestsTheme.INSTANCE;
		Color4I border = ThemeProperties.QUEST_VIEW_BORDER.get(quest.chapter);
		QuestData data = screen.data();
		ClientQuestData self = ClientQuestFile.exists() ? ClientQuestFile.INSTANCE.self : null;
		List<String> tooltip = new ArrayList<>();

		if (quest.id != scrollId)
		{
			scrollId = quest.id;
			scroll = 0;
		}

		fill(0, 0, screen.pw, screen.ph, Color4I.DARK_GRAY.withAlpha(120));
		icon(ThemeProperties.QUEST_VIEW_BACKGROUND.get(quest), x, y, w, h);

		theme.drawString(trim(quest.getTitle(), w - 44), x + w / 2, y + 4, ThemeProperties.QUEST_VIEW_TITLE.get(quest), Theme.CENTERED);
		icon(quest.getIcon(), x + 2, y + 2, 12, 12);
		border.draw(x + 1, y + 15, w - 2, 1);

		boolean pinned = ClientQuestFile.exists() && ClientQuestFile.INSTANCE.pinnedQuests.contains(quest.id);
		button(x + w - 14, y + 2, 12, ThemeProperties.CLOSE_ICON.get(), mx, my);
		button(x + w - 26, y + 2, 12, pinned ? ThemeProperties.PIN_ICON_ON.get() : ThemeProperties.PIN_ICON_OFF.get(), mx, my);
		button(x + 1, y + 17, 13, ThemeProperties.LEFT_ARROW.get().withColor(border), mx, my);
		button(x + w - 14, y + 17, 13, ThemeProperties.RIGHT_ARROW.get().withColor(border), mx, my);

		// 双列半区的水平中心：左半 x+1..x+w2-1，右半 x+w2+1..x+w-2
		int leftCenter = x + 1 + (w2 - 1) / 2;
		int rightCenter = leftCenter + w2 + 1;

		theme.drawString(I18n.format("ftbquests.tasks"), leftCenter, y + 20, ThemeProperties.TASKS_TEXT_COLOR.get(quest), Theme.CENTERED);
		theme.drawString(I18n.format("ftbquests.rewards"), rightCenter, y + 20, ThemeProperties.REWARDS_TEXT_COLOR.get(quest), Theme.CENTERED);

		fill(x + w2, y + 16, 1, 22 + gridH, border);
		fill(x + 1, y + 38 + gridH, w - 2, 1, border);

		if (quest.tasks.isEmpty() && !editing)
		{
			theme.drawString(I18n.format("ftbquests.gui.no_tasks"), leftCenter, y + GRID_Y + 5, ThemeProperties.DISABLED_TEXT_COLOR.get(quest), Theme.CENTERED);
		}

		for (int i = 0; i < taskSlots; i++)
		{
			int[] r = slotRect(false, i, taskSlots);
			boolean hover = inRect(mx, my, r[0], r[1], r[2], r[3]);

			// ButtonTask：平时不画底，只在悬停时画 hover 按钮底
			if (hover)
			{
				theme.drawButton(r[0], r[1], SLOT, SLOT, WidgetType.MOUSE_OVER);
			}

			if (i >= quest.tasks.size())
			{
				icon(ThemeProperties.ADD_ICON.get(), r[0] + 1, r[1] + 1, SLOT - 2, SLOT - 2);
			}
			else
			{
				Task task = quest.tasks.get(i);
				TaskData taskData = data == null || task.invalid ? null : data.getTaskData(task);
				task.drawGUI(taskData, r[0] + 1, r[1] + 1, SLOT - 2, SLOT - 2);

				if (taskData != null && taskData.isComplete())
				{
					icon(ThemeProperties.CHECK_ICON.get(), r[0] + SLOT - 9, r[1] + 1, 8, 8);
				}
				else
				{
					// 原版把进度文字按 0.5 缩放画在格子底部中间
					String buttonText = task.getButtonText();

					if (buttonText != null && !buttonText.isEmpty())
					{
						GlStateManager.pushMatrix();
						GlStateManager.translate(r[0] + SLOT + 1F - theme.getStringWidth(buttonText) / 2F, r[1] + 15F, 500F);
						GlStateManager.scale(0.5F, 0.5F, 1F);
						theme.drawString(buttonText, 0, 0, Color4I.WHITE, Theme.SHADOW);
						GlStateManager.popMatrix();
					}
				}

				if (hover)
				{
					tooltip.add(task.getTitle());
					tooltip.add(taskData == null ? "0%" : MathHelper.clamp(taskData.getRelativeProgress(), 0, 100) + "%");
				}
			}
		}

		if (rewards.isEmpty() && !editing)
		{
			theme.drawString(I18n.format("ftbquests.gui.no_rewards"), rightCenter, y + GRID_Y + 5, ThemeProperties.DISABLED_TEXT_COLOR.get(quest), Theme.CENTERED);
		}

		for (int i = 0; i < rewardSlots; i++)
		{
			int[] r = slotRect(true, i, rewardSlots);
			boolean hover = inRect(mx, my, r[0], r[1], r[2], r[3]);

			if (hover)
			{
				theme.drawButton(r[0], r[1], SLOT, SLOT, WidgetType.MOUSE_OVER);
			}

			if (i >= rewards.size())
			{
				icon(ThemeProperties.ADD_ICON.get(), r[0] + 1, r[1] + 1, SLOT - 2, SLOT - 2);
			}
			else
			{
				Reward reward = rewards.get(i);
				icon(reward.getIcon(), r[0] + 1, r[1] + 1, SLOT - 2, SLOT - 2);

				boolean claimed = false;

				if (self != null)
				{
					if (self.isRewardClaimedSelf(reward))
					{
						icon(ThemeProperties.CHECK_ICON.get(), r[0] + SLOT - 9, r[1] + 1, 8, 8);
						claimed = true;
					}
					else if (data != null && quest.isComplete(data))
					{
						icon(ThemeProperties.ALERT_ICON.get(), r[0] + SLOT - 9, r[1] + 1, 8, 8);
					}
				}

				if (!claimed)
				{
					String buttonText = reward.getButtonText();

					if (buttonText != null && !buttonText.isEmpty())
					{
						GlStateManager.pushMatrix();
						GlStateManager.translate(r[0] + SLOT + 1F - theme.getStringWidth(buttonText) / 2F, r[1] + 15F, 500F);
						GlStateManager.scale(0.5F, 0.5F, 1F);
						theme.drawString(buttonText, 0, 0, Color4I.WHITE, Theme.SHADOW);
						GlStateManager.popMatrix();
					}
				}

				if (hover)
				{
					tooltip.add(reward.getTitle());
				}
			}
		}

		int descH = Math.max(0, h - textTop - 2);
		int visibleLines = descH / 9;
		int maxScroll = Math.max(0, lines.size() - visibleLines);
		scroll = (int) MathHelper.clamp(scroll, 0, maxScroll);

		for (int i = 0; i < visibleLines && i + scroll < lines.size(); i++)
		{
			text(lines.get(i + scroll), x + 4, y + textTop + i * 9, C_PANEL_TEXT);
		}

		// 和原版一样：内容超出时右侧画细滚动条
		if (maxScroll > 0)
		{
			int barH = Math.max(10, descH * visibleLines / Math.max(1, lines.size()));
			int barY = y + textTop + (int) ((descH - barH) * (scroll / (double) maxScroll));
			fill(x + w - 3, y + textTop, 2, descH, Color4I.WHITE.withAlpha(40));
			fill(x + w - 3, barY, 2, barH, Color4I.WHITE.withAlpha(130));
		}

		if (!quest.guidePage.isEmpty())
		{
			button(x + 2, y + h - 14, 12, GuiIcons.INFO, mx, my);
		}

		if (!tooltip.isEmpty())
		{
			screen.drawTooltip(tooltip, mx, my);
		}
	}

	/** 点击处理；返回时面板可能已关闭。 */
	void click(int button, int mx, int my)
	{
		if (!layout())
		{
			return;
		}

		Quest quest = viewed;

		if (!inRect(mx, my, x, y, w, h))
		{
			viewed = null;
			return;
		}

		if (inRect(mx, my, x + w - 14, y + 2, 12, 12))
		{
			Interactable.playButtonClickSound();
			viewed = null;
			return;
		}

		if (inRect(mx, my, x + w - 26, y + 2, 12, 12))
		{
			Interactable.playButtonClickSound();
			new MessageTogglePinned(quest.id).sendToServer();
			return;
		}

		if (inRect(mx, my, x + 1, y + 17, 13, 13))
		{
			Interactable.playButtonClickSound();
			screen.openDependencyList(quest, true);
			return;
		}

		if (inRect(mx, my, x + w - 14, y + 17, 13, 13))
		{
			Interactable.playButtonClickSound();
			screen.openDependencyList(quest, false);
			return;
		}

		if (!quest.guidePage.isEmpty() && inRect(mx, my, x + 2, y + h - 14, 12, 12))
		{
			Interactable.playButtonClickSound();
			screen.handleClick("guide", quest.guidePage);
			return;
		}

		QuestData data = screen.data();

		for (int i = 0; i < taskSlots; i++)
		{
			int[] r = slotRect(false, i, taskSlots);

			if (!inRect(mx, my, r[0], r[1], r[2], r[3]))
			{
				continue;
			}

			if (i >= quest.tasks.size())
			{
				screen.openTypePicker(quest, null, false);
				return;
			}

			Task task = quest.tasks.get(i);

			if (button == 0)
			{
				Interactable.playButtonClickSound();
				task.onButtonClicked(data != null && !task.invalid && task.quest.canStartTasks(data) && !task.isComplete(data));
			}
			else if (button == 1 && screen.canEdit())
			{
				screen.openTaskMenu(task, mx, my);
			}

			return;
		}

		ClientQuestData self = ClientQuestFile.exists() ? ClientQuestFile.INSTANCE.self : null;

		for (int i = 0; i < rewardSlots; i++)
		{
			int[] r = slotRect(true, i, rewardSlots);

			if (!inRect(mx, my, r[0], r[1], r[2], r[3]))
			{
				continue;
			}

			if (i >= rewards.size())
			{
				screen.openTypePicker(quest, null, true);
				return;
			}

			Reward reward = rewards.get(i);

			if (button == 0)
			{
				Interactable.playButtonClickSound();
				reward.onButtonClicked(self != null && data != null && quest.isComplete(data) && !self.isRewardClaimedSelf(reward));
			}
			else if (button == 1 && screen.canEdit())
			{
				screen.openRewardMenu(reward, mx, my);
			}

			return;
		}
	}

	/** 小图标按钮：悬停时画按钮底 */
	private void button(int bx, int by, int size, Icon ico, int mx, int my)
	{
		if (inRect(mx, my, bx, by, size, size))
		{
			FTBQuestsTheme.INSTANCE.drawButton(bx, by, size, size, WidgetType.MOUSE_OVER);
		}

		icon(ico, bx + 1, by + 1, size - 2, size - 2);
	}
}
