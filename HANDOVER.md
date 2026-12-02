# 交接文档 — AoA Fight Extension（虚无世界战斗扩展）

> 给下一位接手的 AI / 开发者。这份文档假设你**完全没有**此前的对话记忆。
> 最后更新：2026-12-02，版本 1.0.4（1.0.4 修复了 README 编码、装备铁砧修复、祭坛产出时机、手持矛模型引用）。

---

## 1. 项目概况

| 项 | 值 |
|---|---|
| 模组名 | AoA Fight Extension / 虚无世界战斗扩展 |
| 命名空间 | `afe` |
| 目标 | Minecraft 1.16.5 + Forge 36.2.34 |
| 依赖 | Advent of Ascension 3 (AoA3) 3.6.11 |
| 仓库 | `C:\Users\admin\Documents\GitHub\armor-trans-table` |
| 分支 | `main` |
| 版本 | `gradle.properties` → `mod_version=1.0.4` |
| 产物 | `dist/afe-1.0.4.jar`、`dist/afe_aoa3_tools.zip`（资源包） |

---

## 2. 构建环境（必须严格照做）

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-1.8'
$env:GRADLE_USER_HOME = 'C:\Users\admin\Documents\GitHub\.gradle-home'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location 'C:\Users\admin\Documents\GitHub\armor-trans-table'
& 'C:\Users\admin\Documents\GitHub\.cache\gradle\gradle-7.6.4\bin\gradle.bat' `
    build --no-daemon --console=plain --offline *> build.log
```

**注意**：

- 必须是 Java 8，Java 17 无法编译
- 必须加 `--offline`
- gradle 路径容易手滑写错（`.cache` vs `.cache\gradle`），写错会报「不是可识别的 cmdlet」
- 构建失败时看 `build.log` 里的 `error:` 行
- **改版本号后必须 `clean build`**：`processResources` 的 `expand` 值不参与 up-to-date 检查，只跑 `build` 会把上一版的 `mods.toml` 打进新 jar（1.0.4 踩过）

Python 解释器（有 Pillow / numpy）：

```
C:\Users\admin\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe
```

---

## 3. 已完成功能

### 3.1 功能方块

- **盔甲转化台** `armor_trans_table` + TileEntity + Container + GUI
- **天象祭坛** `celestial_altar`：4 个天空仪式（开始时消耗输入并锁定槽位，**仪式结束后**才把产物放进槽位）
- **铭刻工作台** `inscription_workbench`：符文铭刻

### 3.2 材料

4 种天象锭：`sunblaze_ingot` / `terravein_ingot` / `moonbloom_ingot` / `starmark_ingot`
标签：`cfg:celestial_metals`（其配方用 `aoa3:metal` 标签）

### 3.3 符文系统（14 种符文）

- `RuneColors` — 每符文 tooltip 颜色
- `RuneEffects` / `RuneCombatHandler` — 效果实现
- `RuneTooltipHandler` — tooltip 渲染
- `MixinPlayerAttack` — 透骨符文暴击（`@Redirect` `ForgeHooks.getCriticalHit`）

### 3.4 5 套盔甲

| 套装 | 材质档 | 类 |
|---|---|---|
| 褐铁 limonite / 玫石 rosite | 铁档 | `ModArmorMaterials` + `ModArmorItem` |
| 翡翠 jade / 紫晶 amethyst / 蓝宝石 sapphire | 钻石档 | 同上 |

**关键**：1.16.5 的 `IArmorMaterial` 没有 `getArmorTexture`，必须在 `ModArmorItem` 里 override `IForgeItem#getArmorTexture`，路径 `afe:textures/models/armor/<name>_layer_N.png`。

**修复**：`ModArmorMaterial#getRepairIngredient` 返回对应材料（褐铁/玫石用锭，三种宝石用宝石本体），与合成配方一致；`Ingredient` 必须懒解析（见 §7.6）。

### 3.5 矛（11 把）

移植自 `C:\Users\admin\Documents\GitHub\Backported-Spears-1.16.5`（另一个 AI 做的**可用**版本）。

**来源**：`com.notunanancyowen.spears` 包 → 改写为 `com.afe.spear`

关键类：

| 类 | 作用 |
|---|---|
| `Spears` | 常量 + 工厂方法 |
| `SpearItem` | 物品本体，继承 `SwordItem` |
| `SpearCombat` | 碰撞收集 / `pierce` / 伤害 |
| `SpearState` | 静态 `Map<UUID, SpearState>`，**逐刻位移记录** |
| `SpearServerEvents` | `TickEvent.PlayerTickEvent` 维护 `SpearState.movement` |
| `PacketHandler` + `PlayerStabC2SPacket` | 左键戳刺网络包 |
| `client/ClientEvents` | 减速修复 + `in_gui` 谓词 + 点击发包 |
| `ModSpears` | 11 把矛注册 |
| `ModSpearsSounds` | 7 个音效注册 |
| `ModSpearsEnchants` | `minecraft:lunge` 附魔 |
| `advancement/SpearMobsTrigger` | 自定义进度触发器 `afe:spear_mobs` |
| `mixin/client/MixBipedSpearPose` | 第三人称姿态 |
| `mixin/client/MixFirstPersonSpearPose` | 第一人称姿态 |

