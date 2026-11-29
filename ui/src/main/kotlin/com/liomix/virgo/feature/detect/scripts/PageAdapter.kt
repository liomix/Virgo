package com.liomix.virgo.feature.detect.scripts

/** 页面能调到的那个 JS 对象名（Kotlin 侧 `addJavascriptInterface` 用的是同一个）。 */
internal const val BridgeName = "Virgo"

/** 注入样式的 `<style id>`：重复注入时认这个 id，而不是每次都塞一个新的。 */
private const val StyleId = "virgo-page-style"

/**
 * 适配脚本：在页面里跑，六个职责。
 *
 * - **装样式**（[PageStyle]）：找不到就补一个；内容被改过就写回去。
 * - **跟随主题**：站点自己的深色模式就是 `<html>` 上的一个类（`bulma-theme-dark`），
 *   我们把它按当前主题置位 —— 那张表的深浅由它自己那套规则负责，不需要逐条覆盖文字色。
 * - **展开扩展**：卡片默认只显示前几段，剩下的在 `.expand-btn-container` 里。
 * - **删几行**：见 [HiddenTitles]，按字段名精确匹配。
 * - **重排**：把各段按 [SectionOrder] 排成自上而下的顺序。
 * - **长值滚动**：等宽那一栏（IP / 哈希）放不下时，两份副本无限平移。
 * - **回报高度**：容器高度换算成物理像素交给 Kotlin，外层据此定 WebView 高度。
 *
 * ## 重排为什么是 CSS 而不是搬节点
 *
 * 这些节点由 Vue 渲染，`appendChild` 搬走一个，下一次 patch 会按自己的索引把新节点插回
 * 原处 —— 轻则跳回、重则措手不及。所以这里一个节点都不搬：
 *
 * 1. 把中间层容器 `display: contents` —— 盒子消失，子元素直接参与外层布局，
 *    于是「人机流量比」「WebRTC泄露」这些本来嵌在别人肚子里的行，也能和段落平起平坐；
 * 2. 容器自己 `display: flex; flex-direction: column`；
 * 3. 每段一个 `order`，没点名的沉到最后。
 *
 * 全靠样式，Vue 完全不知情。
 *
 * ## 为什么是 MutationObserver 而不是定时器
 *
 * 数据是一段段异步填的（位置先到、指纹最后到），节点也会被整个换掉。DOM 一变就重跑一轮，
 * 刚好对上「页面每次变化」这个时机；再合并到每帧一次，避免一次数据到达跑几十遍。
 *
 * @param dark 当前是否深色主题；决定是否给 `<html>` 加站点自己的深色类
 */
