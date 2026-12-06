package io.appfactory.ohmbench.domain.model

import androidx.annotation.StringRes
import io.appfactory.ohmbench.R

data class PinSpec(val pinNumber: String, val name: String, val role: String)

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

    private val titleResMap: Map<String, Int> =
        mapOf(
            "ne555" to R.string.pinout_ne555_title,
            "lm317" to R.string.pinout_lm317_title,
            "78xx" to R.string.pinout_78xx_title,
            "mosfet_to220" to R.string.pinout_mosfet_title,
            "esp32" to R.string.pinout_esp32_title,
            "arduino_uno" to R.string.pinout_arduino_title,
        )

    private val summaryResMap: Map<String, Int> =
        mapOf(
            "ne555" to R.string.pinout_ne555_summary,
            "lm317" to R.string.pinout_lm317_summary,
            "78xx" to R.string.pinout_78xx_summary,
            "mosfet_to220" to R.string.pinout_mosfet_summary,
            "esp32" to R.string.pinout_esp32_summary,
            "arduino_uno" to R.string.pinout_arduino_summary,
        )

    private val packageTypeResMap: Map<String, Int> =
        mapOf(
            "lm317" to R.string.pinout_pkg_to220_front,
            "78xx" to R.string.pinout_pkg_to220_front,
            "mosfet_to220" to R.string.pinout_pkg_to220_front,
            "esp32" to R.string.pinout_pkg_esp32_dual_row,
            "arduino_uno" to R.string.pinout_pkg_arduino_logic,
        )

    private val keyRatingsResMap: Map<String, Int> =
        mapOf(
            "ne555" to R.string.pinout_ne555_ratings,
            "lm317" to R.string.pinout_lm317_ratings,
            "78xx" to R.string.pinout_78xx_ratings,
            "mosfet_to220" to R.string.pinout_mosfet_ratings,
            "esp32" to R.string.pinout_esp32_ratings,
            "arduino_uno" to R.string.pinout_arduino_ratings,
        )

    private val pinRoleResMap: Map<Pair<String, String>, Int> =
        mapOf(
            ("ne555" to "1") to R.string.pinout_ne555_p1,
            ("ne555" to "2") to R.string.pinout_ne555_p2,
            ("ne555" to "3") to R.string.pinout_ne555_p3,
            ("ne555" to "4") to R.string.pinout_ne555_p4,
            ("ne555" to "5") to R.string.pinout_ne555_p5,
            ("ne555" to "6") to R.string.pinout_ne555_p6,
            ("ne555" to "7") to R.string.pinout_ne555_p7,
            ("ne555" to "8") to R.string.pinout_ne555_p8,
            ("lm317" to "1") to R.string.pinout_lm317_p1,
            ("lm317" to "2") to R.string.pinout_lm317_p2,
            ("lm317" to "3") to R.string.pinout_lm317_p3,
            ("78xx" to "1") to R.string.pinout_78xx_p1,
            ("78xx" to "2") to R.string.pinout_78xx_p2,
            ("78xx" to "3") to R.string.pinout_78xx_p3,
            ("mosfet_to220" to "1") to R.string.pinout_mosfet_p1,
            ("mosfet_to220" to "2") to R.string.pinout_mosfet_p2,
            ("mosfet_to220" to "3") to R.string.pinout_mosfet_p3,
            ("esp32" to "GPIO21") to R.string.pinout_esp32_p1,
            ("esp32" to "GPIO22") to R.string.pinout_esp32_p2,
            ("esp32" to "GPIO18") to R.string.pinout_esp32_p3,
            ("esp32" to "GPIO23") to R.string.pinout_esp32_p4,
            ("esp32" to "GPIO19") to R.string.pinout_esp32_p5,
            ("esp32" to "GPIO34–39") to R.string.pinout_esp32_p6,
            ("arduino_uno" to "D0/D1") to R.string.pinout_arduino_p1,
            ("arduino_uno" to "D3,5,6,9,10,11") to R.string.pinout_arduino_p2,
            ("arduino_uno" to "D10–D13") to R.string.pinout_arduino_p3,
            ("arduino_uno" to "A4/A5") to R.string.pinout_arduino_p4,
            ("arduino_uno" to "VIN") to R.string.pinout_arduino_p5,
        )

    @StringRes
    fun titleRes(cardId: String): Int? = titleResMap[cardId]

    @StringRes
    fun summaryRes(cardId: String): Int? = summaryResMap[cardId]

    @StringRes
    fun packageTypeRes(cardId: String): Int? = packageTypeResMap[cardId]

    @StringRes
    fun keyRatingsRes(cardId: String): Int? = keyRatingsResMap[cardId]

    @StringRes
    fun pinRoleRes(cardId: String, pinNumber: String): Int? = pinRoleResMap[cardId to pinNumber]
}
