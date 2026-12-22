/*
 * Copyright (C) 2008 Google Inc.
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

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;
import static org.junit.Assert.assertThrows;

import com.google.gson.common.MoreAsserts;
import com.google.gson.internal.LazilyParsedNumber;
import java.math.BigDecimal;
import java.math.BigInteger;
import org.junit.Test;

/**
 * Unit test for the {@link JsonPrimitive} class.
 *
 * @author Joel Leitch
 */
public class JsonPrimitiveTest {

  @SuppressWarnings("unused")
  @Test
  public void testNulls() {
    assertThrows(NullPointerException.class, () -> new JsonPrimitive((Boolean) null));
    assertThrows(NullPointerException.class, () -> new JsonPrimitive((Number) null));
    assertThrows(NullPointerException.class, () -> new JsonPrimitive((String) null));
    assertThrows(NullPointerException.class, () -> new JsonPrimitive((Character) null));
  }

  @Test
  public void testBoolean() {
    JsonPrimitive json = new JsonPrimitive(true);

    assertThat(json.isBoolean()).isTrue();
    assertThat(json.getAsBoolean()).isTrue();

    // Extra support for booleans
    json = new JsonPrimitive(1);
    assertThat(json.getAsBoolean()).isFalse();

    json = new JsonPrimitive("1");
    assertThat(json.getAsBoolean()).isFalse();

    json = new JsonPrimitive("true");
    assertThat(json.getAsBoolean()).isTrue();

    json = new JsonPrimitive("TrUe");
    assertThat(json.getAsBoolean()).isTrue();

    json = new JsonPrimitive("1.3");
    assertThat(json.getAsBoolean()).isFalse();
  }

  @Test
  public void testBooleanConstantsAndOf() {
    assertThat(JsonPrimitive.TRUE.isBoolean()).isTrue();
    assertThat(JsonPrimitive.TRUE.getAsBoolean()).isTrue();
    MoreAsserts.assertEqualsAndHashCode(JsonPrimitive.TRUE, new JsonPrimitive(true));

    assertThat(JsonPrimitive.FALSE.isBoolean()).isTrue();
    assertThat(JsonPrimitive.FALSE.getAsBoolean()).isFalse();
    MoreAsserts.assertEqualsAndHashCode(JsonPrimitive.FALSE, new JsonPrimitive(false));

    assertThat(JsonPrimitive.of(true)).isSameInstanceAs(JsonPrimitive.TRUE);
    assertThat(JsonPrimitive.of(false)).isSameInstanceAs(JsonPrimitive.FALSE);

    assertThat(JsonParser.parseString("true")).isSameInstanceAs(JsonPrimitive.TRUE);
    assertThat(JsonParser.parseString("false")).isSameInstanceAs(JsonPrimitive.FALSE);

    JsonObject jsonObject = new JsonObject();
    jsonObject.addProperty("t", true);
    jsonObject.addProperty("f", false);
    assertThat(jsonObject.get("t")).isSameInstanceAs(JsonPrimitive.TRUE);
    assertThat(jsonObject.get("f")).isSameInstanceAs(JsonPrimitive.FALSE);

    JsonArray jsonArray = new JsonArray();
    jsonArray.add(true);
    jsonArray.add(false);
    assertThat(jsonArray.get(0)).isSameInstanceAs(JsonPrimitive.TRUE);
    assertThat(jsonArray.get(1)).isSameInstanceAs(JsonPrimitive.FALSE);
  }

  @Test
  public void testParsingStringAsBoolean() {
    JsonPrimitive json = new JsonPrimitive("true");

    assertThat(json.isBoolean()).isFalse();
    assertThat(json.getAsBoolean()).isTrue();
  }

  @Test
  public void testParsingStringAsNumber() {
    JsonPrimitive json = new JsonPrimitive("1");

    assertThat(json.isNumber()).isFalse();
    assertThat(json.getAsDouble()).isEqualTo(1.0);
    assertThat(json.getAsFloat()).isEqualTo(1F);
    assertThat(json.getAsInt()).isEqualTo(1);
    assertThat(json.getAsLong()).isEqualTo(1L);
    assertThat(json.getAsShort()).isEqualTo((short) 1);
    assertThat(json.getAsByte()).isEqualTo((byte) 1);
    assertThat(json.getAsBigInteger()).isEqualTo(new BigInteger("1"));
    assertThat(json.getAsBigDecimal()).isEqualTo(new BigDecimal("1"));
  }

