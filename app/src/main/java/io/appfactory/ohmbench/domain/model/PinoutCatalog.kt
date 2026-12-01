package io.appfactory.ohmbench.domain.model

data class PinSpec(
    val pinNumber: String,
    val name: String,
    val role: String,
)

data class PinoutCard(
    val id: String,
    val title: String,
    val packageType: String,
    val summary: String,
    val keyRatings: String,
    val pins: List<PinSpec>,
)

object PinoutCatalog {
    val allCards: List<PinoutCard> =
        listOf(
            PinoutCard(
                id = "ne555",
                title = "NE555 / LM555 Timer",
                packageType = "DIP-8 / SOIC-8",
                summary = "Precision astable oscillator & monostable pulse generator.",
                keyRatings = "Vcc: 4.5–16 V | Iout: ±200 mA | Threshold: 2/3 Vcc",
                pins =
                    listOf(
                        PinSpec("1", "GND", "Ground reference (0 V)"),
                        PinSpec("2", "TRIG", "Trigger input (active < 1/3 Vcc)"),
                        PinSpec("3", "OUT", "Push-pull output stage"),
                        PinSpec("4", "RESET", "Active-low reset (tie to Vcc if unused)"),
                        PinSpec("5", "CTRL", "Control voltage (decouple 10 nF to GND)"),
                        PinSpec("6", "THRES", "Threshold input (resets > 2/3 Vcc)"),
                        PinSpec("7", "DISCH", "Open-collector discharge transistor"),
                        PinSpec("8", "VCC", "Positive supply rail (+4.5 V to +16 V)"),
                    ),
            ),
            PinoutCard(
                id = "lm317",
                title = "LM317 Adjustable Regulator",
                packageType = "TO-220 (Front View)",
                summary = "1.25 V to 37 V linear positive voltage regulator (Vout = 1.25 × (1 + R2/R1)).",
                keyRatings = "Imax: 1.5 A | Vref: 1.25 V | Dropout: ~2.0 V",
                pins =
                    listOf(
                        PinSpec("1", "ADJ", "Adjustment pin (1.25 V below Vout)"),
                        PinSpec("2", "VOUT", "Regulated output (connected to metal tab)"),
                        PinSpec("3", "VIN", "Unregulated DC input (Vin >= Vout + 2.5 V)"),
                    ),
            ),
            PinoutCard(
                id = "78xx",
                title = "7805 / 78xx Fixed Regulator",
                packageType = "TO-220 (Front View)",
                summary = "Fixed positive linear regulator (+5 V, +9 V, +12 V rails).",
                keyRatings = "Imax: 1.0–1.5 A | Dropout: ~2.0 V | Tab: GND",
                pins =
                    listOf(
                        PinSpec("1", "IN", "Input voltage (0.33 µF bypass cap to GND)"),
                        PinSpec("2", "GND", "Ground reference (connected to metal tab)"),
                        PinSpec("3", "OUT", "Fixed regulated output (0.1 µF cap to GND)"),
                    ),
            ),
            PinoutCard(
                id = "mosfet_to220",
                title = "N-Channel MOSFET (IRLZ44N / IRF540)",
                packageType = "TO-220 (Front View)",
                summary = "Low-side logic-level or power switching transistor (G-D-S).",
                keyRatings = "Gate Pull-Down: 10 kΩ | Gate Series: 22–100 Ω | Tab: Drain",
                pins =
                    listOf(
                        PinSpec("1", "G", "Gate — voltage-controlled input (high-Z)"),
                        PinSpec("2", "D", "Drain — connect to load low-side (tab)"),
                        PinSpec("3", "S", "Source — connect to system GND"),
                    ),
            ),
            PinoutCard(
                id = "esp32",
                title = "ESP32 DevKitC Quick Header",
                packageType = "30/38-Pin Dual Row",
                summary = "3.3 V logic Wi-Fi/BLE MCU — avoid strapping pins on boot.",
                keyRatings = "Logic: 3.3 V ONLY | I2C: 21/22 | SPI: 18/19/23/5",
                pins =
                    listOf(
                        PinSpec("GPIO21", "SDA", "Default I2C Data (pull-up 4.7 kΩ to 3.3 V)"),
                        PinSpec("GPIO22", "SCL", "Default I2C Clock (pull-up 4.7 kΩ to 3.3 V)"),
                        PinSpec("GPIO18", "SCK", "VSPI Clock"),
                        PinSpec("GPIO23", "MOSI", "VSPI Master Out"),
                        PinSpec("GPIO19", "MISO", "VSPI Master In"),
                        PinSpec("GPIO34–39", "ADC1", "Input-only pins (no internal pull-ups)"),
                    ),
            ),
            PinoutCard(
                id = "arduino_uno",
                title = "Arduino Uno / Nano Header",
                packageType = "ATmega328P (5 V Logic)",
                summary = "Classic 5 V prototyping header for I2C, SPI, UART & PWM.",
                keyRatings = "Logic: 5.0 V | Imax/pin: 20 mA safe (40 mA abs)",
                pins =
                    listOf(
                        PinSpec("D0/D1", "RX/TX", "Hardware UART (disconnect during USB flash)"),
                        PinSpec("D3,5,6,9,10,11", "PWM", "8-bit Timer PWM outputs (~490 / 980 Hz)"),
                        PinSpec("D10–D13", "SPI", "SS(10), MOSI(11), MISO(12), SCK(13)"),
                        PinSpec("A4/A5", "I2C", "SDA (A4) and SCL (A5)"),
                        PinSpec("VIN", "7–12V", "Barrel jack / raw input to onboard 5 V LDO"),
                    ),
            ),
        )
}