**矛的数值**（照抄参考实现，勿改）：

| 矛 | swingSeconds | chargeDamageMult | delaySeconds | 伤害窗口 | 相对速度门槛 |
|---|---|---|---|---|---|
| 木 | 0.65 | 0.7 | 0.75 | 15.0 | 4.6 |
| 石 | 0.75 | 0.82 | 0.7 | 13.75 | 4.6 |
| 铁 / 褐铁 / 玫石 | 0.95 | 0.95 | 0.6 | 11.25 | 4.6 |
| 金 | 0.95 | 0.7 | 0.7 | 13.75 | 4.6 |
| 钻石 / 紫晶 / 翡翠 / 蓝宝石 | 1.05 | 1.075 | 0.5 | 10.0 | 4.6 |
| 下界合金 | 1.15 | 1.2 | 0.4 | 8.75 | 4.6 |

**绝对的坑**：`SpearState.movement` 必须由 `SpearServerEvents.onPlayerTick` 每刻记录。一旦漏掉，玩家速度恒为 0，冲锋只有「目标主动撞过来」时才有伤害。这个 bug 已经踩过两次。

**修复**：5 把 AoA 矛的 `AoATier#getRepairIngredient` 返回对应锭/宝石；6 把原版材质矛走 `ItemTier`，一直正常。

### 3.6 5 把锄

AoA3 本身没有这 5 种材质的锄，是本模组新增。

| 锄 | 耐久 | 挖掘等级 | 附魔性 |
|---|---|---|---|
| 褐铁 / 玫石 | 250 | 2 | 14 |
| 紫晶 / 翡翠 / 蓝宝石 | 1561 | 3 | 10 |

`ModHoes`：`new HoeItem(tier, 1, -3.0F, props)`（注意 1.16.5 的构造顺序是 `tier` 在前）。

### 3.7 创造模式物品栏（4 个）

`ModTabs`：`BLOCKS` / `MATERIALS` / `ARMOR` / `TOOLS`

`TOOLS` 的排序（显式列出，不要遍历注册表——顺序不可控）：

```
木矛 → 石矛 → 铁矛 → 金矛 → 钻石矛 → 下界合金矛
褐铁：锄、矛
玫石：锄、矛
紫晶：锄、矛
翡翠：锄、矛
蓝宝石：锄、矛
```

---

## 4. 纹理流程（**必须用这一套**）

`tools/aoa3_textures/` 是另一个 AI 交付的完整流水线，质量优于自研方案，**已全盘采用**。

### 目录

```
tools/aoa3_textures/
  common.py                  ← 唯一配置源
  01_extract_sources.py      ← 提取 43 个源素材 + manifest.json（含 sha256）
  02_inspect.py              ← 放大对比图（人工复核用）
  03_build_textures.py       ← 19 张工具/锄/矛图标
  04_verify.py               ← 校验 + 预览
  05_build_spear_models.py   ← 5 张 32x 手持矛 + 10 份矛模型
  06_build_armor.py          ← 20 张盔甲物品 + 10 张 layer + 20 份模型
  07_verify_extra.py         ← 校验新增产物
  integrate_into_afe.py      ← 【我加的】把产出整合进 afe 并重打资源包
  output/                    ← 成品贴图 + 色阶 JSON + 预览
  output_pack/               ← 完整资源包结构
  _sources/manifest.json     ← 来源记录
  _inspect/*.png             ← 复核图
```

### 核心原理

1. **模板只提供「形状」**：用 AoA3 3.6.11 的褐铁/翡翠镐斧锹（官方新风骨）、1.21.1 的锄、石矛、钻石盔甲作为轮廓与明暗层级来源
2. **工具头 mask**：取同轮廓且仅头色不同的两张贴图（jade → limonite），**逐像素求差集**
3. **主题色阶**：从材料锭贴图的非透明像素按感知亮度分 N 级，每级取中位色
4. **替换**：模板颜色按亮度排序后与色阶建 LUT，只替换 mask 内像素，保留 alpha
5. **盔甲**：统一 7 级色阶，让物品栏贴图与穿在身上颜色一致

### 跑法

```
python 01_extract_sources.py
python 03_build_textures.py
python 04_verify.py
python 05_build_spear_models.py
python 06_build_armor.py
python 07_verify_extra.py
python integrate_into_afe.py    ← 最后同步进模组
```

