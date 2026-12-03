package com.vava.widgetpremium

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Gọi Open-Meteo qua HTTPS. Chỉ gửi tên thành phố (tìm kiếm) hoặc tọa độ (dự báo). Phải gọi ngoài luồng chính. */
object WeatherApi {
    private const val GEOCODING = "https://geocoding-api.open-meteo.com/v1/search"
    private const val FORECAST = "https://api.open-meteo.com/v1/forecast"
    private const val MOON = "https://api.met.no/weatherapi/sunrise/3.0/moon"
    /** MET Norway yêu cầu User-Agent nhận diện ứng dụng kèm địa chỉ liên hệ. */
    private const val USER_AGENT = "WidgetPremium/1.0 github.com/vava-prog/Widget-Premium"

    @Throws(IOException::class)
    fun searchCities(query: String): List<City> {
        val name = URLEncoder.encode(query.trim(), "UTF-8")
        return WeatherParsers.parseCities(get("$GEOCODING?name=$name&count=5&language=vi&format=json"))
    }

    @Throws(IOException::class)
    fun fetchForecastJson(city: City): String {
        val lat = String.format(Locale.US, "%.4f", city.latitude)
        val lon = String.format(Locale.US, "%.4f", city.longitude)
        return get(
            "$FORECAST?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,surface_pressure,uv_index" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max" +
                "&hourly=temperature_2m,weather_code,wind_speed_10m,precipitation_probability" +
                "&timezone=auto&forecast_days=7"
        )
    }

    /** Giờ trăng mọc/lặn từ MET Norway (CC BY 4.0). Tọa độ làm tròn 4 chữ số theo điều khoản của họ. */
    @Throws(IOException::class)
    fun fetchMoonJson(city: City, localDate: String, utcOffsetSec: Int): String {
        val lat = String.format(Locale.US, "%.4f", city.latitude)
        val lon = String.format(Locale.US, "%.4f", city.longitude)
        return get("$MOON?lat=$lat&lon=$lon&date=$localDate&offset=${offsetText(utcOffsetSec)}", USER_AGENT)
    }

    fun offsetText(sec: Int): String {
        val m = Math.abs(sec) / 60
        return String.format(Locale.US, "%s%02d:%02d", if (sec < 0) "-" else "+", m / 60, m % 60)
    }

    @Throws(IOException::class)
    private fun get(url: String, userAgent: String? = null): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        if (userAgent != null) connection.setRequestProperty("User-Agent", userAgent)
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP " + connection.responseCode)
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
