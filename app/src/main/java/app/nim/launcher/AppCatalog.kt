package app.nim.launcher

import android.content.Context
import android.content.Intent
import android.content.ComponentName

object AppCatalog {
    fun load(context: Context): List<AppEntry> {
        val packageManager = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager
            .queryIntentActivities(query, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .filter { it.activityInfo.exported }
            .map { resolved ->
                AppEntry(
                    label = resolved.loadLabel(packageManager).toString(),
                    packageName = resolved.activityInfo.packageName,
                    componentName = ComponentName(
                        resolved.activityInfo.packageName,
                        resolved.activityInfo.name,
                    ),
                )
            }
            .distinctBy(AppEntry::key)
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, AppEntry::label))
            .toList()
    }

    fun launch(context: Context, app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.componentName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(intent)
    }
}
