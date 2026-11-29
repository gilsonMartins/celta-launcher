package com.celta.launcher.di

import com.celta.launcher.audio.AudioAlertManager
import com.celta.launcher.audio.JarvisCommandRouter
import com.celta.launcher.audio.JarvisVoiceManager
import com.celta.launcher.audio.LocalMusicPlayer
import com.celta.launcher.audio.NwdBluetoothGateway
import com.celta.launcher.audio.SpeechRecognitionSource
import com.celta.launcher.audio.VoskSpeechDataSource
import com.celta.launcher.data.DefaultTelemetryRepository
import com.celta.launcher.data.MaintenanceManager
import com.celta.launcher.data.SerialLineSource
import com.celta.launcher.data.SettingsStore
import com.celta.launcher.data.TelemetryJsonParser
import com.celta.launcher.data.TripComputer
import com.celta.launcher.data.UsbSerialDataSource
import com.celta.launcher.domain.MaintenanceRepository
import com.celta.launcher.domain.SettingsRepository
import com.celta.launcher.domain.TelemetryRepository
import com.celta.launcher.domain.TelemetrySimulator
import com.celta.launcher.domain.TelemetrySourceMode
import com.celta.launcher.domain.TripCalculator
import com.celta.launcher.domain.usecase.EvaluateTelemetryAlertsUseCase
import com.celta.launcher.domain.usecase.GetMaintenanceItemsUseCase
import com.celta.launcher.domain.usecase.ObserveTelemetryUseCase
import com.celta.launcher.domain.usecase.ResetMaintenanceItemUseCase
import com.celta.launcher.domain.usecase.ResetTripUseCase
import com.celta.launcher.domain.usecase.SimulateTelemetryFaultUseCase
import com.celta.launcher.domain.usecase.ToggleTelemetrySourceUseCase
import com.celta.launcher.domain.usecase.UpdateFuelPriceUseCase
import com.celta.launcher.domain.usecase.UpdateOdometerUseCase
import com.celta.launcher.ui.main.MainScreenViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.binds
import org.koin.dsl.module

const val DISPATCHER_DEFAULT = "dispatcher_default"
const val DISPATCHER_IO = "dispatcher_io"
const val APP_SCOPE = "app_scope"

/**
 * Módulos Koin DI (Regra 04, Art. I):
 * - Singletons (`single`) para conexões de hardware, DataSources, repositórios e áudio/voz.
 * - Efêmeros (`factory`) para Use Cases.
 * - Escopo `viewModel` para ViewModels.
 */
val dataModule = module {
    single<CoroutineDispatcher>(named(DISPATCHER_DEFAULT)) { Dispatchers.Default }
    single<CoroutineDispatcher>(named(DISPATCHER_IO)) { Dispatchers.IO }
    single<CoroutineScope>(named(APP_SCOPE)) {
        CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named(DISPATCHER_DEFAULT)))
    }

    single { TelemetryJsonParser() }
    single<SerialLineSource> { UsbSerialDataSource(androidContext()) }
    single<SettingsRepository> { SettingsStore(androidContext(), get(named(DISPATCHER_IO))) }

    single {
        DefaultTelemetryRepository(
            serialSource = get(),
            parser = get(),
            scope = get(named(APP_SCOPE)),
            defaultDispatcher = get(named(DISPATCHER_DEFAULT)),
            initialMode = TelemetrySourceMode.USB_SERIAL,
            saveReading = { get<com.celta.launcher.data.TelemetryHistory>().save(it) }
        )
    } binds arrayOf(TelemetryRepository::class, TelemetrySimulator::class)

    single { com.celta.launcher.data.TelemetryHistory(androidContext()) }

    single { MaintenanceManager(androidContext(), get(named(DISPATCHER_IO))) } binds arrayOf(
        MaintenanceManager::class,
        MaintenanceRepository::class
    )
    single { TripComputer(get()) } binds arrayOf(
        TripComputer::class,
        TripCalculator::class
    )
    single { AudioAlertManager(androidContext(), get(named(DISPATCHER_IO))) }
    single { LocalMusicPlayer(androidContext(), get(named(DISPATCHER_IO))) }
    single { JarvisCommandRouter(androidContext(), get(), get(), get()) }
    single<SpeechRecognitionSource> { VoskSpeechDataSource(androidContext()) }
    single {
        JarvisVoiceManager(
            context = androidContext(),
            commandRouter = get(),
            audioAlertManager = get(),
            scope = get(named(APP_SCOPE)),
            ioDispatcher = get(named(DISPATCHER_IO)),
            speechSource = get()
        )
    }
}

val domainModule = module {
    factory { ObserveTelemetryUseCase(get()) }
    factory { ToggleTelemetrySourceUseCase(get()) }
    factory { SimulateTelemetryFaultUseCase(get()) }
    factory { EvaluateTelemetryAlertsUseCase() }
    factory { GetMaintenanceItemsUseCase(get()) }
    factory { ResetMaintenanceItemUseCase(get()) }
    factory { ResetTripUseCase(get()) }
    factory { UpdateFuelPriceUseCase(get(), get()) }
    factory { UpdateOdometerUseCase(get()) }
}

val presentationModule = module {
    viewModel {
        MainScreenViewModel(
            repository = get(),
            observeTelemetry = get(),
            toggleTelemetrySource = get(),
            simulateFault = get(),
            evaluateAlerts = get(),
            settings = get(),
            audioAlertManager = get(),
            musicPlayer = get(),
            commandRouter = get(),
            voiceManager = get(),
            maintenanceManager = get(),
            tripComputer = get(),
            defaultDispatcher = get(named(DISPATCHER_DEFAULT)),
            getMaintenanceItems = get(),
            resetMaintenanceItemUseCase = get(),
            resetTripUseCase = get(),
            updateFuelPriceUseCase = get(),
            updateOdometerUseCase = get(),
            bluetoothGateway = NwdBluetoothGateway(androidContext())
        )
    }
}

val appModules = listOf(dataModule, domainModule, presentationModule)
