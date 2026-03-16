package eu.exerlog.app.ui.screen.friends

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.network.ApiService
import eu.exerlog.app.data.network.dto.FriendDto
import eu.exerlog.app.data.network.dto.FriendRequestDto
import eu.exerlog.app.data.network.dto.SendFriendRequestRequest
import eu.exerlog.app.data.network.dto.UserSearchResultDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FriendsViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _friends = MutableStateFlow<List<FriendDto>>(emptyList())
    val friends: StateFlow<List<FriendDto>> = _friends.asStateFlow()

    private val _requests = MutableStateFlow<List<FriendRequestDto>>(emptyList())
    val requests: StateFlow<List<FriendRequestDto>> = _requests.asStateFlow()

    private val _searchResults = MutableStateFlow<List<UserSearchResultDto>>(emptyList())
    val searchResults: StateFlow<List<UserSearchResultDto>> = _searchResults.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            try { _friends.value = apiService.getFriends() } catch (_: Exception) {}
            try { _requests.value = apiService.getFriendRequests() } catch (_: Exception) {}
        }
    }

    fun searchUsers(query: String) {
        viewModelScope.launch {
            try { _searchResults.value = apiService.searchUsers(query) } catch (_: Exception) {}
        }
    }

    fun sendFriendRequest(userId: String) {
        viewModelScope.launch {
            try { apiService.sendFriendRequest(SendFriendRequestRequest(userId)) } catch (_: Exception) {}
        }
    }

    fun acceptRequest(requestId: String) {
        viewModelScope.launch {
            try {
                apiService.acceptFriend(requestId)
                loadData()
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(viewModel: FriendsViewModel = hiltViewModel()) {
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val requests by viewModel.requests.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Friends") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Add friend section
            item {
                Spacer(Modifier.height(8.dp))
                Text("Add Friend", style = MaterialTheme.typography.titleMedium)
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
                    Button(onClick = { viewModel.searchUsers(searchQuery) }) {
                        Text("Search")
                    }
                }
            }

            if (searchResults.isNotEmpty()) {
                item { Text("Results", style = MaterialTheme.typography.labelMedium) }
                items(searchResults) { user: UserSearchResultDto ->
                    Card(modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(user.email, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.sendFriendRequest(user.id) }) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "Add friend")
                            }
                        }
                    }
                }
            }

            // Pending requests
            if (requests.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Text("Pending Requests", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(vertical = 8.dp))
                }
                items(requests, key = { request: FriendRequestDto -> request.id }) { request: FriendRequestDto ->
                    Card(modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(request.fromDisplayName, style = MaterialTheme.typography.bodyMedium)
                                Text(request.fromEmail, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { viewModel.acceptRequest(request.id) }) { Text("Accept") }
                            OutlinedButton(onClick = { viewModel.declineRequest(request.id) }) {
                                Text("Decline")
                            }
                        }
                    }
                }
            }

            // Friends list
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
                items(friends, key = { friend: FriendDto -> friend.id }) { friend: FriendDto ->
                    Card(modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(friend.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(friend.email, style = MaterialTheme.typography.bodySmall,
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
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
