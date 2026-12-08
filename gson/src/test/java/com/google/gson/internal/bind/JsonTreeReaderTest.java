/*
 * Copyright (C) 2017 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.google.gson.internal.bind;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertThrows;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.common.MoreAsserts;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.MalformedJsonException;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

@SuppressWarnings("resource")
public class JsonTreeReaderTest {
  @Test
  public void testSkipValue_emptyJsonObject() throws IOException {
    JsonTreeReader in = new JsonTreeReader(new JsonObject());
    in.skipValue();
    assertThat(in.peek()).isEqualTo(JsonToken.END_DOCUMENT);
    assertThat(in.getPath()).isEqualTo("$");
  }

  @Test
  public void testSkipValue_filledJsonObject() throws IOException {
    JsonObject jsonObject = new JsonObject();
    JsonArray jsonArray = new JsonArray();
    jsonArray.add('c');
    jsonArray.add("text");
    jsonObject.add("a", jsonArray);
    jsonObject.addProperty("b", true);
    jsonObject.addProperty("i", 1);
    jsonObject.add("n", JsonNull.INSTANCE);
    JsonObject jsonObject2 = new JsonObject();
    jsonObject2.addProperty("n", 2L);
    jsonObject.add("o", jsonObject2);
    jsonObject.addProperty("s", "text");
    JsonTreeReader in = new JsonTreeReader(jsonObject);
    in.skipValue();
    assertThat(in.peek()).isEqualTo(JsonToken.END_DOCUMENT);
    assertThat(in.getPath()).isEqualTo("$");
  }

  @Test
  public void testSkipValue_name() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("a", "value");
    JsonTreeReader in = new JsonTreeReader(jsonObject);
    in.beginObject();
    in.skipValue();
    assertThat(in.peek()).isEqualTo(JsonToken.STRING);
    assertThat(in.getPath()).isEqualTo("$.<skipped>");
    assertThat(in.nextString()).isEqualTo("value");
  }

  @Test
  public void testSkipValue_afterEndOfDocument() throws IOException {
    JsonTreeReader reader = new JsonTreeReader(new JsonObject());
    reader.beginObject();
    reader.endObject();
    assertThat(reader.peek()).isEqualTo(JsonToken.END_DOCUMENT);

    assertThat(reader.getPath()).isEqualTo("$");
    reader.skipValue();
    assertThat(reader.peek()).isEqualTo(JsonToken.END_DOCUMENT);
    assertThat(reader.getPath()).isEqualTo("$");
  }

  @Test
  public void testSkipValue_atArrayEnd() throws IOException {
    JsonTreeReader reader = new JsonTreeReader(new JsonArray());
    reader.beginArray();
    reader.skipValue();
    assertThat(reader.peek()).isEqualTo(JsonToken.END_DOCUMENT);
    assertThat(reader.getPath()).isEqualTo("$");
  }

  @Test
  public void testSkipValue_atObjectEnd() throws IOException {
    JsonTreeReader reader = new JsonTreeReader(new JsonObject());
    reader.beginObject();
    reader.skipValue();
    assertThat(reader.peek()).isEqualTo(JsonToken.END_DOCUMENT);
    assertThat(reader.getPath()).isEqualTo("$");
  }

  @Test
  public void testHasNext_endOfDocument() throws IOException {
    JsonTreeReader reader = new JsonTreeReader(new JsonObject());
    reader.beginObject();
    reader.endObject();
    assertThat(reader.hasNext()).isFalse();
  }

  /**
   * Regression test for the {@link JsonTreeReader} counterpart of the non-ASCII digit validation
   * added for the streaming {@link JsonReader} in <a
   * href="https://github.com/google/gson/issues/2994">#2994</a> / <a
   * href="https://github.com/google/gson/pull/2995">#2995</a>. A string token parsed as an {@code
   * int} or {@code long} must reject non-ASCII digit variants (e.g. full-width digits U+FF10-FF19),
   * which {@link Integer#parseInt} and {@link Long#parseLong} would otherwise silently coerce.
   * Without this the tree-based path diverges from the streaming path.
   */
  @Test
  public void testNextIntRejectsNonAsciiDigits() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("x", "１２３"); // full-width digits
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    var unused = reader.nextName();
    MalformedJsonException e = assertThrows(MalformedJsonException.class, () -> reader.nextInt());
    assertThat(e).hasMessageThat().contains("non-ASCII");
    assertThat(e).hasMessageThat().contains("path $.x");
  }

  /** See {@link #testNextIntRejectsNonAsciiDigits}. */
  @Test
  public void testNextLongRejectsNonAsciiDigits() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("y", "１２３");
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    var unused = reader.nextName();
    MalformedJsonException e = assertThrows(MalformedJsonException.class, () -> reader.nextLong());
    assertThat(e).hasMessageThat().contains("non-ASCII");
    assertThat(e).hasMessageThat().contains("path $.y");
  }

  /**
   * Confirms ASCII digits in a string token still parse normally after the non-ASCII validation was
   * added, for both {@code int} and {@code long}.
   */
  @Test
  public void testNextIntAndLongAcceptAsciiDigitsInString() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("i", "123");
    jsonObject.addProperty("l", "456");
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("i");
    assertThat(reader.nextInt()).isEqualTo(123);
    assertThat(reader.nextName()).isEqualTo("l");
    assertThat(reader.nextLong()).isEqualTo(456L);
  }

  /**
   * Regression test for the {@link JsonTreeReader} counterpart of the location reporting added for
   * {@link JsonReader} in <a href="https://github.com/google/gson/issues/1564">#1564</a>. When a
   * numeric value cannot be parsed, the thrown {@link NumberFormatException} must include the JSON
   * path, consistent with the streaming {@code JsonReader} implementation.
   */
  @Test
  public void testNextDoubleNumberFormatExceptionContainsLocation() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("x", "");
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    var unused = reader.nextName();
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextDouble());
    assertThat(e).hasMessageThat().contains("path $.x");
  }

  /** See {@link #testNextDoubleNumberFormatExceptionContainsLocation}. */
  @Test
  public void testNextIntNumberFormatExceptionContainsLocation() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("x", "");
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    var unused = reader.nextName();
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextInt());
    assertThat(e).hasMessageThat().contains("path $.x");
  }

  /** See {@link #testNextDoubleNumberFormatExceptionContainsLocation}. */
  @Test
  public void testNextLongNumberFormatExceptionContainsLocation() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("y", "");
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    var unused = reader.nextName();
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextLong());
    assertThat(e).hasMessageThat().contains("path $.y");
  }

  @Test
  public void testCustomJsonElementSubclass() throws IOException {
    @SuppressWarnings("deprecation") // superclass constructor
    class CustomSubclass extends JsonElement {
      @Override
      public JsonElement deepCopy() {
        return this;
      }
    }

    JsonArray array = new JsonArray();
    array.add(new CustomSubclass());

    JsonTreeReader reader = new JsonTreeReader(array);
    reader.beginArray();

    // Should fail due to custom JsonElement subclass
    var e = assertThrows(MalformedJsonException.class, () -> reader.peek());
    assertThat(e)
        .hasMessageThat()
        .isEqualTo(
            "Custom JsonElement subclass " + CustomSubclass.class.getName() + " is not supported");
  }

  /**
   * {@link JsonTreeReader} ignores nesting limit because:
   *
   * <ul>
   *   <li>It is an internal class and often created implicitly without the user having access to it
   *       (as {@link JsonReader}), so they cannot easily adjust the limit
   *   <li>{@link JsonTreeReader} may be created based on an existing {@link JsonReader}; in that
   *       case it would be necessary to propagate settings to account for a custom nesting limit,
   *       see also related https://github.com/google/gson/pull/2151
   *   <li>Nesting limit as protection against {@link StackOverflowError} is not that relevant for
   *       {@link JsonTreeReader} because a deeply nested {@link JsonElement} tree would first have
   *       to be constructed; and if it is constructed from a regular {@link JsonReader}, then its
   *       nesting limit would already apply
   * </ul>
   */
  @Test
  public void testNestingLimitIgnored() throws IOException {
    int limit = 10;
    JsonArray json = new JsonArray();
    JsonArray current = json;
    // This adds additional `limit` nested arrays, so in total there are `limit + 1` arrays
    for (int i = 0; i < limit; i++) {
      JsonArray nested = new JsonArray();
      current.add(nested);
      current = nested;
    }

    JsonTreeReader reader = new JsonTreeReader(json);
    reader.setNestingLimit(limit);
    assertThat(reader.getNestingLimit()).isEqualTo(limit);

    for (int i = 0; i < limit; i++) {
      reader.beginArray();
    }
    // Does not throw exception; limit is ignored
    reader.beginArray();

    reader.endArray();
    for (int i = 0; i < limit; i++) {
      reader.endArray();
    }
    assertThat(reader.peek()).isEqualTo(JsonToken.END_DOCUMENT);
    reader.close();
  }

  @Test
  public void testCharacterOffset() {
    JsonTreeReader reader = new JsonTreeReader(new JsonObject());
    assertThat(reader.getCharacterOffset()).isEqualTo(-1L);
  }

  /**
   * {@link JsonTreeReader} effectively replaces the complete reading logic of {@link JsonReader} to
   * read from a {@link JsonElement} instead of a {@link Reader}. Therefore all relevant methods of
   * {@code JsonReader} must be overridden.
   */
  @Test
  public void testOverrides() {
    List<String> ignoredMethods =
        Arrays.asList(
            "setLenient(boolean)",
            "isLenient()",
            "setStrictness(com.google.gson.Strictness)",
            "getStrictness()",
            "setNestingLimit(int)",
            "getNestingLimit()");
    MoreAsserts.assertOverridesMethods(JsonReader.class, JsonTreeReader.class, ignoredMethods);
  }

  @Test
  public void testNextIntThrowsForFractionalDouble() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("value", 42.123);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextInt());
    assertThat(e).hasMessageThat().contains("Expected an int but was 42.123");
    assertThat(e).hasMessageThat().contains("path $.value");
  }

  @Test
  public void testNextLongThrowsForFractionalDouble() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("value", 42.123);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextLong());
    assertThat(e).hasMessageThat().contains("Expected a long but was 42.123");
    assertThat(e).hasMessageThat().contains("path $.value");
  }

  @Test
  public void testNextLongThrowsForDoubleAtLongMaxPlusOne() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("value", 0x1p63);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextLong());
    assertThat(e).hasMessageThat().contains("Expected a long but was");
    assertThat(e).hasMessageThat().contains("path $.value");

    JsonObject jsonObject2 = new JsonObject();
    jsonObject2.addProperty("value", 0x1p63f);
    JsonTreeReader reader2 = new JsonTreeReader(jsonObject2);
    reader2.beginObject();
    assertThat(reader2.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader2.nextLong());

    JsonObject jsonObject3 = new JsonObject();
    jsonObject3.addProperty("value", -0x1p63);
    JsonTreeReader reader3 = new JsonTreeReader(jsonObject3);
    reader3.beginObject();
    assertThat(reader3.nextName()).isEqualTo("value");
    assertThat(reader3.nextLong()).isEqualTo(Long.MIN_VALUE);
  }

  @Test
  public void testNextIntThrowsForDoubleAtIntMaxPlusOne() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("value", 0x1p31);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextInt());
    assertThat(e).hasMessageThat().contains("Expected an int but was");
    assertThat(e).hasMessageThat().contains("path $.value");

    JsonObject jsonObject2 = new JsonObject();
    jsonObject2.addProperty("value", -0x1p31);
    JsonTreeReader reader2 = new JsonTreeReader(jsonObject2);
    reader2.beginObject();
    assertThat(reader2.nextName()).isEqualTo("value");
    assertThat(reader2.nextInt()).isEqualTo(Integer.MIN_VALUE);
  }

  @Test
  public void testNextIntAndLongAcceptIntegralDouble() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("i", 42.0);
    jsonObject.addProperty("l", -7.0);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("i");
    assertThat(reader.nextInt()).isEqualTo(42);
    assertThat(reader.nextName()).isEqualTo("l");
    assertThat(reader.nextLong()).isEqualTo(-7L);
  }

  @Test
  public void testNextIntThrowsForLongOverflow() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("foo", 10000000000L);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("foo");
    NumberFormatException e = assertThrows(NumberFormatException.class, () -> reader.nextInt());
    assertThat(e).hasMessageThat().contains("Expected an int but was 10000000000");
    assertThat(e).hasMessageThat().contains("path $.foo");
  }

  @Test
  public void testNextLongAcceptsLongValue() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("foo", 10000000000L);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("foo");
    assertThat(reader.nextLong()).isEqualTo(10000000000L);
  }

  @Test
  public void testNextLongBigDecimal() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("value", new BigDecimal("9223372036854775807"));
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    assertThat(reader.nextLong()).isEqualTo(Long.MAX_VALUE);

    JsonObject jsonObject2 = new JsonObject();
    jsonObject2.addProperty("value", new BigDecimal("9223372036854775807.5"));
    JsonTreeReader reader2 = new JsonTreeReader(jsonObject2);
    reader2.beginObject();
    assertThat(reader2.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader2.nextLong());

    JsonObject jsonObject3 = new JsonObject();
    jsonObject3.addProperty("value", new BigDecimal("9223372036854775808"));
    JsonTreeReader reader3 = new JsonTreeReader(jsonObject3);
    reader3.beginObject();
    assertThat(reader3.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader3.nextLong());

    JsonObject jsonObject4 = new JsonObject();
    jsonObject4.addProperty("value", new BigDecimal("42.123"));
    JsonTreeReader reader4 = new JsonTreeReader(jsonObject4);
    reader4.beginObject();
    assertThat(reader4.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader4.nextLong());
  }

  @Test
  public void testNextIntBigDecimalAndBigInteger() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("value", new BigDecimal("2147483647"));
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    assertThat(reader.nextInt()).isEqualTo(Integer.MAX_VALUE);

    JsonObject jsonObject2 = new JsonObject();
    jsonObject2.addProperty("value", new BigDecimal("2147483648"));
    JsonTreeReader reader2 = new JsonTreeReader(jsonObject2);
    reader2.beginObject();
    assertThat(reader2.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader2.nextInt());

    JsonObject jsonObject3 = new JsonObject();
    jsonObject3.addProperty("value", new BigDecimal("42.5"));
    JsonTreeReader reader3 = new JsonTreeReader(jsonObject3);
    reader3.beginObject();
    assertThat(reader3.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader3.nextInt());

    JsonObject jsonObject4 = new JsonObject();
    jsonObject4.addProperty("value", BigInteger.valueOf(42));
    JsonTreeReader reader4 = new JsonTreeReader(jsonObject4);
    reader4.beginObject();
    assertThat(reader4.nextName()).isEqualTo("value");
    assertThat(reader4.nextInt()).isEqualTo(42);

    JsonObject jsonObject5 = new JsonObject();
    jsonObject5.addProperty("value", BigInteger.valueOf(2147483648L));
    JsonTreeReader reader5 = new JsonTreeReader(jsonObject5);
    reader5.beginObject();
    assertThat(reader5.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader5.nextInt());
  }

  @Test
  public void testNextLongBigInteger() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("value", BigInteger.valueOf(Long.MAX_VALUE));
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    assertThat(reader.nextLong()).isEqualTo(Long.MAX_VALUE);

    JsonObject jsonObject2 = new JsonObject();
    jsonObject2.addProperty("value", BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.ONE));
    JsonTreeReader reader2 = new JsonTreeReader(jsonObject2);
    reader2.beginObject();
    assertThat(reader2.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader2.nextLong());
  }

  @Test
  public void testNextIntAndLongLazilyParsedNumber() throws IOException {
    JsonObject jsonObject = JsonParser.parseString("{\"value\": 42.123}").getAsJsonObject();
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader.nextInt());

    JsonObject jsonObject2 = JsonParser.parseString("{\"value\": 42.123}").getAsJsonObject();
    JsonTreeReader reader2 = new JsonTreeReader(jsonObject2);
    reader2.beginObject();
    assertThat(reader2.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader2.nextLong());

    JsonObject jsonObject3 = JsonParser.parseString("{\"value\": 42}").getAsJsonObject();
    JsonTreeReader reader3 = new JsonTreeReader(jsonObject3);
    reader3.beginObject();
    assertThat(reader3.nextName()).isEqualTo("value");
    assertThat(reader3.nextInt()).isEqualTo(42);

    JsonObject jsonObject4 = JsonParser.parseString("{\"value\": 10000000000}").getAsJsonObject();
    JsonTreeReader reader4 = new JsonTreeReader(jsonObject4);
    reader4.beginObject();
    assertThat(reader4.nextName()).isEqualTo("value");
    assertThat(reader4.nextLong()).isEqualTo(10000000000L);

    JsonObject jsonObject5 = JsonParser.parseString("{\"value\": 10000000000}").getAsJsonObject();
    JsonTreeReader reader5 = new JsonTreeReader(jsonObject5);
    reader5.beginObject();
    assertThat(reader5.nextName()).isEqualTo("value");
    assertThrows(NumberFormatException.class, () -> reader5.nextInt());
  }

  @Test
  public void testNextIntAndLongAcceptMinValues() throws IOException {
    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("l", Long.MIN_VALUE);
    jsonObject.addProperty("i", Integer.MIN_VALUE);
    JsonTreeReader reader = new JsonTreeReader(jsonObject);
    reader.beginObject();
    assertThat(reader.nextName()).isEqualTo("l");
    assertThat(reader.nextLong()).isEqualTo(Long.MIN_VALUE);
    assertThat(reader.nextName()).isEqualTo("i");
    assertThat(reader.nextInt()).isEqualTo(Integer.MIN_VALUE);
  }
}
