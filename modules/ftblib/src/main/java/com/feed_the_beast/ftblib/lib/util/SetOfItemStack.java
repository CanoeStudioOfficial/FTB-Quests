package com.feed_the_beast.ftblib.lib.util;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Set of item stacks compared by item, metadata and NBT
 *
 * @author LatvianModder
 */
public class SetOfItemStack implements Iterable<ItemStack>
{
	private static final Comparator<ItemStack> COMPARE_STACKS = (a, b) ->
	{
		int i = namespace(a.getItem()).compareTo(namespace(b.getItem()));

		if (i != 0)
		{
			return i;
		}

		return a.getDisplayName().compareTo(b.getDisplayName());
	};

	private final List<ItemStack> list = new ArrayList<>();

	public SetOfItemStack()
	{
	}

	public SetOfItemStack(Collection<ItemStack> collection)
	{
		for (ItemStack stack : collection)
		{
			add(stack);
		}
	}

	private static String namespace(Item item)
	{
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
		return id == null ? "" : id.getNamespace();
	}

	public static boolean isSame(ItemStack a, ItemStack b)
	{
		if (a.isEmpty() || b.isEmpty())
		{
			return a.isEmpty() == b.isEmpty();
		}

		if (a.getItem() != b.getItem() || a.getMetadata() != b.getMetadata())
		{
			return false;
		}

		if (a.hasTagCompound() != b.hasTagCompound())
		{
			return false;
		}

		return !a.hasTagCompound() || a.getTagCompound().equals(b.getTagCompound());
	}

	public boolean add(ItemStack stack)
	{
		for (ItemStack s : list)
		{
			if (isSame(s, stack))
			{
				return false;
			}
		}

		return list.add(stack);
	}

	public boolean contains(ItemStack stack)
	{
		for (ItemStack s : list)
		{
			if (isSame(s, stack))
			{
				return true;
			}
		}

		return false;
	}

	public int size()
	{
		return list.size();
	}

	public boolean isEmpty()
	{
		return list.isEmpty();
	}

	public void clear()
	{
		list.clear();
	}

	public List<ItemStack> sortedList()
	{
		List<ItemStack> result = new ArrayList<>(list);
		result.sort(COMPARE_STACKS);
		return result;
	}

	@Override
	public Iterator<ItemStack> iterator()
	{
		return list.iterator();
	}
}
