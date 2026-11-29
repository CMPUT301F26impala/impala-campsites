package com.impala.campala.ui_sections.create_reservation

import android.content.Context
import androidx.navigation.NavController
import com.impala.campala.User
import com.impala.campala.model.NotificationModel
import com.impala.campala.model.NotificationService
import java.time.LocalDate

/**
 * Controller for the Create Reservation screen
 *
 * @param model the CreateReservationModel this controller updates
 */
class CreateReservationController(val model: CreateReservationModel) {
    /**
     * Will preload data
     *
     * @param lotteryId the id of the lottery being reserved through
     */
    fun onOpen(lotteryId: String) {
        model.loadLotteryDetails(lotteryId)
    }

    /**
     * Advances the screen from the terms step to the next step
     */
    fun onAcceptTerms() {
        model.acceptTerms()
    }

    /**
     * Only called in multi-campsite lotteries, picks a specific campsite to let you see the available dates for that one
     *
     * @param campsiteId the id of the campsite that was picked
     */
    fun onCampsiteSelect(campsiteId: String) {
        model.setSelectedCampsite(campsiteId)
    }

    /**
     * Sets the start date to user's choice, doesn't validate if it's an available date just yet
     *
     * @param date the start date the user picked, null if the field is empty or isn't a full date yet
     */
    fun onStartDateChange(date: LocalDate?) {
        model.updateSelectedStartDate(date)
    }

    /**
     * Sets the end date to user's choice, doesn't validate if it's an available date just yet
     *
     * @param date the end date the user picked, null if the field is empty or isn't a full date yet
     */
    fun onEndDateChange(date: LocalDate?) {
        model.updateSelectedEndDate(date)
    }

    /**
     * Comes from the confirm modal
     */
    fun onConfirmPress(context: Context) {
        model.completeReservation()
        // technically, the notification should be sent from the server when it detects a new reservation document
        // is created. but because of our constraints, that would have latency, so we'll call this "optimistic update"
        val notif = NotificationModel(
            title = "Campsite reserved",
            body = "${model.selectedCampsite!!.name} reserved from ${model.selectedStartDate} to ${model.selectedEndDate}",
            User.getUID(),
            mutableListOf(User.getUID()),
            true
        )
        NotificationService.show(context, notif.title, notif.body)
        notif.save()
    }

    /**
     * Comes from the decline modal, it declines the reservation and then goes back to the previous screen
     *
     * @param navController the NavController used to go back
     */
    fun onDeclinePress(navController: NavController, context: Context) {
        model.declineReservation()
        // Declining doesn't need a campsite picked (a lottery with several campsites has none picked yet),
        // so this falls back to naming all of the lottery's campsites
        val campsiteNames = model.selectedCampsite?.name
            ?: model.availableCampsites.joinToString(", ") { it.name }.ifBlank { "Reservation" }
        val notif = NotificationModel(
            title = "Campsite cancelled",
            body = "$campsiteNames cancelled",
            User.getUID(),
            mutableListOf(User.getUID()),
            true
        )
        NotificationService.show(context, notif.title, notif.body)
        notif.save()
        navController.popBackStack()
    }

    /**
     * Triggered in the final confirmation screen as a way to go home from there
     *
     * @param navController the NavController used to go home
     */
    fun goHome(navController: NavController) {
        // Pops everything off the stack until it's back at the home tabs
        navController.popBackStack("home", false)
    }
}
