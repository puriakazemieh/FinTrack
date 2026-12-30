package com.kazemieh.transaction.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.kazemieh.common.isReceiptVideo
import com.kazemieh.designsystem.component.picker.VideoAttachment
import com.kazemieh.designsystem.component.surface.PhotoDrop
import org.jetbrains.compose.resources.decodeToImageBitmap

@Composable
internal fun TransactionAttachment(bytes: ByteArray?, onChange: (ByteArray?) -> Unit) {
    if (bytes == null || !bytes.isReceiptVideo()) {
        PhotoDrop(
            photoBitmap = remember(bytes) { bytes?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } },
            onImagePicked = onChange,
            onRemove = { onChange(null) }
        )
    }
    if (bytes == null || bytes.isReceiptVideo()) VideoAttachment(bytes, onChange)
}
