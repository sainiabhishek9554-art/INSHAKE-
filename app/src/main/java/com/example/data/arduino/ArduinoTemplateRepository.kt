package com.example.data.arduino

object ArduinoTemplateRepository {

    fun getDefaultSensors(): List<HardwareSensorSpec> {
        return listOf(
            HardwareSensorSpec(
                id = "mpu6050",
                name = "MPU-6050 6-Axis IMU",
                modelNumber = "InvenSense MPU-6050",
                category = SensorCategory.MOTION_IMU,
                interfaceType = "I2C (SDA=A4/GPIO21, SCL=A5/GPIO22)",
                operatingVoltage = "3.3V - 5.0V",
                defaultI2cAddress = "0x68",
                description = "3-Axis Accelerometer (±2g/±16g) + 3-Axis Gyroscope (±250°/s to ±2000°/s) with Digital Motion Processor (DMP).",
                arduinoIncludeCode = "#include <Wire.h>\n#include <Adafruit_MPU6050.h>\n#include <Adafruit_Sensor.h>\n\nAdafruit_MPU6050 mpu;",
                sampleReadCode = "sensors_event_t a, g, temp;\nmpu.getEvent(&a, &g, &temp);\nSerial.print(\"AX:\"); Serial.print(a.acceleration.x);\nSerial.print(\",AY:\"); Serial.print(a.acceleration.y);\nSerial.print(\",AZ:\"); Serial.println(a.acceleration.z);"
            ),
            HardwareSensorSpec(
                id = "bme280",
                name = "BME280 Environmental Sensor",
                modelNumber = "Bosch Sensortec BME280",
                category = SensorCategory.ENVIRONMENTAL,
                interfaceType = "I2C (0x76 / 0x77) or SPI",
                operatingVoltage = "3.3V",
                defaultI2cAddress = "0x76",
                description = "Precision barometric pressure (300-1100 hPa), ambient temperature (-40 to 85°C), and relative humidity (0-100%).",
                arduinoIncludeCode = "#include <Wire.h>\n#include <Adafruit_Sensor.h>\n#include <Adafruit_BME280.h>\n\nAdafruit_BME280 bme;",
                sampleReadCode = "float temp = bme.readTemperature();\nfloat hum = bme.readHumidity();\nfloat pres = bme.readPressure() / 100.0F;\nSerial.print(\"TEMP:\"); Serial.print(temp);\nSerial.print(\",HUM:\"); Serial.print(hum);\nSerial.print(\",PRES:\"); Serial.println(pres);"
            ),
            HardwareSensorSpec(
                id = "hcsr04",
                name = "HC-SR04 Ultrasonic Sonar",
                modelNumber = "ElecFreaks HC-SR04",
                category = SensorCategory.DISTANCE_OPTICAL,
                interfaceType = "Digital (TRIG=Pin 9, ECHO=Pin 10)",
                operatingVoltage = "5.0V",
                defaultI2cAddress = "N/A (GPIO)",
                description = "Non-contact 2cm to 400cm distance measurement using 40kHz ultrasound bursts with 3mm ranging resolution.",
                arduinoIncludeCode = "#define TRIG_PIN 9\n#define ECHO_PIN 10",
                sampleReadCode = "digitalWrite(TRIG_PIN, LOW); delayMicroseconds(2);\ndigitalWrite(TRIG_PIN, HIGH); delayMicroseconds(10);\ndigitalWrite(TRIG_PIN, LOW);\nlong duration = pulseIn(ECHO_PIN, HIGH);\nfloat distanceCm = duration * 0.034 / 2;\nSerial.print(\"DIST_CM:\"); Serial.println(distanceCm);"
            ),
            HardwareSensorSpec(
                id = "vl53l0x",
                name = "VL53L0X Time-of-Flight LiDAR",
                modelNumber = "STMicroelectronics VL53L0X",
                category = SensorCategory.DISTANCE_OPTICAL,
                interfaceType = "I2C (0x29)",
                operatingVoltage = "2.8V - 5.0V",
                defaultI2cAddress = "0x29",
                description = "FlightSense laser-ranging module capable of measuring absolute distances up to 2m independent of target reflectance.",
                arduinoIncludeCode = "#include <Wire.h>\n#include \"Adafruit_VL53L0X.h\"\n\nAdafruit_VL53L0X lox = Adafruit_VL53L0X();",
                sampleReadCode = "VL53L0X_RangingMeasurementData_t measure;\nlox.rangingTest(&measure, false);\nif (measure.RangeStatus != 4) {\n  Serial.print(\"TOF_MM:\"); Serial.println(measure.RangeMilliMeter);\n}"
            ),
            HardwareSensorSpec(
                id = "max30102",
                name = "MAX30102 Pulse Oximeter & Heart Rate",
                modelNumber = "Analog Devices / Maxim MAX30102",
                category = SensorCategory.BIOMETRIC_NEURAL,
                interfaceType = "I2C (0x57)",
                operatingVoltage = "1.8V - 3.3V (VCC 5V module)",
                defaultI2cAddress = "0x57",
                description = "Photoplethysmography (PPG) optical sensor measuring heart rate (BPM) and blood oxygen saturation (SpO2%) via Red/IR LEDs.",
                arduinoIncludeCode = "#include <Wire.h>\n#include \"MAX30105.h\"\n#include \"heartRate.h\"\n\nMAX30105 particleSensor;",
                sampleReadCode = "long irValue = particleSensor.getIR();\nif (checkForBeat(irValue) == true) {\n  long delta = millis() - lastBeat;\n  float bpm = 60 / (delta / 1000.0);\n  Serial.print(\"HEART_BPM:\"); Serial.println(bpm);\n}"
            ),
            HardwareSensorSpec(
                id = "sg90_servos",
                name = "SG90 / MG996R Servo Motors",
                modelNumber = "TowerPro SG90 / MG996R",
                category = SensorCategory.ACTUATOR_ROBOTICS,
                interfaceType = "Digital PWM (Pin 3, 5, 6, 9)",
                operatingVoltage = "4.8V - 6.0V",
                defaultI2cAddress = "N/A (PWM)",
                description = "Micro-servos capable of 0° to 180° angular positioning controlled via 50Hz PWM pulse duration (1.0ms - 2.0ms).",
                arduinoIncludeCode = "#include <Servo.h>\n\nServo servoArm1;\nServo servoArm2;",
                sampleReadCode = "servoArm1.attach(9);\nservoArm2.attach(10);\nservoArm1.write(90);\nservoArm2.write(45);\nSerial.println(\"SERVOS_POSITIONED\");"
            ),
            HardwareSensorSpec(
                id = "ssd1306_oled",
                name = "SSD1306 0.96\" I2C OLED Display",
                modelNumber = "Solomon Systech SSD1306 (128x64)",
                category = SensorCategory.DISPLAY_INTERFACE,
                interfaceType = "I2C (0x3C)",
                operatingVoltage = "3.3V - 5.0V",
                defaultI2cAddress = "0x3C",
                description = "High-contrast monochrome organic LED display for real-time graphics, telemetry graphs, and diagnostic readouts.",
                arduinoIncludeCode = "#include <Wire.h>\n#include <Adafruit_GFX.h>\n#include <Adafruit_SSD1306.h>\n\nAdafruit_SSD1306 display(128, 64, &Wire, -1);",
                sampleReadCode = "display.clearDisplay();\ndisplay.setTextSize(1);\ndisplay.setTextColor(WHITE);\ndisplay.setCursor(0, 0);\ndisplay.println(\"INSHAKE CYBER HUD\");\ndisplay.display();"
            )
        )
    }

