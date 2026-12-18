package com.tebaldi.coincalc.service

private val VER_HEADING_RE = Regex("^##\\s+\\[([^\\]]+)]")

fun stripWarningsAndHeader(mdText: String): String {
    val lines = mdText.lines()
    val idx = lines.indexOfFirst { VER_HEADING_RE.containsMatchIn(it.trim()) }
    if (idx < 0) return mdText.trim()
    return lines.drop(idx).joinToString("\n").trim()
}

private fun parseSemVerParts(v: String): List<Int> =
    v.trim()
        .replace(Regex("^(android|flutter|linux|windows|macos)-", RegexOption.IGNORE_CASE), "")
        .removePrefix("v")
        .removePrefix("V")
        .split(".")
        .map { p -> p.filter { it.isDigit() }.toIntOrNull() ?: 0 }

private fun cmpSemVer(a: String, b: String): Int {
    val pa = parseSemVerParts(a)
    val pb = parseSemVerParts(b)
    val len = maxOf(pa.size, pb.size)
    for (i in 0 until len) {
        val va = pa.getOrElse(i) { 0 }
        val vb = pb.getOrElse(i) { 0 }
        if (va != vb) return va.compareTo(vb)
    }
    return 0
}

fun extractVersionDiffMarkdown(
    changelogContent: String,
    installedVersion: String,
    latestVersion: String,
    remoteBody: String = "",
): String {
    val versionsOnly = stripWarningsAndHeader(changelogContent)
    val sections = mutableListOf<Pair<String, String>>()
    var curVer: String? = null
    val buf = mutableListOf<String>()

    for (line in versionsOnly.lines()) {
        val m = VER_HEADING_RE.find(line.trim())
        if (m != null) {
            if (curVer != null && buf.isNotEmpty()) {
                sections.add(curVer to buf.joinToString("\n").trim())
            }
            curVer = m.groupValues[1]
            buf.clear()
            buf.add(line)
        } else if (curVer != null) {
            buf.add(line)
        }
    }
    if (curVer != null && buf.isNotEmpty()) {
        sections.add(curVer to buf.joinToString("\n").trim())
    }

    val missed = sections.filter { (v, _) ->
        cmpSemVer(v, installedVersion) > 0 && cmpSemVer(v, latestVersion) <= 0
    }.map { it.second }

    if (missed.isNotEmpty()) return missed.joinToString("\n\n")
    if (remoteBody.trim().isNotEmpty()) return stripWarningsAndHeader(remoteBody)
    return sections.firstOrNull()?.second ?: ""
}

fun extractShortUpdateBullets(mdBody: String, maxItems: Int = 4): List<String> {
    val cleaned = stripWarningsAndHeader(mdBody)
    val out = mutableListOf<String>()
    for (raw in cleaned.lines()) {
        val s = raw.trim()
        if (s.isEmpty() || s.startsWith("#") || s == "---") continue
        if (s.startsWith("- ") || s.startsWith("* ") || s.startsWith("• ")) {
            var item = s.drop(2).trim()
                .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
                .replace(Regex("`([^`]+)`"), "$1")
                .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            if (item.length > 84) item = item.take(81).trimEnd() + "..."
            if (item.isNotEmpty() && item !in out) {
                out.add(item)
                if (out.size >= maxItems) break
            }
        }
    }
    return out
}

fun splitUpdatePreviewAndFull(diffMd: String, previewLines: Int = 7): Pair<String, String> {
    val cleaned = stripWarningsAndHeader(diffMd)
    val lines = cleaned.lines().filter { it.trim() != "---" }
    if (lines.size <= previewLines) return cleaned to cleaned
    return lines.take(previewLines).joinToString("\n").trim() to cleaned
}