  @Test
  public void testAsNumber_Boolean() {
    JsonPrimitive json = new JsonPrimitive(true);
    var e = assertThrows(UnsupportedOperationException.class, () -> json.getAsNumber());
    assertThat(e).hasMessageThat().isEqualTo("Primitive is neither a number nor a string");
  }

  @SuppressWarnings("deprecation")
  @Test
  public void testStringsAndChar() {
    JsonPrimitive json = new JsonPrimitive("abc");
    assertThat(json.isString()).isTrue();
    assertThat(json.getAsCharacter()).isEqualTo('a');
    assertThat(json.getAsString()).isEqualTo("abc");

    json = new JsonPrimitive('z');
    assertThat(json.isString()).isTrue();
    assertThat(json.getAsCharacter()).isEqualTo('z');
    assertThat(json.getAsString()).isEqualTo("z");

    json = new JsonPrimitive(true);
    assertThat(json.getAsString()).isEqualTo("true");

    JsonPrimitive emptyString = new JsonPrimitive("");
    assertThat(emptyString.getAsString()).isEqualTo("");

    var e = assertThrows(UnsupportedOperationException.class, () -> emptyString.getAsCharacter());
    assertThat(e).hasMessageThat().isEqualTo("String value is empty");
  }

  @Test
  public void testExponential() {
    JsonPrimitive json = new JsonPrimitive("1E+7");

    assertThat(json.getAsBigDecimal()).isEqualTo(new BigDecimal("1E+7"));
    assertThat(json.getAsDouble()).isEqualTo(1E+7);

    // Integers can not handle exponents like this
    assertThrows(NumberFormatException.class, () -> json.getAsInt());
  }

  @Test
  public void testBigDecimalNumericConversion() {
    BigDecimal bigDecimal = new BigDecimal(10);
    JsonPrimitive json = new JsonPrimitive(bigDecimal);
    assertThat(json.getAsBigDecimal()).isSameInstanceAs(bigDecimal);

    json = new JsonPrimitive(10);
    assertThat(json.getAsBigDecimal()).isEqualTo(new BigDecimal(10));

    json = new JsonPrimitive(1.2);
    assertThat(json.getAsBigDecimal()).isEqualTo(new BigDecimal("1.2"));

    json = new JsonPrimitive(new BigInteger(Long.MAX_VALUE + "0"));
    assertThat(json.getAsBigDecimal()).isEqualTo(new BigDecimal(Long.MAX_VALUE + "0"));
  }

  @Test
  public void testBigIntegerNumericConversion() {
    BigInteger bigInteger = BigInteger.valueOf(10);
    JsonPrimitive json = new JsonPrimitive(bigInteger);
    assertThat(json.getAsBigInteger()).isSameInstanceAs(bigInteger);

    bigInteger = new BigInteger(Long.MAX_VALUE + "0");
    json = new JsonPrimitive(bigInteger);
    assertThat(json.getAsBigInteger()).isSameInstanceAs(bigInteger);

    json = new JsonPrimitive(10);
    assertThat(json.getAsBigInteger()).isEqualTo(BigInteger.valueOf(10));

    json = new JsonPrimitive(new BigDecimal("10"));
    assertThat(json.getAsBigInteger()).isEqualTo(BigInteger.valueOf(10));

    json = new JsonPrimitive(new BigDecimal(Long.MAX_VALUE + "0"));
    assertThat(json.getAsBigInteger()).isEqualTo(new BigInteger(Long.MAX_VALUE + "0"));

    JsonPrimitive unsupportedDouble = new JsonPrimitive(1.0);
    assertThrows(NumberFormatException.class, () -> unsupportedDouble.getAsBigInteger());

    JsonPrimitive unsupportedBigDecimal1 = new JsonPrimitive(new BigDecimal("1.1"));
    var e =
        assertThrows(NumberFormatException.class, () -> unsupportedBigDecimal1.getAsBigInteger());
    assertThat(e).hasMessageThat().isEqualTo("Invalid BigInteger: 1.1");

    // Any non-integer BigDecimal (scale != 0) is rejected, even if it could be losslessly converted
    // to BigInteger
    JsonPrimitive unsupportedBigDecimal2 = new JsonPrimitive(new BigDecimal("1.0"));
    e = assertThrows(NumberFormatException.class, () -> unsupportedBigDecimal2.getAsBigInteger());
    assertThat(e).hasMessageThat().isEqualTo("Invalid BigInteger: 1.0");
  }

