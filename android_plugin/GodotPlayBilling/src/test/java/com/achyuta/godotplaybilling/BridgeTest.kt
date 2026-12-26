package com.achyuta.godotplaybilling

import io.mockk.mockk
import org.godotengine.godot.Dictionary
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Checks the methods and signals Godot sees against `tests/fixtures/bridge.json`. The GDScript tests
 * check their fake plugin against the same file, so the fake cannot drift from the real one.
 */
class BridgeTest {

    private val bridge = JSONObject(textResource("bridge.json"))

    @Test
    fun `methods match the shared fixture`() {
        val methods = GodotPlayBilling::class.java.declaredMethods
            .filter { it.isAnnotationPresent(UsedByGodot::class.java) }
            .associate { method ->
                method.name to method.parameterTypes.map(::godotType) + "->" + godotType(method.returnType)
            }

        assertEquals(bridge.getJSONObject("methods").toTypeLists(), methods)
    }

    @Test
    fun `signals match the shared fixture`() {
        val signals = GodotPlayBilling(mockk(relaxed = true)).pluginSignals
            .associate { it!!.name to paramTypes(it).map(::godotType) }

        assertEquals(bridge.getJSONObject("signals").toTypeLists(), signals)
        assertEquals(Signal.entries.map { it.value }.toSet(), signals.keys)
    }

    private fun godotType(type: Class<*>): String = when (type) {
        Void.TYPE -> "void"
        Boolean::class.java -> "bool"
        Int::class.java, Int::class.javaObjectType -> "int"
        String::class.java -> "String"
        Array<String>::class.java -> "PackedStringArray"
        Dictionary::class.java -> "Dictionary"
        else -> error("No Godot type listed for $type")
    }

    /** The parameter types of [SignalInfo] are not public. */
    private fun paramTypes(signal: SignalInfo): List<Class<*>> =
        SignalInfo::class.java.getDeclaredMethod("getParamTypes")
            .apply { isAccessible = true }
            .invoke(signal)
            .let { (it as Array<*>).map { type -> type as Class<*> } }

    private fun JSONObject.toTypeLists(): Map<String, List<String>> =
        keys().asSequence().associateWith { key ->
            val types: JSONArray = getJSONArray(key)
            List(types.length()) { types.getString(it) }
        }
}
