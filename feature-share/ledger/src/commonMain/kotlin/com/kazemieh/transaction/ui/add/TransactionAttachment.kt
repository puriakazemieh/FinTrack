package com.kazemieh.transaction.ui.add

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kazemieh.common.isReceiptVideo
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.picker.VideoAttachment
import com.kazemieh.designsystem.component.picker.rememberImagePicker
import com.kazemieh.designsystem.component.surface.PhotoDrop
import com.kazemieh.designsystem.component.surface.RecordRow
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.entry_choose_photo
import fintrack.core.designsystem.generated.resources.entry_take_photo
import fintrack.core.designsystem.generated.resources.label_camera
import fintrack.core.designsystem.generated.resources.label_gallery
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TransactionAttachment(bytes: ByteArray?, onChange: (ByteArray?) -> Unit) {
    if (bytes == null) {
        val picker = rememberImagePicker(onImagePicked = onChange)
        RecordRow(stringResource(Res.string.label_camera), picker::takePhoto) {
            Text(stringResource(Res.string.entry_take_photo), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = LocalFintrackColors.current.text)
        }
        RecordRow(stringResource(Res.string.label_gallery), picker::pickFromGallery) {
            Text(stringResource(Res.string.entry_choose_photo), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = LocalFintrackColors.current.text)
        }
    } else if (!bytes.isReceiptVideo()) {
        PhotoDrop(
            photoBitmap = remember(bytes) { runCatching { bytes.decodeToImageBitmap() }.getOrNull() },
            onImagePicked = onChange,
            onRemove = { onChange(null) }
        )
    }
    if (bytes == null || bytes.isReceiptVideo()) VideoAttachment(bytes, onChange)
}
