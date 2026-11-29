package com.impala.campala


import kotlinx.coroutines.tasks.await
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.firestore
import android.util.Log // Recommended for keeping track of bugs and flags and such. Click "Logcat" in the bottom left of Android Studio to view logs. I have placed logs throughout this class for debugging purposes.
import com.google.firebase.Timestamp // Useful for figuring out when a user profile was created
import com.google.firebase.auth.AuthResult
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * The user object stores what view mode the user is in (for the frontend to display the right UI)
 */
enum class UserViewMode { ENTRANT, CAMPSITE_OWNER, ADMIN }

//TODO: Documentation
/**
 * REMEMBER TO CALL initialize()!
 * Represents a user of the site, their permissions, their name (if they set one), and their currently selected role (Owner, Admin, Entrant).
 * Details of the Entrant Profile or Campsite Owner Profile are contained in their own classes and pointed to by User's ID
 */

object User {

    private val auth = FirebaseAuth.getInstance()
    private var uid : String = "" // TODO: See if we can pass this directly instead of having it be an argument for each blithering function
    private var isAdmin = false // admins can only be set from the backend
    private var isOwner = true
    private var isEntrant = true
    private var userName : String? = null
    private var hasCreatedEntrantProfile = false
    private var hasActiveEntrantProfile = false
    private var hasCreatedCampsiteOwnerProfile = false
    private var hasActiveCampsiteOwnerProfile = false
    private var currentRole : UserViewMode? = null
    private val TAG = "User" // TODO: Looks like this is just for error reporting but I should clarify with Liam

    /**
     * This gets a user profile from the database and sets all the properties based on that
     *
     * @return This User object
     */
    public suspend fun initialize() : User {

        var currentUser = auth.currentUser
        var intermediateUID : String? = null // Nullable so that it takes the beating that we don't want uid to take.

        // This makes sure that, if you start up and you've already authenticated, but you did on a different server (eg: the firebase emulator has been reset since last time)
        // It will log you out and re-log you back in
        if (currentUser != null) {
            try {
                currentUser.getIdToken(true).await()
            }
            catch (e: FirebaseNetworkException) {
                // A network error does not mean the user wasn't found, it just means no network
            }
            catch (e: FirebaseException) {
                Log.w(TAG, "Saved user no longer exists in the auth emulator, signing in again.", e)
                auth.signOut()
                currentUser = null
            }
        }

        if (currentUser == null) { // Note: currentUser is nullable by default

            var authResult : AuthResult

            try {
                authResult = auth.signInAnonymously().await()
            }
            catch (e: Exception) {
                    Log.e(TAG, "Authentication failed. " +
                            "Error will throw. " +
                            "Please display visual indicator!")
                throw(e)
            }

            intermediateUID = authResult.user?.uid

            if (intermediateUID == null) {
                Log.wtf(TAG, "Authentication failed (Server returned null uid... uncommon occurrence), " + // Haha. I like that you can use "wtf" for a school project.
                        "error will throw immediately. " +                                                       // For a "wtf" message, it's essentially just a critical/rare error.
                        "Please find out why this happened and fix it!")
                throw IllegalStateException("UserSession initialization failed: UID cannot be null. (auth passed null UID)")
            }

            val exists = checkServerForUser(intermediateUID) // Check the server for the user.
            if (exists) { //NOTE: exists is nullable, but if it's null, we have bigger problems to deal with. (It will almost never be null)
                updateLocalDetails(intermediateUID) // Nab their details from the server if they are an existing user.
            }
            else {
                updateUserProfile(intermediateUID) // Create this user if their UID hasn't been registered yet.
            }// NOTE: don't give user set values for role booleans just yet. We will use getters and setters to set stuff during login/signup.

        }
        else { // If they are already logged in, then who cares? Just grab their info from the server for local use.
            intermediateUID = currentUser.uid
            if (checkServerForUser(intermediateUID)) {
                updateLocalDetails(intermediateUID)
            }
            else {
                updateUserProfile(intermediateUID)
            }
        }

        uid = intermediateUID

        setIsAdmin(checkServerForAdmin(intermediateUID))

        return this
    }

    private suspend fun checkServerForUser(uid: String) : Boolean {

        val foundUser = Firebase.firestore.collection("users").document(uid).get().await()

        return foundUser.exists()
    }

    /**
     * Firestore has a collection called admins that is basically a list of empty documents, but if the NAME of the document matches your ID you are an admin
     * This checks for that
     *
     * @param uid The ID of the user to check
     * @return true if /admins/{uid} exists, false otherwise (including if the check fails)
     */
    private suspend fun checkServerForAdmin(uid: String) : Boolean {
        return try {
            Firebase.firestore.collection("admins").document(uid).get().await().exists()
        }
        catch (e: Exception) {
            false
        }
    }

