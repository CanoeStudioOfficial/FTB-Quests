package com.feed_the_beast.ftbquests.integration.thaumcraft;

import com.feed_the_beast.ftblib.lib.config.ConfigGroup;
import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.task.BooleanTaskData;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskData;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.capabilities.IPlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;

public class ThaumcraftResearchTask extends Task
{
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
		research = nbt.getString("research");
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
		research = data.readString();
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void getConfig(ConfigGroup config)
	{
		super.getConfig(config);
		config.addString("research", () -> research, v -> research = v.trim(), "").setDisplayName(new TextComponentTranslation("ftbquests.task.ftbquests.thaumcraft_research.research"));
	}

	@Override
	public String getAltTitle()
	{
		if (research.isEmpty())
		{
			return super.getAltTitle();
		}

		return I18n.format("ftbquests.task.ftbquests.thaumcraft_research") + ": " + TextFormatting.DARK_PURPLE + research;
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
