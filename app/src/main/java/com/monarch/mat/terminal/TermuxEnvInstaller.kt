package com.monarch.mat.terminal

/**
 * Generates idempotent Termux + slim Debian proot-distro setup scripts so any Node, Python,
 * or CLI tool installs cleanly on Android ARM64 with minimal storage footprint.
 */
object TermuxEnvInstaller {

    fun bootstrapProotEnvironmentCommand(): String = """
        pkg update -y && pkg upgrade -y && \
        pkg install -y proot-distro git curl wget nodejs python clang make openssh && \
        (proot-distro list --installed | grep -q debian || proot-distro install debian) && \
        proot-distro login debian -- bash -lc "apt-get update -y && apt-get install -y --no-install-recommends git curl wget python3 python3-pip python3-venv nodejs npm build-essential ca-certificates && apt-get clean && rm -rf /var/lib/apt/lists/*"
    """.trimIndent()

    fun installFreeAgentsCommand(): String = """
        proot-distro login debian -- bash -lc "\
        npm install -g --no-audit --no-fund opencode-ai || true; \
        pip3 install --no-cache-dir --break-system-packages aider-chat || true; \
        apt-get update -y && apt-get install -y --no-install-recommends gh || true; \
        apt-get clean && rm -rf /var/lib/apt/lists/*; \
        echo 'Free agents setup finished.'"
    """.trimIndent()

    fun installAppSecToolsCommand(): String = """
        proot-distro login debian -- bash -lc "\
        pip3 install --no-cache-dir --break-system-packages semgrep bandit && \
        apt-get update -y && apt-get install -y --no-install-recommends lynis yara || true; \
        apt-get clean && rm -rf /var/lib/apt/lists/*; \
        echo 'Defensive AppSec & Blue Team tools installed.'"
    """.trimIndent()

    fun installAnyToolCommand(packageName: String): String {
        val safePkg = packageName.trim().replace(Regex("[^a-zA-Z0-9._/@:-]"), "")
        return """
            proot-distro login debian -- bash -lc "\
            if apt-cache show '$safePkg' >/dev/null 2>&1; then apt-get install -y --no-install-recommends '$safePkg' && apt-get clean; \
            elif npm view '$safePkg' >/dev/null 2>&1; then npm install -g --no-audit --no-fund '$safePkg'; \
            else pip3 install --no-cache-dir --break-system-packages '$safePkg'; fi"
        """.trimIndent()
    }
}
