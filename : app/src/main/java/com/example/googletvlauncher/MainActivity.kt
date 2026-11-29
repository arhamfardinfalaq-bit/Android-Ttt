package com.example.googletvlauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TvAppItem(
    val name: String,
    val packageName: String,
    val icon: android.graphics.drawable.Drawable
)

class MainActivity : AppCompatActivity() {

    private lateinit var clockText: TextView
    private var firstAppCard: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F1115"))
            setPadding(36, 24, 36, 24)
        }

        rootLayout.addView(createTopBar())

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }

        val contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        contentContainer.addView(createFeaturedBanner())

        val sectionTitle = TextView(this).apply {
            text = "Your Apps"
            setTextColor(Color.parseColor("#E8EAED"))
            textSize = 18f
            setPadding(4, 24, 0, 12)
        }
        contentContainer.addView(sectionTitle)

        contentContainer.addView(createAppsGrid())

        scrollView.addView(contentContainer)
        rootLayout.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(rootLayout)
        updateClock()

        firstAppCard?.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        updateClock()
    }

    private fun createTopBar(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 0, 4, 16)

            val tabs = listOf("Home", "Apps", "Live", "Library")
            tabs.forEachIndexed { index, title ->
                val tabView = TextView(this@MainActivity).apply {
                    text = title
                    textSize = 16f
                    setTextColor(
                        if (index == 0) Color.parseColor("#FFFFFF")
                        else Color.parseColor("#9AA0A6")
                    )
                    setPadding(18, 8, 18, 8)
                }
                addView(tabView)
            }

            val spacer = View(this@MainActivity)
            addView(spacer, LinearLayout.LayoutParams(0, 0, 1f))

            clockText = TextView(this@MainActivity).apply {
                textSize = 16f
                setTextColor(Color.parseColor("#E8EAED"))
            }
            addView(clockText)
        }
    }

    private fun createFeaturedBanner(): LinearLayout {
        val bg = GradientDrawable().apply {
            setColor(Color.parseColor("#1A2234"))
            cornerRadius = 24f
            setStroke(2, Color.parseColor("#2A3650"))
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(28, 24, 28, 24)
            isFocusable = true
            isFocusableInTouchMode = true

            setOnFocusChangeListener { v, hasFocus ->
                v.scaleX = if (hasFocus) 1.02f else 1.0f
                v.scaleY = if (hasFocus) 1.02f else 1.0f
            }

            val badge = TextView(this@MainActivity).apply {
                text = "CUSTOM GOOGLE TV STYLE"
                textSize = 11f
                setTextColor(Color.parseColor("#8AB4F8"))
            }

            val title = TextView(this@MainActivity).apply {
                text = "Welcome to Your Custom TV Home"
                textSize = 22f
                setTextColor(Color.WHITE)
                setPadding(0, 6, 0, 6)
            }

            val subtitle = TextView(this@MainActivity).apply {
                text = "Use D-Pad / Remote to browse installed apps smoothly"
                textSize = 14f
                setTextColor(Color.parseColor("#BDC1C6"))
            }

            addView(badge)
            addView(title)
            addView(subtitle)
        }
    }

    private fun createAppsGrid(): GridLayout {
        val apps = loadInstalledApps()
        val columns = 5

        return GridLayout(this).apply {
            columnCount = columns
        }.apply {
            apps.forEachIndexed { index, app ->
                val card = createAppCard(app)
                if (index == 0) firstAppCard = card

                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(10, 10, 10, 10)
                }
                addView(card, params)
            }
        }
    }

    private fun createAppCard(app: TvAppItem): LinearLayout {
        val normalBg = GradientDrawable().apply {
            setColor(Color.parseColor("#1B1F27"))
            cornerRadius = 20f
        }

        val focusedBg = GradientDrawable().apply {
            setColor(Color.parseColor("#252C3A"))
            cornerRadius = 20f
            setStroke(4, Color.parseColor("#8AB4F8"))
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = normalBg
            setPadding(16, 20, 16, 20)
            isFocusable = true
            isFocusableInTouchMode = true

            val iconView = ImageView(this@MainActivity).apply {
                setImageDrawable(app.icon)
                val size = 84
                layoutParams = LinearLayout.LayoutParams(size, size)
            }

            val nameView = TextView(this@MainActivity).apply {
                text = app.name
                textSize = 13f
                maxLines = 1
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#E8EAED"))
                setPadding(0, 12, 0, 0)
            }

            addView(iconView)
            addView(nameView)

            setOnFocusChangeListener { v, hasFocus ->
                v.background = if (hasFocus) focusedBg else normalBg
                val targetScale = if (hasFocus) 1.07f else 1.0f
                v.animate().scaleX(targetScale).scaleY(targetScale).setDuration(120).start()
            }

            setOnClickListener {
                launchApp(app.packageName)
            }
        }
    }

    private fun loadInstalledApps(): List<TvAppItem> {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        return resolveInfos
            .filter { it.activityInfo.packageName != packageName }
            .map { info ->
                TvAppItem(
                    name = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    icon = info.loadIcon(pm)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }
    }

    private fun launchApp(pkgName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(pkgName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        }
    }

    private fun updateClock() {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        clockText.text = sdf.format(Date())
    }
}
