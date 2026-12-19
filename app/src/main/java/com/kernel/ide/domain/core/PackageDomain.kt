package com.kernel.ide.domain.core

import com.kernel.ide.domain.model.InstalledPackage

/**
 * Pure PEP 503 package normalization, import-to-PyPI scanning, requirements.txt parsing,
 * native wheel routing, conflict checking, and curated presets.
 */
object PackageDomain {

    const val PYPI_SIMPLE_INDEX_URL = "https://pypi.org/simple"
    const val NATIVE_WHEEL_INDEX_URL = "https://wheels.kernel-local.invalid/simple"

    val VALID_PACKAGE_NAME_REGEX = Regex("^[a-z0-9]([a-z0-9._-]*[a-z0-9])?$")

    val KNOWN_NATIVE_PACKAGES = setOf(
        "numpy",
        "scipy",
        "matplotlib",
        "pandas",
        "pillow",
        "scikit-learn",
        "lxml",
        "opencv-python",
        "cryptography",
        "pydantic-core",
        "grpcio",
        "pyarrow",
        "psycopg2",
        "psycopg2-binary",
        "torch",
        "tensorflow",
    )

    /**
     * Maps Python top-level import identifiers to canonical PyPI package names.
     */
    val IMPORT_TO_PACKAGE = mapOf(
        "bs4" to "beautifulsoup4",
        "cv2" to "opencv-python",
        "pil" to "pillow",
        "sklearn" to "scikit-learn",
        "yaml" to "pyyaml",
        "dotenv" to "python-dotenv",
        "dateutil" to "python-dateutil",
        "jwt" to "pyjwt",
        "crypto" to "pycryptodome",
        "serial" to "pyserial",
        "dns" to "dnspython",
        "magic" to "python-magic",
        "multipart" to "python-multipart",
        "jose" to "python-jose",
        "wx" to "wxpython",
        "fitz" to "pymupdf",
        "websocket" to "websocket-client",
        "mysqldb" to "mysqlclient",
        "docx" to "python-docx",
        "pptx" to "python-pptx",
        "telegram" to "python-telegram-bot",
        "discord" to "discord-py",
        "attr" to "attrs",
    )

    /**
     * Python 3.12 standard library modules that must never be queued for pip installation.
     */
    val STDLIB_MODULES = setOf(
        "__future__", "_thread", "_tkinter", "abc", "aifc", "argparse", "array", "ast",
        "asynchat", "asyncio", "asyncore", "atexit", "audioop", "base64", "bdb", "binascii",
        "binhex", "bisect", "builtins", "bz2", "calendar", "cgi", "cgitb", "chunk", "cmath",
        "cmd", "code", "codecs", "codeop", "collections", "colorsys", "compileall", "concurrent",
        "configparser", "contextlib", "contextvars", "copy", "copyreg", "cprofile", "crypt",
        "csv", "ctypes", "curses", "dataclasses", "datetime", "dbm", "decimal", "difflib",
        "dis", "doctest", "email", "encodings", "enum", "errno", "faulthandler", "fcntl",
        "filecmp", "fileinput", "fnmatch", "fractions", "ftplib", "functools", "gc", "getopt",
        "getpass", "gettext", "glob", "graphlib", "grp", "gzip", "hashlib", "heapq", "hmac",
        "html", "http", "imaplib", "imghdr", "imp", "importlib", "inspect", "io", "ipaddress",
        "itertools", "json", "keyword", "lib2to3", "linecache", "locale", "logging", "lzma",
        "mailbox", "mailcap", "marshal", "math", "mimetypes", "mmap", "modulefinder",
        "multiprocessing", "netrc", "nntplib", "numbers", "operator", "optparse", "os",
        "pathlib", "pdb", "pickle", "pickletools", "pipes", "pkgutil", "platform", "plistlib",
        "poplib", "posix", "posixpath", "pprint", "profile", "pstats", "pty", "pwd", "py_compile",
        "pyclbr", "pydoc", "queue", "quopri", "random", "re", "readline", "reprlib", "resource",
        "rlcompleter", "runpy", "sched", "secrets", "select", "selectors", "shelve", "shlex",
        "shutil", "signal", "site", "smtpd", "smtplib", "sndhdr", "socket", "socketserver",
        "sqlite3", "ssl", "stat", "statistics", "string", "stringprep", "struct", "subprocess",
        "sunau", "symtable", "sys", "sysconfig", "syslog", "tabnanny", "tarfile", "telnetlib",
        "tempfile", "termios", "test", "textwrap", "threading", "time", "timeit", "tkinter",
        "token", "tokenize", "tomllib", "trace", "traceback", "tracemalloc", "tty", "turtle",
        "turtledemo", "types", "typing", "unicodedata", "unittest", "urllib", "uu", "uuid",
        "venv", "warnings", "wave", "weakref", "webbrowser", "winreg", "winsound", "wsgiref",
        "xdrlib", "xml", "xmlrpc", "zipapp", "zipfile", "zipimport", "zlib", "zoneinfo",
    )

