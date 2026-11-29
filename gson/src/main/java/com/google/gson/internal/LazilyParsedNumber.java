/*
 * Copyright (C) 2011 Google Inc.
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
package com.google.gson.internal;

import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.math.BigDecimal;

/**
 * This class holds a number value that is lazily converted to a specific number type
 *
 * @author Inderjeet Singh
 */
@SuppressWarnings("serial") // ignore warning about missing serialVersionUID
public final class LazilyParsedNumber extends Number implements Comparable<LazilyParsedNumber> {
  private final String value;
  private final boolean guaranteedValidJsonNumber;

  public LazilyParsedNumber(String value, boolean guaranteedValidJsonNumber) {
    // Only `assert`; we trust the caller
    assert !guaranteedValidJsonNumber || isValidJsonNumber(value);
    this.value = value;
    this.guaranteedValidJsonNumber = guaranteedValidJsonNumber;
  }

  /**
   * @param value must not be null
   */
  public LazilyParsedNumber(String value) {
    this(value, false);
  }

  /**
   * Returns whether the number value returned by {@link #toString()} is guaranteed to be a valid
   * JSON number. {@code false} if this cannot be guaranteed.
   */
  public boolean isGuaranteedValidJsonNumber() {
    return guaranteedValidJsonNumber;
  }

  private BigDecimal asBigDecimal() {
    return NumberLimits.parseBigDecimal(value);
  }

  @Override
  public int intValue() {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      try {
        return (int) Long.parseLong(value);
      } catch (NumberFormatException nfe) {
        return asBigDecimal().intValue();
      }
    }
  }

  @Override
  public long longValue() {
    try {
      return Long.parseLong(value);
    } catch (NumberFormatException e) {
      return asBigDecimal().longValue();
    }
  }

  @Override
  public float floatValue() {
    return Float.parseFloat(value);
  }

  @Override
  public double doubleValue() {
    return Double.parseDouble(value);
  }

  @Override
  public String toString() {
    return value;
  }

  /**
   * If somebody is unlucky enough to have to serialize one of these, serialize it as a BigDecimal
   * so that they won't need Gson on the other side to deserialize it.
   */
  private Object writeReplace() {
    return asBigDecimal();
  }

  private void readObject(ObjectInputStream in) throws IOException {
    // Don't permit directly deserializing this class; writeReplace() should have written a
    // replacement
    throw new InvalidObjectException("Deserialization is unsupported");
  }

  /**
   * Compares this LazilyParsedNumber with the specified LazilyParsedNumber. The comparison is
   * lexicographical, based on the string values of the two numbers, so it does not in general
   * correspond to numeric comparison. For numeric comparison, call {@link #asBigDecimal()} on both
   * numbers and compare the results.
   */
  @Override
  public int compareTo(LazilyParsedNumber other) {
    return value.compareTo(other.value);
  }

  @Override
  public int hashCode() {
    return value.hashCode();
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (obj instanceof LazilyParsedNumber) {
      LazilyParsedNumber other = (LazilyParsedNumber) obj;
      return value.equals(other.value);
    }
    return false;
  }

  /**
   * Returns whether {@code s} is a valid JSON number according to <a
   * href="https://datatracker.ietf.org/doc/html/rfc8259#section-6">RFC 8259 section 6</a>, matching
   * the grammar {@code -?(?:0|[1-9][0-9]*)(?:\.[0-9]+)?(?:[eE][-+]?[0-9]+)?}.
   */
  public static boolean isValidJsonNumber(String s) {
    int length = s.length();
    int i = s.startsWith("-") ? 1 : 0;
    if (i == length) {
      return false;
    }

    // Integer part: 0 | [1-9][0-9]*
    char c = s.charAt(i);
    if (c == '0') {
      i++;
    } else if (c >= '1' && c <= '9') {
      while (++i < length && isAsciiDigit(s.charAt(i))) {}
    } else {
      return false;
    }

    if (i == length) {
      return true;
    }

    // Optional fraction part: \.[0-9]+
    c = s.charAt(i);
    if (c == '.') {
      if (++i == length || !isAsciiDigit(s.charAt(i))) {
        return false;
      }
      while (++i < length && isAsciiDigit(s.charAt(i))) {}
      if (i == length) {
        return true;
      }
      c = s.charAt(i);
    }

    // Optional exponent part: [eE][-+]?[0-9]+
    if (c == 'e' || c == 'E') {
      if (++i == length) {
        return false;
      }
      c = s.charAt(i);
      if (c == '+' || c == '-') {
        if (++i == length) {
          return false;
        }
        c = s.charAt(i);
      }
      if (!isAsciiDigit(c)) {
        return false;
      }
      while (++i < length && isAsciiDigit(s.charAt(i))) {}
    }

    return i == length;
  }

  private static boolean isAsciiDigit(char c) {
    return c >= '0' && c <= '9';
  }
}
