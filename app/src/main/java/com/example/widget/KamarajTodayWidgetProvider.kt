package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.formatRupees

class KamarajTodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            val options = appWidgetManager.getAppWidgetOptions(widgetId)
            updateWidget(context, appWidgetManager, widgetId, options)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    companion object {
        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            options: Bundle?
        ) {
            val snapshot = KamarajWidgetStore.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_kamaraj_today)

            views.setTextViewText(R.id.widget_shop_name, snapshot.shopName)
            val sub = if (snapshot.dateLabel.isNotBlank()) "Kamaraj Today • ${snapshot.dateLabel}" else "Kamaraj Today"
            views.setTextViewText(R.id.widget_subtitle, sub)
            views.setTextViewText(R.id.widget_today_sales, formatRupees(snapshot.todaySales))
            views.setTextViewText(R.id.widget_today_collected, formatRupees(snapshot.todayCollected))
            views.setTextViewText(R.id.widget_deliveries_waiting, snapshot.deliveriesWaiting.toString())
            views.setTextViewText(R.id.widget_low_stock_count, snapshot.lowStockCount.toString())

            // Large widget size shows the list of materials needing restocking
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
            val isLarge = minHeightDp >= 180
            if (isLarge) {
                views.setViewVisibility(R.id.widget_restock_container, View.VISIBLE)
                val restockBody = if (snapshot.restockLines.isEmpty()) {
                    "All materials stocked well!"
                } else {
                    snapshot.restockLines.joinToString("\n")
                }
                views.setTextViewText(R.id.widget_restock_list, restockBody)
            } else {
                views.setViewVisibility(R.id.widget_restock_container, View.GONE)
            }

            // Tapping anywhere on the widget opens the full app
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
