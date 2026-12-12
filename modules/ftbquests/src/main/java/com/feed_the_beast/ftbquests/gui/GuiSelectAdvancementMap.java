package com.feed_the_beast.ftbquests.gui;

import com.feed_the_beast.ftblib.lib.config.ConfigString;
import com.feed_the_beast.ftblib.lib.gui.Button;
import com.feed_the_beast.ftblib.lib.gui.GuiBase;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.GuiIcons;
import com.feed_the_beast.ftblib.lib.gui.IOpenableGui;
import com.feed_the_beast.ftblib.lib.gui.Panel;
import com.feed_the_beast.ftblib.lib.gui.PanelScrollBar;
import com.feed_the_beast.ftblib.lib.gui.ScrollBar;
import com.feed_the_beast.ftblib.lib.gui.SimpleButton;
import com.feed_the_beast.ftblib.lib.gui.SimpleTextButton;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.Widget;
import com.feed_the_beast.ftblib.lib.gui.WidgetLayout;
import com.feed_the_beast.ftblib.lib.gui.misc.GuiEditConfigValue;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.TooltipList;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.net.edit.MessageImportAdvancementTab;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.task.AdvancementTask;
import com.feed_the_beast.ftbquests.quest.task.Task;
import net.minecraft.advancements.FrameType;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

@SideOnly(Side.CLIENT)
public class GuiSelectAdvancementMap extends GuiBase
{
	private static final int TOP_BAR = 22;
	private static final int TAB_WIDTH = 138;
	private static final int SCROLL_BAR_SIZE = 12;
	private static final int MAP_PADDING = 24;
	private static final int DRAG_MARGIN = 96;
	private static final int GRID_SIZE = 36;
	private static final int NODE_SIZE = 26;

	private class PanelTabs extends Panel
	{
		private PanelTabs(Panel panel)
		{
			super(panel);
			setScrollStep(16);
		}

		@Override
		public void addWidgets()
		{
			if (tabs.isEmpty())
			{
				add(new SimpleTextButton(this, I18n.format(AdvancementData.isWaitingForServerEntries() ? "ftbquests.gui.advancement.loading" : "ftbquests.gui.advancement.none"), Icon.EMPTY)
				{
					@Override
					public void onClicked(MouseButton button)
					{
						GuiHelper.playClickSound();
					}
				});
				return;
			}

			for (int i = 0; i < tabs.size(); i++)
			{
				add(new ButtonTab(this, i));
			}
		}

		@Override
		public void alignWidgets()
		{
			for (Widget widget : widgets)
			{
				widget.setSize(width, 16);
			}

			align(WidgetLayout.VERTICAL);
		}
	}

	private class ButtonTab extends SimpleTextButton
	{
		private final int index;

		private ButtonTab(Panel panel, int i)
		{
			super(panel, tabs.get(i).name, tabs.get(i).icon);
			index = i;
		}

		@Override
		public void drawBackground(Theme theme, int x, int y, int w, int h)
		{
			super.drawBackground(theme, x, y, w, h);

			if (index == tabIndex)
			{
				drawBorder(Color4I.LIGHT_BLUE.withAlpha(180), x, y, w, h);
			}
		}

		@Override
		public void addMouseOverText(TooltipList list)
		{
			AdvancementData.TabData tab = tabs.get(index);
			list.add(TextFormatting.YELLOW + tab.name);
			list.add(TextFormatting.GRAY + tab.id);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			GuiHelper.playClickSound();
			setTab(index);
		}
	}

	private class PanelAdvancementMap extends Panel
	{
		private PanelAdvancementMap(Panel panel)
		{
			super(panel);
			setScrollStep(GRID_SIZE);
		}

		@Override
		public void addWidgets()
		{
			AdvancementData.TabData tab = getTab();
			add(new Widget(this).setPosAndSize(0, 0, 1, 1));
			add(new WidgetCanvasEnd(this));

			if (tab != null)
			{
				for (AdvancementData.EntryData data : tab.entries)
				{
					add(new ButtonAdvancementNode(this, data));
				}
			}
		}

