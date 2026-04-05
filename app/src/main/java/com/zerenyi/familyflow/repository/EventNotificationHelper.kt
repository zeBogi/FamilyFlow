package com.zerenyi.familyflow.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.model.Notification
import com.zerenyi.familyflow.model.NotificationTypes

class EventNotificationHelper(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val notificationRepository: NotificationRepository = NotificationRepository()
) {

    fun notifyEventCreated(
        event: Event,
        creatorRole: String
    ) {
        if (creatorRole == "parent") {
            getParticipantUserIds(event.familyId, event) { participantUserIds ->
                val targetUserIds = participantUserIds
                    .filter { it.isNotBlank() }
                    .distinct()
                    .filter { it != event.createdBy }

                if (targetUserIds.isEmpty()) return@getParticipantUserIds

                val notification = Notification(
                    title = "Új esemény",
                    message = "Új esemény jött létre: ${event.title}",
                    type = NotificationTypes.EVENT_CREATED,
                    eventId = event.id,
                    familyId = event.familyId,
                    createdAt = System.currentTimeMillis()
                )

                notificationRepository.createNotificationForUsers(targetUserIds, notification)
            }
        } else {
            getParentUserIds(event.familyId) { parentUserIds ->
                val targetUserIds = parentUserIds
                    .filter { it.isNotBlank() }
                    .distinct()
                    .filter { it != event.createdBy }

                if (targetUserIds.isEmpty()) return@getParentUserIds

                val notification = Notification(
                    title = "Új esemény jóváhagyásra vár",
                    message = "Jóváhagyásra váró esemény: ${event.title}",
                    type = NotificationTypes.EVENT_PENDING_APPROVAL,
                    eventId = event.id,
                    familyId = event.familyId,
                    createdAt = System.currentTimeMillis()
                )

                notificationRepository.createNotificationForUsers(targetUserIds, notification)
            }
        }
    }

    fun notifyEventApproved(
        event: Event
    ) {
        getParticipantUserIds(event.familyId, event) { participantUserIds ->
            val targetUserIds = (participantUserIds + event.createdBy)
                .filter { it.isNotBlank() }
                .distinct()

            if (targetUserIds.isEmpty()) return@getParticipantUserIds

            val notification = Notification(
                title = "Esemény jóváhagyva",
                message = "Az esemény jóvá lett hagyva: ${event.title}",
                type = NotificationTypes.EVENT_APPROVED,
                eventId = event.id,
                familyId = event.familyId,
                createdAt = System.currentTimeMillis()
            )

            notificationRepository.createNotificationForUsers(targetUserIds, notification)
        }
    }

    fun notifyEventRejected(
        event: Event
    ) {
        if (event.createdBy.isBlank()) return

        val notification = Notification(
            title = "Esemény elutasítva",
            message = "Az esemény el lett utasítva: ${event.title}",
            type = NotificationTypes.EVENT_REJECTED,
            eventId = event.id,
            familyId = event.familyId,
            createdAt = System.currentTimeMillis()
        )

        notificationRepository.createNotificationForUser(event.createdBy, notification)
    }

    fun notifyEventUpdated(
        event: Event,
        editorUserId: String
    ) {
        getParticipantUserIds(event.familyId, event) { participantUserIds ->
            val targetUserIds = (participantUserIds + event.createdBy)
                .filter { it.isNotBlank() }
                .distinct()
                .filter { it != editorUserId }

            if (targetUserIds.isEmpty()) return@getParticipantUserIds

            val notification = Notification(
                title = "Esemény módosítva",
                message = "Módosult az esemény: ${event.title}",
                type = NotificationTypes.EVENT_UPDATED,
                eventId = event.id,
                familyId = event.familyId,
                createdAt = System.currentTimeMillis()
            )

            notificationRepository.createNotificationForUsers(targetUserIds, notification)
        }
    }

    fun notifyEventDeleted(
        event: Event,
        deleterUserId: String
    ) {
        getParticipantUserIds(event.familyId, event) { participantUserIds ->
            val targetUserIds = (participantUserIds + event.createdBy)
                .filter { it.isNotBlank() }
                .distinct()
                .filter { it != deleterUserId }

            if (targetUserIds.isEmpty()) return@getParticipantUserIds

            val notification = Notification(
                title = "Esemény törölve",
                message = "Törölve lett az esemény: ${event.title}",
                type = NotificationTypes.EVENT_DELETED,
                eventId = event.id,
                familyId = event.familyId,
                createdAt = System.currentTimeMillis()
            )

            notificationRepository.createNotificationForUsers(targetUserIds, notification)
        }
    }

    fun notifyParticipantsAdded(
        familyId: String,
        eventId: String,
        title: String,
        addedUserIds: List<String>,
        editorUserId: String
    ) {
        val targetUserIds = addedUserIds
            .filter { it.isNotBlank() }
            .distinct()
            .filter { it != editorUserId }

        if (targetUserIds.isEmpty()) return

        val notification = Notification(
            title = "Hozzáadtak egy eseményhez",
            message = "Hozzáadtak az eseményhez: $title",
            type = NotificationTypes.PARTICIPANT_ADDED,
            eventId = eventId,
            familyId = familyId,
            createdAt = System.currentTimeMillis()
        )

        notificationRepository.createNotificationForUsers(targetUserIds, notification)
    }

    fun notifyParticipantsRemoved(
        familyId: String,
        eventId: String,
        title: String,
        removedUserIds: List<String>,
        editorUserId: String
    ) {
        val targetUserIds = removedUserIds
            .filter { it.isNotBlank() }
            .distinct()
            .filter { it != editorUserId }

        if (targetUserIds.isEmpty()) return

        val notification = Notification(
            title = "Eltávolítottak egy eseményből",
            message = "Eltávolítottak az eseményből: $title",
            type = NotificationTypes.PARTICIPANT_REMOVED,
            eventId = eventId,
            familyId = familyId,
            createdAt = System.currentTimeMillis()
        )

        notificationRepository.createNotificationForUsers(targetUserIds, notification)
    }

    fun notifyOptionalResponseChanged(
        familyId: String,
        eventId: String,
        eventTitle: String,
        responderProfileId: String,
        response: String?,
        eventCreatedBy: String
    ) {
        if (responderProfileId.isBlank()) return

        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .document(responderProfileId)
            .get()
            .addOnSuccessListener { profileDoc ->
                val responderName = profileDoc.getString("name") ?: "Valaki"
                val responderUserId = profileDoc.getString("userId") ?: ""

                getParentUserIds(familyId) { parentUserIds ->
                    val targetUserIds = (parentUserIds + eventCreatedBy)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .filter { it != responderUserId }

                    if (targetUserIds.isEmpty()) return@getParentUserIds

                    val message = when (response) {
                        "accepted" -> "$responderName elfogadta a részvételt ennél az eseménynél: $eventTitle"
                        "declined" -> "$responderName lemondta a részvételt ennél az eseménynél: $eventTitle"
                        else -> "$responderName törölte a visszajelzését ennél az eseménynél: $eventTitle"
                    }

                    val notification = Notification(
                        title = "Résztvevői visszajelzés",
                        message = message,
                        type = NotificationTypes.PARTICIPANT_RESPONSE_UPDATED,
                        eventId = eventId,
                        familyId = familyId,
                        createdAt = System.currentTimeMillis()
                    )

                    notificationRepository.createNotificationForUsers(targetUserIds, notification)
                }
            }
    }

    private fun getParentUserIds(
        familyId: String,
        onResult: (List<String>) -> Unit
    ) {
        db.collection("users")
            .whereEqualTo("familyId", familyId)
            .whereEqualTo("role", "parent")
            .get()
            .addOnSuccessListener { result ->
                onResult(result.documents.map { it.id })
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    private fun getParticipantUserIds(
        familyId: String,
        event: Event,
        onResult: (List<String>) -> Unit
    ) {
        val participantProfileIds =
            (event.requiredParticipants + event.optionalParticipants).distinct()

        if (participantProfileIds.isEmpty()) {
            onResult(emptyList())
            return
        }

        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .get()
            .addOnSuccessListener { result ->
                val userIds = result.documents.mapNotNull { doc ->
                    val profileId = doc.id
                    val userId = doc.getString("userId")

                    if (participantProfileIds.contains(profileId) && !userId.isNullOrBlank()) {
                        userId
                    } else {
                        null
                    }
                }

                onResult(userIds.distinct())
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }
}