package org.tidepool.sdk.di

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.ClassDiscriminatorMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tidepool.sdk.Environment
import org.tidepool.sdk.api.AlertApi
import org.tidepool.sdk.api.AuthorizationApi
import org.tidepool.sdk.api.BlobApi
import org.tidepool.sdk.api.ClinicApi
import org.tidepool.sdk.api.ConfirmationApi
import org.tidepool.sdk.api.DataApi
import org.tidepool.sdk.api.GeneralApi
import org.tidepool.sdk.api.MessageApi
import org.tidepool.sdk.api.MetadataApi
import org.tidepool.sdk.api.MetricsApi
import org.tidepool.sdk.api.PrescriptionApi
import org.tidepool.sdk.api.SummaryApi
import org.tidepool.sdk.api.TaskApi
import org.tidepool.sdk.api.UserApi
import org.tidepool.sdk.database.BasalAutomatedDataDao
import org.tidepool.sdk.database.BolusDataDao
import org.tidepool.sdk.database.CgmSettingsDataDao
import org.tidepool.sdk.database.ControllerSettingsDataDao
import org.tidepool.sdk.database.ControllerStatusDataDao
import org.tidepool.sdk.database.ContinuousGlucoseDataDao
import org.tidepool.sdk.database.DeviceEventDataDao
import org.tidepool.sdk.database.DosingDecisionDataDao
import org.tidepool.sdk.database.FoodDataDao
import org.tidepool.sdk.database.InsulinDataDao
import org.tidepool.sdk.database.LoopKitDatabase
import org.tidepool.sdk.database.PendingDataDeletionDao
import org.tidepool.sdk.database.PumpSettingsDataDao
import org.tidepool.sdk.database.PumpStatusDataDao
import org.tidepool.sdk.database.SmbgDataDao
import org.tidepool.sdk.database.AlertDataDao
import org.tidepool.sdk.deserialization.InstantSerializer
import org.tidepool.sdk.deserialization.TimeZoneSerializer
import org.tidepool.sdk.dto.data.BasalAutomatedDataDto
import org.tidepool.sdk.dto.data.BaseDataDto
import org.tidepool.sdk.dto.data.BolusDataDto
import org.tidepool.sdk.dto.data.CgmSettingsDataDto
import org.tidepool.sdk.dto.data.ContinuousGlucoseDataDto
import org.tidepool.sdk.dto.data.ControllerSettingsDataDto
import org.tidepool.sdk.dto.data.ControllerStatusDataDto
import org.tidepool.sdk.dto.data.DeviceEventDataDto
import org.tidepool.sdk.dto.data.DosingDecisionDataDto
import org.tidepool.sdk.dto.data.FoodDataDto
import org.tidepool.sdk.dto.data.InsulinDataDto
import org.tidepool.sdk.dto.data.PumpSettingsDataDto
import org.tidepool.sdk.dto.data.PumpStatusDataDto
import org.tidepool.sdk.dto.data.SmbgDataDto
import org.tidepool.sdk.dto.data.AlertDataDto
import org.tidepool.sdk.dto.summary.SummaryDto
import org.tidepool.sdk.dto.summary.CgmSummaryDto
import org.tidepool.sdk.dto.summary.BgmSummaryDto
import org.tidepool.sdk.dto.summary.ContinuousSummaryDto
import org.tidepool.sdk.repository.AlertRepository
import org.tidepool.sdk.repository.AuthorizationRepository
import org.tidepool.sdk.repository.BlobRepository
import org.tidepool.sdk.repository.ClinicRepository
import org.tidepool.sdk.repository.ConfirmationRepository
import org.tidepool.sdk.repository.DataRepository
import org.tidepool.sdk.repository.ExportRepository
import org.tidepool.sdk.repository.GeneralRepository
import org.tidepool.sdk.repository.MessageRepository
import org.tidepool.sdk.repository.MetadataRepository
import org.tidepool.sdk.repository.MetricsRepository
import org.tidepool.sdk.repository.PrescriptionRepository
import org.tidepool.sdk.repository.SummaryRepository
import org.tidepool.sdk.repository.TaskRepository
import org.tidepool.sdk.repository.UserRepository
import org.tidepool.sdk.repository.AlertRepositoryImpl
import org.tidepool.sdk.repository.BlobRepositoryImpl
import org.tidepool.sdk.repository.ClinicRepositoryImpl
import org.tidepool.sdk.repository.ConfirmationRepositoryImpl
import org.tidepool.sdk.repository.DataRepositoryImpl
import org.tidepool.sdk.repository.ExportRepositoryImpl
import org.tidepool.sdk.repository.GeneralRepositoryImpl
import org.tidepool.sdk.repository.MessageRepositoryImpl
import org.tidepool.sdk.repository.MetadataRepositoryImpl
import org.tidepool.sdk.repository.MetricsRepositoryImpl
import org.tidepool.sdk.repository.PrescriptionRepositoryImpl
import org.tidepool.sdk.repository.SummaryRepositoryImpl
import org.tidepool.sdk.repository.TaskRepositoryImpl
import org.tidepool.sdk.repository.UserRepositoryImpl
import org.tidepool.sdk.repository.AuthorizationRepositoryImpl
import kotlin.time.Instant
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.Logger
import de.jensklingenberg.ktorfit.Ktorfit
import io.ktor.client.plugins.HttpCallValidator
import io.ktor.client.plugins.ResponseException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import org.tidepool.sdk.repository.EnvironmentRepository
import org.tidepool.sdk.repository.EnvironmentRepositoryImpl
import java.util.TimeZone