		@Override
		public void alignWidgets()
		{
			for (Widget widget : widgets)
			{
				if (widget instanceof ButtonAdvancementNode)
				{
					ButtonAdvancementNode node = (ButtonAdvancementNode) widget;
					widget.setPosAndSize(getNodeX(node.advancementData), getNodeY(node.advancementData), NODE_SIZE, NODE_SIZE);
				}
				else if (widget instanceof WidgetCanvasEnd)
				{
					widget.setPosAndSize(getCanvasWidth(getTab()), getCanvasHeight(getTab()), 1, 1);
				}
			}
		}

		@Override
		public int getContentWidth()
		{
			return getCanvasWidth(getTab()) + 1;
		}

		@Override
		public int getContentHeight()
		{
			return getCanvasHeight(getTab()) + 1;
		}

		@Override
		public void drawOffsetBackground(Theme theme, int x, int y, int w, int h)
		{
			super.drawOffsetBackground(theme, x, y, w, h);
			drawGrid(x, y, getTab());
			drawParentLines(x, y, getTab());
		}

		@Override
		public boolean mousePressed(MouseButton button)
		{
			if ((button.isLeft() || button.isMiddle()) && isMouseOver())
			{
				prevMouseX = getMouseX();
				prevMouseY = getMouseY();
				dragStartX = prevMouseX;
				dragStartY = prevMouseY;
				grabbed = button.isMiddle() ? 2 : 1;
				dragged = false;
				pressedNode = button.isLeft() ? getMouseOverNode() : null;
				return true;
			}

			return super.mousePressed(button);
		}

		@Override
		public void mouseReleased(MouseButton button)
		{
			super.mouseReleased(button);

			if ((button.isLeft() && grabbed == 1) || (button.isMiddle() && grabbed == 2))
			{
				if (!dragged && pressedNode != null && pressedNode.isMouseOver())
				{
					selectAdvancement(pressedNode.advancementData.id);
				}

				grabbed = 0;
				pressedNode = null;
			}
		}

		@Override
		public boolean scrollPanel(int scroll)
		{
			if (!isMouseOver())
			{
				return false;
			}

			double amount = -scroll * GRID_SIZE;
			return Widget.isShiftKeyDown() ? movePanelScroll(amount, 0D) : movePanelScroll(0D, amount);
		}

		@Nullable
		private ButtonAdvancementNode getMouseOverNode()
		{
			for (Widget widget : widgets)
			{
				if (widget instanceof ButtonAdvancementNode && widget.isMouseOver())
				{
					return (ButtonAdvancementNode) widget;
				}
			}

			return null;
		}
	}

	private class WidgetCanvasEnd extends Widget
	{
		private WidgetCanvasEnd(Panel panel)
		{
			super(panel);
		}
	}

	private class ButtonAdvancementNode extends Button
	{
		private final AdvancementData.EntryData advancementData;

		private ButtonAdvancementNode(Panel panel, AdvancementData.EntryData data)
		{
			super(panel, data.name, data.icon);
			advancementData = data;
		}

		@Override
		public void addMouseOverText(TooltipList list)
		{
			list.add(getFrameColor() + advancementData.name);
			list.add(TextFormatting.GRAY + I18n.format("ftbquests.task.ftbquests.advancement") + ": " + TextFormatting.DARK_GRAY + advancementData.id);

			if (!advancementData.description.isEmpty())
			{
				list.add(TextFormatting.DARK_GRAY + advancementData.description);
			}

			if (advancementData.done)
			{
				list.add(TextFormatting.GREEN + I18n.format("ftbquests.gui.advancement.done"));
			}
			else if (advancementData.started)
			{
				list.add(TextFormatting.AQUA + I18n.format("ftbquests.gui.advancement.in_progress") + (advancementData.progressText.isEmpty() ? "" : ": " + advancementData.progressText));
			}

			if (advancementData.hidden)
			{
				list.add(TextFormatting.DARK_GRAY + I18n.format("ftbquests.gui.advancement.hidden"));
			}
		}

