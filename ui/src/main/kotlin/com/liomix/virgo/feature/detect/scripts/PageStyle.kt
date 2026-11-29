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

    /* 字段名列原本固定 120px（占 328 的三分之一），而最长也就「人机流量比」五个字。 */
    .info-key { min-width: 88px !important; }

    /* ---- 分区：每段一块卡片 ---- */

    /* 段的包裹层被抽成 display:contents 之后，每段本身成了容器的直接子元素，
       所以「一段 = 一张卡」可以在这一层上直接画。组内不留缝、不圆角；
       组的第一块圆上角、最后一块圆下角，两块拼起来仍然是一张卡片 —— 这样
       不用把几段塞进同一个 DOM 父级（那正是会跟 Vue 打架的做法）。 */
    .iptable-container > * {
      background: rgba(255, 255, 255, 0.66) !important;
      padding: 12px 14px !important;
    }

    html.bulma-theme-dark .iptable-container > * {
      background: rgba(255, 255, 255, 0.05) !important;
    }

    .iptable-container > .virgo-card-start {
      border-top-left-radius: 14px;
      border-top-right-radius: 14px;
      margin-top: 8px;
    }

    .iptable-container > .virgo-card-end {
      border-bottom-left-radius: 14px;
      border-bottom-right-radius: 14px;
      padding-bottom: 14px !important;
    }

    /* 段落标题：统一到「IP」那一行的大小与颜色。
       原本它们有的是 #555 的灰、有的只有 12px，压在一堆行里分不出层。 */
    .info-key,
    .virgo-title {
      font-size: 15px !important;
      font-weight: 700 !important;
      color: #1a1a1a !important;
    }

    html.bulma-theme-dark .info-key,
    html.bulma-theme-dark .virgo-title {
      color: #e8e8f0 !important;
    }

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
      white-space: nowrap;
      padding-right: var(--virgo-gap, 40px);
      animation: virgo-loop var(--virgo-dur, 8s) linear infinite;
      will-change: transform;
    }

    @keyframes virgo-loop {
      from { transform: translateX(0); }
      to { transform: translateX(var(--virgo-shift, 0px)); }
    }
""".trimIndent()
