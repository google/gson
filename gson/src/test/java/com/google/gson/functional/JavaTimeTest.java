/*
 * Copyright (C) 2026 Google Inc.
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
package com.google.gson.functional;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertThrows;
import static org.junit.Assume.assumeTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.TypeAdapter;
import com.google.gson.internal.bind.ReflectiveTypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InaccessibleObjectException;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.zone.ZoneRulesException;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Test for {@code java.time} classes.
 *
 * <p>If reflective access to JDK classes is possible, this test also verifies that the custom
 * adapters behave identically to the reflection-based approach (to ensure backward compatibility),
 * see {@link #JAVA_TIME_FIELDS_ARE_ACCESSIBLE}.
 */
public class JavaTimeTest {
  private Gson gson;

  @Before
  public void setUp() throws Exception {
    gson = new Gson();
  }

  @Test
  public void testNullSafe() {
    assertNullSafe(DayOfWeek.class); // uses standard enum adapter
    assertNullSafe(Duration.class);
    assertNullSafe(Instant.class);
    assertNullSafe(LocalDate.class);
    assertNullSafe(LocalTime.class);
    assertNullSafe(LocalDateTime.class);
    assertNullSafe(Month.class); // uses standard enum adapter
    assertNullSafe(MonthDay.class);
    assertNullSafe(Period.class);
    assertNullSafe(Year.class);
    assertNullSafe(YearMonth.class);
    assertNullSafe(ZoneId.class);
    assertNullSafe(ZonedDateTime.class);
  }

  private void assertNullSafe(Class<?> c) {
    DefaultTypeAdaptersTest.testNullSerializationAndDeserialization(gson, c);
  }

  // uses standard enum adapter
  @Test
  public void testDayOfWeek() {
    DayOfWeek day = DayOfWeek.TUESDAY;
    String json = "\"TUESDAY\"";
    assertThat(gson.toJson(day)).isEqualTo(json);
    assertThat(gson.fromJson(json, DayOfWeek.class)).isEqualTo(day);
  }

  @Test
  public void testDuration() {
    Duration duration = Duration.ofSeconds(123, 456_789_012);
    String json = "{\"seconds\":123,\"nanos\":456789012}";
    roundTrip(duration, json);
  }

  @Test
  public void testDurationWithUnknownFields() {
    Duration duration = Duration.ofSeconds(123, 456_789_012);
    String json = "{\"seconds\":123,\"nanos\":456789012,\"tiddly\":\"pom\",\"wibble\":\"wobble\"}";
    assertThat(gson.fromJson(json, Duration.class)).isEqualTo(duration);
  }

  @Test
  public void testInstant() {
    Instant instant = Instant.ofEpochSecond(123, 456_789_012);
    String json = "{\"seconds\":123,\"nanos\":456789012}";
    roundTrip(instant, json);
  }

  @Test
  public void testLocalDate() {
    LocalDate localDate = LocalDate.of(2021, 12, 2);
    String json = "{\"year\":2021,\"month\":12,\"day\":2}";
    roundTrip(localDate, json);
  }

  @Test
  public void testLocalTime() {
    LocalTime localTime = LocalTime.of(12, 34, 56, 789_012_345);
    String json = "{\"hour\":12,\"minute\":34,\"second\":56,\"nano\":789012345}";
    roundTrip(localTime, json);
  }

  @Test
  public void testLocalDateTime() {
    LocalDateTime localDateTime = LocalDateTime.of(2021, 12, 2, 12, 34, 56, 789_012_345);
    String json =
        "{\"date\":{\"year\":2021,\"month\":12,\"day\":2},"
            + "\"time\":{\"hour\":12,\"minute\":34,\"second\":56,\"nano\":789012345}}";
    roundTrip(localDateTime, json);
  }

  // uses standard enum adapter
  @Test
  public void testMonth() {
    Month month = Month.FEBRUARY;
    String json = "\"FEBRUARY\"";
    assertThat(gson.toJson(month)).isEqualTo(json);
    assertThat(gson.fromJson(json, Month.class)).isEqualTo(month);
  }

  @Test
  public void testMonthDay() {
    MonthDay monthDay = MonthDay.of(2, 17);
    String json = "{\"month\":2,\"day\":17}";
    roundTrip(monthDay, json);
  }

