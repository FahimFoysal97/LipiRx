package com.snehonir.lipirx.domain.mcp

import io.github.aakira.napier.Napier

/**
 * Controller managing the embedded MCP HTTP/WebSocket server lifecycle toggle.
 */
object McpServerController {
    /** Listener invoked when the server enabled state is toggled from UI or settings. */
    var onToggleListener: ((Boolean) -> Unit)? = null

    /**
     * Toggles the embedded MCP server lifecycle state.
     *
     * @param enabled True to enable and bind the MCP server; false to stop.
     */
    fun setEnabled(enabled: Boolean) {
        Napier.d("[McpServerController] MCP Server lifecycle toggle triggered: enabled = $enabled", tag = "McpServerController")
        onToggleListener?.invoke(enabled)
    }
}
