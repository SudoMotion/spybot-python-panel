package com.bridge.integration.connector

import android.content.Context
import com.bridge.integration.model.ConnectionStatus
import com.bridge.integration.model.DispatchResult
import com.bridge.integration.model.SimulatedSmsEvent

interface IAppConnector {
    val appId: String
    val displayName: String

    suspend fun probeStatus(context: Context): ConnectionStatus
    suspend fun dispatchSimulatedEvent(context: Context, event: SimulatedSmsEvent): DispatchResult
}
