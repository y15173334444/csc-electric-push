# CSC: Electric Push「电推」

Create: Schematic Compute 的第一个附属模组：**Sable 子级推进器原型**。推进比例由 CSC
节点图控制——图里一个数，变成子级上的一股定向推力。

The first addon mod for Create: Schematic Compute: **a Sable sub-level thruster prototype**.
Its push ratio is driven by a CSC node graph — one number in the graph becomes directed
thrust on a sub-level.

<a id="姊妹仓--sibling-repos"></a>
<a id="repository-index"></a>
## 仓库索引 / Repository index

| 仓库 / Repository | 定位 / Role | 内容 / Features |
| --- | --- | --- |
| [create-schematic-compute](https://github.com/y15173334444/create-schematic-compute) | 主仓 / Core | 蓝图计算机、节点图编辑器与附属开发 API / Programmable computers, node graph editor and public addon API |
| [csc-aviation](https://github.com/y15173334444/csc-aviation)（航空） | **主力附属 / Flagship addon** | 周期变距旋翼、共轴反桨核心与物理轴承 / Cyclic-pitch rotors, coaxial hubs and physics bearings |
| [csc-electric-push](https://github.com/y15173334444/csc-electric-push)（电推） | **实战示例 / Practical example** | 用「推进比例」节点和「最大推力」滑块控制 Sable 推进器 / Control a Sable thruster with the Push Ratio node and the Max thrust slider |

## 机制 / Mechanism

- **控制面**：右键电推打开自持图（CSC 方块惯例），图里放「推进比例」节点（CSC 1.3.0
  公开 API 自定义节点）——`ratio` 输入给比例（0–1）、`applied` 输出钳制回读、TEXT 参数
  `pos` **留空 = 写自己**；蓝图机图里的同款节点填 `pos`（`"x y z"`）即远程写。
- **执行面**：电推 BE 实现 Sable `BlockEntitySubLevelActor`，每个物理子步在专属
  「电推推力」力组排队点力（方块中心、朝向 × 满推力 × 比例 × timeStep，帧率无关）。
- **方块**：`FACING` 六向 = 推力方向；Create 扳手转向；潜行扳手收回保留 NBT；
  `ACTIVE` 亮 = 图上正给比例；红石邻接信号 = 启停门。
- **最大推力**：右键开图后，侧栏「方块」板块里的「最大推力」页（CSC 公开 API 的
  方块设置页）用滑块设 0–500 N；推力的实际上限 = 该值 × 比例，随 BE NBT 存读、服务端
  权威、客户端滑块乐观回显。旧档没有该键时按满推力读入。

- **Max thrust**: after opening the graph, the "Max thrust" page in the sidebar Block
  section (CSC's public Block-settings API) sets 0–500 N with a slider; the effective
  ceiling is that value × the push ratio. It rides the BE NBT, is server-authoritative,
  and the client slider echoes optimistically; old saves without the key read full thrust.

Design note (mechanism level): [docs/electric-push-design.md](docs/electric-push-design.md).

## 依赖 / Dependencies

全部强制 / all mandatory: `create_schematic_compute` `[1.3.0,)`（模组区间只表达最低发行线；
API 兼容性按 `ApiVersion` 判别——本附属的 API 兼容区间 = `[0.1.0, 0.2.0)`（0.x 的 y 升级
即破坏性变更），init 期按区间守门）、
`create` `[6.0.10,)`、`sable` `[1.2.2, 2.1)`。编译接线复用主仓形态：Create 走 Modrinth Maven，
Sable 用 `libs/` 四件套，CSC 按兄弟目录 `build/libs` 产物编译。

## 构建与运行 / Build & run

```bash
# 1. 先构建主仓 CSC jar（兄弟目录 build/libs 产物）
../create-schematic-compute/gradlew jar

# 2. 构建本模组（编译 + 单测）
./gradlew build
#    对别处的 CSC 产物编译（例如隔离 worktree）：
#    ./gradlew build -PcscJar=../csc-addon-node-api/build/libs/create-schematic-compute-1.3.0.jar

# 3. 开发客户端（--no-daemon 必带：daemon 会在字体初始化崩）
./gradlew runClient --no-daemon
```

## 手动验收 / Manual acceptance

1. 创造栏拿「电推」放置，Create 扳手转向到推力方向。
2. 蓝图计算机开图 → CUSTOM「推进比例」节点 → `pos` 填电推坐标 → `CONST` 比例连入
   `ratio` → 电推 `ACTIVE` 亮起。
3. 右键电推开图 → 侧栏「方块」→「最大推力」页：滑块拉到 200 N，回到图里给满比例，
   观察推力约为 500 N 档位的 40%（调 0 则完全不出力）。
4. 用 Sable 装配把电推装进子级，图内给比例，观察子级受推。

## 内容侧模组 / Content-side mods

`content-mods/` 放只进 dev 运行时的内容模组（现为 Create Aeronautics 捆绑包——内容
素材；物理化本体是 Sable）——不编译、不进 mods.toml 依赖、jar 不入库。详见
[content-mods/README.md](content-mods/README.md)。

`content-mods/` holds content-only mods for the dev runtime (currently the Create
Aeronautics bundle, for portable physicalization play) — never compiled against,
never declared as dependencies, jars never committed. See
[content-mods/README.md](content-mods/README.md).

## 原型边界 / Prototype boundaries

只对 Sable 子级生效；无供电模型；占位贴图；控制面仅蓝图机宿主（自定义节点现行
准入名单）。推进比例 ∈ [0,1] 线性缩放推力（满比例 500.0 N，常量可调）。

Acts inside Sable sub-levels only; no power model; placeholder textures; the blueprint host
is the only control plane (the custom-node roster's current enrolment). The push ratio lives
in [0, 1] and scales thrust linearly (500.0 N at full ratio, a tunable constant).
