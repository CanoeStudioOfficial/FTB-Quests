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
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.gui.FTBQuestsTheme;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.task.Task;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@SideOnly(Side.CLIENT)
public class GuiSelectThaumcraftResearch extends GuiButtonListBase
{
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
			new GuiEditConfig(group, (g1, sender) -> callback.accept(task)).openGui();
		}
	}

	private class ButtonResearch extends SimpleTextButton
	{
		private final ResearchData researchData;
		private final String filterText;

		private ButtonResearch(Panel panel, ResearchData data)
		{
			super(panel, TextFormatting.GRAY + "[" + data.categoryName + "] " + TextFormatting.WHITE + data.name, ThaumcraftResearchTask.getResearchIcon(data.entry));
			researchData = data;
			filterText = data.name + " " + data.entry.getKey() + " " + data.categoryName + " " + data.categoryKey;
			setSize(200, 14);
		}

		@Override
		public void addMouseOverText(List<String> list)
		{
			list.add(TextFormatting.YELLOW + researchData.name);
			list.add(TextFormatting.GRAY + I18n.format("ftbquests.task.ftbquests.thaumcraft_research.research") + ": " + TextFormatting.DARK_GRAY + researchData.entry.getKey());
			list.add(TextFormatting.GRAY + I18n.format("ftbquests.task.ftbquests.thaumcraft_research.category") + ": " + TextFormatting.DARK_AQUA + researchData.categoryName);
		}

		@Override
		public void onClicked(MouseButton button)
		{
			GuiHelper.playClickSound();
			callbackGui.openGui();

			ThaumcraftResearchTask task = new ThaumcraftResearchTask(quest);
			task.setResearch(researchData.entry.getKey());
			callback.accept(task);
		}
	}

	private static class ResearchData
	{
		private final ResearchEntry entry;
		private final String name;
		private final String categoryName;
		private final String categoryKey;
		private final int categoryIndex;

		private ResearchData(ResearchEntry e, String cName, String cKey, int cIndex)
		{
			entry = e;
			name = ThaumcraftResearchTask.getResearchName(e);
			categoryName = cName;
			categoryKey = cKey;
			categoryIndex = cIndex;
		}
	}

	private final IOpenableGui callbackGui;
	private final Quest quest;
	private final Consumer<Task> callback;

	public GuiSelectThaumcraftResearch(IOpenableGui gui, Quest q, Consumer<Task> cb)
	{
		setTitle(I18n.format("ftbquests.gui.select_thaumcraft_research"));
		setHasSearchBox(true);
		focus();
		setBorder(1, 1, 1);
		callbackGui = gui;
		quest = q;
		callback = cb;
	}

	@Override
	public void addButtons(Panel panel)
	{
		panel.add(new ButtonManualEntry(panel));

		List<ResearchData> entries = new ArrayList<>();
		int categoryIndex = 0;

		for (ResearchCategory category : ResearchCategories.researchCategories.values())
		{
			if (category.research == null || category.research.isEmpty())
			{
				categoryIndex++;
				continue;
			}

			String categoryKey = getCategoryKey(category);
			String categoryName = getCategoryName(categoryKey);

			for (ResearchEntry entry : category.research.values())
			{
				if (entry != null && entry.getKey() != null && !entry.getKey().isEmpty())
				{
					entries.add(new ResearchData(entry, categoryName, categoryKey, categoryIndex));
				}
			}

			categoryIndex++;
		}

		entries.sort((o1, o2) -> {
			int i = Integer.compare(o1.categoryIndex, o2.categoryIndex);

			if (i == 0)
			{
				i = Integer.compare(o1.entry.getDisplayRow(), o2.entry.getDisplayRow());
			}

			if (i == 0)
			{
				i = Integer.compare(o1.entry.getDisplayColumn(), o2.entry.getDisplayColumn());
			}

			return i == 0 ? o1.name.compareToIgnoreCase(o2.name) : i;
		});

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

		for (ResearchData data : entries)
		{
			panel.add(new ButtonResearch(panel, data));
		}
	}

	@Override
	public String getFilterText(Widget widget)
	{
		if (widget instanceof ButtonResearch)
		{
			return ((ButtonResearch) widget).filterText;
		}

		return super.getFilterText(widget);
	}

	@Override
	public Theme getTheme()
	{
		return FTBQuestsTheme.INSTANCE;
	}

	private static String getCategoryName(String categoryKey)
	{
		String categoryName = categoryKey.isEmpty() ? "" : ResearchCategories.getCategoryName(categoryKey);
		return categoryName == null || categoryName.isEmpty() ? categoryKey : categoryName;
	}

	private static String getCategoryKey(@Nullable ResearchCategory category)
	{
		if (category == null || category.key == null)
		{
			return "";
		}

		return category.key;
	}
}
