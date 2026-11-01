package de.oswaldpitscheider.hivedirector.feature.about

import android.content.Context
import androidx.annotation.RawRes
import com.mikepenz.aboutlibraries.Libs
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The raw resource with the library list that the AboutLibraries plugin generates in `:app` (ADR 0027). */
data class LibraryDefinitions(@param:RawRes val resource: Int)

class AndroidAboutSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val definitions: LibraryDefinitions,
) : AboutSource {
    override fun versionName(): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    override fun licenseText(): String = read(R.raw.license)

    override fun libraries(): List<ThirdPartyLibrary> =
        Libs.Builder().withJson(read(definitions.resource)).build().libraries.map { library ->
            ThirdPartyLibrary(
                name = library.name,
                version = library.artifactVersion,
                licenses = library.licenses.map { LibraryLicense(it.name, it.licenseContent) },
            )
        }

    private fun read(@RawRes resource: Int): String =
        context.resources.openRawResource(resource).bufferedReader().use { it.readText() }
}