expect val platformDataModule: Module

expect fun provideAlertApi(ktorfit: Ktorfit): AlertApi
expect fun provideAuthorizationApi(ktorfit: Ktorfit): AuthorizationApi
expect fun provideBlobApi(ktorfit: Ktorfit): BlobApi
expect fun provideClinicApi(ktorfit: Ktorfit): ClinicApi
expect fun provideConfirmationApi(ktorfit: Ktorfit): ConfirmationApi
expect fun provideDataApi(ktorfit: Ktorfit): DataApi
//expect fun provideExportApi(ktorfit: Ktorfit): ExportApi
expect fun provideGeneralApi(ktorfit: Ktorfit): GeneralApi
expect fun provideMessageApi(ktorfit: Ktorfit): MessageApi
expect fun provideMetadataApi(ktorfit: Ktorfit): MetadataApi
expect fun provideMetricsApi(ktorfit: Ktorfit): MetricsApi
expect fun providePrescriptionApi(ktorfit: Ktorfit): PrescriptionApi
expect fun provideSummaryApi(ktorfit: Ktorfit): SummaryApi
expect fun provideTaskApi(ktorfit: Ktorfit): TaskApi
expect fun provideUserApi(ktorfit: Ktorfit): UserApi

public val dataModule = module {
    
    // JSON Configuration
    single<Json> { createTidepoolJson() }

    // Ktor HttpClient Configuration. The engine comes from platformDataModule.
    single {
        createTidepoolHttpClient(
            engine = get(),
            tidepoolJson = get(),
            httpLogger = get(),
            // Full bodies are health data, so only a host that opts in (debug builds) logs them.
            logLevel = if (getOrNull<Boolean>(VerboseHttpLogging) == true) LogLevel.ALL else LogLevel.INFO,
        )
    }

    // API Service Implementations using expect/actual pattern
    single<AlertApi> { provideAlertApi(get<Ktorfit>()) }
    single<AuthorizationApi> { provideAuthorizationApi(get<Ktorfit>()) }
    single<BlobApi> { provideBlobApi(get<Ktorfit>()) }
    single<ClinicApi> { provideClinicApi(get<Ktorfit>()) }
    single<ConfirmationApi> { provideConfirmationApi(get<Ktorfit>()) }
    single<DataApi> { provideDataApi(get<Ktorfit>()) }
//    single<ExportApi> { provideExportApi(get<Ktorfit>()) }
    single<GeneralApi> { provideGeneralApi(get<Ktorfit>()) }
    single<MessageApi> { provideMessageApi(get<Ktorfit>()) }
    single<MetadataApi> { provideMetadataApi(get<Ktorfit>()) }
    single<MetricsApi> { provideMetricsApi(get<Ktorfit>()) }
    single<PrescriptionApi> { providePrescriptionApi(get<Ktorfit>()) }
    single<SummaryApi> { provideSummaryApi(get<Ktorfit>()) }
    single<TaskApi> { provideTaskApi(get<Ktorfit>()) }
    single<UserApi> { provideUserApi(get<Ktorfit>()) }

    single<BasalAutomatedDataDao> { get<LoopKitDatabase>().basalAutomatedDataDao() }
    single<BolusDataDao> { get<LoopKitDatabase>().bolusDataDao() }
    single<ContinuousGlucoseDataDao> { get<LoopKitDatabase>().continuousGlucoseDataDao() }
    single<DosingDecisionDataDao> { get<LoopKitDatabase>().dosingDecisionDataDao() }
    single<FoodDataDao> { get<LoopKitDatabase>().foodDataDao() }
    single<InsulinDataDao> { get<LoopKitDatabase>().insulinDataDao() }
    single<DeviceEventDataDao> { get<LoopKitDatabase>().deviceEventDataDao() }
    single<CgmSettingsDataDao> { get<LoopKitDatabase>().cgmSettingsDataDao() }
    single<ControllerSettingsDataDao> { get<LoopKitDatabase>().controllerSettingsDataDao() }
    single<PumpSettingsDataDao> { get<LoopKitDatabase>().pumpSettingsDataDao() }
    single<SmbgDataDao> { get<LoopKitDatabase>().smbgDataDao() }
    single<AlertDataDao> { get<LoopKitDatabase>().alertDataDao() }
    single<PumpStatusDataDao> { get<LoopKitDatabase>().pumpStatusDataDao() }
    single<ControllerStatusDataDao> { get<LoopKitDatabase>().controllerStatusDataDao() }
    single<PendingDataDeletionDao> { get<LoopKitDatabase>().pendingDataDeletionDao() }
    
    singleOf(::AlertRepositoryImpl) bind AlertRepository::class
    singleOf(::AuthorizationRepositoryImpl) bind AuthorizationRepository::class
    singleOf(::BlobRepositoryImpl) bind BlobRepository::class
    singleOf(::ClinicRepositoryImpl) bind ClinicRepository::class
    singleOf(::ConfirmationRepositoryImpl) bind ConfirmationRepository::class
    singleOf(::DataRepositoryImpl) bind DataRepository::class
    singleOf(::EnvironmentRepositoryImpl) bind EnvironmentRepository::class
    singleOf(::ExportRepositoryImpl) bind ExportRepository::class
    singleOf(::GeneralRepositoryImpl) bind GeneralRepository::class
    singleOf(::MessageRepositoryImpl) bind MessageRepository::class
    singleOf(::MetadataRepositoryImpl) bind MetadataRepository::class
    singleOf(::MetricsRepositoryImpl) bind MetricsRepository::class
    singleOf(::PrescriptionRepositoryImpl) bind PrescriptionRepository::class
    singleOf(::SummaryRepositoryImpl) bind SummaryRepository::class
    singleOf(::TaskRepositoryImpl) bind TaskRepository::class
    singleOf(::UserRepositoryImpl) bind UserRepository::class
}

