package com.bareqmaher.whatsappautosender.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bareqmaher.whatsappautosender.R
import com.bareqmaher.whatsappautosender.data.MediaType
import com.bareqmaher.whatsappautosender.data.RepeatMode
import com.bareqmaher.whatsappautosender.data.ScheduledMessage
import com.bareqmaher.whatsappautosender.data.SendStatus
import com.bareqmaher.whatsappautosender.data.TargetType
import com.bareqmaher.whatsappautosender.ui.MessagesViewModel
import com.bareqmaher.whatsappautosender.util.DateUtils
import com.bareqmaher.whatsappautosender.util.MediaUtils
import com.bareqmaher.whatsappautosender.util.WaApp
import com.bareqmaher.whatsappautosender.util.WhatsAppApps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Smartphone
import com.bareqmaher.whatsappautosender.ui.theme.SuccessGreen
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    messageId: Long,
    onBack: () -> Unit,
    vm: MessagesViewModel = viewModel()
) {
    val context = LocalContext.current
    val isEdit = messageId != 0L

    var targetType by remember { mutableStateOf(TargetType.CONTACT) }
    var targetName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf(MediaType.NONE) }
    var mediaPath by remember { mutableStateOf<String?>(null) }
    var repeatMode by remember { mutableStateOf(RepeatMode.NONE) }
    var scheduledTime by remember {
        mutableLongStateOf(System.currentTimeMillis() + 60 * 60 * 1000)
    }

    val waApps = remember { WhatsAppApps.installed(context) }
    var selectedWa by remember { mutableStateOf<WaApp?>(null) }

    LaunchedEffect(messageId) {
        if (isEdit) {
            vm.load(messageId)?.let { m ->
                targetType = m.targetType
                targetName = m.targetName
                phone = m.phoneNumber ?: ""
                messageText = m.messageText
                mediaType = m.mediaType
                mediaPath = m.mediaUri
                repeatMode = m.repeatMode
                scheduledTime = m.scheduledTime
                selectedWa = waApps.firstOrNull {
                    it.selectionKey == m.whatsAppPackage && it.label == m.whatsAppLabel
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            MediaUtils.copyToInternal(context, uri, MediaType.IMAGE)?.let {
                mediaPath = it; mediaType = MediaType.IMAGE
            }
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            MediaUtils.copyToInternal(context, uri, MediaType.VIDEO)?.let {
                mediaPath = it; mediaType = MediaType.VIDEO
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(if (isEdit) R.string.edit_message else R.string.add_message),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Target type segmented control
            SectionLabel(stringResource(R.string.field_target_type))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SegmentButton(
                    modifier = Modifier.weight(1f),
                    selected = targetType == TargetType.CONTACT,
                    icon = Icons.Filled.Person,
                    label = stringResource(R.string.type_contact),
                    onClick = { targetType = TargetType.CONTACT }
                )
                SegmentButton(
                    modifier = Modifier.weight(1f),
                    selected = targetType == TargetType.GROUP,
                    icon = Icons.Filled.Group,
                    label = stringResource(R.string.type_group),
                    onClick = { targetType = TargetType.GROUP }
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.field_target_name))
            OutlinedTextField(
                value = targetName,
                onValueChange = { targetName = it },
                placeholder = { Text(stringResource(R.string.field_target_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            if (targetType == TargetType.CONTACT) {
                Spacer(Modifier.height(18.dp))
                SectionLabel(stringResource(R.string.field_phone))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = { Text(stringResource(R.string.field_phone_hint)) },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.field_message))
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = { Text(stringResource(R.string.field_message_hint)) },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.attach_media))
            if (mediaPath == null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AttachButton(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Image,
                        label = stringResource(R.string.attach_image),
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    AttachButton(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Videocam,
                        label = stringResource(R.string.attach_video),
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                }
            } else {
                AttachmentPreview(
                    mediaType = mediaType,
                    onRemove = {
                        MediaUtils.deleteIfInternal(context, mediaPath)
                        mediaPath = null
                        mediaType = MediaType.NONE
                    }
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    SectionLabel(stringResource(R.string.field_date))
                    PickerField(
                        icon = Icons.Filled.CalendarMonth,
                        text = DateUtils.formatDate(scheduledTime),
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledTime }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val c = Calendar.getInstance().apply {
                                        timeInMillis = scheduledTime
                                        set(Calendar.YEAR, y); set(Calendar.MONTH, m); set(Calendar.DAY_OF_MONTH, d)
                                    }
                                    scheduledTime = c.timeInMillis
                                },
                                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
                            ).apply { datePicker.minDate = System.currentTimeMillis() - 1000 }.show()
                        }
                    )
                }
                Column(Modifier.weight(1f)) {
                    SectionLabel(stringResource(R.string.field_time))
                    PickerField(
                        icon = Icons.Filled.Schedule,
                        text = DateUtils.formatTime(scheduledTime),
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledTime }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    val c = Calendar.getInstance().apply {
                                        timeInMillis = scheduledTime
                                        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, min); set(Calendar.SECOND, 0)
                                    }
                                    scheduledTime = c.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false
                            ).show()
                        }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel(stringResource(R.string.field_repeat))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RepeatChip(Modifier.weight(1f), repeatMode == RepeatMode.NONE, stringResource(R.string.repeat_none)) { repeatMode = RepeatMode.NONE }
                RepeatChip(Modifier.weight(1f), repeatMode == RepeatMode.DAILY, stringResource(R.string.repeat_daily)) { repeatMode = RepeatMode.DAILY }
                RepeatChip(Modifier.weight(1f), repeatMode == RepeatMode.WEEKLY, stringResource(R.string.repeat_weekly)) { repeatMode = RepeatMode.WEEKLY }
            }

            // Shown only when there is more than one WhatsApp (e.g. WhatsApp + Business, or a clone).
            if (waApps.size > 1) {
                Spacer(Modifier.height(18.dp))
                SectionLabel(stringResource(R.string.send_via))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppOptionRow(
                        selected = selectedWa == null,
                        label = stringResource(R.string.app_auto)
                    ) { selectedWa = null }
                    waApps.forEach { app ->
                        AppOptionRow(selected = selectedWa == app, label = app.label) {
                            selectedWa = app
                        }
                    }
                }
                Text(
                    stringResource(R.string.multi_app_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(Modifier.height(28.dp))
            Button(
                onClick = {
                    when {
                        targetName.isBlank() ->
                            toast(context, R.string.validation_target)
                        messageText.isBlank() && mediaPath == null ->
                            toast(context, R.string.validation_content)
                        scheduledTime <= System.currentTimeMillis() ->
                            toast(context, R.string.validation_time)
                        else -> {
                            val msg = ScheduledMessage(
                                id = messageId,
                                targetName = targetName.trim(),
                                targetType = targetType,
                                phoneNumber = phone.trim().ifBlank { null },
                                messageText = messageText.trim(),
                                mediaUri = mediaPath,
                                mediaType = mediaType,
                                whatsAppPackage = selectedWa?.selectionKey,
                                whatsAppLabel = selectedWa?.label,
                                scheduledTime = scheduledTime,
                                repeatMode = repeatMode,
                                status = SendStatus.PENDING
                            )
                            vm.save(msg) {
                                toast(context, R.string.saved_toast)
                                onBack()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun toast(context: android.content.Context, res: Int) {
    Toast.makeText(context, context.getString(res), Toast.LENGTH_SHORT).show()
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SegmentButton(
    modifier: Modifier,
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            Modifier.padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon, null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                "  $label",
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AttachButton(modifier: Modifier, icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .clickable { onClick() }
            .height(86.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Text("  $label", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun AttachmentPreview(mediaType: MediaType, onRemove: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (mediaType == MediaType.VIDEO) Icons.Filled.Videocam else Icons.Filled.Image,
                    null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                stringResource(
                    if (mediaType == MediaType.VIDEO) R.string.attach_video else R.string.attach_image
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.attach_remove))
            }
        }
    }
}

@Composable
private fun PickerField(icon: ImageVector, text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text("  $text", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun AppOptionRow(selected: Boolean, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Smartphone, null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                "  $label",
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle, null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RepeatChip(modifier: Modifier, selected: Boolean, label: String, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable { onClick() },
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(50),
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
