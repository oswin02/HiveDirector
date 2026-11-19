package de.oswaldpitscheider.hivedirector.feature.about

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** UM-01 to UM-03: opens the user manual; the copy of the file is made off the main thread. */
@HiltViewModel
class ManualViewModel @Inject constructor(private val opener: ManualOpener) : ViewModel() {
    fun open(from: Context, onResult: (ManualResult) -> Unit) {
        viewModelScope.launch {
            val view = withContext(Dispatchers.IO) { opener.prepare(from) }
            onResult(if (view == null) ManualResult.NoManual else opener.show(view) { from.startActivity(it) })
        }
    }
}

/** The action of the entry "User manual" in More: opens the PDF, or says why it cannot (UM-01, UM-03). */
@Composable
fun rememberOpenManual(): () -> Unit {
    val viewModel: ManualViewModel = hiltViewModel()
    val context = LocalContext.current
    return remember(viewModel, context) {
        {
            viewModel.open(context) { result ->
                when (result) {
                    ManualResult.Opened -> Unit
                    ManualResult.NoManual -> Toast.makeText(context, R.string.about_manual_missing, Toast.LENGTH_LONG).show()
                    ManualResult.NoViewer -> Toast.makeText(context, UiR.string.core_ui_no_app_for_file, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
