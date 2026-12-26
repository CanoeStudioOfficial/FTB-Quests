package com.feed_the_beast.ftbquests.client.mui;

import com.feed_the_beast.ftblib.lib.gui.GuiHelper;
import com.feed_the_beast.ftblib.lib.icon.Color4I;
import com.feed_the_beast.ftblib.lib.icon.Icon;
import com.feed_the_beast.ftblib.lib.icon.ImageIcon;
import com.feed_the_beast.ftbquests.FTBQuests;
import com.feed_the_beast.ftbquests.client.ClientQuestFile;
import com.feed_the_beast.ftbquests.client.LangIcons;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.ChapterImage;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.QuestObject;
import com.feed_the_beast.ftbquests.quest.QuestShape;
import com.feed_the_beast.ftbquests.quest.theme.property.ThemeProperties;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.UUID;

import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.fill;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.frame;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.icon;
import static com.feed_the_beast.ftbquests.client.mui.QuestTreeDraw.inRect;

/**
 * 任务画布的绘制：章节图片、依赖线和任务节点。
 * <p>
 * 全部是无状态静态方法，只读取 {@link QuestTreeScreen} 的缩放/滚动/选中状态，
 * 不持有任何数据，所以服务端同步后不需要重建任何东西。
 */
@SideOnly(Side.CLIENT)
final class QuestTreeCanvas
{
	private static final Color4I WHITE = Color4I.WHITE;
	private static final Color4I BLACK = Color4I.rgb(0x000000);
	private static final ImageIcon DEFAULT_DEPENDENCY_LINE_TEXTURE = (ImageIcon) Icon.getIcon(FTBQuests.MOD_ID + ":textures/gui/dependency.png");

	private QuestTreeCanvas()
	{
	}

	static void draw(QuestTreeScreen s, int mx, int my)
	{
		// 画布本身透明，露出主题背景（和原版 GuiQuestTree 一致）
		drawImages(s);
		drawDependencyLines(s);

		for (Quest quest : s.quests)
		{
			int[] r = s.questRect(quest);

			if (r[0] + r[2] < s.canvasX() - 64 || r[0] > s.canvasX() + s.canvasW() + 64 || r[1] + r[3] < s.canvasY() - 64 || r[1] > s.canvasY() + s.canvasH() + 64)
			{
				continue;
			}

			drawNode(s, quest, r, mx, my);
		}
	}

	/** 章节图片：和任务节点用同一套坐标映射，按 rotation 旋转绘制。 */
	static void drawImages(QuestTreeScreen s)
	{
		Chapter chapter = s.selectedChapter();

		if (chapter == null || chapter.images.isEmpty())
		{
			return;
		}

		double bs = s.nodeSize();
		double bp = s.nodeSpacing();

		for (ChapterImage image : chapter.images)
		{
			if (image.dev && !QuestTreeScreen.canEdit())
			{
				continue;
			}

			int[] r = imageRect(s, image, bs, bp);

			if (r[2] <= 0 || r[3] <= 0)
			{
				continue;
			}

			if (image.image == null || image.image.isEmpty())
			{
				fill(r[0], r[1], r[2], r[3], WHITE.withAlpha(30));
			}
			else
			{
				GlStateManager.pushMatrix();
				GlStateManager.translate(r[0] + r[2] / 2F, r[1] + r[3] / 2F, 0F);
				GlStateManager.rotate((float) image.rotation, 0F, 0F, 1F);
				GlStateManager.scale(r[2] * 0.5F, r[3] * 0.5F, 1F);
				icon(LangIcons.get(image.image), -1, -1, 2, 2);
				GlStateManager.popMatrix();
			}

			// 选中时和任务节点一样用呼吸描边
			if (s.selected.contains(image))
			{
				int alpha = (int) (190D + Math.sin(System.currentTimeMillis() * 0.003D) * 50D);
				frame(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, WHITE.withAlpha(MathHelper.clamp(alpha, 0, 255)));
			}
		}
	}

	static int[] imageRect(QuestTreeScreen s, ChapterImage image, double bs, double bp)
	{
		int x = (int) Math.round(s.canvasX() + (image.x - image.width / 2D) * (bs + bp) + bp / 2D - s.scrollX);
		int y = (int) Math.round(s.canvasY() + (image.y - image.height / 2D) * (bs + bp) + bp / 2D - s.scrollY);
		return new int[] {x, y, (int) Math.round(bs * image.width), (int) Math.round(bs * image.height)};
	}

	@Nullable
	static ChapterImage imageAt(QuestTreeScreen s, int mx, int my)
	{
		Chapter chapter = s.selectedChapter();

		if (chapter == null || chapter.images.isEmpty())
		{
			return null;
		}

		double bs = s.nodeSize();
		double bp = s.nodeSpacing();

		for (int i = chapter.images.size() - 1; i >= 0; i--)
		{
			ChapterImage image = chapter.images.get(i);

			if (image.dev && !QuestTreeScreen.canEdit())
			{
				continue;
			}

			int[] r = imageRect(s, image, bs, bp);

			if (inRect(mx, my, r[0], r[1], r[2], r[3]))
			{
				return image;
			}
		}

		return null;
	}

