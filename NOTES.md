# 开发笔记 / Development Notes

记录本项目里踩过的坑和验证过的做法，方便以后加新内容时不再重复摸索。

## 1. 用原版纹理换色制作装备纹理

### 不要做的事

**不要用简单的混合模式给原版纹理上色。** 实测失败的方案：

| 方案 | 结果 |
|---|---|
| `乘色 + 整体提亮 ×1.45` | 高光被削平、整体发白 → “橡皮泥质感” |
| `overlay`（亮部推白、暗部推黑） | 原版纹理本来就很亮，亮部继续往白推 → 成品发浅 |
| `multiply`（乘主题色） | 阴影被乘得太重，失去原版的高光节奏 → 又变回橡皮泥 |

### 正确做法：学习明暗结构，再用主题色重建

1. 取源纹理每个像素的亮度 `lum = 0.299r + 0.587g + 0.114b`
2. 用该纹理会不透明像素的 `min/max` 把 `lum` 归一化到 `t ∈ [0,1]`——这就是原版的“纹样”
3. 由主题色推导三级色阶：
   - 暗部 `shadow = theme × shadow_f`
   - 中部 `theme`
   - 亮部 `highlight = theme + (255 − theme) × highlight_f`
4. 每个像素按自己的 `t` 在「暗 → 中 → 亮」之间插值

这样原版的高光/阴影 rhythm 完整保留，颜色完全来自主题色。

### 物品图标和盔甲模型层必须用不同的对比系数

两者的明度分布差别很大：

| 纹理 | 典型明度范围 | 说明 |
|---|---|---|
| 物品图标 16×16 | 描边 25/45，主体 107~255 | 自带深色描边 |
| 盔甲层 64×32（铁） | 183~255 | 窄亮范围 |
| 盔甲层 64×32（钻石） | 44~255 | 窄亮范围 |

各自独立归一化后，盔甲层被拉成全对比（过冲），图标主体集中在偏亮段（发平）。

**验证过的系数：**

| 用途 | `shadow_f` | `highlight_f` |
|---|---|---|
| 物品图标 | 0.22 | 0.80 |
| 盔甲模型层 | 0.72 | 0.22 |

### 主题色要从源纹理里采样，不要凭感觉估

- 先看一遍源纹理的调色板（`numpy.unique` + 计数），确认哪些是主体色、哪些是描边/高光
- 采样时**排除少量干扰像素**：只保留饱和 > 0.3 且明度 0.55~0.98 的“受光主体”像素求平均
  - 用中位数/饱和加权平均会被深色描边拉偏（曾把褐铁采成暗红）
- 锭类（ingot）如果要更准确，直接取**顶面那片连片颜色**（如褐铁 `ef914a`、玫石 `f46c5a`）
- 本模组 5 套盔甲的最终主题色：

| 盔甲 | 主题色 | 来源 |
|---|---|---|
| 褐铁 limonite | `(239,145,74)` | 锭顶面 `ef914a` |
| 玫石 rosite | `(244,108,90)` | 锭顶面 `f46c5a` |
| 翡翠 jade | `(98,170,71)` | 宝石主体绿 |
| 紫晶 amethyst | `(133,0,179)` | 宝石主体紫 |
| 蓝宝石 sapphire | `(60,42,200)` | 宝石主体蓝 |

## 2. 1.16.5 盔甲相关

- `IArmorMaterial` **没有** `getArmorTexture`。盔甲贴图由**物品**通过
  `IForgeItem#getArmorTexture(ItemStack, Entity, EquipmentSlotType, String)` 提供，
  所以要自定义 `ArmorItem` 子类覆写它。
- 每格耐久倍数（按 `EquipmentSlotType#getIndex()`：FEET=0, LEGS=1, CHEST=2, HEAD=3）：
  `{13, 15, 16, 11}`，即 `耐久 = 基数 × 倍数`。
- 铁档：基数 15、护甲值 `{2,5,6,2}`、附魔性 9、韧性 0。
- 钻石档：基数 33、护甲值 `{3,6,8,3}`、附魔性 10、韧性 2。
- 贴图路径：`afe:textures/models/armor/<name>_layer_1.png`（非护腿）/
  `_layer_2.png`（护腿）。

## 3. Mixin

- `@Inject`/`@Redirect` 的 `method` 用**官方名**（如 `hurtEnemy`、`attack`），不能用 SRG（`func_77644_a`）。
- refmap 由 `-AoutRefMapFile` 生成，`afe.mixins.json` 里 `refmap` 指向 `afe.refmap.json`。
- `injectors.defaultRequire: 0`：注入点找不到时不崩游戏，方便跨版本/跨模组容错。
- 1.16.5 原版 `PlayerEntity` 的攻击方法官方名是 `attack(Entity)`（SRG `func_71059_n`），
  MCP 名才是 `attackTargetEntityWithCurrentItem`。
- 强制暴击的实现：`@Redirect` `ForgeHooks.getCriticalHit(...)` 并以
  `isCritical=true, damageModifier=1.5F` 重新调用；原版横扫/冲刺击退分支都带“非暴击”前置判断，
  所以强制暴击后两者自动被跳过。

## 4. NBT 列表

`CompoundNBT#getList(key, type)` 的第二个参数是**元素类型**，不是列表本身的类型。
`ListNBT` 是 9，`StringNBT` 是 8。存字符串列表要用 `getList(key, 8)`，否则会拿到空列表。

## 5. 构建

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-1.8'
$env:GRADLE_USER_HOME = 'C:\Users\admin\Documents\GitHub\.gradle-home'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
& 'C:\Users\admin\Documents\GitHub\.cache\gradle\gradle-7.6.4\bin\gradle.bat' build --no-daemon --console=plain --offline
```

产物在 `dist/afe-<version>.jar`。

## 6. 辅助脚本

- `tools/sample_mineral_colors.py`：从 AoA 罐里采样矿物/宝石主题色
- `tools/recolor_armor.py`：按「明暗结构 + 主题色调色板」生成盔甲纹理
