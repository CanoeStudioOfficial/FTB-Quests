package com.feed_the_beast.ftbquests.net.edit;

import com.feed_the_beast.ftblib.lib.gui.GuiWrapper;
import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftblib.lib.net.MessageToClient;
import com.feed_the_beast.ftblib.lib.net.NetworkWrapper;
import com.feed_the_beast.ftbquests.gui.AdvancementData;
import com.feed_the_beast.ftbquests.gui.GuiSelectAdvancementMap;
import com.feed_the_beast.ftbquests.util.AdvancementInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class MessageSyncAdvancementData extends MessageToClient
{
	private List<AdvancementInfo> entries = new ArrayList<>();

	public MessageSyncAdvancementData()
	{
	}

	public MessageSyncAdvancementData(Collection<AdvancementInfo> e)
	{
		entries.addAll(e);
	}

	@Override
	public NetworkWrapper getWrapper()
	{
		return FTBQuestsEditNetHandler.EDIT;
	}

	@Override
	public void writeData(DataOut data)
	{
		data.writeCollection(entries, AdvancementInfo.SERIALIZER);
	}

	@Override
	public void readData(DataIn data)
	{
		entries = new ArrayList<>(data.readCollection(AdvancementInfo.DESERIALIZER));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void onMessage()
	{
		AdvancementData.setServerEntries(entries);

		GuiScreen screen = Minecraft.getMinecraft().currentScreen;

		if (screen instanceof GuiWrapper && ((GuiWrapper) screen).getGui() instanceof GuiSelectAdvancementMap)
		{
			((GuiSelectAdvancementMap) ((GuiWrapper) screen).getGui()).reloadAdvancements();
		}
	}
}
