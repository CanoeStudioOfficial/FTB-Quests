package com.feed_the_beast.ftbquests.gui;

import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.icon.ItemIcon;
import com.feed_the_beast.ftbquests.net.edit.MessageRequestAdvancementData;
import com.feed_the_beast.ftbquests.util.AdvancementInfo;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancementManager;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class AdvancementData
{
	private static final List<AdvancementInfo> SERVER_ENTRIES = new ArrayList<>();
	private static boolean hasServerEntries;
	private static boolean waitingForServerEntries;
	private static long serverEntriesVersion;

	public static class TabData
	{
		public final String id;
		public final String name;
		public final Icon icon;
		public final List<EntryData> entries;
		private final Map<String, EntryData> entriesById;
		public float minX;
		public float minY;
		public float maxX;
		public float maxY;

		private TabData(AdvancementInfo root)
		{
			id = root.id;
			name = root.getTitle();
			icon = getAdvancementIcon(root);
			entries = new ArrayList<>();
			entriesById = new HashMap<>();
			minX = Float.MAX_VALUE;
			minY = Float.MAX_VALUE;
			maxX = -Float.MAX_VALUE;
			maxY = -Float.MAX_VALUE;
		}

		private void add(AdvancementInfo info)
		{
			EntryData entry = new EntryData(info, this);
			entries.add(entry);
			entriesById.put(entry.id, entry);
			minX = Math.min(minX, info.x);
			minY = Math.min(minY, info.y);
			maxX = Math.max(maxX, info.x);
			maxY = Math.max(maxY, info.y);
		}

		private void finish()
		{
			entries.sort((o1, o2) -> {
				int i = Float.compare(o1.y, o2.y);

				if (i == 0)
				{
					i = Float.compare(o1.x, o2.x);
				}

				return i == 0 ? o1.name.compareToIgnoreCase(o2.name) : i;
			});

			if (entries.isEmpty())
			{
				minX = 0F;
				minY = 0F;
				maxX = 0F;
				maxY = 0F;
			}
		}
	}

	public static class EntryData
	{
		public final TabData tab;
		public final String id;
		public final String parentId;
		public final String name;
		public final String description;
		public final Icon icon;
		public final float x;
		public final float y;
		public final net.minecraft.advancements.FrameType frame;
		public final boolean hidden;
		public final boolean done;
		public final boolean started;
		public final String progressText;

		private EntryData(AdvancementInfo info, TabData t)
		{
			tab = t;
			id = info.id;
			parentId = info.parentId;
			name = info.getTitle();
			description = info.getDescription();
			icon = getAdvancementIcon(info);
			x = info.x;
			y = info.y;
			frame = info.getFrame();
			hidden = info.hidden;
			done = info.done;
			started = info.started;
			progressText = info.progressText == null ? "" : info.progressText;
		}
	}

	public static boolean beginServerEntriesRequest()
	{
		if (Minecraft.getMinecraft().getIntegratedServer() != null || getClientManager() == null)
		{
			return false;
		}

		SERVER_ENTRIES.clear();
		hasServerEntries = false;
		waitingForServerEntries = true;
		serverEntriesVersion++;
		return true;
	}

	public static void sendServerEntriesRequest()
	{
		if (!waitingForServerEntries)
		{
			return;
		}

		new MessageRequestAdvancementData().sendToServer();
	}

	public static void setServerEntries(Collection<AdvancementInfo> entries)
	{
		SERVER_ENTRIES.clear();
		SERVER_ENTRIES.addAll(entries);
		hasServerEntries = true;
		waitingForServerEntries = false;
		serverEntriesVersion++;
	}

	public static boolean isWaitingForServerEntries()
	{
		return waitingForServerEntries;
	}

	public static long getServerEntriesVersion()
	{
		return serverEntriesVersion;
	}

	public static List<TabData> collectTabs()
	{
		List<TabData> integratedTabs = collectIntegratedServerTabs();

		if (integratedTabs != null)
		{
			return integratedTabs;
		}

		if (hasServerEntries)
		{
			return collectTabs(SERVER_ENTRIES);
		}

		return collectClientTabs();
	}

	public static int findTabIndex(List<TabData> tabs, String advancementId)
	{
		for (int i = 0; i < tabs.size(); i++)
		{
			for (EntryData entry : tabs.get(i).entries)
			{
				if (entry.id.equals(advancementId))
				{
					return i;
				}
			}
		}

		return 0;
	}

	@Nullable
	public static AdvancementInfo getAdvancementInfo(String advancementId)
	{
		if (advancementId == null || advancementId.trim().isEmpty())
		{
			return null;
		}

		String id = advancementId.trim();
		AdvancementInfo info = getIntegratedServerInfo(id);

		if (info != null)
		{
			return info;
		}

		for (AdvancementInfo entry : SERVER_ENTRIES)
		{
			if (entry.id.equals(id))
			{
				return entry;
			}
		}

		Advancement advancement = getClientAdvancement(id);
		return advancement == null ? null : AdvancementInfo.create(advancement, getClientProgress(id));
	}

	public static Icon getAdvancementIcon(AdvancementInfo info)
	{
		return info.icon.isEmpty() ? Icon.EMPTY : ItemIcon.getItemIcon(info.icon);
	}

	@Nullable
	public static EntryData getEntry(TabData tab, String id)
	{
		return tab.entriesById.get(id);
	}

	@Nullable
	public static EntryData getVisibleParent(TabData tab, EntryData data)
	{
		String parentId = data.parentId;

		while (parentId != null && !parentId.isEmpty())
		{
			EntryData entry = getEntry(tab, parentId);

			if (entry != null)
			{
				return entry;
			}

			break;
		}

		return null;
	}

	private static List<TabData> collectTabs(Collection<AdvancementInfo> entries)
	{
		Map<String, AdvancementInfo> entriesById = new HashMap<>();
		Map<String, List<AdvancementInfo>> childrenByParent = new HashMap<>();

		for (AdvancementInfo entry : entries)
		{
			entriesById.put(entry.id, entry);
			childrenByParent.computeIfAbsent(entry.parentId, k -> new ArrayList<>()).add(entry);
		}

		List<TabData> tabs = new ArrayList<>();

		for (AdvancementInfo root : entries)
		{
			if (!root.parentId.isEmpty() && entriesById.containsKey(root.parentId))
			{
				continue;
			}

			TabData tab = new TabData(root);
			addAdvancement(tab, root, childrenByParent);
			tab.finish();
			tabs.add(tab);
		}

		tabs.sort((o1, o2) -> o1.name.compareToIgnoreCase(o2.name));
		return tabs;
	}

	private static void addAdvancement(TabData tab, AdvancementInfo info, Map<String, List<AdvancementInfo>> childrenByParent)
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

	@Nullable
	private static List<TabData> collectIntegratedServerTabs()
	{
		IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();

		if (server == null)
		{
			return null;
		}

		List<AdvancementInfo> entries = new ArrayList<>();
		EntityPlayerMP player = Minecraft.getMinecraft().player == null ? null : server.getPlayerList().getPlayerByUUID(Minecraft.getMinecraft().player.getUniqueID());

		for (Advancement advancement : server.getAdvancementManager().getAdvancements())
		{
			AdvancementProgress progress = player == null ? null : player.getAdvancements().getProgress(advancement);
			AdvancementInfo info = AdvancementInfo.create(advancement, progress);

			if (info != null)
			{
				entries.add(info);
			}
		}

		return collectTabs(entries);
	}

	private static List<TabData> collectClientTabs()
	{
		ClientAdvancementManager manager = getClientManager();
		List<AdvancementInfo> entries = new ArrayList<>();

		if (manager == null)
		{
			return new ArrayList<>();
		}

		for (Advancement advancement : manager.getAdvancementList().getAdvancements())
		{
			AdvancementInfo info = AdvancementInfo.create(advancement, getClientProgress(advancement.getId().toString()));

			if (info != null)
			{
				entries.add(info);
			}
		}

		return collectTabs(entries);
	}

	@Nullable
	private static AdvancementInfo getIntegratedServerInfo(String advancementId)
	{
		IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();

		if (server == null)
		{
			return null;
		}

		try
		{
			Advancement advancement = server.getAdvancementManager().getAdvancement(new ResourceLocation(advancementId));

			if (advancement == null)
			{
				return null;
			}

			EntityPlayerMP player = Minecraft.getMinecraft().player == null ? null : server.getPlayerList().getPlayerByUUID(Minecraft.getMinecraft().player.getUniqueID());
			AdvancementProgress progress = player == null ? null : player.getAdvancements().getProgress(advancement);
			return AdvancementInfo.create(advancement, progress);
		}
		catch (RuntimeException ex)
		{
			return null;
		}
	}

	@Nullable
	private static Advancement getClientAdvancement(String advancementId)
	{
		ClientAdvancementManager manager = getClientManager();

		if (manager == null)
		{
			return null;
		}

		try
		{
			return manager.getAdvancementList().getAdvancement(new ResourceLocation(advancementId));
		}
		catch (RuntimeException ex)
		{
			return null;
		}
	}

	@Nullable
	private static AdvancementProgress getClientProgress(String advancementId)
	{
		Advancement advancement = getClientAdvancement(advancementId);
		ClientAdvancementManager manager = getClientManager();
		return advancement == null || manager == null ? null : manager.advancementToProgress.get(advancement);
	}

	@Nullable
	private static ClientAdvancementManager getClientManager()
	{
		NetHandlerPlayClient connection = Minecraft.getMinecraft().getConnection();
		return connection == null ? null : connection.getAdvancementManager();
	}
}
