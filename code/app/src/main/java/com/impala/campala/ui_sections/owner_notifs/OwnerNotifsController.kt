package com.impala.campala.ui_sections.owner_notifs

/*
 * MVC Controller for the owner notification screen
 *
 * @property model The associated model
 */
class OwnerNotifsController(val model: OwnerNotifsModel) {
    /*
     * Called when the screen is first entered
     */
    suspend fun onLoad(){
        model.load()
    }
}
