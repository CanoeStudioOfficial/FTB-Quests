package com.feed_the_beast.ftblib.lib.gui;

import java.util.function.Consumer;

/**
 * Panel that adds its widgets through a callback and lays them out with a fixed layout
 *
 * @author LatvianModder
 */
public class ManagedLayoutPanel extends Panel
{
	private final WidgetLayout layout;
	private final Consumer<Panel> widgetAdder;

	public ManagedLayoutPanel(Panel parent, WidgetLayout layout, Consumer<Panel> widgetAdder)
	{
		super(parent);
		this.layout = layout;
		this.widgetAdder = widgetAdder;
	}

	@Override
	public void addWidgets()
	{
		widgetAdder.accept(this);
	}

	@Override
	public void alignWidgets()
	{
		align(layout);
	}
}
