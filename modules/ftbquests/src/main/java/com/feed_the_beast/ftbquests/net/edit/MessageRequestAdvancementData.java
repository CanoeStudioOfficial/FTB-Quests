package com.feed_the_beast.ftbquests.net.edit;

import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftblib.lib.net.MessageToServer;
import com.feed_the_beast.ftblib.lib.net.NetworkWrapper;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.util.AdvancementInfo;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.ArrayList;
import java.util.List;

public class MessageRequestAdvancementData extends MessageToServer
{
	@Override
	public NetworkWrapper getWrapper()
	{
		return FTBQuestsEditNetHandler.EDIT;
	}

	@Override
	public void writeData(DataOut data)
	{
	}

	@Override
	public void readData(DataIn data)
	{
	}

	@Override
	public void onMessage(EntityPlayerMP player)
	{
		if (!FTBQuests.canEdit(player))
		{
			return;
		}

		List<AdvancementInfo> entries = new ArrayList<>();

		for (Advancement advancement : player.server.getAdvancementManager().getAdvancements())
		{
			AdvancementInfo info = AdvancementInfo.create(advancement, player.getAdvancements().getProgress(advancement));

			if (info != null)
			{
				entries.add(info);
			}
		}

		new MessageSyncAdvancementData(entries).sendTo(player);
	}
}
