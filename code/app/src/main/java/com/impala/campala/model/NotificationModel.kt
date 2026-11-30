package com.impala.campala.model

import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.firestore
import kotlin.uuid.Uuid

/*
 * Represents a notification
 *
 * @property title The title to be displayed
 * @property body The detailed content to be displayed
 * @property sender The user id of who sent this notification. Can be an owner id if the owner sent a notification, an entrant id if its a confirmation sent in-app, or some sentinal value if sent by the system
 * @property receivers A list of user ids of entrants who will receive this notification
 * @property sent Whether or not this notification has been displayed to its receivers
 * @property id The unique id in firestore
 * @property doc The firestore document this notification is stored in
 */
data class NotificationModel(
    var title: String = "",
    var body: String = "",
    var sender: String = "",
    var receivers: MutableList<String> = mutableListOf(),
    var sent: Boolean = false,
    var id: String = Uuid.random().toString()
) {
    companion object {
        /*
         * Create an instance of this object from a firestore document with compatible shape, similar to other model classes
         *
         * @param doc The document to create the instance from
         */
        fun load(doc: DocumentSnapshot): NotificationModel {
            return doc.toObject(NotificationModel::class.java)!!
        }
    }

    @get:Exclude
    var doc: DocumentReference? = null

    /**
     * Saves the object in the Firebase collection
     *
     * @return A reference to the Firebase document of this campsite model
     */
    fun save(): Task<Void> {
        doc = Firebase.firestore.document("notifications/" + id)
        return doc!!.set(this)
    }

    /*
     * Finds receivers' entrant data from the stored receiver ids. This is a method of the model since no repository class of this model was made
     *
     * @return A list of receiver's entrant data
     */
    suspend fun getReceivers(): List<EntrantProfileModel> {
        return receivers.map { EntrantProfileRepository.getEntrantProfileById(it)!! }
    }
}
