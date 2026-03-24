/*
 * Copyright (c) 2025 DuckDuckGo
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

package com.duckduckgo.widget

import com.duckduckgo.app.global.install.AppInstallStore
import com.duckduckgo.app.onboarding.pixels.NormalizedOnboardingPixel
import com.duckduckgo.app.pixels.AppPixelName
import com.duckduckgo.app.pixels.AppPixelName.WIDGETS_DELETED
import com.duckduckgo.app.statistics.pixels.Pixel
import com.duckduckgo.appbuildconfig.api.AppBuildConfig
import com.duckduckgo.app.cta.ui.CtaViewModel
import com.duckduckgo.app.widget.ui.AppWidgetCapabilities
import javax.inject.Inject

class SearchWidgetLifecycleDelegate @Inject constructor(
    private val appInstallStore: AppInstallStore,
    private val widgetCapabilities: AppWidgetCapabilities,
    private val pixel: Pixel,
    private val appBuildConfig: AppBuildConfig,
) {

    suspend fun handleOnWidgetEnabled(widgetSpecificAddedPixel: AppPixelName) {
        if (!appInstallStore.widgetInstalled) {
            appInstallStore.widgetInstalled = true
            pixel.fire(AppPixelName.WIDGETS_ADDED)
        }
        pixel.fire(widgetSpecificAddedPixel)
        maybeFireNormalizedOnboardingWidgetConfirmed(widgetSpecificAddedPixel)
    }

    fun handleOnWidgetDisabled(widgetSpecificDeletedPixel: AppPixelName) {
        if (appInstallStore.widgetInstalled && !widgetCapabilities.hasInstalledWidgets) {
            appInstallStore.widgetInstalled = false
            pixel.fire(WIDGETS_DELETED)
        }
        pixel.fire(widgetSpecificDeletedPixel)
    }

    private suspend fun maybeFireNormalizedOnboardingWidgetConfirmed(widgetSpecificAddedPixel: AppPixelName) {
        val pendingTimestamp = appInstallStore.pendingOnboardingWidgetSetupTimestamp
        if (pendingTimestamp == 0L) return

        val withinConfirmationWindow =
            System.currentTimeMillis() - pendingTimestamp <= CtaViewModel.ONBOARDING_WIDGET_CONFIRMATION_WINDOW_MS

        appInstallStore.pendingOnboardingWidgetSetupTimestamp = 0L
        if (!withinConfirmationWindow) return

        val widgetType =
            when (widgetSpecificAddedPixel) {
                AppPixelName.SEARCH_WIDGET_ADDED -> "search_plus_duckai"
                AppPixelName.SEARCH_ONLY_WIDGET_ADDED -> "search_only"
                AppPixelName.SEARCH_AND_FAVORITES_WIDGET_ADDED -> "search_plus_favorites"
                else -> return
            }

        NormalizedOnboardingPixel.fire(
            pixel = pixel,
            step = NORMALIZED_STEP_HOME_SCREEN_WIDGET,
            eventType = NORMALIZED_EVENT_CONFIRMED,
            appInstallStore = appInstallStore,
            appBuildConfig = appBuildConfig,
            value = widgetType,
        )
    }

    private companion object {
        private const val NORMALIZED_STEP_HOME_SCREEN_WIDGET = "home_screen_widget"
        private const val NORMALIZED_EVENT_CONFIRMED = "confirmed"
    }
}
