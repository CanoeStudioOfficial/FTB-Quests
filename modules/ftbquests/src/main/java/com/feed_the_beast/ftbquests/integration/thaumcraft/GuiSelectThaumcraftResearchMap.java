package com.feed_the_beast.ftbquests.integration.thaumcraft;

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
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.TooltipList;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.gui.FTBQuestsTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchEntry;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@SideOnly(Side.CLIENT)
public class GuiSelectThaumcraftResearchMap extends GuiBase
{
	private static final int TOP_BAR = 22;
	private static final int CATEGORY_WIDTH = 126;
	private static final int SCROLL_BAR_SIZE = 12;
	private static final int MAP_PADDING = 18;
	private static final int DRAG_MARGIN = 96;
	private static final int GRID_SIZE = 36;
	private static final int NODE_SIZE = 24;

	private class PanelCategories extends Panel
	{
		private PanelCategories(Panel panel)
		{
			super(panel);
			setScrollStep(16);
		}

		@Override
		public void addWidgets()
		{
			for (int i = 0; i < categories.size(); i++)
			{
				add(new ButtonCategory(this, i));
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

	private class ButtonCategory extends SimpleTextButton
	{
		private final int index;

		private ButtonCategory(Panel panel, int i)
		{
			super(panel, categories.get(i).name, getCategoryIcon(categories.get(i)));
			index = i;
		}

		@Override
		public void drawBackground(Theme theme, int x, int y, int w, int h)
		{
			super.drawBackground(theme, x, y, w, h);

			if (index == categoryIndex)
			{
				drawBorder(Color4I.LIGHT_BLUE.withAlpha(180), x, y, w, h);
			}
		}

		@Override
		public void addMouseOverText(TooltipList list)
		{
			ThaumcraftResearchData.CategoryData category = categories.get(index);
			list.add(TextFormatting.YELLOW + category.name);
			list.add(TextFormatting.GRAY + category.key);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			GuiHelper.playClickSound();
			setCategory(index);
		}
	}

	private class PanelResearchMap extends Panel
	{
		private PanelResearchMap(Panel panel)
		{
			super(panel);
			setScrollStep(GRID_SIZE);
		}

		@Override
		public void addWidgets()
		{
			ThaumcraftResearchData.CategoryData category = getCategory();
			add(new Widget(this).setPosAndSize(0, 0, 1, 1));
			add(new WidgetCanvasEnd(this));

			for (ThaumcraftResearchData.EntryData data : category.entries)
			{
				add(new ButtonResearchNode(this, data));
			}
		}

		@Override
		public void alignWidgets()
		{
			for (Widget widget : widgets)
			{
				if (widget instanceof ButtonResearchNode)
				{
					ButtonResearchNode node = (ButtonResearchNode) widget;
					widget.setPosAndSize(getNodeX(node.researchData), getNodeY(node.researchData), NODE_SIZE, NODE_SIZE);
				}
				else if (widget instanceof WidgetCanvasEnd)
				{
					widget.setPosAndSize(getCanvasWidth(getCategory()), getCanvasHeight(getCategory()), 1, 1);
				}
			}
		}

		@Override
		public int getContentWidth()
		{
			return getCanvasWidth(getCategory()) + 1;
		}

		@Override
		public int getContentHeight()
		{
			return getCanvasHeight(getCategory()) + 1;
		}

		@Override
		public void drawOffsetBackground(Theme theme, int x, int y, int w, int h)
		{
			super.drawOffsetBackground(theme, x, y, w, h);
			drawGrid(x, y, getCategory());
			drawParentLines(x, y, getCategory());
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
					selectResearch(pressedNode.researchData.key);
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
		private ButtonResearchNode getMouseOverNode()
		{
			for (Widget widget : widgets)
			{
				if (widget instanceof ButtonResearchNode && widget.isMouseOver())
				{
					return (ButtonResearchNode) widget;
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

	private class ButtonResearchNode extends Button
	{
		private final ThaumcraftResearchData.EntryData researchData;
		private final boolean known;

		private ButtonResearchNode(Panel panel, ThaumcraftResearchData.EntryData data)
		{
			super(panel, data.name, ThaumcraftResearchTask.getResearchIcon(data.entry));
			researchData = data;
			known = knowsResearch(data.entry);
		}

		@Override
		public void addMouseOverText(TooltipList list)
		{
			list.add(TextFormatting.YELLOW + researchData.name);
			list.add(TextFormatting.GRAY + I18n.format("ftbquests.task.ftbquests.thaumcraft_research.research") + ": " + TextFormatting.DARK_GRAY + researchData.key);
			list.add(TextFormatting.GRAY + I18n.format("ftbquests.task.ftbquests.thaumcraft_research.category") + ": " + TextFormatting.DARK_AQUA + researchData.category.name);

			if (known)
			{
				list.add(TextFormatting.GREEN + I18n.format("ftbquests.gui.thaumcraft_research.known"));
			}
		}

		@Override
		public void drawBackground(Theme theme, int x, int y, int w, int h)
		{
			Color4I.BLACK.withAlpha(150).draw(x, y, w, h);
			Color4I.DARK_GRAY.withAlpha(180).draw(x + 1, y + 1, w - 2, h - 2);

			if (researchData.key.equals(selectedResearch))
			{
				drawBorder(Color4I.LIGHT_BLUE.withAlpha(230), x, y, w, h);
			}
			else if (known)
			{
				drawBorder(Color4I.LIGHT_GREEN.withAlpha(180), x, y, w, h);
			}
			else if (isMouseOver())
			{
				drawBorder(Color4I.WHITE.withAlpha(150), x, y, w, h);
			}
			else
			{
				drawBorder(Color4I.GRAY.withAlpha(80), x, y, w, h);
			}
		}

		@Override
		public void draw(Theme theme, int x, int y, int w, int h)
		{
			drawBackground(theme, x, y, w, h);
			GuiHelper.setupDrawing();
			icon.draw(x + 4, y + 4, 16, 16);
			GuiHelper.setupDrawing();

			if (known)
			{
				GuiIcons.ACCEPT.draw(x + w - 8, y + h - 8, 7, 7);
			}
		}

		@Override
		public void onClicked(MouseButton button)
		{
			selectResearch(researchData.key);
		}
	}

	private final IOpenableGui backGui;
	private final IOpenableGui selectedGui;
	@Nullable
	private final IOpenableGui listGui;
	private final Consumer<String> callback;
	private final List<ThaumcraftResearchData.CategoryData> categories;
	private final PanelCategories categoryPanel;
	private final PanelResearchMap researchPanel;
	private final PanelScrollBar categoryScrollBar;
	private final PanelScrollBar verticalScrollBar;
	private final PanelScrollBar horizontalScrollBar;
	private final Button buttonBack;
	private final Button buttonList;
	@Nullable
	private final Button buttonImport;
	private String selectedResearch;
	private int categoryIndex;
	private int prevMouseX;
	private int prevMouseY;
	private int dragStartX;
	private int dragStartY;
	private int grabbed;
	private boolean dragged;
	@Nullable
	private ButtonResearchNode pressedNode;

	public GuiSelectThaumcraftResearchMap(IOpenableGui gui, Consumer<String> cb, @Nullable String selected)
	{
		this(gui, gui, null, cb, selected);
	}

	public GuiSelectThaumcraftResearchMap(IOpenableGui back, IOpenableGui selectedReturn, @Nullable IOpenableGui list, Consumer<String> cb, @Nullable String selected)
	{
		backGui = back;
		selectedGui = selectedReturn;
		listGui = list;
		callback = cb;
		selectedResearch = selected == null ? "" : selected.trim();
		categories = ThaumcraftResearchData.collectCategories();
		categoryIndex = categories.isEmpty() ? 0 : ThaumcraftResearchData.findCategoryIndex(categories, selectedResearch);
		categoryPanel = new PanelCategories(this);
		researchPanel = new PanelResearchMap(this);
		categoryScrollBar = new PanelScrollBar(this, categoryPanel);
		verticalScrollBar = new PanelScrollBar(this, researchPanel);
		horizontalScrollBar = new PanelScrollBar(this, ScrollBar.Plane.HORIZONTAL, researchPanel);
		categoryScrollBar.setCanAlwaysScroll(true);
		verticalScrollBar.setCanAlwaysScroll(true);
		horizontalScrollBar.setCanAlwaysScroll(true);
		categoryScrollBar.setScrollStep(16);
		verticalScrollBar.setScrollStep(GRID_SIZE);
		horizontalScrollBar.setScrollStep(GRID_SIZE);
		buttonBack = new SimpleButton(this, I18n.format("gui.back"), GuiIcons.BACK, (widget, button) -> backGui.openGui());
		buttonList = new SimpleButton(this, I18n.format("ftbquests.gui.thaumcraft_research.list"), GuiIcons.SORT_AZ, (widget, button) -> {
			if (listGui == null)
			{
				new GuiSelectThaumcraftResearch(selectedGui, callback, selectedResearch).openGui();
			}
			else
			{
				listGui.openGui();
			}
		});
		buttonImport = ClientQuestFile.exists() && ClientQuestFile.INSTANCE.canEdit() ? new SimpleButton(this, I18n.format("ftbquests.gui.import_to_ftbq"), GuiIcons.ADD, (widget, button) -> confirmImportCurrentCategory()) : null;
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
		add(buttonList);

		if (buttonImport != null)
		{
			add(buttonImport);
		}

		add(categoryPanel);
		add(categoryScrollBar);
		add(researchPanel);
		add(verticalScrollBar);
		add(horizontalScrollBar);
	}

	@Override
	public void alignWidgets()
	{
		buttonBack.setPosAndSize(2, 3, 18, 16);
		buttonList.setPosAndSize(22, 3, 96, 16);

		if (buttonImport != null)
		{
			buttonImport.setPosAndSize(120, 3, 104, 16);
		}

		categoryPanel.setPosAndSize(2, TOP_BAR, CATEGORY_WIDTH - SCROLL_BAR_SIZE - 2, height - TOP_BAR - 2);
		categoryPanel.alignWidgets();
		categoryScrollBar.setPosAndSize(CATEGORY_WIDTH - SCROLL_BAR_SIZE, TOP_BAR, SCROLL_BAR_SIZE, height - TOP_BAR - 2);
		researchPanel.setPosAndSize(CATEGORY_WIDTH + 2, TOP_BAR, width - CATEGORY_WIDTH - SCROLL_BAR_SIZE - 4, height - TOP_BAR - SCROLL_BAR_SIZE - 2);
		researchPanel.alignWidgets();
		verticalScrollBar.setPosAndSize(width - SCROLL_BAR_SIZE, TOP_BAR, SCROLL_BAR_SIZE, height - TOP_BAR - SCROLL_BAR_SIZE - 2);
		horizontalScrollBar.setPosAndSize(CATEGORY_WIDTH + 2, height - SCROLL_BAR_SIZE, width - CATEGORY_WIDTH - SCROLL_BAR_SIZE - 4, SCROLL_BAR_SIZE);
	}

	@Override
	public void onPostInit()
	{
		centerSelectedResearch();
	}

	@Override
	public void drawBackground(Theme theme, int x, int y, int w, int h)
	{
		super.drawBackground(theme, x, y, w, h);
		Color4I.BLACK.withAlpha(90).draw(x, y, w, TOP_BAR);

		String title = I18n.format("ftbquests.gui.select_thaumcraft_research_map");
		theme.drawString(title, x + (w - theme.getStringWidth(title)) / 2, y + 7, 2);

		updateDraggedMap();
	}

	@Override
	public Theme getTheme()
	{
		return FTBQuestsTheme.INSTANCE;
	}

	private void setCategory(int index)
	{
		if (index < 0 || index >= categories.size() || index == categoryIndex)
		{
			return;
		}

		categoryIndex = index;
		grabbed = 0;
		pressedNode = null;
		researchPanel.setScrollX(0D);
		researchPanel.setScrollY(0D);
		researchPanel.refreshWidgets();
		categoryPanel.refreshWidgets();
		alignWidgets();
		centerSelectedResearch();
	}

	private ThaumcraftResearchData.CategoryData getCategory()
	{
		if (!categories.isEmpty())
		{
			return categories.get(categoryIndex);
		}

		ThaumcraftResearchData.CategoryData category = new ThaumcraftResearchData.CategoryData(null, "", "", 0);
		category.finish();
		return category;
	}

	private void selectResearch(String key)
	{
		GuiHelper.playClickSound();
		selectedResearch = key;
		selectedGui.openGui();
		callback.accept(key);
	}

	private void confirmImportCurrentCategory()
	{
		ThaumcraftResearchData.CategoryData category = getCategory();

		if (category.entries.isEmpty())
		{
			return;
		}

		GuiHelper.playClickSound();
		openYesNo(I18n.format("ftbquests.gui.import_to_ftbq"), I18n.format("ftbquests.gui.import_to_ftbq.confirm_thaumcraft", category.name, category.entries.size()), () -> new MessageImportThaumcraftResearchCategory(category.key, category.name, getResearchTitles(category)).sendToServer());
	}

	private Map<String, String> getResearchTitles(ThaumcraftResearchData.CategoryData category)
	{
		Map<String, String> titles = new HashMap<>();

		for (ThaumcraftResearchData.EntryData entry : category.entries)
		{
			titles.put(entry.key, entry.name);
		}

		return titles;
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
			scrollPanelByDrag(researchPanel, prevMouseX - mx, prevMouseY - my);
		}

		prevMouseX = mx;
		prevMouseY = my;
	}

	private void centerSelectedResearch()
	{
		if (selectedResearch.isEmpty())
		{
			centerResearchPanel();
			return;
		}

		for (ThaumcraftResearchData.EntryData data : getCategory().entries)
		{
			if (data.key.equals(selectedResearch))
			{
				researchPanel.setScrollX(clampScroll(getNodeX(data) + NODE_SIZE / 2D - researchPanel.width / 2D, researchPanel.getContentWidth() - researchPanel.width));
				researchPanel.setScrollY(clampScroll(getNodeY(data) + NODE_SIZE / 2D - researchPanel.height / 2D, researchPanel.getContentHeight() - researchPanel.height));
				return;
			}
		}

		centerResearchPanel();
	}

	private void centerResearchPanel()
	{
		researchPanel.setScrollX(clampScroll((researchPanel.getContentWidth() - researchPanel.width) / 2D, researchPanel.getContentWidth() - researchPanel.width));
		researchPanel.setScrollY(clampScroll((researchPanel.getContentHeight() - researchPanel.height) / 2D, researchPanel.getContentHeight() - researchPanel.height));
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

	private int getCanvasWidth(ThaumcraftResearchData.CategoryData category)
	{
		int viewportWidth = researchPanel == null ? 1 : researchPanel.width + DRAG_MARGIN * 2;
		return Math.max(viewportWidth, MAP_PADDING * 2 + getGraphWidth(category));
	}

	private int getCanvasHeight(ThaumcraftResearchData.CategoryData category)
	{
		int viewportHeight = researchPanel == null ? 1 : researchPanel.height + DRAG_MARGIN * 2;
		return Math.max(viewportHeight, MAP_PADDING * 2 + getGraphHeight(category));
	}

	private int getNodeX(ThaumcraftResearchData.EntryData data)
	{
		return getGraphOffsetX(data.category) + (data.entry.getDisplayColumn() - data.category.minColumn) * GRID_SIZE + (GRID_SIZE - NODE_SIZE) / 2;
	}

	private int getNodeY(ThaumcraftResearchData.EntryData data)
	{
		return getGraphOffsetY(data.category) + (data.entry.getDisplayRow() - data.category.minRow) * GRID_SIZE + (GRID_SIZE - NODE_SIZE) / 2;
	}

	private int getGraphWidth(ThaumcraftResearchData.CategoryData category)
	{
		return Math.max(1, category.maxColumn - category.minColumn + 1) * GRID_SIZE;
	}

	private int getGraphHeight(ThaumcraftResearchData.CategoryData category)
	{
		return Math.max(1, category.maxRow - category.minRow + 1) * GRID_SIZE;
	}

	private int getGraphOffsetX(ThaumcraftResearchData.CategoryData category)
	{
		return (getCanvasWidth(category) - getGraphWidth(category)) / 2;
	}

	private int getGraphOffsetY(ThaumcraftResearchData.CategoryData category)
	{
		return (getCanvasHeight(category) - getGraphHeight(category)) / 2;
	}

	private void drawGrid(int x, int y, ThaumcraftResearchData.CategoryData category)
	{
		Color4I line = Color4I.WHITE.withAlpha(14);
		int graphX = getGraphOffsetX(category);
		int graphY = getGraphOffsetY(category);
		int graphWidth = getGraphWidth(category);
		int graphHeight = getGraphHeight(category);

		for (int gx = graphX + GRID_SIZE / 2; gx <= graphX + graphWidth; gx += GRID_SIZE)
		{
			line.draw(x + gx, y + graphY, 1, graphHeight);
		}

		for (int gy = graphY + GRID_SIZE / 2; gy <= graphY + graphHeight; gy += GRID_SIZE)
		{
			line.draw(x + graphX, y + gy, graphWidth, 1);
		}
	}

	private void drawParentLines(int x, int y, ThaumcraftResearchData.CategoryData category)
	{
		Color4I line = Color4I.WHITE.withAlpha(80);

		for (ThaumcraftResearchData.EntryData data : category.entries)
		{
			String[] parents = data.entry.getParentsStripped();

			if (parents == null)
			{
				parents = data.entry.getParentsClean();
			}

			if (parents == null)
			{
				continue;
			}

			for (String parent : parents)
			{
				ThaumcraftResearchData.EntryData parentData = findEntry(category, parent);

				if (parentData != null)
				{
					int x1 = x + getNodeX(parentData) + NODE_SIZE / 2;
					int y1 = y + getNodeY(parentData) + NODE_SIZE / 2;
					int x2 = x + getNodeX(data) + NODE_SIZE / 2;
					int y2 = y + getNodeY(data) + NODE_SIZE / 2;
					drawPath(line, x1, y1, x2, y2);
				}
			}
		}
	}

	@Nullable
	private ThaumcraftResearchData.EntryData findEntry(ThaumcraftResearchData.CategoryData category, String key)
	{
		if (key == null || key.isEmpty())
		{
			return null;
		}

		for (ThaumcraftResearchData.EntryData data : category.entries)
		{
			if (data.key.equals(key))
			{
				return data;
			}
		}

		return null;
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

	private static Icon getCategoryIcon(ThaumcraftResearchData.CategoryData category)
	{
		return category.category == null || category.category.icon == null ? Icon.EMPTY : Icon.getIcon(category.category.icon.toString());
	}

	private static boolean knowsResearch(ResearchEntry entry)
	{
		EntityPlayer player = Minecraft.getMinecraft().player;
		return player != null && ThaumcraftCapabilities.knowsResearchStrict(player, entry.getKey());
	}

	private static void drawBorder(Color4I color, int x, int y, int w, int h)
	{
		color.draw(x, y, w, 1);
		color.draw(x, y + h - 1, w, 1);
		color.draw(x, y, 1, h);
		color.draw(x + w - 1, y, 1, h);
	}
}