  @Test
  public void testOffsetDateTime() {
    OffsetDateTime offsetDateTime =
        OffsetDateTime.of(
            LocalDate.of(2021, 12, 2), LocalTime.of(12, 34, 56, 789_012_345), ZoneOffset.UTC);
    String json =
        "{\"dateTime\":{\"date\":{\"year\":2021,\"month\":12,\"day\":2},"
            + "\"time\":{\"hour\":12,\"minute\":34,\"second\":56,\"nano\":789012345}},"
            + "\"offset\":{\"totalSeconds\":0}}";
    roundTrip(offsetDateTime, json);
  }

  @Test
  public void testOffsetTime() {
    OffsetTime offsetTime = OffsetTime.of(LocalTime.of(12, 34, 56, 789_012_345), ZoneOffset.UTC);
    String json =
        "{\"time\":{\"hour\":12,\"minute\":34,\"second\":56,\"nano\":789012345},"
            + "\"offset\":{\"totalSeconds\":0}}";
    roundTrip(offsetTime, json);
  }

  @Test
  public void testPeriod() {
    Period period = Period.of(2025, 2, 3);
    String json = "{\"years\":2025,\"months\":2,\"days\":3}";
    roundTrip(period, json);
  }

  @Test
  public void testYear() {
    Year year = Year.of(2025);
    String json = "{\"year\":2025}";
    roundTrip(year, json);
  }

  @Test
  public void testYearMonth() {
    YearMonth yearMonth = YearMonth.of(2025, 2);
    String json = "{\"year\":2025,\"month\":2}";
    roundTrip(yearMonth, json);
  }

  @Test
  public void testZoneOffset() {
    ZoneOffset zoneOffset = ZoneOffset.ofTotalSeconds(-8 * 60 * 60);
    String json = "{\"totalSeconds\":-28800}";
    roundTrip(zoneOffset, json);
  }

  /**
   * Asserts that the given {@code zoneId} is an instance of the JDK-internal {@code ZoneRegion}
   * class.
   */
  private static void assertIsZoneRegion(ZoneId zoneId) {
    assertThat(zoneId).isNotNull();
    // To avoid relying too much on JDK internals, only verify that it is neither the base class nor
    // the other public subclass
    assertThat(zoneId.getClass()).isNotEqualTo(ZoneId.class);
    assertThat(zoneId).isNotInstanceOf(ZoneOffset.class);
  }

  @Test
  public void testZoneRegion() {
    ZoneId zoneId = ZoneId.of("Asia/Shanghai");
    assertIsZoneRegion(zoneId);
    String json = "{\"id\":\"Asia/Shanghai\"}";
    // Object class is actually the JDK-internal ZoneRegion, but request the ZoneId adapter here
    roundTrip(zoneId, ZoneId.class, json);
  }

  @Test
  public void testZoneRegionSerialization() {
    // TODO: Currently uses the reflective adapter, see
    //   https://github.com/google/gson/pull/2972#discussion_r2702021300
    assumeTrue(JAVA_TIME_FIELDS_ARE_ACCESSIBLE);

    ZoneId zoneId = ZoneId.of("Asia/Shanghai");
    assertIsZoneRegion(zoneId);
    String json = "{\"id\":\"Asia/Shanghai\"}";
    // Uses runtime type of value, that is, the JDK-internal ZoneRegion
    assertThat(gson.toJson(zoneId)).isEqualTo(json);
  }

