package com.feed_the_beast.ftbquests.client.mui;

import com.cleanroommc.modularui.api.MCHelper;
import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.GuiScreenWrapper;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.IOpenableGui;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.WidgetType;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.client.ClientQuestData;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.gui.GuiEmergencyItems;
import com.feed_the_beast.ftbquests.gui.GuiRewardNotifications;
import com.feed_the_beast.ftbquests.gui.GuiRewardTables;
import com.feed_the_beast.ftbquests.net.MessageClaimAllRewards;
import com.feed_the_beast.ftbquests.net.MessageTogglePinned;
import com.feed_the_beast.ftbquests.net.edit.MessageChangeProgress;
import com.feed_the_beast.ftbquests.net.edit.MessageCreateObject;
import com.feed_the_beast.ftbquests.net.edit.MessageCreateTaskAt;
import com.feed_the_beast.ftbquests.net.edit.MessageMoveChapter;
import com.feed_the_beast.ftbquests.quest.ChangeProgress;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.QuestObject;
import com.feed_the_beast.ftbquests.quest.QuestObjectBase;
import com.feed_the_beast.ftbquests.quest.QuestShape;
import com.feed_the_beast.ftbquests.quest.reward.Reward;
import com.feed_the_beast.ftbquests.quest.reward.RewardAutoClaim;
import com.feed_the_beast.ftbquests.quest.reward.RewardType;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskData;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * ModularUI 版任务书界面（立即模式重写版）。
 * <p>
 * 核心设计：<b>不缓存任何控件树</b>。每次绘制都直接从 {@link ClientQuestFile} 的实时数据计算：
 * 章节列表、当前章节的任务列表、每个任务的屏幕矩形。因此：
 * <ul>
 *     <li>服务端同步/编辑后不可能出现“界面空白/数据不同步”，也不需要重建控件</li>
 *     <li>任务坐标 → 屏幕坐标是固定映射（不依赖最小坐标），新增任务不会让已有节点漂移</li>
 *     <li>所有绘制集中在一个全屏控件里，GL 状态在每次 FTB 图标绘制前后复位，不会互相污染</li>
 * </ul>
 * 交互（点击/右键/滚轮/拖拽）都用矩形命中测试实现，行为可预测。
 */
@SideOnly(Side.CLIENT)
public final class QuestTreeScreen
{
	private static final String OWNER = "ftbquests";
	private static final String PANEL_NAME = "ftbq_quest_tree_mui";

	/** 左右装饰条宽度 */
	private static final int SIDE = 20;
	private static final int ROW_H = 14;
	private static final int BTN = 20;

	private static final int ZOOM_DEFAULT = 16;
	private static final int ZOOM_MIN = 4;
	private static final int ZOOM_MAX = 28;
	private static final int ZOOM_STEP = 4;

	private static final Color4I WHITE = Color4I.WHITE;
	private static final Color4I DARK_GRAY = Color4I.rgb(0x555555);
	private static final Color4I BLACK = Color4I.rgb(0x000000);

	private static final int C_PANEL_TEXT = 0xFFFFFFFF;
	private static final int C_DIM_TEXT = 0xFFAAAAAA;
	private static final int C_DISABLED_TEXT = 0xFF777777;

	/** 上次查看的章节 id，重新打开界面时恢复 */
	private static int lastChapterId = 0;
	@Nullable
	private static QuestTreeScreen current = null;

	private final int pw;
	private final int ph;

	@Nullable
	private ModularPanel panel = null;
	@Nullable
	private Root root = null;

	private int zoom = ZOOM_DEFAULT;
	private double scrollX = 0D;
	private double scrollY = 0D;
	private double chapterScroll = 0D;
	private int chapterSlide = 0;
	private boolean chapterPinned = true;
	private boolean panning = false;
	private int lastPanX = 0;
	private int lastPanY = 0;

	@Nullable
	private Quest viewedQuest = null;
	@Nullable
	private Quest movingQuest = null;
	@Nullable
	private Menu menu = null;
	@Nullable
	private TypePicker picker = null;

	/** 每帧刷新的缓存 */
	private final List<Quest> quests = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private final List<ChapterTab> chapterTabs = new ArrayList<>();

	private QuestTreeScreen(int pw, int ph)
	{
		this.pw = pw;
		this.ph = ph;
	}

	// ------------------------------------------------------------------ 入口

	/** 文件被同步后由 {@link ClientQuestFile#refreshGui()} 调用。立即模式下不需要做任何事。 */
	public static void onFileChanged()
	{
	}

	public static void open()
	{
		ScaledResolution res = new ScaledResolution(Minecraft.getMinecraft());
		QuestTreeScreen tree = new QuestTreeScreen(res.getScaledWidth(), res.getScaledHeight());
		ModularScreen screen = new ModularScreen(OWNER, context -> tree.buildPanel());
		// 必须先注入 UISettings，否则 JEI 在 GuiOpenEvent 阶段读取 RecipeViewerSettings 会抛异常
		screen.getContext().setSettings(new UISettings());
		MCHelper.displayScreen(new GuiScreenWrapper(screen));
	}

	private ModularPanel buildPanel()
	{
		current = this;
		panel = ModularPanel.defaultPanel(PANEL_NAME, pw, ph);
		panel.disableThemeBackground(true);
		panel.disableHoverBackground();

		root = new Root(this);
		root.full();
		panel.child(root);

		refreshFrame();
		centerChapter();
		return panel;
	}

	// ------------------------------------------------------------------ 数据

	@Nullable
	private static QuestData data()
	{
		return ClientQuestFile.exists() ? ClientQuestFile.INSTANCE.self : null;
	}

	private static boolean canEdit()
	{
		return ClientQuestFile.exists() && ClientQuestFile.INSTANCE.canEdit();
	}

	@Nullable
	private static Chapter chapterById(int id)
	{
		return ClientQuestFile.exists() && id != 0 ? ClientQuestFile.INSTANCE.getChapter(id) : null;
	}

	@Nullable
	private Chapter selectedChapter()
	{
		Chapter chapter = chapterById(lastChapterId);

		if (chapter == null && ClientQuestFile.exists() && !ClientQuestFile.INSTANCE.chapters.isEmpty())
		{
			chapter = firstChapter();
			lastChapterId = chapter == null ? 0 : chapter.id;
		}

		return chapter;
	}

	@Nullable
	private static Chapter firstChapter()
	{
		if (!ClientQuestFile.exists())
		{
			return null;
		}

		for (Chapter chapter : ClientQuestFile.INSTANCE.chapters)
		{
			if (chapter != null && !chapter.invalid)
			{
				return chapter;
			}
		}

		return null;
	}

	private void refreshFrame()
	{
		quests.clear();
		rows.clear();

		if (!ClientQuestFile.exists())
		{
			return;
		}

		for (Chapter chapter : ClientQuestFile.INSTANCE.chapters)
		{
			if (chapter != null && !chapter.invalid)
			{
				rows.add(new Row(chapter));
			}
		}

		Chapter chapter = selectedChapter();

		if (chapter == null || chapter.invalid)
		{
			return;
		}

		QuestData data = data();
		boolean showAll = data == null || canEdit();

		for (Quest quest : chapter.quests)
		{
			if (quest == null || quest.invalid)
			{
				continue;
			}

			if (!showAll && !quest.isVisible(data))
			{
				continue;
			}

			quests.add(quest);
		}

		clampScroll();
	}

	// ------------------------------------------------------------------ 几何

	private int canvasX()
	{
		return SIDE;
	}

	private int canvasY()
	{
		return 1;
	}

	private int canvasW()
	{
		return Math.max(1, pw - SIDE * 2);
	}

	private int canvasH()
	{
		return Math.max(1, ph - 2);
	}

	private double nodeSize()
	{
		return zoom * 3D / 2D;
	}

	private double nodeSpacing()
	{
		Chapter chapter = selectedChapter();
		double spacing = chapter == null ? 1D : ThemeProperties.QUEST_SPACING.get(chapter);
		return zoom * Math.max(0.25D, spacing) / 4D;
	}

