package com.example.rezeptplan.data.local

import androidx.room.TypeConverter
import com.example.rezeptplan.domain.model.Ingredient

/** Room-TypeConverter: Listen werden als JSON-Text gespeichert (siehe [JsonColumnCodec]). */
class Converters {

    @TypeConverter
    fun stringListToJson(value: List<String>): String = JsonColumnCodec.encodeStrings(value)

    @TypeConverter
    fun jsonToStringList(value: String): List<String> = JsonColumnCodec.decodeStrings(value)

    @TypeConverter
    fun ingredientsToJson(value: List<Ingredient>): String = JsonColumnCodec.encodeIngredients(value)

    @TypeConverter
    fun jsonToIngredients(value: String): List<Ingredient> = JsonColumnCodec.decodeIngredients(value)
}
