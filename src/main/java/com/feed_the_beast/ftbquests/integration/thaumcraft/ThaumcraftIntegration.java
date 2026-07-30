package com.feed_the_beast.ftbquests.integration.thaumcraft;

import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftbquests.net.edit.FTBQuestsEditNetHandler;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ThaumcraftIntegration
{
	public static TaskType RESEARCH_TASK;

	public static void preInit()
	{
		MinecraftForge.EVENT_BUS.register(ThaumcraftIntegration.class);
		FTBQuestsEditNetHandler.EDIT.register(new MessageImportThaumcraftResearchCategory());
	}

	@SubscribeEvent
	public static void registerTasks(RegistryEvent.Register<TaskType> event)
	{
		event.getRegistry().register(RESEARCH_TASK = new TaskType(ThaumcraftResearchTask::new).setRegistryName("thaumcraft_research").setIcon(Icon.getIcon("thaumcraft:items/thaumonomicon")));
	}
}