	/** 任务在屏幕上的矩形。固定映射：只由任务自身坐标和滚动量决定。 */
	private int[] questRect(Quest quest)
	{
		double bs = nodeSize();
		double bp = nodeSpacing();
		double w = quest.getWidth();
		double h = quest.getHeight();
		double x = canvasX() + (quest.getX() - w / 2D) * (bs + bp) + bp / 2D - scrollX;
		double y = canvasY() + (quest.getY() - h / 2D) * (bs + bp) + bp / 2D - scrollY;
		int left = (int) Math.round(x);
		int top = (int) Math.round(y);
		return new int[] {left, top, (int) Math.round(bs * w), (int) Math.round(bs * h)};
	}

	/** {@link #questRect} 的逆运算 */
	private double[] canvasToQuest(double mx, double my)
	{
		double bs = nodeSize();
		double bp = nodeSpacing();
		double qx = (mx - canvasX() + scrollX - bp / 2D) / (bs + bp) + 0.5D;
		double qy = (my - canvasY() + scrollY - bp / 2D) / (bs + bp) + 0.5D;
		double grid = ClientQuestFile.exists() ? ClientQuestFile.INSTANCE.gridScale : 0D;

		if (grid <= 0.001D)
		{
			return new double[] {MathHelper.floor(qx + 0.5D), MathHelper.floor(qy + 0.5D)};
		}

		double s = 1D / grid;
		return new double[] {MathHelper.floor(qx * s + 0.5D) / s, MathHelper.floor(qy * s + 0.5D) / s};
	}

	private double worldLeft()
	{
		double minX = 0D;

		for (Quest quest : quests)
		{
			minX = Math.min(minX, quest.getX() - quest.getWidth() / 2D);
		}

		return (minX - 2D) * (nodeSize() + nodeSpacing());
	}

	private double worldTop()
	{
		double minY = 0D;

		for (Quest quest : quests)
		{
			minY = Math.min(minY, quest.getY() - quest.getHeight() / 2D);
		}

		return (minY - 2D) * (nodeSize() + nodeSpacing());
	}

	private double worldRight()
	{
		double maxX = 1D;

		for (Quest quest : quests)
		{
			maxX = Math.max(maxX, quest.getX() + quest.getWidth() / 2D);
		}

		return (maxX + 2D) * (nodeSize() + nodeSpacing());
	}

	private double worldBottom()
	{
		double maxY = 1D;

		for (Quest quest : quests)
		{
			maxY = Math.max(maxY, quest.getY() + quest.getHeight() / 2D);
		}

		return (maxY + 2D) * (nodeSize() + nodeSpacing());
	}

	private void clampScroll()
	{
		double minX = worldLeft() - 32D;
		double minY = worldTop() - 32D;
		scrollX = MathHelper.clamp(scrollX, minX, Math.max(minX, worldRight() - canvasW() + 32D));
		scrollY = MathHelper.clamp(scrollY, minY, Math.max(minY, worldBottom() - canvasH() + 32D));
	}

	private void centerOn(Quest quest)
	{
		int[] r = questRect(quest);
		scrollX += r[0] + r[2] / 2D - (canvasX() + canvasW() / 2D);
		scrollY += r[1] + r[3] / 2D - (canvasY() + canvasH() / 2D);
		clampScroll();
	}

	private void selectChapter(Chapter chapter)
	{
		if (chapter == null || chapter.invalid)
		{
			return;
		}

		lastChapterId = chapter.id;
		viewedQuest = null;
		chapterScroll = 0D;
		refreshFrame();
		centerChapter();
	}

	/** 把当前章节的所有任务居中显示。 */
	private void centerChapter()
	{
		if (quests.isEmpty())
		{
			scrollX = 0D;
			scrollY = 0D;
			clampScroll();
			return;
		}

		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double maxY = -Double.MAX_VALUE;

		for (Quest quest : quests)
		{
			minX = Math.min(minX, quest.getX() - quest.getWidth() / 2D);
			minY = Math.min(minY, quest.getY() - quest.getHeight() / 2D);
			maxX = Math.max(maxX, quest.getX() + quest.getWidth() / 2D);
			maxY = Math.max(maxY, quest.getY() + quest.getHeight() / 2D);
		}

		double scale = nodeSize() + nodeSpacing();
		scrollX = (minX + maxX) / 2D * scale - canvasW() / 2D;
		scrollY = (minY + maxY) / 2D * scale - canvasH() / 2D;
		clampScroll();
	}

	private int chapterPanelWidth()
	{
		FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		int w = 110;

		for (Row row : rows)
		{
			w = Math.max(w, 30 + font.getStringWidth(row.title));
		}

		return MathHelper.clamp(w, 100, 260);
	}

	// ------------------------------------------------------------------ 绘制入口

	private void drawScreen(ModularGuiContext context)
	{
		refreshFrame();

		int mx = context.getAbsMouseX();
		int my = context.getAbsMouseY();

		updateChapterSlide(mx, my);

		drawPanelBackground();
		drawSideStrips(mx, my);
		drawChapterPanel(mx, my);
		drawCanvas(mx, my);
		drawOtherButtons(mx, my);
		drawDetail(mx, my);
		drawMenu(mx, my);
		drawPicker(mx, my);
		drawHoverTooltip(mx, my);

		if (movingQuest != null)
		{
			text(I18n.format("ftbquests.gui.move_quest_hint"), mx + 12, my + 12, C_PANEL_TEXT);
		}
	}

	private void drawPanelBackground()
	{
		icon(ThemeProperties.BACKGROUND.get(), 0, 0, pw, ph);
	}

	private void drawSideStrips(int mx, int my)
	{
		Color4I bg = ThemeProperties.WIDGET_BACKGROUND.get();
		Color4I border = ThemeProperties.WIDGET_BORDER.get();
		fill(0, 0, SIDE, ph, bg);
		fill(pw - SIDE, 0, SIDE, ph, bg);
		fill(SIDE - 1, 0, 1, ph, border);
		fill(pw - SIDE, 0, 1, ph, border);
		drawChapterTabs(mx, my);
	}

	/** 左侧 20px 条上的章节标签：面板收起时显示，悬停可展开完整列表。 */
	private void drawChapterTabs(int mx, int my)
	{
		chapterTabs.clear();

		if (!ClientQuestFile.exists() || chapterSlide > 0)
		{
			return;
		}

		Chapter selected = selectedChapter();
		QuestData data = data();
		UUID uuid = playerId();
		int y = 2;

		for (Chapter chapter : ClientQuestFile.INSTANCE.chapters)
		{
			if (chapter == null || chapter.invalid || (chapter.group != null && !chapter.group.invalid))
			{
				continue;
			}

			if (!canEdit() && !chapter.isVisible(data))
			{
				continue;
			}

			if (y + BTN > ph - 2)
			{
				break;
			}

			if (chapter == selected || (selected != null && selected.group == chapter))
			{
				ThemeProperties.WIDGET_BACKGROUND.get(selected).draw(1, y, SIDE - 2, BTN);
			}

			icon(chapter.getIcon(), 2, y + 2, SIDE - 4, SIDE - 4);

			if (chapter.quests.isEmpty() && !chapter.hasChildren())
			{
				icon(ThemeProperties.CLOSE_ICON.get(), SIDE - 9, y + 1, 6, 6);
			}
			else if (data != null && uuid != null && chapter.hasUnclaimedRewards(uuid, data, true))
			{
				icon(ThemeProperties.ALERT_ICON.get(), SIDE - 9, y + 1, 6, 6);
			}
			else if (data != null && chapter.isComplete(data))
			{
				icon(ThemeProperties.CHECK_ICON.get(), SIDE - 10, y, 8, 8);
			}

			chapterTabs.add(new ChapterTab(chapter, 1, y, SIDE - 2, BTN));
			y += BTN;
		}
	}

	// ------------------------------------------------------------------ 章节面板

	private void updateChapterSlide(int mx, int my)
	{
		int width = chapterPanelWidth();
		boolean overStrip = mx < SIDE && my >= 1 && my < ph - 1;
		boolean overPanel = chapterSlide > 0 && mx >= chapterSlide - width && mx < chapterSlide && my >= 1 && my < ph - 1;

		boolean expand = viewedQuest == null && (overStrip || overPanel || chapterPinned || menu != null || picker != null);

		chapterSlide = expand ? Math.min(width, chapterSlide + 16) : Math.max(0, chapterSlide - 16);
	}

