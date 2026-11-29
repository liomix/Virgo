package com.liomix.virgo.feature.detect.scripts

/**
 * 注入到页面里的样式：**只留那张表，且只留内容**。
 *
 * 三件事，按顺序读：
 *
 * 1. **清场**：整站先 `visibility: hidden`，再让 `.iptable-container` 及其后代重新可见。
 *    用 `visibility` 而不是 `display` 是因为它允许后代把自己「打回来」，一句就能做到
 *    「只留这一块」；换成 `display: none` 得由 JS 逐层清理祖先。
 * 2. **脱框**：容器改为绝对定位贴到视口左上角，从站点原有的栅格里脱出来。同时剥掉它
 *    自己的卡片外衣（白底、圆角、投影、上下留白）—— 页面没有卡片，这张表就是页面本身，
 *    再留一圈卡片外衣就变成「一页里面裹着一张卡」。
 * 3. **减法**：Leaflet 地图会拉瓦片、画一大块，和上面那几行经纬度说的是同一件事；
 *    它旁边那行坐标（`.latlng`）要一起藏，只藏地图会剩一个孤零零的 `23.12, 113.25`。
 * 4. **排版**：把它的字阶与留白对齐我们的页面。这张表是按 16px 正文、两侧各 10~30px
 *    留白设计的；放进我们 16dp 的页面里，字大一号、两边还多缩两圈，风险条甚至只占
 *    中间 75% 宽。这一层只调**尺寸**，颜色交给它自己的深浅主题（见 `PageAdapter`）。
 *
 * 改这里的规则等于改「页面长什么样」，与 Kotlin 侧无关 —— 所以它单独成文件。
 */
internal val PageStyle: String = """
    html, body { background: transparent !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; }

    body * { visibility: hidden !important; }
    .iptable-container, .iptable-container * { visibility: visible !important; }

    .iptable-container {
      position: absolute !important;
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

    /* 地图与它那行坐标：与上面的经纬度字段重复，且要额外拉一堆瓦片。 */
    .latlng, [class*="leaflet"] { display: none !important; }

    /* ---- 排版：下面这四个数就是全部可调项 ---- */

    /* 站点正文基准是 16px，我们的正文是 14。改这一个数，整张表按比例缩放
       （Tailwind 的字号与内边距都是 rem，跟着走）。 */
    html { font-size: 14px !important; }

    /* 站点自己留 10px 侧边，页面已经有 16dp：这里只留纵向，横向交给页面。 */
    .iptable-container { padding: 8px 0 !important; }
    .iptable-container > * { padding: 6px 0 !important; }
    .my-ip-container { padding: 0 !important; }

    /* 风险条原本两侧各缩进 12.5%，只占中间 75%。刻度要能一眼读出位置，给它满宽。 */
    .colormap-container { padding: 0 !important; margin: 8px 0 !important; }
""".trimIndent()
