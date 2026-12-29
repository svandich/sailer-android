package cl.erz.sailer.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import cl.erz.sailer.R
import cl.erz.sailer.databinding.ActivitySettingsBinding
import cl.erz.sailer.settings.AppSettings
import cl.erz.sailer.settings.ThemeMode

/**
 * Language and theme preferences, opened from HomeActivity's drawer - the
 * native counterpart of the original app's PreferencesActivity. Changes are
 * applied natively right away (which recreates the open activities);
 * HomeActivity pushes them to u-cursos.cl itself on its next page load.
 */
class SettingsActivity : SailerActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        theme.applyStyle(R.style.ThemeOverlay_Sailer_Preferences, true)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.settingsContainer, SettingsFragment())
                .commit()
        }
    }

    class SettingsFragment : PreferenceFragmentCompat() {

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.preferences, rootKey)

            // Coming back with another one recreates this screen, see SailerActivity.
            findPreference<Preference>(AppSettings.KEY_THEME)?.apply {
                setSummary(AppSettings.theme(requireContext()).title)
                setOnPreferenceClickListener {
                    startActivity(Intent(requireContext(), ThemePickerActivity::class.java))
                    true
                }
            }

            findPreference<ListPreference>(AppSettings.KEY_MODE)?.setOnPreferenceChangeListener { _, value ->
                AppSettings.applyMode(ThemeMode.of(value as String))
                true
            }

            findPreference<ListPreference>(AppSettings.KEY_LANGUAGE)?.apply {
                // The language itself is stored by AppCompat (see AppSettings.language());
                // this preference only mirrors it.
                isPersistent = false
                this.value = AppSettings.language()
                setOnPreferenceChangeListener { _, value ->
                    AppSettings.applyLanguage(value as String)
                    true
                }
            }
        }

        // Here, as it's changed in the system's settings.
        override fun onResume() {
            super.onResume()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) showLinks()
        }

        @RequiresApi(Build.VERSION_CODES.S)
        private fun showLinks() {
            val context = requireContext()
            val state = context.getSystemService(DomainVerificationManager::class.java)?.getDomainVerificationUserState(context.packageName)
            val isOn = state?.isLinkHandlingAllowed == true &&
                (state.hostToStateMap[LINKS_HOST] ?: DomainVerificationUserState.DOMAIN_STATE_NONE) != DomainVerificationUserState.DOMAIN_STATE_NONE
            findPreference<Preference>("links")?.isVisible = true
            findPreference<Preference>("open_links")?.apply {
                setSummary(if (isOn) R.string.settings_links_on else R.string.settings_links_off)
                setOnPreferenceClickListener {
                    val app = Uri.parse("package:${context.packageName}")
                    try {
                        startActivity(Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, app))
                    } catch (e: ActivityNotFoundException) {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)) // Some makers leave the other out.
                    }
                    true
                }
            }
        }
    }

    private companion object {
        const val LINKS_HOST = "www.u-cursos.cl"
    }
}
