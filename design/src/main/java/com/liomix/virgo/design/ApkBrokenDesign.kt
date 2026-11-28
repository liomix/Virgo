package com.liomix.virgo.design

import android.content.Context
import android.view.View
import com.liomix.virgo.design.databinding.DesignSettingsCommonBinding
import com.liomix.virgo.design.preference.category
import com.liomix.virgo.design.preference.clickable
import com.liomix.virgo.design.preference.preferenceScreen
import com.liomix.virgo.design.preference.tips
import com.liomix.virgo.design.util.applyFrom
import com.liomix.virgo.design.util.bindAppBarElevation
import com.liomix.virgo.design.util.layoutInflater
import com.liomix.virgo.design.util.root

class ApkBrokenDesign(context: Context) : Design<ApkBrokenDesign.Request>(context) {
    data class Request(val url: String)

    private val binding = DesignSettingsCommonBinding
        .inflate(context.layoutInflater, context.root, false)

    override val root: View
        get() = binding.root

    init {
        binding.surface = surface

        binding.activityBarLayout.applyFrom(context)

        binding.scrollRoot.bindAppBarElevation(binding.activityBarLayout)

        val screen = preferenceScreen(context) {
            tips(R.string.application_broken_tips)

            category(R.string.reinstall)

            clickable(
                title = R.string.github_releases,
                summary = R.string.meta_github_url
            ) {
                clicked {
                    requests.trySend(Request(context.getString(R.string.meta_github_url)))
                }
            }
        }

        binding.content.addView(screen.root)
    }
}