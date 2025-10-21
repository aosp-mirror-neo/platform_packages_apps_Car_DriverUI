/*
 * Copyright 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.driverui.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val MainLightColorScheme =
    lightColorScheme(
        primary = mainPrimaryLight,
        onPrimary = mainOnPrimaryLight,
        primaryContainer = mainPrimaryContainerLight,
        onPrimaryContainer = mainOnPrimaryContainerLight,
        secondary = mainSecondaryLight,
        onSecondary = mainOnSecondaryLight,
        secondaryContainer = mainSecondaryContainerLight,
        onSecondaryContainer = mainOnSecondaryContainerLight,
        tertiary = mainTertiaryLight,
        onTertiary = mainOnTertiaryLight,
        tertiaryContainer = mainTertiaryContainerLight,
        onTertiaryContainer = mainOnTertiaryContainerLight,
        error = mainErrorLight,
        errorContainer = mainErrorContainerLight,
        onError = mainOnErrorLight,
        onErrorContainer = mainOnErrorContainerLight,
        background = mainBackgroundLight,
        onBackground = mainOnBackgroundLight,
        surface = mainSurfaceLight,
        onSurface = mainOnSurfaceLight,
        surfaceVariant = mainSurfaceVariantLight,
        onSurfaceVariant = mainOnSurfaceVariantLight,
        outline = mainOutlineLight,
        inverseOnSurface = mainInverseOnSurfaceLight,
        inverseSurface = mainInverseSurfaceLight,
        inversePrimary = mainInversePrimaryLight,
        surfaceTint = mainSurfaceBrightLight,
        outlineVariant = mainOutlineVariantLight,
        scrim = mainScrimLight,
        surfaceContainer = mainSurfaceContainerLight,
        surfaceContainerHigh = mainSurfaceContainerHighLight,
        surfaceContainerLow = mainSurfaceContainerLowLight,
        surfaceDim = mainSurfaceDimLight,
        surfaceBright = mainSurfaceBrightLight,
        surfaceContainerHighest = mainSurfaceContainerHighestLight,
        surfaceContainerLowest = mainSurfaceContainerLowestLight,
    )

private val MainDarkColorScheme =
    darkColorScheme(
        primary = mainPrimaryDark,
        onPrimary = mainOnPrimaryDark,
        primaryContainer = mainPrimaryContainerDark,
        onPrimaryContainer = mainOnPrimaryContainerDark,
        secondary = mainSecondaryDark,
        onSecondary = mainOnSecondaryDark,
        secondaryContainer = mainSecondaryContainerDark,
        onSecondaryContainer = mainOnSecondaryContainerDark,
        tertiary = mainTertiaryDark,
        onTertiary = mainOnTertiaryDark,
        tertiaryContainer = mainTertiaryContainerDark,
        onTertiaryContainer = mainOnTertiaryContainerDark,
        error = mainErrorDark,
        errorContainer = mainErrorContainerDark,
        onError = mainOnErrorDark,
        onErrorContainer = mainOnErrorContainerDark,
        background = mainBackgroundDark,
        onBackground = mainOnBackgroundDark,
        surface = mainSurfaceDark,
        onSurface = mainOnSurfaceDark,
        surfaceVariant = mainSurfaceVariantDark,
        onSurfaceVariant = mainOnSurfaceVariantDark,
        outline = mainOutlineDark,
        inverseOnSurface = mainInverseOnSurfaceDark,
        inverseSurface = mainInverseSurfaceDark,
        inversePrimary = mainInversePrimaryDark,
        surfaceTint = mainSurfaceBrightDark,
        outlineVariant = mainOutlineVariantDark,
        scrim = mainScrimDark,
        surfaceContainer = mainSurfaceContainerDark,
        surfaceContainerHigh = mainSurfaceContainerHighDark,
        surfaceContainerLow = mainSurfaceContainerLowDark,
        surfaceDim = mainSurfaceDimDark,
        surfaceBright = mainSurfaceBrightDark,
        surfaceContainerHighest = mainSurfaceContainerHighestDark,
        surfaceContainerLowest = mainSurfaceContainerLowestDark,
    )

private val CustomLightColorScheme =
    lightColorScheme(
        primary = customPrimaryLight,
        onPrimary = customOnPrimaryLight,
        primaryContainer = customPrimaryContainerLight,
        onPrimaryContainer = customOnPrimaryContainerLight,
        secondary = customSecondaryLight,
        onSecondary = customOnSecondaryLight,
        secondaryContainer = customSecondaryContainerLight,
        onSecondaryContainer = customOnSecondaryContainerLight,
        tertiary = customTertiaryLight,
        onTertiary = customOnTertiaryLight,
        tertiaryContainer = customTertiaryContainerLight,
        onTertiaryContainer = customOnTertiaryContainerLight,
        error = customErrorLight,
        errorContainer = customErrorContainerLight,
        onError = customOnErrorLight,
        onErrorContainer = customOnErrorContainerLight,
        background = customBackgroundLight,
        onBackground = customOnBackgroundLight,
        surface = customSurfaceLight,
        onSurface = customOnSurfaceLight,
        surfaceVariant = customSurfaceVariantLight,
        onSurfaceVariant = customOnSurfaceVariantLight,
        outline = customOutlineLight,
        inverseOnSurface = customInverseOnSurfaceLight,
        inverseSurface = customInverseSurfaceLight,
        inversePrimary = customInversePrimaryLight,
        surfaceTint = customSurfaceBrightLight,
        outlineVariant = customOutlineVariantLight,
        scrim = customScrimLight,
        surfaceContainer = customSurfaceContainerLight,
        surfaceContainerHigh = customSurfaceContainerHighLight,
        surfaceContainerLow = customSurfaceContainerLowLight,
        surfaceDim = customSurfaceDimLight,
        surfaceBright = customSurfaceBrightLight,
        surfaceContainerHighest = customSurfaceContainerHighestLight,
        surfaceContainerLowest = customSurfaceContainerLowestLight,
    )

private val CustomDarkColorScheme =
    darkColorScheme(
        primary = customPrimaryDark,
        onPrimary = customOnPrimaryDark,
        primaryContainer = customPrimaryContainerDark,
        onPrimaryContainer = customOnPrimaryContainerDark,
        secondary = customSecondaryDark,
        onSecondary = customOnSecondaryDark,
        secondaryContainer = customSecondaryContainerDark,
        onSecondaryContainer = customOnSecondaryContainerDark,
        tertiary = customTertiaryDark,
        onTertiary = customOnTertiaryDark,
        tertiaryContainer = customTertiaryContainerDark,
        onTertiaryContainer = customOnTertiaryContainerDark,
        error = customErrorDark,
        errorContainer = customErrorContainerDark,
        onError = customOnErrorDark,
        onErrorContainer = customOnErrorContainerDark,
        background = customBackgroundDark,
        onBackground = customOnBackgroundDark,
        surface = customSurfaceDark,
        onSurface = customOnSurfaceDark,
        surfaceVariant = customSurfaceVariantDark,
        onSurfaceVariant = customOnSurfaceVariantDark,
        outline = customOutlineDark,
        inverseOnSurface = customInverseOnSurfaceDark,
        inverseSurface = customInverseSurfaceDark,
        inversePrimary = customInversePrimaryDark,
        surfaceTint = customSurfaceBrightDark,
        outlineVariant = customOutlineVariantDark,
        scrim = customScrimDark,
        surfaceContainer = customSurfaceContainerDark,
        surfaceContainerHigh = customSurfaceContainerHighDark,
        surfaceContainerLow = customSurfaceContainerLowDark,
        surfaceDim = customSurfaceDimDark,
        surfaceBright = customSurfaceBrightDark,
        surfaceContainerHighest = customSurfaceContainerHighestDark,
        surfaceContainerLowest = customSurfaceContainerLowestDark,
    )

@Composable
fun MainTheme(darkTheme: Boolean = false, content: @Composable() () -> Unit) {
    val colorScheme = if (darkTheme) MainDarkColorScheme else MainLightColorScheme
    MaterialTheme(colorScheme = colorScheme, content = content)
}

@Composable
fun CustomTheme(darkTheme: Boolean = false, content: @Composable() () -> Unit) {
    val colorScheme = if (darkTheme) CustomDarkColorScheme else CustomLightColorScheme
    MaterialTheme(colorScheme = colorScheme, content = content)
}
