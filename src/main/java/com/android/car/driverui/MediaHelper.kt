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

package com.android.car.driverui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.android.car.apps.common.imaging.ImageBinder
import com.android.car.media.common.MediaItemMetadata
import com.android.car.media.common.playback.PlaybackProgress
import com.android.car.media.common.playback.PlaybackViewModel
import com.android.car.media.common.source.MediaSource
import java.util.function.Consumer

/** Wraps a PlaybackViewModel and provides LiveData for media playback related information. */
class MediaHelper(
    lifecycleOwner: LifecycleOwner,
    application: Application,
    viewModel: PlaybackViewModel? = null,
) {
    private val mediaData = newMediaData()
    private val playbackViewModel: PlaybackViewModel
    private val mediaArtworkBinder: MediaArtworkBinder
    private var artworkKey: MediaItemMetadata.ArtworkRef? = null
    private val mediaItemMetadataObserver: Observer<MediaItemMetadata>
    private val mediaSourceObserver: Observer<MediaSource>
    private val mediaPlaybackProgressObserver: Observer<PlaybackProgress>

    private val mediaDataMutableLiveData = MutableLiveData(mediaData)
    val mediaDataLiveData: LiveData<MediaData>
        get() = mediaDataMutableLiveData

    private fun mediaDataUpdated() {
        mediaDataMutableLiveData.value = mediaData
        Log.i(TAG, "mediaDataUpdated: ${mediaData.title}, $mediaData")
    }

    // Helper class that loads art for MediaItemMetadata. Create this with a callback
    // that takes the loaded bitmap, then provide the artwork key by calling setImage().
    private class MediaArtworkBinder(width: Int, height: Int, setBitmap: (b: Bitmap?) -> Unit) :
        ImageBinder<MediaItemMetadata.ArtworkRef?>(
            PlaceholderType.BACKGROUND,
            android.util.Size(width, height),
            Consumer { drawable: Drawable? ->
                if (drawable == null) {
                    setBitmap(null)
                } else {
                    val buffer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val c = Canvas(buffer)
                    drawable.setBounds(0, 0, width, height)
                    drawable.draw(c)
                    setBitmap(buffer)
                }
            },
        )

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable) {
            val bitmapDrawable: BitmapDrawable = drawable
            if (bitmapDrawable.bitmap != null) {
                return bitmapDrawable.bitmap
            }
        }
        val bitmap =
            if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) {
                Bitmap.createBitmap(
                    1,
                    1,
                    Bitmap.Config.ARGB_8888,
                ) // Single color bitmap will be created of 1x1 pixel
            } else {
                Bitmap.createBitmap(
                    drawable.intrinsicWidth,
                    drawable.intrinsicHeight,
                    Bitmap.Config.ARGB_8888,
                )
            }
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    init {
        playbackViewModel =
            viewModel ?: PlaybackViewModel.get(application, MEDIA_SOURCE_MODE_PLAYBACK)

        mediaArtworkBinder =
            MediaArtworkBinder(ALBUM_ART_BITMAP_WIDTH, ALBUM_ART_BITMAP_HEIGHT) { b: Bitmap? ->
                mediaData.albumArt = b
                mediaDataUpdated()
            }
        mediaItemMetadataObserver = Observer { metadata: MediaItemMetadata? ->
            if (metadata != null) {
                mediaData.title = metadata.title?.toString() ?: ""
                mediaData.artist = metadata.subtitle?.toString() ?: ""
                if (artworkKey != metadata.artworkKey) {
                    artworkKey = metadata.artworkKey
                    mediaArtworkBinder.setImage(application, artworkKey)
                }
            } else {
                mediaData.title = ""
                mediaData.artist = ""
                mediaData.albumArt = null
            }
            mediaDataUpdated()
        }
        mediaSourceObserver = Observer { mediaSource: MediaSource? ->
            if (mediaSource != null) {
                mediaData.sourceIcon = drawableToBitmap(mediaSource.icon)
            } else {
                mediaData.sourceIcon = null
            }
            mediaDataUpdated()
        }
        mediaPlaybackProgressObserver = Observer { playbackProgress: PlaybackProgress ->
            if (playbackProgress.progress > 0) {
                mediaData.progressMillis = playbackProgress.progress
                mediaData.elapsedTime = playbackProgress.currentTimeText.toString()
                mediaData.durationMillis = playbackProgress.maxProgress
                mediaDataUpdated()
            } else {
                mediaData.progressMillis = 0
                mediaData.elapsedTime = ""
                mediaData.durationMillis = 0
            }
        }
        playbackViewModel?.progress?.observe(lifecycleOwner, mediaPlaybackProgressObserver)
        playbackViewModel?.metadata?.observe(lifecycleOwner, mediaItemMetadataObserver)
        playbackViewModel?.mediaSource?.observe(lifecycleOwner, mediaSourceObserver)
    }

    companion object {
        private const val TAG = "MediaHelper"

        const val MEDIA_SOURCE_MODE_PLAYBACK = 0

        const val ALBUM_ART_BITMAP_HEIGHT = 350
        const val ALBUM_ART_BITMAP_WIDTH = 350

        fun newMediaData(): MediaData {
            val mediaData = MediaData()
            mediaData.title = ""
            mediaData.artist = ""
            mediaData.albumArt = null
            mediaData.sourceIcon = null
            mediaData.progressMillis = 0
            mediaData.durationMillis = 0
            mediaData.elapsedTime = ""
            return mediaData
        }
    }
}