参数位置：`common.py` 的 `MATERIALS` / `NAMESPACE` / `PALETTE_OVERRIDES`；`03_build_textures.py` 的 `TEMPLATES` / `OUTPUTS`。

### 废弃脚本

`convtable_pack/` 下这些**已作废，不要再用**：

- `gen_hoes_aoa_style.py`、`soften_spears.py`、`unify_spear_butt.py`
- `regen_with_contrast.py`、`retune_sapphire.py`、`fix_spear_wrap.py`
- `fix_butt_and_rosite.py`、`gen_tool_textures.py`、`tool_skeleton.py`

它们的手工锚点方案会产出「玫石像褐铁」「轮廓对比不足」等问题。

---

## 5. 纹理换色边界（重要事实）

已逐像素核对原版 6 把矛，结论：

| 区域 | 是否随材质换色 |
|---|---|
| 矛头 | ✅ 随材质 |
| 木柄 | ❌ 固定原版 4 色 `#281e0b #493615 #684e1e #896727` |
| 缠绕带 | ❌ 固定皮革色 `#67290b #411805 #a34b22 #896727 #281e0b #ba5f34` |
| 矛尾 | ❌ 同上（固定，不随材质） |

**原版木/石/铁/金/钻石矛的矛尾完全相同，只有下界合金不同。** 曾误以为矛尾随材质，导致返工。

---

## 6. Mixin 配置

`src/main/resources/afe.mixins.json`：

```json
{
  "package": "com.afe.mixin",
  "refmap": "afe.refmap.json",
  "priority": 1000,
  "mixins": ["MixinBaseSword", "MixinPlayerAttack"],
  "client": ["client.MixBipedSpearPose", "client.MixFirstPersonSpearPose"],
  "injectors": { "defaultRequire": 0 }
}
```

**关键约束**：本项目**有 refmap**，mixin 的 `@Inject(method=...)` **只能用官方映射名**。写 SRG 名（`func_225597_a_`）会让注解处理器报 "Unable to locate obfuscation mapping" 并编译失败。

参考项目没有 refmap 才需要双写，抄代码时务必删掉 SRG 那一份。

`@At` 的 `FIELD`/`INVOKE` target 是成员引用，**不进 refmap**，拼错会静默失败（`defaultRequire: 0`），这是最难查的一类 bug。

---

## 7. 踩过的坑（血泪清单）

### 7.1 编译通过 ≠ 功能正常

- `@Override` 被静默丢弃照样编译
- `@At` 注入点不存在照样编译
- 跨版本 API 语义不同（`getMovement()` vs `getDeltaMovement()`）编译期永远不报错

**规则：没验证过的改动不许说「已修复」。**

### 7.2 1.16.5 vs 1.20.1 语义差异

| 1.20.1 | 1.16.5 |
|---|---|
| `Item.Settings` | `Item.Properties` |
| `stack.getMaxUseTime()` | `getUseDuration(stack)` |
| `entity.getRotationVector(p,y)` | `getViewVector(1.0F)` |
| `entity.getMovement()` | `getDeltaMovement()` |
| `target.damage(src,amt)` | `hurt(src,amt)` |
| `stack.damage(...)` | `hurtAndBreak(...)` |
| `damageSources().playerAttack(p)` | `DamageSource.playerAttack(p)` |
| `getAttackCooldownProgress(0.5F)` | `getAttackStrengthScale(0.5F)` |
| `EnchantmentHelper.getAttackDamage` | `getDamageBonus` |
| `input.movementForward/Sideways` | `input.forwardImpulse/leftImpulse` |
| `AddPackFindersEvent` | **不存在**（1.17+ 才有） |

`getMovement()` 返回移动输入向量，`getDeltaMovement()` 返回每刻实际位移，**量级差 20 倍以上**。直接照抄阈值会导致功能完全失效。

### 7.3 工具摩擦

- `javap` 在本机输出是 **UTF-16LE**，Python 解析要 `decode('utf-16-le')`
- PowerShell here-string（`@"..."@`）会吞掉引号，`\"` 转义也会炸
- **结论：复杂脚本一律用 `write` 工具落盘成 `.py` 再执行，不要写内联命令**

### 7.4 纹理

- 木柄必须按**确切颜色**跳过，不能按色相（褐铁本身就是橙色）
- 盔甲换色：multiply / overlay 都错，正确做法是「学习归一化亮度 → 用主题调色板重建」
- 图标用阴影 0.22 / 高光 0.80，盔甲层用 0.72 / 0.22

### 7.5 资源包注入（已放弃）

尝试过用 `IPackFinder` + `ResourcePackList.addPackFinder` 自动启用内置资源包，能编译但**游戏里没生效**，已全部回滚。相关代码已删除。

现在的方案是**手动安装的独立资源包** `dist/afe_aoa3_tools.zip`，玩家丢进 `resourcepacks/` 即可。

