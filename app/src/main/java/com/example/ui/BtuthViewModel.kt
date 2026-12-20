package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BtuthPreferences
import com.example.data.AppUpdate
import com.example.data.AppUpdateManager
import com.example.data.LocalAccount
import com.example.data.LocalAccountStore
import com.example.data.BtuthRepository
import com.example.data.RemoteAccount
import com.example.model.BtuthUiState
import com.example.model.ChatThread
import com.example.model.FriendRequest
import com.example.model.MainTab
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BtuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BtuthRepository(application)
    private val preferences = BtuthPreferences(application)
    private val localAccounts = LocalAccountStore(application)
    private val updateManager = AppUpdateManager(application)
    private var useLocalMode = !repository.isConfigured
    private var pendingUpdate: AppUpdate? = null
    private var friendsListener: ListenerRegistration? = null
    private var requestsListener: ListenerRegistration? = null
    private var conversationsListener: ListenerRegistration? = null
    private var messagesListener: ListenerRegistration? = null
    private var messageSubscriptionGeneration = 0

    private val _uiState = MutableStateFlow(
        BtuthUiState(
            isDarkTheme = preferences.isDarkTheme(),
        ),
    )
    val uiState: StateFlow<BtuthUiState> = _uiState.asStateFlow()
    val isOnlineBackendConfigured: Boolean get() = repository.isConfigured && !useLocalMode
    val canUseLocalMode: Boolean get() = repository.isConfigured
    val canUseOnlineMode: Boolean get() = repository.isConfigured && useLocalMode
    val isGoogleSignInConfigured: Boolean get() =
        isOnlineBackendConfigured && com.example.BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    init {
        val localAccount = localAccounts.currentAccount()
        when {
            repository.currentUser() != null -> {
                viewModelScope.launch {
                    try {
                        val account = repository.currentAccount()
                            ?: error("تعذر تحميل ملف الحساب من الخادم.")
                        setRemoteAccount(account)
                    } catch (error: Exception) {
                        showError(error)
                    }
                }
            }
            localAccount != null -> {
                useLocalMode = true
                setLocalAccount(localAccount, showLocalModeNotice = false)
            }
        }
        if (com.example.BuildConfig.BTUTH_UPDATE_JSON_URL.isNotBlank()) {
            checkForUpdateOnStart()
        }
    }

    private fun checkForUpdateOnStart() {
        viewModelScope.launch {
            try {
                val update = withContext(Dispatchers.IO) { updateManager.check() }
                pendingUpdate = update
                _uiState.update {
                    it.copy(
                        updateAvailable = update != null,
                        updateVersionName = update?.versionName.orEmpty(),
                        updateMessage = if (update == null) null else "يتوفر تحديث جديد.",
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (isOnlineBackendConfigured) {
            runRemoteAuth { repository.signIn(email, password) }
        } else {
            runLocalAuth { localAccounts.signIn(email, password) }
        }
    }

    fun createAccount(email: String, password: String, displayName: String, username: String) {
        if (isOnlineBackendConfigured) {
            runRemoteAuth { repository.createAccount(email, password, displayName, username) }
        } else {
            runLocalAuth { localAccounts.createAccount(email, password, displayName, username) }
        }
    }

    fun selectLocalMode() {
        useLocalMode = true
        _uiState.update { it.copy(authError = null) }
        localAccounts.currentAccount()?.let {
            setLocalAccount(it, showLocalModeNotice = false)
        }
    }

    fun selectOnlineMode() {
        useLocalMode = false
        _uiState.update { it.copy(authError = null) }
    }

    fun signInWithGoogle() {
        if (!isOnlineBackendConfigured) {
            _uiState.update {
                it.copy(authError = "اختر تسجيل الدخول عبر الإنترنت لتسجيل Google.")
            }
            return
        }
        runRemoteAuth { repository.signInWithGoogle(getApplication()) }
    }

    fun signOut() {
        try {
            if (isOnlineBackendConfigured) {
                repository.signOut()
            }
            localAccounts.signOut()
            clearDataListeners()
            _uiState.update {
                it.copy(
                    isAuthenticated = false,
                    profileName = "",
                    profileEmail = "",
                    profileHandle = "",
                    profilePhotoUrl = "",
                    contacts = emptyList(),
                    threads = emptyList(),
                    friendRequests = emptyList(),
                    activeChatId = null,
                    authError = null,
                    snackbarMessage = null,
                )
            }
        } catch (error: Exception) {
            showError(error)
        }
    }

    private fun runLocalAuth(action: () -> LocalAccount) {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            try {
                val account = withContext(Dispatchers.IO) { action() }
                setLocalAccount(account, showLocalModeNotice = true)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.localizedMessage
                    ?: "تعذر إكمال العملية على هذا الجهاز."
                _uiState.update { state ->
                    if (state.isAuthenticated) {
                        state.copy(authError = null, snackbarMessage = message)
                    } else {
                        state.copy(authError = message)
                    }
                }
            } finally {
                _uiState.update { it.copy(authBusy = false) }
            }
        }
    }

    private fun runRemoteAuth(action: suspend () -> RemoteAccount) {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            try {
                val account = action()
                setRemoteAccount(account)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(authError = remoteAuthFailureMessage(error))
                }
            } finally {
                _uiState.update { it.copy(authBusy = false) }
            }
        }
    }

    private fun setLocalAccount(account: LocalAccount, showLocalModeNotice: Boolean) {
        clearDataListeners()
        _uiState.update { state ->
            state.copy(
                isAuthenticated = true,
                profileName = account.displayName,
                profileEmail = account.email,
                profileHandle = "@${account.username}",
                profilePhotoUrl = "",
                contacts = emptyList(),
                threads = emptyList(),
                friendRequests = emptyList(),
                activeChatId = null,
                authBusy = false,
                authError = null,
                snackbarMessage = if (showLocalModeNotice) {
                    "تم الدخول. الحساب محلي على هذا الهاتف؛ المراسلة والأصدقاء عبر الإنترنت غير مفعّلين."
                } else {
                    null
                },
            )
        }
    }

    private fun setRemoteAccount(account: RemoteAccount) {
        clearDataListeners()
        _uiState.update { state ->
            state.copy(
                isAuthenticated = true,
                profileName = account.displayName,
                profileEmail = account.email,
                profileHandle = "@${account.username}",
                profilePhotoUrl = account.photoUrl,
                contacts = emptyList(),
                threads = emptyList(),
                friendRequests = emptyList(),
                activeChatId = null,
                authBusy = false,
                authError = null,
                snackbarMessage = null,
            )
        }
        friendsListener = repository.observeFriends(account.uid) { contacts, error ->
            if (error != null) {
                showError(error)
            } else {
                _uiState.update { it.copy(contacts = contacts.orEmpty()) }
            }
        }
        requestsListener = repository.observeFriendRequests(account.uid) { requests, error ->
            if (error != null) {
                showError(error)
            } else {
                _uiState.update { it.copy(friendRequests = requests.orEmpty()) }
            }
        }
        conversationsListener = repository.observeConversations(account.uid) { threads, error ->
            if (error != null) {
                showError(error)
            } else {
                _uiState.update { state ->
                    val loaded = threads.orEmpty()
                    state.copy(
                        threads = loaded.map { remoteThread ->
                            remoteThread.copy(
                                messages = state.threads
                                    .find { it.contactId == remoteThread.contactId }
                                    ?.messages.orEmpty(),
                            )
                        },
                    )
                }
            }
        }
    }

    private fun clearDataListeners() {
        friendsListener?.remove()
        requestsListener?.remove()
        conversationsListener?.remove()
        messagesListener?.remove()
        friendsListener = null
        requestsListener = null
        conversationsListener = null
        messagesListener = null
        messageSubscriptionGeneration += 1
    }

    private fun showError(error: Exception) {
        _uiState.update {
            it.copy(snackbarMessage = error.localizedMessage ?: "تعذر إكمال العملية.")
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        preferences.setDarkTheme(next)
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setShowNewChatSheet(show: Boolean) {
        _uiState.update { it.copy(showNewChatSheet = show) }
    }

    fun setShowAddFriendDialog(show: Boolean) {
        _uiState.update { it.copy(showAddFriendDialog = show) }
    }

    fun openChat(contactId: String) {
        val uid = repository.currentUser()?.uid ?: run {
            showLocalFeatureUnavailable()
            return
        }
        if (_uiState.value.contacts.none { it.id == contactId }) return
        val generation = ++messageSubscriptionGeneration
        messagesListener?.remove()
        messagesListener = null
        _uiState.update { state ->
            val thread = state.threads.find { it.contactId == contactId }
                ?: ChatThread(contactId = contactId, messages = emptyList())
            state.copy(
                selectedTab = MainTab.CHATS,
                activeChatId = contactId,
                threads = state.threads.filterNot { it.contactId == contactId } + thread,
                showNewChatSheet = false,
            )
        }

        viewModelScope.launch {
            try {
                repository.ensureConversation(uid, contactId)
                if (generation == messageSubscriptionGeneration &&
                    _uiState.value.activeChatId == contactId
                ) {
                    messagesListener = repository.observeMessages(uid, contactId) { messages, error ->
                        if (error != null) {
                            showError(error)
                        } else {
                            _uiState.update { state ->
                                val thread = state.threads.find { it.contactId == contactId }
                                    ?: ChatThread(contactId = contactId, messages = emptyList())
                                state.copy(
                                    threads = state.threads.filterNot { it.contactId == contactId } +
                                        thread.copy(messages = messages.orEmpty()),
                                )
                            }
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showError(error)
            }
        }
    }

    fun closeActiveChat() {
        messageSubscriptionGeneration += 1
        messagesListener?.remove()
        messagesListener = null
        _uiState.update { it.copy(activeChatId = null) }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        if (text.length > 4000) {
            _uiState.update { it.copy(snackbarMessage = "الرسالة أطول من الحد المسموح (4000 حرف).") }
            return
        }
        val uid = repository.currentUser()?.uid ?: run {
            showLocalFeatureUnavailable()
            return
        }
        val contactId = _uiState.value.activeChatId ?: return
        viewModelScope.launch {
            try {
                repository.sendMessage(uid, contactId, text)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showError(error)
            }
        }
    }

    fun sendFriendRequest(username: String) {
        val uid = repository.currentUser()?.uid ?: run {
            showLocalFeatureUnavailable()
            return
        }
        viewModelScope.launch {
            try {
                repository.sendFriendRequest(uid, username)
                _uiState.update {
                    it.copy(showAddFriendDialog = false, snackbarMessage = "تم إرسال طلب الصداقة.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showError(error)
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        val uid = repository.currentUser()?.uid ?: run {
            showLocalFeatureUnavailable()
            return
        }
        viewModelScope.launch {
            try {
                repository.acceptFriendRequest(uid, request)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showError(error)
            }
        }
    }

    fun rejectFriendRequest(request: FriendRequest) {
        val uid = repository.currentUser()?.uid ?: run {
            showLocalFeatureUnavailable()
            return
        }
        viewModelScope.launch {
            try {
                repository.rejectFriendRequest(uid, request)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showError(error)
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun checkForUpdate() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(updateChecking = true, updateAvailable = false, updateMessage = null)
            }
            try {
                val update = withContext(Dispatchers.IO) { updateManager.check() }
                pendingUpdate = update
                _uiState.update {
                    it.copy(
                        updateChecking = false,
                        updateAvailable = update != null,
                        updateVersionName = update?.versionName.orEmpty(),
                        updateMessage = if (update == null) "أنت تستخدم أحدث إصدار." else null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        updateChecking = false,
                        updateAvailable = false,
                        updateMessage = error.localizedMessage ?: "تعذر التحقق من التحديث.",
                    )
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val update = pendingUpdate ?: run {
            _uiState.update { it.copy(updateMessage = "افحص التحديث أولاً.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(updateChecking = true, updateMessage = "جارٍ تنزيل التحديث…") }
            try {
                val apk = withContext(Dispatchers.IO) { updateManager.downloadAndOpen(update) }
                updateManager.openInstaller(apk)
                _uiState.update {
                    it.copy(updateChecking = false, updateMessage = "اكمل التثبيت من نافذة Android.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        updateChecking = false,
                        updateMessage = error.localizedMessage ?: "تعذر تنزيل التحديث.",
                    )
                }
            }
        }

    }

    fun installUpdateFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(updateChecking = true, updateMessage = "جارٍ التحقق من ملف التحديث…")
            }
            try {
                val apk = withContext(Dispatchers.IO) { updateManager.installFromUri(uri) }
                updateManager.openInstaller(apk)
                _uiState.update {
                    it.copy(updateChecking = false, updateMessage = "اكمل التثبيت من نافذة Android.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        updateChecking = false,
                        updateMessage = error.localizedMessage ?: "تعذر تثبيت ملف التحديث.",
                    )
                }
            }
        }
    }

    override fun onCleared() {
        clearDataListeners()
        super.onCleared()
    }

    private fun showLocalFeatureUnavailable() {
        _uiState.update {
            it.copy(snackbarMessage = "هذه الميزة تحتاج خادماً ومزامنة عبر الإنترنت، وهي غير متاحة للحساب المحلي.")
        }
    }
}

internal fun remoteAuthFailureMessage(error: Exception): String {
    val firebaseError = error as? FirebaseAuthException
    val configurationMissing =
        firebaseError?.errorCode.orEmpty().contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
            firebaseError?.message.orEmpty().contains("CONFIGURATION_NOT_FOUND", ignoreCase = true)
    return if (configurationMissing) {
        "إعداد Firebase Authentication غير موجود لهذا المشروع. تأكد أن التطبيق مرتبط بمشروع Firebase الصحيح وأن Email/Password مفعّل في Authentication."
    } else {
        error.localizedMessage ?: "تعذر الاتصال بالخادم."
    }
}
