package com.feed_the_beast.ftbquests.client.mui;

import com.cleanroommc.modularui.api.MCHelper;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.screen.GuiScreenWrapper;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.TextWidget;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 基于 ModularUI 的原创演示界面。
 * <p>
 * 全部视觉元素由 {@link Rectangle} 纯几何绘制，不包含任何贴图，
 * 也没有使用 FTB Quests 1.13+ 的代码或素材。
 * <p>
 * 已核验的 API 依据（本地 source/ModularUI-master）：
 * <ul>
 *     <li>{@code screen/ModularScreen.java:136,146} — {@code ModularScreen(String, ModularPanel)} / {@code ModularScreen(String, Function<ModularGuiContext, ModularPanel>)}</li>
 *     <li>{@code screen/GuiScreenWrapper.java:17-20} — {@code new GuiScreenWrapper(ModularScreen)}</li>
 *     <li>{@code api/MCHelper.java:75-82} — {@code MCHelper.displayScreen(GuiScreen)}</li>
 *     <li>{@code screen/ModularPanel.java:61-67} — {@code ModularPanel.defaultPanel(String, int, int)}</li>
 *     <li>{@code drawable/Rectangle.java:94} — {@code Rectangle#color(int)}</li>
 *     <li>{@code widget/Widget.java:466} — {@code Widget#background(IDrawable...)}</li>
 *     <li>{@code widget/SingleChildWidget.java:29} — {@code SingleChildWidget#child(IWidget)}</li>
 *     <li>{@code widgets/TextWidget.java:176-183} — {@code TextWidget#color(int)} / {@code color(IntSupplier)}</li>
 *     <li>{@code api/drawable/IKey.java:167,248} — {@code IKey.dynamic(Supplier<String>)} / {@code IKey#asWidget()}</li>
 *     <li>{@code api/widget/IGuiAction.java:12-15} — {@code MousePressed#press(int)}</li>
 *     <li>{@code screen/UISettings} — 无参构造 + {@code ModularGuiContext#setSettings(UISettings)}（以 jar 字节码核验）</li>
 * </ul>
 * 注意：以上签名取自本地源码分支，若依赖 jar（modularui-uf）版本与之不符，需以 jar 为准重新核对。
 */
@SideOnly(Side.CLIENT)
public final class DemoModularScreen
{
	private static final String OWNER = "ftbquests";
	private static final String PANEL_NAME = "ftbq_mui_demo";
	private static final String[] CHAPTERS = {"Chapter A", "Chapter B", "Chapter C", "Chapter D"};

	private static final int COL_BG = 0xFF1B1B1B;
	private static final int COL_TEXT = 0xFFE6E6E6;
	private static final int COL_MUTED = 0xFF9A9A9A;
	private static final int COL_ACCENT = 0xFFFFC94A;
	private static final int COL_BTN = 0xFF2E4A63;
	private static final int COL_BTN_HOVER = 0xFF3F6A8E;
	private static final int COL_CONTENT_BG = 0xFF232323;

	private int selected = 0;

	private DemoModularScreen()
	{
	}

	/**
	 * 打开演示界面。必须在客户端主线程调用（例如客户端按键事件中）。
	 */
	public static void open()
	{
		DemoModularScreen demo = new DemoModularScreen();
		ModularScreen screen = new ModularScreen(OWNER, context -> demo.buildPanel());
		// 必须在 displayGuiScreen 之前注入 UISettings：
		// JEI 在 GuiOpenEvent 阶段就会回调 ModularScreenJEIHandler#apply，
		// 而 ModularGuiContext#getRecipeViewerSettings 在没有 settings 时会抛
		// IllegalStateException("The screen is not yet initialised!")。
		// 这也是 ModularUI 内部 GuiManager#openScreen 的做法（先 setSettings 再显示）。
		screen.getContext().setSettings(new UISettings());
		MCHelper.displayScreen(new GuiScreenWrapper(screen));
	}

	private ModularPanel buildPanel()
	{
		ModularPanel panel = ModularPanel.defaultPanel(PANEL_NAME, 220, 140);
		panel.background(new Rectangle().color(COL_BG));

		TextWidget<?> title = IKey.str("ModularUI Geometry Demo").asWidget();
		title.pos(8, 6).size(204, 12).color(COL_ACCENT);
		panel.child(title);

		for (int i = 0; i < CHAPTERS.length; i++)
		{
			final int index = i;

			TextWidget<?> label = IKey.dynamic(() -> (this.selected == index ? "> " : "  ") + CHAPTERS[index]).asWidget();
			label.pos(3, 3).size(58, 10).color(() -> this.selected == index ? COL_ACCENT : COL_TEXT);

			ButtonWidget<?> button = new ButtonWidget<>();
			button.pos(8, 24 + i * 18).size(64, 14)
					.background(new Rectangle().color(COL_BTN))
					.hoverBackground(new Rectangle().color(COL_BTN_HOVER))
					.child(label)
					.onMousePressed(mouseButton ->
					{
						if (mouseButton == 0 || mouseButton == 1)
						{
							this.selected = index;
							return true;
						}

						return false;
					});
			panel.child(button);
		}

		ParentWidget<?> content = new ParentWidget<>();
		content.pos(80, 24).size(132, 96).background(new Rectangle().color(COL_CONTENT_BG));
		panel.child(content);

		TextWidget<?> header = IKey.str("Selected chapter:").asWidget();
		header.pos(6, 6).size(120, 10).color(COL_MUTED);
		content.child(header);

		TextWidget<?> value = IKey.dynamic(() -> CHAPTERS[this.selected]).asWidget();
		value.pos(6, 20).size(120, 10).color(COL_TEXT);
		content.child(value);

		TextWidget<?> hint = IKey.str("ESC to close").asWidget();
		hint.pos(6, 80).size(120, 10).color(COL_MUTED);
		content.child(hint);

		return panel;
	}
}
