package com.healmo.app.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

class HealmoLocalTelemetryVault(context: Context) {
    private val vaultDir = File(context.filesDir, "healmo_vault").apply { mkdirs() }

    private val telemetryFile = File(vaultDir, "telemetry_sessions.json")
    private val injuriesFile = File(vaultDir, "injury_reports.json")
    private val gearCartFile = File(vaultDir, "gear_cart.json")
    private val permissionsFile = File(vaultDir, "sensor_permissions.json")

    private val lock = Any()

    fun saveTelemetrySession(record: LocalTelemetrySessionRecord): List<LocalTelemetrySessionRecord> = synchronized(lock) {
        val current = loadTelemetrySessionsInternal().toMutableList()
        val idx = current.indexOfFirst { it.clientLocalId == record.clientLocalId }
        if (idx >= 0) {
            current[idx] = record
        } else {
            current.add(0, record)
        }
        writeJson(telemetryFile, HealmoJson.encodeToString(ListSerializer(LocalTelemetrySessionRecord.serializer()), current))
        current
    }

    fun markTelemetrySynced(
        syncedSessions: List<TelemetrySessionDto>,
    ): List<LocalTelemetrySessionRecord> = synchronized(lock) {
        val byClientId = syncedSessions.associateBy { it.clientLocalId }
        val current = loadTelemetrySessionsInternal().toMutableList()
        for (i in current.indices) {
            val match = byClientId[current[i].clientLocalId]
            if (match != null) {
                current[i] = current[i].copy(
                    syncedToCloud = true,
                    remoteId = match.id,
                    session = match,
                )
            }
        }
        for (remote in syncedSessions) {
            if (remote.clientLocalId.isNotBlank() && current.none { it.clientLocalId == remote.clientLocalId }) {
                current.add(
                    0,
                    LocalTelemetrySessionRecord(
                        clientLocalId = remote.clientLocalId,
                        syncedToCloud = true,
                        remoteId = remote.id,
                        session = remote,
                    ),
                )
            }
        }
        writeJson(telemetryFile, HealmoJson.encodeToString(ListSerializer(LocalTelemetrySessionRecord.serializer()), current))
        current
    }

    fun mergeRemoteTelemetrySessions(remoteList: List<TelemetrySessionDto>): List<LocalTelemetrySessionRecord> = synchronized(lock) {
        val local = loadTelemetrySessionsInternal().toMutableList()
        val pendingOnly = local.filter { !it.syncedToCloud }
        val merged = mutableListOf<LocalTelemetrySessionRecord>()
        merged.addAll(pendingOnly)
        for (remote in remoteList) {
            val cid = remote.clientLocalId.ifBlank { "remote-${remote.id}" }
            if (merged.none { it.clientLocalId == cid }) {
                merged.add(
                    LocalTelemetrySessionRecord(
                        clientLocalId = cid,
                        syncedToCloud = true,
                        remoteId = remote.id,
                        session = remote,
                    ),
                )
            }
        }
        writeJson(telemetryFile, HealmoJson.encodeToString(ListSerializer(LocalTelemetrySessionRecord.serializer()), merged))
        merged
    }

    fun getTelemetrySessions(): List<LocalTelemetrySessionRecord> = synchronized(lock) {
        loadTelemetrySessionsInternal()
    }

    fun getPendingTelemetrySessions(): List<LocalTelemetrySessionRecord> = synchronized(lock) {
        loadTelemetrySessionsInternal().filter { !it.syncedToCloud }
    }

    fun saveInjuryReport(report: InjuryReportDto): List<InjuryReportDto> = synchronized(lock) {
        val current = loadInjuriesInternal().toMutableList()
        val idx = current.indexOfFirst {
            (report.id > 0 && it.id == report.id) ||
                (report.clientLocalId.isNotBlank() && it.clientLocalId == report.clientLocalId)
        }
        if (idx >= 0) {
            current[idx] = report
        } else {
            current.add(0, report)
        }
        writeJson(injuriesFile, HealmoJson.encodeToString(ListSerializer(InjuryReportDto.serializer()), current))
        current
    }

    fun mergeRemoteInjuries(remoteList: List<InjuryReportDto>): List<InjuryReportDto> = synchronized(lock) {
        writeJson(injuriesFile, HealmoJson.encodeToString(ListSerializer(InjuryReportDto.serializer()), remoteList))
        remoteList
    }

    fun getInjuryReports(): List<InjuryReportDto> = synchronized(lock) {
        loadInjuriesInternal()
    }

    fun saveGearCart(items: List<LocalGearCartItem>) = synchronized(lock) {
        writeJson(gearCartFile, HealmoJson.encodeToString(ListSerializer(LocalGearCartItem.serializer()), items))
    }

    fun getGearCart(): List<LocalGearCartItem> = synchronized(lock) {
        val raw = readJson(gearCartFile) ?: return emptyList()
        try {
            HealmoJson.decodeFromString(ListSerializer(LocalGearCartItem.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveSensorPermissions(snapshot: SensorPermissionsSnapshot) = synchronized(lock) {
        writeJson(permissionsFile, HealmoJson.encodeToString(SensorPermissionsSnapshot.serializer(), snapshot))
    }

    fun getSensorPermissions(): SensorPermissionsSnapshot = synchronized(lock) {
        val raw = readJson(permissionsFile) ?: return SensorPermissionsSnapshot()
        try {
            HealmoJson.decodeFromString(SensorPermissionsSnapshot.serializer(), raw)
        } catch (_: Throwable) {
            SensorPermissionsSnapshot()
        }
    }

    private fun loadTelemetrySessionsInternal(): List<LocalTelemetrySessionRecord> {
        val raw = readJson(telemetryFile) ?: return emptyList()
        return try {
            HealmoJson.decodeFromString(ListSerializer(LocalTelemetrySessionRecord.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun loadInjuriesInternal(): List<InjuryReportDto> {
        val raw = readJson(injuriesFile) ?: return emptyList()
        return try {
            HealmoJson.decodeFromString(ListSerializer(InjuryReportDto.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun readJson(file: File): String? {
        if (!file.exists()) return null
        return try {
            file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun writeJson(file: File, content: String) {
        try {
            val tmp = File(vaultDir, "${file.name}.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Throwable) {
        }
    }
}
