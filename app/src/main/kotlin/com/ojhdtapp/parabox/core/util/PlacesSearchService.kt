package com.ojhdtapp.parabox.core.util

import android.content.Context
import android.location.Geocoder
import android.os.Build
import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class PlaceCandidate(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String,
    val directLatLng: LatLng? = null,
)

data class ResolvedPlaceDetail(
    val name: String,
    val address: String,
    val latLng: LatLng,
)

@Singleton
class PlacesSearchService @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    @Volatile
    private var placesClient: PlacesClient? = null

    private fun getOrInitPlacesClient(): PlacesClient? {
        placesClient?.let { return it }
        val apiKey = MapExternalLauncher.readMapsApiKey(context) ?: return null
        return synchronized(this) {
            placesClient ?: runCatching {
                if (!Places.isInitialized()) {
                    Places.initializeWithNewPlacesApiEnabled(context.applicationContext, apiKey)
                }
                Places.createClient(context.applicationContext).also { placesClient = it }
            }.onFailure {
                Log.w(TAG, "Failed to initialize Google Places SDK: ${it.message}")
            }.getOrNull()
        }
    }

    fun newSessionToken(): AutocompleteSessionToken = AutocompleteSessionToken.newInstance()

    suspend fun searchPlaces(
        query: String,
        biasCenter: LatLng?,
        sessionToken: AutocompleteSessionToken,
    ): List<PlaceCandidate> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val client = getOrInitPlacesClient()
        if (client != null) {
            val placesResult = runCatching {
                fetchAutocompletePredictions(client, trimmed, biasCenter, sessionToken)
            }.onFailure {
                Log.w(TAG, "Places autocomplete failed, falling back to Geocoder: ${it.message}")
            }.getOrNull()
            if (!placesResult.isNullOrEmpty()) {
                return placesResult
            }
        }
        return geocodeSearchFallback(trimmed)
    }

    suspend fun resolveCandidate(
        candidate: PlaceCandidate,
        sessionToken: AutocompleteSessionToken,
    ): ResolvedPlaceDetail? {
        candidate.directLatLng?.let { latLng ->
            return ResolvedPlaceDetail(
                name = candidate.primaryText,
                address = candidate.secondaryText.ifBlank { candidate.primaryText },
                latLng = latLng,
            )
        }
        val client = getOrInitPlacesClient() ?: return null
        return runCatching {
            suspendCancellableCoroutine<ResolvedPlaceDetail?> { cont ->
                val fields = listOf(
                    Place.Field.DISPLAY_NAME,
                    Place.Field.FORMATTED_ADDRESS,
                    Place.Field.LOCATION,
                )
                val request = FetchPlaceRequest.builder(candidate.placeId, fields)
                    .setSessionToken(sessionToken)
                    .build()
                client.fetchPlace(request)
                    .addOnSuccessListener { response ->
                        val place = response.place
                        val loc = place.location
                        if (loc != null) {
                            cont.resume(
                                ResolvedPlaceDetail(
                                    name = place.displayName?.takeIf { it.isNotBlank() } ?: candidate.primaryText,
                                    address = place.formattedAddress?.takeIf { it.isNotBlank() }
                                        ?: candidate.secondaryText,
                                    latLng = loc,
                                )
                            )
                        } else {
                            cont.resume(null)
                        }
                    }
                    .addOnFailureListener { err ->
                        Log.w(TAG, "Places fetchPlace failed: ${err.message}")
                        cont.resume(null)
                    }
            }
        }.getOrNull()
    }

    private suspend fun fetchAutocompletePredictions(
        client: PlacesClient,
        query: String,
        biasCenter: LatLng?,
        sessionToken: AutocompleteSessionToken,
    ): List<PlaceCandidate> = suspendCancellableCoroutine { cont ->
        val builder = FindAutocompletePredictionsRequest.builder()
            .setSessionToken(sessionToken)
            .setQuery(query)
        if (biasCenter != null && (biasCenter.latitude != 0.0 || biasCenter.longitude != 0.0)) {
            builder.setLocationBias(CircularBounds.newInstance(biasCenter, 30_000.0))
        }
        client.findAutocompletePredictions(builder.build())
            .addOnSuccessListener { response ->
                val list = response.autocompletePredictions.take(8).map { pred ->
                    PlaceCandidate(
                        placeId = pred.placeId,
                        primaryText = pred.getPrimaryText(null).toString(),
                        secondaryText = pred.getSecondaryText(null).toString(),
                    )
                }
                cont.resume(list)
            }
            .addOnFailureListener { err ->
                Log.w(TAG, "Places findAutocompletePredictions failed: ${err.message}")
                cont.resume(emptyList())
            }
    }

    @Suppress("DEPRECATION")
    private suspend fun geocodeSearchFallback(query: String): List<PlaceCandidate> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext emptyList()
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 6) { results ->
                        cont.resume(results)
                    }
                }
            } else {
                geocoder.getFromLocationName(query, 6).orEmpty()
            }
            addresses.mapIndexed { idx, addr ->
                val primary = addr.featureName?.takeIf { it.isNotBlank() }
                    ?: addr.getAddressLine(0)?.takeIf { it.isNotBlank() }
                    ?: query
                val secondary = addr.getAddressLine(0)?.takeIf { it.isNotBlank() }
                    ?: listOfNotNull(addr.locality, addr.adminArea, addr.countryName)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                PlaceCandidate(
                    placeId = "geocoder_$idx",
                    primaryText = primary,
                    secondaryText = secondary,
                    directLatLng = LatLng(addr.latitude, addr.longitude),
                )
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val TAG = "PlacesSearchService"
    }
}
