package io.github.alunoadsnoite.provaacessivel.ui.documents

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alunoadsnoite.provaacessivel.R
import io.github.alunoadsnoite.provaacessivel.ui.components.ScreenColumn
import io.github.alunoadsnoite.provaacessivel.ui.components.SectionTitle

@Composable
fun DocumentsPlaceholder() {
    ScreenColumn {
        SectionTitle(stringResource(R.string.title_documents))
        Text(stringResource(R.string.documents_placeholder))
    }
}