    private val IMPORT_STMT_REGEX = Regex("""^\s*import\s+(.+)""")
    private val FROM_STMT_REGEX = Regex("""^\s*from\s+([A-Za-z_][A-Za-z0-9_.]*)\s+import\s+""")
    private val REQUIREMENT_LINE_REGEX = Regex(
        """^\s*([A-Za-z0-9][A-Za-z0-9._-]*)(?:\[[^\]]*\])?\s*(?:(==|>=|<=|~=|!=|>|<)\s*([A-Za-z0-9.*+!-]+))?""",
    )
    private val TKINTER_USAGE_REGEX = Regex(
        """(?m)^\s*(?:import\s+tkinter\b|from\s+tkinter(?:\.[A-Za-z_][A-Za-z0-9_]*)?\s+import\b)""",
    )

    data class PresetDefinition(
        val id: String,
        val title: String,
        val subtitle: String,
        val packages: List<String>,
    )

    val CURATED_PRESETS = listOf(
        PresetDefinition(
            id = "web",
            title = "Web",
            subtitle = "HTTP client, lightweight API server, and template utilities.",
            packages = listOf("flask", "requests", "jinja2", "click"),
        ),
        PresetDefinition(
            id = "scraping",
            title = "Scraping & HTML",
            subtitle = "HTML/XML parsing, HTTP sessions, and structured extraction.",
            packages = listOf("beautifulsoup4", "requests", "lxml", "html5lib"),
        ),
        PresetDefinition(
            id = "data_science",
            title = "Data Science",
            subtitle = "Numerical arrays, dataframes, and inline plotting helpers.",
            packages = listOf("numpy", "pandas", "matplotlib", "scipy"),
        ),
    )

    /**
     * Normalizes a package identifier according to PEP 503:
     * trim whitespace, lowercase, and collapse runs of `-`, `_`, or `.` to a single `-`.
     */
    fun normalizePackageName(rawName: String): String =
        rawName.trim()
            .lowercase()
            .replace(Regex("[-_.]+"), "-")

    /**
     * Validates that a normalized package name is safe for HTTPS registry URL construction.
     */
    fun isValidPackageName(rawName: String): Boolean {
        val normalized = normalizePackageName(rawName)
        return normalized.isNotEmpty() && VALID_PACKAGE_NAME_REGEX.matches(normalized)
    }

    /**
     * Returns true when a normalized package typically ships compiled C extensions.
     */
    fun requiresNativeWheel(rawName: String): Boolean =
        normalizePackageName(rawName) in KNOWN_NATIVE_PACKAGES

    /**
     * Returns true when a Python script imports the tkinter GUI toolkit.
     */
    fun usesTkinterGui(sourceCode: String): Boolean =
        TKINTER_USAGE_REGEX.containsMatchIn(sourceCode)

    /**
     * Maps a top-level import module name to a normalized PyPI distribution name, or null
     * if it belongs to Python's stdlib or local workspace modules.
     */
    fun resolveImportToPackage(
        moduleName: String,
        localModuleNames: Set<String> = emptySet(),
    ): String? {
        val topLevel = moduleName.substringBefore('.').trim()
        if (topLevel.isEmpty()) return null
        val lower = topLevel.lowercase()
        val normalizedLocal = localModuleNames.map { it.lowercase() }.toSet()
        if (lower in STDLIB_MODULES || lower in normalizedLocal) return null
        val mapped = IMPORT_TO_PACKAGE[lower] ?: lower
        val normalized = normalizePackageName(mapped)
        return normalized.takeIf { isValidPackageName(it) }
    }

