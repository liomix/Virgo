package com.liomix.virgo.feature.proxy

import androidx.compose.runtime.Immutable

/**
 * 代理页状态。
 *
 * `groups` 目前只是名字字符串；接入内核后换成真正的策略组模型
 * （名称、类型、候选节点、当前选中），状态形状本身不用变。
 */
@Immutable
data class ProxyUiState(
    val groups: List<String> = emptyList(),
)
