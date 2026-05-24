package com.example.heartratemonitor.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.heartratemonitor.data.BleDevice

@Composable
fun MainScreen(viewModel: BleViewModel) {
    val devices by viewModel.scannedDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val heartRate by viewModel.heartRate.collectAsState()

    val isConnected = connectionStatus == "Connected"
    val isConnecting = connectionStatus == "Connecting"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // --- Title ---
        Text(
            text = "Heart Rate Monitor",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // --- Scan / Restart Button ---
        Button(
            onClick = {
                if (isScanning) viewModel.startScan() else viewModel.startScan()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isScanning) "Restart Scan" else "Start Scan")
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- Heart Rate Display ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (heartRate != null) "Heart Rate: $heartRate bpm" else "Heart Rate: —",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Status: $connectionStatus",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- Device List ---
        Text("Found Devices:", fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(devices) { device ->
                DeviceItem(device = device, onClick = {
                    viewModel.connectToDevice(device)
                })
            }
        }

        // --- Disconnect Button (only when connected) ---
        if (isConnected || isConnecting) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { viewModel.disconnect() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Disconnect")
            }
        }
    }
}

@Composable
fun DeviceItem(device: BleDevice, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = device.name, fontWeight = FontWeight.Medium)
            Text(
                text = device.address,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}