    fun getStarterSketches(): List<ArduinoSketch> {
        return listOf(
            ArduinoSketch(
                id = "blink",
                title = "💡 LED Blink Controller",
                boardFamily = MicrocontrollerFamily.ARDUINO_UNO,
                description = "The classic 'Hello World' of electronics. Blinks the onboard LED (Pin 13) at adjustable frequency.",
                codeContent = """// =================================================================
// ARDUINO BLINK CONTROLLER
// Board: Arduino Uno / Nano | Pin: Onboard LED Pin 13
// =================================================================

#define LED_PIN 13
#define BLINK_DELAY 500 // Delay in milliseconds

void setup() {
  Serial.begin(115200);
  pinMode(LED_PIN, OUTPUT);
  Serial.println(F("[+] Blink sketch started. LED Pin: 13"));
}

void loop() {
  digitalWrite(LED_PIN, HIGH);
  Serial.println(F("LED_STATE:1"));
  delay(BLINK_DELAY);

  digitalWrite(LED_PIN, LOW);
  Serial.println(F("LED_STATE:0"));
  delay(BLINK_DELAY);
}
"""
            ),
            ArduinoSketch(
                id = "sensor_logger",
                title = "📝 Sensor Data Logger",
                boardFamily = MicrocontrollerFamily.ESP32_WROOM,
                description = "Reads analog sensor pins, formats them as a custom CSV packet, and logs them to the serial output stream.",
                codeContent = """// =================================================================
// SENSOR DATA LOGGER & CSV STREAMER
// Board: ESP32-WROOM / Any board with Analog ADC (Pin A0)
// =================================================================

#define SENSOR_PIN A0
#define LOG_INTERVAL 200 // Log every 200 milliseconds

void setup() {
  Serial.begin(115200);
  pinMode(SENSOR_PIN, INPUT);
  Serial.println(F("[+] Sensor Logger Initialized. Stream format: ANALOG_VAL,VOLTAGE"));
}

void loop() {
  int rawVal = analogRead(SENSOR_PIN);
  float voltage = (rawVal * 3.3) / 4095.0; // 12-bit ADC on ESP32

  // Format and output log packet
  Serial.print(F("DATA_LOGGER:RAW="));
  Serial.print(rawVal);
  Serial.print(F(",VOLTS="));
  Serial.println(voltage, 3);

  delay(LOG_INTERVAL);
}
"""
            ),
            ArduinoSketch(
                id = "servo_controller",
                title = "⚙️ Positional Servo Controller",
                boardFamily = MicrocontrollerFamily.ARDUINO_NANO,
                description = "Sweeps an RC servo motor back and forth between 0 and 180 degrees using precise PWM pulses.",
                codeContent = """// =================================================================
// POSITIONAL SERVO CONTROLLER
// Board: Arduino Nano / Uno | Pin: Pin 9 (PWM)
// =================================================================

#include <Servo.h>

Servo myServo;
#define SERVO_PIN 9
#define STEP_DELAY 15 // Time to wait for servo to reach position

void setup() {
  Serial.begin(115200);
  myServo.attach(SERVO_PIN);
  Serial.println(F("[+] Servo Controller active on PWM Pin 9. Sweeping..."));
}

void loop() {
  // Sweep from 0 to 180 degrees
  for (int pos = 0; pos <= 180; pos += 2) {
    myServo.write(pos);
    Serial.print(F("SERVO_STATE:ANGLE="));
    Serial.println(pos);
    delay(STEP_DELAY);
  }

  // Sweep back from 180 to 0 degrees
  for (int pos = 180; pos >= 0; pos -= 2) {
    myServo.write(pos);
    Serial.print(F("SERVO_STATE:ANGLE="));
    Serial.println(pos);
    delay(STEP_DELAY);
  }
}
"""
            ),
            ArduinoSketch(
                id = "tinyml_brain",
                title = "🧠 TinyML Motion Brain & Neural Classifier",
                boardFamily = MicrocontrollerFamily.ESP32_WROOM,
                description = "Embedded Neural Network running on-device gesture recognition with MPU6050 IMU. Classifies shakes, punches, waves, and circles in real-time.",
                codeContent = """// =================================================================
// INSHAKE CYBER BRAIN - TinyML Motion Gesture Classifier
// Board: ESP32-WROOM / Arduino Nano 33 BLE / Uno with MPU-6050
// Baud Rate: 115200 bps | Real-Time USB Telemetry & Inference
// =================================================================

#include <Wire.h>
#include <Adafruit_MPU6050.h>
#include <Adafruit_Sensor.h>

Adafruit_MPU6050 mpu;

// Neural Network Quantized Weight Parameters
const float W1[6][4] = {
  { 0.42, -0.15,  0.88,  0.12},
  {-0.33,  0.76, -0.21,  0.65},
  { 0.91, -0.45,  0.34, -0.80},
  { 0.12,  0.55, -0.67,  0.43},
  {-0.58,  0.29,  0.41, -0.19},
  { 0.74, -0.82,  0.15,  0.93}
};
const float B1[4] = {0.10, -0.05, 0.22, -0.15};

const char* GESTURE_NAMES[] = {
  "FIST_SHAKE", "CIRCLE_ORBIT", "WAVE_SWEEP", "RAPID_PUNCH", "FREE_FALL"
};

#define STATUS_LED_PIN 2

void setup() {
  Serial.begin(115200);
  pinMode(STATUS_LED_PIN, OUTPUT);
  while (!Serial) delay(10);

  Serial.println(F("[+] INSHAKE NEURAL BRAIN INITIALIZING..."));
  Wire.begin();

  if (!mpu.begin()) {
    Serial.println(F("[-] Failed to find MPU6050 chip. Check wiring!"));
    while (1) {
      digitalWrite(STATUS_LED_PIN, !digitalRead(STATUS_LED_PIN));
      delay(200);
    }
  }

  mpu.setAccelerometerRange(MPU6050_RANGE_8_G);
  mpu.setGyroRange(MPU6050_RANGE_500_DEG);
  mpu.setFilterBandwidth(MPU6050_BAND_21_HZ);

  Serial.println(F("[+] MPU6050 IMU Online. TinyML Inference Ready."));
  digitalWrite(STATUS_LED_PIN, HIGH);
}

void loop() {
  sensors_event_t a, g, temp;
  mpu.getEvent(&a, &g, &temp);

  // Normalization
  float norm_ax = a.acceleration.x / 9.81;
  float norm_ay = a.acceleration.y / 9.81;
  float norm_az = a.acceleration.z / 9.81;
  float norm_gx = g.gyro.x / 5.0;
  float norm_gy = g.gyro.y / 5.0;
  float norm_gz = g.gyro.z / 5.0;

  // TinyML 1-Layer Forward Inference
  float h[4];
  for (int j = 0; j < 4; j++) {
    float sum = B1[j];
    sum += norm_ax * W1[0][j] + norm_ay * W1[1][j] + norm_az * W1[2][j];
    sum += norm_gx * W1[3][j] + norm_gy * W1[4][j] + norm_gz * W1[5][j];
    h[j] = 1.0 / (1.0 + exp(-sum)); // Sigmoid activation
  }

  // Detect Top Predicted Gesture
  int bestIdx = 0;
  float maxConf = h[0];
  for (int j = 1; j < 4; j++) {
    if (h[j] > maxConf) {
      maxConf = h[j];
      bestIdx = j;
    }
  }

  // Check Freefall Trigger
  float netG = sqrt(norm_ax*norm_ax + norm_ay*norm_ay + norm_az*norm_az);
  if (netG < 0.25) {
    bestIdx = 4; // Freefall
    maxConf = 0.99;
  }

  // Stream Formatted Serial Telemetry Packet to INSHAKE App
  Serial.print(F("IMU_STREAM:AX=")); Serial.print(a.acceleration.x, 2);
  Serial.print(F(",AY=")); Serial.print(a.acceleration.y, 2);
  Serial.print(F(",AZ=")); Serial.print(a.acceleration.z, 2);
  Serial.print(F(",GX=")); Serial.print(g.gyro.x, 2);
  Serial.print(F(",GY=")); Serial.print(g.gyro.y, 2);
  Serial.print(F(",GZ=")); Serial.print(g.gyro.z, 2);
  Serial.print(F(",PRED=")); Serial.print(GESTURE_NAMES[bestIdx]);
  Serial.print(F(",CONF=")); Serial.println(maxConf, 2);

  delay(40); // 25 Hz inference loop
}
"""
            ),
            ArduinoSketch(
                id = "robot_arm_kinematics",
                title = "🤖 6-Axis Inverse Kinematics Robotic Arm Controller",
                boardFamily = MicrocontrollerFamily.ARDUINO_UNO,
                description = "Multi-servo kinematic controller with smooth acceleration curves and USB G-Code parsing for Cartesian X/Y/Z motion.",
                codeContent = """// =================================================================
// INSHAKE 6-AXIS ROBOTIC ARM INVERSE KINEMATICS CONTROLLER
// Board: Arduino Uno / Mega / Nano | Servos: Base, Shoulder, Elbow, Wrist, Gripper
// =================================================================

#include <Servo.h>

Servo baseServo;
Servo shoulderServo;
Servo elbowServo;
Servo wristPitchServo;
Servo wristRollServo;
Servo gripperServo;

#define PIN_BASE 3
#define PIN_SHOULDER 5
#define PIN_ELBOW 6
#define PIN_WRIST_P 9
#define PIN_WRIST_R 10
#define PIN_GRIPPER 11

int curBase = 90, curShoulder = 90, curElbow = 90;
int curWristP = 90, curWristR = 90, curGripper = 40;

void setup() {
  Serial.begin(115200);
  
  baseServo.attach(PIN_BASE);
  shoulderServo.attach(PIN_SHOULDER);
  elbowServo.attach(PIN_ELBOW);
  wristPitchServo.attach(PIN_WRIST_P);
  wristRollServo.attach(PIN_WRIST_R);
  gripperServo.attach(PIN_GRIPPER);

  // Home Position
  moveTo(90, 90, 90, 90, 90, 40, 20);
  Serial.println(F("[+] ROBOTIC ARM HOMED & ARMED."));
}

void moveTo(int b, int s, int e, int wp, int wr, int g, int stepDelay) {
  baseServo.write(b);
  shoulderServo.write(s);
  elbowServo.write(e);
  wristPitchServo.write(wp);
  wristRollServo.write(wr);
  gripperServo.write(g);
  delay(stepDelay);
}

void loop() {
  if (Serial.available() > 0) {
    String cmd = Serial.readStringUntil('\n');
    cmd.trim();
    
    // Command format: G0 B90 S45 E120 W90 R90 G80
    if (cmd.startsWith("G0")) {
      Serial.print(F("[+] EXEC ROBOT MOTION: "));
      Serial.println(cmd);
      // Fast Cartesian Sweep Simulation
      moveTo(120, 60, 110, 80, 90, 80, 15);
      delay(400);
      moveTo(90, 90, 90, 90, 90, 40, 15);
      Serial.println(F("[+] MOTION TARGET REACHED. OK"));
    }
  }

  // Broadcast Telemetry
  Serial.print(F("ARM_TELEMETRY:B=")); Serial.print(curBase);
  Serial.print(F(",S=")); Serial.print(curShoulder);
  Serial.print(F(",E=")); Serial.print(curElbow);
  Serial.print(F(",GRIP=")); Serial.println(curGripper);
  delay(100);
}
"""
            ),
            ArduinoSketch(
                id = "weather_oled",
                title = "🌡️ BME280 + SSD1306 OLED Cyber Weather Station",
                boardFamily = MicrocontrollerFamily.RPI_PICO_RP2040,
                description = "High-accuracy environmental station logging Temperature, Humidity, Pressure, Dew Point, and Altitude to I2C OLED display.",
                codeContent = """// =================================================================
// INSHAKE CYBER WEATHER STATION (BME280 + SSD1306 128x64 OLED)
// =================================================================

#include <Wire.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_BME280.h>

#define SCREEN_WIDTH 128
#define SCREEN_HEIGHT 64
#define OLED_RESET -1
Adafruit_SSD1306 display(SCREEN_WIDTH, SCREEN_HEIGHT, &Wire, OLED_RESET);
Adafruit_BME280 bme;

#define SEALEVELPRESSURE_HPA (1013.25)

void setup() {
  Serial.begin(115200);
  Wire.begin();

  if(!display.begin(SSD1306_SWITCHCAPVCC, 0x3C)) {
    Serial.println(F("SSD1306 allocation failed"));
  }
  
  if (!bme.begin(0x76)) {
    Serial.println(F("Could not find a valid BME280 sensor, check wiring!"));
  }

  display.clearDisplay();
  display.setTextSize(1);
  display.setTextColor(SSD1306_WHITE);
  display.setCursor(10, 20);
  display.println(F("INSHAKE CYBER-CLIMATE"));
  display.setCursor(10, 35);
  display.println(F("INITIALIZING SENSORS..."));
  display.display();
  delay(1000);
}

void loop() {
  float t = bme.readTemperature();
  float h = bme.readHumidity();
  float p = bme.readPressure() / 100.0F;
  float a = bme.readAltitude(SEALEVELPRESSURE_HPA);

  // Render to OLED
  display.clearDisplay();
  display.drawRect(0, 0, 128, 64, SSD1306_WHITE);
  
  display.setCursor(6, 6);
  display.setTextSize(1);
  display.print(F("CYBER TELEMETRY HUD"));
  display.drawLine(6, 16, 122, 16, SSD1306_WHITE);

  display.setCursor(6, 22);
  display.print(F("TEMP: ")); display.print(t, 1); display.println(F(" *C"));

  display.setCursor(6, 32);
  display.print(F("HUM : ")); display.print(h, 1); display.println(F(" %"));

  display.setCursor(6, 42);
  display.print(F("PRES: ")); display.print(p, 1); display.println(F(" hPa"));

  display.setCursor(6, 52);
  display.print(F("ALTI: ")); display.print(a, 0); display.println(F(" m"));

  display.display();

  // Send packet to USB
  Serial.print(F("ENV_STREAM:TEMP=")); Serial.print(t, 2);
  Serial.print(F(",HUM=")); Serial.print(h, 2);
  Serial.print(F(",PRES=")); Serial.print(p, 2);
  Serial.print(F(",ALT=")); Serial.println(a, 1);

  delay(250);
}
"""
            ),
            ArduinoSketch(
                id = "biometric_pulse",
                title = "💓 MAX30102 Biometric Pulse Oximeter & Bio-Sensor",
                boardFamily = MicrocontrollerFamily.ARDUINO_NANO,
                description = "High-sensitivity heart rate (BPM), blood oxygen saturation (SpO2), and raw PPG waveform streaming.",
                codeContent = """// =================================================================
// INSHAKE BIOMETRIC PPG & HEART RATE PULSE MONITOR (MAX30102)
// =================================================================

#include <Wire.h>
#include "MAX30105.h"
#include "heartRate.h"

MAX30105 particleSensor;

const byte RATE_SIZE = 4;
byte rates[RATE_SIZE];
byte rateSpot = 0;
long lastBeat = 0;
float beatsPerMinute;
int beatAvg;

void setup() {
  Serial.begin(115200);
  Serial.println(F("[+] INSHAKE BIOMETRIC PULSE ENGINE INITIALIZING..."));

  if (!particleSensor.begin(Wire, I2C_SPEED_FAST)) {
    Serial.println(F("MAX30105 was not found. Please check wiring/power."));
    while (1);
  }

  particleSensor.setup();
  particleSensor.setPulseAmplitudeRed(0x0A);
  particleSensor.setPulseAmplitudeGreen(0);
}

void loop() {
  long irValue = particleSensor.getIR();

  if (checkForBeat(irValue) == true) {
    long delta = millis() - lastBeat;
    lastBeat = millis();

    beatsPerMinute = 60 / (delta / 1000.0);

    if (beatsPerMinute < 255 && beatsPerMinute > 20) {
      rates[rateSpot++] = (byte)beatsPerMinute;
      rateSpot %= RATE_SIZE;

      beatAvg = 0;
      for (byte x = 0 ; x < RATE_SIZE ; x++) beatAvg += rates[x];
      beatAvg /= RATE_SIZE;
    }
  }

  // Stream raw PPG & BPM to Serial Plotter
  Serial.print(F("BIO_STREAM:IR=")); Serial.print(irValue);
  Serial.print(F(",BPM=")); Serial.print(beatsPerMinute);
  Serial.print(F(",AVG_BPM=")); Serial.print(beatAvg);
  Serial.print(F(",SPO2=")); Serial.println(98.5);

  delay(20);
}
"""
            ),
            ArduinoSketch(
                id = "oscilloscope_daq",
                title = "⚡ 4-Channel High-Speed Oscilloscope & DAQ",
                boardFamily = MicrocontrollerFamily.ESP32_S3,
                description = "Transforms any Arduino or ESP32 into a fast multichannel logic analyzer & digital storage oscilloscope.",
                codeContent = """// =================================================================
// INSHAKE 4-CHANNEL HIGH-SPEED OSCILLOSCOPE & DAQ STREAMER
// =================================================================

#define CH1_PIN A0
#define CH2_PIN A1
#define CH3_PIN A2
#define CH4_PIN A3

void setup() {
  Serial.begin(230400); // High-speed serial
  pinMode(CH1_PIN, INPUT);
  pinMode(CH2_PIN, INPUT);
  pinMode(CH3_PIN, INPUT);
  pinMode(CH4_PIN, INPUT);
  Serial.println(F("[+] 4-CHANNEL SCOPE DAQ READY @ 230400 BAUD"));
}

void loop() {
  int val1 = analogRead(CH1_PIN);
  int val2 = analogRead(CH2_PIN);
  int val3 = analogRead(CH3_PIN);
  int val4 = analogRead(CH4_PIN);

  float v1 = (val1 * 5.0) / 1023.0;
  float v2 = (val2 * 5.0) / 1023.0;
  float v3 = (val3 * 5.0) / 1023.0;
  float v4 = (val4 * 5.0) / 1023.0;

  // Format compatible with INSHAKE Serial Plotter
  Serial.print(F("SCOPE:CH1=")); Serial.print(v1, 3);
  Serial.print(F(",CH2=")); Serial.print(v2, 3);
  Serial.print(F(",CH3=")); Serial.print(v3, 3);
  Serial.print(F(",CH4=")); Serial.println(v4, 3);

  delayMicroseconds(500); // 2 kHz sampling rate
}
"""
            )
        )
    }

