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

/**
 * Widget "Meloflow Kartu". Tiap widget di layar utama menampilkan desain satu lagu.
 * Ketuk kartu atau tombol putar untuk memutar lagunya; tombol jeda dan berikutnya mengendalikan pemutar.
 */
class MeloCardWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        MeloCardWidget.update(context, appWidgetManager, appWidgetIds)
    }

    override fun onDeleted(
        context: Context,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { MeloCardStore.remove(context, it) }
    }
}

object MeloCardWidget {
    /** Perbarui semua widget yang memakai desain [key]. */
    fun refreshKey(
        ctx: Context,
        key: String,
    ) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val all = mgr.getAppWidgetIds(ComponentName(ctx, MeloCardWidgetReceiver::class.java))
        val mine = MeloCardStore.widgetsFor(ctx, key, all)
        if (mine.isNotEmpty()) update(ctx, mgr, mine.toIntArray())
    }

    fun hasWidgetFor(
        ctx: Context,
        key: String,
    ): Boolean {
        val mgr = AppWidgetManager.getInstance(ctx)
        val all = mgr.getAppWidgetIds(ComponentName(ctx, MeloCardWidgetReceiver::class.java))
        return MeloCardStore.widgetsFor(ctx, key, all).isNotEmpty()
    }

    private fun activity(
        ctx: Context,
        code: Int,
        intent: Intent,
    ) = PendingIntent.getActivity(
        ctx,
        code,
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun control(
        ctx: Context,
        code: Int,
        action: String,
    ) = PendingIntent.getBroadcast(
        ctx,
        code,
        Intent(ctx, MusicWidgetReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun update(
        ctx: Context,
        mgr: AppWidgetManager,
        ids: IntArray,
    ) {
        ids.forEach { id ->
            // widget baru: ambil desain yang sedang menunggu, atau desain terakhir yang disimpan
            var key = MeloCardStore.keyFor(ctx, id)
            if (key == null) {
                key = MeloCardStore.takePending(ctx) ?: MeloCardStore.last(ctx)
                if (key != null) MeloCardStore.assign(ctx, id, key)
            }
            val views = RemoteViews(ctx.packageName, R.layout.widget_melocard)
            val bmp = key?.let { MeloCardStore.load(ctx, it) }
            if (bmp != null) views.setImageViewBitmap(R.id.melo_img, bmp)

            val openApp = activity(ctx, id * 10, Intent(ctx, MainActivity::class.java))
            val playSong =
                if (key != null) {
                    activity(
                        ctx,
                        id * 10 + 1,
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/watch?v=$key")).setClass(ctx, MainActivity::class.java),
                    )
                } else {
                    openApp
                }
            views.setOnClickPendingIntent(R.id.melo_root, playSong)
            views.setOnClickPendingIntent(R.id.melo_top, playSong)
            views.setOnClickPendingIntent(R.id.melo_play, playSong)
            views.setOnClickPendingIntent(R.id.melo_pause, control(ctx, id * 10 + 2, MusicWidgetReceiver.ACTION_PLAY_PAUSE))
            views.setOnClickPendingIntent(R.id.melo_next, control(ctx, id * 10 + 3, MusicWidgetReceiver.ACTION_NEXT))
            mgr.updateAppWidget(id, views)
        }
    }
}
