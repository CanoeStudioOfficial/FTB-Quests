package com.feed_the_beast.ftbquests.quest;

import com.feed_the_beast.ftblib.lib.data.FTBLibAPI;
import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import com.feed_the_beast.ftblib.lib.data.Universe;
import com.feed_the_beast.ftblib.lib.util.FileUtils;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.net.edit.MessageDeleteObjectResponse;
import com.feed_the_beast.ftbquests.util.ServerQuestData;
import io.sommers.packmode.api.PackModeAPI;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * @author LatvianModder
 */
public class ServerQuestFile extends QuestFile
{
	public static ServerQuestFile INSTANCE;

	public final Universe universe;
	public boolean shouldSave = false;
	private boolean isLoading = false;
	private File folder;
	/** 撤销/重做用的快照栈（快照式：每次改动前保存整份文件数据） */
	private static final int MAX_UNDO = 20;
	private final Deque<NBTTagCompound> undoStack = new ArrayDeque<>();
	private final Deque<NBTTagCompound> redoStack = new ArrayDeque<>();

	public ServerQuestFile(Universe u)
	{
		universe = u;
	}

	private String getFolderName()
	{
		if (universe.world.getGameRules().hasRule("questfile"))
		{
			return universe.world.getGameRules().getString("questfile");
		}

		if (Loader.isModLoaded("packmode"))
		{
			return getPackmodeFolderName();
		}

		return "normal";
	}

	private static String getPackmodeFolderName()
	{
		return PackModeAPI.getInstance().getCurrentPackMode();
	}

	public void load()
	{
		folderName = getFolderName();
		folder = new File(Loader.instance().getConfigDir(), "ftbquests/" + folderName);

		if (folder.exists())
		{
			FTBQuests.LOGGER.info("Loading quests from " + folder.getAbsolutePath());
			isLoading = true;
			readDataFull(folder);
			isLoading = false;
			undoStack.clear();
			redoStack.clear();
		}
	}

	@Override
	public boolean isClient()
	{
		return false;
	}

	@Override
	public boolean isLoading()
	{
		return isLoading;
	}

	@Override
	public File getFolder()
	{
		return folder;
	}

	@Override
	@Nullable
	public ServerQuestData getData(short team)
	{
		if (team == 0)
		{
			return null;
		}

		ForgeTeam t = universe.getTeam(team);
		return t.isValid() ? ServerQuestData.get(t) : null;
	}

	@Override
	@Nullable
	public ServerQuestData getData(String team)
	{
		if (team.isEmpty())
		{
			return null;
		}

		ForgeTeam t = universe.getTeam(team);
		return t.isValid() ? ServerQuestData.get(t) : null;
	}

	@Override
	@Nullable
	public ServerQuestData getData(UUID player)
	{
		return getData(FTBLibAPI.getTeamID(player));
	}

	@Override
	public Collection<ServerQuestData> getAllData()
	{
		Collection<ForgeTeam> teams = universe.getTeams();
		List<ServerQuestData> list = new ArrayList<>(teams.size());

		for (ForgeTeam team : teams)
		{
			if (team.isValid())
			{
				list.add(ServerQuestData.get(team));
			}
		}

		return list;
	}

	@Override
	public void deleteObject(int id)
	{
		QuestObjectBase object = getBase(id);

		if (object != null)
		{
			pushUndo();
			File file = object.getFile();

			object.deleteChildren();
			object.deleteSelf();
			refreshIDMap();
			save();

			if (file != null)
			{
				FileUtils.deleteSafe(file);
			}
		}

		new MessageDeleteObjectResponse(id).sendToAll();
	}

	/** 每次会改动任务文件的操作前调用：记录一份快照并清空重做栈 */
	public void pushUndo()
	{
		undoStack.push(createSnapshot());
		redoStack.clear();

		while (undoStack.size() > MAX_UNDO)
		{
			undoStack.removeLast();
		}
	}

	public boolean undo()
	{
		if (undoStack.isEmpty())
		{
			return false;
		}

		redoStack.push(createSnapshot());
		applySnapshot(undoStack.pop());
		afterHistoryChange();
		return true;
	}

	public boolean redo()
	{
		if (redoStack.isEmpty())
		{
			return false;
		}

		undoStack.push(createSnapshot());
		applySnapshot(redoStack.pop());
		afterHistoryChange();
		return true;
	}

	/** 撤销/重做后：保存并把整份任务文件重新推给所有在线玩家 */
	private void afterHistoryChange()
	{
		clearCachedData();
		save();

		for (EntityPlayerMP player : universe.server.getPlayerList().getPlayers())
		{
			ServerQuestData.syncQuests(player);
		}
	}

	public void save()
	{
		shouldSave = true;
		universe.markDirty();
	}

	public void saveNow()
	{
		writeDataFull(getFolder());
	}

	public void unload()
	{
		if (shouldSave)
		{
			saveNow();
			shouldSave = false;
		}

		deleteChildren();
		deleteSelf();
	}
}