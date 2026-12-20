package com.example.data

import android.content.Context
import android.net.Uri
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.Timestamp
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import com.example.model.AvatarTone
import com.example.model.BtuthContact
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.FriendRequest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RemoteAccount(
    val uid: String,
    val email: String,
    val displayName: String,
    val username: String,
    val photoUrl: String,
)

class BtuthRepository(context: Context) {
    private val app: FirebaseApp? = runCatching {
        FirebaseApp.getApps(context.applicationContext).firstOrNull()
            ?: FirebaseApp.initializeApp(context.applicationContext)
    }.getOrNull()
    val isConfigured: Boolean = app != null

    private val auth: FirebaseAuth? = app?.let { FirebaseAuth.getInstance(it) }
    private val firestore: FirebaseFirestore? = app?.let { FirebaseFirestore.getInstance(it) }
    private val storage: FirebaseStorage? by lazy {
        app?.takeIf { !it.options.storageBucket.isNullOrBlank() }
            ?.let { FirebaseStorage.getInstance(it) }
    }

    fun currentUser(): FirebaseUser? = auth?.currentUser

    suspend fun getUsername(uid: String): String =
        requireNotNull(firestore)
            .collection("users")
            .document(uid)
            .get()
            .await()
            .getString("username")
            .orEmpty()

    suspend fun uploadProfilePhoto(user: FirebaseUser, uri: Uri): String {
        val firebaseStorage = storage
            ?: throw IllegalStateException("رفع الصور غير مفعّل في إعداد Firebase.")
        val storageRef = firebaseStorage
            .reference
            .child("avatars/${user.uid}/profile")
        storageRef.putFile(uri).await()
        val photoUrl = storageRef.downloadUrl.await().toString()
        user.updateProfile(
            com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setPhotoUri(Uri.parse(photoUrl))
                .build(),
        ).await()
        requireNotNull(firestore)
            .collection("users")
            .document(user.uid)
            .update("photoUrl", photoUrl, "updatedAt", FieldValue.serverTimestamp())
            .await()
        return photoUrl
    }

