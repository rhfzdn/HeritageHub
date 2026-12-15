package com.example.stesenwarisan

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {
    private lateinit var navigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        val root = findViewById<View>(R.id.main)
        val bottom = findViewById<View>(R.id.bottom)
        val back = findViewById<View>(R.id.back)
        navigation = findViewById(R.id.navigation)
        val brand = findViewById<View>(R.id.brandBar)
        var compactEditing = false

        navigation.setOnItemSelectedListener { item ->
            WindowInsetsControllerCompat(window, root).hide(WindowInsetsCompat.Type.ime())
            currentFocus?.clearFocus()
            showTab(item.itemId)
            true
        }
        if (savedInstanceState == null) showTab(R.id.planner)

        fun updateChrome() {
            val onSchedule = supportFragmentManager.backStackEntryCount > 0
            brand.isVisible = !compactEditing || onSchedule
            bottom.isVisible = !onSchedule && !compactEditing
            back.isVisible = onSchedule
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            val padding = insets.getInsets(bars or WindowInsetsCompat.Type.ime())
            view.setPadding(padding.left, padding.top, padding.right, padding.bottom)
            // Leave space for the focused field above a landscape keyboard.
            compactEditing = resources.configuration.screenHeightDp < 500 &&
                insets.isVisible(WindowInsetsCompat.Type.ime())
            updateChrome()
            WindowInsetsCompat.CONSUMED
        }
        supportFragmentManager.addOnBackStackChangedListener { updateChrome() }
        back.setOnClickListener { supportFragmentManager.popBackStack() }
        updateChrome()
    }

    // Keep the three small tabs in memory so the form and scroll positions survive switches.
    private fun showTab(id: Int) {
        val manager = supportFragmentManager
        val tag = resources.getResourceEntryName(id)
        val tab = manager.findFragmentByTag(tag)
        val transaction = manager.beginTransaction()
        manager.fragments.filter { !it.isHidden }.forEach { transaction.hide(it) }
        if (tab == null) {
            val fragment = when (id) {
                R.id.saved -> SavedFragment()
                R.id.about -> AboutFragment()
                else -> PlannerFragment()
            }
            transaction.add(R.id.content, fragment, tag)
        } else {
            transaction.show(tab)
        }
        transaction.commitNow()
    }

    fun goToPlanner() {
        navigation.selectedItemId = R.id.planner
    }

    fun notifyUser(message: Int) {
        val snackbar = Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_SHORT)
        if (navigation.isShown) snackbar.setAnchorView(navigation)
        snackbar.show()
    }
}

class AboutFragment : Fragment(R.layout.fragment_about) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val context = requireContext()
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        view.findViewById<TextView>(R.id.version).text = getString(R.string.version, version)
        val appName = getString(R.string.app_name)
        view.findViewById<TextView>(R.id.purpose).text = getString(R.string.purpose, appName)
        view.findViewById<TextView>(R.id.disclaimer).text = getString(R.string.disclaimer, appName)
        val details = AcademicDetails.read { context.assets.open("academic.properties") } ?: return
        view.findViewById<TextView>(R.id.fullName).text = details.fullName
        view.findViewById<TextView>(R.id.studentId).text = details.studentId
        view.findViewById<TextView>(R.id.academicGroup).text = details.group
        view.findViewById<View>(R.id.academicCard).isVisible = true
    }
}
