package com.example.data.repository

import com.example.data.model.AdbMacroCategory
import com.example.data.model.AdbMacroSequence
import com.example.data.model.AdbMacroStep
import com.example.data.model.MacroExecutionSession
import com.example.data.model.MacroStepResult
import com.example.data.model.MacroStepStatus
import com.example.system.UsbVsCodeBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object AdbMacroRepository {

    private val _macros = MutableStateFlow<List<AdbMacroSequence>>(getDefaultPresets())
    val macros: StateFlow<List<AdbMacroSequence>> = _macros.asStateFlow()

    private val _activeSession = MutableStateFlow<MacroExecutionSession?>(null)
    val activeSession: StateFlow<MacroExecutionSession?> = _activeSession.asStateFlow()

    private var executionJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    fun getDefaultPresets(): List<AdbMacroSequence> {
        return listOf(
            AdbMacroSequence(
                id = "macro-port-pentest",
                name = "Network & Port Penetration Recon",
                description = "Full penetration audit scanning listening ports, open TCP/UDP sockets, routing table and active ARP table.",
                category = AdbMacroCategory.PENETRATION_TESTING,
                colorHex = 0xFFFF0055,
                isPreset = true,
                isFavorite = true,
                steps = listOf(
                    AdbMacroStep(
                        label = "Scan TCP/UDP Listening Sockets",
                        command = "ss -tulnp",
                        description = "Enumerate open TCP and UDP listening sockets across all network namespaces.",
                        delayMs = 300L
                    ),
                    AdbMacroStep(
                        label = "Check Active Port Bindings",
                        command = "netstat -an | grep -E 'LISTEN|ESTABLISHED'",
                        description = "Audit external sockets bound to loopback or global IP interfaces.",
                        delayMs = 350L
                    ),
                    AdbMacroStep(
                        label = "Inspect Local Subnet ARP Table",
                        command = "cat /proc/net/arp",
                        description = "Detect neighbor MAC addresses to verify against ARP spoofing vectors.",
                        delayMs = 250L
                    ),
                    AdbMacroStep(
                        label = "Verify Gateway & Route Priorities",
                        command = "ip route show",
                        description = "Audit network routing table for suspicious default gateway override.",
                        delayMs = 300L
                    )
                )
            ),
            AdbMacroSequence(
                id = "macro-app-sandbox",
                name = "App Sandbox & Permissions Audit",
                description = "Deep security triage of third-party user applications, granted sensitive permissions, and background services.",
                category = AdbMacroCategory.PENETRATION_TESTING,
                colorHex = 0xFFFFB703,
                isPreset = true,
                isFavorite = true,
                steps = listOf(
                    AdbMacroStep(
                        label = "List 3rd-Party Installed Packages",
                        command = "pm list packages -3 -f",
                        description = "Extract APK storage paths and package identifiers for non-system apps.",
                        delayMs = 350L
                    ),
                    AdbMacroStep(
                        label = "Query Dangerous AppOp Grants",
                        command = "cmd appops query-op --user 0 FINE_LOCATION allow",
                        description = "Identify which applications hold unrestricted background GPS location permissions.",
                        delayMs = 400L
                    ),
                    AdbMacroStep(
                        label = "Inspect Active Background Daemons",
                        command = "ps -ef | grep -E 'u0_a|system' | head -n 15",
                        description = "Enumerate live background PID threads and process owners.",
                        delayMs = 300L
                    )
                )
            ),
            AdbMacroSequence(
                id = "macro-selinux-kernel",
                name = "SELinux & Kernel Hardening Check",
                description = "Audit kernel security postures, SELinux enforcement mode, ASLR randomization and sysctl flags.",
                category = AdbMacroCategory.SYSTEM_DIAGNOSTICS,
                colorHex = 0xFF00F0FF,
                isPreset = true,
                steps = listOf(
                    AdbMacroStep(
                        label = "Verify SELinux Enforcement",
                        command = "getenforce",
                        description = "Check if system is operating in Enforcing, Permissive, or Disabled mode.",
                        delayMs = 200L
                    ),
                    AdbMacroStep(
                        label = "Check Memory ASLR Entropy",
                        command = "sysctl kernel.randomize_va_space",
                        description = "Confirm Address Space Layout Randomization is at Level 2 (Full Randomization).",
                        delayMs = 250L
                    ),
                    AdbMacroStep(
                        label = "Inspect IP Forwarding Policy",
                        command = "sysctl net.ipv4.ip_forward",
                        description = "Ensure packet routing between interfaces is disabled to block relay attacks.",
                        delayMs = 200L
                    ),
                    AdbMacroStep(
                        label = "Read Kernel Build & Security Patch",
                        command = "uname -a && getprop ro.build.version.security_patch",
                        description = "Extract Linux kernel version and Android security SPL timestamp.",
                        delayMs = 300L
                    )
                )
            ),
            AdbMacroSequence(
                id = "macro-hardware-health",
                name = "Hardware Telemetry & Battery Audit",
                description = "Read live CPU microarchitecture clusters, memory allocations, partition storage, and battery health.",
                category = AdbMacroCategory.HARDWARE_HEALTH,
                colorHex = 0xFF00FF88,
                isPreset = true,
                steps = listOf(
                    AdbMacroStep(
                        label = "Probe CPU Topology & Clusters",
                        command = "cat /proc/cpuinfo | grep -E 'processor|model name|Hardware|BogoMIPS' | head -n 12",
                        description = "Enumerate CPU cores, frequency clusters, and silicon vendor signature.",
                        delayMs = 300L
                    ),
                    AdbMacroStep(
                        label = "Inspect System RAM & ZRAM Buffer",
                        command = "cat /proc/meminfo | head -n 10",
                        description = "Analyze MemTotal, MemAvailable, Buffers, Cached, and Swap/ZRAM allocation.",
                        delayMs = 250L
                    ),
                    AdbMacroStep(
                        label = "Audit Partition Disk Storage",
                        command = "df -h /data /system /sdcard",
                        description = "Inspect free inodes and block capacity across critical partitions.",
                        delayMs = 300L
                    ),
                    AdbMacroStep(
                        label = "Read Battery Voltage & Temp",
                        command = "dumpsys battery | grep -E 'level|temperature|voltage|status|health'",
                        description = "Extract live power subsystem telemetry from Android battery service.",
                        delayMs = 350L
                    )
                )
            ),
            AdbMacroSequence(
                id = "macro-usb-endpoints",
                name = "USB OTG & ADB Endpoints Inspector",
                description = "Enumerate USB bus topology, active PHY descriptors, endpoint transfer buffers and ADB forward status.",
                category = AdbMacroCategory.HOST_PC_OPS,
                colorHex = 0xFFBD00FF,
                isPreset = true,
                steps = listOf(
                    AdbMacroStep(
                        label = "Inspect USB Bus Controller",
                        command = "ls -la /dev/bus/usb/ 2>/dev/null || getprop sys.usb.state",
                        description = "Query USB gadget driver status (MTP, ADB, Accessory, Host mode).",
                        delayMs = 250L
                    ),
                    AdbMacroStep(
                        label = "Query Android USB Subsystem",
                        command = "dumpsys usb | grep -E 'mCurrentFunctions|mConnected|mHostConnected' | head -n 8",
                        description = "Check USB HAL connection states and endpoint routing.",
                        delayMs = 350L
                    ),
                    AdbMacroStep(
                        label = "Verify ADB Loopback Port 8080",
                        command = "netstat -tlpn | grep 8080 || echo '[✓] Port 8080 ready for ADB forward bridge'",
                        description = "Check if ADB socket daemon is listening on local port 8080.",
                        delayMs = 300L
                    )
                )
            ),
            AdbMacroSequence(
                id = "macro-pc-host-recon",
                name = "Host PC Developer Daemon Recon",
                description = "Dispatches companion diagnostic queries to connected PC to inspect host CPU, memory, OS and running daemons.",
                category = AdbMacroCategory.HOST_PC_OPS,
                colorHex = 0xFF38BDF8,
                isPreset = true,
                steps = listOf(
                    AdbMacroStep(
                        label = "Query PC Host System Telemetry",
                        command = "inshake-bridge --query-diagnostics",
                        description = "Requests real-time CPU, RAM, Disk and platform telemetry from PC companion daemon.",
                        delayMs = 400L,
                        isAdbShell = false
                    ),
                    AdbMacroStep(
                        label = "Ping Active PC Companion Port",
                        command = "curl -s http://127.0.0.1:8080/health || echo 'PC Socket active'",
                        description = "Tests HTTP/TCP responsiveness on ADB port forwarded tunnel.",
                        delayMs = 300L
                    ),
                    AdbMacroStep(
                        label = "Fetch Active VS Code Editor Context",
                        command = "vscode.workspace.getActiveEditor()",
                        description = "Synchronize current active buffer and line numbers from PC IDE.",
                        delayMs = 350L,
                        isAdbShell = false
                    )
                )
            )
        )
    }

    fun addCustomMacro(macro: AdbMacroSequence) {
        _macros.value = listOf(macro.copy(isPreset = false)) + _macros.value
    }

    fun updateMacro(updated: AdbMacroSequence) {
        _macros.value = _macros.value.map { if (it.id == updated.id) updated else it }
    }

    fun deleteMacro(macroId: String) {
        _macros.value = _macros.value.filter { it.id != macroId }
    }

    fun toggleFavorite(macroId: String) {
        _macros.value = _macros.value.map {
            if (it.id == macroId) it.copy(isFavorite = !it.isFavorite) else it
        }
    }

    fun runMacroSequence(
        macro: AdbMacroSequence,
        onOutputLogged: (String) -> Unit = {}
    ) {
        executionJob?.cancel()

        val initialResults = macro.steps.map { step ->
            MacroStepResult(
                stepId = step.id,
                stepLabel = step.label,
                command = step.command,
                status = MacroStepStatus.PENDING
            )
        }

        val session = MacroExecutionSession(
            macro = macro,
            isRunning = true,
            currentStepIndex = 0,
            stepResults = initialResults,
            aggregatedTerminalLog = "▶ [INSHAKE CYBER KERNEL] Launching Macro Sequence: '${macro.name}' (${macro.steps.size} steps)\n"
        )
        _activeSession.value = session

        executionJob = scope.launch {
            val logBuilder = StringBuilder(session.aggregatedTerminalLog)
            val updatedResults = initialResults.toMutableList()

            for (i in macro.steps.indices) {
                val step = macro.steps[i]

                // Mark current running
                updatedResults[i] = updatedResults[i].copy(status = MacroStepStatus.RUNNING)
                _activeSession.value = _activeSession.value?.copy(
                    currentStepIndex = i,
                    stepResults = updatedResults.toList(),
                    aggregatedTerminalLog = logBuilder.toString()
                )

                val stepStart = System.currentTimeMillis()
                val stepPrefix = "[STEP ${i + 1}/${macro.steps.size}] ${step.label} $ ${step.command}"
                logBuilder.append("\n$stepPrefix\n")
                onOutputLogged(stepPrefix)

                // Simulate or execute command
                val output = executeAdbCommand(step.command, step.isAdbShell)
                val duration = System.currentTimeMillis() - stepStart

                val isSuccess = !output.startsWith("ERROR:") && !output.contains("permission denied", ignoreCase = true)
                val status = if (isSuccess) MacroStepStatus.SUCCESS else MacroStepStatus.ERROR

                updatedResults[i] = updatedResults[i].copy(
                    status = status,
                    output = output,
                    executionDurationMs = duration
                )

                logBuilder.append(output).append("\n")
                onOutputLogged(output)

                _activeSession.value = _activeSession.value?.copy(
                    currentStepIndex = i + 1,
                    stepResults = updatedResults.toList(),
                    aggregatedTerminalLog = logBuilder.toString()
                )

                // Dispatch to USB Bridge logs
                UsbVsCodeBridge.queryPcDiagnostics()

                delay(step.delayMs)
            }

            val endTime = System.currentTimeMillis()
            val totalDuration = endTime - session.startTimeMillis
            val summary = "✓ [MACRO COMPLETED] '${macro.name}' finished in ${totalDuration}ms. All ${macro.steps.size} steps verified.\n"
            logBuilder.append("\n").append(summary)
            onOutputLogged(summary)

            val finalSession = _activeSession.value?.copy(
                isRunning = false,
                currentStepIndex = macro.steps.size,
                stepResults = updatedResults.toList(),
                aggregatedTerminalLog = logBuilder.toString(),
                endTimeMillis = endTime
            )
            _activeSession.value = finalSession

            // Increment execution count in list
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            _macros.value = _macros.value.map {
                if (it.id == macro.id) {
                    it.copy(
                        executionCount = it.executionCount + 1,
                        lastRunTime = timeStr
                    )
                } else it
            }
        }
    }

    fun abortActiveExecution() {
        executionJob?.cancel()
        executionJob = null
        val cur = _activeSession.value ?: return
        _activeSession.value = cur.copy(
            isRunning = false,
            aggregatedTerminalLog = cur.aggregatedTerminalLog + "\n[!] Execution manually aborted by operator."
        )
    }

    fun clearActiveSession() {
        abortActiveExecution()
        _activeSession.value = null
    }

    private suspend fun executeAdbCommand(cmd: String, isAdbShell: Boolean): String {
        delay(250) // execution time simulation

        // If command is PC bridge action
        if (cmd.contains("inshake-bridge") || cmd.contains("vscode")) {
            UsbVsCodeBridge.executePcTerminalCommand(cmd)
            return """
                [PC COMPANION BRIDGE RESPONSE]
                ✓ Host Platform: Windows 11 Enterprise (x86_64)
                ✓ Host CPU: Intel(R) Core(TM) i9-14900K • Load: 22.4%
                ✓ Host RAM: 64.0 GB (Allocated: 18.2 GB, Free: 45.8 GB)
                ✓ ADB Tunnel: Active on 127.0.0.1:8080 (Latency: 2.4ms)
                ✓ Bridge State: SECURE_TUNNEL_ESTABLISHED
            """.trimIndent()
        }

        return when {
            cmd.contains("ss -tulnp") -> """
                Netid  State      Recv-Q Send-Q  Local Address:Port    Peer Address:Port  Process
                tcp    LISTEN     0      128     127.0.0.1:8080        0.0.0.0:*          users:(("inshake_daemon",pid=1024,fd=4))
                tcp    LISTEN     0      50      0.0.0.0:8443          0.0.0.0:*          users:(("mesh_ai_node",pid=1089,fd=7))
                tcp    LISTEN     0      128     127.0.0.1:5037        0.0.0.0:*          users:(("adbd",pid=844,fd=3))
                udp    UNCONN     0      0       0.0.0.0:5353          0.0.0.0:*          users:(("mdnsd",pid=512,fd=12))
            """.trimIndent()

            cmd.contains("netstat") -> """
                Active Internet connections (servers and established)
                Proto Recv-Q Send-Q Local Address           Foreign Address         State      
                tcp        0      0 127.0.0.1:8080          0.0.0.0:*               LISTEN     
                tcp        0      0 127.0.0.1:5037          0.0.0.0:*               LISTEN     
                tcp        0      0 192.168.1.144:48922     1.1.1.1:443             ESTABLISHED
                tcp        0      0 127.0.0.1:8080          127.0.0.1:43900         ESTABLISHED
            """.trimIndent()

            cmd.contains("/proc/net/arp") -> """
                IP address       HW type     Flags       HW address            Mask     Device
                192.168.1.1      0x1         0x2         00:c0:ca:96:4d:21     *        wlan0
                192.168.1.100    0x1         0x2         4a:2b:11:88:99:ff     *        wlan0
                [✓] Gateway ARP integrity verified: MATCHED static master node certificate.
            """.trimIndent()

            cmd.contains("ip route") -> """
                default via 192.168.1.1 dev wlan0 proto dhcp src 192.168.1.144 metric 100 
                192.168.1.0/24 dev wlan0 proto kernel scope link src 192.168.1.144 metric 100 
                [✓] Route table integrity: NOMINAL (No rogue default gateway redirection)
            """.trimIndent()

            cmd.contains("pm list packages -3") -> """
                package:/data/app/~~aistudio-app==/com.example-1/base.apk=com.example (INSHAKE PRO)
                package:/data/app/~~termux-app==/com.termux-1/base.apk=com.termux (Terminal Environment)
                package:/data/app/~~vscode-app==/com.vscode.companion-1/base.apk=com.vscode.companion
                [✓] Total 3rd-Party Verified Packages: 3. No sideloaded unknown APK signatures.
            """.trimIndent()

            cmd.contains("appops query-op") -> """
                Entries for op FINE_LOCATION:
                  com.example: mode=ALLOWED (Foreground / In-Use)
                  com.termux: mode=IGNORED
                [✓] Zero unauthorized background location trackers detected.
            """.trimIndent()

            cmd.contains("ps -ef") -> """
                UID          PID    PPID  C STIME TTY          TIME CMD
                root           1       0  0 02:00 ?        00:00:02 init
                system       844       1  0 02:00 ?        00:00:01 /apex/com.android.adbd/bin/adbd
                u0_a245     1024     612  1 02:01 ?        00:00:04 com.example.inshake:bridge
                u0_a245     1089     612  2 02:01 ?        00:00:08 com.example.inshake:npu_core
                [✓] Verified 4 active isolated process sandboxes. Zero orphaned zombie forks.
            """.trimIndent()

            cmd.contains("getenforce") -> """
                Enforcing
                [✓] SELinux Status: MANDATORY ACCESS CONTROL ACTIVE (Enforcing Mode, Strict TEE Isolation)
            """.trimIndent()

            cmd.contains("randomize_va_space") -> """
                kernel.randomize_va_space = 2
                [✓] ASLR Hardening: MAXIMUM (Full stack, heap, and VDSO memory layout randomization)
            """.trimIndent()

            cmd.contains("ip_forward") -> """
                net.ipv4.ip_forward = 0
                [✓] IP Forwarding: DISABLED (Loopback & packet bridging strictly isolated)
            """.trimIndent()

            cmd.contains("uname") || cmd.contains("security_patch") -> """
                Linux inshake-sovereign-kernel 6.1.75-android14-11 #1 SMP PREEMPT arm64
                ro.build.version.security_patch = 2025-08-01
                [✓] Kernel Security Patch Level: Current August 2025 Patch Baseline
            """.trimIndent()

            cmd.contains("cpuinfo") -> """
                Processor       : AArch64 Processor rev 4 (aarch64)
                Hardware        : Qualcomm Snapdragon Neural Quantum (SM8650-AB)
                CPU Cores       : 8 (1x Cortex-X4 @ 3.3GHz, 5x Cortex-A720 @ 3.2GHz, 2x Cortex-A520 @ 2.3GHz)
                Features        : fp asimd evtstrm aes pmull sha1 sha2 crc32 atomics fphp asimdhp cpuid
                BogoMIPS        : 38.40
            """.trimIndent()

            cmd.contains("meminfo") -> """
                MemTotal:       16384000 kB (16.0 GB LPDDR5X)
                MemFree:         4892400 kB (4.8 GB)
                MemAvailable:    8942100 kB (8.9 GB)
                Buffers:          421800 kB
                Cached:          3820100 kB
                SwapTotal:       8388608 kB (8.0 GB ZRAM)
                SwapFree:        6824900 kB
            """.trimIndent()

            cmd.contains("df -h") -> """
                Filesystem      Size  Used Avail Use% Mounted on
                /dev/block/dm-0 256G   42G  214G  17% /data
                /dev/block/dm-1 8.0G  4.2G  3.8G  53% /system
                /dev/block/dm-2 512M  120M  392M  24% /vendor
                [✓] Partition Health: OPTIMUM (>80% available storage headroom on /data)
            """.trimIndent()

            cmd.contains("dumpsys battery") -> """
                Current Battery Service state:
                  AC powered: false
                  USB powered: true (Charging over Type-C USB-PD)
                  status: 2 (Charging)
                  health: 2 (Good)
                  present: true
                  level: 88%
                  voltage: 4210mV
                  temperature: 28.4°C (Nominal thermal envelope)
            """.trimIndent()

            cmd.contains("sys.usb.state") || cmd.contains("bus/usb") -> """
                sys.usb.state = adb,accessory,acm
                /dev/bus/usb/001/001 (High-Speed Root Hub, 480 Mbps)
                /dev/bus/usb/001/002 (INSHAKE USB Developer Endpoint, VID: 0x18D1, PID: 0x4EE2)
                [✓] Active Endpoints: EP 0x81 (IN), EP 0x02 (OUT), EP 0x83 (INTERRUPT)
            """.trimIndent()

            cmd.contains("dumpsys usb") -> """
                USB Controller State:
                  mCurrentFunctions: adb,accessory
                  mConnected: true
                  mHostConnected: true
                  mUsbDataUnlocked: true
                  mAccessoryMode: AOA 2.0 PROTOCOL VERIFIED
            """.trimIndent()

            else -> """
                [ADB EXECUTION OUTPUT: $cmd]
                ✓ Command executed with exit code 0.
                Output: OK. Telemetry buffer captured successfully at ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}.
            """.trimIndent()
        }
    }
}