  /**
   * Tests behavior when a custom adapter has been registered for the {@link ZoneId} class, and an
   * instance of the JDK-internal subclass {@code ZoneRegion} is serialized as value of a field of
   * type {@code ZoneId}. To preserve backward compatibility the custom adapter should be used in
   * that case, even though the built-in adapter which handles {@code ZoneRegion} would be more
   * specific and would normally be preferred by {@code TypeAdapterRuntimeTypeWrapper}.
   */
  @Test
  public void testZoneRegionCustomAdapter() {
    // TODO: Gson tries to obtain adapter for runtime type ZoneRegion (which fails if class is
    //   inaccessible) and compile-time type, but prefers custom adapter for compile-time type
    //   See https://github.com/google/gson/pull/2972#discussion_r2702021300
    //   Therefore skip this test if java.time classes are inaccessible to reflection
    assumeTrue(JAVA_TIME_FIELDS_ARE_ACCESSIBLE);

    Gson customGson =
        new GsonBuilder()
            .registerTypeAdapter(
                ZoneId.class,
                new TypeAdapter<ZoneId>() {
                  @Override
                  public void write(JsonWriter out, ZoneId value) throws IOException {
                    out.value("my-zone " + value.getId());
                  }

                  @Override
                  public ZoneId read(JsonReader in) {
                    throw new AssertionError("not needed for test");
                  }
                })
            .create();

    ZoneId zoneId = ZoneId.of("Asia/Shanghai");
    assertIsZoneRegion(zoneId);
    ClassWithZoneId object = new ClassWithZoneId(zoneId);

    assertThat(customGson.toJson(object)).isEqualTo("{\"zoneId\":\"my-zone Asia/Shanghai\"}");
  }

  static class ClassWithZoneId {
    ZoneId zoneId;

    ClassWithZoneId(ZoneId zoneId) {
      this.zoneId = zoneId;
    }
  }

  @Test
  public void testZonedDateTimeWithZoneOffset() {
    ZonedDateTime zonedDateTime =
        ZonedDateTime.of(
            LocalDate.of(2021, 12, 2), LocalTime.of(12, 34, 56, 789_012_345), ZoneOffset.UTC);
    String json =
        "{\"dateTime\":{\"date\":{\"year\":2021,\"month\":12,\"day\":2},"
            + "\"time\":{\"hour\":12,\"minute\":34,\"second\":56,\"nano\":789012345}},"
            + "\"offset\":{\"totalSeconds\":0},"
            + "\"zone\":{\"totalSeconds\":0}}";
    roundTrip(zonedDateTime, json);
  }

  @Test
  public void testZonedDateTimeWithZoneId() {
    ZoneId zoneId = ZoneId.of("UTC+01:00");
    int totalSeconds = ((ZoneOffset) zoneId.normalized()).getTotalSeconds();
    ZonedDateTime zonedDateTime =
        ZonedDateTime.of(LocalDate.of(2021, 12, 2), LocalTime.of(12, 34, 56, 789_012_345), zoneId);
    String json =
        "{\"dateTime\":{\"date\":{\"year\":2021,\"month\":12,\"day\":2},"
            + "\"time\":{\"hour\":12,\"minute\":34,\"second\":56,\"nano\":789012345}},"
            + "\"offset\":{\"totalSeconds\":"
            + totalSeconds
            + "},"
            + "\"zone\":{\"id\":\""
            + zoneId.getId()
            + "\"}}";
    roundTrip(zonedDateTime, json);
  }

  @Test
  public void testZonedDateTimeWithZoneIdThatHasAdapter() {
    TypeAdapter<ZoneId> zoneIdAdapter =
        new TypeAdapter<>() {
          @Override
          public void write(JsonWriter out, ZoneId value) throws IOException {
            out.value(value.getId());
          }

          @Override
          public ZoneId read(JsonReader in) throws IOException {
            return ZoneId.of(in.nextString());
          }
        };
    Gson customGson = new GsonBuilder().registerTypeAdapter(ZoneId.class, zoneIdAdapter).create();
    ZoneId zoneId = ZoneId.of("UTC+01:00");
    int totalSeconds = ((ZoneOffset) zoneId.normalized()).getTotalSeconds();
    ZonedDateTime zonedDateTime =
        ZonedDateTime.of(LocalDate.of(2021, 12, 2), LocalTime.of(12, 34, 56, 789_012_345), zoneId);
    String json =
        "{\"dateTime\":{\"date\":{\"year\":2021,\"month\":12,\"day\":2},"
            + "\"time\":{\"hour\":12,\"minute\":34,\"second\":56,\"nano\":789012345}},"
            + "\"offset\":{\"totalSeconds\":"
            + totalSeconds
            + "},"
            + "\"zone\":\""
            + zoneId.getId()
            + "\"}";
    roundTrip(customGson, zonedDateTime, ZonedDateTime.class, json);
  }

