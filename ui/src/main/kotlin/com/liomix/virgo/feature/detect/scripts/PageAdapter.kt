package com.liomix.virgo.feature.detect.scripts

/** 页面能调到的那个 JS 对象名（Kotlin 侧 `addJavascriptInterface` 用的是同一个）。 */
internal const val BridgeName = "Virgo"

/** 注入样式的 `<style id>`：重复注入时认这个 id，而不是每次都塞一个新的。 */
private const val StyleId = "virgo-page-style"

/**
 * 适配脚本：在页面里跑，五个职责。
 *
 * - **装样式**（[PageStyle]）：找不到就补一个；内容被改过就写回去。
 * - **跟随主题**：站点自己的深色模式就是 `<html>` 上的一个类（`bulma-theme-dark`），
 *   我们把它按当前主题置位。这样那张表的深浅由它自己那套规则负责，不需要我们逐条覆盖
 *   文字色 —— 覆盖 Tailwind 的几十个类名是永远补不完的。
 * - **展开扩展**：卡片默认只显示前几段，剩下的在 `.expand-btn-container` 里
 *   （按钮 `title` 为「显示扩展」）。点一次即可；展开后文案变「隐藏扩展」，不会来回切。
 * - **删几行**：有些字段（AS 域名、IP 范围、浏览器指纹）对「查自己 IP」这件事没用，
 *   占的却是一整行。按字段名精确匹配着删，见 [HIDDEN_TITLES]。
 * - **回报高度**：把容器真实高度换算成物理像素交给 Kotlin（CSS px 乘 `devicePixelRatio`），
 *   外层据此定 WebView 高度 —— 一页只有一条滚动轴。
 * - **长值滚动**：等宽那一栏（IP / 哈希）放不下时挂上滚动动画，见 `loop()`。
 *
 * ## 为什么是 MutationObserver 而不是定时器
 *
 * 这张表的数据是一段段异步填的：位置先到、指纹最后到、节点也会被 Vue 整个换掉。
 * 定时轮询要么太密（白烧 CPU）、要么太疏（中间那几帧高度是错的）。DOM 一变就重跑一轮
 * 刚好对上「页面每次变化」这个时机，再配 `ResizeObserver` 跟住尺寸。
 *
 * 合并到每帧一次（`requestAnimationFrame`）：一次数据到达会引发几十个 mutation，
 * 逐个响应没有意义。
 *
 * @param dark 当前是否深色主题；决定是否给 `<html>` 加站点自己的深色类
 */
internal fun pageAdapter(dark: Boolean): String = """
(function () {
  var STYLE_ID = '$StyleId';
  var CSS = '${PageStyle.toJsLiteral()}';
  var BRIDGE = '$BridgeName';
  var DARK = $dark;

  // 这些字段留着没有信息量，整行删掉。（字段名就是文案，站点里是静态文本。）
  var HIDDEN_TITLES = ['AS域名', 'IP范围', '浏览器指纹'];

  // 循环滚动的空档与速度：两段文字之间留 40px，按 40px/s 走。
  var LOOP_GAP = 40;
  var LOOP_SPEED = 40;

  function ensureStyle() {
    var el = document.getElementById(STYLE_ID);
    if (!el) {
      el = document.createElement('style');
      el.id = STYLE_ID;
      (document.head || document.documentElement).appendChild(el);
    }
    if (el.textContent !== CSS) el.textContent = CSS;
  }

  function applyTheme() {
    document.documentElement.classList.toggle('bulma-theme-dark', DARK);
  }

  function expand() {
    var button = document.querySelector('.expand-btn-container');
    if (button && button.title === '显示扩展') button.click();
  }

  function prune() {
    var labels = document.querySelectorAll('.info-key, .geo-source');
    for (var i = 0; i < labels.length; i++) {
      var label = labels[i];
      var title = (label.textContent || '').trim();
      if (HIDDEN_TITLES.indexOf(title) < 0) continue;

      var parent = label.parentElement;
      if (!parent) continue;
      // 父级里若还有别的字段名，说明它是共享容器（一行里并排放着几个字段）：
      // 那时只藏这一格和紧挨着的值，藏父级会伤到同排的其它字段。
      if (parent.querySelectorAll('.info-key, .geo-source').length > 1) {
        label.style.display = 'none';
        var value = label.nextElementSibling;
        if (value) value.style.display = 'none';
      } else {
        parent.style.display = 'none';
      }
    }
  }

  // 放不下的值：两份副本首尾相接，无限平移（样式见 PageStyle 里的 @keyframes）。
  function loop() {
    var nodes = document.querySelectorAll('.info-value.font-mono');
    for (var i = 0; i < nodes.length; i++) {
      var el = nodes[i];
      var text = (el.textContent || '').trim();
      if (!text) continue;

      // 文本换了就撤掉循环、回到单份再量：单份状态才量得出真实文字宽度。
      if (el.getAttribute('data-virgo') !== text) {
        el.classList.remove('virgo-loop');
        el.removeAttribute('data-virgo');
      }
      if (el.classList.contains('virgo-loop')) continue;

      if (el.scrollWidth - el.clientWidth <= 4) continue;

      var shift = el.scrollWidth + LOOP_GAP;
      el.setAttribute('data-virgo', text);
      el.style.setProperty('--virgo-gap', LOOP_GAP + 'px');
      el.style.setProperty('--virgo-shift', '-' + shift + 'px');
      el.style.setProperty('--virgo-dur', Math.max(6, shift / LOOP_SPEED) + 's');
      el.classList.add('virgo-loop');
    }
  }

  var watched = null;
  function report() {
    var card = document.querySelector('.iptable-container');
    if (!card) return;
    var px = card.getBoundingClientRect().height * (window.devicePixelRatio || 1);
    if (window[BRIDGE]) window[BRIDGE].height(Math.round(px));
    if (window.ResizeObserver && watched !== card) {
      watched = card;
      new ResizeObserver(report).observe(card);
    }
  }

  var queued = false;
  function sync() {
    if (queued) return;
    queued = true;
    requestAnimationFrame(function () {
      queued = false;
      ensureStyle();
      applyTheme();
      expand();
      prune();
      loop();
      report();
    });
  }

  sync();
  new MutationObserver(sync).observe(document.documentElement, {
    childList: true,
    subtree: true,
    attributes: true,
    attributeFilter: ['class', 'title']
  });
  // 兜底：图片加载、字体回流这类变化不产生 mutation，但会改高度。
  [200, 600, 1500, 3000].forEach(function (delay) { setTimeout(sync, delay); });
})();
"""

/**
 * 把一个多行字符串放进 JS 的单引号字面量里。
 *
 * 只需处理反斜杠、单引号和换行：样式表里没有别的东西会提前结束字符串。
 * 换行压成空格是为了让日志与报错行号不至于跟着膨胀。
 */
private fun String.toJsLiteral(): String = this
    .replace("\\", "\\\\")
    .replace("'", "\\'")
    .replace("\r", "")
    .replace("\n", " ")