		@Override
		public void drawBackground(Theme theme, int x, int y, int w, int h)
		{
			Color4I.BLACK.withAlpha(150).draw(x, y, w, h);
			getFrameBackground().draw(x + 1, y + 1, w - 2, h - 2);

			if (advancementData.id.equals(selectedAdvancement))
			{
				drawBorder(Color4I.LIGHT_BLUE.withAlpha(230), x, y, w, h);
			}
			else if (advancementData.done)
			{
				drawBorder(Color4I.LIGHT_GREEN.withAlpha(190), x, y, w, h);
			}
			else if (advancementData.started)
			{
				drawBorder(Color4I.LIGHT_BLUE.withAlpha(150), x, y, w, h);
			}
			else if (isMouseOver())
			{
				drawBorder(Color4I.WHITE.withAlpha(150), x, y, w, h);
			}
			else
			{
				drawBorder(Color4I.GRAY.withAlpha(90), x, y, w, h);
			}
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			drawBackground(theme, x, y, w, h);
			GuiHelper.setupDrawing();
			advancementData.icon.draw(x + 5, y + 5, 16, 16);
			GuiHelper.setupDrawing();

			if (advancementData.done)
			{
				GuiIcons.ACCEPT.draw(x + w - 8, y + h - 8, 7, 7);
			}
		}

		@Override
		public void onClicked(MouseButton button)
		{
			selectAdvancement(advancementData.id);
		}

		private TextFormatting getFrameColor()
		{
			return advancementData.frame.getFormat();
		}

		private Color4I getFrameBackground()
		{
			FrameType frame = advancementData.frame;

			if (frame == FrameType.CHALLENGE)
			{
				return Color4I.rgb(82, 48, 110).withAlpha(190);
			}
			else if (frame == FrameType.GOAL)
			{
				return Color4I.rgb(92, 76, 40).withAlpha(190);
			}

			return Color4I.DARK_GRAY.withAlpha(185);
		}
	}

	private class ButtonManualEntry extends SimpleButton
	{
		private ButtonManualEntry(Panel panel)
		{
			super(panel, I18n.format("ftbquests.gui.advancement.manual"), GuiIcons.SETTINGS, (widget, button) -> openManualEntry());
		}
	}

	private final IOpenableGui callbackGui;
	@Nullable
	private final Quest quest;
	@Nullable
	private final Consumer<Task> taskCallback;
	private final Consumer<String> advancementCallback;
	private List<AdvancementData.TabData> tabs;
	private final PanelTabs tabPanel;
	private final PanelAdvancementMap advancementPanel;
	private final PanelScrollBar tabScrollBar;
	private final PanelScrollBar verticalScrollBar;
	private final PanelScrollBar horizontalScrollBar;
	private final Button buttonBack;
	@Nullable
	private final Button buttonManual;
	@Nullable
	private final Button buttonImport;
	private String selectedAdvancement;
	private int tabIndex;
	private int prevMouseX;
	private int prevMouseY;
	private int dragStartX;
	private int dragStartY;
	private int grabbed;
	private boolean dragged;
	private long serverEntriesVersion;
	@Nullable
	private ButtonAdvancementNode pressedNode;

	public GuiSelectAdvancementMap(IOpenableGui gui, Quest q, Consumer<Task> cb)
	{
		this(gui, q, cb, advancement -> {
			AdvancementTask task = new AdvancementTask(q);
			task.advancement = advancement;
			cb.accept(task);
		}, "");
	}

	public GuiSelectAdvancementMap(IOpenableGui gui, Consumer<String> cb, @Nullable String selected)
	{
		this(gui, null, null, cb, selected);
	}

	private GuiSelectAdvancementMap(IOpenableGui gui, @Nullable Quest q, @Nullable Consumer<Task> tcb, Consumer<String> acb, @Nullable String selected)
	{
		callbackGui = gui;
		quest = q;
		taskCallback = tcb;
		advancementCallback = acb;
		selectedAdvancement = selected == null ? "" : selected.trim();
		boolean requestServerEntries = AdvancementData.beginServerEntriesRequest();
		tabs = AdvancementData.collectTabs();
		tabIndex = tabs.isEmpty() ? 0 : AdvancementData.findTabIndex(tabs, selectedAdvancement);
		serverEntriesVersion = AdvancementData.getServerEntriesVersion();
		tabPanel = new PanelTabs(this);
		advancementPanel = new PanelAdvancementMap(this);
		tabScrollBar = new PanelScrollBar(this, tabPanel);
		verticalScrollBar = new PanelScrollBar(this, advancementPanel);
		horizontalScrollBar = new PanelScrollBar(this, ScrollBar.Plane.HORIZONTAL, advancementPanel);
		tabScrollBar.setCanAlwaysScroll(true);
		verticalScrollBar.setCanAlwaysScroll(true);
		horizontalScrollBar.setCanAlwaysScroll(true);
		tabScrollBar.setScrollStep(16);
		verticalScrollBar.setScrollStep(GRID_SIZE);
		horizontalScrollBar.setScrollStep(GRID_SIZE);
		buttonBack = new SimpleButton(this, I18n.format("gui.back"), GuiIcons.BACK, (widget, button) -> callbackGui.openGui());
		buttonManual = quest == null ? null : new ButtonManualEntry(this);
		buttonImport = ClientQuestFile.exists() && ClientQuestFile.INSTANCE.canEdit() ? new SimpleButton(this, I18n.format("ftbquests.gui.import_to_ftbq"), GuiIcons.ADD, (widget, button) -> confirmImportCurrentTab()) : null;

		if (requestServerEntries)
		{
			AdvancementData.sendServerEntriesRequest();
		}
	}

