package org.tidepool.sdk.repository

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.tidepool.sdk.BadRequestException
import org.tidepool.sdk.ValidationException
import org.tidepool.sdk.api.DataApi
import org.tidepool.sdk.di.provideDataApi
import org.tidepool.sdk.dto.ErrorDto
import org.tidepool.sdk.database.BasalAutomatedDataDao
import org.tidepool.sdk.database.BolusDataDao
import org.tidepool.sdk.database.CgmSettingsDataDao
import org.tidepool.sdk.database.ControllerSettingsDataDao
import org.tidepool.sdk.database.ContinuousGlucoseDataDao
import org.tidepool.sdk.database.DeviceEventDataDao
import org.tidepool.sdk.database.DosingDecisionDataDao
import org.tidepool.sdk.database.FoodDataDao
import org.tidepool.sdk.database.InsulinDataDao
import org.tidepool.sdk.database.ControllerStatusDataDao
import org.tidepool.sdk.database.PendingDataDeletionDao
import org.tidepool.sdk.database.PumpSettingsDataDao
import org.tidepool.sdk.database.PumpStatusDataDao
import org.tidepool.sdk.database.SmbgDataDao
import org.tidepool.sdk.database.AlertDataDao
import org.tidepool.sdk.database.entity.PendingDataDeletionEntity
import org.tidepool.sdk.database.entity.data.BaseDataEntity
import org.tidepool.sdk.database.entity.data.toEntity
import org.tidepool.sdk.dto.data.BasalAutomatedDataDto
import org.tidepool.sdk.dto.data.BaseDataDto
import org.tidepool.sdk.dto.data.BolusDataDto
import org.tidepool.sdk.dto.data.CgmSettingsDataDto
import org.tidepool.sdk.dto.data.ContinuousGlucoseDataDto
import org.tidepool.sdk.dto.data.ControllerSettingsDataDto
import org.tidepool.sdk.dto.data.ControllerStatusDataDto
import org.tidepool.sdk.dto.data.DataSelectorDto
import org.tidepool.sdk.dto.data.DeviceEventDataDto
import org.tidepool.sdk.dto.data.DosingDecisionDataDto
import org.tidepool.sdk.dto.data.FoodDataDto
import org.tidepool.sdk.dto.data.InsulinDataDto
import org.tidepool.sdk.dto.data.OriginDto
import org.tidepool.sdk.dto.data.PumpSettingsDataDto
import org.tidepool.sdk.dto.data.PumpStatusDataDto
import org.tidepool.sdk.dto.data.SmbgDataDto
import org.tidepool.sdk.dto.data.AlertDataDto
import org.tidepool.sdk.dto.data.toDomain
import org.tidepool.sdk.dto.data.toDto
import org.tidepool.sdk.mapList
import org.tidepool.sdk.model.data.BaseData
import org.tidepool.sdk.model.data.DataDeletion
import org.tidepool.sdk.model.data.DataType
import org.tidepool.sdk.model.data.DataSet
import org.tidepool.sdk.model.data.DataSource
import org.tidepool.sdk.model.data.NewDataSet
import org.tidepool.sdk.model.data.NewDataSource
import org.tidepool.sdk.runCatchingNetworkExceptions
import kotlin.time.Instant
import kotlin.collections.toTypedArray
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.tidepool.sdk.database.entity.data.toDto

