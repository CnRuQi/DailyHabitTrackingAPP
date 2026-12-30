package com.example.dailyhabittrackingapp.ui.habit

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyhabittrackingapp.ui.home.HabitImage
import com.example.dailyhabittrackingapp.ui.theme.dangerTextButtonColors
import java.time.LocalDate
import java.time.LocalTime
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.SuperDialog
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HabitEditorScreen(
    viewModel: HabitEditorViewModel,
    isEditing: Boolean,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val titleFocusRequester = remember { FocusRequester() }
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val showPreview = remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onImageUriChanged(it.toString())
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) viewModel.onImageUriChanged(pendingCameraUri?.toString())
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            viewModel.showError("需要相机权限才能拍照")
        }
    }

    fun launchCameraCapture() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val uri = createCameraImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SaveResult.Saved) onSaved()
        }
    }

    val titleError = state.errorMessage?.takeIf {
        it == "请输入习惯名称" || (state.title.isBlank() && it.isNotBlank())
    }

    LaunchedEffect(titleError) {
        if (titleError != null) runCatching { titleFocusRequester.requestFocus() }
    }

    // 嵌套在 MainNavGraph 的顶层 Miuix Scaffold 内：popupHost 置空，共享顶层 MiuixPopupHost。
    Scaffold(
        modifier = modifier.fillMaxSize(),
        popupHost = {},
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            SmallTopAppBar(
                title = if (isEditing) "编辑习惯" else "新建习惯",
                defaultWindowInsetsPadding = false,
                horizontalPadding = 20.dp,
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Useful.Back,
                            contentDescription = "返回",
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = MiuixTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider()
                    Button(
                        onClick = viewModel::save,
                        enabled = !state.isSaving,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .height(52.dp)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                progress = null,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                    foregroundColor = MiuixTheme.colorScheme.onPrimary,
                                    backgroundColor = MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                                )
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("保存中…", style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onPrimary)
                        } else {
                            Text(
                                text = if (isEditing) "保存修改" else "保存习惯",
                                style = MiuixTheme.textStyles.button,
                                color = MiuixTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp)
                ) {
                    LinearProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "正在加载习惯内容…",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            SmallTitle(text = "基础信息")
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(16.dp)
            ) {
                TextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChanged,
                    label = "习惯名称",
                    useLabelAsPlaceholder = false,
                    singleLine = true,
                    enabled = !state.isLoading && !state.isSaving,
                    borderColor = if (titleError != null) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                )
                if (titleError != null) {
                    Text(
                        text = titleError,
                        color = MiuixTheme.colorScheme.error,
                        style = MiuixTheme.textStyles.footnote1,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = state.content,
                    onValueChange = viewModel::onContentChanged,
                    label = "描述",
                    useLabelAsPlaceholder = false,
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    enabled = !state.isLoading && !state.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SmallTitle(text = "日期与提醒")
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                SuperArrow(
                    title = "开始日期",
                    summary = state.date,
                    enabled = !state.isLoading && !state.isSaving,
                    onClick = {
                        val date = runCatching { LocalDate.parse(state.date) }.getOrDefault(LocalDate.now())
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                viewModel.onDateChanged(LocalDate.of(year, month + 1, day).toString())
                            },
                            date.year,
                            date.monthValue - 1,
                            date.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                )
                HorizontalDivider()
                SuperArrow(
                    title = "提醒时间",
                    summary = state.time,
                    enabled = !state.isLoading && !state.isSaving,
                    onClick = {
                        val time = runCatching { LocalTime.parse(state.time) }.getOrDefault(LocalTime.of(20, 0))
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                viewModel.onTimeChanged("%02d:%02d".format(hour, minute))
                            },
                            time.hour,
                            time.minute,
                            true
                        ).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                )
            }

            SmallTitle(text = "封面图片")
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HabitImage(
                        uri = state.imageUri,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (state.imageUri != null) {
                                    Modifier.clickable { showPreview.value = true }
                                } else {
                                    Modifier
                                }
                            )
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.imageUri == null) "未添加封面" else "已添加封面图片",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { launchCameraCapture() },
                                enabled = !state.isLoading && !state.isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("拍照", style = MiuixTheme.textStyles.button)
                            }
                            Button(
                                onClick = { galleryLauncher.launch(arrayOf("image/*")) },
                                enabled = !state.isLoading && !state.isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("从相册选择", style = MiuixTheme.textStyles.button)
                            }
                        }
                    }
                }
                if (state.imageUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            text = "移除图片",
                            onClick = { viewModel.onImageUriChanged(null) },
                            enabled = !state.isLoading && !state.isSaving,
                            colors = dangerTextButtonColors(),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            if (state.errorMessage != null && state.errorMessage != titleError) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    insideMargin = PaddingValues(14.dp),
                    colors = CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.errorContainer,
                        contentColor = MiuixTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onErrorContainer
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            text = "知道了",
                            onClick = { viewModel.onContentChanged(state.content) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // 图片预览 SuperDialog 位于 Miuix Scaffold 的 content lambda 内
            if (state.imageUri != null) {
                SuperDialog(
                    show = showPreview,
                    title = state.title.ifBlank { "封面预览" },
                    summary = "封面图片大图",
                    onDismissRequest = { showPreview.value = false }
                ) {
                    HabitImage(
                        uri = state.imageUri,
                        contentDescription = "封面大图",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        text = "关闭预览",
                        onClick = { showPreview.value = false },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    )
                }
            }
        }
    }
}