	@Override
	public boolean onInit()
	{
		return setFullscreen();
	}

	@Override
	public void addWidgets()
	{
		add(buttonBack);

		if (buttonManual != null)
		{
			add(buttonManual);
		}

		if (buttonImport != null)
		{
			add(buttonImport);
		}

		add(tabPanel);
		add(tabScrollBar);
		add(advancementPanel);
		add(verticalScrollBar);
		add(horizontalScrollBar);
	}

	@Override
	public void alignWidgets()
	{
		buttonBack.setPosAndSize(2, 3, 18, 16);

		if (buttonManual != null)
		{
			buttonManual.setPosAndSize(22, 3, 132, 16);
		}

		if (buttonImport != null)
		{
			buttonImport.setPosAndSize(buttonManual == null ? 22 : 156, 3, 104, 16);
		}

		tabPanel.setPosAndSize(2, TOP_BAR, TAB_WIDTH - SCROLL_BAR_SIZE - 2, height - TOP_BAR - 2);
		tabPanel.alignWidgets();
		tabScrollBar.setPosAndSize(TAB_WIDTH - SCROLL_BAR_SIZE, TOP_BAR, SCROLL_BAR_SIZE, height - TOP_BAR - 2);
		advancementPanel.setPosAndSize(TAB_WIDTH + 2, TOP_BAR, width - TAB_WIDTH - SCROLL_BAR_SIZE - 4, height - TOP_BAR - SCROLL_BAR_SIZE - 2);
		advancementPanel.alignWidgets();
		verticalScrollBar.setPosAndSize(width - SCROLL_BAR_SIZE, TOP_BAR, SCROLL_BAR_SIZE, height - TOP_BAR - SCROLL_BAR_SIZE - 2);
		horizontalScrollBar.setPosAndSize(TAB_WIDTH + 2, height - SCROLL_BAR_SIZE, width - TAB_WIDTH - SCROLL_BAR_SIZE - 4, SCROLL_BAR_SIZE);
	}

	@Override
	public void onPostInit()
	{
		centerSelectedAdvancement();
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		if (serverEntriesVersion != AdvancementData.getServerEntriesVersion())
		{
			reloadAdvancements();
		}

		super.drawBackground(theme, x, y, w, h);
		Color4I.BLACK.withAlpha(90).draw(x, y, w, TOP_BAR);

		String title = I18n.format("ftbquests.gui.select_advancement_map");
		theme.drawString(title, x + (w - theme.getStringWidth(title)) / 2, y + 7, 2);

		updateDraggedMap();
	}

	@Override
	public Theme getTheme()
	{
		return FTBQuestsTheme.INSTANCE;
	}

	public void reloadAdvancements()
	{
		tabs = AdvancementData.collectTabs();
		tabIndex = tabs.isEmpty() ? 0 : AdvancementData.findTabIndex(tabs, selectedAdvancement);
		serverEntriesVersion = AdvancementData.getServerEntriesVersion();
		grabbed = 0;
		pressedNode = null;
		tabPanel.refreshWidgets();
		advancementPanel.setScrollX(0D);
		advancementPanel.setScrollY(0D);
		advancementPanel.refreshWidgets();
		alignWidgets();
		centerSelectedAdvancement();
	}

