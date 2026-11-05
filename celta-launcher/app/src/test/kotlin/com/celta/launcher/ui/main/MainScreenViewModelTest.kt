package com.celta.launcher.ui.main

import com.celta.launcher.data.DefaultTelemetryRepository
import com.celta.launcher.data.TelemetrySourceMode
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {

    @Test
    fun telemetry_initiallyAvailableInDemoMode() = runTest {
        val viewModel = MainScreenViewModel(DefaultTelemetryRepository())
        val mode = viewModel.sourceMode.first()
        assertEquals(TelemetrySourceMode.MOCK_DEMO, mode)
        assertNotNull(viewModel.telemetry.first())
    }

    @Test
    fun toggleSourceMode_switchesCorrectly() = runTest {
        val viewModel = MainScreenViewModel(DefaultTelemetryRepository())
        assertEquals(TelemetrySourceMode.MOCK_DEMO, viewModel.sourceMode.first())
        viewModel.toggleSourceMode()
        assertEquals(TelemetrySourceMode.USB_SERIAL, viewModel.sourceMode.first())
    }
}
