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
import com.feed_the_beast.ftblib.events.client.CustomClickEvent;
import com.feed_the_beast.ftblib.lib.client.ClientUtils;
import com.feed_the_beast.ftblib.lib.config.ConfigGroup;
import com.feed_the_beast.ftblib.lib.config.ConfigValueInstance;
import com.feed_the_beast.ftblib.lib.config.IIteratingConfig;
import com.feed_the_beast.ftblib.lib.gui.GuiIcons;
import com.feed_the_beast.ftblib.lib.gui.IOpenableGui;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.WidgetType;
import com.feed_the_beast.ftblib.lib.gui.misc.GuiEditConfig;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.NetUtils;
import com.feed_the_beast.ftblib.lib.util.StringUtils;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.client.ClientQuestData;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.client.LangIcons;
import com.feed_the_beast.ftbquests.gui.FTBQuestsTheme;
import com.feed_the_beast.ftbquests.gui.GuiEmergencyItems;
import com.feed_the_beast.ftbquests.gui.GuiRewardNotifications;
import com.feed_the_beast.ftbquests.gui.GuiRewardTables;
import com.feed_the_beast.ftbquests.net.MessageClaimAllRewards;
import com.feed_the_beast.ftbquests.net.MessageTogglePinned;
import com.feed_the_beast.ftbquests.net.edit.MessageChangeProgress;
import com.feed_the_beast.ftbquests.net.edit.MessageCreateObject;
import com.feed_the_beast.ftbquests.net.edit.MessageCreateTaskAt;
import com.feed_the_beast.ftbquests.net.edit.MessageEditObject;
import com.feed_the_beast.ftbquests.net.edit.MessageMoveChapter;
import com.feed_the_beast.ftbquests.net.edit.MessageUndoRedo;
import com.feed_the_beast.ftbquests.quest.ChangeProgress;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.ChapterImage;
import com.feed_the_beast.ftbquests.quest.Movable;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.QuestObject;
import com.feed_the_beast.ftbquests.quest.QuestObjectBase;
import com.feed_the_beast.ftbquests.quest.reward.RandomReward;
import com.feed_the_beast.ftbquests.quest.reward.Reward;
import com.feed_the_beast.ftbquests.quest.reward.RewardAutoClaim;
import com.feed_the_beast.ftbquests.quest.reward.RewardType;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;
import com.feed_the_beast.ftbquests.texteditor.TextEditorFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import javax.annotation.Nullable;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.fill;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.frame;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.gradientH;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.icon;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.inRect;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.text;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.trim;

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
	/** 右侧按钮高度：1.20 的 TabButton 是 20x18，图标 16x16 居中 */
	private static final int BTN_H = 18;
	/** 左侧章节标签高度（和原版 ButtonTab 的 20x18 一致） */
	private static final int TAB_H = 18;
	/** 1.20 ExpandChaptersButton：章节面板收起时，左侧 20px 条上只有这个居中箭头 */
	private static final Icon ARROW_COLLAPSED = Icon.getIcon(FTBQuests.MOD_ID + ":textures/gui/arrow_collapsed.png");
	private static final Icon ARROW_EXPANDED = Icon.getIcon(FTBQuests.MOD_ID + ":textures/gui/arrow_expanded.png");
	/** 任务书主题：所有按钮/面板/滚动条/文字颜色都走 FTB Quests 的 9-patch 图标 */
	private static final Theme THEME = FTBQuestsTheme.INSTANCE;

	private static final int ZOOM_DEFAULT = 16;
	private static final int ZOOM_MIN = 4;
	private static final int ZOOM_MAX = 28;
	private static final int ZOOM_STEP = 4;

	private static final Color4I WHITE = Color4I.WHITE;

	private static final int C_PANEL_TEXT = 0xFFFFFFFF;

	/** 上次查看的章节 id，重新打开界面时恢复 */
	private static int lastChapterId = 0;
	/** 已展开的章节组 id（静态保存，关掉界面再打开仍然保留展开状态） */
	private static final Set<Integer> expandedGroups = new HashSet<>();
	@Nullable
	private static QuestTreeScreen current = null;

	/** 当前屏幕（GUI 缩放后的像素）尺寸，每帧与 ModularUI 的屏幕区域同步 */
	int pw;
	int ph;

	@Nullable
	private ModularPanel panel = null;
	@Nullable
	private Root root = null;

	int zoom = ZOOM_DEFAULT;
	double scrollX = 0D;
	double scrollY = 0D;
	private double chapterScroll = 0D;
	private int chapterSlide = 0;
	private boolean chapterPinned = false;
	private boolean panning = false;
	private int lastPanX = 0;
	private int lastPanY = 0;

	@Nullable
	Quest movingQuest = null;
	/** 多选集合（Ctrl+左键 / 中键选中，原版编辑流程） */
	final List<Movable> selected = new ArrayList<>();
	/** 选中后进入移动模式，下一次左键把所有选中对象一起放下 */
	private boolean movingObjects = false;
	@Nullable
	private Menu menu = null;
	@Nullable
	private TypePicker picker = null;

	/** 每帧刷新的缓存 */
	final List<Quest> quests = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();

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
		// 不写死尺寸：面板跟随屏幕区域铺满，窗口/缩放变化时 ModularUI 会自动重新布局
		panel = ModularPanel.defaultPanel(PANEL_NAME);
		panel.pos(0, 0);
		panel.full();
		panel.disableThemeBackground(true);
		panel.disableHoverBackground();

		root = new Root(this);
		root.full();
		panel.child(root);

		// 打开界面时把上次查看章节所在的章节组展开
		expandAncestors(selectedChapter());
		refreshFrame();
		centerChapter();
		return panel;
	}

	/** 窗口尺寸 / GUI 缩放改变时同步绘制尺寸，否则界面会停留在旧分辨率上。 */
	private void syncSize(ModularScreen screen)
	{
		int w = screen.getScreenArea().w();
		int h = screen.getScreenArea().h();

		if (w <= 0 || h <= 0 || (w == pw && h == ph))
		{
			return;
		}

		pw = w;
		ph = h;
		clampScroll();
	}

	// ------------------------------------------------------------------ 数据

	@Nullable
	static QuestData data()
	{
		return ClientQuestFile.exists() ? ClientQuestFile.INSTANCE.self : null;
	}

	static boolean canEdit()
	{
		return ClientQuestFile.exists() && ClientQuestFile.INSTANCE.canEdit();
	}

	@Nullable
	private static Chapter chapterById(int id)
	{
		return ClientQuestFile.exists() && id != 0 ? ClientQuestFile.INSTANCE.getChapter(id) : null;
	}

	@Nullable
	Chapter selectedChapter()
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

		Chapter chapter = selectedChapter();

		for (Chapter c : ClientQuestFile.INSTANCE.chapters)
		{
			// 只从顶层章节开始递归，子章节由 addRow 按展开状态插入
			if (c != null && !c.invalid && (c.group == null || c.group.invalid))
			{
				addRow(c);
			}
		}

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

	/** 递归插入章节行：展开的章节组才会把它的子章节排在后面 */
	private void addRow(Chapter chapter)
	{
		boolean expanded = expandedGroups.contains(chapter.id) && chapter.hasChildren();
		rows.add(new Row(chapter, expanded));

		if (!expanded)
		{
			return;
		}

		for (Chapter child : ClientQuestFile.INSTANCE.chapters)
		{
			if (child != null && !child.invalid && child.group == chapter)
			{
				addRow(child);
			}
		}
	}

	/** 把某个章节的所有上级分组都标记为展开 */
	private void expandAncestors(@Nullable Chapter chapter)
	{
		Chapter group = chapter == null ? null : chapter.group;

		while (group != null && !group.invalid)
		{
			expandedGroups.add(group.id);
			group = group.group;
		}
	}

	// ------------------------------------------------------------------ 几何

	int canvasX()
	{
		return SIDE;
	}

	int canvasY()
	{
		return 1;
	}

	int canvasW()
	{
		return Math.max(1, pw - SIDE * 2);
	}

	int canvasH()
	{
		return Math.max(1, ph - 2);
	}

	double nodeSize()
	{
		return zoom * 3D / 2D;
	}

	double nodeSpacing()
	{
		Chapter chapter = selectedChapter();
		double spacing = chapter == null ? 1D : ThemeProperties.QUEST_SPACING.get(chapter);
		return zoom * Math.max(0.25D, spacing) / 4D;
	}

	/** 任务在屏幕上的矩形。固定映射：只由任务自身坐标和滚动量决定。 */
	int[] questRect(Quest quest)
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
		detail.viewed = null;
		chapterScroll = 0D;
		selected.clear();
		movingObjects = false;
		// 选中折叠分组里的章节时自动展开上级
		expandAncestors(chapter);
		refreshFrame();
		centerChapter();
	}

	/** 折叠/展开一个章节组；展开时顺带把它的上级也展开 */
	private void toggleGroup(Chapter chapter)
	{
		if (!expandedGroups.remove(chapter.id))
		{
			expandAncestors(chapter);
			expandedGroups.add(chapter.id);
		}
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
		int w = 100;

		for (Row row : rows)
		{
			// 1.20 ChapterButton.getActualWidth：标题宽 + 20，层级缩进 7，章节组箭头 9，右侧状态图标再留 16
			w = Math.max(w, 20 + row.depth * 7 + (row.hasChildren ? 9 : 0) + font.getStringWidth(rowTitle(row)) + 16);
		}

		// 面板不能盖住右侧按钮条，窄屏时按可用宽度收缩
		int cap = Math.max(120, Math.min(260, pw - SIDE - BTN - 8));
		return MathHelper.clamp(w, 100, cap);
	}

	/** 章节行的显示标题（带进度百分比，和原版 ButtonExpandedChapter 一致） */
	private String rowTitle(Row row)
	{
		QuestData data = data();

		if (data == null)
		{
			return row.title;
		}

		int progress = row.chapter.getRelativeProgress(data);
		return progress > 0 && progress < 100 ? row.title + " " + TextFormatting.DARK_GREEN + progress + "%" : row.title;
	}

	/** 章节行右侧状态图标的说明文字（和绘制时的三种图标一一对应） */
	private String chapterStatusText(Chapter chapter)
	{
		QuestData data = data();
		UUID uuid = playerId();

		if (chapter.quests.isEmpty() && !chapter.hasChildren())
		{
			return I18n.format("ftbquests.gui.chapter_empty");
		}

		if (data != null && uuid != null && chapter.hasUnclaimedRewards(uuid, data, true))
		{
			return I18n.format("ftbquests.gui.unclaimed_rewards");
		}

		if (data != null && chapter.isComplete(data))
		{
			return I18n.format("ftbquests.completed");
		}

		return "";
	}

	/** 按可用宽度截断：先截断基础标题再拼百分比，避免把格式码截掉 */
	private String rowText(Row row, int available)
	{
		String full = rowTitle(row);

		if (full == row.title)
		{
			return trim(full, available);
		}

		String suffix = full.substring(row.title.length());
		int suffixWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(suffix);
		return trim(row.title, available - suffixWidth) + suffix;
	}

	// ------------------------------------------------------------------ 绘制入口

	private void drawScreen(ModularGuiContext context)
	{
		syncSize(context.getScreen());
		refreshFrame();

		int mx = context.getAbsMouseX();
		int my = context.getAbsMouseY();

		updateChapterSlide(mx, my);

		drawPanelBackground();
		QuestTreeCanvas.draw(this, mx, my);
		// 左右 20px 装饰条后画：盖住滚动到边缘外的任务节点（相当于原版的画布裁剪）
		drawSideStrips(mx, my);
		// 章节面板浮在画布之上（点击顺序也是面板优先）
		drawChapterPanel(mx, my);
		drawOtherButtons(mx, my);
		detail.draw(mx, my);
		drawMenu(mx, my);
		drawPicker(mx, my);
		// 原版 GuiQuestTree.drawForeground：整屏 1px 主题边框
		frame(0, 0, pw, ph, ThemeProperties.WIDGET_BORDER.get());
		drawHoverTooltip(mx, my);

		if (movingQuest != null || (movingObjects && !selected.isEmpty()))
		{
			text(I18n.format("ftbquests.gui.move_tooltip"), mx + 12, my + 12, C_PANEL_TEXT);
		}
	}

	private void drawPanelBackground()
	{
		icon(ThemeProperties.BACKGROUND.get(), 0, 0, pw, ph);
	}

	private void drawSideStrips(int mx, int my)
	{
		// 完全照搬原版 GuiQuestTree.drawBackground：左右各 20px，内侧 1px 边框 + 半透明底色
		Color4I bg = ThemeProperties.WIDGET_BACKGROUND.get();
		Color4I border = ThemeProperties.WIDGET_BORDER.get();

		border.draw(SIDE - 1, 1, 1, ph - 2);
		bg.draw(1, 1, SIDE - 2, ph - 2);

		border.draw(pw - SIDE, 1, 1, ph - 2);
		bg.draw(pw - SIDE + 1, 1, SIDE - 2, ph - 2);

		drawChapterArrow(mx, my);
	}

	/**
	 * 左侧 20px 条：1.20 的章节面板收起时这里只有一个居中的展开箭头（ExpandChaptersButton），
	 * 没有 1.12.2 那样一列章节标签；鼠标移到条上就会展开章节面板。
	 */
	private void drawChapterArrow(int mx, int my)
	{
		if (chapterSlide > 0)
		{
			return;
		}

		icon(ARROW_COLLAPSED, (SIDE - 12) / 2, (ph - 12) / 2, 12, 12);
	}

	// ------------------------------------------------------------------ 章节面板

	private void updateChapterSlide(int mx, int my)
	{
		int width = chapterPanelWidth();
		boolean overStrip = mx >= 0 && mx < SIDE && my >= 1 && my < ph - 1;
		// 1.20 ChapterPanel 展开时贴在最左边，占 0..width
		boolean overPanel = chapterSlide > 0 && mx >= 0 && mx < width && my >= 1 && my < ph - 1;

		boolean open = detail.viewed == null && (overStrip || overPanel || chapterPinned || menu != null || picker != null);

		chapterSlide = open ? width : 0;
	}

	private void drawChapterPanel(int mx, int my)
	{
		int width = chapterPanelWidth();

		if (chapterSlide <= 0)
		{
			return;
		}

		// 1.20 ChapterPanel：面板贴左边缘，展开时直接盖住 20px 条
		int x = 0;
		Chapter chapter = selectedChapter();
		icon(chapter == null ? ThemeProperties.CHAPTER_PANEL_BACKGROUND.get() : ThemeProperties.CHAPTER_PANEL_BACKGROUND.get(chapter), x, 1, width, ph - 2);
		frame(x, 1, width, ph - 2, ThemeProperties.WIDGET_BORDER.get());

		// 1.20 ModpackButton：18px 标题行，名字靠左，右侧是图钉（编辑模式再加一个新建）
		int right = x + width - 2;
		ClientQuestFile file = ClientQuestFile.exists() ? ClientQuestFile.INSTANCE : null;
		String title = file == null ? "" : file.getUnformattedTitle();
		text(trim(title, width - 40), x + 4, 1 + 5, C_PANEL_TEXT);
		icon(chapterPinned ? ThemeProperties.PIN_ICON_ON.get() : ThemeProperties.PIN_ICON_OFF.get(), right - 12, 1 + 3, 12, 12);

		if (canEdit())
		{
			icon(ThemeProperties.ADD_ICON.get(), right - 28, 1 + 3, 12, 12);
		}

		fill(x + 1, 1 + TAB_H, width - 2, 1, ThemeProperties.WIDGET_BORDER.get());

		int listTop = 1 + TAB_H + 1;
		int listH = ph - listTop - ROW_H - 8;
		double contentH = rows.size() * ROW_H;
		chapterScroll = MathHelper.clamp(chapterScroll, 0D, Math.max(0D, contentH - listH));

		QuestData data = data();
		UUID uuid = playerId();

		for (int i = 0; i < rows.size(); i++)
		{
			Row row = rows.get(i);
			int y = listTop + (int) Math.round(i * ROW_H - chapterScroll);

			if (y + ROW_H <= listTop || y > listTop + listH)
			{
				// 没画出来的行要清空命中矩形，避免滚出视野后还能被点到
				row.y = -1000;
				row.h = 0;
				continue;
			}

			row.x = x + 1;
			row.y = y;
			row.w = width - 2;
			row.h = ROW_H;

			boolean hover = inRect(mx, my, row.x, y, row.w, ROW_H);
			boolean selected = chapter != null && chapter.id == row.chapter.id;

			if (selected)
			{
				// 1.20：选中行整行渐变高亮 + 灰色细框
				gradientH(row.x, y, row.w, ROW_H, ThemeProperties.SELECTED_HILITE_1.get(row.chapter), ThemeProperties.SELECTED_HILITE_2.get(row.chapter));
				frame(row.x, y, row.w, ROW_H, Color4I.GRAY.withAlpha(192));
			}
			else if (hover)
			{
				fill(row.x, y, row.w, ROW_H, WHITE.withAlpha(40));
			}

			int indent = row.depth * 7;
			int iconX = row.x + 2 + indent;

			// 章节组（有子章节）左侧画展开/收起箭头，图标和文字整体右移 9px
			if (row.hasChildren)
			{
				icon(row.expanded ? ARROW_EXPANDED : ARROW_COLLAPSED, iconX, y + 5, 8, 8);
				iconX += 9;
			}

			icon(LangIcons.get(row.chapter.getIcon()), iconX, y + 1, 12, 12);

			Color4I textColor = selected || hover ? ThemeProperties.HOVER_TEXT_COLOR.get() : ThemeProperties.TEXT_COLOR.get();
			text(rowText(row, row.w - 20 - indent - (row.hasChildren ? 9 : 0) - 16), iconX + 14, y + 3, textColor.rgba());

			// 右侧状态标记：1.20 ChapterButton 是 8x8，距右边缘 12px
			if (row.chapter.quests.isEmpty() && !row.chapter.hasChildren())
			{
				icon(ThemeProperties.CLOSE_ICON.get(), row.x + row.w - 11, y + 3, 8, 8);
			}
			else if (data != null && uuid != null && row.chapter.hasUnclaimedRewards(uuid, data, true))
			{
				icon(ThemeProperties.ALERT_ICON.get(), row.x + row.w - 11, y + 3, 8, 8);
			}
			else if (data != null && row.chapter.isComplete(data))
			{
				icon(ThemeProperties.CHECK_ICON.get(), row.x + row.w - 11, y + 3, 8, 8);
			}
		}
	}

	// ------------------------------------------------------------------ 任务画布

	/** 画布绘制（章节图片 / 依赖线 / 节点）全部在 {@link QuestTreeCanvas} 里 */

	private void openImageMenu(ChapterImage image, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.EDIT_ICON.get(), I18n.format("selectServer.edit"), () ->
		{
			ConfigGroup group = ConfigGroup.newGroup(FTBQuests.MOD_ID);
			image.getConfig(group.getGroup("chapter").getGroup("image"));
			new GuiEditConfig(group, (g, sender) -> new MessageEditObject(image.chapter).sendToServer()).openGui();
		}));
		items.add(new MenuItem(ThemeProperties.MOVE_UP_ICON.get(), I18n.format("gui.move"), () ->
		{
			selected.clear();
			selected.add(image);
			movingObjects = true;
		}));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> openImageDeleteMenu(image, x, y)));
		openMenu(x, y, items);
	}

	private void openImageDeleteMenu(ChapterImage image, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(MenuItem.label(I18n.format("delete_item", I18n.format("ftbquests.chapter.image"))));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () ->
		{
			image.chapter.images.remove(image);
			new MessageEditObject(image.chapter).sendToServer();
		}));
		items.add(new MenuItem(ThemeProperties.CLOSE_ICON.get(), I18n.format("gui.cancel"), null));
		openMenu(x, y, items);
	}

	@Nullable
	static UUID playerId()
	{
		Minecraft mc = Minecraft.getMinecraft();
		return mc.player == null ? null : mc.player.getUniqueID();
	}

	// ------------------------------------------------------------------ 任务详情

	/** 详情面板：状态与绘制都在 QuestTreeDetail 里，屏幕只负责开关和转发事件 */
	final QuestTreeDetail detail = new QuestTreeDetail(this);

	// ------------------------------------------------------------------ 右上角按钮

	private final List<ScreenButton> buttons = new ArrayList<>();

	/** 右上竖排：领取奖励 / 紧急物品 / 奖励表 / 设置，右下：关闭。 */
	private void buildButtons()
	{
		buttons.clear();

		// 和左侧 20px 标签条对称：整条 20px 铺满，右边缘由整屏 1px 边框压住
		int x = pw - BTN;

		if (!ClientQuestFile.exists())
		{
			buttons.add(new ScreenButton(x, ph - BTN_H - 1, ThemeProperties.CLOSE_ICON.get(), MCHelper::closeScreen));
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
			y += BTN_H;
		}

		if (!ClientQuestFile.INSTANCE.emergencyItems.isEmpty() && (self != null || canEdit()))
		{
			buttons.add(new ScreenButton(x, y, ThemeProperties.EMERGENCY_ITEMS_ICON.get(), () -> new GuiEmergencyItems().openGui()));
			y += BTN_H;
		}

		buttons.add(new ScreenButton(x, y, ThemeProperties.REWARD_TABLE_ICON.get(), () -> new GuiRewardTables().openGui()));
		y += BTN_H;

		if (canEdit())
		{
			buttons.add(new ScreenButton(x, y, ThemeProperties.SETTINGS_ICON.get(), () -> ClientQuestFile.INSTANCE.onEditButtonClicked()));
		}

		buttons.add(new ScreenButton(x, ph - BTN_H - 1, ThemeProperties.CLOSE_ICON.get(), MCHelper::closeScreen));
	}

	private void drawOtherButtons(int mx, int my)
	{
		buildButtons();

		for (ScreenButton button : buttons)
		{
			// 1.20 TabButton：不画 9-patch，只在悬停时叠一层半透明底，16x16 图标居中
			if (inRect(mx, my, button.x, button.y, BTN, BTN_H))
			{
				fill(button.x + 1, button.y, BTN - 2, BTN_H, ThemeProperties.WIDGET_BACKGROUND.get());
			}

			icon(button.icon, button.x + 2, button.y + 1, 16, 16);
		}
	}

	private boolean clickOtherButton(int button, int mx, int my)
	{
		buildButtons();

		for (ScreenButton b : buttons)
		{
			if (inRect(mx, my, b.x, b.y, BTN, BTN_H))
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
		boolean hasIcons = false;

		for (MenuItem item : menu.items)
		{
			if (!item.separator && item.icon != null && !item.icon.isEmpty())
			{
				hasIcons = true;
				break;
			}
		}

		// 原版 ContextMenu：context_menu 9-patch 底 + 逐项 12px，无悬停色块，只换文字颜色
		THEME.drawContextMenuBackground(x, y, w, h);

		int ry = y + 3;
		MenuItem hoveredItem = null;

		for (MenuItem item : menu.items)
		{
			if (item.separator)
			{
				fill(x + 2, ry + 2, w - 10, 1, WHITE.withAlpha(130));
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

			if (hasIcons)
			{
				icon(item.icon, x + 4, ry + 2, 8, 8);
			}

			Color4I color = item.enabled ? (hover ? ThemeProperties.HOVER_TEXT_COLOR.get() : ThemeProperties.TEXT_COLOR.get()) : ThemeProperties.DISABLED_TEXT_COLOR.get();
			THEME.drawString(item.label, x + (hasIcons ? 14 : 4), ry + 2, color, Theme.SHADOW);

			if (hover && item.info != null)
			{
				hoveredItem = item;
			}

			ry += 12;
		}

		// 配置项悬停时显示当前值（对应原版 ContextMenuItem.addMouseOverText）
		if (hoveredItem != null)
		{
			drawTooltip(Collections.singletonList(hoveredItem.info), mx, my);
		}
	}

	private void drawPicker(int mx, int my)
	{
		if (picker == null)
		{
			return;
		}

		List<?> types = pickerEntries(picker.reward);
		// 窄屏时收缩，避免溢出屏幕
		int rowsVisible = MathHelper.clamp((ph - 60) / 12, 3, 10);
		int w = Math.min(220, Math.max(120, pw - 16));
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

		// 和原版右键菜单同一套 context_menu 9-patch 底
		THEME.drawContextMenuBackground(x, y, w, h);
		fill(x + 3, y + 15, w - 6, 1, WHITE.withAlpha(130));
		THEME.drawString(picker.reward ? I18n.format("ftbquests.reward") : I18n.format("ftbquests.task"), x + 4, y + 4, ThemeProperties.TEXT_COLOR.get(), Theme.SHADOW);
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
				THEME.drawButton(x + 1, ry, w - 2, 12, WidgetType.MOUSE_OVER);
			}

			icon(entryIcon(type), x + 4, ry + 2, 8, 8);
			THEME.drawString(entryName(type), x + 14, ry + 2, hover ? ThemeProperties.HOVER_TEXT_COLOR.get() : ThemeProperties.TEXT_COLOR.get(), Theme.SHADOW);
		}

		int cancelX = x + w - 58;
		int cancelY = y + h - 17;
		boolean cancelHover = inRect(mx, my, cancelX, cancelY, 54, 13);

		THEME.drawButton(cancelX, cancelY, 54, 13, cancelHover ? WidgetType.MOUSE_OVER : WidgetType.NORMAL);
		THEME.drawString(I18n.format("gui.cancel"), cancelX + 27, cancelY + 3, cancelHover ? ThemeProperties.HOVER_TEXT_COLOR.get() : ThemeProperties.TEXT_COLOR.get(), Theme.CENTERED | Theme.SHADOW);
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
		if (menu != null || picker != null || detail.viewed != null)
		{
			return;
		}

		// 章节面板浮在画布上时，被盖住的任务不应该再显示悬停提示；
		// 但章节行右侧的状态图标要给出说明（✕ = 空章节，! = 有未领奖励，✔ = 已完成）
		if (chapterSlide > 0 && mx >= 0 && mx < chapterPanelWidth() && my >= 1 && my < ph - 1)
		{
			for (Row row : rows)
			{
				if (row.h > 0 && inRect(mx, my, row.x + row.w - 12, row.y + 1, 12, ROW_H - 2))
				{
					String status = chapterStatusText(row.chapter);

					if (!status.isEmpty())
					{
						List<String> lines = new ArrayList<>();
						lines.add(row.chapter.getTitle());
						lines.add(status);
						drawTooltip(lines, mx, my);
					}

					break;
				}
			}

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

		// 章节图片的悬停文字（原版 ButtonChapterImage.addMouseOverText）
		if (lines.isEmpty())
		{
			ChapterImage image = QuestTreeCanvas.imageAt(this, mx, my);

			if (image != null)
			{
				for (String line : image.hover)
				{
					if (!line.isEmpty())
					{
						// 与原版 ButtonChapterImage 一致：整行 {key} 才作为语言键翻译，普通文本原样显示
						lines.add(line.startsWith("{") && line.endsWith("}") ? I18n.format(line.substring(1, line.length() - 1)) : line);
					}
				}
			}
		}

		if (lines.isEmpty())
		{
			return;
		}

		drawTooltip(lines, mx, my);
	}

	void drawTooltip(List<String> lines, int mx, int my)
	{
		FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		int w = 0;

		for (String line : lines)
		{
			w = Math.max(w, font.getStringWidth(line));
		}

		w += 6;
		int h = lines.size() * 10 + 4;
		// 双向夹紧：右下角贴边时向左/上偏移，左上角也不会出现负坐标
		int x = MathHelper.clamp(mx + 8, 2, Math.max(2, pw - w - 2));
		int y = MathHelper.clamp(my + 8, 2, Math.max(2, ph - h - 2));

		THEME.drawContextMenuBackground(x, y, w, h);

		for (int i = 0; i < lines.size(); i++)
		{
			THEME.drawString(lines.get(i), x + 3, y + 2 + i * 10, i == 0 ? ThemeProperties.TEXT_COLOR.get() : Color4I.GRAY, Theme.SHADOW);
		}
	}

	// ------------------------------------------------------------------ 输入

	/** 原版快捷键：Tab 切换章节、1~9 直选章节、空格重新居中。 */
	private boolean keyPressed(int key, char keyChar)
	{
		if (!ClientQuestFile.exists())
		{
			return false;
		}

		// 原版 Ctrl 编辑：全选 / 取消选择 / 按步长移动选中对象
		if (isCtrlDown() && canEdit())
		{
			double step = isShiftDown() ? 0.1D : 0.5D;
			Chapter chapter = selectedChapter();

			switch (key)
			{
				case Keyboard.KEY_A:
					if (chapter != null)
					{
						selected.clear();
						selected.addAll(chapter.quests);
					}

					return true;
				case Keyboard.KEY_Z:
					// Ctrl+Z 撤销、Ctrl+Y 重做（服务端快照式历史）
					new MessageUndoRedo(true).sendToServer();
					return true;
				case Keyboard.KEY_Y:
					new MessageUndoRedo(false).sendToServer();
					return true;
				case Keyboard.KEY_D:
					selected.clear();
					movingObjects = false;
					return true;
				case Keyboard.KEY_DOWN:
					moveSelected(0D, step);
					return true;
				case Keyboard.KEY_UP:
					moveSelected(0D, -step);
					return true;
				case Keyboard.KEY_LEFT:
					moveSelected(-step, 0D);
					return true;
				case Keyboard.KEY_RIGHT:
					moveSelected(step, 0D);
					return true;
			}
		}

		if (key == Keyboard.KEY_TAB)
		{
			cycleChapter(isShiftDown() ? -1 : 1);
			return true;
		}

		if (key == Keyboard.KEY_SPACE)
		{
			centerChapter();
			return true;
		}

		if (keyChar >= '1' && keyChar <= '9')
		{
			int i = keyChar - '1';

			if (i < ClientQuestFile.INSTANCE.chapters.size())
			{
				Chapter chapter = ClientQuestFile.INSTANCE.chapters.get(i);

				if (canEdit() || chapter.isVisible(data()))
				{
					selectChapter(chapter);
				}
			}

			return true;
		}

		return false;
	}

	private void moveSelected(double dx, double dy)
	{
		Chapter chapter = selectedChapter();

		if (chapter == null)
		{
			return;
		}

		for (Movable movable : new ArrayList<>(selected))
		{
			movable.move(chapter, movable.getX() + dx, movable.getY() + dy);
		}
	}

	private void cycleChapter(int dir)
	{
		List<Chapter> visible = canEdit() ? ClientQuestFile.INSTANCE.chapters : ClientQuestFile.INSTANCE.getVisibleChapters(ClientQuestFile.INSTANCE.self, true);

		if (visible.isEmpty())
		{
			return;
		}

		int n = visible.size();
		int i = visible.indexOf(selectedChapter());
		selectChapter(visible.get(((i < 0 ? 0 : i) + dir % n + n) % n));
	}

	private static boolean isShiftDown()
	{
		return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
	}

	private void click(int button, int mx, int my)
	{
		// 注意：这里不能调用 refreshFrame()。它会清空并按新数据重建 rows，
		// 而行矩形 x/y/w/h 是 drawChapterPanel() 绘制时写进去的，重建后全是 0，
		// 会导致侧栏的左键选中和右键菜单全部命中失败。绘制每帧都会刷新数据，直接用上一帧的矩形即可。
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

		if (detail.viewed != null)
		{
			detail.click(button, mx, my);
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

		// 左下角 20px 条是展开按钮（1.20 ExpandChaptersButton），鼠标移上去就会展开；点击直接展开并保持
		if (button == 0 && chapterSlide <= 0 && mx >= 0 && mx < SIDE && my >= 1 && my < ph - 1)
		{
			chapterPinned = true;
			return;
		}

		// 章节面板
		if (chapterSlide > 0)
		{
			int width = chapterPanelWidth();
			int panelX = 0;

			if (mx >= panelX && mx < panelX + width)
			{
				// 命中区和绘制位置保持一致：标题行右侧 12x12 图钉 / 新建
				int pinX = panelX + width - 14;

				if (button == 0 && inRect(mx, my, pinX, 4, 12, 12))
				{
					chapterPinned = !chapterPinned;
					return;
				}

				if (button == 0 && canEdit() && inRect(mx, my, pinX - 16, 4, 12, 12))
				{
					addChapter();
					return;
				}

				for (Row row : rows)
				{
					if (row.h > 0 && inRect(mx, my, row.x, row.y, row.w, row.h))
					{
						if (button == 0)
						{
							// 点右侧状态图标 = 删除入口（仅编辑模式，仍会先弹确认菜单）
							if (canEdit() && mx >= row.x + row.w - 12)
							{
								openDeleteMenu(row.chapter, mx, my);
							}
							// 点左侧箭头只折叠/展开章节组，点其它位置选中该章节
							else if (row.hasChildren && mx < row.x + 2 + row.depth * 7 + 9)
							{
								toggleGroup(row.chapter);
							}
							else
							{
								selectChapter(row.chapter);
							}
						}
						else if (button == 1 && canEdit())
						{
							openChapterMenu(row.chapter, mx, my);
						}

						return;
					}
				}

				return;
			}
		}

		// 画布
		Quest clicked = questAt(mx, my);

		// 多选移动：左键放下整组对象
		if (movingObjects && button == 0 && !selected.isEmpty())
		{
			Chapter chapter = selectedChapter();

			if (chapter != null)
			{
				double[] pos = canvasToQuest(mx, my);
				double minX = Double.POSITIVE_INFINITY;
				double minY = Double.POSITIVE_INFINITY;

				for (Movable movable : selected)
				{
					minX = Math.min(minX, movable.getX());
					minY = Math.min(minY, movable.getY());
				}

				for (Movable movable : selected)
				{
					movable.move(chapter, pos[0] + movable.getX() - minX, pos[1] + movable.getY() - minY);
				}
			}

			movingObjects = false;
			selected.clear();
			return;
		}

		if (clicked != null)
		{
			if (button == 0)
			{
				if (isCtrlDown() && canEdit())
				{
					toggleSelected(clicked);
					return;
				}

				// 原版：先尝试任务自定义点击，失败才打开详情
				if (clicked.customClick.isEmpty() || !handleClick(clicked.customClick))
				{
					detail.viewed = clicked;
				}

				return;
			}

			if (button == 2 && canEdit())
			{
				if (!selected.contains(clicked))
				{
					toggleSelected(clicked);
				}

				movingObjects = true;
				return;
			}

			if (button == 1)
			{
				if (!canEdit())
				{
					// 非编辑模式：原版右键就是打开任务详情
					detail.viewed = clicked;
				}
				else if (selected.isEmpty())
				{
					openQuestMenu(clicked, mx, my);
				}
				else
				{
					openSelectionMenu(clicked, mx, my);
				}

				return;
			}
		}

		// 章节图片（任务节点在上层，所以放在节点判定之后）
		if (clicked == null && inCanvas(mx, my))
		{
			ChapterImage image = QuestTreeCanvas.imageAt(this, mx, my);

			if (image != null)
			{
				if (button == 2 && canEdit())
				{
					if (!selected.contains(image))
					{
						toggleSelected(image);
					}

					movingObjects = true;
					return;
				}

				if (button == 0)
				{
					if (isCtrlDown() && canEdit())
					{
						toggleSelected(image);
						return;
					}

					if (!image.click.isEmpty() && handleClick(image.click))
					{
						return;
					}
				}

				if (button == 1 && canEdit())
				{
					openImageMenu(image, mx, my);
					return;
				}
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

	private void scroll(UpOrDown direction, int mx, int my)
	{
		refreshFrame();
		int amount = direction.isUp() ? 1 : -1;

		if (picker != null)
		{
			picker.scroll -= amount * 24D;
			return;
		}

		if (menu != null)
		{
			return;
		}

		if (detail.viewed != null)
		{
			// 详情面板是模态的：滚轮只用来滚动描述文字
			if (detail.contains(mx, my))
			{
				detail.scroll -= amount * 2;
			}

			return;
		}

		if (chapterSlide > 0 && mx >= 0 && mx < chapterPanelWidth() && my >= 1 && my < ph - 1)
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

		if (inRect(mx, my, p.x + p.w - 14, p.y + 4, 10, 10) || inRect(mx, my, p.x + p.w - 58, p.y + p.h - 17, 54, 13))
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

	/** 依赖/被依赖列表，点条目直接跳到对应任务。 */
	void openDependencyList(Quest quest, boolean dependencies)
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

		openMenu(detail.x + detail.w / 2, detail.y + 50, items);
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

			detail.viewed = target;
			centerOn(target);
		}));
	}

	// ------------------------------------------------------------------ 多选编辑

	/** 原版 Widget.handleClick(String)：按第一个冒号拆成 scheme:path。 */
	private boolean handleClick(String click)
	{
		int index = click.indexOf(':');

		if (index == -1)
		{
			return handleClick("", click);
		}

		return handleClick(click.substring(0, index), click.substring(index + 1));
	}

	/** 原版 GuiBase.handleClick + GuiQuestTree.handleClick 的链接处理（#任务ID / http / command / guide 等）。 */
	boolean handleClick(String scheme, String path)
	{
		switch (scheme)
		{
			case "":
			case "#":
				if (!ClientQuestFile.exists())
				{
					return false;
				}

				if (path.startsWith("#"))
				{
					path = path.substring(1);
				}

				QuestObjectBase object = ClientQuestFile.INSTANCE.get(ClientQuestFile.INSTANCE.getID(path));

				if (object == null)
				{
					return false;
				}

				openObject(object);
				return true;
			case "http":
			case "https":
			{
				try
				{
					final URI uri = new URI(scheme + ':' + path);

					if (Minecraft.getMinecraft().gameSettings.chatLinksPrompt)
					{
						final GuiScreen currentScreen = Minecraft.getMinecraft().currentScreen;

						Minecraft.getMinecraft().displayGuiScreen(new GuiConfirmOpenLink((result, id) ->
						{
							if (result)
							{
								try
								{
									NetUtils.openURI(uri);
								}
								catch (Exception ex)
								{
									ex.printStackTrace();
								}
							}

							Minecraft.getMinecraft().displayGuiScreen(currentScreen);
						}, scheme + ':' + path, 0, false));
					}
					else
					{
						NetUtils.openURI(uri);
					}

					return true;
				}
				catch (Exception ex)
				{
					ex.printStackTrace();
					return false;
				}
			}
			case "file":
			{
				try
				{
					NetUtils.openURI(new URI("file:" + path));
					return true;
				}
				catch (Exception ex)
				{
					ex.printStackTrace();
					return false;
				}
			}
			case "command":
				ClientUtils.execClientCommand(path, false);
				return true;
			case "custom":
				return new CustomClickEvent(new ResourceLocation(path)).post();
			default:
				return new CustomClickEvent(new ResourceLocation(scheme, path)).post();
		}
	}

	private void openObject(QuestObjectBase object)
	{
		if (object instanceof Chapter)
		{
			selectChapter((Chapter) object);
		}
		else if (object instanceof Quest)
		{
			Quest quest = (Quest) object;

			if (quest.chapter != null)
			{
				lastChapterId = quest.chapter.id;
			}

			detail.viewed = quest;
			centerOn(quest);
		}
		else if (object instanceof Task)
		{
			Quest quest = ((Task) object).quest;

			if (quest != null)
			{
				openObject(quest);
			}
		}
		else if (object instanceof Reward)
		{
			Quest quest = ((Reward) object).quest;

			if (quest != null)
			{
				openObject(quest);
			}
		}
	}

	private void toggleSelected(Movable movable)
	{
		if (!selected.remove(movable))
		{
			selected.add(movable);
		}
	}

	private static boolean isCtrlDown()
	{
		return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
	}

	/** 和原版一致：编辑依赖后校验环路，失败就回滚并提示。 */
	private void editDependency(Quest quest, QuestObject object, boolean add)
	{
		List<QuestObject> prev = new ArrayList<>(quest.dependencies);

		if (add != quest.hasDependency(object))
		{
			if (add)
			{
				quest.dependencies.add(object);
			}
			else
			{
				quest.dependencies.remove(object);
			}
		}

		if (quest.verifyDependencies(false))
		{
			new MessageEditObject(quest).sendToServer();
		}
		else
		{
			quest.dependencies.clear();
			quest.dependencies.addAll(prev);
			notifyPlayer(I18n.format("ftbquests.gui.looping_dependencies"));
		}
	}

	private void editDependencySelected(Quest quest, boolean add, boolean reverse)
	{
		for (Movable movable : new ArrayList<>(selected))
		{
			if (movable instanceof Quest)
			{
				Quest q = (Quest) movable;
				editDependency(reverse ? q : quest, reverse ? quest : q, add);
			}
		}
	}

	private void openSelectionMenu(Quest quest, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();

		if (!selected.contains(quest))
		{
			items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.gui.add_dependencies"), () -> editDependencySelected(quest, true, false)));
			items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("ftbquests.gui.remove_dependencies"), () -> editDependencySelected(quest, false, false)));
			items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.gui.add_dependencies_self"), () -> editDependencySelected(quest, true, true)));
			items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("ftbquests.gui.remove_dependencies_self"), () -> editDependencySelected(quest, false, true)));
			items.add(MenuItem.separator());
			items.add(new MenuItem(ThemeProperties.MOVE_UP_ICON.get(), I18n.format("gui.move"), () -> movingObjects = true));
		}
		else
		{
			items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.gui.add_reward_all"), () -> openRewardAllMenu(x, y)));
			items.add(new MenuItem(ThemeProperties.MOVE_UP_ICON.get(), I18n.format("ftbquests.gui.move_to_chapter"), () -> openMoveToChapterMenu(x, y)));
			items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> openDeleteSelectedMenu(x, y)));
			items.add(MenuItem.separator());
			items.add(new MenuItem(ThemeProperties.MOVE_UP_ICON.get(), I18n.format("gui.move"), () -> movingObjects = true));
		}

		openMenu(x, y, items);
	}

	/** 把选中的对象移动到另一个章节（原版 move_to_chapter 子菜单）。 */
	private void openMoveToChapterMenu(int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		Chapter current = selectedChapter();

		if (ClientQuestFile.exists())
		{
			for (Chapter chapter : ClientQuestFile.INSTANCE.chapters)
			{
				if (chapter == null || chapter.invalid)
				{
					continue;
				}

				items.add(new MenuItem(chapter.getIcon(), chapter.getTitle(), () -> moveSelectedTo(chapter), chapter != current));
			}
		}

		if (items.isEmpty())
		{
			items.add(MenuItem.label(I18n.format("ftbquests.chapter")));
		}

		openMenu(x, y, items);
	}

	private void moveSelectedTo(Chapter target)
	{
		for (Movable movable : new ArrayList<>(selected))
		{
			movable.move(target, movable.getX(), movable.getY());
		}

		selected.clear();
	}

	/** 批量添加奖励：先选奖励类型，再在创建界面配好一份，复制到所有选中任务。 */
	private void openRewardAllMenu(int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();

		if (RewardType.getRegistry() != null)
		{
			for (RewardType type : RewardType.getRegistry().getValuesCollection())
			{
				items.add(new MenuItem(type.getIcon(), type.getDisplayName(), () -> createRewardAll(type)));
			}
		}

		if (items.isEmpty())
		{
			items.add(MenuItem.label(I18n.format("ftbquests.reward")));
		}

		openMenu(x, y, items);
	}

	private void createRewardAll(RewardType type)
	{
		List<Quest> quests = new ArrayList<>();

		for (Movable movable : selected)
		{
			if (movable instanceof Quest)
			{
				quests.add((Quest) movable);
			}
		}

		if (quests.isEmpty())
		{
			return;
		}

		type.getGuiProvider().openCreationGui(TREE_GUI, quests.get(0), reward ->
		{
			NBTTagCompound nbt = new NBTTagCompound();
			reward.writeData(nbt);

			for (Quest quest : quests)
			{
				Reward r = type.provider.create(quest);
				r.readData(nbt);
				NBTTagCompound extra = new NBTTagCompound();
				extra.setString("type", type.getTypeForNBT());
				new MessageCreateObject(r, extra).sendToServer();
			}

			notifyPlayer(I18n.format("ftbquests.gui.create_sent"));
		});
	}

	private void openDeleteSelectedMenu(int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(MenuItem.label(I18n.format("delete_item", I18n.format("ftbquests.quests") + " [" + selected.size() + "]")));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () ->
		{
			for (Movable movable : new ArrayList<>(selected))
			{
				if (movable instanceof Quest)
				{
					ClientQuestFile.INSTANCE.deleteObject(((Quest) movable).id);
				}
			}

			selected.clear();
		}));
		items.add(new MenuItem(ThemeProperties.CLOSE_ICON.get(), I18n.format("gui.cancel"), null));
		openMenu(x, y, items);
	}

	// ------------------------------------------------------------------ 编辑操作

	private void openCanvasMenu(int x, int y)
	{
		double[] pos = canvasToQuest(x, y);
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.task"), () -> openTypePicker(null, pos, false)));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.chapter.image"), () -> createChapterImage(pos)));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.chapter"), this::addChapter));
		items.add(MenuItem.separator());
		items.add(new MenuItem(ThemeProperties.SETTINGS_ICON.get(), I18n.format("ftbquests.gui.edit_file"), () -> ClientQuestFile.INSTANCE.onEditButtonClicked()));
		openMenu(x, y, items);
	}

	private void createChapterImage(double[] pos)
	{
		Chapter chapter = selectedChapter();

		if (chapter == null)
		{
			return;
		}

		ChapterImage image = new ChapterImage(chapter);
		image.x = pos[0];
		image.y = pos[1];
		chapter.images.add(image);
		new MessageEditObject(chapter).sendToServer();
	}

	private void openQuestMenu(Quest quest, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.MOVE_UP_ICON.get(), I18n.format("gui.move"), () -> movingQuest = quest));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.task"), () -> openTypePicker(quest, null, false)));
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.reward"), () -> openTypePicker(quest, null, true)));
		items.add(new MenuItem(GuiIcons.INFO, I18n.format("ftbquests.gui.edit_text"), () -> TextEditorFrame.open(quest)));

		if (!quest.guidePage.isEmpty())
		{
			items.add(new MenuItem(GuiIcons.INFO, I18n.format("ftbquests.gui.open_in_guide"), () -> handleClick("guide", quest.guidePage)));
		}

		items.add(MenuItem.separator());
		addObjectMenuItems(items, quest, x, y);
		openMenu(x, y, items);
	}

	private void openChapterMenu(Chapter chapter, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.MOVE_UP_ICON.get(), I18n.format("gui.move"), () -> new MessageMoveChapter(chapter.id, true).sendToServer(), chapter.getIndex() > 0));
		items.add(new MenuItem(ThemeProperties.MOVE_DOWN_ICON.get(), I18n.format("gui.move"), () -> new MessageMoveChapter(chapter.id, false).sendToServer(), chapter.getIndex() < ClientQuestFile.INSTANCE.chapters.size() - 1));
		items.add(MenuItem.separator());

		if (canEdit())
		{
			// 章节组：1.12.2 的“组”就是父章节，子章节的 group 字段指向它（Chapter.group，原版存档字段）
			items.add(new MenuItem(ThemeProperties.EDIT_ICON.get(), I18n.format("ftbquests.gui.move_to_group"), () -> openChapterGroupMenu(chapter, x, y)));

			if (chapter.hasGroup())
			{
				items.add(new MenuItem(ThemeProperties.CLOSE_ICON.get(), I18n.format("ftbquests.gui.remove_from_group"), () -> setChapterGroup(chapter, null)));
			}

			if (chapter.hasChildren())
			{
				items.add(new MenuItem(ThemeProperties.CLOSE_ICON.get(), I18n.format("ftbquests.gui.ungroup"), () -> ungroupChapter(chapter)));
			}

			items.add(MenuItem.separator());
		}

		addObjectMenuItems(items, chapter, x, y);
		openMenu(x, y, items);
	}

	/** 选择要移入的分组（只在编辑模式下可用） */
	private void openChapterGroupMenu(Chapter chapter, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(MenuItem.label(I18n.format("ftbquests.gui.move_to_group")));
		items.add(new MenuItem(ThemeProperties.CLOSE_ICON.get(), I18n.format("ftbquests.gui.group_none"), () -> setChapterGroup(chapter, null)));

		for (Chapter candidate : ClientQuestFile.INSTANCE.chapters)
		{
			// 候选项只取顶层章节，且不能是自己或自己的上级（避免形成环）
			if (candidate != null && !candidate.invalid && !candidate.hasGroup() && !isGroupChainOf(chapter, candidate))
			{
				items.add(new MenuItem(candidate.getIcon(), trim(candidate.getTitle(), 28), () -> setChapterGroup(chapter, candidate)));
			}
		}

		openMenu(x, y, items);
	}

	/** 把章节移入/移出分组：group 字段就在 Chapter 的 NBT 里，整章回写即可由服务端解析 */
	private void setChapterGroup(Chapter chapter, @Nullable Chapter group)
	{
		if (chapter.group == group)
		{
			return;
		}

		chapter.group = group;

		if (group != null)
		{
			expandedGroups.add(group.id);
		}

		expandAncestors(chapter);
		new MessageEditObject(chapter).sendToServer();
		refreshFrame();
	}

	/** 解散分组：子章节全部移回顶层，分组章节本身保留 */
	private void ungroupChapter(Chapter chapter)
	{
		for (Chapter child : new ArrayList<>(chapter.getChildren()))
		{
			setChapterGroup(child, null);
		}

		expandedGroups.remove(chapter.id);
		refreshFrame();
	}

	/** candidate 是否是 chapter 自己或它的上级（用来排除会造成循环的分组） */
	private static boolean isGroupChainOf(Chapter chapter, Chapter candidate)
	{
		for (Chapter c = chapter; c != null && !c.invalid; c = c.group)
		{
			if (c == candidate)
			{
				return true;
			}
		}

		return false;
	}

	void openTaskMenu(Task task, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem(ThemeProperties.ADD_ICON.get(), I18n.format("ftbquests.reward"), () -> openTypePicker(task.quest, null, true)));
		items.add(MenuItem.separator());
		addObjectMenuItems(items, task, x, y);
		openMenu(x, y, items);
	}

	void openRewardMenu(Reward reward, int x, int y)
	{
		List<MenuItem> items = new ArrayList<>();
		addObjectMenuItems(items, reward, x, y);
		openMenu(x, y, items);
	}

	/**
	 * 原版 GuiQuestTree.addObjectMenuItems 的完整实现：
	 * 可迭代配置项（含当前值提示）→ 编辑 → 奖励表 → 删除(二次确认) → 重置进度 → 立即完成 → 复制ID。
	 */
	private void addObjectMenuItems(List<MenuItem> items, QuestObjectBase object, int x, int y)
	{
		ConfigGroup group = ConfigGroup.newGroup(FTBQuests.MOD_ID);
		ConfigGroup g = object.createSubGroup(group);
		object.getConfig(g);

		List<MenuItem> configItems = new ArrayList<>();

		for (ConfigValueInstance inst : g.getValues())
		{
			if (!(inst.getValue() instanceof IIteratingConfig))
			{
				continue;
			}

			String name = inst.getDisplayName().getFormattedText();

			if (!inst.getCanEdit())
			{
				name = TextFormatting.GRAY + name;
			}

			MenuItem item = new MenuItem(inst.getIcon(), name, () -> inst.getValue().onClicked(TREE_GUI, inst, MouseButton.LEFT, () -> new MessageEditObject(object).sendToServer()));
			item.info = inst.getValue().getStringForGUI().getFormattedText();
			configItems.add(item);
		}

		if (!configItems.isEmpty())
		{
			configItems.sort(Comparator.comparing(item -> StringUtils.unformatted(item.label)));
			items.addAll(configItems);
			items.add(MenuItem.separator());
		}

		items.add(new MenuItem(ThemeProperties.EDIT_ICON.get(), I18n.format("selectServer.edit"), object::onEditButtonClicked));

		if (object instanceof RandomReward && !QuestObjectBase.isNull(((RandomReward) object).getTable()))
		{
			items.add(new MenuItem(ThemeProperties.EDIT_ICON.get(), I18n.format("ftbquests.reward_table.edit"), () -> ((RandomReward) object).getTable().onEditButtonClicked()));
		}

		items.add(new MenuItem(ThemeProperties.DELETE_ICON.get(), I18n.format("selectServer.delete"), () -> openDeleteMenu(object, x, y)));
		items.add(new MenuItem(ThemeProperties.RELOAD_ICON.get(), I18n.format("ftbquests.gui.reset_progress"), () -> sendChangeProgress(object, ChangeProgress.RESET)));

		if (object instanceof QuestObject)
		{
			items.add(new MenuItem(ThemeProperties.CHECK_ICON.get(), I18n.format("ftbquests.gui.complete_instantly"), () -> sendChangeProgress(object, ChangeProgress.COMPLETE)));
		}

		items.add(new MenuItem(ThemeProperties.WIKI_ICON.get(), I18n.format("ftbquests.gui.copy_id"), () -> copyToClipboard(QuestObjectBase.getCodeString(object))));
	}

	private static void copyToClipboard(String text)
	{
		GuiScreen screen = Minecraft.getMinecraft().currentScreen;

		if (screen != null)
		{
			screen.setClipboardString(text);
		}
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

	void openTypePicker(@Nullable Quest target, @Nullable double[] pos, boolean reward)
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

	// ------------------------------------------------------------------ 内部结构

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
			if (button != 0 && button != 1 && button != 2)
			{
				return Interactable.Result.IGNORE;
			}

			screen.syncSize(getContext().getScreen());
			screen.click(button, mouseX(), mouseY());
			return Interactable.Result.ACCEPT;
		}

		@Override
		public boolean onMouseScroll(UpOrDown direction, int amount)
		{
			screen.syncSize(getContext().getScreen());
			screen.scroll(direction, mouseX(), mouseY());
			return true;
		}

		@Override
		public Interactable.Result onKeyPressed(char typedChar, int keyCode)
		{
			return screen.keyPressed(keyCode, typedChar) ? Interactable.Result.ACCEPT : Interactable.Result.IGNORE;
		}
	}
}