internal fun pageAdapter(dark: Boolean): String = """
(function () {
  var STYLE_ID = '$StyleId';
  var CSS = '${PageStyle.toJsLiteral()}';
  var BRIDGE = '$BridgeName';
  var DARK = $dark;

  // 删法分三种：整段删、删「标题那一行」、删这一行。
  //   section —— 连内容一起删（指纹那一段全是浏览器信息，和查 IP 无关）
  //   header  —— 只删标题那一行（标签、值、右侧箭头），碰到内容块就停
  //   row     —— 删「标签 + 值」这一行，父级若是共享容器也不伤同排字段
  var HIDDEN = { 'ASN': 'header', 'AS域名': 'row', 'IP范围': 'row', '浏览器指纹': 'section' };

  // 只删标题、保留内容：这一段的行被提到外面单独排了，标题留着没意义。
  var DROPPED_HEADINGS = ['泄露检测'];

  // 自上而下想要的顺序。缺哪段就自动跳过。
  var SECTION_ORDER = ['IP', 'IP来源', 'IP属性', '人机流量比', 'WebRTC泄露', '位置', 'IPPure系数', 'Cloudflare系数'];

  // 分哪几段拼一张卡：组的第一块圆上角、最后一块圆下角。
  //   [IP] [来源 属性 人机流量比 WebRTC] [位置] [IPPure系数 Cloudflare系数]
  var CARD_STARTS = [0, 1, 5, 6];
  var CARD_ENDS = [0, 4, 5, 7];

  // 这几个是「段内的字段名」，但用户要求它们和段落标题一样大。
  var TITLE_LIKE = ['人机流量比', 'WebRTC泄露', '位置'];

  // 循环滚动的空档与速度：两段文字之间留 40px，按 40px/s 走。
  var LOOP_GAP = 24;
  var LOOP_SPEED = 40;

  function norm(text) { return (text || '').replace(/\s+/g, ''); }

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

  function hide(el) {
    if (el && el.style.display !== 'none') el.style.display = 'none';
  }

  // 删「标题那一行」：标签、值、右侧箭头都是平铺的兄弟节点，遇到内容块就停 ——
  // 那一块里还有要留的字段（比如人机流量比就在 ASN 这行的下面）。
  function hideHeader(label) {
    hide(label);
    var sibling = label.nextElementSibling;
    while (sibling) {
      if (sibling.querySelector('.info-key, .geo-source')) break;
      hide(sibling);
      sibling = sibling.nextElementSibling;
    }
  }

  function prune() {
    var labels = document.querySelectorAll('.info-key, .geo-source');
    for (var i = 0; i < labels.length; i++) {
      var label = labels[i];
      var title = norm(label.textContent);

      if (DROPPED_HEADINGS.indexOf(title) >= 0) {
        hide(label);
        continue;
      }

      var mode = HIDDEN[title];
      if (!mode) continue;

      var parent = label.parentElement;
      if (!parent) continue;

      if (mode === 'header') {
        hideHeader(label);
      } else if (mode === 'section') {
        hide(parent);
      } else if (parent.querySelectorAll('.info-key, .geo-source').length > 1) {
        // 父级里还有别的字段名 = 共享容器，只藏这一格和紧挨着的值。
        hide(label);
        hide(label.nextElementSibling);
      } else {
        hide(parent);
      }
    }
  }

  // 一段的大小的判定：从标签往上走，只要这一层里没有别的目标字段，就再往上走一层。
  // 于是「位置」连它的 6 行一起算一段，而「IP」只到自己那一行（再往上就含别人了）。
  function blockFor(label, container) {
    var node = label.parentElement;
    var block = node;
    while (node && node !== container) {
      var inner = node.querySelectorAll('.info-key, .geo-source');
      var other = false;
      for (var i = 0; i < inner.length; i++) {
        if (inner[i] === label) continue;
        if (SECTION_ORDER.indexOf(norm(inner[i].textContent)) >= 0) { other = true; break; }
      }
      if (other) break;
      block = node;
      node = node.parentElement;
    }
    return block;
  }

  // 把中间的包裹层抽掉，让这一段直接参与容器的 flex 布局。
  function lift(block, container) {
    var node = block;
    while (node.parentElement && node.parentElement !== container) {
      var parent = node.parentElement;
      if (parent.style.display !== 'contents') parent.style.display = 'contents';
      node = parent;
    }
  }

  function arrange() {
    var container = document.querySelector('.iptable-container');
    if (!container) return;

    if (container.style.display !== 'flex') {
      container.style.display = 'flex';
      container.style.flexDirection = 'column';
    }

    var labels = container.querySelectorAll('.info-key, .geo-source');
    var placed = {};
    for (var i = 0; i < labels.length; i++) {
      var label = labels[i];
      var title = norm(label.textContent);
      var index = SECTION_ORDER.indexOf(title);
      if (index < 0 || placed[title]) continue;

      var block = blockFor(label, container);
      if (!block || block === container) continue;

      lift(block, container);
      if (block.style.order !== String(index)) block.style.order = String(index);

      if (CARD_STARTS.indexOf(index) >= 0) block.classList.add('virgo-card-start');
      if (CARD_ENDS.indexOf(index) >= 0) block.classList.add('virgo-card-end');
      if (TITLE_LIKE.indexOf(title) >= 0) label.classList.add('virgo-title');

      placed[title] = true;
    }

    // 没被点名的沉到最后，包括被隐藏的那些。
    for (var j = 0; j < container.children.length; j++) {
      var child = container.children[j];
      if (!child.style.order) child.style.order = '99';
    }
  }

  // 可见文字：图片用 alt 代替（国旗是 <img alt="🇨🇳">，textContent 里没有它，
  // 直接取 textContent 的话副本上那面旗就没了）。
  function visibleText(el) {
    var out = '';
    var nodes = el.childNodes;
    for (var i = 0; i < nodes.length; i++) {
      var node = nodes[i];
      if (node.nodeType === 3) out += node.nodeValue;
      else if (node.nodeType === 1) {
        out += node.tagName === 'IMG' ? (node.getAttribute('alt') || '') : visibleText(node);
      }
    }
    return out.replace(/\s+/g, ' ').trim();
  }

  // 放不下的值：两份副本首尾相接，无限平移（样式见 PageStyle 里的 @keyframes）。
  function loop() {
    var nodes = document.querySelectorAll('.info-value.font-mono');
    for (var i = 0; i < nodes.length; i++) {
      var el = nodes[i];
      var text = visibleText(el);
      if (!text) continue;

      // 文本换了就撤掉循环、回到单份再量：单份状态才量得出真实文字宽度。
      if (el.getAttribute('data-virgo') !== text) {
        el.classList.remove('virgo-loop');
        el.removeAttribute('data-virgo');
      }
      if (el.classList.contains('virgo-loop')) continue;

      if (el.scrollWidth - el.clientWidth <= 4) continue;

      // origin：原件（隐形但占位）那一段的宽度，动画要从这里左移过去才是第 1 个字。
      var origin = el.scrollWidth;
      el.setAttribute('data-virgo', text);
      el.style.setProperty('--virgo-gap', LOOP_GAP + 'px');
      el.style.setProperty('--virgo-origin', origin + 'px');
      el.classList.add('virgo-loop');

      // 行程 = 一份副本的真实宽度，只能等副本渲染出来再量：
      // 此时 scrollWidth = 原件 + 两份副本。不这么量的话，副本里的国旗（换成 emoji）
      // 与原件里的 <img> 宽度差几像素，走完一圈就会在那几像素上「缩一下」。
      var tile = (el.scrollWidth - origin) / 2;
      if (tile <= LOOP_GAP) {
        el.classList.remove('virgo-loop');
        continue;
      }
      el.style.setProperty('--virgo-shift', tile + 'px');
      el.style.setProperty('--virgo-dur', Math.max(6, tile / LOOP_SPEED) + 's');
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
      arrange();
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
