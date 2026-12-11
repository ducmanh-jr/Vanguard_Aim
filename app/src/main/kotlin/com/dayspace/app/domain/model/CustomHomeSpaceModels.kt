package com.dayspace.app.domain.model

enum class CustomSpacePurpose(val labelVi: String, val labelEn: String) {
    FEED_ONLY("Chỉ đăng tin", "Feed Posts Only"),
    MARKDOWN_ONLY("Code & File Markdown", "Markdown & Code"),
    TASKS("Công việc", "Tasks"),
    NOTES("Ghi chú nhanh", "Quick Notes")
}

enum class CustomGestureLetter(val letter: String) {
    P("P"),
    V("V"),
    Z("Z"),
    C("C"),
    S("S"),
    M("M")
}

data class CustomHomeSpace(
    val spaceId: Int,
    val name: String,
    val purpose: CustomSpacePurpose,
    val gestureLetter: CustomGestureLetter
)

object CustomHomeSpaceCodec {
    private const val RECORD_SEP = "\n"
    private const val FIELD_SEP = "\t"

    fun encode(spaces: List<CustomHomeSpace>): String {
        return spaces.joinToString(RECORD_SEP) { s ->
            val safeName = s.name.replace("\t", " ").replace("\n", " ").trim()
            listOf(s.spaceId.toString(), safeName, s.purpose.name, s.gestureLetter.name).joinToString(FIELD_SEP)
        }
    }

    fun decode(raw: String?): List<CustomHomeSpace> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size < 4) return@mapNotNull null
                val spaceId = parts[0].toIntOrNull() ?: return@mapNotNull null
                val name = parts[1].trim()
                val purpose = CustomSpacePurpose.entries.find { it.name == parts[2] } ?: CustomSpacePurpose.FEED_ONLY
                val letter = CustomGestureLetter.entries.find { it.name == parts[3] } ?: CustomGestureLetter.P
                if (spaceId >= 100 && name.isNotBlank()) {
                    CustomHomeSpace(spaceId, name, purpose, letter)
                } else {
                    null
                }
            }
            .toList()
    }
}
