package com.feed_the_beast.ftbquests.client.mui;

import com.cleanroommc.modularui.api.MCHelper;
import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.GuiScreenWrapper;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.screen.viewport.GuiContext;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetTheme;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ItemDisplayWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.QuestFile;
import com.feed_the_beast.ftbquests.quest.QuestObject;
import com.feed_the_beast.ftbquests.quest.QuestShape;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 仿高版本排版的只读任务界面（原创实现，纯几何自绘，不含任何高版本 FTB Quests / FTB Library 的代码或素材）。
 * <p>
 * 排版：整屏三块 —— 左侧章节竖栏、中间任务网格（按 quest.x / quest.y 定位并用细线画依赖关系）、
 * 右侧任务详情。任务格子是纯色矩形，标题用 Minecraft 默认字体以 0.5 缩放绘制在格子下方。
 * <p>
 * 与旧 GUI 的关系：只读地读取同一份数据（{@link ClientQuestFile}），不修改、不发送网络包；
 * 旧 {@code GuiQuestTree} 一行未改，两个界面并存，F9 打开本界面。
 * <p>
 * 已核验的数据 API（modules/ftbquests 现有 1.12 模型）：
 * <ul>
 *     <li>{@code client/ClientQuestFile.java:32,39-42,45} — INSTANCE / exists() / existsWithTeam() / self</li>
 *     <li>{@code quest/QuestFile.java:63} — {@code public final List<Chapter> chapters}</li>
 *     <li>{@code quest/Chapter.java:36-41,393-434} — quests / group / hasChildren() / getChildren()</li>
 *     <li>{@code quest/Quest.java:50-59} — subtitle / description / tasks / rewards / dependencies</li>
 *     <li>{@code quest/Quest.java:726-753} — getX() / getY() / getWidth() / getHeight()（单位是格子，size 默认 1.0）</li>
 *     <li>{@code quest/QuestObjectBase.java:399-402} — getUnformattedTitle()</li>
 *     <li>{@code quest/task/TaskData.java:156} — getProgressString()</li>
 * </ul>
 * 已核验的 ModularUI API（以 modularui-uf jar 字节码为准）：
 * <ul>
 *     <li>{@code ModularScreen(String, Function)} / {@code GuiScreenWrapper(ModularScreen)} / {@code MCHelper.displayScreen} / {@code MCHelper.closeScreen}</li>
 *     <li>{@code ModularGuiContext#setSettings(UISettings)}、{@code UISettings()} 无参构造</li>
 *     <li>{@code ModularPanel.defaultPanel(String,int,int)}、{@code doSafeBool(BooleanSupplier)}</li>
 *     <li>{@code Widget#draw(ModularGuiContext, WidgetThemeEntry)}、{@code Widget#onUpdate()}、{@code Area#w()/h()}</li>
 *     <li>{@code ParentWidget#removeAll()}、{@code ParentWidget#addChild(IWidget,int)}（经 {@code child(...)}）</li>
 *     <li>{@code GuiDraw.drawRect(float,float,float,float,int)}、{@code GuiDraw.drawText(String,float,float,float,int,boolean)}</li>
 * </ul>
 */
@SideOnly(Side.CLIENT)
public final class QuestTreeScreen
{
	private static final String OWNER = "ftbquests";
	private static final String PANEL_NAME = "ftbq_quest_tree_mui";

	/** 左侧章节栏宽度 */
	private static final int RAIL_W = 118;
	/** 右侧详情栏宽度 */
	private static final int DETAIL_W = 152;
	/** 顶部标题栏高度 */
	private static final int TOP_H = 22;
	/** 章节栏可见行数 */
	private static final int ROWS = 8;
	private static final int ROW_H = 15;
	/** 任务格子间距（1 个 quest.x 单位对应的像素） */
	private static final int CELL = 38;
	/** 任务格子基准边长 */
	private static final int TILE = 26;

	private static final int COL_BG = 0xFF121212;
	private static final int COL_CANVAS = 0xFF0B0B0B;
	private static final int COL_LINK = 0xFF4A5A6A;
	private static final int COL_RAIL = 0xFF1B1B1B;
	private static final int COL_ROW = 0xFF242424;
	private static final int COL_ROW_HOVER = 0xFF33475A;
	private static final int COL_TILE = 0xFF2E4A63;
	private static final int COL_HOVER_OVERLAY = 0x33FFC94A;
	private static final int COL_TEXT = 0xFFDCDCDC;
	private static final int COL_MUTED = 0xFF8C8C8C;
	private static final int COL_ACCENT = 0xFFFFC94A;
	private static final int COL_HEAD = 0xFF7FB4E6;

	private final int pw;
	private final int ph;

	private final List<Chapter> chapters = new ArrayList<>();
	private final List<Quest> quests = new ArrayList<>();
	private final Map<Quest, int[]> tileRects = new LinkedHashMap<>();

	private ModularPanel panel;
	private ParentWidget<?> questLayer;
	private QuestCanvas canvas;

	private int chapterPage = 0;
	private Chapter selectedChapter = null;
	private Quest selectedQuest = null;
	private boolean rebuildPending = false;

	private QuestTreeScreen(int pw, int ph)
	{
		this.pw = pw;
		this.ph = ph;
	}

	/**
	 * 打开仿高版本排版的只读任务界面。必须在客户端主线程调用。
	 */
	public static void open()
	{
		ScaledResolution res = new ScaledResolution(Minecraft.getMinecraft());
		QuestTreeScreen tree = new QuestTreeScreen(res.getScaledWidth(), res.getScaledHeight());
		ModularScreen screen = new ModularScreen(OWNER, context -> tree.buildPanel());
		// 必须在 displayGuiScreen 之前注入 UISettings，否则 JEI 会在 GuiOpenEvent 阶段
		// 通过 ModularScreenJEIHandler#apply 读取 RecipeViewerSettings 时抛 IllegalStateException。
		screen.getContext().setSettings(new UISettings());
		MCHelper.displayScreen(new GuiScreenWrapper(screen));
	}

	// ----------------------------------------------------------------- 构建

	private ModularPanel buildPanel()
	{
		panel = ModularPanel.defaultPanel(PANEL_NAME, pw, ph);
		panel.background(new Rectangle().color(COL_BG));

		int canvasW = Math.max(40, pw - RAIL_W - DETAIL_W);
		int canvasH = Math.max(40, ph - TOP_H);

		TextWidget<?> header = IKey.dynamic(this::headerText).asWidget();
		header.pos(RAIL_W + 6, 6).size(canvasW - 28, 10).color(COL_HEAD);
		panel.child(header);

		TextWidget<?> closeLabel = IKey.str("x").asWidget();
		closeLabel.pos(5, 3).size(8, 10).color(COL_TEXT);

		ButtonWidget<?> closeButton = new ButtonWidget<>();
		closeButton.pos(pw - 18, 4).size(14, 14)
				.background(new Rectangle().color(COL_ROW))
				.hoverBackground(new Rectangle().color(COL_ROW_HOVER))
				.child(closeLabel)
				.onMousePressed(mouseButton ->
				{
					if (mouseButton == 0)
					{
						MCHelper.closeScreen();
						return true;
					}

					return false;
				});
		panel.child(closeButton);

		canvas = new QuestCanvas(this);
		canvas.pos(RAIL_W, TOP_H).size(canvasW, canvasH);
		panel.child(canvas);

		questLayer = new ParentWidget<>();
		questLayer.pos(RAIL_W, TOP_H).size(canvasW, canvasH);
		panel.child(questLayer);

		buildRail();
		buildDetail();

		reloadChapters();

		if (selectedChapter == null && !chapters.isEmpty())
		{
			selectedChapter = chapters.get(0);
		}

		rebuildQuestLayer();

		return panel;
	}

	private void buildRail()
	{
		// 左侧栏底色：空文本 TextWidget + 背景色，纯装饰，不拦截点击
		TextWidget<?> railBg = IKey.str("").asWidget();
		railBg.pos(0, 0).size(RAIL_W, ph).background(new Rectangle().color(COL_RAIL));
		panel.child(railBg);

		TextWidget<?> rail = IKey.str("Chapters").asWidget();
		rail.pos(6, 4).size(RAIL_W - 12, 10).color(COL_HEAD);
		panel.child(rail);

		for (int i = 0; i < ROWS; i++)
		{
			final int row = i;

			TextWidget<?> label = IKey.dynamic(() -> chapterLabel(row)).asWidget();
			label.pos(3, 3).size(RAIL_W - 14, 10).color(() -> chapterColor(row));

			ButtonWidget<?> button = new ButtonWidget<>();
			button.pos(4, TOP_H + 4 + i * ROW_H).size(RAIL_W - 8, ROW_H - 2)
					.background(new Rectangle().color(COL_ROW))
					.hoverBackground(new Rectangle().color(COL_ROW_HOVER))
					.child(label)
					.onMousePressed(mouseButton ->
					{
						if (mouseButton == 0)
						{
							clickChapterRow(row);
							return true;
						}

						return false;
					});
			panel.child(button);
		}

		int pagerY = ph - 18;

		TextWidget<?> prevLabel = IKey.str("<").asWidget();
		prevLabel.pos(5, 2).size(8, 10).color(COL_TEXT);

		ButtonWidget<?> prev = new ButtonWidget<>();
		prev.pos(4, pagerY).size(18, 14)
				.background(new Rectangle().color(COL_ROW))
				.hoverBackground(new Rectangle().color(COL_ROW_HOVER))
				.child(prevLabel)
				.onMousePressed(mouseButton ->
				{
					if (mouseButton == 0)
					{
						shiftChapterPage(-1);
						return true;
					}

					return false;
				});
		panel.child(prev);

		TextWidget<?> nextLabel = IKey.str(">").asWidget();
		nextLabel.pos(5, 2).size(8, 10).color(COL_TEXT);

		ButtonWidget<?> next = new ButtonWidget<>();
		next.pos(RAIL_W - 22, pagerY).size(18, 14)
				.background(new Rectangle().color(COL_ROW))
				.hoverBackground(new Rectangle().color(COL_ROW_HOVER))
				.child(nextLabel)
				.onMousePressed(mouseButton ->
				{
					if (mouseButton == 0)
					{
						shiftChapterPage(1);
						return true;
					}

					return false;
				});
		panel.child(next);

		TextWidget<?> page = IKey.dynamic(this::chapterPageText).asWidget();
		page.pos(26, pagerY + 2).size(RAIL_W - 52, 10).color(COL_MUTED);
		panel.child(page);
	}

	private void buildDetail()
	{
		int x = pw - DETAIL_W + 6;
		int width = DETAIL_W - 12;

		for (int i = 0; i < 10; i++)
		{
			final int line = i;

			TextWidget<?> text = IKey.dynamic(() -> detailLine(line)).asWidget();
			text.pos(x, TOP_H + 6 + i * 13).size(width, 10).color(() -> detailColor(line));
			panel.child(text);
		}

		TextWidget<?> hint = IKey.str("ESC close").asWidget();
		hint.pos(x, ph - 18).size(width, 10).color(COL_MUTED);
		panel.child(hint);

		TextWidget<?> demoLabel = IKey.str("UI demo").asWidget();
		demoLabel.pos(4, 2).size(40, 10).color(COL_TEXT);

		ButtonWidget<?> demoButton = new ButtonWidget<>();
		demoButton.pos(RAIL_W + 4, ph - 20).size(46, 14)
				.background(new Rectangle().color(COL_ROW))
				.hoverBackground(new Rectangle().color(COL_ROW_HOVER))
				.child(demoLabel)
				.onMousePressed(mouseButton ->
				{
					if (mouseButton == 0)
					{
						DemoModularScreen.open();
						return true;
					}

					return false;
				});
		panel.child(demoButton);
	}

	// ----------------------------------------------------------------- 数据

	private QuestData data()
	{
		return ClientQuestFile.existsWithTeam() ? ClientQuestFile.INSTANCE.self : null;
	}

	private boolean canEdit()
	{
		return ClientQuestFile.exists() && ClientQuestFile.INSTANCE.canEdit();
	}

	private void reloadChapters()
	{
		chapters.clear();

		if (!ClientQuestFile.exists())
		{
			return;
		}

		QuestFile file = ClientQuestFile.INSTANCE;
		QuestData data = data();
		boolean canEdit = canEdit();

		for (Chapter chapter : file.chapters)
		{
			if (chapter.invalid)
			{
				continue;
			}

			if (chapter.group != null && !chapter.group.invalid)
			{
				// 组内子章节跟随父章节一起列出
				continue;
			}

			if (!canEdit && data != null && !chapter.isVisible(data))
			{
				continue;
			}

			chapters.add(chapter);

			if (chapter.hasChildren())
			{
				for (Chapter child : chapter.getChildren())
				{
					if (child.invalid)
					{
						continue;
					}

					if (!canEdit && data != null && !child.isVisible(data))
					{
						continue;
					}

					chapters.add(child);
				}
			}
		}
	}

	/**
	 * 重建任务网格。只允许在安全时机调用（构建期或 {@link #flushRebuild()} 里），
	 * 绝不在鼠标事件回调里直接改控件树。
	 */
	private boolean rebuildQuestLayer()
	{
		questLayer.removeAll();
		quests.clear();
		tileRects.clear();

		if (selectedChapter == null || selectedChapter.invalid)
		{
			selectedQuest = null;
			return true;
		}

		QuestData data = data();
		boolean canEdit = canEdit();

		for (Quest quest : selectedChapter.quests)
		{
			if (quest.invalid)
			{
				continue;
			}

			if (!canEdit && data != null && !quest.isVisible(data))
			{
				continue;
			}

			quests.add(quest);
		}

		if (selectedQuest == null || !quests.contains(selectedQuest))
		{
			selectedQuest = quests.isEmpty() ? null : quests.get(0);
		}

		if (quests.isEmpty())
		{
			return true;
		}

		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;

		for (Quest quest : quests)
		{
			minX = Math.min(minX, quest.x - quest.size / 2D);
			minY = Math.min(minY, quest.y - quest.size / 2D);
		}

		int canvasW = canvas.getArea().w();
		int canvasH = canvas.getArea().h();

		double contentW = 0D;
		double contentH = 0D;

		for (Quest quest : quests)
		{
			contentW = Math.max(contentW, (quest.x - quest.size / 2D - minX + quest.size) * CELL);
			contentH = Math.max(contentH, (quest.y - quest.size / 2D - minY + quest.size) * CELL);
		}

		int offsetX = Math.max(6, (int) ((canvasW - contentW) / 2D));
		int offsetY = Math.max(6, (int) ((canvasH - contentH) / 2D));

		for (Quest quest : quests)
		{
			int size = Math.max(TILE, (int) Math.round(TILE * quest.size));
			int cx = offsetX + (int) Math.round((quest.x - minX) * CELL);
			int cy = offsetY + (int) Math.round((quest.y - minY) * CELL);
			int x = cx - size / 2;
			int y = cy - size / 2;

			if (x + size < 0 || y + size < 0 || x > canvasW || y > canvasH)
			{
				continue;
			}

			tileRects.put(quest, new int[] {x, y, size, size});

			ButtonWidget<?> tile = new ButtonWidget<>();
			tile.pos(x, y).size(size, size)
					.background(shapeDrawable(quest))
					.hoverOverlay(new Rectangle().color(COL_HOVER_OVERLAY))
					.onMousePressed(mouseButton ->
					{
						if (mouseButton == 0)
						{
							selectedQuest = quest;
							return true;
						}

						return false;
					});

			// 旧版观感：任务图标（Quest.icon 是 ItemStack），用 ModularUI 自带的 ItemDisplayWidget 渲染
			if (!quest.icon.isEmpty())
			{
				ItemDisplayWidget icon = new ItemDisplayWidget();
				icon.item(quest.icon).pos(3, 3).size(size - 6, size - 6);
				tile.child(icon);
			}

			questLayer.child(tile);
		}

		return true;
	}

	// ------------------------------------------------------------- 安全重建

	private void requestRebuild()
	{
		rebuildPending = true;
	}

	/**
	 * 由 {@link QuestCanvas#onUpdate()} 每帧调用，把「重建请求」安排在事件处理之外执行。
	 */
	private void flushRebuild()
	{
		if (!rebuildPending || panel == null)
		{
			return;
		}

		rebuildPending = false;

		if (panel.isValid())
		{
			panel.doSafeBool(this::rebuildQuestLayer);
		}
		else
		{
			rebuildQuestLayer();
		}
	}

	// --------------------------------------------------------------- 交互

	private void clickChapterRow(int row)
	{
		int index = chapterPage * ROWS + row;

		if (index < 0 || index >= chapters.size())
		{
			return;
		}

		Chapter chapter = chapters.get(index);

		if (chapter == selectedChapter)
		{
			return;
		}

		selectedChapter = chapter;
		selectedQuest = null;
		requestRebuild();
	}

	private void shiftChapterPage(int delta)
	{
		int pages = pageCount(chapters.size());
		int page = Math.max(0, Math.min(pages - 1, chapterPage + delta));

		if (page != chapterPage)
		{
			chapterPage = page;
		}
	}

	private static int pageCount(int size)
	{
		return Math.max(1, (size + ROWS - 1) / ROWS);
	}

	// ------------------------------------------------------------- 文本内容

	private String headerText()
	{
		if (!ClientQuestFile.exists())
		{
			return "FTB Quests - no quest data";
		}

		String mode = canEdit() ? "editing" : "read-only";
		String team = data() == null ? "no team" : "team synced";
		String chapter = selectedChapter == null ? "-" : cut(selectedChapter.getUnformattedTitle(), 26);
		return chapter + "    (" + mode + ", " + team + ")";
	}

	private String chapterLabel(int row)
	{
		int index = chapterPage * ROWS + row;

		if (index < 0 || index >= chapters.size())
		{
			return "";
		}

		Chapter chapter = chapters.get(index);
		String prefix = chapter == selectedChapter ? "> " : (chapter.group != null ? "  - " : "  ");
		return cut(prefix + chapter.getUnformattedTitle(), 15);
	}

	private int chapterColor(int row)
	{
		int index = chapterPage * ROWS + row;

		if (index < 0 || index >= chapters.size())
		{
			return COL_MUTED;
		}

		return chapters.get(index) == selectedChapter ? COL_ACCENT : COL_TEXT;
	}

	private String chapterPageText()
	{
		return (chapterPage + 1) + "/" + pageCount(chapters.size());
	}

	private String detailLine(int line)
	{
		if (selectedQuest == null)
		{
			return line == 0 ? "No quest selected" : "";
		}

		Quest quest = selectedQuest;

		switch (line)
		{
			case 0:
				return cut(quest.getUnformattedTitle(), 20);
			case 1:
				return cut(oneLine(quest.getSubtitle()), 20);
			case 2:
				return "Tasks " + quest.tasks.size() + "  Rewards " + quest.rewards.size();
			case 3:
				return "";
			default:
				int taskIndex = line - 4;

				if (taskIndex < 0 || taskIndex >= 5 || taskIndex >= quest.tasks.size())
				{
					return "";
				}

				Task task = quest.tasks.get(taskIndex);
				QuestData data = data();
				String progress = "";

				if (data != null)
				{
					TaskData<?> taskData = data.getTaskData(task);
					progress = taskData == null ? "" : " " + taskData.getProgressString();
				}

				return cut("- " + task.getUnformattedTitle() + progress, 22);
		}
	}

	private int detailColor(int line)
	{
		switch (line)
		{
			case 0:
				return COL_ACCENT;
			case 1:
			case 3:
				return COL_MUTED;
			default:
				return COL_TEXT;
		}
	}

	// --------------------------------------------------------------- 画布

	/**
	 * 绘制任务网格背景、依赖连线、任务标题与选中方框。任务格子本身是普通按钮，绘制在其上层。
	 */
	private void drawCanvas(int width, int height)
	{
		GuiDraw.drawRect(0, 0, width, height, COL_CANVAS);

		if (quests.isEmpty() || tileRects.isEmpty())
		{
			return;
		}

		for (Quest quest : quests)
		{
			int[] from = tileRects.get(quest);

			if (from == null)
			{
				continue;
			}

			for (QuestObject dependency : quest.dependencies)
			{
				if (!(dependency instanceof Quest))
				{
					continue;
				}

				int[] to = tileRects.get(dependency);

				if (to == null)
				{
					continue;
				}

				drawLink(from[0] + from[2] / 2, from[1] + from[3] / 2, to[0] + to[2] / 2, to[1] + to[3] / 2);
			}
		}

		Minecraft mc = Minecraft.getMinecraft();

		for (Quest quest : quests)
		{
			int[] rect = tileRects.get(quest);

			if (rect == null)
			{
				continue;
			}

			boolean selected = quest == selectedQuest;

			if (selected)
			{
				GuiDraw.drawRect(rect[0] - 2, rect[1] - 2, rect[2] + 4, 1, COL_ACCENT);
				GuiDraw.drawRect(rect[0] - 2, rect[1] + rect[3] + 1, rect[2] + 4, 1, COL_ACCENT);
				GuiDraw.drawRect(rect[0] - 2, rect[1] - 2, 1, rect[3] + 4, COL_ACCENT);
				GuiDraw.drawRect(rect[0] + rect[2] + 1, rect[1] - 2, 1, rect[3] + 4, COL_ACCENT);
			}

			String title = cut(quest.getUnformattedTitle(), 8);
			float textWidth = mc.fontRenderer.getStringWidth(title) * 0.5F;
			float textX = rect[0] + (rect[2] - textWidth) / 2F;
			GuiDraw.drawText(title, textX, rect[1] + rect[3] + 3, 0.5F, selected ? COL_ACCENT : COL_MUTED, false);
		}
	}

	private static void drawLink(int x1, int y1, int x2, int y2)
	{
		int dx = x2 - x1;
		int dy = y2 - y1;
		int steps = Math.max(Math.abs(dx), Math.abs(dy));

		if (steps <= 0)
		{
			return;
		}

		for (int i = 0; i <= steps; i += 2)
		{
			float t = i / (float) steps;
			GuiDraw.drawRect(x1 + dx * t, y1 + dy * t, 1.5F, 1.5F, COL_LINK);
		}
	}

	/**
	 * 旧版视觉：直接复用 1.12 FTBQ 现有的 {@link QuestShape} 贴图
	 * （{@code textures/shapes/<id>/background.png} + {@code outline.png}，见 QuestShape.java:53-58）。
	 * 形状尚未加载或取不到时退回纯色方块，保证界面不会因资源缺失而空白。
	 */
	private static IDrawable shapeDrawable(Quest quest)
	{
		if (QuestShape.MAP.isEmpty())
		{
			return new Rectangle().color(COL_TILE);
		}

		Icon shape = QuestShape.get(quest.getShape());

		if (shape == null)
		{
			return new Rectangle().color(COL_TILE);
		}

		return new IconDrawable(shape);
	}

	/**
	 * 把 FTBLib 的 {@link Icon} 适配为 ModularUI 的 {@link IDrawable}。
	 * {@code Icon#draw(int,int,int,int)} 是旧版 GUI 一直在使用的接口（例如 PanelChapters.java:221 直接调用）。
	 */
	private static final class IconDrawable implements IDrawable
	{
		private final Icon icon;

		private IconDrawable(Icon icon)
		{
			this.icon = icon;
		}

		@Override
		public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme)
		{
			this.icon.draw(x, y, width, height);
		}
	}

	/**
	 * 自定义画布控件。绘制逻辑放在这里，重建请求通过 {@link #onUpdate()} 安全落地。
	 */
	private static final class QuestCanvas extends Widget<QuestCanvas>
	{
		private final QuestTreeScreen owner;

		private QuestCanvas(QuestTreeScreen owner)
		{
			this.owner = owner;
		}

		@Override
		public void onUpdate()
		{
			this.owner.flushRebuild();
		}

		@Override
		public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme)
		{
			this.owner.drawCanvas(getArea().w(), getArea().h());
		}
	}

	// --------------------------------------------------------------- 工具

	private static String oneLine(String text)
	{
		if (text == null || text.isEmpty())
		{
			return "";
		}

		return text.replace('\n', ' ').replace('\r', ' ').trim();
	}

	private static String cut(String text, int max)
	{
		if (text == null)
		{
			return "";
		}

		if (text.length() <= max)
		{
			return text;
		}

		return text.substring(0, Math.max(0, max - 2)) + "..";
	}
}
