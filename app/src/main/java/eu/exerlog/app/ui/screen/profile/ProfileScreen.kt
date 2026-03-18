package eu.exerlog.app.ui.screen.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.CreateCredentialException
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.network.ApiService
import eu.exerlog.app.data.network.dto.FriendshipDto
import eu.exerlog.app.data.network.dto.PasskeyDto
import eu.exerlog.app.data.network.dto.SendFriendRequestBody
import eu.exerlog.app.data.network.dto.UserResponse
import eu.exerlog.app.data.network.dto.UserSearchResultDto
import eu.exerlog.app.data.repository.AuthRepository
import eu.exerlog.app.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val apiService: ApiService,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _user = MutableStateFlow<UserResponse?>(null)
    val user: StateFlow<UserResponse?> = _user.asStateFlow()

    private val _passkeys = MutableStateFlow<List<PasskeyDto>>(emptyList())
    val passkeys: StateFlow<List<PasskeyDto>> = _passkeys.asStateFlow()

    private val _friends = MutableStateFlow<List<FriendshipDto>>(emptyList())
    val friends: StateFlow<List<FriendshipDto>> = _friends.asStateFlow()

    private val _requests = MutableStateFlow<List<FriendshipDto>>(emptyList())
    val requests: StateFlow<List<FriendshipDto>> = _requests.asStateFlow()

    private val _searchResults = MutableStateFlow<List<UserSearchResultDto>>(emptyList())
    val searchResults: StateFlow<List<UserSearchResultDto>> = _searchResults.asStateFlow()

    private val _passkeyRegisterOptions = MutableStateFlow<String?>(null)
    val passkeyRegisterOptions: StateFlow<String?> = _passkeyRegisterOptions.asStateFlow()

    private val _passkeyAddError = MutableStateFlow<String?>(null)
    val passkeyAddError: StateFlow<String?> = _passkeyAddError.asStateFlow()

    init {
        viewModelScope.launch {
            try { _user.value = apiService.getMe() } catch (_: Exception) {}
            try { _passkeys.value = apiService.listPasskeys() } catch (_: Exception) {}
            try { _friends.value = apiService.getFriends() } catch (_: Exception) {}
            try { _requests.value = apiService.getFriendRequests() } catch (_: Exception) {}
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            try {
                _user.value = apiService.updateMe(mapOf("display_name" to name))
            } catch (_: Exception) {}
        }
    }

    fun updateUnitPreference(unit: String) {
        viewModelScope.launch {
            try {
                _user.value = apiService.updateMe(mapOf("unit_preference" to unit))
            } catch (_: Exception) {}
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            try {
                apiService.changePassword(
                    mapOf("current_password" to currentPassword, "new_password" to newPassword)
                )
            } catch (_: Exception) {}
        }
    }

    fun startAddPasskey() {
        viewModelScope.launch {
            _passkeyAddError.value = null
            try {
                val body = apiService.getPasskeyRegisterOptions()
                _passkeyRegisterOptions.value = body.string()
            } catch (e: Exception) {
                _passkeyAddError.value = e.message ?: "Failed to start passkey registration"
            }
        }
    }

    fun clearPasskeyRegisterOptions() { _passkeyRegisterOptions.value = null }

    fun finishAddPasskey(credentialJson: String, deviceName: String?) {
        viewModelScope.launch {
            val result = authRepository.verifyPasskeyRegister(credentialJson, deviceName?.trim()?.ifBlank { null })
            result.fold(
                onSuccess = { _passkeys.value = apiService.listPasskeys() },
                onFailure = { _passkeyAddError.value = it.message ?: "Failed to save passkey" }
            )
        }
    }

    fun deletePasskey(id: String) {
        viewModelScope.launch {
            try {
                apiService.deletePasskey(id)
                _passkeys.value = _passkeys.value.filterNot { it.id == id }
            } catch (_: Exception) {}
        }
    }

    fun searchUsers(query: String) {
        viewModelScope.launch {
            try { _searchResults.value = apiService.searchUsers(query) } catch (_: Exception) {}
        }
    }

    fun sendFriendRequest(email: String) {
        viewModelScope.launch {
            try { apiService.sendFriendRequest(SendFriendRequestBody(email)) } catch (_: Exception) {}
        }
    }

    fun acceptRequest(requestId: String) {
        viewModelScope.launch {
            try {
                apiService.acceptFriend(requestId)
                _requests.value = _requests.value.filterNot { it.id == requestId }
                _friends.value = apiService.getFriends()
            } catch (_: Exception) {}
        }
    }

    fun declineRequest(requestId: String) {
        viewModelScope.launch {
            try {
                apiService.declineFriend(requestId)
                _requests.value = _requests.value.filterNot { it.id == requestId }
            } catch (_: Exception) {}
        }
    }

    fun removeFriend(friendId: String) {
        viewModelScope.launch {
            try {
                apiService.removeFriend(friendId)
                _friends.value = _friends.value.filterNot { it.id == friendId }
            } catch (_: Exception) {}
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val passkeys by viewModel.passkeys.collectAsStateWithLifecycle()
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val requests by viewModel.requests.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val passkeyRegisterOptions by viewModel.passkeyRegisterOptions.collectAsStateWithLifecycle()
    val passkeyAddError by viewModel.passkeyAddError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingName by remember(user) { mutableStateOf(user?.displayName ?: "") }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var passkeyError by remember { mutableStateOf<String?>(null) }
    var pendingCredentialJson by remember { mutableStateOf<String?>(null) }

    // Trigger passkey registration flow when options arrive
    LaunchedEffect(passkeyRegisterOptions) {
        val options = passkeyRegisterOptions ?: return@LaunchedEffect
        viewModel.clearPasskeyRegisterOptions()
        scope.launch {
            try {
                val credentialManager = CredentialManager.create(context)
                val request = CreatePublicKeyCredentialRequest(requestJson = options)
                val result = credentialManager.createCredential(context, request)
                val json = (result as? androidx.credentials.CreatePublicKeyCredentialResponse)
                    ?.registrationResponseJson ?: return@launch
                pendingCredentialJson = json
            } catch (e: CreateCredentialException) {
                passkeyError = e.message ?: "Failed to add passkey"
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Profile & Settings") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ── Account ──────────────────────────────────────────────────────
            item {
                Spacer(Modifier.height(8.dp))
                Text("Account", style = MaterialTheme.typography.titleMedium)
                Text(user?.email ?: "", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = editingName,
                    onValueChange = { editingName = it },
                    label = { Text("Display Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { viewModel.updateDisplayName(editingName) },
                    enabled = editingName.isNotBlank() && editingName != user?.displayName
                ) { Text("Update Name") }
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text("Units", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val unitOptions = listOf("metric", "imperial")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    unitOptions.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = user?.unitPreference == option,
                            onClick = { viewModel.updateUnitPreference(option) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = unitOptions.size)
                        ) { Text(option.replaceFirstChar { it.uppercase() }) }
                    }
                }
            }

            // ── Passkeys ─────────────────────────────────────────────────────
            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text("Passkeys", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                if (passkeyError != null) {
                    Text(passkeyError!!, color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
                if (passkeyAddError != null) {
                    Text(passkeyAddError!!, color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
            }

            if (passkeys.isEmpty()) {
                item {
                    Text("No passkeys registered.", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(passkeys, key = { it.id }) { pk ->
                    Card(modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pk.deviceName ?: "Passkey", style = MaterialTheme.typography.bodyMedium)
                                Text(pk.createdAt.take(10), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.deletePasskey(pk.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove passkey",
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { passkeyError = null; viewModel.startAddPasskey() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Passkey") }
            }

            // ── Security ─────────────────────────────────────────────────────
            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text("Security", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showPasswordDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Change Password") }
            }

            // ── Friends ──────────────────────────────────────────────────────
            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text("Add Friend", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search by email") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(onClick = { viewModel.searchUsers(searchQuery) }) { Text("Search") }
                }
            }

            if (searchResults.isNotEmpty()) {
                item { Text("Results", style = MaterialTheme.typography.labelMedium) }
                items(searchResults) { result ->
                    Card(modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(result.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(result.email, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.sendFriendRequest(result.email) }) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "Add friend")
                            }
                        }
                    }
                }
            }

            if (requests.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Text("Pending Requests", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(vertical = 8.dp))
                }
                items(requests, key = { it.id }) { request ->
                    Card(modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(request.friendDisplayName ?: "Unknown", style = MaterialTheme.typography.bodyMedium)
                                Text(request.friendEmail ?: "", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { viewModel.acceptRequest(request.id) }) { Text("Accept") }
                            OutlinedButton(onClick = { viewModel.declineRequest(request.id) }) { Text("Decline") }
                        }
                    }
                }
            }

            item {
                HorizontalDivider()
                Text("Friends", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 8.dp))
            }

            if (friends.isEmpty()) {
                item {
                    Text("No friends yet.", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(friends, key = { it.id }) { friend ->
                    Card(modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(friend.friendDisplayName ?: "Unknown", style = MaterialTheme.typography.bodyMedium)
                                Text(friend.friendEmail ?: "", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.removeFriend(friend.id) }) {
                                Icon(Icons.Default.PersonRemove, contentDescription = "Remove friend",
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // ── Logout ───────────────────────────────────────────────────────
            item {
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Log Out") }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (pendingCredentialJson != null) {
        PasskeyNameDialog(
            onConfirm = { name ->
                viewModel.finishAddPasskey(pendingCredentialJson!!, name)
                pendingCredentialJson = null
            },
            onDismiss = { pendingCredentialJson = null }
        )
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            onConfirm = { current, new ->
                viewModel.changePassword(current, new)
                showPasswordDialog = false
            },
            onDismiss = { showPasswordDialog = false }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out") },
            text = { Text("Are you sure you want to log out?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.logout(); showLogoutDialog = false; onLogout() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Log Out") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PasskeyNameDialog(
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Name this passkey") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Device name (optional)") },
                placeholder = { Text("e.g. iPhone, YubiKey 5") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(name.ifBlank { null }) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = { onConfirm(null) }) { Text("Skip") }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = current,
                    onValueChange = { current = it },
                    label = { Text("Current password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true
                )
                OutlinedTextField(
                    value = newPwd,
                    onValueChange = { newPwd = it },
                    label = { Text("New password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(current, newPwd) },
                enabled = current.isNotBlank() && newPwd.isNotBlank()
            ) { Text("Change") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
