
package com.bignerdranch.android.criminalintent

import android.graphics.Bitmap
import android.graphics.BitmapFactory

object PictureUtils {

    fun getScaledBitmap(
        path: String,
        destWidth: Int,
        destHeight: Int
    ): Bitmap? {
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true

        BitmapFactory.decodeFile(path, options)

        val srcWidth = options.outWidth
        val srcHeight = options.outHeight

        var inSampleSize = 1

        if (srcWidth > destWidth || srcHeight > destHeight) {
            val halfWidth = srcWidth / 2
            val halfHeight = srcHeight / 2

            while (
                halfWidth / inSampleSize >= destWidth &&
                halfHeight / inSampleSize >= destHeight
            ) {
                inSampleSize *= 2
            }
        }

        options.inSampleSize = inSampleSize
        options.inJustDecodeBounds = false

        return BitmapFactory.decodeFile(path, options)
    }
}
