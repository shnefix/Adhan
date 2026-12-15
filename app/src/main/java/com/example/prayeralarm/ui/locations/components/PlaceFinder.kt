package com.example.prayeralarm.ui.locations.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.prayeralarm.R
import com.example.prayeralarm.data.location.LocationLookup
import com.example.prayeralarm.data.location.LookupResult
import com.example.prayeralarm.ui.components.GroupCard
import com.example.prayeralarm.ui.components.RowDivider
import com.example.prayeralarm.ui.components.SettingRow
import com.example.prayeralarm.ui.theme.GoldPrimary
import com.example.prayeralarm.ui.theme.NavyBorder
import com.example.prayeralarm.ui.theme.NavyInset
import com.example.prayeralarm.ui.theme.TextPrimary
import com.example.prayeralarm.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/** City search and "use my location". The place tapped or found goes to [onPlaceFound]. */
@Composable
fun PlaceFinder(onPlaceFound: (LookupResult) -> Unit) {
    val context = LocalContext.current
    val lookup = remember { LocationLookup(context) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<LookupResult>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }

    fun locate() {
        busy = true
        status = null
        scope.launch {
            val found = lookup.currentLocation()
            busy = false
            if (found != null) onPlaceFound(found) else status = R.string.position_not_found
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) locate() else status = R.string.location_permission_denied
    }

    fun search() {
        if (query.isBlank() || busy) return
        focusManager.clearFocus()
        busy = true
        status = null
        results = emptyList()
        scope.launch {
            results = lookup.search(query)
            busy = false
            if (results.isEmpty()) status = R.string.no_places_found
        }
    }

    if (lookup.canGeocode) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_a_city), color = TextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() }),
            trailingIcon = {
                IconButton(onClick = ::search) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = stringResource(R.string.search),
                        tint = GoldPrimary
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldPrimary,
                unfocusedBorderColor = NavyBorder,
                focusedContainerColor = NavyInset,
                unfocusedContainerColor = NavyInset,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = GoldPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (results.isNotEmpty()) {
        GroupCard {
            results.forEachIndexed { index, result ->
                if (index > 0) RowDivider()
                SettingRow(
                    title = result.name,
                    // Tells places with the same name apart.
                    subtitle = "%.2f°, %.2f° • %s".format(result.latitude, result.longitude, result.timeZoneId),
                    onClick = {
                        focusManager.clearFocus()
                        results = emptyList()
                        query = ""
                        onPlaceFound(result)
                    }
                )
            }
        }
    }

    GroupCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !busy, role = Role.Button) {
                    if (lookup.hasLocationPermission()) locate()
                    else permissionLauncher.launch(LocationLookup.LOCATION_PERMISSIONS)
                }
                .heightIn(min = 56.dp)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(color = GoldPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(Icons.Default.MyLocation, null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
            }
            Text(
                text = stringResource(R.string.use_my_current_location),
                style = MaterialTheme.typography.titleMedium,
                color = GoldPrimary
            )
        }
    }

    status?.let {
        Text(
            text = stringResource(it),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
