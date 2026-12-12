package com.feed_the_beast.ftblib.lib.util;

import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Parsed search query with @mod and #tag prefixes
 *
 * @author LatvianModder
 */
public class SearchTerms
{
	public enum TermType
	{
		SIMPLE,
		MOD,
		TAG
	}

	public static class Term
	{
		public final TermType type;
		public final String value;

		public Term(TermType type, String value)
		{
			this.type = type;
			this.value = value;
		}

		public static Term of(String s)
		{
			if (s.isEmpty())
			{
				return new Term(TermType.SIMPLE, "");
			}

			switch (s.charAt(0))
			{
				case '@':
					return new Term(TermType.MOD, s.substring(1));
				case '#':
					return new Term(TermType.TAG, s.substring(1));
				default:
					return new Term(TermType.SIMPLE, s);
			}
		}
	}

	public final List<Term> terms;

	private SearchTerms(List<Term> terms)
	{
		this.terms = terms;
	}

	public static SearchTerms parse(String str)
	{
		if (str.isEmpty())
		{
			return new SearchTerms(new ArrayList<>());
		}

		List<Term> terms = new ArrayList<>();

		for (String s : Arrays.asList(str.toLowerCase().split(" +")))
		{
			terms.add(Term.of(s));
		}

		return new SearchTerms(terms);
	}

	public boolean match(ResourceLocation id, String displayName, Predicate<ResourceLocation> tagMatcher)
	{
		for (Term term : terms)
		{
			if (term.value.isEmpty())
			{
				continue;
			}

			switch (term.type)
			{
				case MOD:
					if (!id.getNamespace().contains(term.value))
					{
						return false;
					}
					break;
				case TAG:
					if (!tagMatcher.test(new ResourceLocation(term.value)))
					{
						return false;
					}
					break;
				default:
					if (!displayName.toLowerCase().contains(term.value))
					{
						return false;
					}
					break;
			}
		}

		return true;
	}
}
