# 图片按语言加载（1.12.2 独有扩展）

FTB Quests 1.12.2 版支持给**同一个图标提供多语言版本**：游戏运行时按当前语言自动挑选对应贴图，找不到就用原图，不影响原版资源和其他整合包。

## 生效范围

| 对象 | 是否支持 | 绘制位置 |
| --- | --- | --- |
| 章节图片（ChapterImage） | ✅ | 任务画布背景图 |
| 章节图标（Chapter.icon） | ✅ | 左侧章节面板 |
| 任务图标（Quest.icon） | ✅ | 画布任务节点、任务详情面板 |
| 奖励 / 物品图标 | ❌ | 原样显示（物品图标不是贴图路径） |
| 侧边栏按钮、主题 9-patch | ❌ | 走资源包覆盖 |

只对 **MUI 版任务书界面**（当前默认界面）生效；旧的 `GuiQuestTree` 兼容界面不会做语言替换。

## 命名规则

图标路径 `命名空间:textures/路径/文件名.png` 会按下面的顺序查找：

1. `命名空间:textures/路径/文件名_<当前语言码>.png`
2. 当前语言不是 `en_us` 时，回退 `命名空间:textures/路径/文件名_en_us.png`
3. 仍然找不到，使用原图 `命名空间:textures/路径/文件名.png`

也就是说：**其它语言缺图时会先回退英文版，再回退原图**。

语言码就是 Minecraft 的语言设置值，例如：

- 简体中文 `zh_cn`
- 繁体中文 `zh_tw`
- 英式英语 `en_us`
- 俄语 `ru_ru`
- 巴西葡语 `pt_br`
- 西班牙语 `es_es`

### 示例

任务图标的原配置：

```text
ftbquests:textures/gui/quest_icon.png
```

只要在资源包里额外放：

```text
assets/ftbquests/textures/gui/quest_icon_zh_cn.png
assets/ftbquests/textures/gui/quest_icon_zh_tw.png
assets/ftbquests/textures/gui/quest_icon_en_us.png
```

中文客户端会自动加载 `quest_icon_zh_cn.png`；如果只提供了英文版，则会加载 `quest_icon_en_us.png`；两者都没有时继续用 `quest_icon.png`。

### 资源包目录示例

```text
你的资源包/
├── pack.mcmeta
└── assets/
    └── ftbquests/
        └── textures/
            └── gui/
                ├── chapter_banner.png          # 通用回退图（最后才用）
                ├── chapter_banner_en_us.png    # 英文（其它语言缺图时回退到这里）
                ├── chapter_banner_zh_cn.png    # 简体中文
                ├── chapter_banner_zh_tw.png    # 繁体中文
                └── chapter_banner_ru_ru.png    # 俄语
```

## 实现说明

- 代码位置：`modules/ftbquests/src/main/java/com/feed_the_beast/ftbquests/client/LangIcons.java`
- 判定方式：路径必须包含 `/textures/` 且以 `.png` 结尾，否则直接返回原图标（物品/纯色图标不会走这条逻辑）。
- 资源存在性通过 `Minecraft#getResourceManager().getResource(...)` 检测，不存在的语言版本不会产生任何报错或日志噪音。
- 结果按「图标路径 + 语言码」缓存：切换语言会命中新的缓存键，**不需要重启游戏**；资源包热重载后若要立刻看到新加的贴图，重开一次任务书界面或重启客户端即可。
- 章节图片的语言版文件与原图**尺寸建议保持一致**（不相同时按原图比例拉伸绘制）。

## 兼容性

- 不写入存档、不走网络：语言版贴图完全由客户端资源包决定，服务器和客户端版本不一致也不会出错。
- 没有语言版文件时行为与未加此功能完全一致。
