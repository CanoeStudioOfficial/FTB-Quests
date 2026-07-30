package com.feed_the_beast.ftbquests.integration.thaumcraft;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public class ThaumcraftResearchData
{
	public static class CategoryData
	{
		public final ResearchCategory category;
		public final String key;
		public final String name;
		public final int index;
		public final List<EntryData> entries;
		public int minColumn;
		public int minRow;
		public int maxColumn;
		public int maxRow;

		CategoryData(ResearchCategory c, String k, String n, int i)
		{
			category = c;
			key = k;
			name = n;
			index = i;
			entries = new ArrayList<>();
			minColumn = Integer.MAX_VALUE;
			minRow = Integer.MAX_VALUE;
			maxColumn = Integer.MIN_VALUE;
			maxRow = Integer.MIN_VALUE;
		}

		private void add(ResearchEntry entry)
		{
			entries.add(new EntryData(entry, this));
			minColumn = Math.min(minColumn, entry.getDisplayColumn());
			minRow = Math.min(minRow, entry.getDisplayRow());
			maxColumn = Math.max(maxColumn, entry.getDisplayColumn());
			maxRow = Math.max(maxRow, entry.getDisplayRow());
		}

		void finish()
		{
			entries.sort((o1, o2) -> {
				int i = Integer.compare(o1.entry.getDisplayRow(), o2.entry.getDisplayRow());

				if (i == 0)
				{
					i = Integer.compare(o1.entry.getDisplayColumn(), o2.entry.getDisplayColumn());
				}

				return i == 0 ? o1.name.compareToIgnoreCase(o2.name) : i;
			});

			if (entries.isEmpty())
			{
				minColumn = 0;
				minRow = 0;
				maxColumn = 0;
				maxRow = 0;
			}
		}
	}

	public static class EntryData
	{
		public final ResearchEntry entry;
		public final CategoryData category;
		public final String key;
		public final String name;
		public final String filterText;

		private EntryData(ResearchEntry e, CategoryData c)
		{
			entry = e;
			category = c;
			key = e.getKey();
			name = ThaumcraftResearchTask.getResearchName(e);
			filterText = name + " " + key + " " + c.name + " " + c.key;
		}
	}

	public static List<CategoryData> collectCategories()
	{
		List<CategoryData> categories = new ArrayList<>();
		int categoryIndex = 0;

		for (ResearchCategory category : ResearchCategories.researchCategories.values())
		{
			if (category == null)
			{
				categoryIndex++;
				continue;
			}

			String categoryKey = getCategoryKey(category);
			CategoryData categoryData = new CategoryData(category, categoryKey, getCategoryName(categoryKey), categoryIndex);

			if (category.research != null && !category.research.isEmpty())
			{
				for (ResearchEntry entry : category.research.values())
				{
					if (entry != null && entry.getKey() != null && !entry.getKey().isEmpty())
					{
						categoryData.add(entry);
					}
				}
			}

			categoryData.finish();
			categories.add(categoryData);
			categoryIndex++;
		}

		return categories;
	}

	public static List<EntryData> collectEntries()
	{
		List<EntryData> entries = new ArrayList<>();

		for (CategoryData category : collectCategories())
		{
			entries.addAll(category.entries);
		}

		entries.sort((o1, o2) -> {
			int i = Integer.compare(o1.category.index, o2.category.index);

			if (i == 0)
			{
				i = Integer.compare(o1.entry.getDisplayRow(), o2.entry.getDisplayRow());
			}

			if (i == 0)
			{
				i = Integer.compare(o1.entry.getDisplayColumn(), o2.entry.getDisplayColumn());
			}

			return i == 0 ? o1.name.compareToIgnoreCase(o2.name) : i;
		});

		return entries;
	}

	public static int findCategoryIndex(List<CategoryData> categories, String research)
	{
		ResearchEntry entry = ResearchCategories.getResearch(research);

		if (entry != null)
		{
			for (int i = 0; i < categories.size(); i++)
			{
				if (categories.get(i).key.equals(entry.getCategory()))
				{
					return i;
				}
			}
		}

		for (int i = 0; i < categories.size(); i++)
		{
			if (!categories.get(i).entries.isEmpty())
			{
				return i;
			}
		}

		return 0;
	}

	public static String getCategoryName(String categoryKey)
	{
		String categoryName = categoryKey.isEmpty() ? "" : ResearchCategories.getCategoryName(categoryKey);
		return categoryName == null || categoryName.isEmpty() ? categoryKey : categoryName;
	}

	private static String getCategoryKey(@Nullable ResearchCategory category)
	{
		if (category == null || category.key == null)
		{
			return "";
		}

		return category.key;
	}
}
