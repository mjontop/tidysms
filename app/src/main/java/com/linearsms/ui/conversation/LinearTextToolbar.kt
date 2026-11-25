package com.linearsms.ui.conversation

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus

class LinearTextToolbar(
    private val onMenuShown: (Rect, (() -> Unit)?, (() -> Unit)?) -> Unit,
    private val onMenuHidden: () -> Unit
) : TextToolbar {

    private var _status: TextToolbarStatus = TextToolbarStatus.Hidden

    override val status: TextToolbarStatus
        get() = _status

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        _status = TextToolbarStatus.Shown
        onMenuShown(rect, onCopyRequested, onSelectAllRequested)
    }

    override fun hide() {
        _status = TextToolbarStatus.Hidden
        onMenuHidden()
    }
}
