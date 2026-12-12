package com.feed_the_beast.ftblib.lib.icon;

import com.feed_the_beast.ftblib.lib.client.IPixelBuffer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Image icon that is made of a main texture slice and any amount of child slices
 *
 * @author LatvianModder
 */
public class EntityImageIcon extends Icon
{
	public static class Slice
	{
		public final int x, y, width, height;

		public Slice(int x, int y, int width, int height)
		{
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
		}
	}

	public static class Offset
	{
		public final int x, y;

		public Offset(int x, int y)
		{
			this.x = x;
			this.y = y;
		}
	}

	public static class ChildIconData
	{
		@Nullable
		public final ResourceLocation texture;
		public final Slice slice;
		@Nullable
		public final Offset offset;

		public ChildIconData(@Nullable ResourceLocation texture, Slice slice, @Nullable Offset offset)
		{
			this.texture = texture;
			this.slice = slice;
			this.offset = offset;
		}
	}

	private final Icon mainIcon;
	private final List<Icon> childIcons;
	@Nullable
	private final Slice mainSlice;
	private final List<ChildIconData> children;
	private final Color4I color;

	public EntityImageIcon(ResourceLocation mainTexture, @Nullable Slice mainSlice, List<ChildIconData> children)
	{
		this(mainTexture, mainSlice, children, Color4I.WHITE);
	}

	public EntityImageIcon(ResourceLocation mainTexture, @Nullable Slice mainSlice, List<ChildIconData> children, Color4I color)
	{
		this.mainSlice = mainSlice;
		this.children = children;
		this.color = color;
		mainIcon = createIcon(mainTexture, mainSlice);
		childIcons = new ArrayList<>(children.size());

		for (ChildIconData child : children)
		{
			childIcons.add(createIcon(child.texture == null ? mainTexture : child.texture, child.slice));
		}
	}

	private EntityImageIcon(Icon mainIcon, List<Icon> childIcons, @Nullable Slice mainSlice, List<ChildIconData> children, Color4I color)
	{
		this.mainIcon = mainIcon;
		this.childIcons = childIcons;
		this.mainSlice = mainSlice;
		this.children = children;
		this.color = color;
	}

	private static Icon createIcon(ResourceLocation texture, @Nullable Slice slice)
	{
		ImageIcon icon = new ImageIcon(texture);

		if (slice == null)
		{
			return icon;
		}

		IPixelBuffer buffer = icon.createPixelBuffer();

		if (buffer == null)
		{
			return icon;
		}

		return icon.withUV(slice.x, slice.y, slice.width, slice.height, buffer.getWidth(), buffer.getHeight());
	}

	public int getDrawWidth(int defWidth)
	{
		return mainSlice == null ? defWidth : mainSlice.width;
	}

	public int getDrawHeight(int defHeight)
	{
		return mainSlice == null ? defHeight : mainSlice.height;
	}

	public Icon getMainIcon()
	{
		return mainIcon;
	}

	public List<Icon> getChildIcons()
	{
		return childIcons;
	}

	public Color4I getColor()
	{
		return color;
	}

	@Override
	public Icon copy()
	{
		return new EntityImageIcon(mainIcon, childIcons, mainSlice, children, color);
	}

	@Override
	public Icon withColor(Color4I newColor)
	{
		return new EntityImageIcon(mainIcon, childIcons, mainSlice, children, newColor);
	}

	@Override
	public boolean isEmpty()
	{
		return mainIcon.isEmpty();
	}

	@Override
	public String toString()
	{
		return mainIcon.toString();
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void draw(int x, int y, int w, int h)
	{
		int drawWidth = getDrawWidth(w);
		int drawHeight = getDrawHeight(h);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0);
		GlStateManager.scale((float) w / drawWidth, (float) h / drawHeight, 1F);

		colorize(mainIcon).draw(0, 0, drawWidth, drawHeight);

		for (int i = 0; i < childIcons.size(); i++)
		{
			ChildIconData child = children.get(i);

			GlStateManager.pushMatrix();

			if (child.offset != null)
			{
				GlStateManager.translate(child.offset.x, child.offset.y, 0);
			}

			colorize(childIcons.get(i)).draw(0, 0, child.slice.width, child.slice.height);
			GlStateManager.popMatrix();
		}

		GlStateManager.popMatrix();
	}

	private Icon colorize(Icon icon)
	{
		return color.equals(Color4I.WHITE) ? icon : icon.withColor(color);
	}
}
