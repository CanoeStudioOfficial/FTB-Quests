package com.feed_the_beast.ftbquests.net.edit;

import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftblib.lib.net.MessageToServer;
import com.feed_the_beast.ftblib.lib.net.NetworkWrapper;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestFile;
import com.feed_the_beast.ftbquests.quest.ServerQuestFile;
import com.feed_the_beast.ftbquests.quest.task.AdvancementTask;
import com.feed_the_beast.ftbquests.util.AdvancementInfo;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MessageImportAdvancementTab extends MessageToServer
{
	private static final double QUEST_SPACING = 2D;

	private String tabId;
	private String tabTitle;

	public MessageImportAdvancementTab()
	{
		tabId = "";
		tabTitle = "";
	}

	public MessageImportAdvancementTab(String id, String title)
	{
		tabId = id == null ? "" : id;
		tabTitle = title == null ? "" : title;
	}

	@Override
	public NetworkWrapper getWrapper()
	{
		return FTBQuestsEditNetHandler.EDIT;
	}

	@Override
	public void writeData(DataOut data)
	{
		data.writeString(tabId);
		data.writeString(tabTitle);
	}

	@Override
	public void readData(DataIn data)
	{
		tabId = data.readString();
		tabTitle = data.readString();
	}

	@Override
	public void onMessage(EntityPlayerMP player)
	{
		if (!FTBQuests.canEdit(player) || ServerQuestFile.INSTANCE == null)
		{
			return;
		}

		List<AdvancementInfo> entries = collectAdvancements(player);
		List<AdvancementInfo> tab = collectTab(entries, tabId);

		if (tab.isEmpty())
		{
			new MessageImportQuestLineResponse(new TextComponentTranslation("ftbquests.gui.import_to_ftbq.empty")).sendTo(player);
			return;
		}

		Chapter chapter = importTab(tab, tabTitle);

		if (chapter == null)
		{
			new MessageImportQuestLineResponse(new TextComponentTranslation("ftbquests.gui.import_to_ftbq.failed")).sendTo(player);
			return;
		}

		ServerQuestFile.INSTANCE.refreshIDMap();
		ServerQuestFile.INSTANCE.clearCachedData();
		ServerQuestFile.INSTANCE.save();
		new MessageImportQuestLineResponse(chapter, player.getUniqueID()).sendToAll();
	}

	private static List<AdvancementInfo> collectAdvancements(EntityPlayerMP player)
	{
		List<AdvancementInfo> entries = new ArrayList<>();

		for (Advancement advancement : player.server.getAdvancementManager().getAdvancements())
		{
			AdvancementInfo info = AdvancementInfo.create(advancement, player.getAdvancements().getProgress(advancement));

			if (info != null)
			{
				entries.add(info);
			}
		}

		return entries;
	}

	private static List<AdvancementInfo> collectTab(List<AdvancementInfo> entries, String rootId)
	{
		Map<String, AdvancementInfo> entriesById = new HashMap<>();
		Map<String, List<AdvancementInfo>> childrenByParent = new HashMap<>();

		for (AdvancementInfo entry : entries)
		{
			entriesById.put(entry.id, entry);
			childrenByParent.computeIfAbsent(entry.parentId, k -> new ArrayList<>()).add(entry);
		}

		AdvancementInfo root = entriesById.get(rootId);

		if (root == null)
		{
			return new ArrayList<>();
		}

		List<AdvancementInfo> tab = new ArrayList<>();
		addAdvancement(tab, root, childrenByParent);
		return tab;
	}

	private static void addAdvancement(List<AdvancementInfo> tab, AdvancementInfo info, Map<String, List<AdvancementInfo>> childrenByParent)
	{
		tab.add(info);
		List<AdvancementInfo> children = childrenByParent.get(info.id);

		if (children != null)
		{
			for (AdvancementInfo child : children)
			{
				addAdvancement(tab, child, childrenByParent);
			}
		}
	}

	private static Chapter importTab(List<AdvancementInfo> entries, String title)
	{
		ServerQuestFile file = ServerQuestFile.INSTANCE;

		if (file == null || entries.isEmpty())
		{
			return null;
		}

		Set<Integer> ids = new HashSet<>();
		AdvancementInfo root = entries.get(0);
		float minX = Float.MAX_VALUE;
		float minY = Float.MAX_VALUE;
		Map<String, Quest> quests = new HashMap<>();

		for (AdvancementInfo entry : entries)
		{
			minX = Math.min(minX, entry.x);
			minY = Math.min(minY, entry.y);
		}

		Chapter chapter = new Chapter(file);
		chapter.id = newID(file, ids);
		chapter.title = getText(title, getComponentText(root.title, root.id));
		chapter.icon = copyStack(root.icon);
		chapter.onCreated();

		for (AdvancementInfo entry : entries)
		{
			Quest quest = new Quest(chapter);
			quest.id = newID(file, ids);
			quest.title = getComponentText(entry.title, entry.id);
			quest.subtitle = getComponentText(entry.description, "");
			quest.icon = copyStack(entry.icon);
			quest.x = (entry.x - minX) * QUEST_SPACING;
			quest.y = (entry.y - minY) * QUEST_SPACING;
			quest.onCreated();

			AdvancementTask task = new AdvancementTask(quest);
			task.id = newID(file, ids);
			task.advancement = entry.id;
			task.onCreated();

			quests.put(entry.id, quest);
		}

		for (AdvancementInfo entry : entries)
		{
			Quest quest = quests.get(entry.id);
			Quest parent = quests.get(entry.parentId);

			if (quest != null && parent != null)
			{
				quest.dependencies.add(parent);
			}
		}

		return chapter;
	}

	private static int newID(QuestFile file, Set<Integer> ids)
	{
		int id;

		do
		{
			id = file.newID();
		}
		while (!ids.add(id));

		return id;
	}

	private static ItemStack copyStack(ItemStack stack)
	{
		return stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
	}

	private static String getComponentText(ITextComponent component, String fallback)
	{
		String text = component == null ? "" : component.getUnformattedText();
		return getText(text, fallback);
	}

	private static String getText(String text, String fallback)
	{
		text = text == null ? "" : text.replace('\r', ' ').replace('\n', ' ').trim();
		return text.isEmpty() ? fallback : text;
	}
}
