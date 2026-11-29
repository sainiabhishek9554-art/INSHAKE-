package com.example.data.arduino

import androidx.compose.ui.graphics.Color

enum class MicrocontrollerFamily(val displayName: String, val architecture: String, val flashKb: Int, val sramKb: Int, val clockMhz: Int) {
    ARDUINO_UNO("Arduino Uno R3/R4", "AVR ATmega328P / RA4M1", 32, 2, 16),
    ARDUINO_NANO("Arduino Nano", "AVR ATmega328P", 32, 2, 16),
    ESP32_WROOM("ESP32-WROOM Dual-Core", "Xtensa LX6 32-bit (Wi-Fi + BLE)", 4096, 520, 240),
    ESP32_S3("ESP32-S3 AI/TinyML", "Xtensa LX7 + Vector AI Ext", 8192, 512, 240),
    ESP8266_NODEMCU("ESP8266 NodeMCU", "Tensilica L106 Wi-Fi", 4096, 80, 80),
    RPI_PICO_RP2040("Raspberry Pi Pico", "Dual ARM Cortex-M0+", 2048, 264, 133),
    STM32_BLUEPILL("STM32 BluePill (F103C8)", "ARM Cortex-M3", 64, 20, 72),
    TEENSY_41("Teensy 4.1 High-Speed", "ARM Cortex-M7", 8192, 1024, 600)
}

enum class SensorCategory(val label: String, val iconEmoji: String) {
    MOTION_IMU("Motion & Inertial (IMU)", "🧭"),
    ENVIRONMENTAL("Environmental & Climate", "🌡️"),
    DISTANCE_OPTICAL("Distance & LiDAR", "📡"),
    BIOMETRIC_NEURAL("Biometric & Bio-Potential", "🧠"),
    ACTUATOR_ROBOTICS("Robotics & Actuators", "🤖"),
    DISPLAY_INTERFACE("Displays & Interfaces", "📟")
}

data class HardwareSensorSpec(
    val id: String,
    val name: String,
    val modelNumber: String,
    val category: SensorCategory,
    val interfaceType: String, // I2C, SPI, UART, ANALOG, DIGITAL_PWM
    val operatingVoltage: String,
    val defaultI2cAddress: String = "0x68",
    val description: String,
    val arduinoIncludeCode: String,
    val sampleReadCode: String
)

data class LiveImuReading(
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 9.81f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val tempC: Float = 26.5f
)

data class LiveEnvironmentReading(
    val tempC: Float = 24.8f,
    val humidityPercent: Float = 55.2f,
    val pressureHpa: Float = 1013.25f,
    val altitudeMeters: Float = 210.0f,
    val gasAirQualityPpm: Float = 42.0f
)

data class LiveDistanceReading(
    val ultrasonicCm: Float = 34.5f,
    val tofLidarMm: Int = 345,
    val pirMotionDetected: Boolean = false,
    val radarProximity: Float = 0.82f
)

data class LiveBiometricReading(
    val bpmHeartRate: Int = 74,
    val spo2Percent: Int = 98,
    val emgMusclePotentialMv: Float = 1.45f,
    val rawPpgSignal: Float = 0.65f
)

data class LiveActuatorState(
    val servo1Angle: Int = 90,
    val servo2Angle: Int = 45,
    val stepperPositionSteps: Int = 200,
    val dcMotor1Pwm: Int = 180,
    val dcMotor2Pwm: Int = 180,
    val neoPixelColorHex: Long = 0xFF00E5FF,
    val neoPixelBrightness: Int = 85,
    val neoPixelMode: String = "RAINBOW_CYCLE",
    val oledScreenText: String = "INSHAKE CYBER v4.0\nSYSTEM: ARMED\nBAUD: 115200\nTEMP: 24.8 C"
)

data class PinState(
    val pinNumber: Int,
    val label: String,
    val isDigital: Boolean = true,
    val isPwm: Boolean = false,
    val isAnalog: Boolean = false,
    val isOutput: Boolean = false,
    val digitalValue: Boolean = false,
    val analogValue: Int = 0, // 0-1023 (10-bit) or 0-4095 (12-bit)
    val voltage: Float = 0.0f
)

data class MotionSampleFrame(
    val timestampMs: Long,
    val ax: Float,
    val ay: Float,
    val az: Float,
    val gx: Float,
    val gy: Float,
    val gz: Float
)

data class MotionGestureClass(
    val id: String,
    val name: String,
    val emoji: String,
    val description: String,
    val recordedSamples: List<List<MotionSampleFrame>> = emptyList(),
    val triggerAction: String = "LOG_EVENT"
)

data class TinyMlBrainModel(
    val modelName: String = "MotionGestureClassifier",
    val gestureClasses: List<MotionGestureClass> = defaultGestureClasses(),
    val isTraining: Boolean = false,
    val currentEpoch: Int = 0,
    val totalEpochs: Int = 50,
    val trainingLoss: Float = 0.085f,
    val accuracyPercent: Float = 96.4f,
    val lossHistory: List<Float> = listOf(0.92f, 0.74f, 0.58f, 0.41f, 0.28f, 0.19f, 0.12f, 0.085f),
    val lastTrainedTimestamp: String = "Ready for Training",
    val generatedCppHeader: String = "",
    val activeInferenceClass: String = "IDLE / NEUTRAL",
    val activeInferenceConfidence: Float = 0.98f
)