	static void drawNode(QuestTreeScreen s, Quest quest, int[] r, int mx, int my)
	{
		QuestData data = QuestTreeScreen.data();
		boolean cantStart = data == null || !quest.canStartTasks(data);
		Color4I outline = outlineColor(s, quest);
		QuestShape shape = null;

		if (!QuestShape.MAP.isEmpty())
		{
			shape = QuestShape.get(quest.getShape());
		}

		// ButtonQuest.draw 的三层形状：底形 + 半透明白内衬 + 状态色描边
		if (shape == null)
		{
			fill(r[0], r[1], r[2], r[3], Color4I.DARK_GRAY);
			frame(r[0], r[1], r[2], r[3], outline);
		}
		else
		{
			icon(shape.shape.withColor(Color4I.DARK_GRAY), r[0], r[1], r[2], r[3]);
			icon(shape.background.withColor(WHITE.withAlpha(150)), r[0], r[1], r[2], r[3]);
			icon(shape.outline.withColor(outline), r[0], r[1], r[2], r[3]);
		}

		int iconSize = Math.max(4, r[2] * 2 / 3);
		icon(LangIcons.get(quest.getIcon()), r[0] + (r[2] - iconSize) / 2, r[1] + (r[3] - iconSize) / 2, iconSize, iconSize);
		// 正在查看 / 选中的任务：白色呼吸描边（和原版一样用正弦调制 alpha）
		if (quest == s.detail.viewed || s.movingQuest == quest || s.selected.contains(quest))
		{
			int alpha = (int) (190D + Math.sin(System.currentTimeMillis() * 0.003D) * 50D);
			Color4I glow = WHITE.withAlpha(MathHelper.clamp(alpha, 0, 255));

			if (shape == null)
			{
				frame(r[0], r[1], r[2], r[3], glow);
			}
			else
			{
				icon(shape.outline.withColor(glow), r[0], r[1], r[2], r[3]);
				icon(shape.background.withColor(glow), r[0], r[1], r[2], r[3]);
			}
		}

		// 未解锁任务整体压暗
		if (cantStart)
		{
			if (shape == null)
			{
				fill(r[0], r[1], r[2], r[3], BLACK.withAlpha(100));
			}
			else
			{
				icon(shape.shape.withColor(BLACK.withAlpha(100)), r[0], r[1], r[2], r[3]);
			}
		}

		// 悬停：形状高亮（原版用 shape.shape 纯白 alpha100，不是额外画方框）
		if (quest != s.detail.viewed && inRect(mx, my, r[0], r[1], r[2], r[3]))
		{
			if (shape == null)
			{
				frame(r[0], r[1], r[2], r[3], WHITE.withAlpha(100));
			}
			else
			{
				icon(shape.shape.withColor(WHITE.withAlpha(100)), r[0], r[1], r[2], r[3]);
			}
		}

		Icon badge = questBadge(quest);

		if (badge != null && !badge.isEmpty())
		{
			int badgeSize = Math.max(5, r[2] / 2);
			icon(badge, r[0] + r[2] - badgeSize, r[1], badgeSize, badgeSize);
		}
	}

	@Nullable
	static Icon questBadge(Quest quest)
	{
		QuestData data = QuestTreeScreen.data();
		UUID uuid = QuestTreeScreen.playerId();

		if (data != null && quest.isComplete(data))
		{
			if (uuid != null && quest.hasUnclaimedRewards(uuid, data, true))
			{
				return ThemeProperties.ALERT_ICON.get();
			}

			return ThemeProperties.CHECK_ICON.get();
		}

		if (ClientQuestFile.exists() && ClientQuestFile.INSTANCE.pinnedQuests.contains(quest.id))
		{
			return ThemeProperties.PIN_ICON_ON.get();
		}

		return null;
	}

	static Color4I outlineColor(QuestTreeScreen s, Quest quest)
	{
		QuestData data = QuestTreeScreen.data();
		Chapter theme = s.selectedChapter() == null ? quest.chapter : s.selectedChapter();

		if (data == null)
		{
			// 原版 ButtonQuest：默认描边就是白色半透明
			return WHITE.withAlpha(150);
		}

		if (!quest.canStartTasks(data))
		{
			return ThemeProperties.QUEST_LOCKED_COLOR.get(theme);
		}

		int progress = quest.getRelativeProgress(data);

		if (progress >= 100)
		{
			return ThemeProperties.QUEST_COMPLETED_COLOR.get(theme);
		}

		if (progress > 0)
		{
			return ThemeProperties.QUEST_STARTED_COLOR.get(theme);
		}

		return WHITE.withAlpha(150);
	}

