package com.feed_the_beast.ftblib.lib.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simple size-limited LRU map
 *
 * @author LatvianModder
 */
public class LRUCache<K, V>
{
	private final Map<K, V> map;
	private final int maxSize;

	public LRUCache(int maxSize)
	{
		this.maxSize = Math.max(1, maxSize);
		this.map = new LinkedHashMap<K, V>(16, 0.75F, true)
		{
			@Override
			protected boolean removeEldestEntry(Map.Entry<K, V> eldest)
			{
				return size() > LRUCache.this.maxSize;
			}
		};
	}

	public V get(K key)
	{
		return map.get(key);
	}

	public void put(K key, V value)
	{
		map.put(key, value);
	}

	public boolean containsKey(K key)
	{
		return map.containsKey(key);
	}

	public void clear()
	{
		map.clear();
	}

	public int size()
	{
		return map.size();
	}

	public int getMaxSize()
	{
		return maxSize;
	}
}
