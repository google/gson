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

import com.google.gson.internal.LazilyParsedNumber;
import com.google.gson.internal.NumberLimits;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

/**
 * A class representing a JSON primitive value. A primitive value is either a String, a Java
 * primitive, or a Java primitive wrapper type.
 *
 * <p>See the {@link JsonElement} documentation for details on how to convert {@code JsonPrimitive}
 * and generally any {@code JsonElement} from and to JSON.
 *
 * @author Inderjeet Singh
 * @author Joel Leitch
 */
public final class JsonPrimitive extends JsonElement {

  /**
   * A {@code JsonPrimitive} representing the boolean value {@code true}.
   *
   * @since $next-version$
   */
  public static final JsonPrimitive TRUE = new JsonPrimitive(true);

  /**
   * A {@code JsonPrimitive} representing the boolean value {@code false}.
   *
   * @since $next-version$
   */
  public static final JsonPrimitive FALSE = new JsonPrimitive(false);

  private final Object value;

  /**
   * Create a primitive containing a boolean value. Consider using {@link #of(boolean)}, {@link
   * #TRUE}, or {@link #FALSE} instead to avoid allocating a new instance.
   *
   * @param bool the value to create the primitive with.
   */
  // "deprecation" suppression for superclass constructor
  // "UnnecessaryBoxedVariable" Error Prone warning is correct since method does not accept
  // null, but cannot be changed anymore since this is public API
  @SuppressWarnings({"deprecation", "UnnecessaryBoxedVariable"})
  public JsonPrimitive(Boolean bool) {
    value = Objects.requireNonNull(bool);
  }

  /**
   * Create a primitive containing a {@link Number}.
   *
   * @param number the value to create the primitive with.
   */
  @SuppressWarnings("deprecation") // superclass constructor
  public JsonPrimitive(Number number) {
    value = Objects.requireNonNull(number);
  }

  /**
   * Create a primitive containing a String value.
   *
   * @param string the value to create the primitive with.
   */
  @SuppressWarnings("deprecation") // superclass constructor
  public JsonPrimitive(String string) {
    value = Objects.requireNonNull(string);
  }

  /**
   * Create a primitive containing a character. The character is turned into a one character String
   * since JSON only supports String.
   *
   * @param c the value to create the primitive with.
   */
  // "deprecation" suppression for superclass constructor
  // "UnnecessaryBoxedVariable" Error Prone warning is correct since method does not accept
  // null, but cannot be changed anymore since this is public API
  @SuppressWarnings({"deprecation", "UnnecessaryBoxedVariable"})
  public JsonPrimitive(Character c) {
    // convert characters to strings since in JSON, characters are represented as a single
    // character string
    value = Objects.requireNonNull(c).toString();
  }

  /**
   * Returns {@link #TRUE} or {@link #FALSE} corresponding to {@code value}.
   *
   * @since $next-version$
   */
  public static JsonPrimitive of(boolean value) {
    return value ? TRUE : FALSE;
  }

  /**
   * Returns the same value as primitives are immutable.
   *
   * @since 2.8.2
   */
  @Override
  public JsonPrimitive deepCopy() {
    return this;
  }

  /**
   * Check whether this primitive contains a boolean value.
   *
   * @return true if this primitive contains a boolean value, false otherwise.
   */
  public boolean isBoolean() {
    return value instanceof Boolean;
  }

  /**
   * Convenience method to get this element as a boolean value. If this primitive {@linkplain
   * #isBoolean() is not a boolean}, the string value is parsed using {@link
   * Boolean#parseBoolean(String)}. This means {@code "true"} (ignoring case) is considered {@code
   * true} and any other value is considered {@code false}.
   */
  @Override
  public boolean getAsBoolean() {
    if (isBoolean()) {
      return (Boolean) value;
    }
    // Check to see if the value as a String is "true" in any case.
    return Boolean.parseBoolean(getAsString());
  }

  /**
   * Check whether this primitive contains a Number.
   *
   * @return true if this primitive contains a Number, false otherwise.
   */
  public boolean isNumber() {
    return value instanceof Number;
  }

