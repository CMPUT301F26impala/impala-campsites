package com.impala.campala.ui_sections.form_campsites

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.InputChip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.impala.campala.ImageDisplay
import com.impala.campala.ViewObserver
import com.impala.campala.ui_sections.components.LocationPicker



/**
 * View for the create and edit version of the campsite form
 *
 * New campsites are added using an onSave function passed into the formScreen by whoever calls the function.
 * It accepts a parameter for the type Campsite declared in CampsiteModel
 *
 * The view stores the information needed to display the input boxes and tags.
 * It receives changes from the model and sends user inputs to the controller.
 *
 * @param controller the FormCampsitesController used to send user actions to the Model
 */
class FormCampsitesView(
    val controller: FormCampsitesController
): ViewObserver<FormCampsitesModel> {

    private var title by mutableStateOf("")
    private var location by mutableStateOf("")
    private var description by mutableStateOf("")
    private var maximumOccupancy by mutableStateOf("")
    private var tags by mutableStateOf<List<String>>(emptyList())
    private var tagInput by mutableStateOf("")
    private var isEditing by mutableStateOf(false)
    private var existingImageBytes by mutableStateOf<ByteArray?>(null)
    private var hasPendingImage by mutableStateOf(false)
    private var wasCampsiteSavedSuccessfully by mutableStateOf(false)
    private var isSaving by mutableStateOf(false)
    private var mapLatitude by mutableStateOf<Double?>(null)
    private var mapLongitude by mutableStateOf<Double?>(null)
    private var isMapPickerOpen by mutableStateOf(false)

    /**
     * Used whenever model notifies the view about changes, to copy the updated campsite information into the form's fields
     *
     * @param model the FormCampsitesModel containing the updated information
     */
    override fun update(model: FormCampsitesModel) {
        title = model.title
        location = model.location
        description = model.description
        maximumOccupancy = model.maximumOccupancy
        tags = model.tags.toList()
        isEditing = model.campsite != null
        existingImageBytes = model.existingImageBytes
        hasPendingImage = model.unsavedImage != null
        wasCampsiteSavedSuccessfully = model.wasCampsiteSavedSuccessfully
        isSaving = model.isSaving
        mapLatitude = model.mapLatitude
        mapLongitude = model.mapLongitude
    }

    init {
        update(controller.model)
    }

    /**
     * The main render function to output the screen
     *
     * @param navController the root NavController, used to go back once the campsite is saved
     * @param campsiteId the id of the campsite to edit, or null to create a new one
     * @return Unit, but it does render Composable UI as a side effect
     */
    @Composable
    fun Render(navController: NavController, campsiteId: String? = null) {
        LaunchedEffect(campsiteId) {
            controller.onOpen(campsiteId)
        }
        // https://developer.android.com/training/data-storage/shared/photo-picker#compose
        val imagePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                controller.onUploadImage(uri)
            }
        }
        LaunchedEffect(wasCampsiteSavedSuccessfully) {
            if (wasCampsiteSavedSuccessfully == true) {
                controller.onSaveNavigationBecomesFalse()
                navController.popBackStack()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {

                // heading
                if (isEditing == true) {
                    item {
                        Text(
                            text = "Edit Campsite",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "Create Campsite",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // Title input box
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { controller.onTitleChange(it) },
                        label = { Text("Campsite Title") },
                        placeholder = { Text("Enter the title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Location input box
                item {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { controller.onLocationChange(it) },
                        label = { Text("Campsite Location") },
                        placeholder = { Text("Enter the location") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    val lat = mapLatitude
                    val lng = mapLongitude
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lat != null && lng != null) "%.5f, %.5f".format(lat, lng) else "No map location set",
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { isMapPickerOpen = true }) {
                            Text("Open Map")
                        }
                    }
                }

                // Campsite Description input box
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { controller.onDescriptionChange(it) },
                        label = { Text("Campsite Description") },
                        placeholder = { Text("Enter the description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }


                // Maximum occupancy input box
                item {
                    OutlinedTextField(
                        value = maximumOccupancy,
                        onValueChange = {
                            if (it.isEmpty() || it.toIntOrNull() != null) {
                                controller.onMaximumOccupancyChange(it)
                            }
                        },
                        label = { Text("Maximum Occupancy") },
                        placeholder = { Text("Enter the number here") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // tags input box
                item {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = {
                            if ('\n' in it) {
                                // make a tag when user presses enter
                                val trimmedTag = it.substringBefore("\n").trim()
                                controller.onAddTag(trimmedTag)
                                tagInput = ""
                            } else {
                                tagInput = it
                            }
                        },
                        label = { Text("Tags") },
                        placeholder = { Text("Enter the tag details here") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // list of the actual tags
                // Flow row so I don't have to figure out wrapping horizontally
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // loop on every tag inside the tags list
                        tags.forEach { tag ->
                            InputChip(
                                selected = false,
                                // remove the tag if you click anywhere on the tag itself
                                onClick = { controller.onRemoveTag(tag) },
                                label = { Text(tag) },
                                leadingIcon = {
                                    Text("X")
                                }
                            )
                        }
                    }
                }

                // Shows the campsite's current image (white if it has none)
                // Since images only get turned from Uri to ByteArray once you hit save, we can't really show it in the meantime
                // So it just say "New image"
                item {
                    val imageModifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                    if (hasPendingImage) {
                        Box(
                            modifier = imageModifier.background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("New image pending save", color = Color.DarkGray)
                        }
                    } else {
                        ImageDisplay(imageBytes = existingImageBytes, modifier = imageModifier)
                    }
                }

                // This button just launched the image picker popup defined above in the file
                item {
                    Text(
                        text = "Upload Image",
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    )
                }
            } // personal reference, end of lazy column here

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // cancel button
                Button(
                    // go back to previous page
                    onClick = { navController.popBackStack() }
                ) {
                    Text("Cancel")
                }

                Spacer(modifier = Modifier.width(24.dp))

                Button(
                    onClick = { controller.onSaveClick() },
                    // fix double taps
                    enabled = !isSaving
                ) {
                    if (isEditing) {
                        Text("Save")
                    } else {
                        Text("Create")
                    }
                }
            } // personal reference row ends here
        } // bracket for Column of overall screen

        if (isMapPickerOpen) {
            MapPickerDialog()
        }
    }

    // Wraps the Map Picker function with a confirm button
    @Composable
    private fun MapPickerDialog() {
        var pickedLatitude by remember { mutableStateOf(mapLatitude) }
        var pickedLongitude by remember { mutableStateOf(mapLongitude) }

        Dialog(
            onDismissRequest = { isMapPickerOpen = false },
            // Makes the modal fullscreen, not just the lil rectangle
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column {
                    LocationPicker(
                        onLocationChange = { lat, lng ->
                            pickedLatitude = lat
                            pickedLongitude = lng
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        initialLatitude = mapLatitude,
                        initialLongitude = mapLongitude
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Button(onClick = { isMapPickerOpen = false }) {
                            Text("Cancel")
                        }

                        Spacer(modifier = Modifier.width(24.dp))

                        Button(
                            onClick = {
                                val lat = pickedLatitude
                                val lng = pickedLongitude
                                if (lat != null && lng != null) {
                                    controller.onMapLocationPicked(lat, lng)
                                }
                                isMapPickerOpen = false
                            }
                        ) {
                            Text("Confirm")
                        }
                    }
                }
            }
        }
    }
}
