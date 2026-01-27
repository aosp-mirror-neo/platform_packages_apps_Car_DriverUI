/*
 * Copyright (C) 2025 The Android Open Source Project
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
import android.graphics.drawable.Drawable
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.media.common.MediaItemMetadata
import com.android.car.media.common.playback.PlaybackProgress
import com.android.car.media.common.playback.PlaybackViewModel
import com.android.car.media.common.source.MediaSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class MediaHelperTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var application: Application

    @Mock private lateinit var playbackViewModel: PlaybackViewModel

    @Mock private lateinit var progressLiveData: MutableLiveData<PlaybackProgress>

    @Mock private lateinit var metadataLiveData: MutableLiveData<MediaItemMetadata>

    @Mock private lateinit var mediaSourceLiveData: MutableLiveData<MediaSource>

    private lateinit var mediaHelper: MediaHelper

    @Mock private lateinit var lifecycleOwner: androidx.lifecycle.LifecycleOwner

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)

        whenever(playbackViewModel.progress).thenReturn(progressLiveData)
        whenever(playbackViewModel.metadata).thenReturn(metadataLiveData)
        whenever(playbackViewModel.mediaSource).thenReturn(mediaSourceLiveData)
    }

    @Test
    fun testInitialization_registersObservers() {
        mediaHelper = MediaHelper(lifecycleOwner, application, playbackViewModel)

        verify(progressLiveData).observe(eq(lifecycleOwner), any())
        verify(metadataLiveData).observe(eq(lifecycleOwner), any())
        verify(mediaSourceLiveData).observe(eq(lifecycleOwner), any())
    }

    @Test
    fun testMetadataUpdate_updatesMediaData() {
        // Capture observer
        val observerCaptor =
            ArgumentCaptor.forClass(Observer::class.java)
                as ArgumentCaptor<Observer<MediaItemMetadata>>
        whenever(metadataLiveData.observe(eq(lifecycleOwner), observerCaptor.capture())).then {}

        mediaHelper = MediaHelper(lifecycleOwner, application, playbackViewModel)

        val metadata = mock<MediaItemMetadata>()
        whenever(metadata.title).thenReturn("Song Title")
        whenever(metadata.subtitle).thenReturn("Artist Name")

        observerCaptor.value.onChanged(metadata)

        val mediaData = mediaHelper.mediaDataLiveData.value
        assertNotNull(mediaData)
        assertEquals("Song Title", mediaData?.title)
        assertEquals("Artist Name", mediaData?.artist)
    }

    @Test
    fun testMetadataUpdate_null_clearsMediaData() {
        val observerCaptor =
            ArgumentCaptor.forClass(Observer::class.java)
                as ArgumentCaptor<Observer<MediaItemMetadata?>>
        whenever(metadataLiveData.observe(eq(lifecycleOwner), observerCaptor.capture())).then {}

        mediaHelper = MediaHelper(lifecycleOwner, application, playbackViewModel)

        // Initial set
        val metadata = mock<MediaItemMetadata>()
        whenever(metadata.title).thenReturn("Title")
        observerCaptor.value.onChanged(metadata)

        // Null set
        observerCaptor.value.onChanged(null)

        val mediaData = mediaHelper.mediaDataLiveData.value
        assertEquals("", mediaData?.title)
        assertEquals("", mediaData?.artist)
        assertNull(mediaData?.albumArt)
    }

    @Test
    fun testProgressUpdate_updatesMediaData() {
        val observerCaptor =
            ArgumentCaptor.forClass(Observer::class.java)
                as ArgumentCaptor<Observer<PlaybackProgress>>
        whenever(progressLiveData.observe(eq(lifecycleOwner), observerCaptor.capture())).then {}

        mediaHelper = MediaHelper(lifecycleOwner, application, playbackViewModel)

        val progress = mock<PlaybackProgress>()
        whenever(progress.progress).thenReturn(1000L)
        whenever(progress.maxProgress).thenReturn(5000L)
        whenever(progress.currentTimeText)
            .thenReturn("01:00") // Assuming matches return type of toString() or similar

        observerCaptor.value.onChanged(progress)

        val mediaData = mediaHelper.mediaDataLiveData.value
        assertEquals(1000L, mediaData?.progressMillis)
        assertEquals(5000L, mediaData?.durationMillis)
        assertEquals("01:00", mediaData?.elapsedTime)
    }

    @Test
    fun testProgressUpdate_zero_clearsMediaData() {
        val observerCaptor =
            ArgumentCaptor.forClass(Observer::class.java)
                as ArgumentCaptor<Observer<PlaybackProgress>>
        whenever(progressLiveData.observe(eq(lifecycleOwner), observerCaptor.capture())).then {}

        mediaHelper = MediaHelper(lifecycleOwner, application, playbackViewModel)

        val progress = mock<PlaybackProgress>()
        whenever(progress.progress).thenReturn(0L)

        observerCaptor.value.onChanged(progress)

        val mediaData = mediaHelper.mediaDataLiveData.value
        assertEquals(0L, mediaData?.progressMillis)
        assertEquals("", mediaData?.elapsedTime)
    }

    @Test
    fun testMediaSourceUpdate_updatesIcon() {
        val observerCaptor =
            ArgumentCaptor.forClass(Observer::class.java) as ArgumentCaptor<Observer<MediaSource?>>
        whenever(mediaSourceLiveData.observe(eq(lifecycleOwner), observerCaptor.capture())).then {}

        mediaHelper = MediaHelper(lifecycleOwner, application, playbackViewModel)

        val mediaSource = mock<MediaSource>()
        val drawable = mock<Drawable>()
        whenever(drawable.intrinsicWidth).thenReturn(100)
        whenever(drawable.intrinsicHeight).thenReturn(100)
        whenever(mediaSource.icon).thenReturn(drawable)

        observerCaptor.value.onChanged(mediaSource)

        val mediaData = mediaHelper.mediaDataLiveData.value
        assertNotNull(mediaData?.sourceIcon)
        // verify drawableToBitmap logic was called (mock drawable interactions if needed)
        verify(drawable).draw(any())
    }

    @Test
    fun testMediaSourceUpdate_null_clearsIcon() {
        val observerCaptor =
            ArgumentCaptor.forClass(Observer::class.java) as ArgumentCaptor<Observer<MediaSource?>>
        whenever(mediaSourceLiveData.observe(eq(lifecycleOwner), observerCaptor.capture())).then {}

        mediaHelper = MediaHelper(lifecycleOwner, application, playbackViewModel)

        observerCaptor.value.onChanged(null)

        val mediaData = mediaHelper.mediaDataLiveData.value
        assertNull(mediaData?.sourceIcon)
    }
}
