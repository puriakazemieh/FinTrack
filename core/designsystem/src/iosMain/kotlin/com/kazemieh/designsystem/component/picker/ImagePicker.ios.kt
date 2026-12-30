package com.kazemieh.designsystem.component.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberImagePicker(onImagePicked: (ByteArray) -> Unit): ImagePicker {
    return remember {
        object : ImagePicker {
            override fun pickFromGallery() {}
            override fun takePhoto() {}
        }
    }
}


@Composable
actual fun VideoAttachment(bytes: ByteArray?, onChange: ((ByteArray?) -> Unit)?) {
    // This target has no native media picker yet.
}