  @Test
  public void testByteEqualsShort() {
    JsonPrimitive p1 = new JsonPrimitive((byte) 10);
    JsonPrimitive p2 = new JsonPrimitive((short) 10);
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testByteEqualsInteger() {
    JsonPrimitive p1 = new JsonPrimitive((byte) 10);
    JsonPrimitive p2 = new JsonPrimitive(10);
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testByteEqualsLong() {
    JsonPrimitive p1 = new JsonPrimitive((byte) 10);
    JsonPrimitive p2 = new JsonPrimitive(10L);
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testByteEqualsBigInteger() {
    JsonPrimitive p1 = new JsonPrimitive((byte) 10);
    JsonPrimitive p2 = new JsonPrimitive(new BigInteger("10"));
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testShortEqualsInteger() {
    JsonPrimitive p1 = new JsonPrimitive((short) 10);
    JsonPrimitive p2 = new JsonPrimitive(10);
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testShortEqualsLong() {
    JsonPrimitive p1 = new JsonPrimitive((short) 10);
    JsonPrimitive p2 = new JsonPrimitive(10L);
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testShortEqualsBigInteger() {
    JsonPrimitive p1 = new JsonPrimitive((short) 10);
    JsonPrimitive p2 = new JsonPrimitive(new BigInteger("10"));
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testIntegerEqualsLong() {
    JsonPrimitive p1 = new JsonPrimitive(10);
    JsonPrimitive p2 = new JsonPrimitive(10L);
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testIntegerEqualsBigInteger() {
    JsonPrimitive p1 = new JsonPrimitive(10);
    JsonPrimitive p2 = new JsonPrimitive(new BigInteger("10"));
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testLongEqualsBigInteger() {
    JsonPrimitive p1 = new JsonPrimitive(10L);
    JsonPrimitive p2 = new JsonPrimitive(new BigInteger("10"));
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testFloatEqualsDouble() {
    JsonPrimitive p1 = new JsonPrimitive(10.25F);
    JsonPrimitive p2 = new JsonPrimitive(10.25D);
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testFloatEqualsBigDecimal() {
    JsonPrimitive p1 = new JsonPrimitive(10.25F);
    JsonPrimitive p2 = new JsonPrimitive(new BigDecimal("10.25"));
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testDoubleEqualsBigDecimal() {
    JsonPrimitive p1 = new JsonPrimitive(10.25D);
    JsonPrimitive p2 = new JsonPrimitive(new BigDecimal("10.25"));
    assertThat(p1).isEqualTo(p2);
    assertThat(p1.hashCode()).isEqualTo(p2.hashCode());
  }

  @Test
  public void testToString() {
    JsonPrimitive json = new JsonPrimitive("Some\nEscaped\nValue");
    assertThat(json.toString()).isEqualTo("\"Some\\nEscaped\\nValue\"");

    json = new JsonPrimitive("");
    assertThat(json.toString()).isEqualTo("\"\"");

    json = new JsonPrimitive(new BigDecimal("1.333"));
    assertThat(json.toString()).isEqualTo("1.333");

    // Preserves trailing 0
    json = new JsonPrimitive(new BigDecimal("1.0000"));
    assertThat(json.toString()).isEqualTo("1.0000");

    json = new JsonPrimitive(Float.NaN);
    assertThat(json.toString()).isEqualTo("NaN");

    json = new JsonPrimitive(Double.NEGATIVE_INFINITY);
    assertThat(json.toString()).isEqualTo("-Infinity");

    json = new JsonPrimitive('a');
    assertThat(json.toString()).isEqualTo("\"a\"");

    json = new JsonPrimitive('\0');
    assertThat(json.toString()).isEqualTo("\"\\u0000\"");

    json = new JsonPrimitive(true);
    assertThat(json.toString()).isEqualTo("true");
  }

  @Test
  public void testEquals() {
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive("A"), new JsonPrimitive("A"));
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive(true), new JsonPrimitive(true));
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive(5L), new JsonPrimitive(5L));
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive('a'), new JsonPrimitive('a'));
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive(Float.NaN), new JsonPrimitive(Float.NaN));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(Float.NEGATIVE_INFINITY), new JsonPrimitive(Float.NEGATIVE_INFINITY));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(Float.POSITIVE_INFINITY), new JsonPrimitive(Float.POSITIVE_INFINITY));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(Double.NaN), new JsonPrimitive(Double.NaN));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(Double.NEGATIVE_INFINITY), new JsonPrimitive(Double.NEGATIVE_INFINITY));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(Double.POSITIVE_INFINITY), new JsonPrimitive(Double.POSITIVE_INFINITY));
    assertThat(new JsonPrimitive("a").equals(new JsonPrimitive("b"))).isFalse();
    assertThat(new JsonPrimitive(true).equals(new JsonPrimitive(false))).isFalse();
    assertThat(new JsonPrimitive(0).equals(new JsonPrimitive(1))).isFalse();
  }

  @Test
  public void testEqualsAcrossTypes() {
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive("a"), new JsonPrimitive('a'));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new BigInteger("0")), new JsonPrimitive(0));
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive(0), new JsonPrimitive(0L));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new BigDecimal("0")), new JsonPrimitive(0));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(Float.NaN), new JsonPrimitive(Double.NaN));
  }

  /**
   * Regression test for <a href="https://github.com/google/gson/issues/992">issue 992</a>: numbers
   * which {@link JsonPrimitive#equals(Object)} considers equal must have the same hash code, even
   * when they are backed by different {@link Number} classes.
   */
  @Test
  public void testEqualsAndHashCodeAcrossNumberTypes() {
    // The case from issue 992: an integer compared with the corresponding lazily parsed number
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(42), new JsonPrimitive(new LazilyParsedNumber("42")));
    // Round-trip through JSON string representation produces a lazily parsed number
    JsonPrimitive integer = new JsonPrimitive(42);
    JsonPrimitive parsedBack = JsonParser.parseString(integer.toString()).getAsJsonPrimitive();
    MoreAsserts.assertEqualsAndHashCode(integer, parsedBack);

    // Integral and floating point Number classes with the same numeric value
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive(42), new JsonPrimitive(42.0));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new BigDecimal("42")), new JsonPrimitive(42));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new BigInteger("42")), new JsonPrimitive(new LazilyParsedNumber("42")));
    // equals considers -0.0 and 0 equal
    MoreAsserts.assertEqualsAndHashCode(new JsonPrimitive(-0.0), new JsonPrimitive(0));
    // equals considers a large long equal to the double it loses precision to
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(9007199254740993L), new JsonPrimitive(9007199254740992.0));
  }

  /**
   * Numbers parsed from JSON are backed by {@link LazilyParsedNumber}. Like two {@link BigDecimal}
   * values, two such numbers should only be equal if their decimal values are equal, and not
   * already if they are converted to the same {@code double} value.
   */
  @Test
  public void testLazilyParsedNumberEquals() {
    // Different integers above 2^53 which are converted to the same double value
    assertThat(JsonParser.parseString("9007199254740993"))
        .isNotEqualTo(JsonParser.parseString("9007199254740992"));
    assertThat(JsonParser.parseString("{\"id\":12345678901234567891}"))
        .isNotEqualTo(JsonParser.parseString("{\"id\":12345678901234567890}"));
    // Different decimal numbers which are converted to the same double value
    assertThat(new JsonPrimitive(new LazilyParsedNumber("0.1")))
        .isNotEqualTo(new JsonPrimitive(new LazilyParsedNumber("0.10000000000000001")));
    // Different numbers outside the double range
    assertThat(new JsonPrimitive(new LazilyParsedNumber("1e400")))
        .isNotEqualTo(new JsonPrimitive(new LazilyParsedNumber("2e400")));
    assertThat(new JsonPrimitive(new LazilyParsedNumber("9007199254740993")))
        .isNotEqualTo(new JsonPrimitive(new BigDecimal("9007199254740992")));

    // Equal numbers with different representations
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new LazilyParsedNumber("1")),
        new JsonPrimitive(new LazilyParsedNumber("1.0")));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new LazilyParsedNumber("100")),
        new JsonPrimitive(new LazilyParsedNumber("1e2")));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new LazilyParsedNumber("-0")),
        new JsonPrimitive(new LazilyParsedNumber("0.0")));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new LazilyParsedNumber("9007199254740993")),
        new JsonPrimitive(new BigDecimal("9007199254740993.00")));
    MoreAsserts.assertEqualsAndHashCode(
        JsonParser.parseString("[1e400]"), JsonParser.parseString("[10E399]"));

    // Values which are not supported by BigDecimal are compared as double
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new LazilyParsedNumber("NaN")),
        new JsonPrimitive(new LazilyParsedNumber("NaN")));
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new LazilyParsedNumber("-Infinity")),
        new JsonPrimitive(new LazilyParsedNumber("-Infinity")));
  }

  /**
   * Numbers of different types which can all represent their value exactly ({@link Long}, {@link
   * BigInteger}, {@link BigDecimal} and {@link LazilyParsedNumber}) should be compared by their
   * exact value, and not already be equal if they are converted to the same {@code double} value.
   */
  @Test
  public void testExactNumberTypesEquals() {
    // BigInteger vs number parsed from JSON
    JsonElement parsed = JsonParser.parseString("123456789012345678902");
    JsonPrimitive bigInteger = new JsonPrimitive(new BigInteger("123456789012345678901"));
    assertThat(bigInteger).isNotEqualTo(parsed);

    // BigDecimal vs BigInteger
    JsonPrimitive bigDecimal = new JsonPrimitive(new BigDecimal("123456789012345678902"));
    assertThat(bigDecimal).isNotEqualTo(bigInteger);

    // Long vs BigDecimal above 2^53
    JsonPrimitive largeLong = new JsonPrimitive(9007199254740993L);
    JsonPrimitive bigDecimal2 = new JsonPrimitive(new BigDecimal("9007199254740992"));
    assertThat(bigDecimal2).isNotEqualTo(largeLong);

    // Equal values of different types must still be equal
    MoreAsserts.assertEqualsAndHashCode(
        new JsonPrimitive(new BigInteger("123456789012345678902")), parsed);
  }

  @Test
  public void testEqualsIntegerAndBigInteger() {
    JsonPrimitive a = new JsonPrimitive(5L);
    JsonPrimitive b = new JsonPrimitive(new BigInteger("18446744073709551621"));
    assertWithMessage("%s not equals %s", a, b).that(a.equals(b)).isFalse();
  }

  @Test
  public void testEqualsDoesNotEquateStringAndNonStringTypes() {
    assertThat(new JsonPrimitive("true").equals(new JsonPrimitive(true))).isFalse();
    assertThat(new JsonPrimitive("0").equals(new JsonPrimitive(0))).isFalse();
    assertThat(new JsonPrimitive("NaN").equals(new JsonPrimitive(Float.NaN))).isFalse();
  }

  @Test
  public void testDeepCopy() {
    JsonPrimitive a = new JsonPrimitive("a");
    assertThat(a).isSameInstanceAs(a.deepCopy()); // Primitives are immutable!
  }

  @Test
  public void testBigDecimalEquals() {
    JsonPrimitive small = new JsonPrimitive(1.0);
    JsonPrimitive large = new JsonPrimitive(2.0);
    assertThat(small.equals(large)).isFalse();

    BigDecimal doubleMax = BigDecimal.valueOf(Double.MAX_VALUE);
    JsonPrimitive smallDecimal = new JsonPrimitive(doubleMax.add(new BigDecimal("100.0")));
    JsonPrimitive largeDecimal = new JsonPrimitive(doubleMax.add(new BigDecimal("200.0")));
    assertThat(smallDecimal.equals(largeDecimal)).isFalse();
  }

  @Test
  public void testBigDecimalEqualsZero() {
    assertThat(
            new JsonPrimitive(new BigDecimal("0.0"))
                .equals(new JsonPrimitive(new BigDecimal("0.00"))))
        .isTrue();

    assertThat(
            new JsonPrimitive(new BigDecimal("0.00"))
                .equals(new JsonPrimitive(Double.valueOf("0.00"))))
        .isTrue();
  }

  /**
   * Verifies that {@link JsonPrimitive#equals(Object)} is <i>transitive</i> for {@link BigDecimal},
   * as required by the {@link Object#equals(Object)} documentation.
   */
  @Test
  public void testBigDecimalEqualsTransitive() {
    JsonPrimitive x = new JsonPrimitive(new BigDecimal("0"));
    JsonPrimitive y = new JsonPrimitive(0.0d);
    JsonPrimitive z = new JsonPrimitive(new BigDecimal("0.00"));

    assertThat(x.equals(y)).isTrue();
    assertThat(y.equals(z)).isTrue();
    // ... implies
    assertThat(x.equals(z)).isTrue();
  }

  @Test
  public void testEqualsDoubleNaNAndBigDecimal() {
    assertThat(new JsonPrimitive(Double.NaN).equals(new JsonPrimitive(new BigDecimal("1.0"))))
        .isFalse();
  }
}
