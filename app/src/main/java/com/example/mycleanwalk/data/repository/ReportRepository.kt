package com.example.mycleanwalk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.model.WasteReport
import com.example.mycleanwalk.data.utils.GeohashUtils
import java.util.UUID

class ReportRepository private constructor() {

    private val reportsList = mutableListOf<WasteReport>()
    private val _reportsLiveData = MutableLiveData<List<WasteReport>>()
    val reportsLiveData: LiveData<List<WasteReport>> = _reportsLiveData

    init {
        // Sample Contaminated Zone Reports in CDMX
        val sample1 = WasteReport(
            id = "report_1",
            authorId = "user_valeria",
            authorName = "Valeria Gómez",
            title = "Residuos plásticos en Canal de Miramontes",
            description = "Acumulación severa de botellas de PET y bolsas cerca del puente peatonal.",
            locationName = "Canal de Miramontes, Coyoacán, CDMX",
            latitude = 19.3245,
            longitude = -99.1389,
            geohash = GeohashUtils.encode(19.3245, -99.1389),
            wasteType = "Plástico",
            severity = "Grave",
            status = "PENDING"
        )

        val sample2 = WasteReport(
            id = "report_2",
            authorId = "user_carlos",
            authorName = "Carlos Mendoza",
            title = "Escombros y plásticos cerca del Mercado Jamaica",
            description = "Desechos de huacales y empaques en la banqueta lateral.",
            locationName = "Mercado Jamaica, Venustiano Carranza, CDMX",
            latitude = 19.4082,
            longitude = -99.1224,
            geohash = GeohashUtils.encode(19.4082, -99.1224),
            wasteType = "Mixto",
            severity = "Moderado",
            status = "PENDING"
        )

        reportsList.addAll(listOf(sample1, sample2))
        _reportsLiveData.value = reportsList.toList()
    }

    fun getReports(): List<WasteReport> = reportsList.toList()

    fun createReport(
        title: String,
        description: String,
        locationName: String,
        wasteType: String,
        severity: String,
        latitude: Double = 19.4326,
        longitude: Double = -99.1332,
        currentUser: User
    ): Resource<WasteReport> {
        if (title.isBlank() || description.isBlank() || locationName.isBlank()) {
            return Resource.Error("Por favor completa los campos obligatorios del reporte.")
        }

        val newReport = WasteReport(
            id = UUID.randomUUID().toString(),
            authorId = currentUser.id,
            authorName = currentUser.name,
            title = title.trim(),
            description = description.trim(),
            locationName = locationName.trim(),
            latitude = latitude,
            longitude = longitude,
            geohash = GeohashUtils.encode(latitude, longitude),
            wasteType = wasteType,
            severity = severity,
            status = "PENDING"
        )

        reportsList.add(0, newReport)
        _reportsLiveData.value = reportsList.toList()
        return Resource.Success(newReport)
    }

    companion object {
        @Volatile
        private var INSTANCE: ReportRepository? = null

        fun getInstance(): ReportRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ReportRepository().also { INSTANCE = it }
            }
        }
    }
}
