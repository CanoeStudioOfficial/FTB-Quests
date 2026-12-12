package com.feed_the_beast.ftbquests.integration.thaumcraft;

import com.feed_the_beast.ftblib.lib.config.ConfigGroup;
import com.feed_the_beast.ftblib.lib.config.ConfigString;
import com.feed_the_beast.ftblib.lib.config.ConfigValueInstance;
import com.feed_the_beast.ftblib.lib.gui.IOpenableGui;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.icon.ItemIcon;
import com.feed_the_beast.ftblib.lib.item.ItemStackSerializer;
import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftblib.lib.util.misc.MouseButton;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.task.BooleanTaskData;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskData;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import net.minecraft.block.Block;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;

import javax.annotation.Nullable;

public class ThaumcraftResearchTask extends Task
{
	private static final Icon THAUMONOMICON_ICON = Icon.getIcon("thaumcraft:items/thaumonomicon");

	public String research = "";

	public ThaumcraftResearchTask(Quest quest)
	{
		super(quest);
	}

	@Override
	public TaskType getType()
	{
		return ThaumcraftIntegration.RESEARCH_TASK;
	}

	@Override
	public void writeData(NBTTagCompound nbt)
	{
		super.writeData(nbt);
		nbt.setString("research", research);
	}

	@Override
	public void readData(NBTTagCompound nbt)
	{
		super.readData(nbt);
		setResearch(nbt.getString("research"));
	}

	@Override
	public void writeNetData(DataOut data)
	{
		super.writeNetData(data);
		data.writeString(research);
	}

