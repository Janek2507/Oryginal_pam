package com.example.myapplication

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.WeekFields
import java.util.*

/**
 * Prosta aplikacja do śledzenia zdrowia (Sen i Woda) - wersja CLI.
 * Przeznaczona dla osób uczących się podstaw programowania.
 */

data class HealthEntry(
    val sleepHours: Double,
    val waterIntake: Double
)

class HealthTracker {
    private val data = mutableMapOf<LocalDate, HealthEntry>()
    private val scanner = Scanner(System.`in`)
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun start() {
        println("======================================")
        println("   Witaj w Health Tracker CLI!       ")
        println("======================================")

        while (true) {
            println("\nMENU:")
            println("1. Dodaj/Aktualizuj wpis (dzisiaj lub wstecz)")
            println("2. Wyświetl historię")
            println("3. Analiza statystyczna")
            println("4. Wykresy tekstowe")
            println("5. Wyjście")
            print("Wybierz opcję (1-5): ")

            val input = scanner.nextLine()
            when (input) {
                "1" -> addEntry()
                "2" -> showHistory()
                "3" -> showAnalysis()
                "4" -> showChartsMenu()
                "5" -> {
                    println("Do widzenia!")
                    return
                }
                else -> println("Nieprawidłowy wybór, spróbuj ponownie.")
            }
        }
    }

    private fun addEntry() {
        print("Podaj datę (RRRR-MM-DD) [Enter dla dzisiaj]: ")
        val dateInput = scanner.nextLine()
        val date = if (dateInput.isNullOrBlank()) {
            LocalDate.now()
        } else {
            try {
                LocalDate.parse(dateInput, dateFormatter)
            } catch (e: DateTimeParseException) {
                println("Błędny format daty! Używam dzisiejszej daty.")
                LocalDate.now()
            }
        }

        print("Ile godzin snu? (np. 7.5): ")
        val sleep = scanner.nextLine().toDoubleOrNull() ?: 0.0

        print("Ile wody wypito (litry, np. 2.0): ")
        val water = scanner.nextLine().toDoubleOrNull() ?: 0.0

        data[date] = HealthEntry(sleep, water)
        println("Zapisano pomyślnie dla dnia $date!")
    }

    private fun showHistory() {
        if (data.isEmpty()) {
            println("Brak wpisów w historii.")
            return
        }
        println("\n--- TWOJA HISTORIA ---")
        data.toSortedMap().forEach { (date, entry) ->
            println("[%s] Sen: %.1f h | Woda: %.1f L".format(date, entry.sleepHours, entry.waterIntake))
        }
    }

    private fun showAnalysis() {
        if (data.isEmpty()) {
            println("Brak danych do analizy.")
            return
        }
        val avgSleep = data.values.map { it.sleepHours }.average()
        val avgWater = data.values.map { it.waterIntake }.average()
        val maxSleep = data.values.maxOf { it.sleepHours }
        val maxWater = data.values.maxOf { it.waterIntake }

        println("\n--- ANALIZA ---")
        println("Średni czas snu: %.2f h".format(avgSleep))
        println("Średnie spożycie wody: %.2f L".format(avgWater))
        println("Najdłuższy sen: %.1f h".format(maxSleep))
        println("Najwięcej wody: %.1f L".format(maxWater))
    }

    private fun showChartsMenu() {
        if (data.isEmpty()) {
            println("Brak danych do wyświetlenia wykresów.")
            return
        }
        println("\nWYKRESY:")
        println("1. Wykres dzienny (ostatnie 7 wpisów)")
        println("2. Wykres tygodniowy (średnie)")
        println("3. Wykres miesięczny (średnie)")
        print("Wybierz: ")
        
        when(scanner.nextLine()) {
            "1" -> drawDailyChart()
            "2" -> drawWeeklyChart()
            "3" -> drawMonthlyChart()
            else -> println("Powrót do menu głównego.")
        }
    }

    private fun drawDailyChart() {
        println("\n--- WYKRES DZIENNY (Sen: *, Woda: #) ---")
        data.toSortedMap().entries.toList().takeLast(7).forEach { entry ->
            val date = entry.key
            val health = entry.value
            val sleepBar = "*".repeat(health.sleepHours.toInt().coerceAtLeast(0))
            val waterBar = "#".repeat((health.waterIntake * 2).toInt().coerceAtLeast(0))
            println("%s | Sen:  %-15s (%.1f h)".format(date, sleepBar, health.sleepHours))
            println("           | Woda: %-15s (%.1f L)".format(waterBar, health.waterIntake))
        }
    }

    private fun drawWeeklyChart() {
        println("\n--- ŚREDNIE TYGODNIOWE ---")
        val weeklyData = data.entries.groupBy { 
            val weekFields = WeekFields.of(Locale.getDefault())
            "${it.key.year}-W${it.key.get(weekFields.weekOfWeekBasedYear())}" 
        }
        
        weeklyData.toSortedMap().forEach { (week, entries) ->
            val avgSleep = entries.map { it.value.sleepHours }.average()
            val avgWater = entries.map { it.value.waterIntake }.average()
            val bar = "█".repeat(avgSleep.toInt().coerceAtLeast(0))
            println("%s | Sen: %-10s (avg %.1f h) | Woda: %.1f L".format(week, bar, avgSleep, avgWater))
        }
    }

    private fun drawMonthlyChart() {
        println("\n--- ŚREDNIE MIESIĘCZNE ---")
        val monthlyData = data.entries.groupBy { "${it.key.year}-${it.key.month}" }
        
        monthlyData.toSortedMap().forEach { (month, entries) ->
            val avgSleep = entries.map { it.value.sleepHours }.average()
            val avgWater = entries.map { it.value.waterIntake }.average()
            val bar = "█".repeat(avgSleep.toInt().coerceAtLeast(0))
            println("%s | Sen: %-10s (avg %.1f h) | Woda: %.1f L".format(month, bar, avgSleep, avgWater))
        }
    }
}

fun main() {
    val app = HealthTracker()
    app.start()
}
