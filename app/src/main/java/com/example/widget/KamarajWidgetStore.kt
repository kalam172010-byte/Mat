package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.data.DefaultBusinessDetails

data class WidgetTodaySnapshot(
    val shopName: String = DefaultBusinessDetails.SHOP_NAME,
    val todaySales: Double = 0.0,
    val todayCollected: Double = 0.0,
    val deliveriesWaiting: Int = 0,
    val lowStockCount: Int = 0,
    val restockLines: List<String> = emptyList(),
    val dateLabel: String = ""
)

object KamarajWidgetStore {
    private const val PREFS_NAME = "kamaraj_today_widget_prefs"
    private const val KEY_SHOP_NAME = "shop_name"
    private const val KEY_TODAY_SALES = "today_sales"
    private const val KEY_TODAY_COLLECTED = "today_collected"
    private const val KEY_DELIVERIES_WAITING = "deliveries_waiting"
    private const val KEY_LOW_STOCK_COUNT = "low_stock_count"
    private const val KEY_RESTOCK_LINES = "restock_lines"
    private const val KEY_DATE_LABEL = "date_label"

    fun saveAndRefresh(context: Context, snapshot: WidgetTodaySnapshot) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SHOP_NAME, snapshot.shopName)
            .putLong(KEY_TODAY_SALES, java.lang.Double.doubleToRawLongBits(snapshot.todaySales))
            .putLong(KEY_TODAY_COLLECTED, java.lang.Double.doubleToRawLongBits(snapshot.todayCollected))
            .putInt(KEY_DELIVERIES_WAITING, snapshot.deliveriesWaiting)
            .putInt(KEY_LOW_STOCK_COUNT, snapshot.lowStockCount)
            .putString(KEY_RESTOCK_LINES, snapshot.restockLines.joinToString("\n"))
            .putString(KEY_DATE_LABEL, snapshot.dateLabel)
            .apply()

        val appCtx = context.applicationContext
        val manager = AppWidgetManager.getInstance(appCtx)
        val component = ComponentName(appCtx, KamarajTodayWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isNotEmpty()) {
            val intent = Intent(appCtx, KamarajTodayWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            appCtx.sendBroadcast(intent)
        }
    }

    fun load(context: Context): WidgetTodaySnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawRestock = prefs.getString(KEY_RESTOCK_LINES, "") ?: ""
        return WidgetTodaySnapshot(
            shopName = prefs.getString(KEY_SHOP_NAME, DefaultBusinessDetails.SHOP_NAME)
                ?: DefaultBusinessDetails.SHOP_NAME,
            todaySales = java.lang.Double.longBitsToDouble(
                prefs.getLong(KEY_TODAY_SALES, java.lang.Double.doubleToRawLongBits(0.0))
            ),
            todayCollected = java.lang.Double.longBitsToDouble(
                prefs.getLong(KEY_TODAY_COLLECTED, java.lang.Double.doubleToRawLongBits(0.0))
            ),
            deliveriesWaiting = prefs.getInt(KEY_DELIVERIES_WAITING, 0),
            lowStockCount = prefs.getInt(KEY_LOW_STOCK_COUNT, 0),
            restockLines = rawRestock.split("\n").filter { it.isNotBlank() },
            dateLabel = prefs.getString(KEY_DATE_LABEL, "") ?: ""
        )
    }
}
