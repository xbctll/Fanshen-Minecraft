# 按玩法读源码

[回首页](../README.md) · [开发手记](field-notes.md)

如果只想看两分钟，先看这幅图。第四章里，金线跟着当前任务走。左边是章节，右下角的「查看前置」能把人带到还没满足的条件上。

![暮色三境的任务图，选中制作雪怪角盔，右下角可查看前置](images/twilight.png)

## 一条线为什么画在这里

图里挨在一起的两件事，玩法上未必有先后顺序。读这部分代码时，可以把「需要先做什么」和「怎么把它画清楚」分开看。

| 想知道什么 | 可以先读 |
| --- | --- |
| 到底要做什么 | [主线目标表](../变身模组/主线/矿井/resources/expedition.tsv) 和 [分支目标表](../变身模组/主线/矿井/resources/routes.tsv) |
| 两个流派在一章里分别做什么 | [ChapterRoad.java](../变身模组/主线/矿井/src/ChapterRoad.java) 里的 `BOOK`，每章各有一组条件 |
| 任务在哪、哪几条线能共用一段 | [ChapterChart.java](../变身模组/主线/矿井/src/ChapterChart.java) 把任务放到章图上，入口书签不会重复计算任务 |
| 六个小目标怎么排得下 | [BranchLayout.java](../变身模组/主线/矿井/src/BranchLayout.java) 给穿过图标、相互交叉的排法更高的代价 |
| 画出来的线能不能信 | [ChapterChartCheck.java](../变身模组/主线/矿井/test/ChapterChartCheck.java) 对照真实前置，[ChapterLinesCheck.java](../变身模组/主线/矿井/test/ChapterLinesCheck.java) 检查线段与节点的位置 |

我很在意第三章的分叉。装上异种部位、保持人形去击败矿监，是掠夺线要检验的事。走另一条路的人，可以去做「盔甲架旁」，也可以把老六救出来，等他应声。这里说的是两条路各自的特殊条件，章内还有路线进度要求。

## 一颗头颅占了哪些位置

以首页的娜迦为例，打开 [部位表](../变身模组/resources/organs.tsv)，搜索 `twilightforest:naga`。同一物种能提供哪些部位，和角色此刻能装上哪几件，是两个问题。

[OrganRules.java](../变身模组/src/fanshen/OrganRules.java) 里有部位、占位和代价。[Harvest.java](../变身模组/src/fanshen/Harvest.java) 处理实际获得和装配。[OrganScreen.java](../变身模组/src/fanshen/OrganScreen.java) 把结果显示给玩家。

读完可以对照 [FirstPairCheck.java](../变身模组/test/FirstPairCheck.java) 和 [OrganCheck.java](../变身模组/test/OrganCheck.java)。两件遗蜕来自同一种生物，也可能因为位置冲突，没法同时装上。

<a id="request"></a>

## 一次装配请求

在单人游戏里，菜单暂停了，玩家还在点按钮。这个时候能不能换装备？

1. 从 [GearScreen.java](../变身模组/src/fanshen/GearScreen.java) 搜索 `LocalAction.submit`，看一次点击交给了谁。
2. 到 [LocalAction.java](../变身模组/src/fanshen/LocalAction.java) 看 `submit` 和 `resolve`。排进队列之后，玩家还可能换维度或重登。执行前需要再检查一次当前角色和连接。
3. 看 [Loadout.java](../变身模组/src/fanshen/Loadout.java) 中的 `Request`，再对照 [装备变化测试](../变身模组/test/GearChangeCheck.java) 与 [本机请求测试](../变身模组/test/LocalActionCheck.java)。

游戏里能直接验证的，是同一次暂停中把 16 件全部卸掉再装上，退出重进，核对 80 个槽位和持刀属性。服务端每次写入的次数，需要单独的记录。两者的差别在 [掉线那一段](field-notes.md#gear) 里。

## 写给玩家的字放在哪

[Dispatch.java](../变身模组/主线/矿井/src/Dispatch.java) 里能找到《借一盏灯》。每封信的两段话、触发条件和奖励放在一起。[RelayScreen.java](../变身模组/主线/矿井/src/RelayScreen.java) 负责玩家翻开信件时能看到的内容。想读更多可以翻 [委托表](../变身模组/主线/矿井/resources/field_notes.tsv) 和 [路线短文](../变身模组/主线/矿井/resources/route_story.tsv)，后两份会提前透露剧情。

## 其余模块

| 模块 | 入口 |
| --- | --- |
| 万物化身 | [变身、借技与移植](../变身模组/src/fanshen) |
| 井下第六人 | [矿井、任务、五界与战斗](../变身模组/主线/矿井/src) |
| 同契 | [实物饰品](../变身模组/实物饰品/src) |
| 暮色归途 | [归途](../变身模组/归途/src) |
| 八方行记 | [行记](../变身模组/归途/guide) |
| 随身行囊 | [行囊与恢复](../变身模组/行囊/src) |
| 猎印 | [连携](../变身模组/连携/src) |

这份快照只收录上述模块的源码、测试和配套资源，按原有相对路径排列。部分测试需要 Forge、其他模组和本地构建环境，测试目录也包含制图工具。开发机专用脚本、第三方依赖和测试世界未随仓库提供。本文提到的实机结果来自开发记录，本次整理没有再跑一遍游戏。
