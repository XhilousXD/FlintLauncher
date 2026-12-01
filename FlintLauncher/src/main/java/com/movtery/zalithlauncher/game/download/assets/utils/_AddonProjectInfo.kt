/*
 * Zalith Launcher 2
 * Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.game.download.assets.utils

import android.content.Context
import com.movtery.zalithlauncher.game.download.assets.platform.PlatformClasses
import com.movtery.zalithlauncher.game.download.assets.platform.PlatformProject
import com.movtery.zalithlauncher.game.download.assets.platform.curseforge.models.CurseForgeProject
import com.movtery.zalithlauncher.game.download.assets.platform.modrinth.models.ModrinthSingleProject
import com.movtery.zalithlauncher.utils.isChinese
import com.movtery.zalithlauncher.utils.string.containsChinese
import com.movtery.zalithlauncher.utils.string.tokenize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jackhuang.hmcl.addon.AddonProjectInfo
import org.jackhuang.hmcl.addon.AddonProjectInfoRegistry

/**
 * 根据平台类别获取对应的 Addon 项目信息注册表，不支持的类别返回 `null`
 */
fun PlatformClasses.getTranslations(): AddonProjectInfoRegistry<*>? =
    when (this) {
        PlatformClasses.MOD -> AddonProjectInfoRegistry.MOD
        PlatformClasses.MOD_PACK -> AddonProjectInfoRegistry.MODPACK
        else -> null
    }

/**
 * 根据平台获取模组翻译信息
 */
fun PlatformProject.getMcMod(
    classes: PlatformClasses
): AddonProjectInfo? {
    val translations = classes.getTranslations() ?: return null
    return when (this) {
        is ModrinthSingleProject -> translations.getInfoByCurseForgeId(slug)
        is CurseForgeProject -> translations.getInfoByCurseForgeId(data.slug)
        else -> error("Unknown project type: $this")
    }
}

/**
 * Returns the original addon title.
 */
fun AddonProjectInfo?.getMcmodTitle(originTitle: String, context: Context? = null): String {
    return originTitle
}

suspend fun String.localizedModSearchKeywords(
    classes: PlatformClasses
): Pair<Boolean, Set<String>?> = false to null

suspend fun String.searchMcMods(
    classes: PlatformClasses
): List<AddonProjectInfo>? = null