class DataRepositoryImpl(
    private val environmentRepository: EnvironmentRepository,
    private val httpClient: HttpClient,
    private val basalAutomatedDataDao: BasalAutomatedDataDao,
    private val bolusDataDao: BolusDataDao,
    private val continuousGlucoseDataDao: ContinuousGlucoseDataDao,
    private val dosingDecisionDataDao: DosingDecisionDataDao,
    private val foodDataDao: FoodDataDao,
    private val insulinDataDao: InsulinDataDao,
    private val deviceEventDataDao: DeviceEventDataDao,
    private val cgmSettingsDataDao: CgmSettingsDataDao,
    private val controllerSettingsDataDao: ControllerSettingsDataDao,
    private val pumpSettingsDataDao: PumpSettingsDataDao,
    private val smbgDataDao: SmbgDataDao,
    private val alertDataDao: AlertDataDao,
    private val pumpStatusDataDao: PumpStatusDataDao,
    private val controllerStatusDataDao: ControllerStatusDataDao,
    private val pendingDataDeletionDao: PendingDataDeletionDao,
    private val keyValueStorage: KeyValueStorage,
) : DataRepository {

    // "_V2": ids cached under the old key were chosen as the account's lowest uploadId, from any
    // client and even deleted. A new key makes every install pick its data set again, once, by
    // client name.
    private val KEY_CACHED_DATA_SET_ID: String = "KEY_CACHED_DATA_SET_ID_V2"

    private val dataApi: DataApi
        get() = provideDataApi(environmentRepository.getKtorfit(httpClient))

    private var cachedDataSetId: String? = null
        get() = field ?: keyValueStorage.getString(KEY_CACHED_DATA_SET_ID)
            .also { field = it }
        set(value) {
            field = value
            keyValueStorage.putString(KEY_CACHED_DATA_SET_ID, value)
        }

    private val dataSetIdMutex: Mutex = Mutex()
    private var dataSetIdDeferred: CompletableDeferred<String>? = null

    override suspend fun awaitOrCreateCachedDataSetId(
        create: suspend () -> Result<String>,
    ): Result<String> {
        // Fast-path when already available
        cachedDataSetId?.let { return Result.success(it) }

        var isCreator = false
        val localDeferred: CompletableDeferred<String> = dataSetIdMutex.withLock {
            // Re-check after acquiring the lock
            cachedDataSetId?.let { return Result.success(it) }
            if (dataSetIdDeferred == null) {
                dataSetIdDeferred = CompletableDeferred()
                isCreator = true
            }
            dataSetIdDeferred!!
        }

        if (isCreator) {
            val result = create()
            dataSetIdMutex.withLock {
                if (result.isSuccess) {
                    val id = result.getOrThrow()
                    cachedDataSetId = id
                    dataSetIdDeferred?.complete(id)
                } else {
                    val throwable = result.exceptionOrNull()
                        ?: IllegalStateException("Unknown error creating dataset id")
                    dataSetIdDeferred?.completeExceptionally(throwable)
                }
                dataSetIdDeferred = null
            }
            return result
        }

        return try {
            Result.success(localDeferred.await())
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    override suspend fun getDataForUser(
        userId: String,
        uploadId: String?,
        deviceId: String?,
        types: List<DataType>?,
        startDate: Instant?,
        endDate: Instant?,
        latest: Boolean?,
        dexcom: Boolean?,
        carelink: Boolean?,
        medtronic: Boolean?,
        sessionToken: String,
    ): Result<List<BaseData>> = runCatchingNetworkExceptions {
        val typesParam = types
            ?.map { it.toDto() }
            ?.toTypedArray()
            ?.let { DataApi.CommaSeparatedArray(*it) }

        dataApi.getDataForUser(
            sessionToken = sessionToken,
            userId = userId,
            uploadId = uploadId,
            deviceId = deviceId,
            types = typesParam,
            startDate = startDate.toString(),
            endDate = endDate.toString(),
            latest = latest,
            dexcom = dexcom,
            carelink = carelink,
            medtronic = medtronic
        )
    }.mapList { it.toDomain() }

    // Data Sets operations
    override suspend fun getUserDataSets(
        userId: String,
        sessionToken: String,
        page: Int?,
        size: Int?,
        clientName: String?,
        deleted: Boolean?,
    ) = runCatchingNetworkExceptions {
        dataApi.getUserDataSets(
            sessionToken = sessionToken,
            userId = userId,
            page = page,
            size = size,
            clientName = clientName,
            deleted = deleted,
        )
    }.mapList { it.toDomain() }

    override suspend fun createDataSet(
        userId: String,
        newDataSet: NewDataSet,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.createDataSet(
            sessionToken = sessionToken,
            userId = userId,
            newDataSet = newDataSet.toDto(),
        )
    }.map { it.toDomain() }

    override suspend fun getDataSet(
        dataSetId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.getDataSet(sessionToken, dataSetId)
    }.map { it.toDomain() }

    override suspend fun updateDataSet(
        dataSetId: String,
        dataSet: DataSet,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.updateDataSet(
            sessionToken = sessionToken,
            dataSetId = dataSetId,
            dataSet = dataSet.toDto(),
        )
    }.map { it.toDomain() }

    override suspend fun deleteDataSet(
        dataSetId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.deleteDataSet(sessionToken, dataSetId)
    }

    override suspend fun uploadDataToDataSet(
        data: List<BaseData>,
    ): Result<List<BaseData>> {
        Logger.d(javaClass.simpleName) {
            "uploadDataToDataSet(): ${data.map { it.javaClass.simpleName }}"
        }
        val dtos = data.map { it.toDto() }
        if (data.isNotEmpty() && dtos.isEmpty()) {
            return Result.failure(Throwable("Mapping data to DTO failed"))
        }
        dtos.cache()
        return Result.success(data)
    }

    override suspend fun deleteDataSetData(
        dataSetId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.deleteDataSetData(sessionToken, dataSetId)
    }

    // Legacy datasets operations
    override suspend fun getUserDataSetsLegacy(
        userId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.getUserDataSetsLegacy(sessionToken, userId)
    }.mapList { it.toDomain() }

    override suspend fun createDataSetLegacy(
        userId: String,
        newDataSet: NewDataSet,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.createDataSetLegacy(
            sessionToken = sessionToken,
            userId = userId,
            newDataSet = newDataSet.toDto(),
        )
    }.map { it.toDomain() }

    override suspend fun getDataSetLegacy(
        dataSetId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.getDataSetLegacy(sessionToken, dataSetId)
    }.map { it.toDomain() }

    override suspend fun updateDataSetLegacy(
        dataSetId: String,
        dataSet: DataSet,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.updateDataSetLegacy(
            sessionToken = sessionToken,
            dataSetId = dataSetId,
            dataSet = dataSet.toDto(),
        )
    }.map { it.toDomain() }

    override suspend fun deleteDataSetLegacy(
        dataSetId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.deleteDataSetLegacy(sessionToken, dataSetId)
    }

    override suspend fun uploadDataToDataSetLegacy(
        dataSetId: String,
        data: List<BaseData>,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.uploadDataToDataSetLegacy(
            sessionToken = sessionToken,
            dataSetId = dataSetId,
            data = data.map { it.toDto() }
        )
    }.mapList { it.toDomain() }

    // Data Sources operations
    override suspend fun getUserDataSources(
        userId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.getUserDataSources(sessionToken, userId)
    }.mapList { it.toDomain() }

    override suspend fun createDataSource(
        userId: String,
        newDataSource: NewDataSource,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.createDataSource(
            sessionToken = sessionToken,
            userId = userId,
            newDataSource = newDataSource.toDto()
        )
    }.map { it.toDomain() }

    override suspend fun deleteAllDataSources(
        userId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.deleteAllDataSources(sessionToken, userId)
    }

    override suspend fun getDataSource(
        dataSourceId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.getDataSource(sessionToken, dataSourceId)
    }.map { it.toDomain() }

    override suspend fun updateDataSource(
        dataSourceId: String,
        dataSource: DataSource,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.updateDataSource(
            sessionToken = sessionToken,
            dataSourceId = dataSourceId,
            dataSource = dataSource.toDto()
        )
    }.map { it.toDomain() }

    override suspend fun deleteDataSource(
        dataSourceId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.deleteDataSource(sessionToken, dataSourceId)
    }

    // Additional data operations
    override suspend fun deleteAllUserData(
        userId: String,
        sessionToken: String,
    ) = runCatchingNetworkExceptions {
        dataApi.deleteAllUserData(sessionToken, userId)
    }

    override suspend fun uploadCachedData(
        sessionToken: String,
        dataSetId: String,
    ): Result<Boolean> {
        // One request per data type, as iOS TidepoolService does: each request stays near iOS's
        // ~1 MB target, and a type the server rejects or that times out can't hold back the
        // others. It's retried on the next call, like iOS retries a failed type.
        suspend fun <T : BaseDataEntity> upload(
            type: String,
            limit: Int,
            getAll: suspend (Int) -> List<T>,
            delete: suspend (List<T>) -> Unit,
            isDeleted: (T) -> Boolean = { false },
        ) = uploadBatch(sessionToken, dataSetId, type, limit, getAll, delete, isDeleted)

        // A copy waiting with an origin whose deletion is queued is out of date: it was queued
        // after the deletion, or left behind when the process died while queueing it. Sent in a
        // pass where its upload fails but the deletion goes through, it would come back next pass
        // with nothing left to remove it.
        val deletedOrigins = pendingDataDeletionDao.getAllOriginIds().toSet()
        fun hasDeletedOrigin(origin: String?) = origin.originIdOrNull()?.let(deletedOrigins::contains) ?: false

        val results = listOfNotNull(
            upload(
                "basal",
                UPLOAD_BATCH_LIMIT,
                basalAutomatedDataDao::getAll,
                basalAutomatedDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "bolus",
                UPLOAD_BATCH_LIMIT,
                bolusDataDao::getAll,
                bolusDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "cbg",
                UPLOAD_BATCH_LIMIT,
                continuousGlucoseDataDao::getAll,
                continuousGlucoseDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "dosingDecision",
                DOSING_DECISION_UPLOAD_BATCH_LIMIT,
                dosingDecisionDataDao::getAll,
                dosingDecisionDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "food",
                UPLOAD_BATCH_LIMIT,
                foodDataDao::getAll,
                foodDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "insulin",
                UPLOAD_BATCH_LIMIT,
                insulinDataDao::getAll,
                insulinDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "smbg",
                UPLOAD_BATCH_LIMIT,
                smbgDataDao::getAll,
                smbgDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "alert",
                UPLOAD_BATCH_LIMIT,
                alertDataDao::getAll,
                alertDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "pumpStatus",
                UPLOAD_BATCH_LIMIT,
                pumpStatusDataDao::getAll,
                pumpStatusDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "controllerStatus",
                UPLOAD_BATCH_LIMIT,
                controllerStatusDataDao::getAll,
                controllerStatusDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "deviceEvent",
                UPLOAD_BATCH_LIMIT,
                deviceEventDataDao::getAll,
                deviceEventDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "cgmSettings",
                UPLOAD_BATCH_LIMIT,
                cgmSettingsDataDao::getAll,
                cgmSettingsDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "controllerSettings",
                UPLOAD_BATCH_LIMIT,
                controllerSettingsDataDao::getAll,
                controllerSettingsDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            upload(
                "pumpSettings",
                UPLOAD_BATCH_LIMIT,
                pumpSettingsDataDao::getAll,
                pumpSettingsDataDao::delete,
                isDeleted = { hasDeletedOrigin(it.origin) },
            ),
            // After the uploads, so a deletion and a newer upload of the same origin land in order.
            uploadDeletions(sessionToken, dataSetId),
        )
        val (uploaded, failed) = results.partition { it.isSuccess }

        // Only a pass where nothing got through is a failure, so a caller still retries when the
        // network is down, but one stuck type doesn't stop the rest from draining.
        return if (uploaded.isEmpty() && failed.isNotEmpty()) {
            failed.first()
        } else {
            Result.success(uploaded.any { it.getOrThrow() })
        }
    }

    /**
     * Uploads up to [limit] of one table's oldest rows in their own request and deletes them once
     * the server accepts them. Rows [isDeleted] marks are dropped without being sent. Returns null
     * when the table is empty, otherwise whether the batch came back full (more rows may be
     * waiting behind it).
     *
     * A 400/422 that names specific rows by pointer (see [rejectedBatchIndices]) drops exactly
     * those rows and leaves the rest of the batch cached; this is a deliberate Android divergence
     * from iOS's `TidepoolService`, which retries a rejected batch as a whole, forever. Without
     * it, a single permanently invalid datum (e.g. an out-of-range value) would sit at the front
     * of `time ASC, rowid ASC` order and block every row behind it from ever uploading.
     */
    private suspend fun <T : BaseDataEntity> uploadBatch(
        sessionToken: String,
        dataSetId: String,
        type: String,
        limit: Int,
        getAll: suspend (Int) -> List<T>,
        delete: suspend (List<T>) -> Unit,
        isDeleted: (T) -> Boolean,
    ): Result<Boolean>? {
        val batch = getAll(limit)
        if (batch.isEmpty()) return null

        val (deleted, rows) = batch.partition(isDeleted)
        if (deleted.isNotEmpty()) {
            Logger.v(javaClass.simpleName) { "Dropping ${deleted.size} $type entities deleted since they were queued" }
            delete(deleted)
        }
        if (rows.isEmpty()) return Result.success(batch.size == limit)

        Logger.v(javaClass.simpleName) { "Uploading ${rows.size} $type entities" }
        return runCatchingNetworkExceptions {
            dataApi.uploadDataToDataSet(
                sessionToken = sessionToken,
                dataSetId = dataSetId,
                data = rows.map { it.toDto() },
            )
        }.fold(
            onSuccess = {
                // One list delete per table: Room runs it as a single transaction instead of one
                // per row, which matters with up to 1000 rows per batch.
                delete(rows)
                Result.success(batch.size == limit)
            },
            onFailure = { ex ->
                val rejectedRows = ex.rejectedBatchIndices()?.mapNotNull(rows::getOrNull)
                if (rejectedRows.isNullOrEmpty()) {
                    Logger.e(javaClass.simpleName, ex) {
                        "Uploading $type failed, it stays cached for the next attempt"
                    }
                    Result.failure(ex)
                } else {
                    // Dropping just the row(s) the platform pointed at, rather than leaving the
                    // whole batch cached, is a deliberate Android divergence: iOS's
                    // TidepoolService retries a rejected batch as a whole, forever, so a single
                    // permanently invalid datum would otherwise block every row behind it (ones
                    // ahead of it in `time ASC, rowid ASC` order) from ever uploading.
                    Logger.w(javaClass.simpleName, ex) {
                        "Dropping ${rejectedRows.size} $type entities the platform rejected as invalid; " +
                            "the rest of the batch stays cached for the next attempt"
                    }
                    delete(rejectedRows)
                    Result.success(false)
                }
            },
        )
    }

    /**
     * Indices into the batch just sent that the platform rejected by pointer (e.g. `/3/value` ->
     * index 3), parsed from a 400 or 422 response body. Null when this isn't a 400/422, the body
     * can't be parsed, or it has no pointers - the caller keeps today's behaviour (leave the
     * whole batch cached) in that case.
     */
    private fun Throwable.rejectedBatchIndices(): Set<Int>? {
        if (this !is BadRequestException && this !is ValidationException) return null
        val body = message?.let(::responseBodyFromExceptionMessage) ?: return null
        val errors = runCatching {
            REJECTED_BATCH_JSON.decodeFromString<RejectedBatchErrorsDto>(body)
        }.getOrNull()?.errors ?: return null
        return errors.mapNotNull { it.source?.pointer?.let(::batchIndexFromPointer) }
            .toSet()
            .takeIf { it.isNotEmpty() }
    }

    /**
     * Sends up to [UPLOAD_BATCH_LIMIT] queued deletions in one request and drops them once the
     * server accepts them. Returns null when none are queued, otherwise whether the batch was full.
     */
    private suspend fun uploadDeletions(sessionToken: String, dataSetId: String): Result<Boolean>? {
        val rows = pendingDataDeletionDao.getAll(UPLOAD_BATCH_LIMIT)
        if (rows.isEmpty()) return null

        Logger.v(javaClass.simpleName) { "Deleting ${rows.size} data by origin" }
        return runCatchingNetworkExceptions {
            dataApi.deleteDataSetDataBySelectors(
                sessionToken = sessionToken,
                dataSetId = dataSetId,
                selectors = rows.map { DataSelectorDto(origin = DataSelectorDto.OriginDto(id = it.originId)) },
            )
        }.map {
            pendingDataDeletionDao.delete(rows)
            rows.size == UPLOAD_BATCH_LIMIT
        }.onFailure {
            Logger.e(javaClass.simpleName, it) { "Deleting data failed, it stays queued for the next attempt" }
        }
    }

    /** The id of an outbox row's stored origin, or null when it has none or can't be read. */
    private fun String?.originIdOrNull(): String? = this?.let {
        runCatching { Json.decodeFromString<OriginDto>(it).id }.getOrNull()
    }

    override suspend fun cacheDataDeletions(deletions: List<DataDeletion>) {
        // The server rejects the whole request for one origin id it can't select by, which would
        // keep every queued deletion from ever going out.
        val (valid, invalid) = deletions.partition { it.originId.length in 1..ORIGIN_ID_LENGTH_MAXIMUM }
        if (invalid.isNotEmpty()) {
            Logger.e(javaClass.simpleName) { "Dropping ${invalid.size} deletions with an invalid origin id" }
        }
        // Queued first: if the process dies before the copies below are dropped, one still goes out
        // ahead of its deletion instead of the deletion being lost.
        pendingDataDeletionDao.insert(valid.map { PendingDataDeletionEntity(originId = it.originId) })
        valid.forEach { deletion ->
            // A copy still waiting in the outbox would otherwise go out after its deletion.
            basalAutomatedDataDao.getById(deletion.id)?.let { basalAutomatedDataDao.delete(it) }
            bolusDataDao.getById(deletion.id)?.let { bolusDataDao.delete(it) }
            continuousGlucoseDataDao.getById(deletion.id)?.let { continuousGlucoseDataDao.delete(it) }
            dosingDecisionDataDao.getById(deletion.id)?.let { dosingDecisionDataDao.delete(it) }
            foodDataDao.getById(deletion.id)?.let { foodDataDao.delete(it) }
            insulinDataDao.getById(deletion.id)?.let { insulinDataDao.delete(it) }
            smbgDataDao.getById(deletion.id)?.let { smbgDataDao.delete(it) }
            alertDataDao.getById(deletion.id)?.let { alertDataDao.delete(it) }
            pumpStatusDataDao.getById(deletion.id)?.let { pumpStatusDataDao.delete(it) }
            controllerStatusDataDao.getById(deletion.id)?.let { controllerStatusDataDao.delete(it) }
            deviceEventDataDao.getById(deletion.id)?.let { deviceEventDataDao.delete(it) }
        }
    }

    override fun clearCachedDataSetId() {
        cachedDataSetId = null
    }

    override suspend fun hasCachedData(): Boolean =
        basalAutomatedDataDao.getAll(1).isNotEmpty() ||
            bolusDataDao.getAll(1).isNotEmpty() ||
            continuousGlucoseDataDao.getAll(1).isNotEmpty() ||
            dosingDecisionDataDao.getAll(1).isNotEmpty() ||
            foodDataDao.getAll(1).isNotEmpty() ||
            insulinDataDao.getAll(1).isNotEmpty() ||
            smbgDataDao.getAll(1).isNotEmpty() ||
            alertDataDao.getAll(1).isNotEmpty() ||
            pumpStatusDataDao.getAll(1).isNotEmpty() ||
            controllerStatusDataDao.getAll(1).isNotEmpty() ||
            deviceEventDataDao.getAll(1).isNotEmpty() ||
            cgmSettingsDataDao.getAll(1).isNotEmpty() ||
            controllerSettingsDataDao.getAll(1).isNotEmpty() ||
            pumpSettingsDataDao.getAll(1).isNotEmpty() ||
            pendingDataDeletionDao.getAll(1).isNotEmpty()

    override suspend fun clearCachedData(): Result<Unit> = try {
        basalAutomatedDataDao.deleteAll()
        bolusDataDao.deleteAll()
        continuousGlucoseDataDao.deleteAll()
        dosingDecisionDataDao.deleteAll()
        foodDataDao.deleteAll()
        insulinDataDao.deleteAll()
        deviceEventDataDao.deleteAll()
        cgmSettingsDataDao.deleteAll()
        controllerSettingsDataDao.deleteAll()
        pumpSettingsDataDao.deleteAll()
        smbgDataDao.deleteAll()
        alertDataDao.deleteAll()
        pumpStatusDataDao.deleteAll()
        controllerStatusDataDao.deleteAll()
        pendingDataDeletionDao.deleteAll()
        clearCachedDataSetId()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun Result<List<BaseDataDto>>.cacheOnFailure(
        toUpload: List<BaseDataDto>,
    ) = fold(
        onSuccess = { Result.success(it) },
        onFailure = { ex ->
            toUpload.cache()
            Result.failure(ex)
        },
    )

    private suspend fun List<BaseDataDto>.cache() = forEach { dto ->
        when (dto) {
            is BasalAutomatedDataDto -> basalAutomatedDataDao.insert(dto.toEntity())
            is BolusDataDto -> bolusDataDao.insert(dto.toEntity())
            is ContinuousGlucoseDataDto -> continuousGlucoseDataDao.insert(dto.toEntity())
            is DosingDecisionDataDto -> dosingDecisionDataDao.insert(dto.toEntity())
            is FoodDataDto -> foodDataDao.insert(dto.toEntity())
            is InsulinDataDto -> insulinDataDao.insert(dto.toEntity())
            is DeviceEventDataDto -> deviceEventDataDao.insert(dto.toEntity())
            is CgmSettingsDataDto -> cgmSettingsDataDao.insert(dto.toEntity())
            is ControllerSettingsDataDto -> controllerSettingsDataDao.insert(dto.toEntity())
            is PumpSettingsDataDto -> pumpSettingsDataDao.insert(dto.toEntity())
            is SmbgDataDto -> smbgDataDao.insert(dto.toEntity())
            is AlertDataDto -> alertDataDao.insert(dto.toEntity())
            is PumpStatusDataDto -> pumpStatusDataDao.insert(dto.toEntity())
            is ControllerStatusDataDto -> controllerStatusDataDao.insert(dto.toEntity())
            else -> Logger.w(javaClass.simpleName) { "Unknown data type: ${dto::class.simpleName}" }
        }
    }

    companion object {
        // Per-request limits from iOS TidepoolService (glucoseDataLimit / doseDataLimit 1000,
        // dosingDecisionDataLimit 50, aiming at ~1 MB each). One difference: iOS caps doses at 1000
        // across all dose kinds, while basal, bolus and insulin each get their own request here.
        private const val UPLOAD_BATCH_LIMIT = 1000
        private const val DOSING_DECISION_UPLOAD_BATCH_LIMIT = 50

        // The platform's origin.IDLengthMaximum.
        private const val ORIGIN_ID_LENGTH_MAXIMUM = 100
    }
}

/** A 400/422 error body's `errors`, read leniently since the full shape isn't guaranteed. */
@Serializable
private data class RejectedBatchErrorsDto(
    @SerialName("errors")
    val errors: List<ErrorDto> = emptyList(),
)

private val REJECTED_BATCH_JSON = Json { ignoreUnknownKeys = true }

/**
 * The response body a ktor [io.ktor.client.plugins.ResponseException] (and its subclasses)
 * embed in their message as `Text: "<body>"` - the only place it's exposed, since
 * `cachedResponseText` isn't a public property. Null when the message doesn't have that marker.
 */
private fun responseBodyFromExceptionMessage(message: String): String? {
    val marker = "Text: \""
    val bodyStart = message.indexOf(marker).takeIf { it != -1 }?.plus(marker.length) ?: return null
    val bodyEnd = message.lastIndexOf('"')
    return message.substring(bodyStart, bodyEnd).takeIf { bodyEnd > bodyStart }
}

/** `/3/value` -> `3`: the batch index a JSON pointer's first segment names, if it's a number. */
private fun batchIndexFromPointer(pointer: String): Int? =
    Regex("^/(\\d+)").find(pointer)?.groupValues?.get(1)?.toIntOrNull()