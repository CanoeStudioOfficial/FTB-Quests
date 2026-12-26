package com.feed_the_beast.ftbquests.client;

import com.feed_the_beast.ftblib.lib.icon.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 1.12.2 独有的“图片按语言加载”支持。
 * <p>
 * 规则：图标路径 {@code namespace:textures/xxx.png} 会优先尝试
 * {@code namespace:textures/xxx_<语言码>.png}（语言码来自游戏设置，如 {@code zh_cn}、{@code en_us}），
 * 找不到对应资源时静默回退到原图，因此整合包只需要额外放语言版贴图，不影响原版资源。
 * <p>
 * 只对 png 贴图路径生效；物品图标、纯色图标等非贴图图标原样返回。
 * 结果按“路径 + 语言码”缓存，切换语言会自然命中新键，不需要重启游戏。
 */
@SideOnly(Side.CLIENT)
public final class LangIcons
{
	private static final Map<String, Icon> CACHE = new HashMap<>();

	private LangIcons()
	{
	}

	/** 返回当前语言下应该显示的图标；没有语言版资源时返回原图标。 */
	public static Icon get(@Nullable Icon icon)
	{
		if (icon == null)
		{
			return Icon.EMPTY;
		}

		String lang = currentLanguage();

		if (lang.isEmpty())
		{
			return icon;
		}

		String id = icon.toString();
		String key = id + '|' + lang;
		Icon cached = CACHE.get(key);

		if (cached != null)
		{
			return cached;
		}

		Icon localized = loadLocalized(id, lang);
		Icon result = localized == null ? icon : localized;
		CACHE.put(key, result);
		return result;
	}

	private static String currentLanguage()
	{
		Minecraft mc = Minecraft.getMinecraft();
		return mc == null || mc.gameSettings == null || mc.gameSettings.language == null ? "" : mc.gameSettings.language;
	}

	/**
	 * 按 当前语言 → en_us → 原图 的顺序查找语言版贴图，全部不存在时返回 null。
	 */
	@Nullable
	private static Icon loadLocalized(String id, String lang)
	{
		int colon = id.indexOf(':');

		if (colon <= 0 || !id.endsWith(".png") || !id.contains("/textures/"))
		{
			return null;
		}

		String base = id.substring(0, id.length() - 4);
		Icon localized = tryLoad(base + '_' + lang + ".png");

		if (localized != null)
		{
			return localized;
		}

		// 其它语言没有对应图片时统一回退到英文版
		if (!"en_us".equals(lang))
		{
			Icon fallback = tryLoad(base + "_en_us.png");

			if (fallback != null)
			{
				return fallback;
			}
		}

		return null;
	}

	/** 资源存在则返回对应图标，否则 null。 */
	@Nullable
	private static Icon tryLoad(String id)
	{
		try
		{
			Minecraft mc = Minecraft.getMinecraft();

			if (mc.getResourceManager() == null)
			{
				return null;
			}

			mc.getResourceManager().getResource(new ResourceLocation(id));
		}
		catch (IOException e)
		{
			return null;
		}
		catch (RuntimeException e)
		{
			// 非法 ResourceLocation 等异常，直接当作没有这张图
			return null;
		}

		return Icon.getIcon(id);
	}

	/** 资源包重载后调用，清掉缓存让新贴图生效。 */
	public static void clearCache()
	{
		CACHE.clear();
	}
}
