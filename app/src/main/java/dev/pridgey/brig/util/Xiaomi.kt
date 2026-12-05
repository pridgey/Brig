package dev.pridgey.brig.util

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings

/**
 * Xiaomi phones (MIUI, HyperOS) add their own permissions on top of Android's, and two of them decide
 * whether Brig can open at all. Both default to off for apps installed outside the Play Store, and
 * Android's own exemptions (like the accessibility service's) don't get past them.
 */
object Xiaomi {
    /** "Show on Lock screen". */
    const val OP_SHOW_WHEN_LOCKED = 10020

    /** "Open new windows while running in the background". Without it the lock screen never opens. */
    const val OP_BACKGROUND_START = 10021

    val isXiaomi: Boolean
        get() = Build.MANUFACTURER.lowercase() in setOf("xiaomi", "redmi", "poco")

    /**
     * Whether [op] is allowed for Brig: true or false, or null if it can't be read. Xiaomi has no
     * public API for these, so this asks Android's app-ops service directly.
     */
    fun allowed(ctx: Context, op: Int): Boolean? = runCatching {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val check = AppOpsManager::class.java.getMethod(
            "checkOpNoThrow", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, String::class.java,
        )
        check.invoke(ops, op, Process.myUid(), ctx.packageName) as Int == AppOpsManager.MODE_ALLOWED
    }.getOrNull()

    /** Xiaomi's permission page for Brig, where both switches live; App info if that's missing. */
    fun openPermissions(ctx: Context) {
        val xiaomi = Intent("miui.intent.action.APP_PERM_EDITOR")
            .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
            .putExtra("extra_pkgname", ctx.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(xiaomi) }.onFailure { runCatching { ctx.startActivity(appInfo) } }
    }
}
