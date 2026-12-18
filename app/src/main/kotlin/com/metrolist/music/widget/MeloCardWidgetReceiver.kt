package com.metrolist.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.metrolist.music.MainActivity
import com.metrolist.music.R
import com.metrolist.music.widgetstudio.MeloCardStore

/** Widget "Meloflow Kartu": menampilkan desain yang dibuat di Studio Widget. Ketuk satu baris untuk memutar lagunya. */
class MeloCardWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        MeloCardWidget.update(context, appWidgetManager, appWidgetIds)
    }
}

object MeloCardWidget {
    private val rows = intArrayOf(R.id.melo_r0, R.id.melo_r1, R.id.melo_r2, R.id.melo_r3)

    fun updateAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, MeloCardWidgetReceiver::class.java))
        if (ids.isNotEmpty()) update(ctx, mgr, ids)
    }

    fun update(
        ctx: Context,
        mgr: AppWidgetManager,
        ids: IntArray,
    ) {
        val views = RemoteViews(ctx.packageName, R.layout.widget_melocard)
        val bmp = MeloCardStore.load(ctx)
        if (bmp != null) views.setImageViewBitmap(R.id.melo_img, bmp)
        val open =
            PendingIntent.getActivity(
                ctx,
                700,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        views.setOnClickPendingIntent(R.id.melo_root, open)
        views.setOnClickPendingIntent(R.id.melo_top, open)
        val songIds = MeloCardStore.ids(ctx)
        rows.forEachIndexed { i, rowId ->
            val id = songIds.getOrNull(i)
            val pi =
                if (id == null) {
                    open
                } else {
                    PendingIntent.getActivity(
                        ctx,
                        710 + i,
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/watch?v=$id"))
                            .setClass(ctx, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                }
            views.setOnClickPendingIntent(rowId, pi)
        }
        ids.forEach { mgr.updateAppWidget(it, views) }
    }
}
