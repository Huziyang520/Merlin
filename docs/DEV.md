# MerlinLib — Developer Guide

[English](#english) | [中文](#中文)

> The Java API: three registration lines and the hooks around them.
> For the files and commands see [`USAGE.md`](USAGE.md).

---

## English

### Depending on MerlinLib

Drop the jar into `mods/` on the client and the server, and declare the dependency in
`META-INF/mods.toml`:

```toml
[[dependencies.mymod]]
    modId="merlinlib"
    mandatory=true
    versionRange="[0.1.0,)"
    ordering="BEFORE"
    side="BOTH"
```

`ordering="BEFORE"` matters: MerlinLib's own registry work has to run before content that reads it.
Call your registration from the mod constructor:

```java
public MyMod() {
    MyEnchantments.register();
    MyEffects.register();
    MerlinApi.lifecycle().onServerStarted(server -> MyConfig.load());
}
```

Everything is reached through one entry point, `com.huziyang520.merlinlib.api.MerlinApi`:

| Call | What it is for |
|---|---|
| `MerlinApi.enchantments()` | register enchantments, and inspect what won |
| `MerlinApi.effects()` | register mob effects |
| `MerlinApi.potions()` | register potions, including the normal / long / strong variants of one effect |
| `MerlinApi.events()` | callbacks on an enchantment's own events |
| `MerlinApi.loot()` | inject enchanted books or items into vanilla loot tables |
| `MerlinApi.notices()` | a chat message shown when a player arrives |
| `MerlinApi.lifecycle()` | server starting / started / stopping and player join |
| `MerlinApi.ai()` | let a mod veto a mob's target, or make it keep its distance |

### Registering an enchantment

```java
MerlinApi.enchantments()
        .register(new ResourceLocation("mymod", "frostbite"))
        .maxLevel(3)
        .weight(5)
        .cost(10, 9, 40, 9)          // minBase, minPerLevel, maxBase, maxPerLevel
        .anvilCost(2)
        .slots("mainhand")
        .supportedItems("#minecraft:enchantable/weapon")
        .acquisition(Acquisition.DEFAULT)
        .submit();                    // registers it; build() only constructs
```

`category(EnchantmentCategory)` decides which items the enchanting table may offer it on; leave it out
for an enchantment that should never be offered there. `exclusiveSet(JsonArray)` takes the *members*,
not a tag name — on this version there is no enchantment tag layer, so a group has to be expanded
before it is handed over.

To see what actually won, including where an override came from:

```java
MerlinApi.enchantments().describe(new ResourceLocation("minecraft", "sharpness"))
        .ifPresent(info -> LOG.info("{} {}", info.source(), info.enabled()));
```

### Registering an effect

```java
MerlinApi.effects()
        .register(new ResourceLocation("mymod", "frostbite"))
        .category(MobEffectCategory.HARMFUL)
        .color(MerlinColor.CYAN)            // color("#55FFFF") and color("cyan") work too
        .onTick((level, entity, amplifier) -> {
            entity.hurt(entity.damageSources().freeze(), 1.0F);
            return true;
        })
        .submit();
```

### Registering potions

```java
// normal / long / strong variants of an effect registered above
MerlinApi.potions().potionFor(FROSTBITE).submit();
// => mymod:frostbite / mymod:long_frostbite / mymod:strong_frostbite

// or several effects by hand
MerlinApi.potions()
        .register(new ResourceLocation("mymod", "frostbite_bomb"))
        .effect(FROSTBITE, 1200, 1)
        .effect(new ResourceLocation("minecraft", "slowness"), 600)
        .variants()
        .submit();
```

### Enchantment events

```java
MerlinApi.events().register(venomEnchantment, BuiltInEvents.POST_ATTACK, (event, context) -> {
    event.target().addEffect(new MobEffectInstance(MobEffects.POISON, 100, context.level() - 1));
});
```

- Eight built-in types: `POST_ATTACK`, `MODIFY_DAMAGE`, `POST_HURT`, `POST_KILL`, `PROJECTILE_HIT`,
  `ENTITY_TICK`, `MODIFY_BLOCK_DROPS` and `POST_BLOCK_BREAK`; each event's record is nested in
  `BuiltInEvents`.
- The equipment is scanned for you (main hand, armour, off hand), and effects that outlive the swing —
  a thrown trident, an arrow in flight — are found through the weapon snapshot the projectile carries.
- The context hands you the live enchantment, the level and the item it was found on.
- A callback that throws is logged and skipped, and an event type nobody listens to costs a single bit
  test: no scan happens at all until something registers.

### Loot injection

```java
MerlinApi.loot().register(LootInjectionBuilder.create()
        .toTables("minecraft:chests/simple_dungeon")
        .asBook()
        .withEnchantments("mymod:frostbite")
        .chance(0.1F)
        .weight(1)
        .quality(1));
```

Each rule becomes one loot pool holding an enchanted book (`asBook`) or an item (`asItem`) behind a
random-chance condition. `asRandomBook()` instead drops an ordinary enchanted book whose enchantment is
rolled from the pool the table already uses (`#minecraft:on_random_loot` from 1.21 on, the discoverable
set on 1.20.1), so vanilla, this mod's and other mods' enchantments can all turn up and the rule only
decides where and how often a book appears. `LootTables` lists the vanilla table names as constants,
so a typo is a compile error instead of a rule that silently never fires. An enchantment that does not
exist is logged and skipped — a missing entry never stops a table from loading.

For an enchantment that is meant to be a treasure find, `registerEnchantedBook` is the short form: the
book holds exactly that enchantment, and it appears only in the tables you name, never in a random pool.

```java
MerlinApi.loot().registerEnchantedBook("mymod:frostbite", 0.1F, 1, 2,
        LootTables.END_CITY_TREASURE, LootTables.BASTION_TREASURE);
```

### Join notices

```java
MerlinApi.notices().register(
        new ResourceLocation("mymod", "dependency_change"),
        NoticeMode.EVERY_JOIN,
        Component.translatable("mymod.notice.dependency_change"),
        true);                        // enabled by default; the player can switch it off per mod
```

`NoticeMode` is `EVERY_JOIN`, `ONCE_PER_SAVE` or `FIRST_JOIN`. The id's namespace is the owning mod:
the per mod switch is stored under it. Colours come from the
component itself, so a line may carry as many styles as it likes. A data pack can add one at
`data/<namespace>/merlinlib/notices/<name>.json`.

### Server lifecycle

```java
MerlinApi.lifecycle().onServerStarting(() -> MyConfig.load());
MerlinApi.lifecycle().onServerStarted(server -> MyEnchantments.bind(server));
MerlinApi.lifecycle().onServerStopping(MyCache::clear);
MerlinApi.lifecycle().onPlayerJoin(player -> ...);
```

Registration is safe from a mod constructor: the callbacks are buffered and run when the loader event
fires, in registration order, and one that throws is logged without stopping the others. The two start
moments are not interchangeable — `onServerStarting` is early, so loot rules must be registered there
(while the tables are still being read), and `onServerStarted` is where the registry is ready to be
read from.

### Mob behaviour hooks

```java
MerlinApi.ai().register(new AiHook() {
    @Override
    public boolean allowsTargeting(Mob mob, LivingEntity target) {
        return !(target instanceof Player player) || !wearsTheCharm(player, mob);
    }
});
```

- Three questions, all optional: `allowsTargeting` (may the mob take that entity as its target),
  `wantsToFlee` (should it actively keep away — the library does the steering, throttled to once a
  second), and `allowsAvoiding` (may the mob's own "run away from this" behaviour apply).
- Refusing a target covers every reason vanilla asks, including retaliation; a rule that should still
  let a mob fight back checks `mob.getLastHurtByMob()` itself.
- Brain mobs are covered too, not only the ones that go through `Mob#setTarget`: the piglin family
  records hostility in its brain memories instead, and the library hooks the two places that decide it
  (recording anger, and choosing an attack target) so a rule works the same for a zombie, a piglin and
  a piglin brute.
- Nothing is scanned unless a mod registered a hook, and nothing runs on the client.

### Colours, counters and lookups

```java
int base = MerlinColor.CYAN;                       // palette constant
int parsed = MerlinColor.parse("#55FFFF").orElseThrow();
int[] tones = MerlinColor.gradient(base);          // [highlight, base, shadow]
int softer = MerlinColor.mix(MerlinColor.CYAN, MerlinColor.WHITE, 0.25F);
```

`EntityCounter` counts what a mod has granted to an entity so that only its own share is taken back —
the pattern behind "a temporary effect that ends when the enchantment is removed". `SmeltingLookup`
answers what an item smelts into.

### Rainbow and gradient text

Names with a colour gradient are one API call. Colors are assigned per character, so the gradient
survives any name length and any translation.

```java
MerlinApi.text().rainbow(name);                        // hue drifts with wall-clock time
MerlinApi.text().rainbow(name, 5000L, 0.12F);          // custom cycle length and hue distance
MerlinApi.text().rainbowStatic(name);                  // frozen rainbow
MerlinApi.text().gradient(name, 0xFFD700, 0x8A2BE2);   // frozen two-color gradient
```

- `rainbow` returns a new component; the style of the source component is kept and only the color is replaced.
- The animation is driven by `System.currentTimeMillis()`, so client and server produce the same frame
  without any packet; a tooltip therefore animates while it is open.
- `TextApi.hueToRgb(float)` is public if you need the raw color for your own rendering.

### Enchantment visuals

```java
MerlinApi.visual().styledName(name);                      // configured animated colour gradient
MerlinApi.visual().registerAnimatedGlint(stack -> ...);  // these items get the animated coloured glint
```

- `styledName` reads the client switches at call time; when the gradient is disabled it returns the input unchanged.
- A glint selector receives each rendered stack and returns whether it should use the animated glint. The vanilla glint tint, when enabled, applies to all remaining foiled items.
- The settings live in the client configuration screen under Enchantment names and Enchantment glint.

### Projectile block hits

```java
MerlinApi.projectileBlocks().onBlockHit(event -> {
    ItemStack weapon = event.weapon();                    // the bow, crossbow or other item that fired it
    BlockHitResult hit = event.hitResult();
    MerlinApi.projectileBlocks().placeBlock(event.level(), event.projectile(), hit,
            InteractionHand.MAIN_HAND, torchStack);       // vanilla placement rules; consumes one on success
});
```

- The handler runs on the server after a projectile hits a block. `event.owner()` is the shooter when one exists.
- `placeBlock` accepts any `BlockItem` stack and delegates to vanilla placement, so wall/floor variants, survival checks and block updates behave as they do for a player.

### Knockback that works on every target line

```java
MerlinApi.combat().knockback(target, 0.4D, dx, dz);
```

`LivingEntity.knockback` lost its three-argument form in 26.3 and gained a five-argument one. This helper
calls whichever form the running version has, so one call site works on 1.20.1, 1.21.1 and 26.x.
`dx`/`dz` are a direction, not a distance — normalise them before calling. Knockback resistance is
honoured, and the call does nothing on the client.

### Enchantment evolution

Rules are registered per source enchantment. Every rule carries its own evolve chance, transmute chance,
lapis cost and duration; MerlinLib does not apply shared defaults. `register` ignores a second rule for
the same source, while `replace` swaps the existing rule in place or registers it when none exists.

```java
EvolutionRule rule = new EvolutionRule(from, to, 0.75F, 0.05F, 12, 240);
MerlinApi.evolution().register(rule);

// After this enchantment's own configuration changed:
MerlinApi.evolution().replace(rule);
```

The longer constructor adds three constraints: the source enchantment's minimum level, whether the source stays on
the item next to the target, and an optional item tag the stack must be in. The short constructor means level 1,
the source is replaced, and any item is accepted. A rule never matches a stack that already carries its target, so a
keep-source evolution cannot run twice on the same item.

```java
EvolutionRule rule = new EvolutionRule(from, to, 0.90F, 0.0F, 64, 240, 5, true, myItemTag);
```

The last constructor also accepts a list of enchantment ids to restrict transmutation to; an empty list keeps the default
behaviour of picking from the whole enchantment registry.

```java
EvolutionRule rule = new EvolutionRule(from, to, 0.75F, 0.20F, 8, 120, 3, false, null, 0,
        List.of(Identifier.withDefaultNamespace("frost_walker"), Identifier.withDefaultNamespace("soul_speed")));
```

### Afterimages

`MerlinApi.afterimage()` records how a living entity looks right now and replays that look as a translucent
ghost that fades out. The ghost keeps the entity's skin, pose and limb animation from the moment it was
recorded, so several emitted together read as a trail of afterimages. It is client only: call `emit` from
client code (for example a client tick event) on the entity whose renderer is a `LivingEntityRenderer`.

```java
// lifetimeTicks: how many ticks the ghost lingers before it is gone
// startAlpha: opacity at birth (1.0 = opaque)
MerlinApi.afterimage().emit(player, 14, 0.8F);

// fourth argument: a 0xRRGGBB tint, fixed for the ghost's whole life
MerlinApi.afterimage().emit(player, 14, 0.8F, 0xFF3355);
```

`emit(entity)` uses a 12 tick lifetime and 0.8 opacity; `emit(entity, lifetimeTicks)` keeps that opacity.
`emitSteady(...)` takes the same arguments but holds the ghost at `startAlpha` for its whole lifetime instead of
fading out. `dissolve(entity, delayTicks, intervalTicks)` keeps that entity's live ghosts for `delayTicks`,
then dismisses them oldest first (the newest is the last to go), one every `intervalTicks`.
`clear()` drops every live ghost and `count()` reports how many are alive. Ghosts are removed automatically
when the level changes. While the camera is in first person the local player's own ghosts are not drawn, so
they never block the view.

---

## 中文

### 依赖 MerlinLib

把 jar 放进客户端与服务端的 `mods/`，并在 `META-INF/mods.toml` 里声明前置：

```toml
[[dependencies.mymod]]
    modId="merlinlib"
    mandatory=true
    versionRange="[0.1.0,)"
    ordering="BEFORE"
    side="BOTH"
```

`ordering="BEFORE"` 是必须的：MerlinLib 自己的注册要先跑完，读它的业务代码才有内容可读。
注册调用放在模组构造器里即可。

统一入口是 `com.huziyang520.merlinlib.api.MerlinApi`，八条主线与英文部分那张表一致：
`enchantments()` 附魔、`effects()` 效果、`potions()` 药水、`events()` 附魔事件、`loot()` 战利品注入、
`notices()` 进服提示、`lifecycle()` 服务器生命周期、`ai()` 生物行为挂钩。

### 注册附魔

```java
MerlinApi.enchantments()
        .register(new ResourceLocation("mymod", "frostbite"))
        .maxLevel(3)
        .weight(5)
        .cost(10, 9, 40, 9)          // minBase, minPerLevel, maxBase, maxPerLevel
        .anvilCost(2)
        .slots("mainhand")
        .supportedItems("#minecraft:enchantable/weapon")
        .acquisition(Acquisition.DEFAULT)
        .submit();                    // 真正写入；只构建用 build()
```

`category(EnchantmentCategory)` 决定附魔台会把哪些物品拿出来附它；不希望出现在附魔台的附魔不要写它。
`exclusiveSet(JsonArray)` 要的是**展开后的成员 id**，不是标签名——本版本没有附魔标签层。

查询最终生效状态（含覆盖来源）：`MerlinApi.enchantments().describe(id)`。

### 注册效果 / 药水

```java
MerlinApi.effects()
        .register(new ResourceLocation("mymod", "frostbite"))
        .category(MobEffectCategory.HARMFUL)
        .color(MerlinColor.CYAN)            // 也支持 color("#55FFFF") 或 color("cyan")
        .onTick((level, entity, amplifier) -> {
            entity.hurt(entity.damageSources().freeze(), 1.0F);
            return true;
        })
        .submit();

// 普通 / 长效 / 强力三个药水
MerlinApi.potions().potionFor(FROSTBITE).submit();
```

### 附魔事件

```java
MerlinApi.events().register(venomEnchantment, BuiltInEvents.POST_ATTACK, (event, context) -> {
    event.target().addEffect(new MobEffectInstance(MobEffects.POISON, 100, context.level() - 1));
});
```

八种内置事件：`POST_ATTACK`、`MODIFY_DAMAGE`、`POST_HURT`、`POST_KILL`、`PROJECTILE_HIT`、
`ENTITY_TICK`、`MODIFY_BLOCK_DROPS`、`POST_BLOCK_BREAK`。装备由库帮你扫（主手、护甲、副手）；挥砍结束后
仍在生效的武器效果——投出去的三叉戟、飞行中的箭——通过弹射物携带的武器快照找到。回调抛异常只记日志并
跳过；没有人监听的事件类型只做一次位测试。

### 战利品注入

```java
MerlinApi.loot().register(LootInjectionBuilder.create()
        .toTables("minecraft:chests/simple_dungeon")
        .asBook()
        .withEnchantments("mymod:frostbite")
        .chance(0.1F)
        .weight(1)
        .quality(1));
```

每条规则变成一个战利品池，池里是按随机概率判定的附魔书（`asBook`）或指定物品（`asItem`）。
`asRandomBook()` 掉的是普通随机附魔书——内容取自这张箱子平时用的随机池（1.21 起为
`#minecraft:on_random_loot`，1.20.1 为可发现附魔集），原版、本模组与其它模组的附魔都可能出现，
规则只决定"哪个表、多少概率出一本书"。
`LootTables` 把原版表名写成常量，拼错是编译错误，而不是"规则悄悄不触发"。写错的附魔只记日志跳过，
绝不让一张表加载失败。

想做成"宝藏专属附魔"时用短形式 `registerEnchantedBook`：书里固定就是那个附魔，只出现在你点名的表里，
不会混进随机池。

```java
MerlinApi.loot().registerEnchantedBook("mymod:frostbite", 0.1F, 1, 2,
        LootTables.END_CITY_TREASURE, LootTables.BASTION_TREASURE);
```

### 进服提示

`MerlinApi.notices().register(id, NoticeMode.EVERY_JOIN, Component..., true)`。三种时机：
`EVERY_JOIN` / `ONCE_PER_SAVE` / `FIRST_JOIN`。**id 的命名空间就是归属模组**，逐模组开关就存在这个命名空间下，
逐模组开关也存在它名下。颜色来自组件本身。数据包也可以加，位置
`data/<命名空间>/merlinlib/notices/<名字>.json`。

### 服务器生命周期

```java
MerlinApi.lifecycle().onServerStarting(() -> MyConfig.load());
MerlinApi.lifecycle().onServerStarted(server -> MyEnchantments.bind(server));
```

在模组构造器里注册是安全的：回调先缓冲、等加载器事件触发时按注册顺序执行，某一条抛异常只记日志、
不影响其余。两个"启动"时机不能互换——战利品规则必须挂在更早的 `onServerStarting` 上，
而"注册表已经可以读了"是 `onServerStarted`。

### 生物行为挂钩

`MerlinApi.ai().register(new AiHook() { ... })`，三个可选问题：`allowsTargeting`（能否把该实体当作目标）、
`wantsToFlee`（是否应主动远离，转向由库负责、每秒最多一次）、`allowsAvoiding`（它自己的躲避行为是否生效）。
否决目标覆盖原版的所有提问理由（含被打还手）；希望"主动惹它照打"的规则自己看 `mob.getLastHurtByMob()`。

**Brain 生物同样覆盖**：猪灵族不把敌意写进 `Mob#target`，而是写进 Brain 的记忆，库挂钩了决定它的两处
（记录愤怒、选择攻击目标），所以同一条规则对僵尸、猪灵与猪灵蛮兵表现一致。没有任何模组登记挂钩时
整条路径直接短路；客户端侧完全不跑。

### 彩色文本

带渐变的名称只需一次调用。颜色逐字分配，名称长度或译文变化都不影响渐变。

```java
MerlinApi.text().rainbow(name);                        // 色相随时间流动
MerlinApi.text().rainbow(name, 5000L, 0.12F);          // 自定义循环时长与色相间距
MerlinApi.text().rainbowStatic(name);                  // 静态彩虹（不随时间变化）
MerlinApi.text().gradient(name, 0xFFD700, 0x8A2BE2);   // 静态双色渐变
```

- 返回新的组件；源组件的样式保留，只替换颜色。
- 动画取自 `System.currentTimeMillis()`，客户端与服务端得到同一帧、不需要发包，所以提示框开着时会持续流动。
- 需要自己渲染时可以直接用公开的 `TextApi.hueToRgb(float)` 取色。

### 附魔视觉

```java
MerlinApi.visual().styledName(name);                      // 应用配置的动态彩色渐变
MerlinApi.visual().registerAnimatedGlint(stack -> ...);  // 选中的物品使用动态彩色光效
```

- `styledName` 每次调用时读取客户端开关；关闭渐变时原样返回输入组件。
- 光效选择器会收到每个被渲染的物品栈，返回是否使用动态光效。开启原版光效染色时，其余带附魔光效的物品使用配置的原版染色。
- 相关开关位于客户端配置界面的「附魔名称」与「附魔光效」两页。

### 弹射物命中方块

```java
MerlinApi.projectileBlocks().onBlockHit(event -> {
    ItemStack weapon = event.weapon();                    // 发射它的弓、弩或其他物品
    BlockHitResult hit = event.hitResult();
    MerlinApi.projectileBlocks().placeBlock(event.level(), event.projectile(), hit,
            InteractionHand.MAIN_HAND, torchStack);       // 走原版放置规则，成功时消耗一个
});
```

- 回调在服务端、弹射物命中方块之后执行；`event.owner()` 是发射者（存在时）。
- `placeBlock` 接受任意 `BlockItem` 物品栈并交给原版放置逻辑，墙上/地面变体、生存检查与方块更新都与玩家放置一致。

### 击退

```java
MerlinApi.combat().knockback(target, 0.4D, dx, dz);
```

26.3 删掉了三参 `LivingEntity.knockback`、只剩五参版本，1.21.1 与 1.20.1 仍是三参。这个入口按运行版本
调用对应形态，一处调用三线通用。`dx` / `dz` 是方向不是距离，调用前自己归一化；会走击退抗性，客户端调用无效。

### 附魔进化

规则按来源附魔注册，每条规则自己携带进化率、转化率、青金石成本与时长，MerlinLib 不套用共享默认值。
同一来源重复调用 `register` 会被忽略；`replace` 会原地替换已有规则，没有则注册，适合该附魔的配置变化后刷新。

```java
EvolutionRule rule = new EvolutionRule(from, to, 0.75F, 0.05F, 12, 240);
MerlinApi.evolution().register(rule);

// 该附魔自己的配置变化后：
MerlinApi.evolution().replace(rule);
```

长构造器额外带三个约束：源附魔的最低等级、成功后是否保留源附魔、物品必须属于的可选物品标签。
短构造器等价于源等级 1、替换源附魔、不限物品。已经带着目标附魔的物品不会再命中规则，所以保留源附魔的进化不会对同一件物品重复进行。

```java
EvolutionRule rule = new EvolutionRule(from, to, 0.90F, 0.0F, 64, 240, 5, true, myItemTag);
```

最后一个构造器还可传入一组附魔 id，把转化结果限定在这些附魔内；留空时维持从整个附魔注册表按权重抽取的默认行为。

```java
EvolutionRule rule = new EvolutionRule(from, to, 0.75F, 0.20F, 8, 120, 3, false, null, 0,
        List.of(Identifier.withDefaultNamespace("frost_walker"), Identifier.withDefaultNamespace("soul_speed")));
```

### 残影

`MerlinApi.afterimage()` 把一个活体实体当前的外观与姿态记录下来，渲染成半透明、逐渐淡出的虚影。
虚影保留记录那一刻的皮肤、姿态与肢体动画，连续调用 `emit` 就会在身后排出一串残影。只在客户端可用：
请在客户端代码（如客户端 tick 事件）里对渲染器为 `LivingEntityRenderer` 的实体调用 `emit`。

```java
// lifetimeTicks：虚影存在多少 tick 后消失
// startAlpha：生成时的不透明度（1.0 = 不透明）
MerlinApi.afterimage().emit(player, 14, 0.8F);

// 第四个参数：0xRRGGBB 染色，整个虚影寿命内不变
MerlinApi.afterimage().emit(player, 14, 0.8F, 0xFF3355);
```

`emit(entity)` 等价于 12 tick 寿命、0.8 不透明度；`emit(entity, lifetimeTicks)` 沿用该不透明度。
`emitSteady(...)` 参数相同，但虚影整个寿命内都保持 `startAlpha`，不会逐渐淡出。
`dissolve(entity, delayTicks, intervalTicks)` 先让该实体当前的虚影停留 `delayTicks`，再按从旧到新
（后出现的后消失）每隔 `intervalTicks` 消失一个。
`clear()` 清掉当前所有虚影，`count()` 返回当前存活数量。切换世界时虚影会自动丢弃。第一人称镜头的
时候不画本地玩家自己的虚影，不会挡住视野。
