package com.kira.shell.system

import org.json.JSONArray
import org.json.JSONObject

object FrozenPackagesBackup {
    fun encodeFrozenPackages(packageNames: List<String>): String {
        val packagesArray = JSONArray()
        packageNames.distinct().sorted().forEach { packagesArray.put(it) }
        return JSONObject()
            .put("app", "Kira")
            .put("version", 1)
            .put("kind", "frozen-packages")
            .put("frozenPackages", packagesArray)
            .toString(2)
    }

    fun decodeFrozenPackages(rawJson: String): List<String> {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return emptyList()

        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val obj = JSONObject(trimmed)
            obj.optJSONArray("frozenPackages")
                ?: obj.optJSONArray("packages")
                ?: obj.optJSONArray("frozen")
                ?: JSONArray()
        }

        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i).trim()
                if (value.isPackageNameLike()) add(value)
            }
        }.distinct().sorted()
    }

    private fun String.isPackageNameLike(): Boolean =
        isNotBlank() && all { it.isLetterOrDigit() || it == '.' || it == '_' }
}
