package com.feed_the_beast.ftbquests.integration.thaumcraft;

import com.feed_the_beast.ftblib.lib.config.ConfigGroup;
import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.gui.IOpenableGui;
import com.feed_the_beast.ftblib.lib.gui.Panel;
import com.feed_the_beast.ftblib.lib.gui.SimpleTextButton;
import com.feed_the_beast.ftblib.lib.gui.Theme;
import com.feed_the_beast.ftblib.lib.gui.Widget;
import com.feed_the_beast.ftblib.lib.gui.misc.GuiButtonListBase;
import com.feed_the_beast.ftblib.lib.gui.misc.GuiEditConfig;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.util.TooltipList;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.gui.FTBQuestsTheme;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.task.Task;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

@SideOnly(Side.CLIENT)
public class GuiSelectThaumcraftResearch extends GuiButtonListBase
{
	private class ButtonResearchMap extends SimpleTextButton
	{
		private ButtonResearchMap(Panel panel)
		{
			super(panel, I18n.format("ftbquests.gui.thaumcraft_research.map"), ThaumcraftIntegration.RESEARCH_TASK.getIcon());
			setSize(200, 14);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			GuiHelper.playClickSound();
			new GuiSelectThaumcraftResearchMap(GuiSelectThaumcraftResearch.this, callbackGui, GuiSelectThaumcraftResearch.this, researchCallback, selectedResearch).openGui();
		}
	}

	private class ButtonManualEntry extends SimpleTextButton
	{
		private ButtonManualEntry(Panel panel)
		{
			super(panel, I18n.format("ftbquests.gui.thaumcraft_research.manual"), ThaumcraftIntegration.RESEARCH_TASK.getIcon());
			setSize(200, 14);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			GuiHelper.playClickSound();
			ThaumcraftResearchTask task = new ThaumcraftResearchTask(quest);
			ConfigGroup group = ConfigGroup.newGroup(FTBQuests.MOD_ID);
			task.getConfig(task.createSubGroup(group));
			new GuiEditConfig(group, (g1, sender) -> {
				if (taskCallback != null)
				{
					taskCallback.accept(task);
				}
			}).openGui();
		}
	}

	private class ButtonResearch extends SimpleTextButton
	{
		private final ThaumcraftResearchData.EntryData researchData;

		private ButtonResearch(Panel panel, ThaumcraftResearchData.EntryData data)
		{
			super(panel, TextFormatting.GRAY + "[" + data.category.name + "] " + TextFormatting.WHITE + data.name, ThaumcraftResearchTask.getResearchIcon(data.entry));
			researchData = data;
			setSize(200, 14);
		}

		@Override
		public void addMouseOverText(TooltipList list)
		{
			list.add(TextFormatting.YELLOW + researchData.name);
			list.add(TextFormatting.GRAY + I18n.format("ftbquests.task.ftbquests.thaumcraft_research.research") + ": " + TextFormatting.DARK_GRAY + researchData.key);
			list.add(TextFormatting.GRAY + I18n.format("ftbquests.task.ftbquests.thaumcraft_research.category") + ": " + TextFormatting.DARK_AQUA + researchData.category.name);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			GuiHelper.playClickSound();
			selectResearch(researchData.key);
		}
	}

	private final IOpenableGui callbackGui;
	@Nullable
	private final Quest quest;
	@Nullable
	private final Consumer<Task> taskCallback;
	private final Consumer<String> researchCallback;
	private final String selectedResearch;

	public GuiSelectThaumcraftResearch(IOpenableGui gui, Quest q, Consumer<Task> cb)
	{
		this(gui, q, cb, research -> {
			ThaumcraftResearchTask task = new ThaumcraftResearchTask(q);
			task.setResearch(research);
			cb.accept(task);
		}, "");
	}

	public GuiSelectThaumcraftResearch(IOpenableGui gui, Consumer<String> cb, @Nullable String selected)
	{
		this(gui, null, null, cb, selected);
	}

	private GuiSelectThaumcraftResearch(IOpenableGui gui, @Nullable Quest q, @Nullable Consumer<Task> tcb, Consumer<String> rcb, @Nullable String selected)
	{
		setTitle(I18n.format("ftbquests.gui.select_thaumcraft_research"));
		setHasSearchBox(true);
		focus();
		setBorder(1, 1, 1);
		callbackGui = gui;
		quest = q;
		taskCallback = tcb;
		researchCallback = rcb;
		selectedResearch = selected == null ? "" : selected.trim();
	}

	@Override
	public void addButtons(Panel panel)
	{
		panel.add(new ButtonResearchMap(panel));

		if (quest != null)
		{
			panel.add(new ButtonManualEntry(panel));
		}

		List<ThaumcraftResearchData.EntryData> entries = ThaumcraftResearchData.collectEntries();

		if (entries.isEmpty())
		{
			panel.add(new SimpleTextButton(panel, I18n.format("ftbquests.gui.thaumcraft_research.none"), Icon.EMPTY)
			{
				@Override
				public void onClicked(MouseButton button)
				{
					GuiHelper.playClickSound();
				}
			});
		}

		for (ThaumcraftResearchData.EntryData data : entries)
		{
			panel.add(new ButtonResearch(panel, data));
		}
	}

	@Override
	public String getFilterText(Widget widget)
	{
		if (widget instanceof ButtonResearch)
		{
			return ((ButtonResearch) widget).researchData.filterText;
		}

		return super.getFilterText(widget);
	}

	@Override
	public Theme getTheme()
	{
		return FTBQuestsTheme.INSTANCE;
	}

	private void selectResearch(String research)
	{
		callbackGui.openGui();
		researchCallback.accept(research);
	}
}
