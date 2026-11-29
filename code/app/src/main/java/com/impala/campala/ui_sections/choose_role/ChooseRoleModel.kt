package com.impala.campala.ui_sections.choose_role

import android.util.Log
import com.impala.campala.ObservableModel
import com.impala.campala.User
import com.impala.campala.UserViewMode
import com.impala.campala.model.CampsiteOwnerProfileModel
import com.impala.campala.model.CampsiteOwnerProfileRepository
import com.impala.campala.model.EntrantProfileModel
import com.impala.campala.model.EntrantProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The model for the section where the user chooses their role upon entering the app
 *
 * @param entrantProfileRepo The repository to fetch relevant entrant profiles from
 * @param campsiteOwnerProfileRepo The repository to fetch relevant owner profiles from
 * @param scope The coroutine scope the suspend functions run in
 *
 * @property canUseAsEntrant if user is allowed to use the app as an entrant
 * @property isSaving true while the profile is being created, so the buttons can't be pressed twice
 * @property chosenRole The role chosen by the user
 * @property canUseAsCampsiteOwner false once the user's campsite owner profile is banned, which hides the campsite owner button
 * @property canUseAsAdmin true only if the user has been made an admin in the Firebase console, otherwise the admin button is hidden
 */
class ChooseRoleModel(
    val scope: CoroutineScope
) : ObservableModel<ChooseRoleModel>() {
    // true while the profile is being created, so the buttons can't be pressed twice
    var isSaving = false

    var chosenRole: UserViewMode? = null
    var canUseAsEntrant = false

    var canUseAsCampsiteOwner = false
        private set

    var canUseAsAdmin = false
        private set

    /**
     * Called whenever the screen is shown, checks which roles the user can pick
     * A banned campsite owner shouldn't be able to go back into that view
     *
     * @param user The User picking a role
     */
    fun loadAvailableRoles(user: User) {
        canUseAsEntrant = !user.getHasCreatedEntrantProfile() || user.getHasActiveEntrantProfile()
        canUseAsCampsiteOwner = !user.getHasCreatedCampsiteOwnerProfile() || user.getHasActiveCampsiteOwnerProfile()
        canUseAsAdmin = user.getIsAdmin()
        notifyObservers(this)
    }

    /**
     * If this is the first time choosing said role, it will create the object for it, and then it also updates the role property on the user.
     *
     * @param user The User picking a role
     * @param role UserViewMode.ENTRANT, UserViewMode.CAMPSITE_OWNER, or UserViewMode.ADMIN
     */
    fun chooseRole(user: User, role: UserViewMode) {
        // dleeted ones should not be allowed to use entrant mode
        if (role == UserViewMode.ENTRANT && !canUseAsEntrant) { return }
        if (role == UserViewMode.CAMPSITE_OWNER && !canUseAsCampsiteOwner) return
        if (role == UserViewMode.ADMIN && !canUseAsAdmin) return

        // First we set isSaving so that double presses can't happen
        isSaving = true
        notifyObservers(this)

        scope.launch {
            try {
                when (role) {
                    UserViewMode.ENTRANT -> if (!user.getHasCreatedEntrantProfile()) {
                        EntrantProfileRepository.createEntrantProfile(user, EntrantProfileModel())
                    }
                    UserViewMode.CAMPSITE_OWNER -> if (!user.getHasCreatedCampsiteOwnerProfile()) {
                        CampsiteOwnerProfileRepository.createCampsiteOwnerProfile(user, CampsiteOwnerProfileModel())
                    }
                    // Admin has no profile object to create, so we just switch the role
                    UserViewMode.ADMIN -> {}
                }
                user.setCurrentRole(role)
                user.updateUserProfile(user.getUID())
                chosenRole = role
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ChooseRoleModel", "Failed to save role", e)
            }
            isSaving = false
            notifyObservers(this@ChooseRoleModel)
        }
    }

    /**
     * Clears the chosen role once the app has left the screen, otherwise the next time the screen is opened
     * it would see the old role and close itself straight away
     */
    fun clearChosenRole() {
        chosenRole = null
        notifyObservers(this)
    }
}
