/*
 * Copyright 2024 The Android Open Source Project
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

package com.android.car.driverui.appcard

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.android.car.appcard.ImageAppCard
import com.android.car.appcard.component.Component
import com.android.car.appcard.component.Header
import com.android.car.appcard.component.Image
import com.android.car.appcard.component.ProgressBar
import com.android.car.appcard.host.AppCardComponentContainer
import com.android.car.appcard.host.AppCardContainer
import com.android.car.appcard.host.ApplicationIdentifier
import com.android.car.driverui.R
import com.android.car.driverui.figma.cluster.ClusterDoc
import com.android.designcompose.DesignDocOverride
import com.android.designcompose.common.DesignDocId

/** Compose specific stateful representation of [ImageAppCard] */
class ImageAppCardContainerState(
    id: ApplicationIdentifier,
    override val appCardId: String,
    private var context: Context,
) : AppCardContainerState {
    constructor(
        appCardContainer: AppCardContainer,
        context: Context,
    ) : this(appCardContainer.appId, appCardContainer.appCard.id, context) {
        imageAppCard = appCardContainer.appCard as ImageAppCard
        imageAppCard?.let {
            primaryText = mutableStateOf(it.primaryText)
            secondaryText = mutableStateOf(it.secondaryText)
            image = mutableStateOf(it.image)
            header = mutableStateOf(it.header)
            progressBar = mutableStateOf(it.progressBar)
        }
    }

    override var identifier: MutableState<ApplicationIdentifier> = mutableStateOf(id)

    private var imageAppCard: ImageAppCard? = null
    private var primaryText: MutableState<String?> = mutableStateOf(null)
    private var secondaryText: MutableState<String?> = mutableStateOf(null)
    private var image: MutableState<Image?> = mutableStateOf(null)
    private var header: MutableState<Header?> = mutableStateOf(null)
    private var progressBar: MutableState<ProgressBar?> = mutableStateOf(null)
    private val imageRoundedCorner =
        context.resources.getDimension(R.dimen.app_card_image_corner_radius)
    private val imageTint =
        context.resources.getColor(R.color.app_card_image_tint, /* theme= */ null)

    override fun update(other: AppCardContainer): Boolean {
        if (identifier.value != other.appId) {
            logIfDebuggable("Unable to update App Card: Application identifier mismatch")
            return false
        }
        if (appCardId != other.appCard.id) {
            logIfDebuggable("Unable to update App Card: App card ID mismatch")
            return false
        }

        imageAppCard = other.appCard as ImageAppCard
        imageAppCard?.let {
            primaryText.value = it.primaryText
            secondaryText.value = it.secondaryText
            image.value = it.image
            header.value = it.header
            progressBar.value = it.progressBar
        }

        return true
    }

    override fun update(other: AppCardComponentContainer): Boolean {
        if (identifier.value != other.appId) {
            logIfDebuggable("Unable to update App Card Component: Application identifier mismatch")
            return false
        }
        if (appCardId != other.appCardId) {
            logIfDebuggable("Unable to update App Card Component: App Card ID mismatch")
            return false
        }

        return update(other.component)
    }

    override fun update(component: Component): Boolean {
        if (component is Image) {
            var orig: Image? = null
            image.value?.let { orig = Image.fromMessage(it.toMessage()) }
            orig?.let {
                if (it != component && it.updateComponent(component)) {
                    image.value = it
                    return true
                }
            }
        }

        if (component is Header) {
            var orig: Header? = null
            header.value?.let { orig = Header.fromMessage(it.toMessage()) }
            orig?.let {
                if (it != component && it.updateComponent(component)) {
                    header.value = it
                    return true
                }
            }
        }

        if (component is ProgressBar) {
            var orig: ProgressBar? = null
            progressBar.value?.let { orig = ProgressBar.fromMessage(it.toMessage()) }
            orig?.let {
                if (it != component && it.updateComponent(component)) {
                    progressBar.value = it
                    return true
                }
            }
        }

        logIfDebuggable("Unable to update App Card Component: Component update conditions not met")
        return false
    }

    @Composable
    override fun AppCard(designDocId: DesignDocId) {
        val progress = getProgress(progressBar)
        DesignDocOverride(designDocId) {
            ClusterDoc.AppCards(
                imageAppCardState =
                    if (image.value != null) {
                        ImageAppCardState.image
                    } else {
                        ImageAppCardState.progressBar
                    },
                headerTitle = header.value?.title ?: "",
                primaryText = primaryText.value ?: "",
                secondaryText = secondaryText.value ?: "",
                headerIcon = { ctx ->
                    header.value?.logo?.let { GetImage(modifier = ctx.layoutModifier, image = it) }
                        ?: GetAppIcon(
                            modifier = ctx.layoutModifier,
                            packageName = identifier.value.packageName
                        )
                },
                image = { ctx ->
                    image.value?.let {
                        GetImage(
                            modifier =
                                ctx.layoutModifier.clip(RoundedCornerShape(imageRoundedCorner.dp)),
                            image = it
                        )
                    }
                },
                progress = progress,
            )
        }
    }

    override fun updateUserContext(userContext: Context) {
        context = userContext
    }

    private fun getProgress(progressBarState: MutableState<ProgressBar?>): Float {
        val progressBar = progressBarState.value ?: return 0f
        val current = progressBar.progress.toFloat() - progressBar.min.toFloat()
        val max = progressBar.max.toFloat() - progressBar.min.toFloat()
        return (current / max) * 100f
    }

    @Composable
    private fun GetAppIcon(modifier: Modifier, packageName: String) {
        val icon =
            try {
                context.packageManager.getApplicationIcon(packageName)
            } catch (e: PackageManager.NameNotFoundException) {
                Log.e(TAG, "Unable to get application icon: $e")
                null
            }
        icon?.toBitmap()?.asImageBitmap()?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(R.string.appcard_app_icon_content_desc),
                modifier = modifier,
                contentScale = ContentScale.Fit
            )
        }
    }

    @Composable
    private fun GetImage(
        modifier: Modifier,
        image: Image,
    ) {
        image.imageData?.asImageBitmap()?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.appcard_image_content_desc),
                modifier = modifier,
                contentScale =
                    if (image.contentScale == Image.ContentScale.FILL_BOUNDS) {
                        ContentScale.FillBounds
                    } else {
                        ContentScale.Fit
                    },
                colorFilter =
                    if (image.colorFilter == Image.ColorFilter.TINT) {
                        ColorFilter.tint(color = Color(imageTint))
                    } else {
                        null
                    }
            )
        }
    }

    private fun logIfDebuggable(msg: String) {
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, msg)
        }
    }

    companion object {
        private const val TAG = "ImageAppCardState"

        enum class ImageAppCardState {
            image,
            progressBar,
        }
    }
}
