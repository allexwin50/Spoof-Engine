package com.example.data

object SpoofPropParser {

  private enum class Section {
    NONE,
    PROFILE,
    MAP,
  }

  fun parse(rawContent: String, sourceType: PropSourceType): SpoofConfig {
    val profiles = mutableListOf<SpoofProfile>()
    val mappings = linkedMapOf<String, String>()
    val mappingComments = linkedMapOf<String, String>()

    var currentSection = Section.NONE
    var currentProfileId: String? = null
    var currentProfileTitle: String? = null
    var currentProps = linkedMapOf<String, String>()
    var pendingComment: String? = null

    fun flushProfile() {
      val id = currentProfileId ?: return
      val extra = currentProps.filterKeys { it !in KNOWN_KEYS }
      profiles.add(
        SpoofProfile(
          id = id,
          displayName = currentProfileTitle?.takeIf { it.isNotBlank() } ?: formatDisplayName(id),
          manufacturer = currentProps["manufacturer"].orEmpty(),
          brand = currentProps["brand"].orEmpty(),
          device = currentProps["device"].orEmpty(),
          model = currentProps["model"].orEmpty(),
          name = currentProps["name"] ?: currentProps["product"].orEmpty(),
          board = currentProps["board"].orEmpty(),
          buildId = currentProps["build_id"] ?: currentProps["id"].orEmpty(),
          incremental = currentProps["incremental"].orEmpty(),
          type = currentProps["type"].orEmpty(),
          tags = currentProps["tags"].orEmpty(),
          fingerprint = currentProps["fingerprint"].orEmpty(),
          securityPatch = currentProps["security_patch"].orEmpty(),
          release = currentProps["release"].orEmpty(),
          deviceInitialSdkInt = currentProps["device_initial_sdk_int"].orEmpty(),
          extraProps = extra,
          isFixedSystem = sourceType == PropSourceType.SYSTEM_PRODUCT ||
            sourceType == PropSourceType.BUNDLED_TEMPLATE,
        )
      )
      currentProfileId = null
      currentProfileTitle = null
      currentProps = linkedMapOf()
    }

    rawContent.lineSequence().forEach { rawLine ->
      val line = rawLine.trim()
      if (line.isEmpty()) {
        pendingComment = null
        return@forEach
      }

      if (line.startsWith("#")) {
        val commentBody = line.removePrefix("#").trim()
        // Ignore template/legend comment lines
        if (!commentBody.contains("=") && !commentBody.startsWith("CHAVE NO")) {
          pendingComment = commentBody
        }
        return@forEach
      }

      if (line.startsWith("[") && line.endsWith("]")) {
        val sectionName = line.substring(1, line.length - 1).trim()
        when {
          sectionName.startsWith("profile.") -> {
            flushProfile()
            currentSection = Section.PROFILE
            currentProfileId = sectionName.removePrefix("profile.").trim()
            currentProfileTitle = pendingComment
            currentProps = linkedMapOf()
          }
          sectionName.equals("map", ignoreCase = true) -> {
            flushProfile()
            currentSection = Section.MAP
          }
          else -> {
            flushProfile()
            currentSection = Section.NONE
          }
        }
        pendingComment = null
        return@forEach
      }

      val eqIndex = line.indexOf('=')
      if (eqIndex > 0) {
        val key = line.substring(0, eqIndex).trim()
        val value = line.substring(eqIndex + 1).trim()
        when (currentSection) {
          Section.PROFILE -> {
            if (value.isNotEmpty()) {
              currentProps[key] = value
            }
          }
          Section.MAP -> {
            if (key.isNotEmpty() && value.isNotEmpty()) {
              mappings[key] = value
              if (!pendingComment.isNullOrBlank()) {
                mappingComments[key] = pendingComment!!
              }
            }
          }
          Section.NONE -> Unit
        }
        pendingComment = null
      }
    }

    flushProfile()

    return SpoofConfig(
      profiles = profiles,
      mappings = mappings,
      mappingComments = mappingComments,
      sourceType = sourceType,
    )
  }

  fun serialize(config: SpoofConfig): String = buildString {
    config.profiles.forEachIndexed { index, profile ->
      if (index > 0) appendLine()
      if (profile.displayName.isNotBlank()) {
        append("# ").appendLine(profile.displayName)
      }
      append("[profile.").append(profile.id).appendLine("]")
      profile.toPropMap().forEach { (key, value) ->
        append(key).append('=').appendLine(value)
      }
    }

    if (config.profiles.isNotEmpty()) {
      appendLine()
    }
    appendLine("[map]")
    config.mappings.forEach { (pkg, profileId) ->
      val comment = config.mappingComments[pkg]
      if (!comment.isNullOrBlank()) {
        append("# ").appendLine(comment)
      }
      append(pkg).append('=').appendLine(profileId)
    }
  }

  private fun formatDisplayName(id: String): String =
    id.split('_', '-', '.')
      .filter { it.isNotBlank() }
      .joinToString(" ") { part ->
        part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
      }

  private val KNOWN_KEYS = setOf(
    "manufacturer",
    "brand",
    "device",
    "model",
    "name",
    "product",
    "board",
    "build_id",
    "id",
    "incremental",
    "type",
    "tags",
    "fingerprint",
    "security_patch",
    "release",
    "device_initial_sdk_int",
  )
}