	@Override
	public void readNetData(DataIn data)
	{
		super.readNetData(data);
		setResearch(data.readString());
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void getConfig(ConfigGroup config)
	{
		super.getConfig(config);
		config.add("research", new ConfigResearchString(), new ConfigString(""))
				.setDisplayName(new TextComponentTranslation("ftbquests.task.ftbquests.thaumcraft_research.research"))
				.setInfo(new TextComponentTranslation("ftbquests.task.ftbquests.thaumcraft_research.research.info"))
				.setIcon(getAltIcon());
	}

	@Override
	public String getAltTitle()
	{
		String researchKey = research.trim();

		if (researchKey.isEmpty())
		{
			return super.getAltTitle();
		}

		ResearchEntry entry = getDisplayResearch(researchKey);
		String title = entry == null ? researchKey : getResearchName(entry);

		if (entry != null && !entry.getKey().equals(researchKey))
		{
			title += " (" + researchKey + ")";
		}

		return I18n.format("ftbquests.task.ftbquests.thaumcraft_research") + ": " + TextFormatting.DARK_PURPLE + title;
	}

	@Override
	public Icon getAltIcon()
	{
		ResearchEntry entry = getDisplayResearch(research.trim());
		return entry == null ? super.getAltIcon() : getResearchIcon(entry);
	}

	@Override
	public int autoSubmitOnPlayerTick()
	{
		return 5;
	}

	@Override
	public TaskData createData(QuestData data)
	{
		return new Data(this, data);
	}

	public void setResearch(String value)
	{
		research = value == null ? "" : value.trim();
		clearCachedData();
	}

	@SideOnly(Side.CLIENT)
	private class ConfigResearchString extends ConfigString.SimpleString
	{
		private ConfigResearchString()
		{
			super(() -> research, ThaumcraftResearchTask.this::setResearch, null);
		}

		@Override
		public void onClicked(IOpenableGui gui, ConfigValueInstance inst, MouseButton button, Runnable callback)
		{
			if (!inst.getCanEdit())
			{
				return;
			}

			if (!button.isLeft())
			{
				super.onClicked(gui, inst, button, callback);
				return;
			}

			new GuiSelectThaumcraftResearchMap(gui, value -> {
				setString(value);
				callback.run();
			}, getString()).openGui();
		}
	}

	@Nullable
	private static ResearchEntry getDisplayResearch(String researchKey)
	{
		ResearchEntry entry = ResearchCategories.getResearch(researchKey);

		if (entry != null)
		{
			return entry;
		}

		int stageIndex = researchKey.indexOf('@');

		if (stageIndex > 0 && researchKey.indexOf('&') == -1 && researchKey.indexOf('|') == -1)
		{
			return ResearchCategories.getResearch(researchKey.substring(0, stageIndex));
		}

		return null;
	}

	@SideOnly(Side.CLIENT)
	public static String getResearchName(ResearchEntry entry)
	{
		String name = entry.getLocalizedName();

		if (name == null || name.isEmpty())
		{
			name = entry.getName();
		}

		return name == null || name.isEmpty() ? entry.getKey() : name;
	}

	@SideOnly(Side.CLIENT)
	public static Icon getResearchIcon(ResearchEntry entry)
	{
		if (entry != null && entry.getIcons() != null)
		{
			for (Object object : entry.getIcons())
			{
				Icon icon = getResearchIcon(object);

				if (!icon.isEmpty())
				{
					return icon;
				}
			}
		}

		return THAUMONOMICON_ICON;
	}

	@SideOnly(Side.CLIENT)
	private static Icon getResearchIcon(Object object)
	{
		if (object instanceof Icon)
		{
			return (Icon) object;
		}
		else if (object instanceof ItemStack)
		{
			return ItemIcon.getItemIcon((ItemStack) object);
		}
		else if (object instanceof Item)
		{
			return ItemIcon.getItemIcon((Item) object);
		}
		else if (object instanceof Block)
		{
			return ItemIcon.getItemIcon((Block) object);
		}
		else if (object instanceof Aspect)
		{
			return getResourceIcon(((Aspect) object).getImage());
		}
		else if (object instanceof ResourceLocation)
		{
			return getResourceIcon((ResourceLocation) object);
		}
		else if (object instanceof String)
		{
			return getStringIcon((String) object);
		}

		return Icon.EMPTY;
	}

	@SideOnly(Side.CLIENT)
	private static Icon getResourceIcon(ResourceLocation location)
	{
		return location == null ? Icon.EMPTY : getStringIcon(location.toString());
	}

	@SideOnly(Side.CLIENT)
	private static Icon getStringIcon(String icon)
	{
		icon = icon.trim();

		if (icon.isEmpty())
		{
			return Icon.EMPTY;
		}
		else if (icon.startsWith("focus:"))
		{
			return getFocusIcon(icon.substring(6));
		}
		else if (icon.startsWith("item:"))
		{
			return getItemStringIcon(icon.substring(5));
		}
		else if (icon.endsWith(".png") || icon.endsWith(".jpg") || icon.indexOf('/') != -1)
		{
			return Icon.getIcon(icon);
		}

		return getItemStringIcon(icon);
	}

	@SideOnly(Side.CLIENT)
	private static Icon getItemStringIcon(String icon)
	{
		ItemStack stack = ItemStackSerializer.parseItem(icon);

		if (stack.isEmpty() && icon.indexOf(';') != -1)
		{
			stack = ItemStackSerializer.parseItem(icon.replace(';', ' '));
		}

		return stack.isEmpty() ? Icon.EMPTY : ItemIcon.getItemIcon(stack);
	}

	@SideOnly(Side.CLIENT)
	private static Icon getFocusIcon(String focusKey)
	{
		if (focusKey.isEmpty())
		{
			return Icon.EMPTY;
		}

		ResourceLocation location = FocusEngine.getElementIcon(focusKey);

		if (location != null)
		{
			return getResourceIcon(location);
		}

		int index = focusKey.lastIndexOf('.');
		String path = index == -1 ? focusKey : focusKey.substring(index + 1);

		if (path.equals("SPLITTARGET"))
		{
			path = "split_target";
		}
		else if (path.equals("SPLITTRAJECTORY"))
		{
			path = "split_trajectory";
		}
		else
		{
			path = path.toLowerCase();
		}

		return Icon.getIcon("thaumcraft:textures/foci/" + path + ".png");
	}

	public static class Data extends BooleanTaskData<ThaumcraftResearchTask>
	{
		private Data(ThaumcraftResearchTask task, QuestData data)
		{
			super(task, data);
		}

		@Override
		public boolean canSubmit(EntityPlayerMP player)
		{
			String research = task.research.trim();

			if (research.isEmpty())
			{
				return false;
			}

			IPlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
			return knowledge != null && ThaumcraftCapabilities.knowsResearchStrict(player, research);
		}
	}
}