    /**
     * Scans Python source code for top-level imports and returns unique normalized PyPI package
     * names required to run the script (excluding stdlib, relative imports, and local files).
     */
    fun extractImportedPackages(
        sourceCode: String,
        localModuleNames: Set<String> = emptySet(),
    ): List<String> {
        val detected = LinkedHashSet<String>()
        var inTripleDouble = false
        var inTripleSingle = false

        for (rawLine in sourceCode.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

            val tripleDoubleCount = rawLine.split("\"\"\"").size - 1
            val tripleSingleCount = rawLine.split("'''").size - 1
            if (inTripleDouble) {
                if (tripleDoubleCount % 2 == 1) inTripleDouble = false
                continue
            }
            if (inTripleSingle) {
                if (tripleSingleCount % 2 == 1) inTripleSingle = false
                continue
            }
            if (tripleDoubleCount % 2 == 1) {
                inTripleDouble = true
                continue
            }
            if (tripleSingleCount % 2 == 1) {
                inTripleSingle = true
                continue
            }

            val codeOnly = rawLine.substringBefore('#')
            val fromMatch = FROM_STMT_REGEX.find(codeOnly)
            if (fromMatch != null) {
                resolveImportToPackage(fromMatch.groupValues[1], localModuleNames)?.let(detected::add)
                continue
            }

            val importMatch = IMPORT_STMT_REGEX.find(codeOnly)
            if (importMatch != null) {
                importMatch.groupValues[1].split(',').forEach { part ->
                    val moduleToken = part.trim()
                        .substringBefore(" as ")
                        .trim()
                    resolveImportToPackage(moduleToken, localModuleNames)?.let(detected::add)
                }
            }
        }
        return detected.toList()
    }

    /**
     * Parses a requirements.txt file into (normalizedPackageName, optionalVersionPin) pairs.
     */
    fun parseRequirementsTxt(content: String): List<Pair<String, String?>> {
        val result = LinkedHashMap<String, String?>()
        for (rawLine in content.lineSequence()) {
            val cleaned = rawLine.substringBefore('#').substringBefore(';').trim()
            if (cleaned.isEmpty() || cleaned.startsWith("-")) continue
            val match = REQUIREMENT_LINE_REGEX.find(cleaned) ?: continue
            val name = normalizePackageName(match.groupValues[1])
            if (!isValidPackageName(name)) continue
            val operator = match.groupValues[2]
            val version = match.groupValues[3].takeIf { it.isNotEmpty() && operator == "==" }
            result[name] = version
        }
        return result.entries.map { it.key to it.value }
    }

    /**
     * Returns required packages that are not yet present in [installed].
     */
    fun findMissingPackages(
        required: List<String>,
        installed: List<InstalledPackage>,
    ): List<String> {
        val installedSet = installed.map { normalizePackageName(it.normalizedName) }.toSet()
        return required
            .map(::normalizePackageName)
            .distinct()
            .filter { it.isNotEmpty() && it !in installedSet }
    }

    /**
     * Builds a deterministic pip install command routing native packages to `--extra-index-url`.
     */
    fun buildInstallCommand(
        rawName: String,
        versionPin: String? = null,
        extraIndexUrl: String = NATIVE_WHEEL_INDEX_URL,
    ): String {
        val normalized = normalizePackageName(rawName)
        val pinned = versionPin?.trim()?.takeIf { it.isNotEmpty() }?.let { "$normalized==$it" } ?: normalized
        return if (normalized in KNOWN_NATIVE_PACKAGES) {
            "python3 -m pip install --extra-index-url $extraIndexUrl $pinned"
        } else {
            "python3 -m pip install $pinned"
        }
    }

    /**
     * Detects basic version conflicts where a candidate package already exists with a pinned different version.
     */
    fun checkConflicts(
        installed: List<InstalledPackage>,
        rawName: String,
        requestedVersion: String?,
    ): String? {
        val normalized = normalizePackageName(rawName)
        val existing = installed.firstOrNull { it.normalizedName == normalized } ?: return null
        val requested = requestedVersion?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return if (existing.isPinned && existing.version != requested) {
            "Conflict: $normalized is pinned at ${existing.version} (requested $requested)."
        } else {
            null
        }
    }
}
