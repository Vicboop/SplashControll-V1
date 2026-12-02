package com.example.splashcontrollv001.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AthletePhotoSamplingTest {
    @Test
    fun smallImagesOpenWithoutDownsamplingOrDivisionByZero() {
        assertEquals(1, athletePhotoSampleSize(1, 1))
        assertEquals(1, athletePhotoSampleSize(256, 256))
        assertEquals(1, athletePhotoSampleSize(512, 512))
    }

    @Test
    fun cameraPhotosAreSampledInEitherOrientation() {
        assertEquals(8, athletePhotoSampleSize(4000, 3000))
        assertEquals(8, athletePhotoSampleSize(3000, 4000))
        assertEquals(2, athletePhotoSampleSize(513, 256))
    }

    @Test(expected = IllegalArgumentException::class)
    fun unreadableImagesAreRejected() {
        athletePhotoSampleSize(-1, -1)
    }
}