data class ArduinoSketch(
    val id: String,
    val title: String,
    val boardFamily: MicrocontrollerFamily,
    val codeContent: String,
    val isCompiled: Boolean = false,
    val isFlashed: Boolean = false,
    val flashUsageBytes: Int = 4120,
    val ramUsageBytes: Int = 340,
    val description: String = ""
)

enum class LibraryCategory(val displayName: String, val emoji: String) {
    ALL("All Libraries", "📦"),
    SENSORS("Sensors & IMU", "🧭"),
    ENVIRONMENT("Climate & Gas", "🌡️"),
    DISPLAYS("Displays & OLED", "📟"),
    MOTORS_ACTUATORS("Servos & Motors", "⚙️"),
    WIRELESS_IOT("Wi-Fi, BLE & MQTT", "📡"),
    TINYML_AI("TinyML & Edge AI", "🧠"),
    COMMUNICATION("Bus & Protocols", "🔌"),
    STORAGE_AUDIO("Storage & Sound", "💾")
}

data class ArduinoLibrary(
    val id: String,
    val name: String,
    val author: String,
    val version: String,
    val category: LibraryCategory,
    val description: String,
    val headerInclude: String,
    val boilerplateInit: String,
    val exampleSnippet: String,
    val isInstalled: Boolean = true,
    val officialUrl: String = "https://github.com/arduino-libraries"
)

enum class UsbChipsetDriver(val chipset: String, val vendorId: Int, val productId: Int, val description: String) {
    CH340G("CH340G / CH341", 0x1A86, 0x7523, "WCH USB-to-Serial Chipset (Arduino Uno/Nano Clones)"),
    CP2102("CP2102 / CP2104", 0x10C4, 0xEA60, "Silicon Labs CP210x (ESP32 DevKit, NodeMCU)"),
    FTDI_FT232R("FTDI FT232R", 0x0403, 0x6001, "Future Technology Devices UART (Official Nano/Duemilanove)"),
    ATMEGA16U2("ATmega16U2 (CDC-ACM)", 0x2341, 0x0043, "Arduino Official AVR USB Core (Uno R3 / Mega 2560)"),
    ESP32_S3_OTG("ESP32-S3 Native USB-JTAG", 0x303A, 0x1001, "Espressif USB-JTAG / Serial Console CDC"),
    RP2040_PICOBOOT("RP2040 Picoboot / CDC", 0x2E8A, 0x000A, "Raspberry Pi Foundation USB CDC Serial"),
    STM32_VCP("STM32 Virtual COM Port", 0x0483, 0x5740, "STMicroelectronics DFU / CDC Virtual COM Port")
}

enum class UploadProtocol(val protocolName: String, val defaultBaud: Int, val handshakeCode: String) {
    STK500_V1("STK500v1 (Optiboot AVR)", 115200, "0x30 0x20"),
    STK500_V2("STK500v2 (Arduino Mega)", 115200, "0x1B 0x01"),
    ESPTOOL_SLIP("ESP-ROM Bootloader (esptool)", 921600, "0xC0 0x00 0x08"),
    PICOBOOT_UF2("RP2040 Picoboot CDC", 115200, "CDC_DTR_PULSE"),
    STM32_UART_BL("STM32 System Memory Bootloader", 115200, "0x7F ACK")
}

data class CompilationResult(
    val isSuccess: Boolean,
    val errorMessage: String = "",
    val flashUsedBytes: Int = 0,
    val flashTotalBytes: Int = 32768,
    val ramUsedBytes: Int = 0,
    val ramTotalBytes: Int = 2048,
    val buildDurationMs: Long = 0,
    val compilerLog: String = ""
)

enum class UsbBaudRate(val rate: Int) {
    BAUD_9600(9600),
    BAUD_19200(19200),
    BAUD_38400(38400),
    BAUD_57600(57600),
    BAUD_115200(115200),
    BAUD_230400(230400),
    BAUD_921600(921600)
}

fun defaultGestureClasses(): List<MotionGestureClass> {
    return listOf(
        MotionGestureClass("g_shake", "Fist Shake / Pump", "✊", "Fast reciprocating vertical or lateral shake acceleration", triggerAction = "FIRE_LASER / SERVO_SWEEP"),
        MotionGestureClass("g_circle", "Circle Orbit Motion", "🔄", "Continuous circular 360-degree rotation of the sensor", triggerAction = "ROTARY_STEPPER_ORBIT"),
        MotionGestureClass("g_wave", "Wave Left-Right", "👋", "Smooth left-to-right horizontal sweeping gesture", triggerAction = "CHANGE_OLED_PAGE"),
        MotionGestureClass("g_punch", "Rapid Forward Punch", "🥊", "High-G sudden forward acceleration impulse", triggerAction = "MOTOR_TURBO_BURST"),
        MotionGestureClass("g_drop", "Freefall / Drop Alert", "🪂", "Zero-G freefall state detection (< 0.2g net acceleration)", triggerAction = "EMERGENCY_SHUTDOWN"),
        MotionGestureClass("g_tilt", "Tilt Upward / Downward", "📐", "Static or dynamic tilt pitch angle exceeding 45 degrees", triggerAction = "ROBOT_PITCH_CONTROL")
    )
}
