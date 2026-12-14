# Project 3: Build Your Own World (BYOW) 设计文档

## 1. 画布尺寸与坐标系

- **画布尺寸**：`WIDTH = 80`，`HEIGHT = 40`（以瓦片为单位）。
- **坐标系**：遵循 `TERenderer` 约定，`world[x][y]` 的原点 `(0, 0)` 位于**左下角**，`x` 向右递增（`0 <= x < WIDTH`），`y` 向上递增（`0 <= y < HEIGHT`）。
- **空位约定**：所有未使用区域必须显式填充为 `Tileset.NOTHING`，不能保留 `null`。
- **3B 扩展预留**：后续在 Project 3B 添加顶部/底部 HUD 时，可在不改动核心地图尺寸的前提下，通过 `TERenderer.initialize(WIDTH, HEIGHT + HUD_HEIGHT, 0, 0)`（或设置 `yOffset`）预留状态栏区域。

## 2. 核心类与职责（Project 3A）

### `core.Room`
- 不可变矩形房间数据类，描述房间内部**地板区域**的位置与尺寸：
  - `x`, `y`：房间左下角地板格子的坐标。
  - `width`, `height`：房间地板的宽度与高度。
- 核心方法：
  - `getX()`, `getY()`, `getWidth()`, `getHeight()`：基础访问器。
  - `centerX()`, `centerY()`：返回房间中心坐标，用于后续走廊连接。
  - `overlaps(Room other, int padding)`：判断两个房间在四周额外留出 `padding` 格边距的情况下是否发生重叠（例如 `padding = 1` 可保证两房间之间至少隔开 1 格用于放墙）。

### `core.World`
- 核心成员：
  - `TETile[][] tiles`：二维瓦片网格。
  - `Random random`：基于输入 `long seed` 初始化的伪随机数生成器，保证相同种子产出完全一致的世界。
  - `List<Room> rooms`：记录已生成的所有合法房间。
- 生成流程（三段式生成）：
  1. `initEmptyWorld()`：将 `tiles` 全部初始化为 `Tileset.NOTHING`。
  2. `generateRooms()`：在边界内（四周至少留 1 格给墙壁）随机生成若干互不重叠的矩形房间并铺上 `Tileset.FLOOR`。
  3. `connectRooms()`：连接所有房间，挖出宽度为 1 的 L 形走廊（`Tileset.FLOOR`），保证全图连通且无死胡同。
  4. `buildWalls()`：扫描全图，在紧邻地板的 `Tileset.NOTHING` 格子统一放置 `Tileset.WALL`。
- 对外接口：`getTiles()` 返回生成后的 `TETile[][]`。

### `core.Main`
- Project 3A 阶段程序入口：使用固定 `seed` 构造 `World`，通过 `TERenderer` 初始化窗口并调用 `renderFrame` 渲染世界。

## 3. 3A 生成算法概览

1. **先铺房间地板**：循环尝试随机位置与宽高（保留边界 1 格缓冲），通过 `Room.overlaps(other, 1)` 避免重叠。
2. **再挖走廊地板**：将房间按顺序或最近邻连接，在两房间中心之间先横后纵（或先纵后横）挖出宽度为 1 的 L 形 `FLOOR` 走廊，自然具备拐弯且消除死胡同。
3. **最后统一刷墙**：遍历网格，凡是当前为 `Tileset.NOTHING` 且 8 邻域中存在 `Tileset.FLOOR` 的格子全部设为 `Tileset.WALL`。该顺序可彻底避免走廊穿过或贴近房间时在房间内部残留多余墙壁。

## 4. Project 3B 预留扩展点

- `Engine` / `Game`：负责主菜单（`MENU`）、种子输入（`SEED_INPUT`）、游玩循环（`PLAYING`）的状态机与键盘/鼠标交互控制。
- `HUD`：在游戏循环中根据 `StdDraw.mouseX()` / `StdDraw.mouseY()` 实时读取并展示当前指针下的瓦片描述。
- `SaveManager`：负责将种子、角色位置、RNG 状态或操作序列持久化到 `save.txt`，并在读档时无损恢复。