// classDiscriminatorMode is experimental; NONE is the only way to keep the discriminator out of encoded JSON.
@OptIn(ExperimentalSerializationApi::class)
internal fun createTidepoolJson(): Json =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
        classDiscriminator =
            "__type"  // Use different discriminator to avoid conflict with 'type' property
        // Uploads carry no discriminator: the platform has no use for it, and iOS sends none. Nothing
        // decodes one either (the outbox stores typed columns), so this only drops it from the output.
        classDiscriminatorMode = ClassDiscriminatorMode.NONE
        serializersModule = SerializersModule {
            contextual(Instant::class, InstantSerializer)
            contextual(TimeZone::class, TimeZoneSerializer)
            // Configure BaseData polymorphism
            polymorphic(BaseDataDto::class) {
                subclass(BasalAutomatedDataDto::class)
                subclass(BolusDataDto::class)
                subclass(ContinuousGlucoseDataDto::class)
                subclass(DosingDecisionDataDto::class)
                subclass(FoodDataDto::class)
                subclass(InsulinDataDto::class)
                subclass(SmbgDataDto::class)
                subclass(AlertDataDto::class)
                subclass(PumpStatusDataDto::class)
                subclass(ControllerStatusDataDto::class)
                subclass(CgmSettingsDataDto::class)
                subclass(ControllerSettingsDataDto::class)
                subclass(PumpSettingsDataDto::class)
                subclass(DeviceEventDataDto::class)
                // Add other BaseData subclasses as they get implemented
            }
            // Configure SummaryDto polymorphism
            polymorphic(SummaryDto::class) {
                subclass(CgmSummaryDto::class)
                subclass(BgmSummaryDto::class)
                subclass(ContinuousSummaryDto::class)
            }
        }
    }

/**
 * Set to `true` in a host's Koin module to log full request and response bodies. Without it, only
 * the request line and status are logged. The session token header is masked either way.
 */
val VerboseHttpLogging = named("verboseHttpLogging")

private const val SESSION_TOKEN_HEADER = "X-Tidepool-Session-Token"

internal fun createTidepoolHttpClient(
    engine: HttpClientEngine,
    tidepoolJson: Json,
    httpLogger: Logger,
    logLevel: LogLevel,
): HttpClient =
    HttpClient(engine) {
        expectSuccess = false // Handle non-2xx responses manually

        install(ContentNegotiation) {
            json(tidepoolJson)
        }

        install(HttpCallValidator) {
            validateResponse { response: HttpResponse ->
                if (response.status.value !in 200..299) {
                    throw ResponseException(
                        response = response,
                        cachedResponseText = response.bodyAsText(),
                    )
                }
            }
        }

        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 30_000
        }

        install(Logging) {
            // Blank identifiers first, so a logger that splits long lines can't cut one in two.
            logger = object : Logger {
                override fun log(message: String) = httpLogger.log(redactIdentifiers(message))
            }
            level = logLevel
            sanitizeHeader { it == SESSION_TOKEN_HEADER }
        }

        defaultRequest {
            headers.append("Content-Type", "application/json")
            contentType(ContentType.Application.Json)
        }
    }
