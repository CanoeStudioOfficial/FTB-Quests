package com.feed_the_beast.ftblib.lib.icon;

import com.google.gson.JsonElement;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Icon that resolves its delegate on first use
 *
 * @author LatvianModder
 */
public class LazyIcon extends Icon
{
	public final Supplier<Icon> iconSupplier;

	public LazyIcon(Supplier<Icon> iconSupplier)
	{
		this.iconSupplier = iconSupplier;
	}

	public Icon getDelegate()
	{
		return iconSupplier.get();
	}

	@Override
	public boolean isEmpty()
	{
		return getDelegate().isEmpty();
	}

	@Override
	public Icon copy()
	{
		return new LazyIcon(() -> getDelegate().copy());
	}

	@Override
	public JsonElement getJson()
	{
		return getDelegate().getJson();
	}

	@Override
	public void bindTexture()
	{
		getDelegate().bindTexture();
	}

	@Override
	public void draw(int x, int y, int w, int h)
	{
		getDelegate().draw(x, y, w, h);
	}

	@Nullable
	@Override
	public Object getIngredient()
	{
		return getDelegate().getIngredient();
	}

	@Override
	public int hashCode()
	{
		return getDelegate().hashCode();
	}

	@Override
	public boolean equals(Object o)
	{
		return o == this;
	}

	@Override
	public String toString()
	{
		return getDelegate().toString();
	}
}
