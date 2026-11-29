package com.liomix.virgo.feature.detect.scripts

/**
 * 注入到页面里的样式：**只留那张表，且只留内容**。
 *
 * 四段，按顺序读：
 *
 * 1. **清场**：整站先 `visibility: hidden`，再让 `.iptable-container` 及其后代重新可见。
 *    用 `visibility` 而不是 `display` 是因为它允许后代把自己「打回来」，一句就能做到
 *    「只留这一块」；换成 `display: none` 得由 JS 逐层清理祖先。
 * 2. **脱框**：容器改为绝对定位贴到视口左上角，从站点原有的栅格里脱出来，并剥掉它自己的
 *    卡片外衣（白底、圆角、投影、上下留白）—— 页面没有卡片，这张表就是页面本身。
 * 3. **减法**：Leaflet 地图会拉瓦片、画一大块，和上面那几行经纬度说的是同一件事；
 *    它旁边那行坐标（`.latlng`）要一起藏，只藏地图会剩一个孤零零的 `23.12, 113.25`。
 * 4. **排版**：把它的字阶与留白对齐我们的页面。这张表按 16px 正文、两侧各 24px 内边距设计；
 *    放进我们 16dp 的页面里，字大一号、两边还多缩两圈（实测表只占 280/328 宽）。
 *    这一层只调**尺寸**，颜色交给它自己的深浅主题（见 `PageAdapter`）。
 *
 * 改这里的规则等于改「页面长什么样」，与 Kotlin 侧无关 —— 所以它单独成文件。
 */
