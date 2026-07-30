package com.feed_the_beast.ftbquests.util;

import com.feed_the_beast.ftblib.lib.io.DataIn;
import com.feed_the_beast.ftblib.lib.io.DataOut;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.FrameType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

import javax.annotation.Nullable;

public class AdvancementInfo
{
	public static final DataOut.Serializer<AdvancementInfo> SERIALIZER = (data, info) -> info.writeData(data);
	public static final DataIn.Deserializer<AdvancementInfo> DESERIALIZER = data -> {
		AdvancementInfo info = new AdvancementInfo();
		info.readData(data);
		return info;
	};

	public String id = "";
	public String parentId = "";
	public ItemStack icon = ItemStack.EMPTY;
	public ITextComponent title = new TextComponentString("");
	public ITextComponent description = new TextComponentString("");
	public float x;
	public float y;
	public String frame = FrameType.TASK.name();
	public boolean hidden;
	public boolean done;
	public boolean started;
	public String progressText = "";

	@Nullable
	public static AdvancementInfo create(Advancement advancement, @Nullable AdvancementProgress progress)
	{
		DisplayInfo display = advancement.getDisplay();

		if (display == null)
		{
			return null;
		}

		AdvancementInfo info = new AdvancementInfo();
		info.id = advancement.getId().toString();
		info.parentId = advancement.getParent() == null ? "" : advancement.getParent().getId().toString();
		info.icon = display.getIcon().copy();
		info.title = display.getTitle() == null ? new TextComponentString(info.id) : display.getTitle();
		info.description = display.getDescription() == null ? new TextComponentString("") : display.getDescription();
		info.x = display.getX();
		info.y = display.getY();
		info.frame = (display.getFrame() == null ? FrameType.TASK : display.getFrame()).name();
		info.hidden = display.isHidden();

		if (progress != null)
		{
			info.done = progress.isDone();
			info.started = progress.hasProgress();
			info.progressText = progress.getProgressText();
		}

		return info;
	}

	public void writeData(DataOut data)
	{
		data.writeString(id);
		data.writeString(parentId);
		data.writeItemStack(icon);
		data.writeTextComponent(title == null ? new TextComponentString("") : title);
		data.writeTextComponent(description == null ? new TextComponentString("") : description);
		data.writeFloat(x);
		data.writeFloat(y);
		data.writeString(frame);
		data.writeBoolean(hidden);
		data.writeBoolean(done);
		data.writeBoolean(started);
		data.writeString(progressText);
	}

	public void readData(DataIn data)
	{
		id = data.readString();
		parentId = data.readString();
		icon = data.readItemStack();
		title = data.readTextComponent();
		description = data.readTextComponent();
		x = data.readFloat();
		y = data.readFloat();
		frame = data.readString();
		hidden = data.readBoolean();
		done = data.readBoolean();
		started = data.readBoolean();
		progressText = data.readString();
	}

	public String getTitle()
	{
		return title == null ? id : title.getFormattedText();
	}

	public String getDescription()
	{
		return description == null ? "" : description.getFormattedText();
	}

	public FrameType getFrame()
	{
		try
		{
			return FrameType.valueOf(frame);
		}
		catch (RuntimeException ex)
		{
			return FrameType.TASK;
		}
	}
}
