package com.aistudio.skripsiku.admin.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class WatchRoomRepository(private val db: FirebaseFirestore) {

    private fun DocumentSnapshot.toWatchRoomRecord(): WatchRoomRecord {
        val tsEstimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        return WatchRoomRecord(
            id = id,
            roomCode = getString("roomCode").orEmpty(),
            title = getString("title").orEmpty(),
            subtitle = getString("subtitle").orEmpty(),
            hostUid = getString("hostUid").orEmpty(),
            hostEmail = getString("hostEmail").orEmpty(),
            hostName = getString("hostName").orEmpty(),
            mediaMode = getString("mediaMode") ?: "IDLE",
            videoTitle = getString("videoTitle").orEmpty(),
            videoUrl = getString("videoUrl").orEmpty(),
            playing = getBoolean("playing") ?: false,
            positionMs = (getLong("positionMs") ?: 0L).coerceIn(0L, 86_400_000L),
            presenterUid = getString("presenterUid").orEmpty(),
            presenterName = getString("presenterName").orEmpty(),
            hdEnabled = getBoolean("hdEnabled") ?: true,
            locked = getBoolean("locked") ?: false,
            live = getBoolean("live") ?: true,
            inviteUrl = getString("inviteUrl").orEmpty(),
            createdAt = getTimestamp("createdAt", tsEstimate),
            updatedAt = getTimestamp("updatedAt", tsEstimate)
        )
    }

    fun observeLiveWatchRooms(): Flow<List<WatchRoomRecord>> = callbackFlow {
        val reg = db.collection("watch_rooms")
            .whereEqualTo("live", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { it.toWatchRoomRecord() }
                    .orEmpty()
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeWatchRoom(roomId: String): Flow<WatchRoomRecord?> = callbackFlow {
        val reg = db.collection("watch_rooms").document(roomId)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snap.toWatchRoomRecord())
            }
        awaitClose { reg.remove() }
    }

    fun observeParticipants(roomId: String): Flow<List<WatchParticipant>> = callbackFlow {
        val tsEstimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        val reg = db.collection("watch_rooms").document(roomId)
            .collection("participants")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    WatchParticipant(
                        userId = doc.getString("userId") ?: doc.id,
                        roomId = doc.getString("roomId") ?: roomId,
                        displayName = doc.getString("displayName").orEmpty(),
                        email = doc.getString("email").orEmpty(),
                        hostFlag = doc.getBoolean("hostFlag") ?: false,
                        micOn = doc.getBoolean("micOn") ?: false,
                        screenSharing = doc.getBoolean("screenSharing") ?: false,
                        removedFlag = doc.getBoolean("removedFlag") ?: false,
                        joinedAt = doc.getTimestamp("joinedAt", tsEstimate),
                        updatedAt = doc.getTimestamp("updatedAt", tsEstimate)
                    )
                }.orEmpty()
                    .filter { !it.removedFlag }
                    .sortedWith(
                        compareByDescending<WatchParticipant> { it.hostFlag }
                            .thenByDescending { it.screenSharing }
                            .thenBy { it.displayName.lowercase() }
                    )
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMessages(roomId: String): Flow<List<WatchMessage>> = callbackFlow {
        val tsEstimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        val reg = db.collection("watch_rooms").document(roomId)
            .collection("messages")
            .limit(80)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    WatchMessage(
                        id = doc.id,
                        roomId = doc.getString("roomId") ?: roomId,
                        userId = doc.getString("userId").orEmpty(),
                        senderName = doc.getString("senderName").orEmpty(),
                        text = doc.getString("text").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt", tsEstimate)
                    )
                }.orEmpty().sortedBy { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeIncomingSignals(roomId: String, myUid: String): Flow<List<WatchRtcSignal>> = callbackFlow {
        val reg = db.collection("watch_rooms").document(roomId)
            .collection("rtc_signals")
            .whereEqualTo("toUid", myUid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    WatchRtcSignal(
                        id = doc.id,
                        roomId = doc.getString("roomId") ?: roomId,
                        fromUid = doc.getString("fromUid").orEmpty(),
                        toUid = doc.getString("toUid").orEmpty(),
                        type = doc.getString("type").orEmpty(),
                        sdp = doc.getString("sdp").orEmpty(),
                        candidate = doc.getString("candidate").orEmpty(),
                        sdpMid = doc.getString("sdpMid").orEmpty(),
                        sdpMLineIndex = doc.getLong("sdpMLineIndex") ?: 0L
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createWatchRoom(
        title: String,
        subtitle: String,
        actor: AdminAuthState.Authorized
    ): Result<WatchRoomRecord> = runCatching {
        val roomId = "watch_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
        val roomCode = "SK${Random.nextInt(1000, 9999)}"
        val safeTitle = title.trim().ifBlank { "Ruang Nonton Bareng" }.take(200)
        val safeSub = subtitle.trim().ifBlank { "Belajar bersama, lebih seru!" }.take(200)
        val inviteUrl = "https://skripsiku.id/watch/$roomCode"

        db.collection("watch_rooms").document(roomId).set(
            mapOf(
                "roomCode" to roomCode,
                "title" to safeTitle,
                "subtitle" to safeSub,
                "hostUid" to actor.uid,
                "hostEmail" to actor.email.lowercase().take(150),
                "hostName" to actor.displayName.ifBlank { "Admin" }.take(120),
                "mediaMode" to "IDLE",
                "videoTitle" to "",
                "videoUrl" to "",
                "playing" to false,
                "positionMs" to 0L,
                "presenterUid" to "",
                "presenterName" to "",
                "hdEnabled" to true,
                "locked" to false,
                "live" to true,
                "inviteUrl" to inviteUrl,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        joinParticipantDoc(roomId, actor, isHost = true)

        WatchRoomRecord(
            id = roomId,
            roomCode = roomCode,
            title = safeTitle,
            subtitle = safeSub,
            hostUid = actor.uid,
            hostEmail = actor.email.lowercase(),
            hostName = actor.displayName,
            inviteUrl = inviteUrl,
            live = true
        )
    }

    suspend fun joinWatchRoomByCode(
        roomCode: String,
        actor: AdminAuthState.Authorized
    ): Result<WatchRoomRecord> = runCatching {
        val cleanCode = roomCode.trim().uppercase()
        require(cleanCode.length in 4..16) { "Kode ruang harus 4-16 karakter." }
        val snap = db.collection("watch_rooms")
            .whereEqualTo("roomCode", cleanCode)
            .whereEqualTo("live", true)
            .limit(1)
            .get()
            .await()
        val doc = snap.documents.firstOrNull() ?: error("Ruang dengan kode $cleanCode tidak ditemukan atau sudah berakhir.")
        val room = doc.toWatchRoomRecord()
        require(!room.locked || room.hostUid == actor.uid || actor.isFounder) {
            "Ruang sedang dikunci oleh Host."
        }
        joinParticipantDoc(room.id, actor, isHost = room.hostUid == actor.uid)
        room
    }

    suspend fun joinWatchRoom(room: WatchRoomRecord, actor: AdminAuthState.Authorized): Result<Unit> = runCatching {
        require(room.live) { "Ruang sudah berakhir." }
        require(!room.locked || room.hostUid == actor.uid || actor.isFounder) {
            "Ruang sedang dikunci oleh Host."
        }
        joinParticipantDoc(room.id, actor, isHost = room.hostUid == actor.uid)
    }

    private suspend fun joinParticipantDoc(
        roomId: String,
        actor: AdminAuthState.Authorized,
        isHost: Boolean
    ) {
        val ref = db.collection("watch_rooms").document(roomId)
            .collection("participants").document(actor.uid)
        val snap = ref.get().await()
        val safeName = actor.displayName.ifBlank { actor.email.substringBefore("@") }.take(120)
        if (snap.exists() && snap.getBoolean("removedFlag") == false) {
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "micOn" to false,
                    "screenSharing" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to actor.uid,
                    "roomId" to roomId,
                    "displayName" to safeName,
                    "email" to actor.email.lowercase().take(150),
                    "hostFlag" to isHost,
                    "micOn" to false,
                    "screenSharing" to false,
                    "removedFlag" to false,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateWatchPlayback(
        roomId: String,
        mediaMode: String,
        videoTitle: String,
        videoUrl: String,
        playing: Boolean,
        positionMs: Long,
        hdEnabled: Boolean,
        presenterUid: String,
        presenterName: String
    ): Result<Unit> = runCatching {
        val safeMode = if (mediaMode in listOf("IDLE", "VIDEO", "SCREEN_SHARE")) mediaMode else "IDLE"
        db.collection("watch_rooms").document(roomId).update(
            mapOf(
                "mediaMode" to safeMode,
                "videoTitle" to videoTitle.trim().take(200),
                "videoUrl" to videoUrl.trim().take(1500),
                "playing" to playing,
                "positionMs" to positionMs.coerceIn(0L, 86_400_000L),
                "presenterUid" to presenterUid.take(128),
                "presenterName" to presenterName.take(120),
                "hdEnabled" to hdEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateRoomSettings(
        roomId: String,
        title: String,
        subtitle: String,
        locked: Boolean
    ): Result<Unit> = runCatching {
        db.collection("watch_rooms").document(roomId).update(
            mapOf(
                "title" to title.trim().ifBlank { "Ruang Nonton Bareng" }.take(200),
                "subtitle" to subtitle.trim().take(200),
                "locked" to locked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateMyParticipantState(
        roomId: String,
        uid: String,
        micOn: Boolean,
        screenSharing: Boolean
    ): Result<Unit> = runCatching {
        db.collection("watch_rooms").document(roomId)
            .collection("participants").document(uid)
            .update(
                mapOf(
                    "micOn" to micOn,
                    "screenSharing" to screenSharing,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun leaveWatchRoom(roomId: String, uid: String, closeRoom: Boolean): Result<Unit> = runCatching {
        runCatching {
            db.collection("watch_rooms").document(roomId)
                .collection("participants").document(uid)
                .delete().await()
        }
        if (closeRoom) {
            db.collection("watch_rooms").document(roomId).update(
                mapOf(
                    "live" to false,
                    "playing" to false,
                    "mediaMode" to "IDLE",
                    "presenterUid" to "",
                    "presenterName" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun sendMessage(
        roomId: String,
        actor: AdminAuthState.Authorized,
        text: String
    ): Result<Unit> = runCatching {
        val clean = text.trim().take(1500)
        require(clean.isNotBlank()) { "Pesan tidak boleh kosong." }
        val msgId = "msg_${System.currentTimeMillis()}_${Random.nextInt(10, 99)}"
        db.collection("watch_rooms").document(roomId)
            .collection("messages").document(msgId)
            .set(
                mapOf(
                    "roomId" to roomId,
                    "userId" to actor.uid,
                    "senderName" to actor.displayName.ifBlank { "Admin" }.take(120),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun sendRtcSignal(
        roomId: String,
        fromUid: String,
        toUid: String,
        type: String,
        sdp: String,
        candidate: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) {
        if (toUid.isBlank() || toUid == fromUid) return
        val sigId = "sig_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
        runCatching {
            db.collection("watch_rooms").document(roomId)
                .collection("rtc_signals").document(sigId)
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "fromUid" to fromUid.take(128),
                        "toUid" to toUid.take(128),
                        "type" to type,
                        "sdp" to sdp.take(30000),
                        "candidate" to candidate.take(2000),
                        "sdpMid" to sdpMid.take(64),
                        "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 16),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun consumeRtcSignal(roomId: String, signalId: String) {
        runCatching {
            db.collection("watch_rooms").document(roomId)
                .collection("rtc_signals").document(signalId)
                .delete().await()
        }
    }
}