### 7.6 装备不能在铁砧修复

`IArmorMaterial#getRepairIngredient` 与 `IItemTier#getRepairIngredient` 返回 `Ingredient.EMPTY` 会**静默**关闭铁砧的材料修复——`ArmorItem#isValidRepairItem` 和 `TieredItem#isValidRepairItem` 都直接委托给材质/等级，编译期没有任何提示（1.0.4 已修）。

解析必须**懒加载**：盔甲材质与矛的 tier 都在模组构造函数 / 物品注册事件里创建，此时物品注册表里还没有其他模组的物品，急着 `ForgeRegistries.ITEMS.getValue` 只会拿到 `null` 并把空表缓存下来。

### 7.7 手持矛变成紫黑方块

`<材质>_spear_in_hand.json` 的 `parent` 必须是 **`afe:item/spear_in_hand`**。纹理流水线的交付件写的是 `minecraft:item/spear_in_hand`（参考 mod 把这个父模型放在 minecraft 命名空间），而 `integrate_into_afe.py` 早期只重写了 `aoa3:` 前缀，于是 5 把 AoA 矛（褐铁/玫石/紫晶/翡翠/蓝宝石）的手持模型整体解析失败 → 拿在手里显示紫黑缺失模型，物品栏图标却正常（图标走的是 `<材质>_spear` 模型）。

已修：脚本补了 `"minecraft:item/spear_in_hand"` → `"afe:item/spear_in_hand"` 的重写，5 个 JSON 也手工改正。**用纹理流水线重新生成资源后必须复核这 5 个文件。**

同类坑：写 JSON 时不能带 UTF-8 BOM，Gson 不跳过 BOM，带 BOM 的模型同样会失效（本次 PowerShell `Set-Content -Encoding UTF8` 就写进了 BOM，已用 UTF-8 无 BOM 重写）。

---

## 8. 未完成 / 待办

| 项 | 状态 |
|---|---|
| tooltip 攻击速度显示实际值（而非修饰量 `-3.13`） | 试过两次（事件 / mixin `addAttributeTooltips`），均失败，已回滚 |
| 资源包扩展到全部 5 材质 | 当前只有玫石/紫晶/蓝宝石 的斧镐锹（9 张） |
| 剑的换色 | 对方交付件未处理，我们也没做 |
| `MobEntity` 用矛 AI | 用户明确说不需要 |
| 音效字幕 | 已补 `subtitles.item.spear.*` 共 7 个键 |

---

## 9. 用户偏好（务必遵守）

- **中文回复**，简洁直接
- **拒绝半成品**：「做一半就停下来对我说一大堆车轱辘话」是最严重的错误
- **不许问「要我继续吗」**——直接做
- 交付必须是**可验证的完整切片**，不是「我分析清楚了」
- 改完必须 `gradle build` 通过 + `git commit`
- 不确定就去查（源码、jar、字节码、映射表），不要猜
- **不许自己升版本号**：没有用户明确命令，不动 `gradle.properties` 的 `mod_version`，不新增/替换 `dist/` 里的 jar
- **只做本地提交，不要 push**：推送由用户自己完成（`origin/main` 可能长期落后于本地，这是正常的）

---

## 10. 关键路径速查

| 内容 | 路径 |
|---|---|
| AoA3 1.16.5 jar | `D:\ao0a\AoA3-1.16.5-3.6.11.jar` |
| AoA3 1.21.1 jar | `D:\ao0a\AoA3-1.21.1-3.7.16.1.jar` |
| 原版 client-extra | `C:\Users\admin\Documents\GitHub\.gradle-home\caches\forge_gradle\minecraft_repo\versions\1.16.5\client-extra.jar` |
| Forge MCI jar | `C:\Users\admin\Documents\GitHub\.gradle-home\caches\forge_gradle\minecraft_user_repo\net\minecraftforge\forge\1.16.5-36.2.34\forge-1.16.5-36.2.34-mci.jar` |
| 映射 CSV | `C:\Users\admin\Documents\GitHub\.cache\_mapping\methods.csv` / `fields.csv` |
| 矛参考实现 | `C:\Users\admin\Documents\GitHub\Backported-Spears-1.16.5` |
| 游戏日志 | `D:\MC\versions\1.16.5-Forge_36.2.34\logs\latest.log` |

---

## 11. 接手第一步建议

1. 跑一次构建，确认环境正常
2. `git log --oneline -15` 看最近改动
3. 读 `src/main/java/com/afe/Afe.java` 了解注册顺序
4. 读 `src/main/java/com/afe/ModTabs.java` 了解物品栏结构
5. 读 `tools/aoa3_textures/README.md` 了解纹理流程
6. 若要改纹理，改 `tools/aoa3_textures/common.py` 后重跑流水线，再跑 `integrate_into_afe.py`