    fun addAuthStateListener(listener: (FirebaseUser?) -> Unit): FirebaseAuth.AuthStateListener? {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            listener(null)
            return null
        }
        val authStateListener = FirebaseAuth.AuthStateListener { listener(it.currentUser) }
        firebaseAuth.addAuthStateListener(authStateListener)
        return authStateListener
    }

    fun removeAuthStateListener(listener: FirebaseAuth.AuthStateListener) {
        auth?.removeAuthStateListener(listener)
    }

    suspend fun createAccount(
        email: String,
        password: String,
        displayName: String,
        username: String,
    ): RemoteAccount {
        val firebaseAuth = requireAuth()
        val user = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: error("Firebase did not return the newly created user.")
        user.updateProfile(
            com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setDisplayName(displayName.trim())
                .build(),
        ).await()
        try {
            return saveProfile(user, displayName.trim(), username)
        } catch (error: Exception) {
            user.delete().await()
            throw error
        }
    }

    suspend fun signIn(email: String, password: String): RemoteAccount {
        val result = requireAuth().signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Firebase did not return the signed-in user.")
        return saveProfile(user, user.displayName.orEmpty())
    }

    suspend fun signInWithGoogle(context: Context): RemoteAccount {
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        require(clientId.isNotBlank()) {
            "أضف GOOGLE_WEB_CLIENT_ID إلى إعدادات Gradle لتفعيل تسجيل Google."
        }
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val result = try {
            CredentialManager.create(context).getCredential(context, request)
        } catch (error: GetCredentialException) {
            throw IllegalStateException(error.localizedMessage ?: "تعذر تسجيل الدخول باستخدام Google.", error)
        }
        val googleCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
        val user = requireAuth().signInWithCredential(firebaseCredential).await().user
            ?: error("Firebase did not return the Google account.")
        return saveProfile(user, user.displayName.orEmpty())
    }

    fun signOut() {
        auth?.signOut()
    }

    suspend fun currentAccount(): RemoteAccount? {
        val user = auth?.currentUser ?: return null
        val profile = requireNotNull(firestore)
            .collection("users")
            .document(user.uid)
            .get()
            .await()
        return RemoteAccount(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = profile.getString("displayName").orEmpty()
                .ifBlank { user.displayName.orEmpty() },
            username = profile.getString("username").orEmpty(),
            photoUrl = profile.getString("photoUrl").orEmpty(),
        )
    }

    fun observeFriends(
        uid: String,
        onChange: (List<BtuthContact>?, Exception?) -> Unit,
    ): ListenerRegistration = requireNotNull(firestore)
        .collection("users")
        .document(uid)
        .collection("friends")
        .addSnapshotListener { snapshot, error ->
            if (error != null) {
                onChange(null, error)
            } else {
                onChange(snapshot?.documents?.map(::toContact).orEmpty(), null)
            }
        }

    fun observeFriendRequests(
        uid: String,
        onChange: (List<FriendRequest>?, Exception?) -> Unit,
    ): ListenerRegistration = requireNotNull(firestore)
        .collection("users")
        .document(uid)
        .collection("friendRequests")
        .addSnapshotListener { snapshot, error ->
            if (error != null) {
                onChange(null, error)
            } else {
                onChange(snapshot?.documents?.map(::toFriendRequest).orEmpty(), null)
            }
        }

    fun observeConversations(
        uid: String,
        onChange: (List<ChatThread>?, Exception?) -> Unit,
    ): ListenerRegistration = requireNotNull(firestore)
        .collection("users")
        .document(uid)
        .collection("conversations")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .addSnapshotListener { snapshot, error ->
            if (error != null) {
                onChange(null, error)
            } else {
                onChange(snapshot?.documents?.map { document ->
                    val updatedAt = (document.get("updatedAt") as? Timestamp)?.toDate()
                    ChatThread(
                        contactId = document.id,
                        messages = emptyList(),
                        lastTimestampOverride = updatedAt?.let(::formatTimestamp),
                        lastMessagePreview = document.getString("lastMessage").orEmpty(),
                    )
                }.orEmpty(), null)
            }
        }

    fun observeMessages(
        uid: String,
        contactId: String,
        onChange: (List<ChatMessage>?, Exception?) -> Unit,
    ): ListenerRegistration {
        val conversationId = conversationId(uid, contactId)
        return requireNotNull(firestore)
            .collection("conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onChange(null, error)
                } else {
                    onChange(snapshot?.documents?.map { document ->
                        val senderId = document.getString("senderId").orEmpty()
                        val timestamp = (document.get("createdAt") as? Timestamp)?.toDate()
                        ChatMessage(
                            id = document.id,
                            text = document.getString("text").orEmpty(),
                            timestamp = timestamp?.let(::formatTimestamp).orEmpty(),
                            isOutgoing = senderId == uid,
                        )
                    }.orEmpty(), null)
                }
            }
    }

    suspend fun ensureConversation(uid: String, contactId: String) {
        requireNotNull(firestore)
            .collection("conversations")
            .document(conversationId(uid, contactId))
            .set(
                mapOf("participants" to listOf(uid, contactId).sorted()),
                com.google.firebase.firestore.SetOptions.merge(),
            )
            .await()
    }

    suspend fun sendFriendRequest(senderUid: String, username: String) {
        val database = requireNotNull(firestore)
        val normalizedUsername = username.trim().removePrefix("@").lowercase(Locale.ROOT)
        require(normalizedUsername.matches(Regex("[a-z0-9._]{3,20}"))) {
            "أدخل اسم مستخدم صحيحاً."
        }
        val usernameDoc = database.collection("usernames").document(normalizedUsername).get().await()
        val recipientId = usernameDoc.getString("uid")
            ?: throw IllegalArgumentException("لم يتم العثور على اسم المستخدم هذا.")
        require(recipientId != senderUid) { "لا يمكنك إرسال طلب صداقة إلى حسابك." }
        val sender = database.collection("users").document(senderUid).get().await()

        val friendRef = database.collection("users")
            .document(senderUid)
            .collection("friends")
            .document(recipientId)
        require(!friendRef.get().await().exists()) { "هذا المستخدم موجود بالفعل في قائمة أصدقائك." }

        val requestRef = database.collection("users")
            .document(recipientId)
            .collection("friendRequests")
            .document(senderUid)
        require(!requestRef.get().await().exists()) { "يوجد طلب صداقة معلّق بالفعل." }
        requestRef.set(
                mapOf(
                    "uid" to senderUid,
                    "displayName" to sender.getString("displayName").orEmpty(),
                    "username" to sender.getString("username").orEmpty(),
                    "photoUrl" to sender.getString("photoUrl").orEmpty(),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            .await()
    }

    suspend fun acceptFriendRequest(uid: String, request: FriendRequest) {
        val database = requireNotNull(firestore)
        val requestRef = database.collection("users")
            .document(uid)
            .collection("friendRequests")
            .document(request.id)
        val currentProfile = database.collection("users").document(uid)
        val otherProfile = database.collection("users").document(request.id)
        val currentFriend = currentProfile.collection("friends").document(request.id)
        val otherFriend = otherProfile.collection("friends").document(uid)

        database.runTransaction { transaction ->
            val requestSnapshot = transaction.get(requestRef)
            require(requestSnapshot.exists()) { "لم يعد طلب الصداقة متاحاً." }
            val current = transaction.get(currentProfile)
            val other = transaction.get(otherProfile)
            val currentData = profileData(uid, current)
            val otherData = profileData(request.id, other)
            transaction.set(currentFriend, otherData)
            transaction.set(otherFriend, currentData)
            transaction.delete(requestRef)
        }.await()
    }

    suspend fun rejectFriendRequest(uid: String, request: FriendRequest) {
        requireNotNull(firestore)
            .collection("users")
            .document(uid)
            .collection("friendRequests")
            .document(request.id)
            .delete()
            .await()
    }

    suspend fun sendMessage(uid: String, contactId: String, text: String) {
        val database = requireNotNull(firestore)
        val conversationId = conversationId(uid, contactId)
        val conversation = database.collection("conversations").document(conversationId)
        val now = FieldValue.serverTimestamp()
        val message = mapOf(
            "senderId" to uid,
            "text" to text,
            "createdAt" to now,
        )
        val preview = text.take(500)
        database.runBatch { batch ->
            batch.set(
                conversation,
                mapOf("participants" to listOf(uid, contactId).sorted()),
                com.google.firebase.firestore.SetOptions.merge(),
            )
            batch.set(conversation.collection("messages").document(), message)
            listOf(uid, contactId).forEach { ownerId ->
                batch.set(
                    database.collection("users")
                        .document(ownerId)
                        .collection("conversations")
                        .document(if (ownerId == uid) contactId else uid),
                    mapOf(
                        "contactId" to if (ownerId == uid) contactId else uid,
                        "lastMessage" to preview,
                        "lastSenderId" to uid,
                        "updatedAt" to now,
                    ),
                    com.google.firebase.firestore.SetOptions.merge(),
                )
            }
        }.await()
    }

    private fun toContact(document: com.google.firebase.firestore.DocumentSnapshot): BtuthContact {
        val name = document.getString("displayName").orEmpty()
            .ifBlank { "@${document.getString("username").orEmpty()}" }
        return BtuthContact(
            id = document.id,
            name = name,
            shortName = name.take(12),
            initials = initials(name),
            handle = "@${document.getString("username").orEmpty()}",
            isOnline = false,
            tone = AvatarTone.PRIMARY,
        )
    }

    private fun toFriendRequest(document: com.google.firebase.firestore.DocumentSnapshot): FriendRequest {
        val name = document.getString("displayName").orEmpty()
            .ifBlank { "@${document.getString("username").orEmpty()}" }
        return FriendRequest(
            id = document.id,
            name = name,
            shortName = name.take(12),
            initials = initials(name),
            handle = "@${document.getString("username").orEmpty()}",
            tone = AvatarTone.SECONDARY,
        )
    }

    private fun profileData(uid: String, snapshot: com.google.firebase.firestore.DocumentSnapshot) = mapOf(
        "uid" to uid,
        "displayName" to snapshot.getString("displayName").orEmpty(),
        "username" to snapshot.getString("username").orEmpty(),
        "photoUrl" to snapshot.getString("photoUrl").orEmpty(),
    )

    private fun conversationId(uid: String, contactId: String): String =
        listOf(uid, contactId).sorted().joinToString("_")

    private fun initials(name: String): String =
        name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.toString() }.joinToString("")

    private fun formatTimestamp(date: Date): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)

    private suspend fun saveProfile(
        user: FirebaseUser,
        displayName: String,
        requestedUsername: String? = null,
    ): RemoteAccount {
        val database = requireNotNull(firestore) { "Firebase is not configured for this application." }
        val userRef = database.collection("users").document(user.uid)
        val existing = userRef.get().await()
        val username = (existing.getString("username") ?: requestedUsername ?: "u${user.uid.take(12)}")
            .removePrefix("@")
            .lowercase(Locale.ROOT)
        require(username.matches(Regex("[a-z0-9._]{3,20}"))) {
            "اسم المستخدم يجب أن يتكون من 3 إلى 20 حرفاً إنجليزياً أو رقماً أو . أو _."
        }
        val usernameRef = database.collection("usernames").document(username)
        database.runTransaction { transaction ->
            val existingUsername = transaction.get(usernameRef)
            require(
                !existingUsername.exists() ||
                    existingUsername.getString("uid") == user.uid,
            ) { "اسم المستخدم مستخدم بالفعل. اختر اسماً آخر." }
            transaction.set(
                userRef,
                mapOf(
                    "uid" to user.uid,
                    "displayName" to displayName,
                    "username" to username,
                    "photoUrl" to user.photoUrl?.toString().orEmpty(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                com.google.firebase.firestore.SetOptions.merge(),
            )
            transaction.set(usernameRef, mapOf("uid" to user.uid))
        }.await()
        database.collection("privateUsers")
            .document(user.uid)
            .set(mapOf("email" to user.email.orEmpty()), com.google.firebase.firestore.SetOptions.merge())
            .await()
        return RemoteAccount(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = displayName,
            username = username,
            photoUrl = user.photoUrl?.toString().orEmpty(),
        )
    }

    private fun requireAuth(): FirebaseAuth =
        requireNotNull(auth) { "Firebase is not configured. Add app/google-services.json first." }
}

class BtuthPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("btuth_connect_prefs", Context.MODE_PRIVATE)

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)
    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }

    private companion object {
        const val KEY_DARK_THEME = "dark_theme"
    }
}
