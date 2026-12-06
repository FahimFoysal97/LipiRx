package com.snehonir.lipirx.common

/**
 * System-wide constants for database, network endpoints, file extensions, and timeout parameters.
 */
object AppConstants {
    const val DATABASE_NAME = "lipirx.db"

    const val DATETIME_FORMAT_FULL_TIMESTAMP = "MMM dd, yyyy, hh:mm:ss a"
    const val DATE_FORMAT_SHORT = "MMM dd, yyyy"
    const val TIME_FORMAT_12H = "hh:mm:ss a"

    const val MODEL_PREFIX_GEMINI = "models/"

    const val MIME_TYPE_JPEG = "image/jpeg"
    const val MIME_TYPE_PNG = "image/png"
    const val MIME_TYPE_JSON = "application/json"

    const val EXTENSION_LITETRLM = ".litertlm"
    const val EXTENSION_TFLITE = ".tflite"
    const val EXTENSION_BIN = ".bin"
    const val EXTENSION_GGUF = ".gguf"
    const val EXTENSION_JPG = ".jpg"
    const val EXTENSION_JPEG = ".jpeg"
    const val EXTENSION_PNG = ".png"

    val SLM_MODEL_EXTENSIONS = listOf(
        EXTENSION_LITETRLM,
        EXTENSION_TFLITE,
        EXTENSION_BIN,
        EXTENSION_GGUF,
    )

    const val UNIT_KB = "KB"
    const val UNIT_MB = "MB"
    const val UNIT_GB = "GB"
    const val BYTES_PER_KB = 1024L
    const val BYTES_PER_MB = 1024L * 1024L

    const val GEMINI_DEFAULT_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models"
    const val GEMINI_DEFAULT_MODEL = "gemini-2.5-flash"

    const val GROQ_DEFAULT_ENDPOINT = "https://api.groq.com/openai/v1/models"
    const val GROQ_CHAT_COMPLETIONS_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
    const val GROQ_DEFAULT_MODEL = "llama-3.2-90b-vision-instruct"

    const val OPENAI_DEFAULT_ENDPOINT = "https://api.openai.com/v1/models"
    const val OPENAI_CHAT_COMPLETIONS_ENDPOINT = "https://api.openai.com/v1/chat/completions"
    const val OPENAI_DEFAULT_MODEL = "gpt-4o"

    const val CLAUDE_DEFAULT_ENDPOINT = "https://api.anthropic.com/v1/messages"
    const val CLAUDE_MODELS_ENDPOINT = "https://api.anthropic.com/v1/models"
    const val CLAUDE_API_VERSION = "2023-06-01"
    const val CLAUDE_HEADER_API_KEY = "x-api-key"
    const val CLAUDE_HEADER_VERSION = "anthropic-version"
    const val CLAUDE_DEFAULT_MODEL = "claude-3-5-sonnet-20241022"

    const val CUSTOM_DEFAULT_MODEL = "custom-vision-model"
    const val ON_DEVICE_DEFAULT_MODEL = "gemini-nano-local"

    const val DEFAULT_MCP_PORT = 8080
    const val DEFAULT_MCP_PATH = "/lipirx/mcp"
    const val DEFAULT_MCP_URL = "http://localhost:8080/lipirx/mcp"

    const val MAX_SUPERVISOR_TURNS = 6
    const val MAX_CLOUD_RETRIES = 3
    const val CLOUD_RETRY_DELAY_MILLIS = 500L
    const val HTTP_TIMEOUT_MILLIS = 60_000L

    const val EVAL_ACCURACY_THRESHOLD = 0.8f

    const val ERROR_ENTER_VALID_GEMINI_KEY = "error_enter_valid_gemini_key"
    const val ERROR_ENTER_VALID_URL = "error_enter_valid_url"
    const val ERROR_NO_MODELS_FOUND = "error_no_models_found"
    const val ERROR_CONNECTION_FAILED = "error_connection_failed"

    /**
     * AppActions, AppFunctions, and Launcher Shortcut Constants
     */
    object Actions {
        const val SCHEME_LIPIRX = "lipirx"

        const val SHORTCUT_ID_HISTORY = "scan_history"
        const val SHORTCUT_ID_PARSE = "parse_prescription"
        const val SHORTCUT_ID_GENERIC = "generic_substitutes"
        const val SHORTCUT_ID_SAFETY = "safety_audit"

        const val URI_FEATURE_HISTORY = "lipirx://feature/history"
        const val URI_FEATURE_PARSE = "lipirx://feature/parse"
        const val URI_FEATURE_GENERIC = "lipirx://feature/generic"
        const val URI_FEATURE_SAFETY = "lipirx://feature/safety"

        const val EXTRA_FEATURE = "feature"
        const val EXTRA_QUERY = "query"

        const val KEYWORD_HISTORY = "history"
        const val KEYWORD_SETTINGS = "settings"
        const val KEYWORD_TELEMETRY = "telemetry"
        const val KEYWORD_TRACE = "trace"
        const val KEYWORD_PARSE = "parse"
        const val KEYWORD_SCAN = "scan"
        const val KEYWORD_SAFETY = "safety"
        const val KEYWORD_AUDIT = "audit"
    }
}