	private void drawChapterPanel(int mx, int my)
	{
		int width = chapterPanelWidth();

		if (chapterSlide <= 0)
		{
			return;
		}

		int x = chapterSlide - width;
		Chapter chapter = selectedChapter();
		icon(chapter == null ? ThemeProperties.CHAPTER_PANEL_BACKGROUND.get() : ThemeProperties.CHAPTER_PANEL_BACKGROUND.get(chapter), x, 1, width, ph - 2);
		frame(x, 1, width, ph - 2, ThemeProperties.WIDGET_BORDER.get());

		int top = 3;
		int right = x + width - 2;

		// 标题行（含固定按钮）
		ClientQuestFile file = ClientQuestFile.exists() ? ClientQuestFile.INSTANCE : null;
		String title = file == null ? "" : file.getUnformattedTitle();
		text(trim(title, width - 24), x + 4, top + 4, C_PANEL_TEXT);
		icon(chapterPinned ? ThemeProperties.PIN_ICON_ON.get() : ThemeProperties.PIN_ICON_OFF.get(), right - 12, top + 3, 10, 10);
		top += ROW_H + 2;
		fill(x + 3, top, width - 6, 1, ThemeProperties.WIDGET_BORDER.get());
		top += 3;

		int listH = ph - top - ROW_H - 6;
		double contentH = rows.size() * (ROW_H + 1);
		chapterScroll = MathHelper.clamp(chapterScroll, 0D, Math.max(0D, contentH - listH));

		for (int i = 0; i < rows.size(); i++)
		{
			Row row = rows.get(i);
			int y = top + (int) Math.round(i * (ROW_H + 1) - chapterScroll);

			if (y + ROW_H < top || y > top + listH)
			{
				continue;
			}

			row.x = x + 3;
			row.y = y;
			row.w = width - 6;
			row.h = ROW_H;

			boolean hover = mx >= row.x && mx < row.x + row.w && my >= y && my < y + ROW_H;
			boolean selected = chapter != null && chapter.id == row.chapter.id;

			if (selected)
			{
				fill(row.x, y, row.w, ROW_H, ThemeProperties.SELECTED_HILITE_1.get(row.chapter));
				fill(row.x, y, row.w / 2, ROW_H, ThemeProperties.SELECTED_HILITE_2.get(row.chapter));
			}
			else if (hover)
			{
				Theme.DEFAULT.drawButton(row.x, y, row.w, ROW_H, WidgetType.MOUSE_OVER);
			}

			icon(row.chapter.getIcon(), row.x + 2 + row.depth * 6, y + 1, 12, 12);
			text(trim(row.title, row.w - 20 - row.depth * 6), row.x + 17 + row.depth * 6, y + 3, selected || hover ? C_PANEL_TEXT : C_DIM_TEXT);
		}

		// 新建章节行
		int addY = top + listH + 2;
		boolean addHover = mx >= x + 3 && mx < x + width - 3 && my >= addY && my < addY + ROW_H;

		if (addHover)
		{
			Theme.DEFAULT.drawButton(x + 3, addY, width - 6, ROW_H, WidgetType.MOUSE_OVER);
		}

		icon(ThemeProperties.ADD_ICON.get(), x + 5, addY + 1, 12, 12);
		text(I18n.format("ftbquests.chapter"), x + 20, addY + 3, addHover ? C_PANEL_TEXT : C_DIM_TEXT);

		rowAddX = x + 3;
		rowAddY = addY;
		rowAddW = width - 6;
	}

	private int rowAddX = 0;
	private int rowAddY = -1000;
	private int rowAddW = 0;

	// ------------------------------------------------------------------ 任务画布

	private void drawCanvas(int mx, int my)
	{
		// 画布本身透明，露出主题背景（和原版 GuiQuestTree 一致）
		drawDependencyLines();

		for (Quest quest : quests)
		{
			int[] r = questRect(quest);

			if (r[0] + r[2] < canvasX() - 64 || r[0] > canvasX() + canvasW() + 64 || r[1] + r[3] < canvasY() - 64 || r[1] > canvasY() + canvasH() + 64)
			{
				continue;
			}

			drawNode(quest, r, mx, my);
		}
	}

	private void drawNode(Quest quest, int[] r, int mx, int my)
	{
		Color4I outline = outlineColor(quest);
		QuestShape shape = null;

		if (!QuestShape.MAP.isEmpty())
		{
			shape = QuestShape.get(quest.getShape());
		}

		if (shape == null)
		{
			fill(r[0], r[1], r[2], r[3], DARK_GRAY);
			frame(r[0], r[1], r[2], r[3], outline);
		}
		else
		{
			icon(shape.shape.withColor(DARK_GRAY), r[0], r[1], r[2], r[3]);
			icon(shape.background.withColor(WHITE.withAlpha(140)), r[0], r[1], r[2], r[3]);
			icon(shape.outline.withColor(outline), r[0], r[1], r[2], r[3]);
		}

		QuestData data = data();

		if (data != null && !quest.canStartTasks(data))
		{
			fill(r[0], r[1], r[2], r[3], BLACK.withAlpha(90));
		}

		int iconSize = Math.max(4, r[2] * 2 / 3);
		icon(quest.getIcon(), r[0] + (r[2] - iconSize) / 2, r[1] + (r[3] - iconSize) / 2, iconSize, iconSize);

		Icon badge = questBadge(quest);

		if (badge != null && !badge.isEmpty())
		{
			int badgeSize = Math.max(5, r[2] / 8 * 3);
			icon(badge, r[0] + r[2] - badgeSize, r[1], badgeSize, badgeSize);
		}

		boolean hover = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];

