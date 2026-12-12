package com.feed_the_beast.ftblib.lib.util;

import java.util.function.Supplier;

/**
 * Lazily initialized value
 *
 * @author LatvianModder
 */
public class Lazy<T> implements Supplier<T>
{
	private final Supplier<T> valueSupplier;
	private transient T value;
	private transient volatile boolean initialized;

	private Lazy(Supplier<T> valueSupplier)
	{
		this.valueSupplier = valueSupplier;
	}

	public static <T> Lazy<T> of(Supplier<T> valueSupplier)
	{
		return new Lazy<>(valueSupplier);
	}

	@Override
	public T get()
	{
		if (!initialized)
		{
			synchronized (this)
			{
				if (!initialized)
				{
					value = valueSupplier.get();
					initialized = true;
				}
			}
		}

		return value;
	}

	public synchronized void invalidate()
	{
		initialized = false;
		value = null;
	}

	@Override
	public String toString()
	{
		return "Lazy(" + (initialized ? value : "uninitialized") + ")";
	}
}
