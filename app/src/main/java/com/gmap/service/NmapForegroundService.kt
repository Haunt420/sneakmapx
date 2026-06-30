package com.gmap.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.analysis.AnalysisPipeline
import com.example.analysis.AnalysisPipelineEvent
import com.gmap.data.HostEntity
import com.gmap.data.NetDatabase
import com.gmap.data.PortEntity
import com.gmap.data.ScanEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class NmapForegroundService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private lateinit var analysisPipeline: AnalysisPipeline

    override fun onCreate() {
        super.onCreate()
        analysisPipeline = AnalysisPipeline(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NetInsight Authorized Scan")
            .setContentText("Initializing nmap...")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        startForeground(1, notification)

        // Execute real nmap scan via AnalysisPipeline
        serviceScope.launch {
            val db = NetDatabase.getDatabase(applicationContext)
            val dao = db.netDao()

            val targetScope = intent?.getStringExtra("TARGET_SCOPE") ?: "192.168.1.0/24"
            
            // Build nmap arguments from intent extras (matching UI controls)
            val arguments = buildNmapArguments(intent, targetScope)
            val commandUsed = "nmap ${arguments.joinToString(" ")}"

            val scanId = dao.insertScan(
                ScanEntity(
                    timestamp = System.currentTimeMillis(),
                    targetScope = targetScope,
                    commandUsed = commandUsed
                )
            )

            updateNotification("Running nmap scan...")

            // Execute the actual nmap binary and parse XML output
            analysisPipeline.executeAnalysis(assetPath = "bin/nmap", arguments = arguments).collect { event ->
                when (event) {
                    is AnalysisPipelineEvent.Started -> {
                        updateNotification("Nmap scan in progress...")
                    }
                    is AnalysisPipelineEvent.Result -> {
                        // Parse results and populate database
                        val hosts = event.hosts
                        for (hostResult in hosts) {
                            // We need MAC address and OS info - nmap XML provides these in host details
                            // For now, we'll use placeholder MAC and extract OS from nmap if available
                            val hostId = dao.insertHost(
                                HostEntity(
                                    scanId = scanId,
                                    ipAddress = hostResult.ipAddress,
                                    macAddress = null, // Could be extracted from nmap XML address addrtype="mac"
                                    osGuess = null, // Could be extracted from nmap XML osmatch
                                    status = "up"
                                )
                            )

                            // Insert ports
                            for (portResult in hostResult.ports) {
                                dao.insertPort(PortEntity(
                                    hostId = hostId,
                                    portNumber = portResult.portNumber,
                                    protocol = portResult.protocol,
                                    state = portResult.state,
                                    service = portResult.service
                                ))
                            }
                        }
                        
                        updateNotification("Scan complete: ${hosts.size} hosts found")
                    }
                    is AnalysisPipelineEvent.Error -> {
                        updateNotification("Scan failed: ${event.message}")
                    }
                }
            }

            // Stop service naturally when scan is fully completed
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun buildNmapArguments(intent: Intent?, targetScope: String): List<String> {
        val args = mutableListOf<String>()
        
        // Output format: XML to stdout
        args.add("-oX")
        args.add("-")
        
        // Scan type from intent extras (matching UI controls)
        val tcpSynScan = intent?.getBooleanExtra("TCP_SYN_SCAN", true) ?: true
        val osDetection = intent?.getBooleanExtra("OS_DETECTION", true) ?: true
        val fragmentPackets = intent?.getBooleanExtra("FRAGMENT_PACKETS", false) ?: false
        val timingTemplate = intent?.getIntExtra("TIMING_TEMPLATE", 4) ?: 4
        val customPortRange = intent?.getStringExtra("CUSTOM_PORT_RANGE") ?: ""
        
        // NSE scripts
        val nseScript = intent?.getStringExtra("NSE_SCRIPT")
        val nseScriptArg = intent?.getStringExtra("NSE_SCRIPT_ARG")
        
        if (tcpSynScan) args.add("-sS")
        if (osDetection) args.add("-O")
        if (fragmentPackets) args.add("-f")
        if (customPortRange.isNotBlank()) {
            args.add("-p")
            args.add(customPortRange)
        }
        
        args.add("-T$timingTemplate")
        
        // NSE script handling
        nseScript?.let { script ->
            args.add("--script=$script")
            if (nseScriptArg?.isNotBlank() == true) {
                args.add("--script-args")
                args.add(nseScriptArg)
            }
        }
        
        args.add(targetScope)
        
        return args
    }

    private fun updateNotification(contentText: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NetInsight Authorized Scan")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(1, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Scan Execution Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    companion object {
        const val CHANNEL_ID = "NmapServiceChannel"
    }
}