		if (hover)
		{
			frame(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, WHITE.withAlpha(120));
		}
	}

	@Nullable
	private Icon questBadge(Quest quest)
	{
		QuestData data = data();
		UUID uuid = playerId();

		if (data != null && quest.isComplete(data))
		{
			if (uuid != null && quest.hasUnclaimedRewards(uuid, data, true))
			{
				return ThemeProperties.ALERT_ICON.get();
			}

			return ThemeProperties.CHECK_ICON.get();
		}

		if (ClientQuestFile.exists() && ClientQuestFile.INSTANCE.pinnedQuests.contains(quest.id))
		{
			return ThemeProperties.PIN_ICON_ON.get();
		}

		return null;
	}

	@Nullable
	private static UUID playerId()
	{
		Minecraft mc = Minecraft.getMinecraft();
		return mc.player == null ? null : mc.player.getUniqueID();
	}

	private Color4I outlineColor(Quest quest)
	{
		QuestData data = data();
		Chapter chapter = selectedChapter();
		Chapter theme = chapter == null ? quest.chapter : chapter;

		if (data == null)
		{
			return ThemeProperties.QUEST_NOT_STARTED_COLOR.get(theme);
		}

		if (!quest.canStartTasks(data))
		{
			return ThemeProperties.QUEST_LOCKED_COLOR.get(theme);
		}

		if (quest.isComplete(data))
		{
			return ThemeProperties.QUEST_COMPLETED_COLOR.get(theme);
		}

		TaskData taskData = firstTaskData(quest, data);
		return taskData == null || taskData.getRelativeProgress() <= 0 ? ThemeProperties.QUEST_NOT_STARTED_COLOR.get(theme) : ThemeProperties.QUEST_STARTED_COLOR.get(theme);
	}

	@Nullable
	private static TaskData firstTaskData(Quest quest, QuestData data)
	{
		if (quest.tasks.isEmpty())
		{
			return null;
		}

		return data.getTaskData(quest.tasks.get(0));
	}

	private void drawDependencyLines()
	{
		QuestData data = data();

		for (Quest quest : quests)
		{
			if (quest.dependencies == null)
			{
				continue;
			}

			int[] to = questRect(quest);

			for (QuestObject dependency : quest.dependencies)
			{
				if (!(dependency instanceof Quest) || !quests.contains(dependency))
				{
					continue;
				}

				int[] from = questRect((Quest) dependency);
				boolean complete = data != null && ((Quest) dependency).isComplete(data);
				Color4I color;

				if (data == null)
				{
					color = ThemeProperties.DEPENDENCY_LINE_UNCOMPLETED_COLOR.get(quest.chapter);
				}
				else if (complete)
				{
					color = ThemeProperties.DEPENDENCY_LINE_COMPLETED_COLOR.get(quest.chapter);
				}
				else if (quest.canStartTasks(data))
				{
					color = ThemeProperties.DEPENDENCY_LINE_UNCOMPLETED_COLOR.get(quest.chapter);
				}
				else
				{
					color = ThemeProperties.DEPENDENCY_LINE_UNAVAILABLE_COLOR.get(quest.chapter);
				}

				line(from[0] + from[2] / 2, from[1] + from[3] / 2, to[0] + to[2] / 2, to[1] + to[3] / 2, color.withAlpha(200));
			}
		}
	}

	// ------------------------------------------------------------------ 任务详情

	private static final int SLOT = 18;
	private static final int SLOT_GAP = 2;
	private static final int DETAIL_GRID_Y = 32;

	private int detailX = 0;
	private int detailY = 0;
	private int detailW = 0;
	private int detailH = 0;
	private int detailW2 = 0;
	private int detailCols = 1;
	private int detailGridH = 0;
	private int detailTextTop = 0;
	private int detailTaskSlots = 0;
	private int detailRewardSlots = 0;
	private boolean detailEditing = false;
	private final List<Reward> detailRewards = new ArrayList<>();
	private final List<String> detailLines = new ArrayList<>();

	/**
	 * 计算详情面板规格：16px 标题栏 + 任务/奖励双列网格 + 分隔线 + 描述区，
	 * 尺寸随标题宽度、任务/奖励数量和描述行数自适应，超出屏幕时截断。
	 */
	private boolean layoutDetail()
	{
		detailRewards.clear();
		detailLines.clear();

		Quest quest = viewedQuest;

		if (quest == null || quest.invalid)
		{
			viewedQuest = null;
			return false;
		}

		FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		QuestData data = data();
		boolean editing = canEdit();
		detailEditing = editing;

		for (Reward reward : quest.rewards)
		{
			if (editing || reward.getAutoClaimType() != RewardAutoClaim.INVISIBLE)
			{
				detailRewards.add(reward);
			}
		}

		int ww = SLOT;

		if (!editing && quest.tasks.isEmpty())
		{
			ww = Math.max(ww, font.getStringWidth(I18n.format("ftbquests.gui.no_tasks")) + 8);
		}

		if (!editing && detailRewards.isEmpty())
		{
			ww = Math.max(ww, font.getStringWidth(I18n.format("ftbquests.gui.no_rewards")) + 8);
		}

		ww = MathHelper.clamp(ww, 70, 140);

		int w = Math.max(200, font.getStringWidth(quest.getTitle()) + 50);
		w = Math.max(w, ww * 2 + 10);
		w = Math.max(w, quest.minWidth);

		if (ThemeProperties.FULL_SCREEN_QUEST.get(quest) == 1)
		{
			w = pw - 1;
		}

		if ((w & 1) == 0)
		{
			w++;
		}

		w = Math.min(w, pw - 4);

		int w2 = w / 2;
		int cols = Math.max(1, (w2 - 6) / (SLOT + SLOT_GAP));
		int taskSlots = quest.tasks.size() + (editing ? 1 : 0);
		int rewardSlots = detailRewards.size() + (editing ? 1 : 0);
		int taskRows = Math.max(1, (taskSlots + cols - 1) / cols);
		int rewardRows = Math.max(1, (rewardSlots + cols - 1) / cols);
		int gridH = Math.max(taskRows, rewardRows) * (SLOT + SLOT_GAP);

		String subtitle = quest.getSubtitle();

		if (subtitle != null && !subtitle.isEmpty())
		{
			detailLines.addAll(font.listFormattedStringToWidth(TextFormatting.ITALIC.toString() + TextFormatting.GRAY + subtitle, w - 14));
		}

		boolean showText = !quest.hideTextUntilComplete || (data != null && quest.isComplete(data));

		if (showText && !quest.description.isEmpty())
		{
			if (!detailLines.isEmpty())
			{
				detailLines.add("");
			}

			for (String line : quest.description)
			{
				List<String> wrapped = line == null || line.isEmpty() ? Collections.emptyList() : font.listFormattedStringToWidth(line, w - 14);

				if (wrapped.isEmpty())
				{
					detailLines.add("");
				}
				else
				{
					detailLines.addAll(wrapped);
				}
			}
		}

		int textTop = 44 + gridH;
		int h = Math.max(textTop, Math.min(textTop + detailLines.size() * 9 + 8, ph - 10));

		detailW = w;
		detailH = h;
		detailX = (pw - w) / 2;
		detailY = (ph - h) / 2;
		detailW2 = w2;
		detailCols = cols;
		detailGridH = gridH;
		detailTextTop = textTop;
		detailTaskSlots = taskSlots;
		detailRewardSlots = rewardSlots;
		return true;
	}

	/** 详情面板格子矩形。reward = false 是任务列，true 是奖励列；整列在各自半区内居中对齐。 */
	private int[] slotRect(boolean reward, int index, int total)
	{
		int cols = detailCols;
		int usedCols = Math.min(cols, Math.max(1, total));
		int gridW = usedCols * (SLOT + SLOT_GAP) - SLOT_GAP;
		int halfW = detailW2 - 3;
		int offX = Math.max(0, (halfW - gridW) / 2);
		int rows = Math.max(1, (total + cols - 1) / cols);
		int maxRows = Math.max(1, (Math.max(detailTaskSlots, detailRewardSlots) + cols - 1) / cols);
		int offY = Math.max(0, (maxRows - rows) * (SLOT + SLOT_GAP) / 2);
		int x = detailX + (reward ? detailW2 + 2 : 2) + offX + (index % cols) * (SLOT + SLOT_GAP);
		int y = detailY + DETAIL_GRID_Y + offY + (index / cols) * (SLOT + SLOT_GAP);
		return new int[] {x, y, SLOT, SLOT};
	}

	private void drawDetail(int mx, int my)
	{
		if (!layoutDetail())
		{
			return;
		}

		Quest quest = viewedQuest;
		int x = detailX;
		int y = detailY;
		int w = detailW;
		int h = detailH;
		Color4I border = ThemeProperties.QUEST_VIEW_BORDER.get(quest.chapter);
		QuestData data = data();
		ClientQuestData self = ClientQuestFile.exists() ? ClientQuestFile.INSTANCE.self : null;
		List<String> tooltip = new ArrayList<>();

		fill(0, 0, pw, ph, BLACK.withAlpha(140));
		icon(ThemeProperties.QUEST_VIEW_BACKGROUND.get(quest), x, y, w, h);

		Theme.DEFAULT.drawString(trim(quest.getTitle(), w - 44), x + w / 2, y + 4, ThemeProperties.QUEST_VIEW_TITLE.get(quest), Theme.CENTERED);
		icon(quest.getIcon(), x + 2, y + 2, 12, 12);
		border.draw(x + 1, y + 15, w - 2, 1);

		boolean pinned = ClientQuestFile.exists() && ClientQuestFile.INSTANCE.pinnedQuests.contains(quest.id);
		detailButton(x + w - 14, y + 2, 12, ThemeProperties.CLOSE_ICON.get(), mx, my);
		detailButton(x + w - 26, y + 2, 12, pinned ? ThemeProperties.PIN_ICON_ON.get() : ThemeProperties.PIN_ICON_OFF.get(), mx, my);
		detailButton(x + 1, y + 17, 13, ThemeProperties.LEFT_ARROW.get().withColor(border), mx, my);
		detailButton(x + w - 14, y + 17, 13, ThemeProperties.RIGHT_ARROW.get().withColor(border), mx, my);

		Theme.DEFAULT.drawString(I18n.format("ftbquests.tasks"), x + detailW2 / 2, y + 20, ThemeProperties.TASKS_TEXT_COLOR.get(quest), Theme.CENTERED);
		Theme.DEFAULT.drawString(I18n.format("ftbquests.rewards"), x + detailW2 + detailW2 / 2, y + 20, ThemeProperties.REWARDS_TEXT_COLOR.get(quest), Theme.CENTERED);

		fill(x + detailW2, y + 16, 1, 22 + detailGridH, border);
		fill(x + 1, y + 38 + detailGridH, w - 2, 1, border);

		if (quest.tasks.isEmpty() && !detailEditing)
		{
			Theme.DEFAULT.drawString(I18n.format("ftbquests.gui.no_tasks"), x + detailW2 / 2, y + DETAIL_GRID_Y + 5, ThemeProperties.DISABLED_TEXT_COLOR.get(quest), Theme.CENTERED);
		}

		for (int i = 0; i < detailTaskSlots; i++)
		{
			int[] r = slotRect(false, i, detailTaskSlots);
			boolean hover = inRect(mx, my, r[0], r[1], r[2], r[3]);
			Theme.DEFAULT.drawContainerSlot(r[0], r[1], SLOT, SLOT);

			if (i >= quest.tasks.size())
			{
				icon(ThemeProperties.ADD_ICON.get(), r[0] + 3, r[1] + 3, SLOT - 6, SLOT - 6);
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
				else if (taskData != null && taskData.getRelativeProgress() > 0)
				{
					int p = MathHelper.clamp(taskData.getRelativeProgress(), 0, 100);
					fill(r[0] + 1, r[1] + SLOT - 3, (SLOT - 2) * p / 100, 2, outlineColor(quest));
				}

				if (hover)
				{
					tooltip.add(task.getTitle());
					tooltip.add(taskData == null ? "0%" : MathHelper.clamp(taskData.getRelativeProgress(), 0, 100) + "%");
				}
			}

			if (hover)
			{
				frame(r[0], r[1], SLOT, SLOT, WHITE.withAlpha(140));
			}
		}

		if (detailRewards.isEmpty() && !detailEditing)
		{
			Theme.DEFAULT.drawString(I18n.format("ftbquests.gui.no_rewards"), x + detailW2 + detailW2 / 2, y + DETAIL_GRID_Y + 5, ThemeProperties.DISABLED_TEXT_COLOR.get(quest), Theme.CENTERED);
		}

		for (int i = 0; i < detailRewardSlots; i++)
		{
			int[] r = slotRect(true, i, detailRewardSlots);
			boolean hover = inRect(mx, my, r[0], r[1], r[2], r[3]);
			Theme.DEFAULT.drawContainerSlot(r[0], r[1], SLOT, SLOT);

			if (i >= detailRewards.size())
			{
				icon(ThemeProperties.ADD_ICON.get(), r[0] + 3, r[1] + 3, SLOT - 6, SLOT - 6);
			}
			else
			{
				Reward reward = detailRewards.get(i);
				icon(reward.getIcon(), r[0] + 1, r[1] + 1, SLOT - 2, SLOT - 2);

				if (self != null)
				{
					if (self.isRewardClaimedSelf(reward))
					{
						icon(ThemeProperties.CHECK_ICON.get(), r[0] + SLOT - 9, r[1] + 1, 8, 8);
					}
					else if (data != null && quest.isComplete(data))
					{
						icon(ThemeProperties.ALERT_ICON.get(), r[0] + SLOT - 9, r[1] + 1, 8, 8);
					}
				}

				if (hover)
				{
					tooltip.add(reward.getTitle());
				}
			}

			if (hover)
			{
				frame(r[0], r[1], SLOT, SLOT, WHITE.withAlpha(140));
			}
		}

		for (int i = 0; i < detailLines.size(); i++)
		{
			int ly = y + detailTextTop + i * 9;

			if (ly + 9 > y + h - 2)
			{
				break;
			}

			text(detailLines.get(i), x + 4, ly, C_PANEL_TEXT);
		}

		if (!tooltip.isEmpty())
		{
			drawTooltip(tooltip, mx, my);
		}
	}

	private void detailButton(int x, int y, int size, Icon icon, int mx, int my)
	{
		if (inRect(mx, my, x, y, size, size))
		{
			fill(x, y, size, size, WHITE.withAlpha(60));
		}

		icon(icon, x + 1, y + 1, size - 2, size - 2);
	}

	// ------------------------------------------------------------------ 右上角按钮

	private final List<ScreenButton> buttons = new ArrayList<>();

	/** 右上竖排：领取奖励 / 紧急物品 / 奖励表 / 设置，右下：关闭。 */
	private void buildButtons()
	{
		buttons.clear();

		int x = pw - BTN - 1;

		if (!ClientQuestFile.exists())
		{
			buttons.add(new ScreenButton(x, ph - BTN - 1, ThemeProperties.CLOSE_ICON.get(), MCHelper::closeScreen));
			return;
		}

		ClientQuestData self = ClientQuestFile.INSTANCE.self;
		UUID uuid = playerId();
		int y = 1;

		if (self != null && uuid != null && ClientQuestFile.INSTANCE.getUnclaimedRewards(uuid, self, false) > 0)
		{
			buttons.add(new ScreenButton(x, y, ThemeProperties.COLLECT_REWARDS_ICON.get(), () ->
			{
				new GuiRewardNotifications().openGui();
				new MessageClaimAllRewards().sendToServer();
			}));
			y += BTN;
		}

		if (!ClientQuestFile.INSTANCE.emergencyItems.isEmpty() && (self != null || canEdit()))
		{
			buttons.add(new ScreenButton(x, y, ThemeProperties.EMERGENCY_ITEMS_ICON.get(), () -> new GuiEmergencyItems().openGui()));
			y += BTN;
		}

		buttons.add(new ScreenButton(x, y, ThemeProperties.REWARD_TABLE_ICON.get(), () -> new GuiRewardTables().openGui()));
		y += BTN;

		if (canEdit())
		{
			buttons.add(new ScreenButton(x, y, ThemeProperties.SETTINGS_ICON.get(), () -> ClientQuestFile.INSTANCE.onEditButtonClicked()));
		}

		buttons.add(new ScreenButton(x, ph - BTN - 1, ThemeProperties.CLOSE_ICON.get(), MCHelper::closeScreen));
	}

	private void drawOtherButtons(int mx, int my)
	{
		buildButtons();

		for (ScreenButton button : buttons)
		{
			boolean hover = inRect(mx, my, button.x, button.y, BTN, BTN);
			// 用 ftblib 主题的按钮贴图（9-patch），和原版按钮完全一致
			Theme.DEFAULT.drawButton(button.x, button.y, BTN, BTN, hover ? WidgetType.MOUSE_OVER : WidgetType.NORMAL);
			icon(button.icon, button.x + 2, button.y + 2, BTN - 4, BTN - 4);
		}
	}

	private boolean clickOtherButton(int button, int mx, int my)
	{
		buildButtons();

		for (ScreenButton b : buttons)
		{
			if (inRect(mx, my, b.x, b.y, BTN, BTN))
			{
				Interactable.playButtonClickSound();
				b.action.run();
				return true;
			}
		}

		return false;
	}

	// ------------------------------------------------------------------ 右键菜单

	private void drawMenu(int mx, int my)
	{
		if (menu == null)
		{
			return;
		}

		if (menu.items.isEmpty())
		{
			menu = null;
			return;
		}

		FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		int w = menu.width(font);
		int h = menu.height();
		int x = MathHelper.clamp(menu.x, 2, Math.max(2, pw - w - 2));
		int y = MathHelper.clamp(menu.y, 2, Math.max(2, ph - h - 2));

		Theme.DEFAULT.drawContextMenuBackground(x, y, w, h);

		int ry = y + 1;

		for (MenuItem item : menu.items)
		{
			if (item.separator)
			{
				fill(x + 2, ry + 2, w - 4, 1, ThemeProperties.WIDGET_BORDER.get());
				ry += 5;
				item.x = x;
				item.y = ry;
				item.w = w;
				item.h = 0;
				continue;
			}

			boolean hover = mx >= x + 1 && mx < x + w - 1 && my >= ry && my < ry + 12;
			item.x = x + 1;
			item.y = ry;
			item.w = w - 2;
			item.h = 12;

			if (hover)
			{
				fill(x + 1, ry, w - 2, 12, WHITE.withAlpha(40));
			}

			icon(item.icon, x + 3, ry + 2, 8, 8);
			text(item.label, x + 14, ry + 2, hover && item.enabled ? 0xFFFFFFA0 : item.enabled ? C_PANEL_TEXT : C_DISABLED_TEXT);
			ry += 12;
		}
	}

	private void drawPicker(int mx, int my)
	{
		if (picker == null)
		{
			return;
		}

		List<?> types = pickerEntries(picker.reward);
		int rowsVisible = 10;
		int w = 220;
		int listH = rowsVisible * 12;
		int h = 16 + listH + 6 + 16 + 6;
		int x = (pw - w) / 2;
		int y = (ph - h) / 2;

		picker.x = x;
		picker.y = y;
		picker.w = w;
		picker.h = h;
		picker.listTop = y + 16;
		picker.listH = listH;

		Theme.DEFAULT.drawGui(x, y, w, h, WidgetType.NORMAL);
		text(picker.reward ? I18n.format("ftbquests.reward") : I18n.format("ftbquests.task"), x + 6, y + 4, C_PANEL_TEXT);
		icon(ThemeProperties.CLOSE_ICON.get(), x + w - 14, y + 4, 10, 10);

		picker.scroll = MathHelper.clamp(picker.scroll, 0D, Math.max(0D, types.size() * 12D - listH));
		int offset = (int) Math.round(picker.scroll);

		for (int i = 0; i < types.size(); i++)
		{
			int ry = picker.listTop + i * 12 - offset;

			if (ry < picker.listTop || ry + 12 > picker.listTop + listH)
			{
				continue;
			}

			Object type = types.get(i);
			boolean hover = mx >= x + 1 && mx < x + w - 1 && my >= ry && my < ry + 12;

			if (hover)
			{
				fill(x + 1, ry, w - 2, 12, WHITE.withAlpha(40));
			}

			icon(entryIcon(type), x + 3, ry + 2, 8, 8);
			text(entryName(type), x + 14, ry + 2, C_PANEL_TEXT);
		}

		text(I18n.format("gui.cancel"), x + w - 54, y + h - 14, C_DIM_TEXT);
		Theme.DEFAULT.drawButton(x + w - 58, y + h - 16, 54, 13, WidgetType.NORMAL);
	}

	private static List<?> pickerEntries(boolean reward)
	{
		if (reward)
		{
			return RewardType.getRegistry() == null ? Collections.emptyList() : new ArrayList<>(RewardType.getRegistry().getValuesCollection());
		}

		return TaskType.getRegistry() == null ? Collections.emptyList() : new ArrayList<>(TaskType.getRegistry().getValuesCollection());
	}

	private static Icon entryIcon(Object entry)
	{
		return entry instanceof TaskType ? ((TaskType) entry).getIcon() : ((RewardType) entry).getIcon();
	}

	private static String entryName(Object entry)
	{
		String name = entry instanceof TaskType ? ((TaskType) entry).getDisplayName() : ((RewardType) entry).getDisplayName();
		return name == null || name.isEmpty() ? String.valueOf(entry) : name;
	}

	// ------------------------------------------------------------------ 提示

	private void drawHoverTooltip(int mx, int my)
	{
		if (menu != null || picker != null || viewedQuest != null)
		{
			return;
		}

		List<String> lines = new ArrayList<>();

		for (Quest quest : quests)
		{
			int[] r = questRect(quest);

			if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3])
			{
				continue;
			}

			lines.add(quest.getTitle());
			String subtitle = quest.getSubtitle();

			if (subtitle != null && !subtitle.isEmpty())
			{
				lines.add(subtitle.replace('\n', ' '));
			}

			QuestData data = data();

			if (data != null)
			{
				lines.add(quest.isComplete(data) ? I18n.format("ftbquests.completed") : quest.getRelativeProgress(data) + "%");
			}

			break;
		}

		if (lines.isEmpty())
		{
			return;
		}

		drawTooltip(lines, mx, my);
	}

	private void drawTooltip(List<String> lines, int mx, int my)
	{
		FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		int w = 0;

		for (String line : lines)
		{
			w = Math.max(w, font.getStringWidth(line));
		}

		int x = mx + 8;
		int y = my + 8;
		w += 6;
		int h = lines.size() * 10 + 4;
		x = Math.min(x, pw - w - 2);
		y = Math.min(y, ph - h - 2);

		Theme.DEFAULT.drawContextMenuBackground(x, y, w, h);

		for (int i = 0; i < lines.size(); i++)
		{
			text(lines.get(i), x + 3, y + 2 + i * 10, i == 0 ? C_PANEL_TEXT : C_DIM_TEXT);
		}
	}

	// ------------------------------------------------------------------ 输入

	private void click(int button, int mx, int my)
	{
		refreshFrame();

		if (picker != null)
		{
			clickPicker(button, mx, my);
			return;
		}

		if (menu != null)
		{
			clickMenu(button, mx, my);
			return;
		}

		if (viewedQuest != null)
		{
			clickDetail(button, mx, my);
			return;
		}

		if (movingQuest != null)
		{
			if (button == 0 && selectedChapter() != null)
			{
				double[] pos = canvasToQuest(mx, my);
				movingQuest.move(selectedChapter(), pos[0], pos[1]);
				centerOn(movingQuest);
			}

			movingQuest = null;
			return;
		}

		// 右上角/右下角按钮
		if (button == 0 && clickOtherButton(button, mx, my))
		{
			return;
		}

		// 左侧章节标签
		for (ChapterTab tab : chapterTabs)
		{
			if (!inRect(mx, my, tab.x, tab.y, tab.w, tab.h))
			{
				continue;
			}

			if (button == 0)
			{
				selectChapter(tab.chapter);
			}
			else if (button == 1 && canEdit())
			{
				openChapterMenu(tab.chapter, mx, my);
			}

			return;
		}

		// 章节面板
		if (chapterSlide > 0)
		{
			int width = chapterPanelWidth();
			int panelX = chapterSlide - width;

			if (mx >= panelX && mx < panelX + width)
			{
				if (button == 0 && inRect(mx, my, rightOf(panelX, width) - 12, 3, 10, 10))
				{
					chapterPinned = !chapterPinned;
					return;
				}

				for (Row row : rows)
				{
					if (row.h > 0 && inRect(mx, my, row.x, row.y, row.w, row.h))
					{
						if (button == 0)
						{
							selectChapter(row.chapter);
						}
						else if (button == 1 && canEdit())
						{
							openChapterMenu(row.chapter, mx, my);
						}

						return;
					}
				}

				if (button == 0 && inRect(mx, my, rowAddX, rowAddY, rowAddW, ROW_H))
				{
					addChapter();
					return;
				}

				return;
			}
		}

		// 画布
		Quest clicked = questAt(mx, my);

		if (clicked != null)
		{
			if (button == 0)
			{
				viewedQuest = clicked;
				return;
			}

			if (button == 1 && canEdit())
			{
				openQuestMenu(clicked, mx, my);
				return;
			}
		}

		if (button == 0)
		{
			panning = true;
			lastPanX = mx;
			lastPanY = my;
		}
		else if (button == 1 && canEdit() && inCanvas(mx, my))
		{
			openCanvasMenu(mx, my);
		}
	}

	private static int rightOf(int x, int width)
	{
		return x + width - 2;
	}

	private void scroll(UpOrDown direction, int mx, int my)
	{
		refreshFrame();
		int amount = direction.isUp() ? 1 : -1;

		if (picker != null)
		{
			picker.scroll -= amount * 24D;
			return;
		}

		if (menu != null || viewedQuest != null)
		{
			return;
		}

		if (chapterSlide > 0 && mx < chapterSlide && my >= 1 && my < ph - 1)
		{
			chapterScroll -= amount * 15D;
			return;
		}

		zoom = (int) MathHelper.clamp(zoom + amount * ZOOM_STEP, ZOOM_MIN, ZOOM_MAX);
		clampScroll();
	}

	private void update()
	{
		if (panning)
		{
			int mx = root == null ? 0 : root.mouseX();
			int my = root == null ? 0 : root.mouseY();

			if (!org.lwjgl.input.Mouse.isButtonDown(0))
			{
				panning = false;
			}
			else
			{
				scrollX -= mx - lastPanX;
				scrollY -= my - lastPanY;
				lastPanX = mx;
				lastPanY = my;
				clampScroll();
			}
		}
	}

	// ------------------------------------------------------------------ 菜单/对话框输入

	@Nullable
	private Quest questAt(int mx, int my)
	{
		for (int i = quests.size() - 1; i >= 0; i--)
		{
			Quest quest = quests.get(i);
			int[] r = questRect(quest);

			if (inRect(mx, my, r[0], r[1], r[2], r[3]))
			{
				return quest;
			}
		}

		return null;
	}

	private boolean inCanvas(int mx, int my)
	{
		return mx >= canvasX() && mx < canvasX() + canvasW() && my >= canvasY() && my < canvasY() + canvasH();
	}

	private static boolean inRect(int mx, int my, int x, int y, int w, int h)
	{
		return w > 0 && h > 0 && mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void clickMenu(int button, int mx, int my)
	{
		Menu currentMenu = menu;

		if (currentMenu == null)
		{
			return;
		}

		for (MenuItem item : currentMenu.items)
		{
			if (!item.separator && inRect(mx, my, item.x, item.y, item.w, item.h))
			{
				menu = null;

				if (item.enabled && item.action != null)
				{
					Interactable.playButtonClickSound();
					item.action.run();
				}

				return;
			}
		}

		menu = null;
	}

	private void clickPicker(int button, int mx, int my)
	{
		TypePicker p = picker;

		if (p == null)
		{
			return;
		}

		if (!inRect(mx, my, p.x, p.y, p.w, p.h))
		{
			picker = null;
			return;
		}

		if (inRect(mx, my, p.x + p.w - 14, p.y + 4, 10, 10) || inRect(mx, my, p.x + p.w - 58, p.y + p.h - 16, 54, 13))
		{
			picker = null;
			return;
		}

		List<?> types = pickerEntries(p.reward);
		int offset = (int) Math.round(p.scroll);

		for (int i = 0; i < types.size(); i++)
		{
			int ry = p.listTop + i * 12 - offset;

			if (inRect(mx, my, p.x + 1, ry, p.w - 2, 12))
			{
				Object entry = types.get(i);
				picker = null;

				if (entry instanceof TaskType)
				{
					createTask((TaskType) entry, p.targetQuest, p.pos);
				}
				else
				{
					createReward((RewardType) entry, p.targetQuest);
				}

				return;
			}
		}
	}

	private void clickDetail(int button, int mx, int my)
	{
		if (!layoutDetail())
		{
			return;
		}

		Quest quest = viewedQuest;
		int x = detailX;
		int y = detailY;

		if (!inRect(mx, my, x, y, detailW, detailH))
		{
			viewedQuest = null;
			return;
		}

		if (inRect(mx, my, x + detailW - 14, y + 2, 12, 12))
		{
			Interactable.playButtonClickSound();
			viewedQuest = null;
			return;
		}

		if (inRect(mx, my, x + detailW - 26, y + 2, 12, 12))
		{
			Interactable.playButtonClickSound();
			new MessageTogglePinned(quest.id).sendToServer();
			return;
		}

		if (inRect(mx, my, x + 1, y + 17, 13, 13))
		{
			Interactable.playButtonClickSound();
			openDependencyList(quest, true);
			return;
		}

		if (inRect(mx, my, x + detailW - 14, y + 17, 13, 13))
		{
			Interactable.playButtonClickSound();
			openDependencyList(quest, false);
			return;
		}

		QuestData data = data();

		for (int i = 0; i < detailTaskSlots; i++)
		{
			int[] r = slotRect(false, i, detailTaskSlots);

			if (!inRect(mx, my, r[0], r[1], r[2], r[3]))
			{
				continue;
			}

			if (i >= quest.tasks.size())
			{
				openTypePicker(quest, null, false);
				return;
			}

			Task task = quest.tasks.get(i);

			if (button == 0)
			{
				Interactable.playButtonClickSound();
				task.onButtonClicked(data != null && !task.invalid && task.quest.canStartTasks(data) && !task.isComplete(data));
			}
			else if (button == 1 && canEdit())
			{
				openTaskMenu(task, mx, my);
			}

			return;
		}

		ClientQuestData self = ClientQuestFile.exists() ? ClientQuestFile.INSTANCE.self : null;

		for (int i = 0; i < detailRewardSlots; i++)
		{
			int[] r = slotRect(true, i, detailRewardSlots);

			if (!inRect(mx, my, r[0], r[1], r[2], r[3]))
			{
				continue;
			}

			if (i >= detailRewards.size())
			{
				openTypePicker(quest, null, true);
				return;
			}

			Reward reward = detailRewards.get(i);

			if (button == 0)
			{
				Interactable.playButtonClickSound();
				reward.onButtonClicked(self != null && data != null && quest.isComplete(data) && !self.isRewardClaimedSelf(reward));
			}
			else if (button == 1 && canEdit())
			{
				openRewardMenu(reward, mx, my);
			}

			return;
		}
	}

	/** 依赖/被依赖列表，点条目直接跳到对应任务。 */
	private void openDependencyList(Quest quest, boolean dependencies)
	{
		List<MenuItem> items = new ArrayList<>();

		if (dependencies)
		{
			if (quest.dependencies.isEmpty())
			{
				items.add(MenuItem.label(I18n.format("ftbquests.gui.no_dependencies")));
			}

			for (QuestObject object : quest.dependencies)
			{
				addQuestLink(items, object);
			}
		}
		else
		{
			List<QuestObject> dependants = quest.getDependants();

			if (dependants.isEmpty())
			{
				items.add(MenuItem.label(I18n.format("ftbquests.gui.no_dependants")));
			}

			for (QuestObject object : dependants)
			{
				addQuestLink(items, object);
			}
		}

		if (items.isEmpty())
		{
			items.add(MenuItem.label(I18n.format("ftbquests.gui.no_dependencies")));
		}

		openMenu(detailX + detailW / 2, detailY + 50, items);
	}

	private void addQuestLink(List<MenuItem> items, QuestObject object)
	{
		if (!(object instanceof Quest) || object.invalid)
		{
			return;
		}

		Quest target = (Quest) object;
		items.add(new MenuItem(target.getIcon(), target.getTitle(), () ->
		{
			if (target.chapter != null)
			{
				lastChapterId = target.chapter.id;
			}

			viewedQuest = target;
			centerOn(target);
		}));
	}

	// ------------------------------------------------------------------ 编辑操作

	private void openCanvasMenu(int x, int y)
	{
		double[] pos = canvasToQuest(x, y);
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.task"), () -> openTypePicker(null, pos, false)));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.chapter"), this::addChapter));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.SETTINGS_ICON.get(), I18n.format("ftbquests.gui.edit_file"), () -> ClientQuestFile.INSTANCE.onEditButtonClicked()));
		openMenu(x, y, items);
	}

	private void openQuestMenu(Quest quest, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.SETTINGS_ICON.get(), I18n.format("gui.edit"), quest::onEditButtonClicked));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.task"), () -> openTypePicker(quest, null, false)));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.reward"), () -> openTypePicker(quest, null, true)));
		items.add(new MenuItem(ThemeProperties.WIDGET_BORDER.get().isEmpty() ? null : ThemeProperties.LEFT_ARROW.get(), I18n.format("ftbquests.gui.move"), () -> movingQuest = quest));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.CHECK_ICON.get(), I18n.format("ftbquests.gui.reset_progress"), () -> sendChangeProgress(quest, ChangeProgress.RESET)));
		items.add(new MenuItem(ThemeProperties.CHECK_ICON.get(), I18n.format("ftbquests.gui.complete"), () -> sendChangeProgress(quest, ChangeProgress.COMPLETE)));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> openDeleteMenu(quest, x, y)));
		openMenu(x, y, items);
	}

	private void openChapterMenu(Chapter chapter, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.SETTINGS_ICON.get(), I18n.format("gui.edit"), chapter::onEditButtonClicked));
		items.add(new MenuItem(ThemeProperties.LEFT_ARROW.get(), I18n.format("ftbquests.gui.move_left"), () -> new MessageMoveChapter(chapter.id, true).sendToServer()));
		items.add(new MenuItem(ThemeProperties.RIGHT_ARROW.get(), I18n.format("ftbquests.gui.move_right"), () -> new MessageMoveChapter(chapter.id, false).sendToServer()));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.chapter"), this::addChapter));
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> openDeleteMenu(chapter, x, y)));
		openMenu(x, y, items);
	}

	private void openTaskMenu(Task task, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.SETTINGS_ICON.get(), I18n.format("gui.edit"), task::onEditButtonClicked));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.reward"), () -> openTypePicker(task.quest, null, true)));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> openDeleteMenu(task, x, y)));
		openMenu(x, y, items);
	}

	private void openRewardMenu(Reward reward, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.SETTINGS_ICON.get(), I18n.format("gui.edit"), reward::onEditButtonClicked));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.reward"), () -> openTypePicker(reward.quest, null, true)));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> openDeleteMenu(reward, x, y)));
		openMenu(x, y, items);
	}

	private void openDeleteMenu(QuestObjectBase object, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(MenuItem.label(I18n.format("delete_item", object.getUnformattedTitle())));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> ClientQuestFile.INSTANCE.deleteObject(object.id)));
		items.add(new MenuItem(ThemeProperties.CLOSE_ICON.get(), I18n.format("gui.cancel"), null));
		openMenu(x, y, items);
	}

	private void openMenu(int x, int y, List<MenuItem> items)
	{
		Menu newMenu = new Menu();
		newMenu.x = x;
		newMenu.y = y;
		newMenu.items.addAll(items);
		menu = newMenu;
	}

	private void openTypePicker(@Nullable Quest target, @Nullable double[] pos, boolean reward)
	{
		TypePicker p = new TypePicker();
		p.targetQuest = target;
		p.pos = pos;
		p.reward = reward;
		p.scroll = 0D;
		picker = p;
	}

	private void addChapter()
	{
		Chapter chapter = new Chapter(ClientQuestFile.INSTANCE);
		chapter.title = I18n.format("ftbquests.chapter");
		new MessageCreateObject(chapter, null).sendToServer();
		notifyPlayer(I18n.format("ftbquests.gui.create_sent"));
	}

	/** 创建任务/奖励时必须先打开类型自带的创建界面（选物品、填数值等），否则会创建出空对象。 */
	private static final IOpenableGui TREE_GUI = new IOpenableGui()
	{
		@Override
		public void openGui()
		{
			open();
		}
	};

	private void createTask(TaskType type, @Nullable Quest target, @Nullable double[] pos)
	{
		if (!ClientQuestFile.exists())
		{
			return;
		}

		Chapter chapter = selectedChapter();

		if (chapter == null)
		{
			addChapter();
			return;
		}

		Quest quest = target == null ? new Quest(chapter) : target;
		final double qx = pos == null ? 0D : pos[0];
		final double qy = pos == null ? 0D : pos[1];

		type.getGuiProvider().openCreationGui(TREE_GUI, quest, task ->
		{
			if (target == null)
			{
				new MessageCreateTaskAt(chapter, qx, qy, task).sendToServer();
			}
			else
			{
				NBTTagCompound extra = new NBTTagCompound();
				extra.setString("type", type.getTypeForNBT());
				new MessageCreateObject(task, extra).sendToServer();
			}

			notifyPlayer(I18n.format("ftbquests.gui.create_sent"));
		});
	}

	private void createReward(RewardType type, @Nullable Quest target)
	{
		if (target == null || !ClientQuestFile.exists())
		{
			return;
		}

		type.getGuiProvider().openCreationGui(TREE_GUI, target, reward ->
		{
			NBTTagCompound extra = new NBTTagCompound();
			extra.setString("type", type.getTypeForNBT());
			new MessageCreateObject(reward, extra).sendToServer();
			notifyPlayer(I18n.format("ftbquests.gui.create_sent"));
		});
	}

	private static void sendChangeProgress(QuestObjectBase object, ChangeProgress type)	{
		if (ClientQuestFile.exists() && ClientQuestFile.INSTANCE.self != null)
		{
			new MessageChangeProgress(ClientQuestFile.INSTANCE.self.getTeamUID(), object.id, type).sendToServer();
		}
	}

	private static void notifyPlayer(String message)
	{
		Minecraft mc = Minecraft.getMinecraft();

		if (mc.player != null)
		{
			mc.player.sendMessage(new TextComponentString("[FTB Quests] " + message));
		}
	}

	// ------------------------------------------------------------------ 绘制工具

	private static void fill(int x, int y, int w, int h, Color4I color)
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

	private static void frame(int x, int y, int w, int h, Color4I color)
	{
		fill(x, y, w, 1, color);
		fill(x, y + h - 1, w, 1, color);
		fill(x, y, 1, h, color);
		fill(x + w - 1, y, 1, h, color);
	}

	private static void line(int x1, int y1, int x2, int y2, Color4I color)
	{
		int dx = x2 - x1;
		int dy = y2 - y1;
		int steps = Math.max(Math.abs(dx), Math.abs(dy)) / 3;

		if (steps <= 0)
		{
			fill(x1, y1, 2, 2, color);
			return;
		}

		for (int i = 0; i <= steps; i++)
		{
			fill(x1 + dx * i / steps, y1 + dy * i / steps, 2, 2, color);
		}
	}

	private static void icon(@Nullable Icon icon, int x, int y, int w, int h)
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

	private static void text(String value, int x, int y, int color)
	{
		if (value == null || value.isEmpty())
		{
			return;
		}

		GuiHelper.setupDrawing();
		Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(value, x, y, color);
	}

	private static String trim(String value, int width)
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

	// ------------------------------------------------------------------ 内部结构

	/** 章节行 */
	private static final class Row
	{
		private final Chapter chapter;
		private final String title;
		private final int depth;
		private int x = 0;
		private int y = 0;
		private int w = 0;
		private int h = 0;

		private Row(Chapter chapter)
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

	/** 右键菜单 */
	private static final class Menu
	{
		private final List<MenuItem> items = new ArrayList<>();
		private int x = 0;
		private int y = 0;

		private int width(FontRenderer font)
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

		private int height()
		{
			int h = 2;

			for (MenuItem item : items)
			{
				h += item.separator ? 5 : 12;
			}

			return h;
		}
	}

	/** 菜单条目 */
	private static final class MenuItem
	{
		@Nullable
		private final Icon icon;
		private final String label;
		@Nullable
		private final Runnable action;
		private final boolean enabled;
		private final boolean separator;
		private int x = 0;
		private int y = 0;
		private int w = 0;
		private int h = 0;

		private MenuItem(@Nullable Icon icon, String label, @Nullable Runnable action)
		{
			this(icon, label, action, true);
		}

		private MenuItem(@Nullable Icon icon, String label, @Nullable Runnable action, boolean enabled)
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

		private static MenuItem separator()
		{
			return new MenuItem();
		}

		private static MenuItem label(String label)
		{
			return new MenuItem(null, label, null, false);
		}
	}

	/** 任务类型选择器 */
	private static final class TypePicker
	{
		@Nullable
		private Quest targetQuest = null;
		@Nullable
		private double[] pos = null;
		private boolean reward = false;
		private double scroll = 0D;
		private int x = 0;
		private int y = 0;
		private int w = 0;
		private int h = 0;
		private int listTop = 0;
		private int listH = 0;
	}

	/** 左侧章节标签 */
	private static final class ChapterTab
	{
		private final Chapter chapter;
		private final int x;
		private final int y;
		private final int w;
		private final int h;

		private ChapterTab(Chapter chapter, int x, int y, int w, int h)
		{
			this.chapter = chapter;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}
	}

	/** 右侧竖排按钮 */
	private static final class ScreenButton
	{
		private final int x;
		private final int y;
		private final Icon icon;
		private final Runnable action;

		private ScreenButton(int x, int y, Icon icon, Runnable action)
		{
			this.x = x;
			this.y = y;
			this.icon = icon;
			this.action = action;
		}
	}

	/** 全屏控件：绘制 + 输入 */
	private static final class Root extends Widget<Root> implements Interactable
	{
		private final QuestTreeScreen screen;

		private Root(QuestTreeScreen screen)
		{
			this.screen = screen;
			disableThemeBackground(true);
			disableHoverBackground();
		}

		private int mouseX()
		{
			return getContext().getAbsMouseX() - getArea().x();
		}

		private int mouseY()
		{
			return getContext().getAbsMouseY() - getArea().y();
		}

		@Override
		public void onUpdate()
		{
			screen.update();
		}

		@Override
		public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme)
		{
			screen.drawScreen(context);
		}

		@Override
		public boolean canHoverThrough()
		{
			return true;
		}

		@Override
		public Interactable.Result onMousePressed(int button)
		{
			if (button != 0 && button != 1)
			{
				return Interactable.Result.IGNORE;
			}

			screen.click(button, mouseX(), mouseY());
			return Interactable.Result.ACCEPT;
		}

		@Override
		public boolean onMouseScroll(UpOrDown direction, int amount)
		{
			screen.scroll(direction, mouseX(), mouseY());
			return true;
		}
	}
}
