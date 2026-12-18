package app.puzzles.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.designsystem.R as DesignR

private const val SOURCE_URL = "https://github.com/SebastianOrtizA/puzzle-hub"

/** The app's own version, read where it is shown so that the screen needs nothing passed in. */
@Composable
fun AboutRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    val uriHandler = LocalUriHandler.current
    AboutScreen(version, onOpenSource = { uriHandler.openUri(SOURCE_URL) }, onBack = onBack, modifier = modifier)
}

@Composable
fun AboutScreen(version: String, onOpenSource: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(painterResource(DesignR.drawable.ic_arrow_back), stringResource(R.string.settings_back))
            }
            Text(stringResource(R.string.about_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium)

            Section(R.string.about_free_title) { Text(stringResource(R.string.about_free_body)) }
            Section(R.string.about_privacy_title) { Text(stringResource(R.string.about_privacy_body)) }
            Text(
                stringResource(R.string.about_source),
                Modifier.tappable(onOpenSource).padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
            )
            Section(R.string.about_credits_title) {
                Text(stringResource(R.string.about_credit_libraries))
                Text(stringResource(R.string.about_credit_font))
                Text(stringResource(R.string.about_credit_icons))
            }
        }
    }
}

private fun Modifier.tappable(onClick: () -> Unit) = fillMaxWidth()
    .heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