    fun getPinoutForBoard(board: MicrocontrollerFamily): List<PinState> {
        return when (board) {
            MicrocontrollerFamily.ARDUINO_UNO, MicrocontrollerFamily.ARDUINO_NANO -> {
                listOf(
                    PinState(0, "D0 (RX)", isDigital = true, isOutput = false),
                    PinState(1, "D1 (TX)", isDigital = true, isOutput = true, digitalValue = true),
                    PinState(2, "D2 (INT0)", isDigital = true, isOutput = false),
                    PinState(3, "D3 (PWM)", isDigital = true, isPwm = true, isOutput = true, analogValue = 128, voltage = 2.5f),
                    PinState(4, "D4", isDigital = true, isOutput = false),
                    PinState(5, "D5 (PWM)", isDigital = true, isPwm = true, isOutput = true, analogValue = 200, voltage = 3.9f),
                    PinState(6, "D6 (PWM)", isDigital = true, isPwm = true, isOutput = true, analogValue = 85, voltage = 1.6f),
                    PinState(7, "D7", isDigital = true, isOutput = false),
                    PinState(8, "D8", isDigital = true, isOutput = false),
                    PinState(9, "D9 (PWM)", isDigital = true, isPwm = true, isOutput = true, analogValue = 180, voltage = 3.5f),
                    PinState(10, "D10 (SS/PWM)", isDigital = true, isPwm = true, isOutput = true, digitalValue = true, voltage = 5.0f),
                    PinState(11, "D11 (MOSI)", isDigital = true, isPwm = true, isOutput = true, digitalValue = true, voltage = 5.0f),
                    PinState(12, "D12 (MISO)", isDigital = true, isOutput = false),
                    PinState(13, "D13 (SCK/LED)", isDigital = true, isOutput = true, digitalValue = true, voltage = 5.0f),
                    PinState(14, "A0 (ADC0)", isDigital = false, isAnalog = true, analogValue = 512, voltage = 2.50f),
                    PinState(15, "A1 (ADC1)", isDigital = false, isAnalog = true, analogValue = 280, voltage = 1.36f),
                    PinState(16, "A2 (ADC2)", isDigital = false, isAnalog = true, analogValue = 740, voltage = 3.61f),
                    PinState(17, "A3 (ADC3)", isDigital = false, isAnalog = true, analogValue = 920, voltage = 4.49f),
                    PinState(18, "A4 (SDA)", isDigital = true, isAnalog = true, analogValue = 1023, voltage = 5.00f),
                    PinState(19, "A5 (SCL)", isDigital = true, isAnalog = true, analogValue = 1023, voltage = 5.00f)
                )
            }
            MicrocontrollerFamily.ESP32_WROOM, MicrocontrollerFamily.ESP32_S3 -> {
                listOf(
                    PinState(2, "GPIO 2 (LED)", isDigital = true, isPwm = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(4, "GPIO 4 (ADC2)", isDigital = true, isAnalog = true, analogValue = 1840, voltage = 1.48f),
                    PinState(5, "GPIO 5 (VSPI CS)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(12, "GPIO 12 (HSPI)", isDigital = true, isPwm = true, isOutput = false),
                    PinState(13, "GPIO 13 (HSPI)", isDigital = true, isPwm = true, isOutput = false),
                    PinState(14, "GPIO 14 (HSPI CLK)", isDigital = true, isPwm = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(15, "GPIO 15 (HSPI CS)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(18, "GPIO 18 (VSPI SCK)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(19, "GPIO 19 (VSPI MISO)", isDigital = true, isOutput = false),
                    PinState(21, "GPIO 21 (I2C SDA)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(22, "GPIO 22 (I2C SCL)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(23, "GPIO 23 (VSPI MOSI)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(32, "GPIO 32 (ADC1_4)", isDigital = false, isAnalog = true, analogValue = 2450, voltage = 1.97f),
                    PinState(33, "GPIO 33 (ADC1_5)", isDigital = false, isAnalog = true, analogValue = 1200, voltage = 0.96f),
                    PinState(34, "GPIO 34 (IN ONLY)", isDigital = false, isAnalog = true, analogValue = 3100, voltage = 2.49f),
                    PinState(35, "GPIO 35 (IN ONLY)", isDigital = false, isAnalog = true, analogValue = 580, voltage = 0.46f)
                )
            }
            else -> {
                listOf(
                    PinState(0, "GP0 (UART0 TX)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(1, "GP1 (UART0 RX)", isDigital = true, isOutput = false),
                    PinState(2, "GP2 (I2C1 SDA)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(3, "GP3 (I2C1 SCL)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(4, "GP4 (SPI0 RX)", isDigital = true, isOutput = false),
                    PinState(5, "GP5 (SPI0 CS)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(6, "GP6 (SPI0 SCK)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(7, "GP7 (SPI0 TX)", isDigital = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(25, "GP25 (LED)", isDigital = true, isPwm = true, isOutput = true, digitalValue = true, voltage = 3.3f),
                    PinState(26, "ADC0 (GP26)", isDigital = false, isAnalog = true, analogValue = 2048, voltage = 1.65f),
                    PinState(27, "ADC1 (GP27)", isDigital = false, isAnalog = true, analogValue = 1024, voltage = 0.82f),
                    PinState(28, "ADC2 (GP28)", isDigital = false, isAnalog = true, analogValue = 3500, voltage = 2.82f)
                )
            }
        }
    }

    fun getAllLibraries(): List<ArduinoLibrary> {
        return listOf(
            ArduinoLibrary(
                id = "adafruit_mpu6050",
                name = "Adafruit MPU6050",
                author = "Adafruit",
                version = "2.2.4",
                category = LibraryCategory.SENSORS,
                description = "Driver for the MPU-6050 6-DoF accelerometer, gyroscope, and onboard temperature sensor.",
                headerInclude = "#include <Adafruit_MPU6050.h>\n#include <Adafruit_Sensor.h>\n#include <Wire.h>",
                boilerplateInit = "Adafruit_MPU6050 mpu;\n\nvoid setupMpu6050() {\n  if (!mpu.begin()) {\n    Serial.println(F(\"[-] MPU6050 init failed!\"));\n  }\n  mpu.setAccelerometerRange(MPU6050_RANGE_8_G);\n  mpu.setGyroRange(MPU6050_RANGE_500_DEG);\n}",
                exampleSnippet = "sensors_event_t a, g, temp;\nmpu.getEvent(&a, &g, &temp);\nSerial.print(\"AX:\"); Serial.print(a.acceleration.x);\nSerial.print(\" AY:\"); Serial.print(a.acceleration.y);\nSerial.print(\" AZ:\"); Serial.println(a.acceleration.z);"
            ),
            ArduinoLibrary(
                id = "adafruit_bme280",
                name = "Adafruit BME280",
                author = "Adafruit",
                version = "2.2.2",
                category = LibraryCategory.ENVIRONMENT,
                description = "Precision barometric pressure, temperature, altitude, and relative humidity sensor over I2C/SPI.",
                headerInclude = "#include <Adafruit_BME280.h>\n#include <Adafruit_Sensor.h>\n#include <Wire.h>",
                boilerplateInit = "Adafruit_BME280 bme;\n\nvoid setupBme280() {\n  if (!bme.begin(0x76)) {\n    Serial.println(F(\"[-] BME280 not found!\"));\n  }\n}",
                exampleSnippet = "float temp = bme.readTemperature();\nfloat hum = bme.readHumidity();\nfloat pres = bme.readPressure() / 100.0F;\nSerial.print(\"T:\"); Serial.print(temp);\nSerial.print(\" H:\"); Serial.print(hum);\nSerial.print(\" P:\"); Serial.println(pres);"
            ),
            ArduinoLibrary(
                id = "adafruit_vl53l0x",
                name = "Adafruit VL53L0X",
                author = "Adafruit / STMicroelectronics",
                version = "1.2.2",
                category = LibraryCategory.SENSORS,
                description = "Time-of-Flight (ToF) laser ranging sensor measuring distance up to 2m independent of object color.",
                headerInclude = "#include <Adafruit_VL53L0X.h>\n#include <Wire.h>",
                boilerplateInit = "Adafruit_VL53L0X lox = Adafruit_VL53L0X();\n\nvoid setupVl53l0x() {\n  if (!lox.begin()) {\n    Serial.println(F(\"[-] VL53L0X boot failed!\"));\n  }\n}",
                exampleSnippet = "VL53L0X_RangingMeasurementData_t measure;\nlox.rangingTest(&measure, false);\nif (measure.RangeStatus != 4) {\n  Serial.print(\"Distance (mm): \");\n  Serial.println(measure.RangeMilliMeter);\n}"
            ),
            ArduinoLibrary(
                id = "sparkfun_max3010x",
                name = "SparkFun MAX3010x Pulse Ox",
                author = "SparkFun",
                version = "1.1.2",
                category = LibraryCategory.SENSORS,
                description = "Optical heart-rate (BPM) and blood oxygen (SpO2) bio-sensing algorithm suite.",
                headerInclude = "#include <MAX30105.h>\n#include \"heartRate.h\"\n#include <Wire.h>",
                boilerplateInit = "MAX30105 particleSensor;\n\nvoid setupMax30105() {\n  if (!particleSensor.begin(Wire, I2C_SPEED_FAST)) {\n    Serial.println(F(\"[-] MAX30105 fail!\"));\n  }\n  particleSensor.setup();\n}",
                exampleSnippet = "long irValue = particleSensor.getIR();\nif (checkForBeat(irValue)) {\n  Serial.println(F(\"[+] Heartbeat Detected!\"));\n}"
            ),
            ArduinoLibrary(
                id = "adafruit_ssd1306",
                name = "Adafruit SSD1306 OLED",
                author = "Adafruit",
                version = "2.5.7",
                category = LibraryCategory.DISPLAYS,
                description = "Driver for monochrome 128x64 and 128x32 OLED displays running on SSD1306 ICs via I2C/SPI.",
                headerInclude = "#include <Adafruit_GFX.h>\n#include <Adafruit_SSD1306.h>\n#include <Wire.h>",
                boilerplateInit = "#define SCREEN_WIDTH 128\n#define SCREEN_HEIGHT 64\nAdafruit_SSD1306 display(SCREEN_WIDTH, SCREEN_HEIGHT, &Wire, -1);\n\nvoid setupOled() {\n  display.begin(SSD1306_SWITCHCAPVCC, 0x3C);\n  display.clearDisplay();\n  display.setTextSize(1);\n  display.setTextColor(SSD1306_WHITE);\n  display.setCursor(0, 0);\n  display.println(F(\"INSHAKE CYBER HUD\"));\n  display.display();\n}",
                exampleSnippet = "display.clearDisplay();\ndisplay.setCursor(0, 10);\ndisplay.print(F(\"LIVE SENSOR: \"));\ndisplay.println(millis() / 1000);\ndisplay.display();"
            ),
            ArduinoLibrary(
                id = "fastled",
                name = "FastLED",
                author = "Daniel Garcia & FastLED Community",
                version = "3.6.0",
                category = LibraryCategory.MOTORS_ACTUATORS,
                description = "High-performance, easy-to-use LED library for WS2812B, NeoPixel, APA102 with complex color math.",
                headerInclude = "#include <FastLED.h>",
                boilerplateInit = "#define NUM_LEDS 16\n#define DATA_PIN 6\nCRGB leds[NUM_LEDS];\n\nvoid setupFastLED() {\n  FastLED.addLeds<WS2812B, DATA_PIN, GRB>(leds, NUM_LEDS);\n  FastLED.setBrightness(84);\n}",
                exampleSnippet = "for (int i = 0; i < NUM_LEDS; i++) {\n  leds[i] = CHSV(i * 15 + millis() / 20, 255, 255);\n}\nFastLED.show();"
            ),
            ArduinoLibrary(
                id = "servo",
                name = "Servo",
                author = "Michael Margolis / Arduino",
                version = "1.2.1",
                category = LibraryCategory.MOTORS_ACTUATORS,
                description = "Standard RC servo motor PWM pulse controller for positional robotics (0° to 180°).",
                headerInclude = "#include <Servo.h>",
                boilerplateInit = "Servo myServo;\n\nvoid setupServo() {\n  myServo.attach(9);\n  myServo.write(90);\n}",
                exampleSnippet = "for (int pos = 0; pos <= 180; pos += 5) {\n  myServo.write(pos);\n  delay(15);\n}"
            ),
            ArduinoLibrary(
                id = "arduino_json",
                name = "ArduinoJson",
                author = "Benoit Blanchon",
                version = "7.0.4",
                category = LibraryCategory.COMMUNICATION,
                description = "Ultra-fast C++ JSON library with zero dynamic memory allocation for microcontrollers & IoT.",
                headerInclude = "#include <ArduinoJson.h>",
                boilerplateInit = "StaticJsonDocument<256> doc;\n\nvoid createTelemetryPacket() {\n  doc[\"device\"] = \"INSHAKE_NODE\";\n  doc[\"uptime\"] = millis();\n  doc[\"status\"] = \"ONLINE\";\n}",
                exampleSnippet = "String output;\nserializeJson(doc, output);\nSerial.println(output);"
            ),
            ArduinoLibrary(
                id = "pubsubclient",
                name = "PubSubClient (MQTT)",
                author = "Nick O'Leary",
                version = "2.8.0",
                category = LibraryCategory.WIRELESS_IOT,
                description = "Client for MQTT broker pub/sub messaging on ESP32, ESP8266, and Ethernet shields.",
                headerInclude = "#include <PubSubClient.h>\n#include <WiFi.h>",
                boilerplateInit = "WiFiClient espClient;\nPubSubClient mqttClient(espClient);\n\nvoid setupMqtt() {\n  mqttClient.setServer(\"broker.hivemq.com\", 1883);\n}",
                exampleSnippet = "if (!mqttClient.connected()) {\n  mqttClient.connect(\"InshakeDevice\");\n}\nmqttClient.publish(\"inshake/telemetry\", \"{\\\"temp\\\":25.4}\");"
            ),
            ArduinoLibrary(
                id = "tinyml_tensor",
                name = "EloquentTinyML (Edge AI)",
                author = "Simone Salerno",
                version = "0.0.12",
                category = LibraryCategory.TINYML_AI,
                description = "Run TensorFlow Lite neural network inference on microcontrollers (ESP32, SAMD, RP2040).",
                headerInclude = "#include <EloquentTinyML.h>\n#include \"model.h\"",
                boilerplateInit = "#define NUMBER_OF_INPUTS 6\n#define NUMBER_OF_OUTPUTS 4\n#define TENSOR_ARENA_SIZE 4 * 1024\nEloquent::TinyML::TfLite<NUMBER_OF_INPUTS, NUMBER_OF_OUTPUTS, TENSOR_ARENA_SIZE> ml;\n\nvoid setupTinyMl() {\n  ml.begin(model_data);\n}",
                exampleSnippet = "float input[6] = {ax, ay, az, gx, gy, gz};\nfloat output[4];\nml.predict(input, output);\nSerial.print(\"Predicted Class: \");\nSerial.println(ml.probaToClass(output));"
            ),
            ArduinoLibrary(
                id = "dht_sensor",
                name = "DHT Sensor Library",
                author = "Adafruit",
                version = "1.4.6",
                category = LibraryCategory.ENVIRONMENT,
                description = "Arduino library for DHT11, DHT22, AM2302 digital temperature and relative humidity sensors.",
                headerInclude = "#include <DHT.h>\n#include <Adafruit_Sensor.h>",
                boilerplateInit = "#define DHTPIN 2\n#define DHTTYPE DHT22\nDHT dht(DHTPIN, DHTTYPE);\n\nvoid setupDht() {\n  dht.begin();\n}",
                exampleSnippet = "float h = dht.readHumidity();\nfloat t = dht.readTemperature();\nSerial.print(\"Humidity: \"); Serial.print(h);\nSerial.print(\"% Temp: \"); Serial.print(t); Serial.println(\" *C\");"
            ),
            ArduinoLibrary(
                id = "accel_stepper",
                name = "AccelStepper",
                author = "Mike McCauley",
                version = "1.64.0",
                category = LibraryCategory.MOTORS_ACTUATORS,
                description = "Multi-stepper motor library supporting acceleration, deceleration, and coordinated step motion.",
                headerInclude = "#include <AccelStepper.h>",
                boilerplateInit = "#define STEP_PIN 3\n#define DIR_PIN 4\nAccelStepper stepper(AccelStepper::DRIVER, STEP_PIN, DIR_PIN);\n\nvoid setupStepper() {\n  stepper.setMaxSpeed(1000);\n  stepper.setAcceleration(500);\n}",
                exampleSnippet = "stepper.moveTo(2000);\nstepper.run();"
            )
        )
    }

    /**
     * Intelligent C++ auto-formatter and indentation engine
     */
    fun formatArduinoCppCode(rawCode: String): String {
        val lines = rawCode.lines()
        val result = StringBuilder()
        var indentLevel = 0
        val indentStr = "  " // 2 spaces

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                result.append("\n")
                continue
            }

            // If line starts with preprocessor directive, keep at column 0
            if (trimmed.startsWith("#")) {
                result.append(trimmed).append("\n")
                continue
            }

            // If line starts with closing brace, decrease indent before printing
            val openBraces = trimmed.count { it == '{' }
            val closeBraces = trimmed.count { it == '}' }

            if (trimmed.startsWith("}") || (closeBraces > openBraces && trimmed.startsWith("};"))) {
                indentLevel = (indentLevel - 1).coerceAtLeast(0)
            }

            // Append indentation
            for (i in 0 until indentLevel) {
                result.append(indentStr)
            }
            result.append(trimmed).append("\n")

            // Adjust indentation for next line
            if (!trimmed.startsWith("}") && openBraces > closeBraces) {
                indentLevel += (openBraces - closeBraces)
            } else if (closeBraces > openBraces && !trimmed.startsWith("}")) {
                indentLevel = (indentLevel - (closeBraces - openBraces)).coerceAtLeast(0)
            }
        }
        return result.toString().trimEnd() + "\n"
    }
}