	private void setTab(int index)
	{
		if (index < 0 || index >= tabs.size() || index == tabIndex)
		{
			return;
		}

		tabIndex = index;
		grabbed = 0;
		pressedNode = null;
		advancementPanel.setScrollX(0D);
		advancementPanel.setScrollY(0D);
		advancementPanel.refreshWidgets();
		tabPanel.refreshWidgets();
		alignWidgets();
		centerSelectedAdvancement();
	}

	@Nullable
	private AdvancementData.TabData getTab()
	{
		return tabs.isEmpty() ? null : tabs.get(tabIndex);
	}

	private void selectAdvancement(String id)
	{
		GuiHelper.playClickSound();
		selectedAdvancement = id;
		callbackGui.openGui();
		advancementCallback.accept(id);
	}

	private void openManualEntry()
	{
		if (quest == null || taskCallback == null)
		{
			return;
		}

		GuiHelper.playClickSound();

		new GuiEditConfigValue("advancement", new ConfigString(selectedAdvancement), (value, set) -> {
			callbackGui.openGui();

			if (set)
			{
				String id = value.getString().trim();

				if (!id.isEmpty())
				{
					AdvancementTask task = new AdvancementTask(quest);
					task.advancement = id;
					taskCallback.accept(task);
				}
			}
		}).openGui();
	}

	private void confirmImportCurrentTab()
	{
		AdvancementData.TabData tab = getTab();

		if (tab == null || tab.entries.isEmpty())
		{
			return;
		}

		GuiHelper.playClickSound();
		openYesNo(I18n.format("ftbquests.gui.import_to_ftbq"), I18n.format("ftbquests.gui.import_to_ftbq.confirm_advancement", tab.name, tab.entries.size()), () -> new MessageImportAdvancementTab(tab.id, tab.name).sendToServer());
	}

	private void updateDraggedMap()
	{
		if (grabbed == 0)
		{
			return;
		}

		int mx = getMouseX();
		int my = getMouseY();

		if (!dragged && (Math.abs(mx - dragStartX) > 3 || Math.abs(my - dragStartY) > 3))
		{
			dragged = true;
		}

		if (dragged)
		{
			scrollPanelByDrag(advancementPanel, prevMouseX - mx, prevMouseY - my);
		}

		prevMouseX = mx;
		prevMouseY = my;
	}

	private void centerSelectedAdvancement()
	{
		if (selectedAdvancement.isEmpty())
		{
			centerAdvancementPanel();
			return;
		}

		AdvancementData.TabData tab = getTab();

		if (tab == null)
		{
			centerAdvancementPanel();
			return;
		}

		for (AdvancementData.EntryData data : tab.entries)
		{
			if (data.id.equals(selectedAdvancement))
			{
				advancementPanel.setScrollX(clampScroll(getNodeX(data) + NODE_SIZE / 2D - advancementPanel.width / 2D, advancementPanel.getContentWidth() - advancementPanel.width));
				advancementPanel.setScrollY(clampScroll(getNodeY(data) + NODE_SIZE / 2D - advancementPanel.height / 2D, advancementPanel.getContentHeight() - advancementPanel.height));
				return;
			}
		}

		centerAdvancementPanel();
	}

	private void centerAdvancementPanel()
	{
		advancementPanel.setScrollX(clampScroll((advancementPanel.getContentWidth() - advancementPanel.width) / 2D, advancementPanel.getContentWidth() - advancementPanel.width));
		advancementPanel.setScrollY(clampScroll((advancementPanel.getContentHeight() - advancementPanel.height) / 2D, advancementPanel.getContentHeight() - advancementPanel.height));
	}

	private double clampScroll(double value, double max)
	{
		if (max <= 0D)
		{
			return 0D;
		}

		return Math.max(0D, Math.min(value, max));
	}

	private void scrollPanelByDrag(Panel panel, double dx, double dy)
	{
		if (panel.getContentWidth() > panel.width)
		{
			panel.setScrollX(clampScroll(panel.getScrollX() + dx, panel.getContentWidth() - panel.width));
		}

		if (panel.getContentHeight() > panel.height)
		{
			panel.setScrollY(clampScroll(panel.getScrollY() + dy, panel.getContentHeight() - panel.height));
		}
	}

