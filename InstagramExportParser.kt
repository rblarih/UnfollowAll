package com.example.unfollowall

import org.json.JSONArray
import org.json.JSONObject

object InstagramExportParser {
    fun parseList(raw: String): Set<String> {
        val result = linkedSetOf<String>()
        fun collect(value: Any?) {
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) collect(value.opt(i))
                is JSONObject -> {
                    val data = value.optJSONArray("string_list_data")
                    if (data != null) {
                        for (i in 0 until data.length()) {
                            val item = data.optJSONObject(i) ?: continue
                            val name = item.optString("value").trim().removePrefix("@")
                            if (name.isNotBlank()) result.add(name.lowercase())
                        }
                    } else {
                        val keys = value.keys()
                        while (keys.hasNext()) collect(value.opt(keys.next()))
                    }
                }
            }
        }
        collect(org.json.JSONTokener(raw).nextValue())
        return result
    }
}
