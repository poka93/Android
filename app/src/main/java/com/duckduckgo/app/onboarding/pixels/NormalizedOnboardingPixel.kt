/*
 * Copyright (c) 2026 DuckDuckGo
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.duckduckgo.app.onboarding.pixels

import com.duckduckgo.app.global.install.AppInstallStore
import com.duckduckgo.app.global.install.daysInstalled
import com.duckduckgo.app.statistics.pixels.Pixel
import com.duckduckgo.app.statistics.pixels.Pixel.PixelType.Unique
import com.duckduckgo.appbuildconfig.api.AppBuildConfig

object NormalizedOnboardingPixel {
    private const val PARAM_EVENT = "e"
    private const val PARAM_VALUE = "value"
    private const val PARAM_INSTALL_TYPE = "it"
    private const val PARAM_DAYS_SINCE_INSTALL = "d"

    private const val INSTALL_TYPE_NEW = "new"
    private const val INSTALL_TYPE_REINSTALL = "reinstall"

    suspend fun fire(
        pixel: Pixel,
        step: String,
        eventType: String,
        appInstallStore: AppInstallStore,
        appBuildConfig: AppBuildConfig,
        value: String? = null,
    ) {
        val pixelName = "m_onboarding_$step"
        val parameters =
            mutableMapOf(
                PARAM_EVENT to eventType,
                PARAM_INSTALL_TYPE to onboardingInstallType(appBuildConfig),
                PARAM_DAYS_SINCE_INSTALL to appInstallStore.daysInstalled().toString(),
            )
        if (value != null) {
            parameters[PARAM_VALUE] = value
        }

        val uniqueTag = buildString {
            append(pixelName)
            append('_')
            append(eventType)
            append('_')
            append(value ?: "none")
        }

        pixel.fire(
            pixelName = pixelName,
            parameters = parameters,
            type = Unique(uniqueTag),
        )
    }

    private suspend fun onboardingInstallType(appBuildConfig: AppBuildConfig): String =
        if (appBuildConfig.isAppReinstall()) {
            INSTALL_TYPE_REINSTALL
        } else {
            INSTALL_TYPE_NEW
        }
}
