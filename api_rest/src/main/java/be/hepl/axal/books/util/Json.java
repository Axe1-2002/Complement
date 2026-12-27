package be.hepl.axal.books.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.Strictness;

import java.lang.reflect.Type;
import java.time.LocalDate;

public final class Json {
    private Json() {
    }

    private static class DateSerializer implements JsonSerializer<LocalDate> {
        @Override
        public JsonElement serialize(LocalDate date, Type type, JsonSerializationContext context) {
            return new JsonPrimitive(date.toString());
        }
    }

    public static final Gson GSON = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .registerTypeAdapter(LocalDate.class, new DateSerializer())
            .setPrettyPrinting()
            .create();
}
