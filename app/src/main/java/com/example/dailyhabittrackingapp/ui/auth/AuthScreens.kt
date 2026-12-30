package com.example.dailyhabittrackingapp.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.dailyhabittrackingapp.ui.theme.HabitCardShape
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.extra.SuperCheckbox
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.basic.Check
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun LoginScreen(
    state: AuthUiState,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onRememberChanged: (Boolean) -> Unit,
    onLogin: () -> Unit,
    onRegister: () -> Unit
) {
    val usernameFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val error = state.errorMessage
    val usernameError = error != null && state.username.isBlank()

    LaunchedEffect(error) {
        if (error != null) {
            runCatching {
                if (state.username.isBlank()) usernameFocus.requestFocus() else passwordFocus.requestFocus()
            }
        }
    }

    AuthScaffold {
        AuthBrandHeader(subtitle = "晨光手账，记录每一次坚持")
        Spacer(Modifier.height(24.dp))
        Text(
            text = "欢迎回来",
            style = MiuixTheme.textStyles.title2,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(16.dp)
        ) {
            TextField(
                value = state.username,
                onValueChange = onUsernameChanged,
                label = "用户名",
                singleLine = true,
                enabled = !state.isSubmitting,
                borderColor = if (usernameError) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(usernameFocus)
            )
            Spacer(Modifier.height(12.dp))
            AuthPasswordField(
                value = state.password,
                onValueChange = onPasswordChanged,
                label = "密码",
                imeAction = ImeAction.Done,
                enabled = !state.isSubmitting,
                focusRequester = passwordFocus,
                isError = error != null && state.username.isNotBlank(),
                onImeAction = onLogin
            )
            Spacer(Modifier.height(8.dp))
            SuperCheckbox(
                title = "保持登录",
                summary = "记住我，下次打开自动登录",
                checked = state.remember,
                onCheckedChange = { if (!state.isSubmitting) onRememberChanged(it) },
                enabled = !state.isSubmitting,
                insideMargin = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (error != null) {
            Spacer(Modifier.height(14.dp))
            AuthErrorCard(message = error)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onLogin,
            enabled = !state.isSubmitting,
            colors = ButtonDefaults.buttonColorsPrimary(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(
                    progress = null,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = MiuixTheme.colorScheme.onPrimary,
                        backgroundColor = MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                    )
                )
                Spacer(Modifier.size(10.dp))
                Text("登录中…", style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onPrimary)
            } else {
                Text(
                    "登录",
                    style = MiuixTheme.textStyles.button,
                    color = MiuixTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            text = "没有账号？去注册",
            onClick = onRegister,
            enabled = !state.isSubmitting,
            colors = ButtonDefaults.textButtonColors(
                color = Color.Transparent,
                textColor = MiuixTheme.colorScheme.primary,
                disabledColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
    }
}

@Composable
fun RegisterScreen(
    state: AuthUiState,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onConfirmationChanged: (String) -> Unit,
    onRegister: () -> Unit,
    onBack: () -> Unit
) {
    val usernameFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val error = state.errorMessage
    val usernameError = error != null && state.username.isBlank()

    LaunchedEffect(error) {
        if (error != null) {
            runCatching {
                if (state.username.isBlank()) usernameFocus.requestFocus() else passwordFocus.requestFocus()
            }
        }
    }

    AuthScaffold {
        AuthBrandHeader(subtitle = "从一个小习惯开始，慢慢生长")
        Spacer(Modifier.height(20.dp))
        Text(
            text = "创建账户",
            style = MiuixTheme.textStyles.title2,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(16.dp)
        ) {
            TextField(
                value = state.username,
                onValueChange = onUsernameChanged,
                label = "用户名",
                singleLine = true,
                enabled = !state.isSubmitting,
                borderColor = if (usernameError) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(usernameFocus)
            )
            Spacer(Modifier.height(12.dp))
            AuthPasswordField(
                value = state.password,
                onValueChange = onPasswordChanged,
                label = "密码",
                imeAction = ImeAction.Next,
                enabled = !state.isSubmitting,
                focusRequester = passwordFocus,
                isError = error != null && state.username.isNotBlank() && state.password.isBlank(),
                onImeAction = null
            )
            Spacer(Modifier.height(12.dp))
            AuthPasswordField(
                value = state.confirmation,
                onValueChange = onConfirmationChanged,
                label = "确认密码",
                imeAction = ImeAction.Done,
                enabled = !state.isSubmitting,
                focusRequester = null,
                isError = error != null && state.password.isNotBlank() && state.password != state.confirmation,
                onImeAction = onRegister,
                fieldKey = "confirmation"
            )
        }
        if (error != null) {
            Spacer(Modifier.height(14.dp))
            AuthErrorCard(message = error)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRegister,
            enabled = !state.isSubmitting,
            colors = ButtonDefaults.buttonColorsPrimary(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(
                    progress = null,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = MiuixTheme.colorScheme.onPrimary,
                        backgroundColor = MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                    )
                )
                Spacer(Modifier.size(10.dp))
                Text("提交中…", style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onPrimary)
            } else {
                Text(
                    "注册新账户",
                    style = MiuixTheme.textStyles.button,
                    color = MiuixTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            text = "已有账号？去登录",
            onClick = onBack,
            enabled = !state.isSubmitting,
            colors = ButtonDefaults.textButtonColors(
                color = Color.Transparent,
                textColor = MiuixTheme.colorScheme.primary,
                disabledColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
    }
}

@Composable
private fun AuthScaffold(content: @Composable () -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MiuixTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 32.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AuthBrandHeader(subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.size(54.dp),
            shape = HabitCardShape,
            color = MiuixTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = MiuixIcons.Basic.Check,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(Modifier.size(14.dp))
        Column {
            Text(
                text = "小日常",
                style = MiuixTheme.textStyles.title1,
                color = MiuixTheme.colorScheme.primary
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onBackgroundVariant
            )
        }
    }
}

@Composable
private fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    imeAction: ImeAction,
    enabled: Boolean,
    focusRequester: FocusRequester?,
    isError: Boolean,
    onImeAction: (() -> Unit)?,
    fieldKey: String = label
) {
    var visible by rememberSaveable(fieldKey) { mutableStateOf(false) }
    val focusModifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        singleLine = true,
        enabled = enabled,
        borderColor = if (isError) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = if (onImeAction != null) {
            KeyboardActions(onDone = { onImeAction.invoke() })
        } else {
            KeyboardActions.Default
        },
        trailingIcon = {
            IconButton(
                onClick = { visible = !visible },
                enabled = enabled,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (visible) "隐藏密码" else "显示密码",
                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(focusModifier)
    )
}

@Composable
private fun AuthErrorCard(message: String) {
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
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.Normal
        )
    }
}