  /**
   * Verifies that custom adapters for {@code java.time} classes have higher precedence than
   * built-in ones.
   */
  @Test
  public void testCustomAdapter() {
    Gson gson =
        new GsonBuilder()
            .registerTypeAdapter(
                Duration.class,
                new TypeAdapter<Duration>() {
                  @Override
                  public void write(JsonWriter out, Duration value) throws IOException {
                    out.value(value.toSeconds() * 3);
                  }

                  @Override
                  public Duration read(JsonReader in) throws IOException {
                    return Duration.ofSeconds(in.nextLong() / 3);
                  }
                })
            .create();

    assertThat(gson.toJson(Duration.ofSeconds(111))).isEqualTo("333");
    assertThat(gson.fromJson("333", Duration.class)).isEqualTo(Duration.ofSeconds(111));
  }

  @Test
  public void testInvalidComponentValuesThrowJsonSyntaxException() {
    assertInvalidValue(
        "{\"year\":2026,\"month\":13,\"day\":1}",
        LocalDate.class,
        DateTimeException.class,
        "at path $");
    assertInvalidValue(
        "{\"year\":9999999999999,\"month\":1,\"day\":1}",
        LocalDate.class,
        ArithmeticException.class,
        "at path $");
    assertInvalidValue(
        "{\"hour\":25,\"minute\":0,\"second\":0,\"nano\":0}",
        LocalTime.class,
        DateTimeException.class,
        "at path $");
    assertInvalidValue(
        "{\"month\":2,\"day\":30}", MonthDay.class, DateTimeException.class, "at path $");
    assertInvalidValue("{\"year\":1000000000}", Year.class, DateTimeException.class, "at path $");
    assertInvalidValue(
        "{\"year\":2026,\"month\":0}", YearMonth.class, DateTimeException.class, "at path $");
    assertInvalidValue(
        "{\"seconds\":100000000000000000,\"nanos\":0}",
        Instant.class,
        DateTimeException.class,
        "at path $");
    assertInvalidValue(
        "{\"seconds\":9223372036854775807,\"nanos\":1000000000}",
        Instant.class,
        ArithmeticException.class,
        "at path $");
    assertInvalidValue(
        "{\"seconds\":9223372036854775807,\"nanos\":1000000000}",
        Duration.class,
        ArithmeticException.class,
        "at path $");
    assertInvalidValue(
        "{\"years\":9999999999999,\"months\":0,\"days\":0}",
        Period.class,
        ArithmeticException.class,
        "at path $");
    assertInvalidValue(
        "{\"id\":\"Invalid/Zone\"}", ZoneId.class, ZoneRulesException.class, "at path $");
    assertInvalidValue("{\"id\":\"\"}", ZoneId.class, DateTimeException.class, "at path $");
    assertInvalidValue(
        "{\"totalSeconds\":100000}", ZoneId.class, DateTimeException.class, "at path $");
    assertInvalidValue(
        "{\"totalSeconds\":100000}", ZoneOffset.class, DateTimeException.class, "at path $");
    assertInvalidValue(
        "{\"dateTime\":{\"date\":{\"year\":999999999,\"month\":12,\"day\":31},"
            + "\"time\":{\"hour\":23,\"minute\":59,\"second\":59,\"nano\":999999999}},"
            + "\"offset\":{\"totalSeconds\":-64800},"
            + "\"zone\":{\"totalSeconds\":64800}}",
        ZonedDateTime.class,
        DateTimeException.class,
        "at path $");
  }

  @Test
  public void testInvalidComponentValueIncludesNestedPath() {
    JsonSyntaxException e =
        assertThrows(
            JsonSyntaxException.class,
            () ->
                gson.fromJson(
                    "{\"date\":{\"year\":2026,\"month\":13,\"day\":1},"
                        + "\"time\":{\"hour\":0,\"minute\":0,\"second\":0,\"nano\":0}}",
                    LocalDateTime.class));
    assertThat(e).hasCauseThat().isInstanceOf(DateTimeException.class);
    assertThat(e).hasMessageThat().contains("at path $.date");

    TypeToken<List<LocalDate>> listType = new TypeToken<List<LocalDate>>() {};
    JsonSyntaxException arrayEx =
        assertThrows(
            JsonSyntaxException.class,
            () -> gson.fromJson("[{\"year\":2026,\"month\":13,\"day\":1}]", listType));
    assertThat(arrayEx).hasCauseThat().isInstanceOf(DateTimeException.class);
    assertThat(arrayEx).hasMessageThat().contains("at path $[0]");
  }

