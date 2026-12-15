package com.example.prayeralarm.ui.locations

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.R
import com.example.prayeralarm.data.location.LookupResult
import com.example.prayeralarm.domain.model.SavedLocation
import com.example.prayeralarm.ui.components.GroupCard
import com.example.prayeralarm.ui.components.GroupLabel
import com.example.prayeralarm.ui.components.RowDivider
import com.example.prayeralarm.ui.components.ScreenColumn
import com.example.prayeralarm.ui.components.ScreenTitle
import com.example.prayeralarm.ui.components.SettingRow
import com.example.prayeralarm.ui.locations.components.AddEditLocationDialog
import com.example.prayeralarm.ui.locations.components.DeleteConfirmationDialog
import com.example.prayeralarm.ui.locations.components.LocationItemRow
import com.example.prayeralarm.ui.locations.components.PlaceFinder
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import com.example.prayeralarm.util.ValidationResult

/** Find a city at the top, pick a saved one below. */
@Composable
fun LocationsScreen(
    uiState: LocationsUiState,
    onBack: () -> Unit,
    onPlaceFound: (LookupResult) -> Unit,
    onSelectLocation: (SavedLocation) -> Unit,
    onOpenAddDialog: () -> Unit,
    onOpenEditDialog: (SavedLocation) -> Unit,
    onDismissDialog: () -> Unit,
    onSaveLocation: (LocationFormInput) -> ValidationResult,
    onRequestDelete: (SavedLocation) -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenColumn(modifier) {
        ScreenTitle(stringResource(R.string.locations), onBack = onBack)

        PlaceFinder(onPlaceFound = onPlaceFound)

        GroupLabel(stringResource(R.string.saved_locations))
        when {
            uiState.isLoading -> CircularProgressIndicator(
                color = GoldPrimary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            uiState.locations.isEmpty() -> Text(
                text = stringResource(R.string.no_locations_saved),
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            else -> GroupCard {
                uiState.locations.forEachIndexed { index, location ->
                    if (index > 0) RowDivider()
                    LocationItemRow(
                        location = location,
                        isSelected = location.id == uiState.activeLocation?.id,
                        onSelect = { onSelectLocation(location) },
                        onEdit = { onOpenEditDialog(location) },
                        onDelete = { onRequestDelete(location) }
                    )
                }
            }
        }

        GroupCard {
            SettingRow(title = stringResource(R.string.enter_coordinates), onClick = onOpenAddDialog)
        }
    }

    if (uiState.showAddEditDialog) {
        AddEditLocationDialog(
            initialLocation = uiState.editingLocation,
            calculationSettings = uiState.calculationSettings,
            onDismiss = onDismissDialog,
            onSave = onSaveLocation
        )
    }

    uiState.locationToDelete?.let {
        DeleteConfirmationDialog(
            locationName = it.name,
            onConfirm = onConfirmDelete,
            onDismiss = onCancelDelete
        )
    }
}
