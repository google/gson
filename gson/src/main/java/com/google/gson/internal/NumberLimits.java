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

  public static BigDecimal bigDecimalFromLong(long value) {
    // Don't apply limits; `long` is way smaller than current limits
    // And even if limits were lower and `long` value would reach it, the user had already obtained
    // that `long` value, so rejecting it now would be inconsistent
    return new BigDecimal(value);
  }

  public static BigDecimal bigDecimalFromBigInteger(BigInteger value) {
    // Don't apply limits here; conversion from BigInteger to BigDecimal is from denial-of-service
    // perspective not as problematic, and if the user already obtained a huge BigInteger it is
    // inconsistent to reject it now
    return new BigDecimal(value);
  }

  public static BigInteger parseBigInteger(String s) throws NumberFormatException {
    checkNumberStringLength(s);
    return new BigInteger(s);
  }

  public static BigInteger bigIntegerFromLong(long value) {
    // Don't apply limits; `long` is way smaller than current limits
    // And even if limits were lower and `long` value would reach it, the user had already obtained
    // that `long` value, so rejecting it now would be inconsistent
    return BigInteger.valueOf(value);
  }

  public static BigInteger bigIntegerFromBigDecimal(BigDecimal value) throws NumberFormatException {
    // Check limits; BigDecimal with huge exponent is cheap but conversion to BigInteger can be
    // expensive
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
