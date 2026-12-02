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

  private static final int MAX_DECIMAL_SCALE = 10_000;

  static {
    assert new BigDecimal(BigInteger.ONE, -MAX_DECIMAL_SCALE)
                .toBigIntegerExact()
                .toString()
                .length()
            <= MAX_NUMBER_STRING_LENGTH + 1
        : "decimal scale limit exceeds number string limit";
  }

  private static void checkBigDecimal(BigDecimal bigDecimal, String numberStrNullable) {
    // Cast to long to avoid issues with abs when value is Integer.MIN_VALUE
    if (Math.abs((long) bigDecimal.scale()) >= MAX_DECIMAL_SCALE) {
      throw new NumberFormatException(
          "Number has unsupported scale: "
              + (numberStrNullable != null ? numberStrNullable : bigDecimal));
    }
  }

  public static BigDecimal parseBigDecimal(String s) throws NumberFormatException {
    checkNumberStringLength(s);
    BigDecimal decimal = new BigDecimal(s);
    checkBigDecimal(decimal, s);
    return decimal;
  }

  static {
    // Sanity check, ensuring that max length check is never needed for `long`
    assert Long.toString(Long.MIN_VALUE).length() < MAX_NUMBER_STRING_LENGTH
        : "long needs number limits check";
  }

  public static BigDecimal bigDecimalFromLong(long value) {
    return new BigDecimal(value);
  }

  public static BigInteger parseBigInteger(String s) throws NumberFormatException {
    checkNumberStringLength(s);
    return new BigInteger(s);
  }

  public static BigInteger bigIntegerFromLong(long value) {
    return BigInteger.valueOf(value);
  }

  public static BigInteger bigIntegerFromBigDecimal(BigDecimal value) throws NumberFormatException {
    checkBigDecimal(value, null);

    try {
      return value.toBigIntegerExact();
    } catch (ArithmeticException e) {
      NumberFormatException numberFormatException =
          new NumberFormatException("Invalid BigInteger: " + value);
      numberFormatException.initCause(e);
      throw numberFormatException;
    }
  }
}
