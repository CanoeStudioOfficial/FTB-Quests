package com.feed_the_beast.ftbquests.integration.thaumcraft;

import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftblib.lib.item.ItemStackSerializer;
import com.feed_the_beast.ftblib.lib.net.MessageToServer;
import com.feed_the_beast.ftblib.lib.config.EnumTristate;
import com.feed_the_beast.ftblib.lib.net.NetworkWrapper;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.net.edit.FTBQuestsEditNetHandler;
import com.feed_the_beast.ftbquests.net.edit.MessageImportQuestLineResponse;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestFile;
import com.feed_the_beast.ftbquests.quest.ServerQuestFile;
import com.feed_the_beast.ftbquests.quest.task.ItemTask;
import com.latmod.mods.itemfilters.api.IItemFilter;
import com.latmod.mods.itemfilters.api.ItemFiltersAPI;
import com.latmod.mods.itemfilters.filters.OreDictionaryFilter;
import com.latmod.mods.itemfilters.item.ItemFilter;
import com.latmod.mods.itemfilters.item.ItemFiltersItems;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.api.research.ResearchStage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MessageImportThaumcraftResearchCategory extends MessageToServer
{
	private static final double QUEST_SPACING = 2D;

	private String categoryKey;
	private String categoryTitle;
	private Map<String, String> researchTitles;

	private static class ResearchItemRequirement
	{
		private final ItemStack item;
		private final boolean crafted;
		private long count;

		private ResearchItemRequirement(ItemStack stack, boolean fromCrafting)
		{
			item = stack;
			crafted = fromCrafting;
			count = Math.max(1, stack.getCount());
			item.setCount(1);
		}
	}

	public MessageImportThaumcraftResearchCategory()
	{
		categoryKey = "";
		categoryTitle = "";
		researchTitles = new HashMap<>();
	}

	public MessageImportThaumcraftResearchCategory(String key, String title, Map<String, String> titles)
	{
		categoryKey = key == null ? "" : key;
		categoryTitle = title == null ? "" : title;
		researchTitles = titles == null ? new HashMap<>() : new HashMap<>(titles);
	}

	@Override
	public NetworkWrapper getWrapper()
	{
		return FTBQuestsEditNetHandler.EDIT;
	}

	@Override
	public void writeData(DataOut data)
	{
		data.writeString(categoryKey);
		data.writeString(categoryTitle);
		data.writeVarInt(researchTitles.size());

		for (Map.Entry<String, String> entry : researchTitles.entrySet())
		{
			data.writeString(entry.getKey());
			data.writeString(entry.getValue());
		}
	}

	@Override
	public void readData(DataIn data)
	{
		categoryKey = data.readString();
		categoryTitle = data.readString();
		researchTitles = new HashMap<>();
		int titleCount = data.readVarInt();

		for (int i = 0; i < titleCount; i++)
		{
			researchTitles.put(data.readString(), data.readString());
		}
	}

	@Override
	public void onMessage(EntityPlayerMP player)
	{
		if (!FTBQuests.canEdit(player) || ServerQuestFile.INSTANCE == null)
		{
			return;
		}

		ResearchCategory category = ResearchCategories.getResearchCategory(categoryKey);

		if (category == null || category.research == null || category.research.isEmpty())
		{
			new MessageImportQuestLineResponse(new TextComponentTranslation("ftbquests.gui.import_to_ftbq.empty")).sendTo(player);
			return;
		}

		Chapter chapter = importCategory(category, categoryTitle, researchTitles);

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

	private static Chapter importCategory(ResearchCategory category, String title, Map<String, String> titles)
	{
		ServerQuestFile file = ServerQuestFile.INSTANCE;

		if (file == null)
		{
			return null;
		}

		List<ResearchEntry> entries = collectEntries(category);

		if (entries.isEmpty())
		{
			return null;
		}

		Set<Integer> ids = new HashSet<>();
		Map<String, Quest> quests = new HashMap<>();
		int minColumn = Integer.MAX_VALUE;
		int minRow = Integer.MAX_VALUE;

		for (ResearchEntry entry : entries)
		{
			minColumn = Math.min(minColumn, entry.getDisplayColumn());
			minRow = Math.min(minRow, entry.getDisplayRow());
		}

		Chapter chapter = new Chapter(file);
		chapter.id = newID(file, ids);
		chapter.title = getCategoryTitle(category, title);
		chapter.icon = getThaumonomiconStack();
		chapter.onCreated();

		for (ResearchEntry entry : entries)
		{
			Quest quest = new Quest(chapter);
			quest.id = newID(file, ids);
			quest.title = getResearchTitle(entry, titles.get(entry.getKey()));
			quest.icon = getResearchIconStack(entry);
			quest.x = (entry.getDisplayColumn() - minColumn) * QUEST_SPACING;
			quest.y = (entry.getDisplayRow() - minRow) * QUEST_SPACING;
			quest.onCreated();

			List<ResearchItemRequirement> requirements = collectItemRequirements(entry);

			if (requirements.isEmpty())
			{
				ThaumcraftResearchTask task = new ThaumcraftResearchTask(quest);
				task.id = newID(file, ids);
				task.research = entry.getKey();
				task.onCreated();
			}
			else
			{
				for (ResearchItemRequirement requirement : requirements)
				{
					ItemTask task = new ItemTask(quest);
					task.id = newID(file, ids);
					task.items.add(requirement.item.copy());
					task.count = requirement.count;
					task.consumeItems = EnumTristate.FALSE;
					task.onlyFromCrafting = requirement.crafted ? EnumTristate.TRUE : EnumTristate.FALSE;
					task.onCreated();
				}
			}

			quests.put(entry.getKey(), quest);
		}

		for (ResearchEntry entry : entries)
		{
			Quest quest = quests.get(entry.getKey());

			if (quest == null)
			{
				continue;
			}

			String[] parents = entry.getParentsStripped();

			if (parents == null)
			{
				parents = entry.getParentsClean();
			}

			if (parents == null)
			{
				continue;
			}

			for (String parentKey : parents)
			{
				Quest parent = quests.get(parentKey);

				if (parent != null)
				{
					quest.dependencies.add(parent);
				}
			}
		}

		return chapter;
	}

	private static List<ResearchEntry> collectEntries(ResearchCategory category)
	{
		List<ResearchEntry> entries = new ArrayList<>();

		for (ResearchEntry entry : category.research.values())
		{
			if (entry != null && entry.getKey() != null && !entry.getKey().isEmpty())
			{
				entries.add(entry);
			}
		}

		entries.sort((o1, o2) -> {
			int i = Integer.compare(o1.getDisplayRow(), o2.getDisplayRow());

			if (i == 0)
			{
				i = Integer.compare(o1.getDisplayColumn(), o2.getDisplayColumn());
			}

			return i == 0 ? o1.getKey().compareToIgnoreCase(o2.getKey()) : i;
		});

		return entries;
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

	private static String getCategoryTitle(ResearchCategory category, String title)
	{
		title = title == null ? "" : title.replace('\r', ' ').replace('\n', ' ').trim();
		return title.isEmpty() ? (category.key == null || category.key.trim().isEmpty() ? "Thaumcraft Research" : category.key.trim()) : title;
	}

	private static String getResearchTitle(ResearchEntry entry, String title)
	{
		title = title == null ? "" : title.replace('\r', ' ').replace('\n', ' ').trim();

		if (!title.isEmpty())
		{
			return title;
		}

		title = entry.getName();

		if (title == null || title.trim().isEmpty())
		{
			title = entry.getKey();
		}

		return title == null ? "" : title.replace('\r', ' ').replace('\n', ' ').trim();
	}

	private static List<ResearchItemRequirement> collectItemRequirements(ResearchEntry entry)
	{
		ResearchStage[] stages = entry.getStages();

		if (stages == null || stages.length == 0)
		{
			return new ArrayList<>();
		}

		Map<String, ResearchItemRequirement> requirements = new LinkedHashMap<>();

		for (ResearchStage stage : stages)
		{
			if (stage == null)
			{
				continue;
			}

			addItemRequirements(requirements, stage.getObtain(), false);
			addItemRequirements(requirements, stage.getCraft(), true);
		}

		return new ArrayList<>(requirements.values());
	}

	private static void addItemRequirements(Map<String, ResearchItemRequirement> requirements, Object[] objects, boolean crafted)
	{
		if (objects == null)
		{
			return;
		}

		for (Object object : objects)
		{
			ResearchItemRequirement requirement = getItemRequirement(object, crafted);

			if (requirement == null || requirement.item.isEmpty())
			{
				continue;
			}

			String key = getRequirementKey(requirement);
			ResearchItemRequirement existing = requirements.get(key);

			if (existing == null)
			{
				requirements.put(key, requirement);
			}
			else
			{
				existing.count += requirement.count;
			}
		}
	}

	private static ResearchItemRequirement getItemRequirement(Object object, boolean crafted)
	{
		ItemStack stack = getIconStack(object);

		if (!stack.isEmpty())
		{
			return new ResearchItemRequirement(stack.copy(), crafted);
		}

		if (object instanceof String)
		{
			stack = getOreDictionaryFilter((String) object);

			if (!stack.isEmpty())
			{
				return new ResearchItemRequirement(stack, crafted);
			}
		}

		return null;
	}

	private static String getRequirementKey(ResearchItemRequirement requirement)
	{
		return (requirement.crafted ? "craft:" : "obtain:") + requirement.item.serializeNBT().toString();
	}

	private static ItemStack getResearchIconStack(ResearchEntry entry)
	{
		if (entry.getIcons() != null)
		{
			for (Object icon : entry.getIcons())
			{
				ItemStack stack = getIconStack(icon);

				if (!stack.isEmpty())
				{
					return stack;
				}
			}
		}

		return ItemStack.EMPTY;
	}

	private static ItemStack getIconStack(Object icon)
	{
		if (icon instanceof ItemStack)
		{
			return ((ItemStack) icon).copy();
		}
		else if (icon instanceof Item)
		{
			return new ItemStack((Item) icon);
		}
		else if (icon instanceof Block)
		{
			return new ItemStack((Block) icon);
		}
		else if (icon instanceof String)
		{
			return parseItemStack((String) icon);
		}

		return ItemStack.EMPTY;
	}

	private static ItemStack parseItemStack(String icon)
	{
		icon = icon == null ? "" : icon.trim();

		if (icon.isEmpty() || icon.startsWith("focus:") || icon.endsWith(".png") || icon.endsWith(".jpg") || icon.indexOf('/') != -1)
		{
			return ItemStack.EMPTY;
		}
		else if (icon.startsWith("item:"))
		{
			icon = icon.substring(5);
		}

		ItemStack stack = ItemStackSerializer.parseItem(icon);

		if (stack.isEmpty() && icon.indexOf(';') != -1)
		{
			stack = ItemStackSerializer.parseItem(icon.replace(';', ' '));
		}

		return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
	}

	private static ItemStack getOreDictionaryFilter(String oreName)
	{
		oreName = oreName == null ? "" : oreName.trim();

		if (oreName.startsWith("oredict:"))
		{
			oreName = oreName.substring(8);
		}

		if (oreName.isEmpty())
		{
			return ItemStack.EMPTY;
		}

		ItemStack oreFilter = new ItemStack(ItemFiltersItems.FILTER);
		IItemFilter filter = ItemFiltersAPI.getFilter(oreFilter);

		if (filter instanceof ItemFilter.ItemFilterData)
		{
			((ItemFilter.ItemFilterData) filter).filter = new OreDictionaryFilter();
			((OreDictionaryFilter) ((ItemFilter.ItemFilterData) filter).filter).setValue(oreName);
			return oreFilter.setStackDisplayName("Any " + oreName);
		}

		return ItemStack.EMPTY;
	}

	private static ItemStack getThaumonomiconStack()
	{
		Item item = Item.getByNameOrId("thaumcraft:thaumonomicon");
		return item == null ? ItemStack.EMPTY : new ItemStack(item);
	}
}
