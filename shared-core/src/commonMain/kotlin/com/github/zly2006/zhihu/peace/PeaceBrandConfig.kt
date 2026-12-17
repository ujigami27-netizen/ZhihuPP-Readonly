/*
 * ZhihuPeace - Independent read-only Zhihu client fork based on Zhihu++.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me> and ZhihuPeace contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.peace

/**
 * 知乎Peace 独立分支的品牌、存储、主题与更新配置中心。
 * 将下游定制集中在此文件，最小化与上游合并时的冲突面。
 */
object PeaceBrandConfig {
    const val APP_NAME_ZH = "知乎Peace"
    const val APP_NAME_EN = "ZhihuPeace"
    const val STORAGE_DIR_NAME = "ZhihuPeace"

    const val GITHUB_OWNER = "ujigami27-netizen"
    const val GITHUB_REPO = "ZhihuPP-Readonly"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val GITHUB_LICENSE_URL = "$GITHUB_REPO_URL/blob/master/LICENSE"
    const val GITHUB_RELEASES_PAGE_URL = "$GITHUB_REPO_URL/releases"
    const val GITHUB_LATEST_RELEASE_API_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val ANDROID_RELEASE_APK_NAME = "ZhihuPeace-release.apk"

    const val UPSTREAM_REPO_URL = "https://github.com/zly2006/zhihu-plus-plus"

    /** 经典知乎蓝 #0066FF，作为应用内唯一默认主题色种子。 */
    const val BRAND_BLUE_ARGB: Int = 0xFF0066FF.toInt()
}