  /**
   * Convenience method to get this element as a {@link Number}. If this primitive {@linkplain
   * #isString() is a string}, a lazily parsed {@code Number} is constructed which parses the string
   * when any of its methods are called (which can lead to a {@link NumberFormatException}).
   *
   * @throws UnsupportedOperationException if this primitive is neither a number nor a string.
   */
  @Override
  public Number getAsNumber() {
    if (value instanceof Number) {
      return (Number) value;
    } else if (value instanceof String) {
      return new LazilyParsedNumber((String) value);
    }
    throw new UnsupportedOperationException("Primitive is neither a number nor a string");
  }

  /**
   * Check whether this primitive contains a String value.
   *
   * @return true if this primitive contains a String value, false otherwise.
   */
  public boolean isString() {
    return value instanceof String;
  }

  // Don't add Javadoc, inherit it from super implementation; no exceptions are thrown here
  @Override
  public String getAsString() {
    if (value instanceof String) {
      return (String) value;
    } else if (isNumber()) {
      return getAsNumber().toString();
    } else if (isBoolean()) {
      return ((Boolean) value).toString();
    }
    throw new AssertionError("Unexpected value type: " + value.getClass());
  }

  /**
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public double getAsDouble() {
    return isNumber() ? getAsNumber().doubleValue() : Double.parseDouble(getAsString());
  }

  /**
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public BigDecimal getAsBigDecimal() {
    if (value instanceof BigDecimal) {
      return (BigDecimal) value;
    }
    if (value instanceof BigInteger) {
      // Creating BigDecimal from BigInteger is cheap, no need for `NumberLimits` check
      return new BigDecimal((BigInteger) value);
    }
    if (isIntegralLong()) {
      return BigDecimal.valueOf(getAsNumber().longValue());
    }
    return NumberLimits.parseBigDecimal(getAsString());
  }

  /**
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public BigInteger getAsBigInteger() {
    if (value instanceof BigInteger) {
      return (BigInteger) value;
    }
    if (value instanceof BigDecimal) {
      BigDecimal bigDecimal = (BigDecimal) value;
      // Only support BigDecimal values which are integers; reject all other ones
      // They would be rejected when parsing BigInteger from `this.getAsString()` either way
      if (bigDecimal.scale() == 0) {
        // `BigDecimal#unscaledValue()` is cheap, no need for `NumberLimits` check
        return bigDecimal.unscaledValue();
      } else {
        throw new NumberFormatException("Invalid BigInteger: " + bigDecimal);
      }
    }
    if (isIntegralLong()) {
      return BigInteger.valueOf(getAsNumber().longValue());
    }
    return NumberLimits.parseBigInteger(getAsString());
  }

  /**
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public float getAsFloat() {
    return isNumber() ? getAsNumber().floatValue() : Float.parseFloat(getAsString());
  }

  /**
   * Convenience method to get this element as a primitive long.
   *
   * @return this element as a primitive long.
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public long getAsLong() {
    return isNumber() ? getAsNumber().longValue() : Long.parseLong(getAsString());
  }

  /**
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public short getAsShort() {
    return isNumber() ? getAsNumber().shortValue() : Short.parseShort(getAsString());
  }

  /**
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public int getAsInt() {
    return isNumber() ? getAsNumber().intValue() : Integer.parseInt(getAsString());
  }

  /**
   * @throws NumberFormatException {@inheritDoc}
   */
  @Override
  public byte getAsByte() {
    return isNumber() ? getAsNumber().byteValue() : Byte.parseByte(getAsString());
  }

  /**
   * @throws UnsupportedOperationException if the string value of this primitive is empty.
   * @deprecated This method is misleading, as it does not get this element as a char but rather as
   *     a string's first character.
   */
  @Deprecated
  @Override
  public char getAsCharacter() {
    String s = getAsString();
    if (s.isEmpty()) {
      throw new UnsupportedOperationException("String value is empty");
    } else {
      return s.charAt(0);
    }
  }

