/*
 * Copyright (C) 2021 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.gson;

import com.google.gson.internal.JsonReaderInternalAccess;
import com.google.gson.internal.LazilyParsedNumber;
import com.google.gson.internal.NumberLimits;
import com.google.gson.internal.bind.JsonTreeReader;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.MalformedJsonException;
import java.io.IOException;
import java.math.BigDecimal;

/**
 * An enumeration that defines two standard number reading strategies and a couple of strategies to
 * overcome some historical Gson limitations while deserializing numbers as {@link Object} and
 * {@link Number}.
 *
 * @see ToNumberStrategy
 * @see GsonBuilder#setObjectToNumberStrategy(ToNumberStrategy)
 * @see GsonBuilder#setNumberToNumberStrategy(ToNumberStrategy)
 * @since 2.8.9
 */
public enum ToNumberPolicy implements ToNumberStrategy {

  /**
   * Using this policy will ensure that numbers will be read as {@link Double} values.
   *
   * <p>This is the default strategy used during deserialization of numbers as {@link Object}.
   */
  DOUBLE {
    @Override
    public Double readNumber(JsonReader in) throws IOException {
      return in.nextDouble();
    }
  },

  /**
   * Using this policy will ensure that numbers are successfully read as {@link Number} value,
   * without any information loss. To achieve this the policy might fall back to creating a lazily
   * parsed number backed by a string. Users of this policy should not make any assumptions about
   * the exact {@code Number} implementation which will be used.
   *
   * <p>This is the default strategy used during deserialization of numbers as {@code Number}.
   */
  LAZILY_PARSED_NUMBER {
    @Override
    public Number readNumber(JsonReader in) throws IOException {
      boolean guaranteedValidJsonNumber = false;
      if (in.peek() == JsonToken.NUMBER) {
        Class<?> readerClass = in.getClass();
        // Only for `JsonReader` we know that `peek() == NUMBER` means the number string will be
        // valid; for other reader implementations this is not guaranteed, even `JsonTreeReader`
        // uses NUMBER if the value is any `Number` implementation
        if (readerClass == JsonReader.class) {
          if (JsonReaderInternalAccess.INSTANCE.isPeekedLong(in)) {
            long longValue = in.nextLong();
            int intValue = (int) longValue;
            boolean fitsInt = intValue == longValue;
            // Don't return `Long` here: when such a value is serialized, Gson looks up the
            // adapter for its runtime type, and `Long` is affected by
            // `LongSerializationPolicy.STRING`. Long.toString() is always a valid JSON number.
            return fitsInt
                ? (Number) intValue
                : new LazilyParsedNumber(Long.toString(longValue), true);
          }
          // Note: Don't try `JsonReader#nextDouble()` because it might be lossy

          guaranteedValidJsonNumber = true;
        } else if (readerClass == JsonTreeReader.class) {
          Number number = ((JsonTreeReader) in).nextJsonElement().getAsNumber();
          // Same as above: don't leak a `Long` which `LongSerializationPolicy.STRING` would
          // serialize as a JSON string
          return number instanceof Long
              ? new LazilyParsedNumber(number.toString(), true)
              : number;
        }
      }
      return new LazilyParsedNumber(in.nextString(), guaranteedValidJsonNumber);
    }
  },

  /**
   * Using this policy will ensure that numbers will be read as {@link Long} or {@link Double}
   * values depending on how JSON numbers are represented: {@code Long} if the JSON number can be
   * parsed as a {@code Long} value, or otherwise {@code Double} if it can be parsed as a {@code
   * Double} value. If the parsed double-precision number results in a positive or negative infinity
   * ({@link Double#isInfinite()}) or a NaN ({@link Double#isNaN()}) value and the {@code
   * JsonReader} is not {@link JsonReader#isLenient() lenient}, a {@link MalformedJsonException} is
   * thrown.
   */
  LONG_OR_DOUBLE {
    @Override
    public Number readNumber(JsonReader in) throws IOException, JsonParseException {
      // Avoid `number -> string -> long` when we know that number is a `long`
      if (in.peek() == JsonToken.NUMBER && JsonReaderInternalAccess.INSTANCE.isPeekedLong(in)) {
        return in.nextLong();
      }

      String value = in.nextString();
      if (value.indexOf('.') >= 0) {
        return parseAsDouble(value, in);
      } else {
        try {
          return Long.parseLong(value);
        } catch (NumberFormatException e) {
          return parseAsDouble(value, in);
        }
      }
    }

    private Number parseAsDouble(String value, JsonReader in) throws IOException {
      try {
        Double d = Double.valueOf(value);
        if ((d.isInfinite() || d.isNaN()) && !in.isLenient()) {
          throw new MalformedJsonException(
              "JSON forbids NaN and infinities: " + d + "; at path " + in.getPreviousPath());
        }
        return d;
      } catch (NumberFormatException e) {
        throw new JsonParseException(
            "Cannot parse " + value + "; at path " + in.getPreviousPath(), e);
      }
    }
  },

  /**
   * Using this policy will ensure that numbers will be read as numbers of arbitrary length using
   * {@link BigDecimal}.
   */
  BIG_DECIMAL {
    @Override
    public BigDecimal readNumber(JsonReader in) throws IOException {
      if (in.peek() == JsonToken.NUMBER && JsonReaderInternalAccess.INSTANCE.isPeekedLong(in)) {
        return BigDecimal.valueOf(in.nextLong());
      }

      String value = in.nextString();
      try {
        return NumberLimits.parseBigDecimal(value);
      } catch (NumberFormatException e) {
        throw new JsonParseException(
            "Cannot parse " + value + "; at path " + in.getPreviousPath(), e);
      }
    }
  }
}
