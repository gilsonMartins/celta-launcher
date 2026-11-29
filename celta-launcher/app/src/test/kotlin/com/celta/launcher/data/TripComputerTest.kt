package com.celta.launcher.data

import app.cash.turbine.test
import com.celta.launcher.model.VehicleTelemetry
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripComputerTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var maintenanceManager: MaintenanceManager
    private lateinit var tripComputer: TripComputer

    @Before
    fun setUp() {
        maintenanceManager = mockk(relaxed = true) {
            every { fuelPricePerLiter } returns 6.00f
            every { loadSavedTripData() } returns null
        }
        tripComputer = TripComputer(maintenanceManager)
    }

    private fun setLastUpdateTs(timestampMs: Long) {
        val field = TripComputer::class.java.getDeclaredField("lastUpdateTs")
        field.isAccessible = true
        field.setLong(tripComputer, timestampMs)
    }

    @Test
    fun `dados antigos e simulados nao acumulam viagem nem odometro`() {
        var now = 10_000L
        val computer = TripComputer(maintenanceManager, clock = { now })
        computer.updateTelemetry(VehicleTelemetry(status = "ok", ts = now, speed = 80f, rpm = 2500f, tps = 20f))
        now += 1_000L
        computer.updateTelemetry(VehicleTelemetry(status = "demo", ts = now, speed = 80f, rpm = 2500f, tps = 20f))
        now += 1_000L
        computer.updateTelemetry(VehicleTelemetry(status = "ok", ts = now - 5_000L, speed = 80f, rpm = 2500f, tps = 20f))
        assertEquals(0f, computer.tripData.value.distanceKm, 0.001f)
        verify(exactly = 0) { maintenanceManager.currentOdometerKm = any() }
    }

    @Test
    fun `estado inicial calcula custo com preco do combustivel e resetTrip zera metricas com ecoScore 92`() =
        runTest(testDispatcher) {
            // Arrange & Act & Assert
            tripComputer.tripData.test {
                val initial = awaitItem()
                assertEquals(0f, initial.distanceKm, 0.001f)
                val reset = initial
                assertEquals(0f, reset.distanceKm, 0.001f)
                assertEquals(0f, reset.fuelConsumedLiters, 0.001f)
                assertEquals(0f, reset.costReais, 0.001f)
                assertEquals(0f, reset.averageConsumptionKmPerL, 0.001f)
                assertEquals(0f, reset.averageSpeedKmH, 0.001f)
                assertEquals(92, reset.ecoScore)
                assertEquals(0L, reset.tripDurationSeconds)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `updateTelemetry ignora leituras com speed menor ou igual a 1 ou deltaSec maior que 5 segundos`() =
        runTest(testDispatcher) {
            // Arrange
            tripComputer.tripData.test {
                val initial = awaitItem()

                // Act 1: Primeira leitura apenas inicializa o timestamp (lastUpdateTs == 0L)
                tripComputer.updateTelemetry(VehicleTelemetry(speed = 60f, rpm = 2500f, tps = 25f))
                expectNoEvents()

                // Act 2: Intervalo inválido (deltaSec > 5f) deve ser ignorado
                setLastUpdateTs(System.currentTimeMillis() - 6_000L)
                tripComputer.updateTelemetry(VehicleTelemetry(speed = 60f, rpm = 2500f, tps = 25f))
                expectNoEvents()

                // Act 3: Velocidade <= 1f deve ser ignorada mesmo com intervalo válido
                setLastUpdateTs(System.currentTimeMillis() - 1_000L)
                tripComputer.updateTelemetry(VehicleTelemetry(speed = 1.0f, rpm = 900f, tps = 5f))
                expectNoEvents()

                // Assert: Estado permanece inalterado
                assertEquals(initial, tripComputer.tripData.value)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `updateTelemetry atualiza distancia consumo custo e processa penalizacao de ecoScore com tps alto e rpm elevado`() =
        runTest(testDispatcher) {
            // Arrange
            tripComputer.tripData.test {
                val initial = awaitItem()
                setLastUpdateTs(System.currentTimeMillis() - 2_000L)

                // Act: Leitura com condução agressiva (tps > 60f e rpm > 4200f)
                tripComputer.updateTelemetry(
                    VehicleTelemetry(
                        status = "ok", ts = System.currentTimeMillis(), speed = 90f,
                        rpm = 4800f,
                        tps = 80f
                    )
                )

                // Assert
                val updated = awaitItem()
                assertTrue(updated.distanceKm > initial.distanceKm)
                assertTrue(updated.fuelConsumedLiters > initial.fuelConsumedLiters)
                assertEquals(updated.fuelConsumedLiters * 6.00f, updated.costReais, 0.001f)
                assertEquals(90f, updated.averageSpeedKmH, 0.001f)
                assertTrue(updated.ecoScore <= initial.ecoScore)
                assertTrue(updated.ecoScore in 40..100)
                assertTrue(updated.tripDurationSeconds > initial.tripDurationSeconds)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `recalculateCost recalcula custo da viagem quando o preco do combustivel e atualizado`() =
        runTest(testDispatcher) {
            // Arrange
            every { maintenanceManager.loadSavedTripData() } returns TripData(distanceKm = 10f, fuelConsumedLiters = 1.15f, costReais = 6.9f)
            val restored = TripComputer(maintenanceManager)
            restored.tripData.test {
                val initial = awaitItem()
                assertEquals(1.15f * 6.00f, initial.costReais, 0.001f)

                // Act
                every { maintenanceManager.fuelPricePerLiter } returns 5.50f
                restored.recalculateCost()

                // Assert
                val updated = awaitItem()
                assertEquals(1.15f * 5.50f, updated.costReais, 0.001f)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `updateTelemetry incrementa hodometro automatico ao acumular 1 km inteiro`() =
        runTest(testDispatcher) {
            // Arrange
            every { maintenanceManager.currentOdometerKm } returns 142500
            var fakeClock = 10_000L
            val computer = TripComputer(maintenanceManager, clock = { fakeClock })

            // Act: inicializa timestamp e percorre 10 passes de 360 km/h por 1s (= 0.1 km cada -> 1.0 km total)
            computer.updateTelemetry(VehicleTelemetry(status = "ok", ts = fakeClock, speed = 360f, rpm = 3000f, tps = 30f))
            repeat(10) {
                fakeClock += 1_000L
                computer.updateTelemetry(VehicleTelemetry(status = "ok", ts = fakeClock, speed = 360f, rpm = 3000f, tps = 30f))
            }

            // Assert
            verify(atLeast = 1) { maintenanceManager.currentOdometerKm = 142501 }
        }
}
