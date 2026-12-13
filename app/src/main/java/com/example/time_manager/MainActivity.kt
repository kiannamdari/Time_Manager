
package com.example.time_manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.example.time_manager.ui.theme.Time_ManagerTheme
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }

        val apiKey = getString(R.string.google_api_key)

        setContent {
            Time_ManagerTheme {
                TimeManagerApp(
                    activity = this,
                    apiKey = apiKey
                )
            }
        }
    }
}

private fun callPython(
    functionName: String,
    vararg args: Any?
): JSONObject {

    val python = Python.getInstance()
    val module = python.getModule("time_manager")

    val result = module.callAttr(
        functionName,
        *args
    ).toString()

    return JSONObject(result)
}

@Composable
fun TimeManagerApp(
    activity: MainActivity,
    apiKey: String
) {

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var idToken by remember { mutableStateOf("") }
    var userRole by remember { mutableStateOf("") }

    var totalHours by remember { mutableStateOf(0.0) }

    var isLoggedIn by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    var message by remember { mutableStateOf("") }

    var showClearDialog by remember { mutableStateOf(false) }

    val todayDate = remember {
        SimpleDateFormat(
            "EEEE, dd MMMM yyyy",
            Locale.getDefault()
        ).format(Date())
    }

    // LOGIN FUNCTION

    fun login() {

        if (email.isBlank() || password.isBlank()) {
            message = "Enter email and password"
            return
        }

        isLoading = true
        message = ""

        Thread {

            try {

                val result = callPython(
                    "login_user",
                    email.trim(),
                    password
                )

                if (!result.optBoolean("success")) {

                    activity.runOnUiThread {
                        isLoading = false
                        message = result.optString(
                            "message",
                            "Login failed"
                        )
                    }

                    return@Thread
                }

                val token = result.optString("id_token")
                val role = result.optString("role")

                // Read work time after successful login.

                val workResult = callPython(
                    "read_work_time",
                    token
                )

                activity.runOnUiThread {

                    idToken = token
                    userRole = role

                    if (workResult.optBoolean("success")) {

                        totalHours = workResult.optDouble(
                            "totalhours",
                            0.0
                        )

                        message = "Login successful"

                    } else {

                        totalHours = 0.0
                        message = workResult.optString(
                            "message",
                            "Could not read work time"
                        )
                    }

                    isLoggedIn = true
                    isLoading = false
                }

            } catch (e: Exception) {

                activity.runOnUiThread {
                    isLoading = false
                    message = e.message ?: "Something went wrong"
                }
            }

        }.start()
    }

    // ADD ONE HOUR OR CLEAR WORK TIME

    fun performWorkTimeAction(functionName: String) {

        isLoading = true
        message = ""

        Thread {

            try {

                val result = callPython(
                    functionName,
                    idToken
                )

                activity.runOnUiThread {

                    isLoading = false

                    if (result.optBoolean("success")) {

                        totalHours = result.optDouble(
                            "totalhours",
                            0.0
                        )

                        message = result.optString(
                            "message",
                            "Work time updated successfully"
                        )

                    } else {

                        message = result.optString(
                            "message",
                            "Could not update work time"
                        )
                    }
                }

            } catch (e: Exception) {

                activity.runOnUiThread {
                    isLoading = false
                    message = e.message ?: "Something went wrong"
                }
            }

        }.start()
    }

    // LOGOUT

    fun logout() {

        isLoggedIn = false

        email = ""
        password = ""

        idToken = ""
        userRole = ""

        totalHours = 0.0
        message = ""
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {

        if (!isLoggedIn) {

            LoginScreen(
                email = email,
                password = password,
                message = message,
                isLoading = isLoading,
                onEmailChange = { email = it },
                onPasswordChange = { password = it },
                onLogin = { login() }
            )

        } else {

            when (userRole) {

                "employer" -> {

                    EmployerScreen(
                        todayDate = todayDate,
                        totalHours = totalHours,
                        message = message,
                        isLoading = isLoading,
                        onAddHour = {
                            performWorkTimeAction("add_one_hour")
                        },
                        onLogout = { logout() }
                    )
                }

                "owner" -> {

                    OwnerScreen(
                        todayDate = todayDate,
                        totalHours = totalHours,
                        message = message,
                        isLoading = isLoading,
                        showClearDialog = showClearDialog,
                        onClearClick = {
                            showClearDialog = true
                        },
                        onDismissDialog = {
                            showClearDialog = false
                        },
                        onConfirmClear = {
                            showClearDialog = false
                            performWorkTimeAction("clear_work_time")
                        },
                        onLogout = { logout() }
                    )
                }

                else -> {

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {

                        Text("Unauthorized user")

                        Button(onClick = { logout() }) {
                            Text("Back to login")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    email: String,
    password: String,
    message: String,
    isLoading: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Time Manager",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onLogin,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Login")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(message)
    }
}

@Composable
fun EmployerScreen(
    todayDate: String,
    totalHours: Double,
    message: String,
    isLoading: Boolean,
    onAddHour: () -> Unit,
    onLogout: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Employer",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Today: $todayDate",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = "Total Work Time",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = formatHours(totalHours),
            style = MaterialTheme.typography.displayMedium
        )

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onAddHour,
            enabled = !isLoading,
            modifier = Modifier.size(150.dp),
            shape = CircleShape
        ) {

            if (isLoading) {

                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 3.dp
                )

            } else {

                Text(
                    text = "+1 Hour",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(message)

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedButton(onClick = onLogout) {
            Text("Logout")
        }
    }
}

@Composable
fun OwnerScreen(
    todayDate: String,
    totalHours: Double,
    message: String,
    isLoading: Boolean,
    showClearDialog: Boolean,
    onClearClick: () -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmClear: () -> Unit,
    onLogout: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Owner",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Today: $todayDate",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = "Total Work Time",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = formatHours(totalHours),
            style = MaterialTheme.typography.displayMedium
        )

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onClearClick,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier.fillMaxWidth()
        ) {

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Clear Time")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(message)

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedButton(onClick = onLogout) {
            Text("Logout")
        }
    }

    if (showClearDialog) {

        AlertDialog(
            onDismissRequest = onDismissDialog,
            title = {
                Text("Clear Work Time?")
            },
            text = {
                Text(
                    "Are you sure? This will set the total work time to 0 hours."
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmClear) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDialog) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun formatHours(hours: Double): String {

    return if (hours % 1.0 == 0.0) {
        "${hours.toInt()} hours"
    } else {
        "$hours hours"
    }
}
