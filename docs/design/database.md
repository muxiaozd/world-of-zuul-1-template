# 单机存档与恢复

每个槽对应 SQLite 中的一行。一次保存与读取都是整局操作，世界中只有一个玩家。把地点和物品的可变状态放入同一份 JSON，可以用一条写入语句同时更新背包、地面和历史。代价是不能直接用普通列索引统计玩家持有的各类道具。

~~~mermaid
erDiagram
    saves {
        TEXT slot PK "槽名"
        INTEGER format_version "格式版本"
        TEXT map_version "地图版本"
        INTEGER detail_on "抵达后展开物品"
        TEXT progress_json "本局进度"
    }
~~~

表结构与预编译 SQL 见 [SaveStore.java](../../src/cn/edu/whut/sept/zuul/SaveStore.java)。默认文件为工作目录的 `zuul.db`。仅新建一局或查看空存档列表不会创建数据库。槽名区分大小写，允许 1–32 个英文字母、数字、下划线或连字符。未指定槽名时用 `default`。

## 进度字段

| 字段 | 读档时核对的内容 |
| --- | --- |
| `name`、`currentRoom` | 姓名非空，当前房间存在且可停留 |
| `history` | 由最近到最早排列，允许重复经过普通房间 |
| `weightLimit` | 饼干存在时为 5，食用后为 7 |
| `backpack`、`rooms` | 物品标识合法，房间齐全，每件未消耗物品只有一个归属，负重不越界 |
| `largePrint` | 可选布尔值，旧档缺省为标准字号 |

## 读写时序

~~~mermaid
sequenceDiagram
    participant UI as 控制台或手册
    participant S as LocalGameService
    participant J as GameSnapshot
    participant D as SaveStore
    participant W as WorldLoader
    UI->>S: save lab1
    S->>J: 将玩家和世界编码为 JSON
    J-->>S: 进度数据
    S->>D: 按槽名插入或更新一行
    D-->>S: 写入结果
    S-->>UI: 确认保存或提示失败
    UI->>S: load lab1
    S->>D: 按槽名查询
    D-->>S: 存档记录或错误
    alt 缺档或字段类型和格式版本错误
        S-->>UI: 返回错误并保留原局
    else 基础检查通过
        S->>W: 创建不带初始物品的地图
        W-->>S: 新世界
        S->>J: 核对地图版本后解析并恢复
        alt 地图或进度不兼容
            S-->>UI: 放弃临时状态
        else 全部校验通过
            S->>S: 切换玩家、世界、命令绑定和偏好
            S-->>UI: 确认读档并刷新
        end
    end
~~~

读档时跳过新游戏的物品分配，防止已经吃掉的饼干重新出现。存档不记录随机数生成器的未来序列。恢复的是玩家已经经历的路径，下次进入传送室仍会重新抽取落点。

[异常版本复现](../process/defect-log.md) · [存储测试](../../test/cn/edu/whut/sept/zuul/SaveStoreTest.java) · [操作说明](../../README.md#存档与读档)