    /**
     * Update the details of this class to those of a User's in the database, identified by ID
     *
     * @param uid The ID of the user whose details to update this class's to match
     */
    suspend fun updateLocalDetails(uid: String) {
        val document = Firebase.firestore.collection("users").document(uid).get().await()

        require(document.exists()) {
            "Error: User details unable to be updated by the server.".also{ message ->
                Log.e(TAG, message)}
        }

        setIsOwner(document.getBoolean("isOwner") == true)
        setIsEntrant(document.getBoolean("isEntrant") == true)
        setuserName(document.getString("userName"))
        setHasCreatedEntrantProfile(document.getBoolean("hasCreatedEntrantProfile") == true)
        setHasActiveEntrantProfile(document.getBoolean("hasActiveEntrantProfile") == true)
        setHasCreatedCampsiteOwnerProfile(document.getBoolean("hasCreatedCampsiteOwnerProfile") == true)
        setHasActiveCampsiteOwnerProfile(document.getBoolean("hasActiveCampsiteOwnerProfile") == true)
        setCurrentRole(UserViewMode.entries.find { it.name == document.getString("currentRole") })
    }


    /**
     * Update the profile of a user in the database to match this class's local details
     *
     * @param uid The ID of the user to update
     */
    public fun updateUserProfile(uid: String) {
        val userData = mutableMapOf(
            "isOwner" to isOwner,
            "isEntrant" to isEntrant,
            "userName" to userName,
            "hasCreatedEntrantProfile" to hasCreatedEntrantProfile,
            "hasActiveEntrantProfile" to hasActiveEntrantProfile,
            "hasCreatedCampsiteOwnerProfile" to hasCreatedCampsiteOwnerProfile,
            "hasActiveCampsiteOwnerProfile" to hasActiveCampsiteOwnerProfile,
            "currentRole" to currentRole?.name
        )

        Firebase.firestore.collection("users").document(uid)
            .set(userData)
            .addOnSuccessListener {
                Log.i(TAG, "Successfully created brand new user profile in Firestore.")
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Failed to write profile data to Firestore: ${exception.message}")
            }
    }

    //TODO: First sign-in function that gives permissions depending on what role was selected.

    // ~~~ Getters and setters ~~~

    /**
     * Get the isAdmin property
     *
     * @return isAdmin
     */
    fun getIsAdmin(): Boolean = isAdmin
    /**
     * Update the isAdmin property
     *
     * @param value The value to update to
     */
    fun setIsAdmin(value: Boolean) {
        isAdmin = value
    }

    /**
     * Get the isOwner property
     *
     * @return isOwner
     */
    fun getIsOwner(): Boolean = isOwner
    /**
     * Update the isOwner property
     *
     * @param value The value to update to
     */
    fun setIsOwner(value: Boolean) {
        isOwner = value
    }

    /**
     * Get the isEntrant property
     *
     * @return isEntrant
     */
    fun getIsEntrant(): Boolean = isEntrant
    /**
     * Update the isEntrant property
     *
     * @param value The value to update to
     */
    fun setIsEntrant(value: Boolean) {
        isEntrant = value
    }

    /**
     * Get the userName property
     *
     * @return userName
     */
    fun getuserName(): String? = userName
    /**
     * Update the userName property
     *
     * @param value The value to update to
     */
    fun setuserName(value: String?) {
        userName = value
    }

    /**
     * Get the hasCreatedEntrantProfile property
     *
     * @return hasCreatedEntrantProfile
     */
    fun getHasCreatedEntrantProfile(): Boolean = hasCreatedEntrantProfile
    /**
     * Update the hasCreatedEntrantProfile property
     *
     * @param value The value to update to
     */
    fun setHasCreatedEntrantProfile(value: Boolean) {
        hasCreatedEntrantProfile = value
    }

    /**
     * Get the hasActiveEntrantProfile property
     *
     * @return hasActiveEntrantProfile
     */
    fun getHasActiveEntrantProfile(): Boolean = hasActiveEntrantProfile
    /**
     * Update the hasActiveEntrantProfile property
     *
     * @param value The value to update to
     */
    fun setHasActiveEntrantProfile(value: Boolean) {
        hasActiveEntrantProfile = value
    }

    /**
     * Get the hasCreatedCampsiteOwnerProfile property
     *
     * @return hasCreatedCampsiteOwnerProfile
     */
    fun getHasCreatedCampsiteOwnerProfile(): Boolean = hasCreatedCampsiteOwnerProfile
    /**
     * Update the hasCreatedCampsiteOwnerProfile property
     *
     * @param value The value to update to
     */
    fun setHasCreatedCampsiteOwnerProfile(value: Boolean) {
        hasCreatedCampsiteOwnerProfile = value
    }

    /**
     * Get the hasActiveCampsiteOwner property
     *
     * @return hasActiveCampsiteOwner
     */
    fun getHasActiveCampsiteOwnerProfile(): Boolean = hasActiveCampsiteOwnerProfile
    /**
     * Update the hasActiveCampsiteOwner property
     *
     * @param value The value to update to
     */
    fun setHasActiveCampsiteOwnerProfile(value: Boolean) {
        hasActiveCampsiteOwnerProfile = value
    }

    /**
     * Get the currentRole property
     *
     * @return currentRole
     */
    fun getCurrentRole(): UserViewMode? = currentRole
    /**
     * Update the currentRole property
     *
     * @param value The value to update to
     */
    fun setCurrentRole(value: UserViewMode?) {
        currentRole = value
    }

    /**
     * Get the uid property
     *
     * @return uid
     */
    fun getUID(): String = uid
    private fun setUID(value: String?) {
        println("Nope! Not how that works. BUT... if you wanna do this for testing purposes, then sure, change uid to a var, but be careful.")
    }
}