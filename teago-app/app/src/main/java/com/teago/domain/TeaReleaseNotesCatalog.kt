package com.teago.domain

/** 单条面向用户的版本更新历程条目。 */
data class TeaReleaseNote(
    val version: String,
    val date: String,
    val title: String,
    val highlights: List<String>,
    val isLatest: Boolean = false,
)

/**
 * TeaGo 产品向版本更新历程目录（供全屏设置「关于 TeaGo」展示）。
 */
object TeaReleaseNotesCatalog {

    val releases: List<TeaReleaseNote> = listOf(
        TeaReleaseNote(
            version = "v1.2.0",
            date = "2027-01-01",
            title = "多配色方案主题体系、「墨松茶室」深色模式与自定义主色",
            isLatest = true,
            highlights = listOf(
                "全局多配色体系：全屏设置新增「外观配色」分段，支持浅色 / 深色（墨松茶室）/ 跟随系统三种显示模式与实时系统栏图标适配",
                "6 套东方茶席预设 + 自定义主色：内置宣纸青瓷、琥珀岩韵、祁红朱砂、青花靛蓝、紫砂古韵、松烟极简，支持茶席快捷色点、HSV 三轴实时滑块与 #RRGGBB HEX 自定义",
                "3 档页面底色与实时预览：支持「宣纸暖白 / 素雅纯净 / 主色微染」底色风格，顶部内置实时迷你茶卡预览与一键恢复默认宣纸青瓷",
                "全应用语义自适应：茶类/状态/风味轮与风味标签在深色与自定义配色下自动调优对比度，主按钮白字高对比兜底",
            ),
        ),
        TeaReleaseNote(
            version = "v1.1.0",
            date = "2027-01-01",
            title = "茶桌双模式评茶、茶账本洞察、DeepSeek 问茶与独立普洱茶分类",
            highlights = listOf(
                "独立「普洱茶」分类：从黑茶中单独拆出普洱茶（GB/T 22111），建卡、筛选、国标速查与 AI 识图全链路区分",
                "茶柜升级：精简为 4 档状态与 4 档口碑色标（必囤/口粮/无感/避坑），新增多维排序、口碑快筛与「茶账本洞察」抽屉；建卡补全「购入渠道」与「季别/工艺特征」",
                "「茶桌」工作台与双模式评茶：内置功夫泡分泡计时器；评茶拆分为「日常品饮（轻记）」与「国标审评（23776）」，日常记录不再污染客观国标分",
                "功夫茶记忆与排障：恢复紧凑留影条，评茶页支持当场选口碑、记水质/醒茶/前中后段出汤变化与「★ 最佳泡法」一键复用，并接入 AI 冲泡排障",
                "AI 双通道与全屏设置：识图模型与 DeepSeek 问茶模型分离配置，茶谱首位接入「AI 问茶（支持 @ 引用茶卡）」，新增全屏设置页与关于中心",
            ),
        ),
        TeaReleaseNote(
            version = "v1.0.3",
            date = "2026-12-29",
            title = "4 段式茶谱与交互式茶学实验室",
            highlights = listOf(
                "茶谱补充六大茶类氧化光谱、5 档茶多酚/氨基酸适饮风味带、16 条茶圈误区辟谣与 7 篇茶学深读科普",
            ),
        ),
        TeaReleaseNote(
            version = "v1.0.1",
            date = "2026-12-29",
            title = "桌面长按快捷识茶与国标选项化自动打分",
            highlights = listOf(
                "支持桌面长按图标直达「拍照录入」与阅后即焚「快速识茶」，拍干茶/茶汤/棉纸可追问并一键转入茶卡",
                "国标五因子升级为全 11 类审评形态的 4 档基线 + 亮点/缺陷点选自动计分",
            ),
        ),
        TeaReleaseNote(
            version = "v1.0.0",
            date = "2026-12-29",
            title = "TeaGo 1.0 正式版：32 份国标离线库、风味轮防跳动与茶情问答",
            highlights = listOf(
                "内置 28 项单品国标及分类/审评/术语/贮存共 32 份国标离线速查，评茶页内置国标分泡计时与甲乙丙对照",
                "新增茶品详情页 AI 茶情速查卡、多轮 AI 问茶抽屉与一键复制茶名",
            ),
        ),
        TeaReleaseNote(
            version = "v0.4.0",
            date = "2026-12-28",
            title = "茶柜四宫格封面与《中国茶图鉴》四位一体联动",
            highlights = listOf(
                "列表与双列画廊统一展示「包装/干茶/汤色/茶底」四图拼凑封面，支持详情单图重拍/换图/删除",
                "打通《中国茶图鉴》自动匹配、智能冲泡参数推荐、五因子感官对照与茶谱收集点亮",
            ),
        ),
        TeaReleaseNote(
            version = "v0.3.0",
            date = "2026-12-28",
            title = "包装标签档案闭环与全屏大图查看器",
            highlights = listOf(
                "支持随茶卡保存 1~2 张包装正反面压缩照片与 8 项食品标签信息，并新增双指缩放全屏看图器",
            ),
        ),
        TeaReleaseNote(
            version = "v0.2.0",
            date = "2026-12-28",
            title = "AI 拍包装自动填表与评茶交互升级",
            highlights = listOf(
                "接入 OpenAI 兼容多模态视觉模型，拍包装一键补齐空缺字段并保留手填内容",
                "扩展 8 大家族 128 词风味轮，支持双击风味词直接写入短评",
            ),
        ),
        TeaReleaseNote(
            version = "v0.1.0",
            date = "2026-12-28",
            title = "TeaGo 首个 MVP 闭环版本",
            highlights = listOf(
                "落地「宣纸青瓷」离线茶柜、克价/单泡成本换算、GB/T 23776-2018 双轨审评与 Obsidian 局域网纯扫码双向同步",
            ),
        ),
    )
}
