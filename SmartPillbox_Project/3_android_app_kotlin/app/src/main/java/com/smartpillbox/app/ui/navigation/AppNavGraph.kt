package com.smartpillbox.app.ui.navigation

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartpillbox.app.AppContainer
import com.smartpillbox.app.notification.NotificationDispatcher
import com.smartpillbox.app.ui.screens.*
import com.smartpillbox.app.viewmodel.PillboxViewModel
import com.smartpillbox.app.viewmodel.PillboxViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.smartpillbox.app.reminder.MedicationReminderScheduler
import com.smartpillbox.app.model.DeviceInfo
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf

object Routes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val SIGN_UP = "sign_up"
    const val SET_PASSWORD = "set_password"
    const val DEVICE_PAIR = "device_pair"
    const val PILLBOX = "pillbox"
}
private const val EXISTING_DEVICE_ID = "pillbox_001"

@Composable
fun AppNavGraph(container: AppContainer) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val notificationDispatcher = remember(appContext) {
        NotificationDispatcher(appContext)
    }

    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    val signedIn by container.auth.isSignedIn.collectAsStateWithLifecycle(
        initialValue = container.auth.isSignedInNow()
    )
    val currentUid = if (signedIn) {
        container.auth.currentUid
    } else {
        null
    }

// Tự động liên kết thiết bị ESP32 cũ với tài khoản
    LaunchedEffect(currentUid) {
        if (!currentUid.isNullOrBlank()) {
            try {
                container.repository.ensureExistingDeviceLinked(
                    uid = currentUid,
                    deviceId = EXISTING_DEVICE_ID
                )
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    "Không thể liên kết thiết bị cũ: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    val uid = if (signedIn) container.auth.currentUid else null

    val devicesFlow = remember(uid) {
        if (uid != null) {
            container.repository.observeDevices(uid)
                .catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }
    }

    val devices by devicesFlow.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )

    var isCreatingDevice by remember {
        mutableStateOf(false)
    }

    var deviceError by remember {
        mutableStateOf<String?>(null)
    }

    var deviceId by remember {
        mutableStateOf(container.sessionStore.deviceId)
    }

    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1500)
        showSplash = false
    }

    val notificationPermission =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { }

    LaunchedEffect(signedIn, showSplash) {
        if (
            !showSplash &&
            signedIn &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Tự động điều hướng khi trạng thái đăng nhập hoặc deviceId thay đổi
    LaunchedEffect(signedIn, deviceId) {
        val currentRoute = navController.currentDestination?.route
        val authRoutes = setOf(
            Routes.WELCOME,
            Routes.LOGIN,
            Routes.SIGN_UP,
            Routes.SET_PASSWORD
        )

        when {
            !signedIn && currentRoute !in authRoutes -> {
                navController.navigate(Routes.WELCOME) {
                    popUpTo(0) { inclusive = true }
                }
            }
            signedIn && deviceId == null && currentRoute != Routes.DEVICE_PAIR -> {
                navController.navigate(Routes.DEVICE_PAIR) {
                    popUpTo(0) { inclusive = true }
                }
            }
            signedIn && deviceId != null && currentRoute != Routes.PILLBOX -> {
                navController.navigate(Routes.PILLBOX) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    val startDestination = remember {
        when {
            !container.auth.isSignedInNow() -> Routes.WELCOME
            container.sessionStore.deviceId == null -> Routes.DEVICE_PAIR
            else -> Routes.PILLBOX
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onLoginClick = {
                    navController.navigate(Routes.LOGIN) {
                        launchSingleTop = true
                    }
                },
                onRegisterClick = {
                    navController.navigate(Routes.SIGN_UP) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onBack = { navController.popBackStack() },
                onLogin = { email, password ->
                    scope.launch {
                        container.auth.signIn(email.trim(), password)
                            .onFailure { error ->
                                Toast.makeText(
                                    context,
                                    "Đăng nhập thất bại: ${error.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                },
                onForgotPassword = {
                    navController.navigate(Routes.SET_PASSWORD) {
                        launchSingleTop = true
                    }
                },
                onRegister = {
                    navController.navigate(Routes.SIGN_UP) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.SIGN_UP) {
            SignUpScreen(
                onBack = { navController.popBackStack() },
                onSignUp = { email, password ->
                    scope.launch {
                        container.auth.signUp(email, password)
                            .onSuccess {
                                Toast.makeText(
                                    context,
                                    "Đăng ký thành công!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .onFailure { error ->
                                Toast.makeText(
                                    context,
                                    "Đăng ký thất bại: ${error.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                },
                onLogin = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.WELCOME)
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.SET_PASSWORD) {
            SetPasswordScreen(
                onBack = { navController.popBackStack() },
                onPasswordCreated = { _ ->
                    Toast.makeText(
                        context,
                        "Đã cập nhật mật khẩu mới",
                        Toast.LENGTH_SHORT
                    ).show()
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.DEVICE_PAIR) {
            DevicePairScreen(
                devices = devices,
                isCreating = isCreatingDevice,
                errorMessage = deviceError,

                onSelectDevice = { id ->
                    deviceError = null

                    container.sessionStore.deviceId = id
                    deviceId = id
                },

                onCreateDevice = { name ->
                    val activeUid = container.auth.currentUid

                    if (activeUid.isNullOrBlank()) {
                        deviceError = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
                    } else if (!isCreatingDevice) {
                        scope.launch {
                            isCreatingDevice = true
                            deviceError = null

                            try {
                                val newDeviceId =
                                    container.repository.createAppOnlyDevice(
                                        uid = activeUid,
                                        deviceName = name
                                    )

                                container.sessionStore.deviceId = newDeviceId
                                deviceId = newDeviceId

                            } catch (error: Exception) {
                                deviceError = error.message
                                    ?: "Không thể tạo thiết bị trên Firebase"
                            } finally {
                                isCreatingDevice = false
                            }
                        }
                    }
                },

                onSignOut = {
                    container.sessionStore.deviceId = null
                    deviceId = null
                    container.auth.signOut()
                }
            )
        }

        composable(Routes.PILLBOX) {
            val currentDevice = deviceId ?: return@composable
            val appContext = context.applicationContext

            val viewModel: PillboxViewModel = viewModel(
                key = currentDevice,
                factory = PillboxViewModelFactory(
                    container.repository,
                    currentDevice
                ) { event ->
                    notificationDispatcher.dispatch(
                        deviceId = currentDevice,
                        event = event
                    )
                }
            )

            PillboxScreen(
                viewModel = viewModel,
                deviceId = currentDevice,

                // Người dùng chọn đổi thiết bị
                onChangeDevice = {
                    // Hủy lịch nhắc của thiết bị hiện tại
                    MedicationReminderScheduler.cancelAll(appContext)

                    container.sessionStore.deviceId = null
                    deviceId = null
                },

                // Người dùng đăng xuất
                onSignOut = {
                    // Hủy toàn bộ lịch nhắc trên điện thoại
                    MedicationReminderScheduler.cancelAll(appContext)

                    container.sessionStore.deviceId = null
                    deviceId = null

                    container.auth.signOut()
                }
            )
        }
    }
}