internal val PageStyle: String = """
    html, body { background: transparent !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; }

    body * { visibility: hidden !important; }
    .iptable-container, .iptable-container * { visibility: visible !important; }

    /* 用 position: fixed 而不是 absolute：absolute 的包含块是最近一个定位祖先的
       **内边距盒**，站点外层给它留的 24px 内边距会把整张表往里推、宽度也少 48px
       （实测 280/328）。fixed 的包含块是视口本身，表才真正贴着屏幕边。 */
    .iptable-container {
      position: fixed !important;
      left: 0 !important;
      top: 0 !important;
      width: 100% !important;
      margin: 0 !important;
      padding-top: 0 !important;
      padding-bottom: 0 !important;
      background: transparent !important;
      box-shadow: none !important;
      border-radius: 0 !important;
    }

    /* ---- 减法 ---- */

    /* 地图与它那行坐标：与上面的经纬度字段重复，且要额外拉一堆瓦片。 */
    .latlng, [class*="leaflet"] { display: none !important; }

    /* ---- 排版：下面这几个数就是全部可调项 ---- */

    /* 站点正文基准是 16px，我们的正文是 14。改这一个数，整张表按比例缩放
       （Tailwind 的字号与内边距都是 rem，跟着走）。 */
    html { font-size: 14px !important; }

    /* 它的内容列自己还带 24px 侧边内边距，页面已经有 16dp：两层叠起来表只占 280/328。
       横向全部交给页面，它只管纵向。 */
    .card-container { padding-left: 0 !important; padding-right: 0 !important; max-width: 100% !important; }
    .my-ip-container { padding: 0 !important; }
    .iptable-container { padding: 8px 0 !important; }

    /* ---- 字段名与段落标题 ---- */

    /* 左边缘：站点给「人机流量比」「WebRTC泄露」这两行的字段名各加了 12px 缩进
       （`.ip-subtitle` 一处、内联 style 一处），于是它们比 IP属性 / IP来源 往里缩了一截。
       全部归零，整页字段名只剩一条左基准线。
       字段名列原本固定 120~150px（占 328 的三分之一），而最长也就「人机流量比」五个字。

       也不要在这里给右边距：位置那几行是两端对齐，值已经吃满栏宽，
       标签多一点右边距就会把值顶到卡片边缘之外（试过）。间隙只加在下面那一处。 */
    html body .iptable-container .info-key,
    html body .iptable-container .geo-source {
      padding-left: 0 !important;
      min-width: 88px !important;
    }

    /* 段落标题：统一到「IP」那一行的大小与颜色。
       选择器为什么写这么长 —— 站点自己有一条 `.info-key{color:#9090b9!important}`，
       两边都是 !important 时比的是优先级，而它那几条是运行时注入的，排在后面；
       同级就轮到它赢，于是字号改了、颜色没改。 */
    html body .iptable-container .info-key,
    html body .iptable-container .virgo-title {
      font-size: 15px !important;
      font-weight: 700 !important;
      line-height: 1.5 !important;
      height: auto !important;
      color: #1a1a1a !important;
    }

    html.bulma-theme-dark .iptable-container .info-key,
    html.bulma-theme-dark .iptable-container .virgo-title {
      color: #e8e8f0 !important;
    }

    /* ---- IP 区那两个图标 ---- */

    /* 眼睛（显隐 IP）与剪贴板（复制）。它们调的是站点自己的交互，这里没有对应动作，
       留着只是两个点了没反应的方块。 */
    html body .iptable-container .screenshot-btn { display: none !important; }

    /* ---- 人机流量比：两个标签，不要那条进度条 ---- */

    /* 站点的值是「5px 色条 + 左右分列的 human / bot」。色条在 328 宽里只剩几像素高，
       读不出比例，却比文字更抢眼 —— 而这段信息本身就是两个百分数。
       两个数各套一枚胶囊，跟「原生IP / 住宅IP」那对标签同一族的形制，整页只有一种「标记」。 */
    html body .iptable-container .botclass { display: none !important; }

    html body .iptable-container .botclass-value {
      justify-content: flex-start !important;
      gap: 5px !important;
      font-size: 13px !important;
    }

    html body .iptable-container .botclass-value > span {
      padding: 2px 8px !important;
      border-radius: 999px !important;
      font-weight: 600 !important;
      line-height: 1.4 !important;
    }

    /* 站点给这两个数写的是内联色（绿 / 粉），压在白底上偏浅 —— 换成同一色相的深一档，
       底色取它自己的 16% 透明版，于是「同一件事还是同一个颜色」，只是能看清了。 */
    html body .iptable-container .botclass-value > span:first-child {
      background: rgba(72, 199, 142, 0.16) !important;
      color: #17795a !important;
    }

    html body .iptable-container .botclass-value > span:last-child {
      background: rgba(255, 102, 133, 0.16) !important;
      color: #b62b48 !important;
    }

    html.bulma-theme-dark .iptable-container .botclass-value > span:first-child {
      background: rgba(72, 199, 142, 0.20) !important;
      color: #7ee2b8 !important;
    }

    html.bulma-theme-dark .iptable-container .botclass-value > span:last-child {
      background: rgba(255, 102, 133, 0.20) !important;
      color: #ff9fb2 !important;
    }

    /* 标签与值之间的一档空隙：只有「泄露检测」那行是 flex 紧挨着排（国旗贴着标题），
       它的值容器是个不带类的 div。位置那几行的值是 span 且两端对齐，不该被这条推走。 */
    html body .iptable-container .geo-source + div { margin-left: 10px !important; }

    /* ---- 泄露检测：只留归属地 ---- */

    /* 每行是「IP + 归属地」，IP 用红/绿内联色标泄露与否。IP 本身在上方「IP」那行已经有了，
       这里重复，留下的是那枚国旗 + 城市。 */
    html body .iptable-container .info-value[style*="color"] { display: none !important; }

    /* 只剩归属地时，原本给 IP 让位的 10px 缩进就没意义了。 */
    html body .iptable-container .info-value[style*="margin-left"] { margin-left: 0 !important; }

    /* 站点给几个值列写死 340px（桌面端布局），328 宽的手机上必然溢出。 */
    html body .iptable-container .info-value { width: auto !important; }

    /* ---- 分区：每段一块卡片 ---- */

    /* 段的包裹层被抽成 display:contents 之后，每段本身成了容器的直接子元素，
       所以「一段 = 一张卡」可以在这一层上直接画。组内不留缝、不圆角；
       组的第一块圆上角、最后一块圆下角，两块拼起来仍然是一张卡片 —— 这样
       不用把几段塞进同一个 DOM 父级（那正是会跟 Vue 打架的做法）。 */
    .iptable-container > * {
      background: rgba(255, 255, 255, 0.66) !important;
      /* 纵向留白只在卡片的两头给（见下面两条），段与段之间各给一半 ——
         原来每段上下各 12px，一张卡里两段之间就叠成 24px，行与行空得像两个分区。 */
      margin: 0 !important;
      padding: 4px 14px !important;
    }

    html.bulma-theme-dark .iptable-container > * {
      background: rgba(255, 255, 255, 0.05) !important;
    }

    .iptable-container > .virgo-card-start {
      border-top-left-radius: 14px;
      border-top-right-radius: 14px;
      margin-top: 8px !important;
      padding-top: 10px !important;
    }

    .iptable-container > .virgo-card-end {
      border-bottom-left-radius: 14px;
      border-bottom-right-radius: 14px;
      padding-bottom: 10px !important;
    }

    /* 第一张卡不必再让出「卡与卡之间」的那 8px。 */
    .iptable-container > .virgo-card-start:first-child { margin-top: 0 !important; }

    /* 底部那枚展开箭头：扩展区本来就会被自动展开，这个按钮只剩下「多一个图标」。 */
    .expand-btn-container { display: none !important; }

    /* 风险条原本两侧各缩进 12.5%，只占中间 75%。刻度要能一眼读出位置，给它满宽。 */
    .colormap-container { padding: 0 !important; margin: 8px 0 !important; }

    /* 气泡原先是 14px/22px 高、左右各 10px —— 和正文字一样大的标签压在色带上，比刻度还重。
       收到 11px/18px，与我们的 labelSmall 同档。 */
    .colormap-indicator-value {
      font-size: 11px !important;
      height: 18px !important;
      line-height: 18px !important;
      padding: 0 6px !important;
    }

    /* ---- 长值：限定在栏宽之内，单行无限滚动 ---- */

    /* 等宽那一栏装的是 IP 和哈希：长度随数据变，换行会把行高撑成两三行。
       `min-width: 0` 不写，nowrap 的内容会把 flex 子项撑到内容宽度，整行横向溢出；
       `inline-block` 是给泄露检测里那几个行内 span 用的 —— 行内元素的 `clientWidth`
       恒为 0，量不出「放不放得下」。 */
    .info-value.font-mono {
      white-space: nowrap;
      min-width: 0;
      display: inline-block;
      max-width: 100%;
    }

    /* 放不下时：原文字让位给两份副本，副本首尾相接一直平移。
       为什么用伪元素而不是复制一个兄弟节点 —— 这些节点由 Vue 渲染，多出来的兄弟
       会被下一次 patch 冲掉，补了又冲；伪元素不改变 DOM 结构，`content` 取自属性，
       文本换了改属性即可。 */
    .info-value.font-mono.virgo-loop {
      overflow: hidden;
      visibility: hidden;
    }

    .info-value.font-mono.virgo-loop::before,
    .info-value.font-mono.virgo-loop::after {
      content: attr(data-virgo);
      visibility: visible;
      display: inline-block;
      /* 这一行是「无缝」的关键。不写它，inline-block 的收缩宽度是
         min(内容宽, 可用宽) —— 文字比栏宽长时它只能拿到「可用宽」，
         于是两份副本的实际间距比一份文字还窄；动画按一份文字走完时，
         第二份已经越过了起点，看上去就是「到点缩回去」。
         max-content 让它按内容撑开，间距才等于文字宽度。 */
      width: max-content;
      white-space: nowrap;
      padding-right: var(--virgo-gap, 24px);
      animation: virgo-loop var(--virgo-dur, 8s) linear infinite;
      will-change: transform;
    }

    @keyframes virgo-loop {
      /* 起点为什么要减 `--virgo-origin` —— 原件并没有从布局里消失，它只是
         `visibility: hidden`，仍然占着开头那一段宽度，两份副本排在它后面。
         不从原点左移这一段，窗口里先看到的是一段空白，开头几个字就"看不见"了。 */
      from { transform: translateX(calc(-1 * var(--virgo-origin, 0px))); }
      to { transform: translateX(calc(-1 * var(--virgo-origin, 0px) - var(--virgo-shift, 0px))); }
    }
""".trimIndent()