	/** 依赖线：和 PanelQuests 一样用 dependency.png 贴图拉长的四边形，而不是点阵。 */
	static void drawDependencyLines(QuestTreeScreen s)
	{
		Chapter chapter = s.selectedChapter();

		if (chapter == null || s.quests.isEmpty())
		{
			return;
		}

		Icon texture = ThemeProperties.DEPENDENCY_LINE_TEXTURE.get(chapter);

		QuestData data = QuestTreeScreen.data();
		Quest viewed = s.detail.viewed;
		double thickness = s.zoom * ThemeProperties.DEPENDENCY_LINE_THICKNESS.get(chapter) / 4D * 3D;

		if (thickness < 0.5D)
		{
			thickness = 0.5D;
		}

		double time = -(System.currentTimeMillis() * 0.001D);
		double mu = (time * ThemeProperties.DEPENDENCY_LINE_UNSELECTED_SPEED.get(chapter)) % 1D;
		double ms = (time * ThemeProperties.DEPENDENCY_LINE_SELECTED_SPEED.get(chapter)) % 1D;

		Tessellator tessellator = Tessellator.getInstance();
		BufferBuilder buffer = tessellator.getBuffer();

		GlStateManager.pushMatrix();
		GuiHelper.setupDrawing();
		GlStateManager.enableBlend();
		GlStateManager.enableTexture2D();
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		GlStateManager.shadeModel(GL11.GL_SMOOTH);
		GlStateManager.color(1F, 1F, 1F, 1F);

		if (texture instanceof ImageIcon)
		{
			((ImageIcon) texture).bindTexture();
		}
		else
		{
			DEFAULT_DEPENDENCY_LINE_TEXTURE.bindTexture();
		}

		for (Quest quest : s.quests)
		{
			if (quest.hideDependencyLines)
			{
				continue;
			}

			boolean unavailable = data == null || !quest.canStartTasks(data);
			boolean complete = !unavailable && data != null && quest.isComplete(data);
			int[] to = s.questRect(quest);

			for (QuestObject dependency : quest.dependencies)
			{
				if (!(dependency instanceof Quest) || !s.quests.contains(dependency))
				{
					continue;
				}

				Quest from = (Quest) dependency;

				// 和原版一致：和正在查看的任务相关的线放到第二遍用高亮色画
				if (from == viewed || quest == viewed)
				{
					continue;
				}

				Color4I color;

				if (complete)
				{
					color = ThemeProperties.DEPENDENCY_LINE_COMPLETED_COLOR.get(chapter);
				}
				else
				{
					color = Color4I.hsb(from.id / 1000F, 0.2F, unavailable ? 0.3F : 0.8F).withAlpha(180);
				}

				drawDependencyLine(buffer, tessellator, s.questRect(from), to, thickness, color, mu);
			}
		}

		if (viewed != null)
		{
			for (Quest quest : s.quests)
			{
				if (quest.hideDependencyLines)
				{
					continue;
				}

				for (QuestObject dependency : quest.dependencies)
				{
					if (!(dependency instanceof Quest) || !s.quests.contains(dependency))
					{
						continue;
					}

					Quest from = (Quest) dependency;
					boolean requires = quest == viewed;
					boolean requiredFor = from == viewed;

					if (!requires && !requiredFor)
					{
						continue;
					}

					Color4I color = (requires ? ThemeProperties.DEPENDENCY_LINE_REQUIRES_COLOR : ThemeProperties.DEPENDENCY_LINE_REQUIRED_FOR_COLOR).get(chapter);
					drawDependencyLine(buffer, tessellator, s.questRect(from), s.questRect(quest), thickness, color, ms);
				}
			}
		}

		GlStateManager.shadeModel(GL11.GL_FLAT);
		GlStateManager.popMatrix();
		GlStateManager.color(1F, 1F, 1F, 1F);
	}

	private static void drawDependencyLine(BufferBuilder buffer, Tessellator tessellator, int[] from, int[] to, double s, Color4I color, double u)
	{
		if (color == null || color.isEmpty())
		{
			return;
		}

		double sx = from[0] + from[2] / 2D;
		double sy = from[1] + from[3] / 2D;
		double ex = to[0] + to[2] / 2D;
		double ey = to[1] + to[3] / 2D;
		double len = Math.sqrt((ex - sx) * (ex - sx) + (ey - sy) * (ey - sy));

		if (len < 1D)
		{
			return;
		}

		int r = color.redi();
		int g = color.greeni();
		int b = color.bluei();
		int a = color.alphai();

		GlStateManager.pushMatrix();
		GlStateManager.translate(sx, sy, 0D);
		GlStateManager.rotate((float) (Math.atan2(ey - sy, ex - sx) * 180D / Math.PI), 0F, 0F, 1F);
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		buffer.pos(0D, -s, 0D).tex(len / s / 2D + u, 0D).color(r, g, b, a).endVertex();
		buffer.pos(0D, s, 0D).tex(len / s / 2D + u, 1D).color(r, g, b, a).endVertex();
		buffer.pos(len, s, 0D).tex(u, 1D).color(r * 3 / 4, g * 3 / 4, b * 3 / 4, a).endVertex();
		buffer.pos(len, -s, 0D).tex(u, 0D).color(r * 3 / 4, g * 3 / 4, b * 3 / 4, a).endVertex();
		tessellator.draw();
		GlStateManager.popMatrix();
	}
}
