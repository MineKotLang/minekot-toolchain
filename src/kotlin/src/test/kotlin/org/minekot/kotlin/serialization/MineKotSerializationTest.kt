package org.minekot.kotlin.serialization

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import kotlin.io.path.writeText

class MineKotSerializationTest {
    @Serializable
    data class Sample(val name: String, val count: Int = 1)

    class SampleDocument(private val title: String) : AbstractJsonDocument() {
        override fun build(builder: JsonObjectBuilder) {
            with(builder) {
                str["title"] = title
                array("tags") {
                    +"kotlin"
                    +"dsl"
                }
            }
        }
    }

    @Test
    fun `json result codecs round trip and capture failures`() {
        val encoded = encodeJsonResult(Sample("minekot")).getOrThrow()
        val decoded = decodeJsonResult<Sample>(encoded).getOrThrow()

        assertEquals(Sample("minekot"), decoded)
        assertTrue(decodeJsonResult<Sample>("{").isFailure)
    }

    @Test
    fun `json path helpers round trip`() {
        val path = Files.createTempDirectory("minekot-json").resolve("sample.json")

        path.writeJsonResult(Sample.serializer(), Sample("minekot")).getOrThrow()

        assertEquals(Sample("minekot"), path.readJsonResult(Sample.serializer()).getOrThrow())
    }

    @Test
    fun `json read result captures failure`() {
        val path = Files.createTempDirectory("minekot-json").resolve("sample.json")
        path.writeText("{")

        assertTrue(path.readJsonResult(Sample.serializer()).isFailure)
    }

    @Test
    fun `config helper writes default when missing`() {
        val path = Files.createTempDirectory("minekot-json").resolve("sample.json")

        val config = path.readJsonConfig(Sample.serializer(), Sample("default"))

        assertEquals(Sample("default"), config)
        assertEquals(Sample("default"), path.readJsonResult(Sample.serializer()).getOrThrow())
    }

    @Test
    fun `strict json rejects unknown keys`() {
        val result = decodeJsonResult<Sample>("""{"name":"minekot","extra":true}""", StrictMineKotJson)

        assertTrue(result.isFailure)
    }

    @Test
    fun `json object helper sorts fields`() {
        val json = mapOf("b" to "2", "a" to "1").toJsonObject()

        assertEquals(JsonPrimitive("1"), json["a"])
        assertEquals(listOf("a", "b"), json.keys.toList())
    }

    @Test
    fun `json migration removes boilerplate`() {
        val source = buildJson {
            num["version"] = 1
            str["name"] = "old"
            bool["enabled"] = true
        }
        val migrated = source.migrateJsonConfig(
            currentVersion = source.intOrNull("version") ?: 0,
            targetVersion = 2,
            migrations = listOf(
                JsonMigration(1, 2) { current ->
                    buildJson {
                        num["version"] = 2
                        str["name"] = "${current.stringOrNull("name")}-new"
                        bool["enabled"] = current.booleanOrNull("enabled") == true
                    }
                },
            ),
        ).getOrThrow()

        assertEquals("old-new", migrated.stringOrNull("name"))
        assertEquals(2, migrated.intOrNull("version"))
        assertEquals(true, migrated.booleanOrNull("enabled"))
    }

    @Test
    fun `json dsl supports indexer assignments, nested blocks, and serializable data classes`() {
        val sample = Sample("kommon", count = 7)
        val payload = buildJson {
            key["coolArray"] = arrayOf(1, 2, 3)
            key["coolArray2"] = array {
                add(1)
                add(2)
                add(3)
            }
            array("coolStrings") {
                +"wow"
                +"such"
                +"cool"
            }
            obj("coolObject") {
                str["coolKey"] = "coolValue"
                num["coolNumber"] = 1234567890
            }
            array("objects") {
                obj {
                    str["waow"] = ":3"
                }
                add(sample)
            }
            key["painAndSuffering"] = null
            bool["coolBool"] = true
            key["sample"] = sample
        }

        assertEquals(listOf(1, 2, 3), payload["coolArray"]!!.jsonArray.map { it.jsonPrimitive.content.toInt() })
        assertEquals(listOf(1, 2, 3), payload["coolArray2"]!!.jsonArray.map { it.jsonPrimitive.content.toInt() })
        assertEquals("coolValue", payload["coolObject"]!!.jsonObject.stringOrNull("coolKey"))
        assertEquals(1234567890, payload["coolObject"]!!.jsonObject.intOrNull("coolNumber"))
        assertEquals(":3", payload["objects"]!!.jsonArray[0].jsonObject.stringOrNull("waow"))
        assertEquals("kommon", payload["objects"]!!.jsonArray[1].jsonObject.stringOrNull("name"))
        assertEquals(JsonNull, payload["painAndSuffering"])
        assertEquals(true, payload.booleanOrNull("coolBool"))
        assertEquals("kommon", payload["sample"]!!.jsonObject.stringOrNull("name"))
        assertEquals(7, payload["sample"]!!.jsonObject.intOrNull("count"))
    }

    @Test
    fun `abstract json document builds and serializes`() {
        val doc = SampleDocument("MineKot")
        val json = doc.toJsonObject()

        assertEquals("MineKot", json.stringOrNull("title"))
        assertTrue(doc.toJsonString().contains("kotlin"))
    }
}
