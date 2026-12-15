package com.example.prayeralarm.ui.locations.components

import androidx.compose.ui.res.stringResource
import com.example.prayeralarm.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.domain.calculator.PrayerCalculationMethod
import com.example.prayeralarm.domain.calculator.PrayerCalculationSettings
import com.example.prayeralarm.domain.calculator.PrayerTimeCalculator
import com.example.prayeralarm.domain.model.PrayerTimeAdjustments
import com.example.prayeralarm.domain.model.PrayerType
import com.example.prayeralarm.domain.model.SavedLocation
import com.example.prayeralarm.ui.components.AppDialog
import com.example.prayeralarm.ui.locations.LocationFormInput
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.OnGold
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import com.example.prayeralarm.util.LocationValidator
import com.example.prayeralarm.util.TimeZoneGuesser
import com.example.prayeralarm.util.ValidationResult
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AddEditLocationDialog(
    initialLocation: SavedLocation?,
    onDismiss: () -> Unit,
    onSave: (LocationFormInput) -> ValidationResult,
    calculationSettings: PrayerCalculationSettings = PrayerCalculationSettings()
) {
    var name by remember { mutableStateOf(initialLocation?.name ?: "") }
    var latitude by remember { mutableStateOf(initialLocation?.latitude?.toString() ?: "") }
    var longitude by remember { mutableStateOf(initialLocation?.longitude?.toString() ?: "") }
    var timezoneId by remember { mutableStateOf(initialLocation?.timeZoneId ?: deviceTimeZoneId()) }
    var calculationMethod by remember { mutableStateOf(initialLocation?.calculationMethod) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var latitudeError by remember { mutableStateOf<String?>(null) }
    var longitudeError by remember { mutableStateOf<String?>(null) }
    var timezoneError by remember { mutableStateOf<String?>(null) }

    // One text field per prayer, in PrayerType order; blank means "no adjustment".
    val initialAdjustments = initialLocation?.adjustments ?: PrayerTimeAdjustments.NONE
    val adjustments = remember {
        mutableStateListOf<String>().apply {
            PrayerType.entries.forEach { type ->
                val minutes = initialAdjustments.minutesFor(type)
                add(if (minutes == 0) "" else minutes.toString())
            }
        }
    }
    var adjustmentError by remember { mutableStateOf<String?>(null) }

    val isEditing = initialLocation != null
    val title = if (isEditing) stringResource(R.string.edit_location) else stringResource(R.string.add_location)

    AppDialog(
        title = title,
        onDismiss = onDismiss,
        closeLabel = stringResource(R.string.cancel),
        confirmButton = {
            Button(
                onClick = {
                    val result = onSave(
                        LocationFormInput(
                            name = name,
                            latitude = latitude,
                            longitude = longitude,
                            timeZoneId = timezoneId,
                            adjustments = adjustments.toList(),
                            calculationMethod = calculationMethod
                        )
                    )
                    if (!result.isValid) {
                        nameError = result.nameError
                        latitudeError = result.latitudeError
                        longitudeError = result.longitudeError
                        timezoneError = result.timezoneError
                        adjustmentError = result.adjustmentError
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = OnGold
                )
            ) {
                Text(
                    text = if (isEditing) stringResource(R.string.save) else stringResource(R.string.add_location),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        // Location Name Field
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                nameError = null
            },
            label = { Text(stringResource(R.string.city_location_name)) },
            placeholder = { Text(stringResource(R.string.e_g_sfax)) },
            isError = nameError != null,
            supportingText = {
                nameError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            },
            singleLine = true,
            colors = dialogTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Latitude Field
        OutlinedTextField(
            value = latitude,
            onValueChange = {
                latitude = it
                latitudeError = null
            },
            label = { Text(stringResource(R.string.latitude_90_0_to_90_0)) },
            placeholder = { Text(stringResource(R.string.e_g_34_7406)) },
            isError = latitudeError != null,
            supportingText = {
                latitudeError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = dialogTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Longitude Field
        OutlinedTextField(
            value = longitude,
            onValueChange = {
                longitude = it
                longitudeError = null
            },
            label = { Text(stringResource(R.string.longitude_180_0_to_180_0)) },
            placeholder = { Text(stringResource(R.string.e_g_10_7603)) },
            isError = longitudeError != null,
            supportingText = {
                longitudeError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = dialogTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Timezone ID Field
        OutlinedTextField(
            value = timezoneId,
            onValueChange = {
                timezoneId = it
                timezoneError = null
            },
            label = { Text(stringResource(R.string.iana_timezone_id)) },
            placeholder = { Text(stringResource(R.string.e_g_africa_tunis)) },
            isError = timezoneError != null,
            supportingText = {
                timezoneError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            },
            singleLine = true,
            colors = dialogTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        TimeZoneSuggestions(
            query = timezoneId,
            onPick = {
                timezoneId = it
                timezoneError = null
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        MethodPicker(
            selected = calculationMethod,
            appDefault = calculationSettings.method,
            onSelect = { calculationMethod = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.fine_tune_times_minutes),
            style = MaterialTheme.typography.titleSmall,
            color = GoldPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(R.string.match_your_local_mosque_or_official),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PrayerType.entries.forEachIndexed { index, type ->
                // Name above the box: a floating label is truncated in a fifth of the width.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = type.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedTextField(
                        value = adjustments[index],
                        onValueChange = { value ->
                            if (value.length <= 3 && value.all { it.isDigit() || it == '-' || it == '+' }) {
                                adjustments[index] = value
                                adjustmentError = null
                            }
                        },
                        placeholder = {
                            Text("0", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        },
                        isError = adjustmentError != null &&
                            LocationValidator.validateAdjustment(adjustments[index]) != null,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = dialogTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        adjustmentError?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        TodayPreview(
            latitude = latitude,
            longitude = longitude,
            timezoneId = timezoneId,
            adjustments = adjustments,
            calculationMethod = calculationMethod,
            calculationSettings = calculationSettings
        )
    }
}

/** The device zone when java.time knows it (it always should), else the app's home zone. */
private fun deviceTimeZoneId(): String {
    val id = ZoneId.systemDefault().id
    return if (LocationValidator.validateTimezoneId(id) == null) id else "Africa/Tunis"
}

/** Matching zone IDs while the typed timezone is not (yet) a valid one. */
@Composable
private fun TimeZoneSuggestions(query: String, onPick: (String) -> Unit) {
    if (LocationValidator.validateTimezoneId(query) == null) return
    val suggestions = remember(query) { TimeZoneGuesser.suggestions(query) }
    suggestions.forEach { zone ->
        Text(
            text = zone,
            style = MaterialTheme.typography.bodyMedium,
            color = GoldPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onPick(zone) }
                .padding(vertical = 6.dp, horizontal = 4.dp)
        )
    }
}

/** Per-location method; null keeps following the app-wide setting. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MethodPicker(
    selected: PrayerCalculationMethod?,
    appDefault: PrayerCalculationMethod,
    onSelect: (PrayerCalculationMethod?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val followSettingsLabel = "Same as Settings (${appDefault.displayName})"

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.displayName ?: followSettingsLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.calculation_method)) },
            supportingText = { selected?.let { Text(it.summary, color = TextSecondary) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = dialogTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(followSettingsLabel) },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            PrayerCalculationMethod.entries.forEach { method ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(method.displayName)
                            Text(method.summary, style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    onClick = {
                        onSelect(method)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Today's times for the coordinates being typed, so the user can compare them with
 * their reference timetable while tuning. Hidden until the coordinates are valid.
 */
@Composable
private fun TodayPreview(
    latitude: String,
    longitude: String,
    timezoneId: String,
    adjustments: List<String>,
    calculationMethod: PrayerCalculationMethod?,
    calculationSettings: PrayerCalculationSettings
) {
    val inputsValid = LocationValidator.validateLatitude(latitude) == null &&
        LocationValidator.validateLongitude(longitude) == null &&
        LocationValidator.validateTimezoneId(timezoneId) == null &&
        adjustments.all { LocationValidator.validateAdjustment(it) == null }
    if (!inputsValid) return

    val parsed = adjustments.map(LocationValidator::parseAdjustment)
    val previewLatitude = LocationValidator.parseCoordinate(latitude) ?: return
    val previewLongitude = LocationValidator.parseCoordinate(longitude) ?: return
    val location = SavedLocation(
        name = "Preview",
        latitude = previewLatitude,
        longitude = previewLongitude,
        timeZoneId = timezoneId.trim(),
        adjustments = PrayerTimeAdjustments(parsed[0], parsed[1], parsed[2], parsed[3], parsed[4]),
        calculationMethod = calculationMethod
    )
    val timetable = PrayerTimeCalculator.calculateTimetable(
        location,
        LocalDate.now(PrayerTimeCalculator.zoneIdFor(location)),
        calculationSettings.method,
        calculationSettings.madhab,
        calculationSettings.highLatitude
    )
    val formatter = DateTimeFormatter.ofPattern("HH:mm")

    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.today_here_method, timetable.calculationMethod.displayName),
        style = MaterialTheme.typography.titleSmall,
        color = GoldPrimary,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        timetable.items.forEach { item ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(item.type.displayName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(
                    text = item.time.format(formatter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    if (timetable.usedNearestLatitude) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.the_sun_doesn_t_rise_or) +
                "latitude where it does (${PrayerTimeCalculator.NEAREST_LATITUDE.toInt()}°).",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
fun DeleteConfirmationDialog(
    locationName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AppDialog(
        title = stringResource(R.string.delete_location),
        onDismiss = onDismiss,
        closeLabel = stringResource(R.string.cancel),
        titleColor = MaterialTheme.colorScheme.error,
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(stringResource(R.string.delete), fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Text(
            text = stringResource(R.string.confirm_remove_location, locationName),
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )
    }
}

@Composable
private fun dialogTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldPrimary,
    unfocusedBorderColor = NavyBorder,
    focusedLabelColor = GoldPrimary,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = GoldPrimary,
    errorBorderColor = MaterialTheme.colorScheme.error
)