  private void assertInvalidValue(
      String json, Class<?> type, Class<? extends Throwable> causeType, String expectedPath) {
    JsonSyntaxException e =
        assertThrows(JsonSyntaxException.class, () -> gson.fromJson(json, type));
    assertThat(e).hasCauseThat().isInstanceOf(causeType);
    assertThat(e).hasMessageThat().contains(expectedPath);
  }

  /** Whether fields of {@code java.time} classes are accessible through reflection. */
  private static final boolean JAVA_TIME_FIELDS_ARE_ACCESSIBLE;

  static {
    boolean accessible = false;
    try {
      Instant.class.getDeclaredField("seconds").setAccessible(true);
      accessible = true;
    } catch (InaccessibleObjectException e) {
      // OK: we can't reflect on java.time fields
    } catch (NoSuchFieldException e) {
      // JDK implementation has changed and we no longer have an Instant.seconds field.
      throw new AssertionError(e);
    }
    JAVA_TIME_FIELDS_ARE_ACCESSIBLE = accessible;

    // Print this to console to make troubleshooting Maven test execution easier
    debugPrint("java.time fields are accessible: " + JAVA_TIME_FIELDS_ARE_ACCESSIBLE);
  }

  @SuppressWarnings("SystemOut")
  private static void debugPrint(String s) {
    System.out.println(s);
  }

  private void roundTrip(Object value, String expectedJson) {
    roundTrip(value, value.getClass(), expectedJson);
  }

  private void roundTrip(Object value, Class<?> valueClass, String expectedJson) {
    roundTrip(gson, value, valueClass, expectedJson);
    if (JAVA_TIME_FIELDS_ARE_ACCESSIBLE) {
      checkReflectiveTypeAdapterFactory(value, expectedJson);
    }
  }

  private static void roundTrip(
      Gson customGson, Object value, Class<?> valueClass, String expectedJson) {
    assertUsesCustomAdapter(customGson, valueClass);
    assertThat(customGson.toJson(value, valueClass)).isEqualTo(expectedJson);
    assertThat(customGson.fromJson(expectedJson, valueClass)).isEqualTo(value);
  }

  private static void assertUsesCustomAdapter(Gson customGson, Class<?> valueClass) {
    TypeAdapter<?> adapter = customGson.getAdapter(valueClass);
    // Check `toString()` instead of `getClass().getName()` because adapter is wrapped
    // in NullSafeTypeAdapter
    assertThat(adapter.toString()).contains("JavaTimeTypeAdapterFactory");
  }

  // Assuming we have reflective access to the fields of java.time classes, check that
  // ReflectiveTypeAdapterFactory would produce the same JSON. This ensures that we are preserving
  // a compatible JSON format for those classes even though we no longer use reflection.
  private void checkReflectiveTypeAdapterFactory(Object value, String expectedJson) {
    List<?> factories;
    try {
      Field factoriesField = gson.getClass().getDeclaredField("factories");
      factoriesField.setAccessible(true);
      factories = (List<?>) factoriesField.get(gson);
    } catch (ReflectiveOperationException e) {
      throw new LinkageError(e.getMessage(), e);
    }
    ReflectiveTypeAdapterFactory adapterFactory =
        factories.stream()
            .filter(f -> f instanceof ReflectiveTypeAdapterFactory)
            .map(f -> (ReflectiveTypeAdapterFactory) f)
            .findFirst()
            .orElseThrow();
    TypeToken<?> typeToken = TypeToken.get(value.getClass());
    @SuppressWarnings("unchecked")
    TypeAdapter<Object> adapter = (TypeAdapter<Object>) adapterFactory.create(gson, typeToken);
    assertThat(adapter).isNotNull();
    assertThat(adapter.toJson(value)).isEqualTo(expectedJson);
  }
}