	private int getCanvasWidth(@Nullable AdvancementData.TabData tab)
	{
		int viewportWidth = advancementPanel == null ? 1 : advancementPanel.width + DRAG_MARGIN * 2;
		return Math.max(viewportWidth, MAP_PADDING * 2 + getGraphWidth(tab));
	}

	private int getCanvasHeight(@Nullable AdvancementData.TabData tab)
	{
		int viewportHeight = advancementPanel == null ? 1 : advancementPanel.height + DRAG_MARGIN * 2;
		return Math.max(viewportHeight, MAP_PADDING * 2 + getGraphHeight(tab));
	}

	private int getNodeX(AdvancementData.EntryData data)
	{
		return getGraphOffsetX(data.tab) + Math.round((data.x - data.tab.minX) * GRID_SIZE);
	}

	private int getNodeY(AdvancementData.EntryData data)
	{
		return getGraphOffsetY(data.tab) + Math.round((data.y - data.tab.minY) * GRID_SIZE);
	}

	private int getGraphWidth(@Nullable AdvancementData.TabData tab)
	{
		return tab == null ? 1 : NODE_SIZE + Math.round(Math.max(1F, tab.maxX - tab.minX + 1F) * GRID_SIZE);
	}

	private int getGraphHeight(@Nullable AdvancementData.TabData tab)
	{
		return tab == null ? 1 : NODE_SIZE + Math.round(Math.max(1F, tab.maxY - tab.minY + 1F) * GRID_SIZE);
	}

	private int getGraphOffsetX(@Nullable AdvancementData.TabData tab)
	{
		return (getCanvasWidth(tab) - getGraphWidth(tab)) / 2;
	}

	private int getGraphOffsetY(@Nullable AdvancementData.TabData tab)
	{
		return (getCanvasHeight(tab) - getGraphHeight(tab)) / 2;
	}

	private void drawGrid(int x, int y, @Nullable AdvancementData.TabData tab)
	{
		if (tab == null)
		{
			return;
		}

		Color4I line = Color4I.WHITE.withAlpha(12);
		int graphX = getGraphOffsetX(tab);
		int graphY = getGraphOffsetY(tab);
		int graphWidth = getGraphWidth(tab);
		int graphHeight = getGraphHeight(tab);

		for (int gx = graphX; gx <= graphX + graphWidth; gx += GRID_SIZE)
		{
			line.draw(x + gx, y + graphY, 1, graphHeight);
		}

		for (int gy = graphY; gy <= graphY + graphHeight; gy += GRID_SIZE)
		{
			line.draw(x + graphX, y + gy, graphWidth, 1);
		}
	}

	private void drawParentLines(int x, int y, @Nullable AdvancementData.TabData tab)
	{
		if (tab == null)
		{
			return;
		}

		Color4I line = Color4I.WHITE.withAlpha(80);

		for (AdvancementData.EntryData data : tab.entries)
		{
			AdvancementData.EntryData parent = AdvancementData.getVisibleParent(tab, data);

			if (parent != null)
			{
				int x1 = x + getNodeX(parent) + NODE_SIZE / 2;
				int y1 = y + getNodeY(parent) + NODE_SIZE / 2;
				int x2 = x + getNodeX(data) + NODE_SIZE / 2;
				int y2 = y + getNodeY(data) + NODE_SIZE / 2;
				drawPath(line, x1, y1, x2, y2);
			}
		}
	}

	private void drawPath(Color4I color, int x1, int y1, int x2, int y2)
	{
		int midX = (x1 + x2) / 2;
		drawLine(color, x1, y1, midX, y1);
		drawLine(color, midX, y1, midX, y2);
		drawLine(color, midX, y2, x2, y2);
	}

	private void drawLine(Color4I color, int x1, int y1, int x2, int y2)
	{
		if (x1 == x2)
		{
			color.draw(x1, Math.min(y1, y2), 1, Math.max(1, Math.abs(y2 - y1)));
		}
		else if (y1 == y2)
		{
			color.draw(Math.min(x1, x2), y1, Math.max(1, Math.abs(x2 - x1)), 1);
		}
	}

	private static void drawBorder(Color4I color, int x, int y, int w, int h)
	{
		color.draw(x, y, w, 1);
		color.draw(x, y + h - 1, w, 1);
		color.draw(x, y, 1, h);
		color.draw(x + w - 1, y, 1, h);
	}
}