  /** Returns the hash code of this object. */
  @Override
  public int hashCode() {
    if (value == null) {
      return 31;
    }
    // The conditions below parallel the structure of equals(Object). Unlike in equals, every
    // numeric branch must delegate to the same double-based hash: equals can consider primitives
    // from *different* branches equal (for example Integer 42 equals Double 42.0 and a lazily
    // parsed number 42 through the floating-point comparison), so a branch hashing anything other
    // than the double value would give equal primitives different hash codes, see
    // https://github.com/google/gson/issues/992
    if (isIntegral()) {
      // equals compares two integral primitives by their BigInteger values or long values;
      // primitives equal under either comparison also have the same double value, so the
      // double-based hash is consistent with this branch of equals. It is also consistent with
      // the mixed comparisons handled below, such as Integer 42 vs Double 42.0.
      return hashOfDoubleValue(getAsNumber().doubleValue());
    }
    if (value instanceof Number) {
      // equals compares the remaining numbers by their double values. (For two BigDecimal or
      // LazilyParsedNumber values it uses BigDecimal.compareTo, which only considers values equal
      // that also have the same double value.)
      return hashOfDoubleValue(getAsNumber().doubleValue());
    }
    return value.hashCode();
  }

  /**
   * Hash code derived from the {@code double} value which {@link #equals(Object)} ultimately
   * compares numbers by.
   *
   * <p>Mathematically integral values within {@code long} range use the hashing algorithm
   * recommended by Effective Java for longs; this keeps the hash code unchanged for the common
   * integral types and also normalizes {@code -0.0} to {@code 0.0} (which {@code equals} considers
   * equal to {@code 0}). All other values hash their {@link Double#doubleToLongBits} bits, which
   * collapses all NaN bit patterns to a single canonical value, matching {@code equals} which
   * considers all NaN values equal.
   */
  private static int hashOfDoubleValue(double doubleValue) {
    long longValue = (long) doubleValue;
    return (doubleValue == longValue) ? Long.hashCode(longValue) : Double.hashCode(doubleValue);
  }

  /**
   * Returns whether the other object is equal to this. This method only considers the other object
   * to be equal if it is an instance of {@code JsonPrimitive} and has an equal value.
   */
  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (obj == null || getClass() != obj.getClass()) {
      return false;
    }
    JsonPrimitive other = (JsonPrimitive) obj;
    if (value == null) {
      return other.value == null;
    }
    if (this.isIntegral() && other.isIntegral()) {
      return (this.value instanceof BigInteger || other.value instanceof BigInteger)
          ? this.getAsBigInteger().equals(other.getAsBigInteger())
          : this.getAsNumber().longValue() == other.getAsNumber().longValue();
    }
    if (value instanceof Number && other.value instanceof Number) {
      if (this.isExactNumber() && other.isExactNumber()) {
        // Uses compareTo to ignore scale of values, e.g. `0` and `0.00` should be considered equal
        try {
          return this.getAsBigDecimal().compareTo(other.getAsBigDecimal()) == 0;
        } catch (NumberFormatException e) {
          // LazilyParsedNumber which is not supported by BigDecimal, e.g. NaN; compare as double
        }
      }

      double thisAsDouble = this.getAsDouble();
      double otherAsDouble = other.getAsDouble();
      // Don't use Double.compare(double, double) because that considers -0.0 and +0.0 not equal
      return (thisAsDouble == otherAsDouble)
          || (Double.isNaN(thisAsDouble) && Double.isNaN(otherAsDouble));
    }
    return value.equals(other.value);
  }

  /**
   * Returns true if this JSON value is a number of integral type and can be losslessly converted to
   * {@code long}.
   */
  private boolean isIntegralLong() {
    if (value instanceof Number) {
      Number number = (Number) value;
      return number instanceof Long
          || number instanceof Integer
          || number instanceof Short
          || number instanceof Byte;
    }
    return false;
  }

  /**
   * Returns true if this JSON value is a number which {@link #isIntegralLong()} or is of type
   * {@link BigInteger}.
   */
  private boolean isIntegral() {
    return isIntegralLong() || (value instanceof BigInteger);
  }

  /**
   * Returns true if this JSON value is a {@link BigDecimal} or a {@link LazilyParsedNumber} (the
   * type of numbers parsed from JSON), whose decimal value can be compared exactly.
   */
  private boolean isDecimal() {
    return value instanceof BigDecimal || value instanceof LazilyParsedNumber;
  }

  /**
   * Returns true if this JSON value is a number which {@link #isIntegral()} or {@link
   * #isDecimal()}, that is, a number whose exact value can be compared without converting it to
   * {@code double}.
   */
  private boolean isExactNumber() {
    return isIntegral() || isDecimal();
  }
}
