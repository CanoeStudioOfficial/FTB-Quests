package com.feed_the_beast.ftbquests.net.edit;

import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftblib.lib.net.MessageToServer;
import com.feed_the_beast.ftblib.lib.net.NetworkWrapper;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.quest.ServerQuestFile;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * 撤销/重做请求：服务端用快照还原整份任务文件，再把文件全量重同步给所有在线玩家。
 *
 * @author LatvianModder
 */
public class MessageUndoRedo extends MessageToServer
{
	private boolean undo;

	public MessageUndoRedo()
	{
	}

	public MessageUndoRedo(boolean u)
	{
		undo = u;
	}

	@Override
	public NetworkWrapper getWrapper()
	{
		return FTBQuestsEditNetHandler.EDIT;
	}

	@Override
	public void writeData(DataOut data)
	{
		data.writeBoolean(undo);
	}

	@Override
	public void readData(DataIn data)
	{
		undo = data.readBoolean();
	}

	@Override
	public void onMessage(EntityPlayerMP player)
	{
		if (FTBQuests.canEdit(player) && ServerQuestFile.INSTANCE != null)
		{
			if (undo)
			{
				ServerQuestFile.INSTANCE.undo();
			}
			else
			{
				ServerQuestFile.INSTANCE.redo();
			}
		}
	}
}
