package com.feed_the_beast.ftbquests.net.edit;

import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftblib.lib.net.MessageToClient;
import com.feed_the_beast.ftblib.lib.net.NetworkWrapper;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.gui.tree.GuiQuestTree;
import com.feed_the_beast.ftbquests.integration.jei.FTBQuestsJEIHelper;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MessageImportQuestLineResponse extends MessageToClient
{
	private static class ImportedTask
	{
		private int id;
		private String type;
		private NBTTagCompound nbt;

		private ImportedTask()
		{
		}

		private ImportedTask(Task task)
		{
			id = task.id;
			type = task.getType().getTypeForNBT();
			nbt = new NBTTagCompound();
			task.writeData(nbt);
		}
	}

	private static class ImportedQuest
	{
		private int id;
		private NBTTagCompound nbt;
		private List<ImportedTask> tasks;

		private ImportedQuest()
		{
			tasks = new ArrayList<>();
		}

		private ImportedQuest(Quest quest)
		{
			this();
			id = quest.id;
			nbt = new NBTTagCompound();
			quest.writeData(nbt);

			for (Task task : quest.tasks)
			{
				tasks.add(new ImportedTask(task));
			}
		}
	}

	private boolean success;
	private int chapterId;
	private UUID importer;
	private NBTTagCompound chapterNbt;
	private List<ImportedQuest> quests;
	private ITextComponent error;

	public MessageImportQuestLineResponse()
	{
		quests = new ArrayList<>();
		error = new TextComponentString("");
	}

	public MessageImportQuestLineResponse(Chapter chapter, UUID player)
	{
		this();
		success = true;
		chapterId = chapter.id;
		importer = player;
		chapterNbt = new NBTTagCompound();
		chapter.writeData(chapterNbt);

		for (Quest quest : chapter.quests)
		{
			quests.add(new ImportedQuest(quest));
		}
	}

	public MessageImportQuestLineResponse(ITextComponent errorMessage)
	{
		this();
		success = false;
		error = errorMessage == null ? new TextComponentString("") : errorMessage;
	}

	@Override
	public NetworkWrapper getWrapper()
	{
		return FTBQuestsEditNetHandler.EDIT;
	}

	@Override
	public void writeData(DataOut data)
	{
		data.writeBoolean(success);

		if (!success)
		{
			data.writeTextComponent(error);
			return;
		}

		data.writeInt(chapterId);
		data.writeUUID(importer);
		data.writeNBT(chapterNbt);
		data.writeVarInt(quests.size());

		for (ImportedQuest quest : quests)
		{
			data.writeInt(quest.id);
			data.writeNBT(quest.nbt);
			data.writeVarInt(quest.tasks.size());

			for (ImportedTask task : quest.tasks)
			{
				data.writeInt(task.id);
				data.writeString(task.type);
				data.writeNBT(task.nbt);
			}
		}
	}

	@Override
	public void readData(DataIn data)
	{
		success = data.readBoolean();

		if (!success)
		{
			error = data.readTextComponent();
			return;
		}

		chapterId = data.readInt();
		importer = data.readUUID();
		chapterNbt = data.readNBT();
		quests = new ArrayList<>();
		int questCount = data.readVarInt();

		for (int i = 0; i < questCount; i++)
		{
			ImportedQuest quest = new ImportedQuest();
			quest.id = data.readInt();
			quest.nbt = data.readNBT();
			int taskCount = data.readVarInt();

			for (int j = 0; j < taskCount; j++)
			{
				ImportedTask task = new ImportedTask();
				task.id = data.readInt();
				task.type = data.readString();
				task.nbt = data.readNBT();
				quest.tasks.add(task);
			}

			quests.add(quest);
		}
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void onMessage()
	{
		if (!success)
		{
			GuiQuestTree.displayError(error);
			return;
		}

		ClientQuestFile file = ClientQuestFile.INSTANCE;

		if (file == null)
		{
			return;
		}

		Chapter chapter = file.getChapter(chapterId);

		if (chapter == null)
		{
			chapter = new Chapter(file);
			chapter.id = chapterId;
			chapter.onCreated();

			for (ImportedQuest importedQuest : quests)
			{
				Quest quest = new Quest(chapter);
				quest.id = importedQuest.id;
				quest.onCreated();

				for (ImportedTask importedTask : importedQuest.tasks)
				{
					Task task = TaskType.createTask(quest, importedTask.type);

					if (task != null)
					{
						task.id = importedTask.id;
						task.onCreated();
					}
				}
			}

			file.refreshIDMap();
			chapter.readData(chapterNbt);

			for (ImportedQuest importedQuest : quests)
			{
				Quest quest = file.getQuest(importedQuest.id);

				if (quest == null)
				{
					continue;
				}

				quest.readData(importedQuest.nbt);

				for (ImportedTask importedTask : importedQuest.tasks)
				{
					Task task = file.getTask(importedTask.id);

					if (task != null)
					{
						task.readData(importedTask.nbt);
					}
				}
			}
		}

		file.refreshIDMap();
		file.clearCachedData();
		file.refreshGui();
		FTBQuestsJEIHelper.refresh(file);

		if (isImporter())
		{
			Chapter importedChapter = file.getChapter(chapterId);

			if (importedChapter != null)
			{
				file.questTreeGui.selectChapter(importedChapter);
				file.questTreeGui.openGui();
				file.questTreeGui.questPanel.resetScroll();
			}
		}
	}

	@SideOnly(Side.CLIENT)
	private boolean isImporter()
	{
		return importer != null && Minecraft.getMinecraft().player != null && importer.equals(Minecraft.getMinecraft().player.getUniqueID());
	}
}
