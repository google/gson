package com.google.gson.internal;

import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * This class enforces limits on numbers parsed from JSON to avoid potential performance problems
 * when extremely large numbers are used.
 */
public final class NumberLimits {
  private NumberLimits() {}

  private static final int MAX_NUMBER_STRING_LENGTH = 10_000;

  private static void checkNumberStringLength(String s) {
    if (s.length() > MAX_NUMBER_STRING_LENGTH) {
      throw new NumberFormatException("Number string too large: " + s.substring(0, 30) + "...");
    }
  }

  public static BigDecimal parseBigDecimal(String s) throws NumberFormatException {
    checkNumberStringLength(s);
    BigDecimal decimal = new BigDecimal(s);

    // Cast to long to avoid issues with abs when value is Integer.MIN_VALUE
    if (Math.abs((long) decimal.scale()) >= 10_000) {
      throw new NumberFormatException("Number has unsupported scale: " + s);
    }
    return decimal;
  }

  public static BigInteger parseBigInteger(String s) throws NumberFormatException {
    checkNumberStringLength(s);
    return new BigInteger(s);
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
